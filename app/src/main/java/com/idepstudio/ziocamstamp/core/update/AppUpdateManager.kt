package com.idepstudio.ziocamstamp.core.update

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.idepstudio.ziocamstamp.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

private val Context.updatePolicyDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ziocamstamp_update_policy"
)

data class RemoteVersionPolicy(
    val minVersionCode: Int,
    val latestVersionCode: Int,
    val latestVersionName: String,
    val forceUpdate: Boolean,
    val downloadUrl: String,
    val changelog: String
)

sealed interface AppUpdateState {
    data object UpToDate : AppUpdateState

    data class OptionalUpdate(
        val currentVersionName: String,
        val latestVersionName: String,
        val changelog: String,
        val downloadUrl: String
    ) : AppUpdateState

    data class MandatoryUpdate(
        val currentVersionName: String,
        val currentVersionCode: Int,
        val latestVersionName: String,
        val latestVersionCode: Int,
        val changelog: String,
        val downloadUrl: String
    ) : AppUpdateState
}

/**
 * Pure, deterministic evaluator for version enforcement and JSON parsing.
 */
object UpdatePolicyEvaluator {

    private fun JsonObject.intField(vararg keys: String): Int? =
        keys.firstNotNullOfOrNull { k -> this[k]?.jsonPrimitive?.intOrNull }

    private fun JsonObject.boolField(vararg keys: String): Boolean? =
        keys.firstNotNullOfOrNull { k -> this[k]?.jsonPrimitive?.booleanOrNull }

    private fun JsonObject.stringField(vararg keys: String): String =
        keys.firstNotNullOfOrNull { k ->
            val prim = this[k]?.jsonPrimitive
            if (prim != null && prim.isString && prim.content.isNotBlank()) prim.content.trim() else null
        } ?: ""

    fun parseJson(rawJson: String): RemoteVersionPolicy? = runCatching {
        val obj = Json.parseToJsonElement(rawJson).jsonObject
        val minCode = obj.intField("min_version_code", "minVersionCode") ?: 0
        val latestCode = obj.intField("latest_version_code", "latestVersionCode") ?: minCode
        if (minCode <= 0 && latestCode <= 0) return null

        val latestName = obj.stringField("latest_version_name", "latestVersionName")
            .ifBlank { "v$latestCode" }
        val force = obj.boolField("force_update", "forceUpdate") ?: false
        val downloadUrl = obj.stringField("download_url", "downloadUrl")
        val changelog = obj.stringField("changelog")

        RemoteVersionPolicy(
            minVersionCode = minCode.coerceAtLeast(0),
            latestVersionCode = latestCode.coerceAtLeast(minCode),
            latestVersionName = latestName,
            forceUpdate = force,
            downloadUrl = downloadUrl,
            changelog = changelog
        )
    }.getOrNull()

    fun evaluate(
        currentVersionCode: Int,
        currentVersionName: String,
        policy: RemoteVersionPolicy?
    ): AppUpdateState {
        if (policy == null) return AppUpdateState.UpToDate

        val belowMinimum = currentVersionCode < policy.minVersionCode
        val forcedOlder = policy.forceUpdate && currentVersionCode < policy.latestVersionCode

        if (belowMinimum || forcedOlder) {
            return AppUpdateState.MandatoryUpdate(
                currentVersionName = currentVersionName,
                currentVersionCode = currentVersionCode,
                latestVersionName = policy.latestVersionName,
                latestVersionCode = maxOf(policy.latestVersionCode, policy.minVersionCode),
                changelog = policy.changelog,
                downloadUrl = policy.downloadUrl
            )
        }

        if (currentVersionCode < policy.latestVersionCode) {
            return AppUpdateState.OptionalUpdate(
                currentVersionName = currentVersionName,
                latestVersionName = policy.latestVersionName,
                changelog = policy.changelog,
                downloadUrl = policy.downloadUrl
            )
        }

        return AppUpdateState.UpToDate
    }
}

/**
 * Remote Version Controller with Smart Lock:
 * - Works offline in the field if the app has never been marked obsolete.
 * - Once the app connects and detects an outdated version, caches the policy locally in DataStore
 *   so disabling WiFi/mobile data CANNOT bypass the mandatory update gate.
 * - Automatically unlocks once the user installs a version >= required min_version_code.
 */
@Singleton
class AppUpdateManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val MIN_VERSION_CODE = intPreferencesKey("update_min_version_code")
        val LATEST_VERSION_CODE = intPreferencesKey("update_latest_version_code")
        val LATEST_VERSION_NAME = stringPreferencesKey("update_latest_version_name")
        val FORCE_UPDATE = booleanPreferencesKey("update_force_flag")
        val DOWNLOAD_URL = stringPreferencesKey("update_download_url")
        val CHANGELOG = stringPreferencesKey("update_changelog")
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _updateState = MutableStateFlow<AppUpdateState>(AppUpdateState.UpToDate)
    val updateState: StateFlow<AppUpdateState> = _updateState.asStateFlow()

    private val _isChecking = MutableStateFlow(false)
    val isChecking: StateFlow<Boolean> = _isChecking.asStateFlow()

    fun checkForUpdates() {
        scope.launch {
            if (_isChecking.value) return@launch
            _isChecking.value = true
            try {
                // 1. Smart Lock: apply cached policy immediately so offline bypass is impossible
                val cached = readCachedPolicy()
                val cachedState = UpdatePolicyEvaluator.evaluate(
                    currentVersionCode = BuildConfig.VERSION_CODE,
                    currentVersionName = BuildConfig.VERSION_NAME,
                    policy = cached
                )
                _updateState.value = cachedState

                // 2. Fetch latest remote version.json if URL is configured
                val url = BuildConfig.UPDATE_CONFIG_URL.trim()
                if (url.isNotEmpty()) {
                    val remote = fetchRemotePolicy(url)
                    if (remote != null) {
                        saveCachedPolicy(remote)
                        _updateState.value = UpdatePolicyEvaluator.evaluate(
                            currentVersionCode = BuildConfig.VERSION_CODE,
                            currentVersionName = BuildConfig.VERSION_NAME,
                            policy = remote
                        )
                    }
                }
            } finally {
                _isChecking.value = false
            }
        }
    }

    private suspend fun readCachedPolicy(): RemoteVersionPolicy? = runCatching {
        val prefs = context.updatePolicyDataStore.data.first()
        val minCode = prefs[Keys.MIN_VERSION_CODE] ?: 0
        val latestCode = prefs[Keys.LATEST_VERSION_CODE] ?: 0
        if (minCode <= 0 && latestCode <= 0) return null
        RemoteVersionPolicy(
            minVersionCode = minCode,
            latestVersionCode = latestCode,
            latestVersionName = prefs[Keys.LATEST_VERSION_NAME] ?: "v$latestCode",
            forceUpdate = prefs[Keys.FORCE_UPDATE] ?: false,
            downloadUrl = prefs[Keys.DOWNLOAD_URL] ?: "",
            changelog = prefs[Keys.CHANGELOG] ?: ""
        )
    }.getOrNull()

    private suspend fun saveCachedPolicy(policy: RemoteVersionPolicy) {
        runCatching {
            context.updatePolicyDataStore.edit { prefs ->
                prefs[Keys.MIN_VERSION_CODE] = policy.minVersionCode
                prefs[Keys.LATEST_VERSION_CODE] = policy.latestVersionCode
                prefs[Keys.LATEST_VERSION_NAME] = policy.latestVersionName
                prefs[Keys.FORCE_UPDATE] = policy.forceUpdate
                prefs[Keys.DOWNLOAD_URL] = policy.downloadUrl
                prefs[Keys.CHANGELOG] = policy.changelog
            }
        }
    }

    private suspend fun fetchRemotePolicy(urlString: String): RemoteVersionPolicy? =
        withContext(Dispatchers.IO) {
            runCatching {
                val sep = if (urlString.contains("?")) "&" else "?"
                val bustUrl = "${urlString}${sep}_t=${System.currentTimeMillis()}"
                val conn = (URL(bustUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5_000
                    readTimeout = 5_000
                    useCaches = false
                    setRequestProperty("Cache-Control", "no-cache")
                    setRequestProperty("User-Agent", "ZioCamStamp/${BuildConfig.VERSION_NAME}")
                }
                try {
                    if (conn.responseCode != 200) return@runCatching null
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    UpdatePolicyEvaluator.parseJson(body)
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }
}
