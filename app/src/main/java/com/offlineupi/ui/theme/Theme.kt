package com.offlineupi.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** User-selectable app theme mode. */
enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    GENZ("GenZ")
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

    tertiary = UberColors.Success,
    onTertiary = UberColors.White,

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

    tertiary = UberColors.Success,
    onTertiary = UberColors.White,

    background = UberDarkColors.Background,
    onBackground = UberDarkColors.TextPrimary,

    surface = UberDarkColors.Surface,
    onSurface = UberDarkColors.TextPrimary,
    surfaceVariant = UberDarkColors.SurfaceVariant,
    onSurfaceVariant = UberDarkColors.TextSecondary,

    error = UberColors.Error,
    onError = UberColors.White
)

// GenZ — full dopamine maximalism: hot pink primary, cyber aqua accents,
// frosted gradient surfaces with glass-like translucency.
private val GenZLightColorScheme = lightColorScheme(
    primary = GenZColors.HotPink,
    onPrimary = Color.White,
    primaryContainer = GenZColors.Lavender,
    onPrimaryContainer = GenZColors.LightTextPrimary,

    secondary = GenZColors.Aqua,
    onSecondary = Color.Black,
    secondaryContainer = GenZColors.Aqua.copy(alpha = 0.15f),
    onSecondaryContainer = GenZColors.LightTextPrimary,

    tertiary = GenZColors.Buttercup,
    onTertiary = Color.Black,

    background = GenZColors.LightBackground,
    onBackground = GenZColors.LightTextPrimary,

    surface = GenZColors.LightSurface,
    onSurface = GenZColors.LightTextPrimary,
    surfaceVariant = GenZColors.LightSurfaceVariant,
    onSurfaceVariant = GenZColors.LightTextSecondary,

    error = GenZColors.HyperPink,
    onError = Color.Black
)

// GenZ dark — neon glow on midnight purple with frosted text
private val GenZDarkColorScheme = darkColorScheme(
    primary = GenZColors.HotPink,
    onPrimary = Color.Black,
    primaryContainer = GenZColors.DarkSurfaceVariant,
    onPrimaryContainer = GenZColors.DarkTextPrimary,

    secondary = GenZColors.SkyBlue,
    onSecondary = Color.Black,
    secondaryContainer = GenZColors.SkyBlue.copy(alpha = 0.25f),
    onSecondaryContainer = GenZColors.DarkTextPrimary,

    tertiary = GenZColors.ElectricMint,
    onTertiary = Color.Black,

    background = GenZColors.DarkBackground,
    onBackground = GenZColors.DarkTextPrimary,

    surface = GenZColors.DarkSurface,
    onSurface = GenZColors.DarkTextPrimary,
    surfaceVariant = GenZColors.DarkSurfaceVariant,
    onSurfaceVariant = GenZColors.DarkTextSecondary,

    error = GenZColors.HyperPink,
    onError = Color.Black
)

@Composable
fun UberTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.GENZ -> systemDark
    }
    val colorScheme = when (themeMode) {
        ThemeMode.GENZ -> if (systemDark) GenZDarkColorScheme else GenZLightColorScheme
        else -> if (darkTheme) DarkColorScheme else LightColorScheme
    }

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
