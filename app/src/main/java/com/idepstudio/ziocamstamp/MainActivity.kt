package com.idepstudio.ziocamstamp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.idepstudio.ziocamstamp.core.datastore.AppPreferencesRepository
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioCamStampTheme
import com.idepstudio.ziocamstamp.core.i18n.LocalAppLanguage
import com.idepstudio.ziocamstamp.core.navigation.ZioAppShell
import com.idepstudio.ziocamstamp.core.update.AppUpdateManager
import com.idepstudio.ziocamstamp.core.update.AppUpdateState
import com.idepstudio.ziocamstamp.domain.model.AppPreferences
import com.idepstudio.ziocamstamp.feature.splash.ZioSplashScreen
import com.idepstudio.ziocamstamp.feature.update.ForceUpdateBlockingScreen
import com.idepstudio.ziocamstamp.feature.update.OptionalUpdateDialog
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferencesRepository: AppPreferencesRepository

    @Inject
    lateinit var appUpdateManager: AppUpdateManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appUpdateManager.checkForUpdates()
        setContent {
            val prefs by preferencesRepository.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = AppPreferences())
            val updateState by appUpdateManager.updateState.collectAsStateWithLifecycle()
            val isCheckingUpdate by appUpdateManager.isChecking.collectAsStateWithLifecycle()

            var showSplash by rememberSaveable { mutableStateOf(true) }
            var askedStartupPermissions by rememberSaveable { mutableStateOf(false) }
            var dismissedOptionalUpdate by rememberSaveable { mutableStateOf(false) }

            val isBlockedByUpdate = updateState is AppUpdateState.MandatoryUpdate

            val startupPermissions = buildList {
                add(Manifest.permission.CAMERA)
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
                add(Manifest.permission.RECORD_AUDIO)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.READ_MEDIA_IMAGES)
                } else {
                    add(Manifest.permission.READ_EXTERNAL_STORAGE)
                }
            }

            val startupPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { _ -> }

            LaunchedEffect(showSplash, askedStartupPermissions, isBlockedByUpdate) {
                if (!showSplash && !askedStartupPermissions && !isBlockedByUpdate) {
                    askedStartupPermissions = true
                    val missing = startupPermissions.filter { perm ->
                        ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            perm
                        ) != PackageManager.PERMISSION_GRANTED
                    }
                    if (missing.isNotEmpty()) {
                        startupPermissionLauncher.launch(missing.toTypedArray())
                    }
                }
            }

            CompositionLocalProvider(LocalAppLanguage provides prefs.language) {
                ZioCamStampTheme(themeMode = prefs.themeMode) {
                    Crossfade(
                        targetState = showSplash,
                        animationSpec = tween(durationMillis = 380),
                        label = "root_splash_transition"
                    ) { isSplashing ->
                        if (isSplashing) {
                            ZioSplashScreen(onFinished = { showSplash = false })
                        } else {
                            when (val currentUpdate = updateState) {
                                is AppUpdateState.MandatoryUpdate -> {
                                    ForceUpdateBlockingScreen(
                                        state = currentUpdate,
                                        isChecking = isCheckingUpdate,
                                        onRetryCheck = { appUpdateManager.checkForUpdates() }
                                    )
                                }
                                is AppUpdateState.OptionalUpdate -> {
                                    ZioAppShell()
                                    if (!dismissedOptionalUpdate) {
                                        OptionalUpdateDialog(
                                            state = currentUpdate,
                                            onDismiss = { dismissedOptionalUpdate = true }
                                        )
                                    }
                                }
                                AppUpdateState.UpToDate -> {
                                    ZioAppShell()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        appUpdateManager.checkForUpdates()
    }
}
