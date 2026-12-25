package com.idepstudio.ziocamstamp.core.datastore

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.idepstudio.ziocamstamp.domain.model.LogoOverlayConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

private val Context.logoOverlayDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ziocamstamp_logo_overlay"
)

@Singleton
class LogoOverlayPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val ENABLED = booleanPreferencesKey("logo_enabled")
        val FILE_PATH = stringPreferencesKey("logo_file_path")
        val DISPLAY_NAME = stringPreferencesKey("logo_display_name")
        val CENTER_X = floatPreferencesKey("logo_center_x")
        val CENTER_Y = floatPreferencesKey("logo_center_y")
        val WIDTH_FRACTION = floatPreferencesKey("logo_width_fraction")
        val ROTATION = floatPreferencesKey("logo_rotation")
        val OPACITY = floatPreferencesKey("logo_opacity")
        val LOCKED = booleanPreferencesKey("logo_locked")
        val SNAP_GUIDES = booleanPreferencesKey("logo_snap_guides")
    }

    val configFlow: Flow<LogoOverlayConfig> = context.logoOverlayDataStore.data.map { prefs ->
        LogoOverlayConfig(
            enabled = prefs[Keys.ENABLED] ?: false,
            logoFilePath = prefs[Keys.FILE_PATH],
            displayName = prefs[Keys.DISPLAY_NAME] ?: "",
            centerX = prefs[Keys.CENTER_X] ?: 0.84f,
            centerY = prefs[Keys.CENTER_Y] ?: 0.14f,
            widthFraction = prefs[Keys.WIDTH_FRACTION] ?: 0.18f,
            rotationDegrees = prefs[Keys.ROTATION] ?: 0f,
            opacity = prefs[Keys.OPACITY] ?: 0.92f,
            locked = prefs[Keys.LOCKED] ?: false,
            snapGuidesEnabled = prefs[Keys.SNAP_GUIDES] ?: true
        ).clamped()
    }

    suspend fun importLogoFromUri(sourceUri: Uri): File = withContext(Dispatchers.IO) {
        val logosDir = File(context.filesDir, "logos").apply { mkdirs() }
        val target = File(logosDir, "logo_${System.currentTimeMillis()}.png")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: error("Tidak dapat membaca file logo yang dipilih")

        update {
            it.copy(
                enabled = true,
                logoFilePath = target.absolutePath,
                displayName = target.name
            )
        }
        target
    }

    suspend fun clearLogo() {
        update {
            it.copy(
                enabled = false,
                logoFilePath = null,
                displayName = ""
            )
        }
    }

    suspend fun update(transform: (LogoOverlayConfig) -> LogoOverlayConfig) {
        context.logoOverlayDataStore.edit { prefs ->
            val current = LogoOverlayConfig(
                enabled = prefs[Keys.ENABLED] ?: false,
                logoFilePath = prefs[Keys.FILE_PATH],
                displayName = prefs[Keys.DISPLAY_NAME] ?: "",
                centerX = prefs[Keys.CENTER_X] ?: 0.84f,
                centerY = prefs[Keys.CENTER_Y] ?: 0.14f,
                widthFraction = prefs[Keys.WIDTH_FRACTION] ?: 0.18f,
                rotationDegrees = prefs[Keys.ROTATION] ?: 0f,
                opacity = prefs[Keys.OPACITY] ?: 0.92f,
                locked = prefs[Keys.LOCKED] ?: false,
                snapGuidesEnabled = prefs[Keys.SNAP_GUIDES] ?: true
            )
            val next = transform(current).clamped()
            prefs[Keys.ENABLED] = next.enabled
            if (next.logoFilePath != null) {
                prefs[Keys.FILE_PATH] = next.logoFilePath
            } else {
                prefs.remove(Keys.FILE_PATH)
            }
            prefs[Keys.DISPLAY_NAME] = next.displayName
            prefs[Keys.CENTER_X] = next.centerX
            prefs[Keys.CENTER_Y] = next.centerY
            prefs[Keys.WIDTH_FRACTION] = next.widthFraction
            prefs[Keys.ROTATION] = next.rotationDegrees
            prefs[Keys.OPACITY] = next.opacity
            prefs[Keys.LOCKED] = next.locked
            prefs[Keys.SNAP_GUIDES] = next.snapGuidesEnabled
        }
    }
}
