package com.idepstudio.ziocamstamp.core.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.idepstudio.ziocamstamp.core.designsystem.theme.ZioColors
import com.idepstudio.ziocamstamp.core.i18n.tr
import com.idepstudio.ziocamstamp.feature.camera.CameraScreen
import com.idepstudio.ziocamstamp.feature.gallery.GalleryScreen
import com.idepstudio.ziocamstamp.feature.home.HomeScreen
import com.idepstudio.ziocamstamp.feature.settings.AttributionsScreen
import com.idepstudio.ziocamstamp.feature.settings.PrivacyPolicyScreen
import com.idepstudio.ziocamstamp.feature.settings.SettingsScreen
import com.idepstudio.ziocamstamp.feature.settings.TermsOfServiceScreen
import com.idepstudio.ziocamstamp.feature.studio.LogoStudioScreen
import com.idepstudio.ziocamstamp.feature.studio.ManualTimestampScreen
import com.idepstudio.ziocamstamp.feature.studio.MapStudioScreen
import com.idepstudio.ziocamstamp.feature.studio.StudioScreen

object ZioRoutes {
    const val HOME = "home"
    const val CAMERA = "camera"
    const val GALLERY = "gallery"
    const val STUDIO = "studio"
    const val SETTINGS = "settings"

    // Sub-screens
    const val MAP_STUDIO = "studio/map"
    const val LOGO_STUDIO = "studio/logo"
    const val MANUAL_TIMESTAMP = "studio/manual_timestamp"
    const val PRIVACY_POLICY = "settings/privacy_policy"
    const val TERMS_OF_SERVICE = "settings/terms_of_service"
    const val ATTRIBUTIONS = "settings/attributions"
}

enum class BottomNavTab(
    val route: String,
    val labelId: String,
    val labelEn: String,
    val icon: ImageVector
) {
    HOME(ZioRoutes.HOME, "Beranda", "Home", Icons.Rounded.Home),
    CAMERA(ZioRoutes.CAMERA, "Kamera", "Camera", Icons.Rounded.CameraAlt),
    GALLERY(ZioRoutes.GALLERY, "Galeri", "Gallery", Icons.Rounded.Collections),
    STUDIO(ZioRoutes.STUDIO, "Studio", "Studio", Icons.Rounded.Layers),
    SETTINGS(ZioRoutes.SETTINGS, "Pengaturan", "Settings", Icons.Rounded.Settings)
}

@Composable
fun ZioAppShell() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val context = LocalContext.current

    // Auto-enable sensor-based horizontal/portrait rotation on Camera even when system Auto-Rotate is OFF
    LaunchedEffect(currentRoute) {
        val activity = context.findActivity() ?: return@LaunchedEffect
        activity.requestedOrientation = if (currentRoute == ZioRoutes.CAMERA) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            context.findActivity()?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    val showBottomBar = BottomNavTab.entries.any { it.route == currentRoute } &&
        !(currentRoute == ZioRoutes.CAMERA && isLandscape)

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                ZioBottomNavigationBar(
                    currentRoute = currentRoute ?: ZioRoutes.HOME,
                    onSelectTab = { tab -> navController.navigateTopLevel(tab.route) }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = ZioRoutes.HOME,
            enterTransition = { fadeIn(animationSpec = tween(220)) },
            exitTransition = { fadeOut(animationSpec = tween(180)) },
            popEnterTransition = { fadeIn(animationSpec = tween(220)) },
            popExitTransition = { fadeOut(animationSpec = tween(180)) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(ZioRoutes.HOME) {
                HomeScreen(
                    onOpenCamera = { navController.navigateTopLevel(ZioRoutes.CAMERA) },
                    onOpenStudio = { navController.navigateTopLevel(ZioRoutes.STUDIO) },
                    onOpenGallery = { navController.navigateTopLevel(ZioRoutes.GALLERY) },
                    onOpenSettings = { navController.navigateTopLevel(ZioRoutes.SETTINGS) }
                )
            }
            composable(ZioRoutes.CAMERA) {
                CameraScreen(
                    onOpenSettings = { navController.navigateTopLevel(ZioRoutes.SETTINGS) },
                    onOpenGallery = { navController.navigateTopLevel(ZioRoutes.GALLERY) },
                    onNavigateHome = { navController.navigateTopLevel(ZioRoutes.HOME) }
                )
            }
            composable(ZioRoutes.GALLERY) {
                GalleryScreen(
                    onOpenCamera = { navController.navigateTopLevel(ZioRoutes.CAMERA) }
                )
            }
            composable(ZioRoutes.STUDIO) {
                StudioScreen(
                    onOpenMapStudio = { navController.navigate(ZioRoutes.MAP_STUDIO) },
                    onOpenLogoStudio = { navController.navigate(ZioRoutes.LOGO_STUDIO) },
                    onOpenManualTimestamp = { navController.navigate(ZioRoutes.MANUAL_TIMESTAMP) }
                )
            }
            composable(ZioRoutes.MAP_STUDIO) {
                MapStudioScreen(onBack = { navController.popBackStack() })
            }
            composable(ZioRoutes.LOGO_STUDIO) {
                LogoStudioScreen(onBack = { navController.popBackStack() })
            }
            composable(ZioRoutes.MANUAL_TIMESTAMP) {
                ManualTimestampScreen(onBack = { navController.popBackStack() })
            }
            composable(ZioRoutes.SETTINGS) {
                SettingsScreen(
                    onOpenPrivacyPolicy = { navController.navigate(ZioRoutes.PRIVACY_POLICY) },
                    onOpenTermsOfService = { navController.navigate(ZioRoutes.TERMS_OF_SERVICE) },
                    onOpenAttributions = { navController.navigate(ZioRoutes.ATTRIBUTIONS) }
                )
            }
            composable(ZioRoutes.PRIVACY_POLICY) {
                PrivacyPolicyScreen(onBack = { navController.popBackStack() })
            }
            composable(ZioRoutes.TERMS_OF_SERVICE) {
                TermsOfServiceScreen(onBack = { navController.popBackStack() })
            }
            composable(ZioRoutes.ATTRIBUTIONS) {
                AttributionsScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

private fun Context.findActivity(): Activity? {
    var cur: Context? = this
    while (cur is ContextWrapper) {
        if (cur is Activity) return cur
        cur = cur.baseContext
    }
    return null
}

private fun NavHostController.navigateTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun ZioBottomNavigationBar(
    currentRoute: String,
    onSelectTab: (BottomNavTab) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavTab.entries.forEach { tab ->
                val selected = currentRoute == tab.route
                val tabLabel = tr(tab.labelId, tab.labelEn)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) ZioColors.YellowMuted else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tabLabel,
                        tint = if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = tabLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) ZioColors.PrimaryYellow else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
