package com.offlineupi.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** User-selectable app theme mode. */
enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

private val LightColorScheme = lightColorScheme(
    primary = UberColors.Black,
    onPrimary = UberColors.White,
    primaryContainer = UberColors.Surface,
    onPrimaryContainer = UberColors.TextPrimary,

    secondary = UberColors.Blue,
    onSecondary = UberColors.White,
    secondaryContainer = UberColors.Blue.copy(alpha = 0.1f),
    onSecondaryContainer = UberColors.Blue,

    background = UberColors.Background,
    onBackground = UberColors.TextPrimary,

    surface = UberColors.Surface,
    onSurface = UberColors.TextPrimary,
    surfaceVariant = UberColors.SurfaceVariant,
    onSurfaceVariant = UberColors.TextSecondary,

    error = UberColors.Error,
    onError = UberColors.White
)

private val DarkColorScheme = darkColorScheme(
    primary = UberDarkColors.TextPrimary,
    onPrimary = UberDarkColors.Background,
    primaryContainer = UberDarkColors.Surface,
    onPrimaryContainer = UberDarkColors.TextPrimary,

    secondary = UberColors.BlueLight,
    onSecondary = UberColors.Black,
    secondaryContainer = UberColors.Blue.copy(alpha = 0.2f),
    onSecondaryContainer = UberColors.BlueLight,

    background = UberDarkColors.Background,
    onBackground = UberDarkColors.TextPrimary,

    surface = UberDarkColors.Surface,
    onSurface = UberDarkColors.TextPrimary,
    surfaceVariant = UberDarkColors.SurfaceVariant,
    onSurfaceVariant = UberDarkColors.TextSecondary,

    error = UberColors.Error,
    onError = UberColors.White
)

@Composable
fun UberTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
