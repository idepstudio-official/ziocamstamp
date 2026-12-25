package com.idepstudio.ziocamstamp.core.designsystem.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.idepstudio.ziocamstamp.domain.model.ThemeMode

private val ZioDarkColorScheme = darkColorScheme(
    primary = ZioColors.PrimaryYellow,
    onPrimary = ZioColors.OnPrimary,
    primaryContainer = ZioColors.YellowMuted,
    onPrimaryContainer = ZioColors.SecondaryYellow,
    secondary = ZioColors.SecondaryYellow,
    onSecondary = ZioColors.OnPrimary,
    background = ZioColors.Background,
    onBackground = ZioColors.TextPrimary,
    surface = ZioColors.Surface,
    onSurface = ZioColors.TextPrimary,
    surfaceVariant = ZioColors.ElevatedSurface,
    onSurfaceVariant = ZioColors.TextSecondary,
    outline = ZioColors.Border,
    outlineVariant = ZioColors.BorderSubtle,
    error = ZioColors.Danger,
    onError = ZioColors.TextPrimary
)

private val ZioLightColorScheme = lightColorScheme(
    primary = ZioColors.PrimaryYellow,
    onPrimary = ZioColors.OnPrimary,
    primaryContainer = ZioColors.YellowMuted,
    onPrimaryContainer = ZioColors.LightTextPrimary,
    secondary = ZioColors.SecondaryYellow,
    onSecondary = ZioColors.OnPrimary,
    background = ZioColors.LightBackground,
    onBackground = ZioColors.LightTextPrimary,
    surface = ZioColors.LightSurface,
    onSurface = ZioColors.LightTextPrimary,
    surfaceVariant = ZioColors.LightElevatedSurface,
    onSurfaceVariant = ZioColors.LightTextSecondary,
    outline = ZioColors.LightBorder,
    outlineVariant = ZioColors.LightBorder,
    error = ZioColors.Danger,
    onError = ZioColors.TextPrimary
)

@Composable
fun ZioCamStampTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDarkTheme) ZioDarkColorScheme else ZioLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = colorScheme.background.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = colorScheme.surface.toArgb()
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDarkTheme
            insetsController.isAppearanceLightNavigationBars = !useDarkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ZioTypography,
        content = content
    )
}
