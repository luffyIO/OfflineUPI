package com.v.monee.ui.theme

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

/**
 * GenZ Theme — Fave-inspired dopamine maximalism:
 * Fave Magenta primary, Neon Lime for rewards, Cyber Aqua accents,
 * gradient-powered cashback badges, and glass-card surfaces.
 */
private val GenZLightColorScheme = lightColorScheme(
    primary = GenZColors.FaveMagenta,
    onPrimary = Color.White,
    primaryContainer = GenZColors.FavePurple,
    onPrimaryContainer = Color.White,

    secondary = GenZColors.FaveCyan,
    onSecondary = Color.Black,
    secondaryContainer = GenZColors.FaveCyan.copy(alpha = 0.15f),
    onSecondaryContainer = GenZColors.FaveCyan,

    tertiary = GenZColors.NeonLime,
    onTertiary = Color.Black,

    background = GenZColors.LightBackground,
    onBackground = GenZColors.LightTextPrimary,

    surface = GenZColors.LightSurface,
    onSurface = GenZColors.LightTextPrimary,
    surfaceVariant = GenZColors.LightSurfaceVariant,
    onSurfaceVariant = GenZColors.LightTextSecondary,

    // Fave-inspired error & success
    error = GenZColors.HyperPink,
    onError = Color.White,

    // Inverse for high-contrast elements
    inverseOnSurface = Color(0xFFFFFFFF),
    inverseSurface = Color(0xFF231A33),

    // Outline uses gradient accent colors
    outline = GenZColors.FavePurple.copy(alpha = 0.5f),
    outlineVariant = GenZColors.Lavender.copy(alpha = 0.3f)
)

/**
 * GenZ Dark Theme — Midnight violet base with electric neon glows,
 * matching Fave's sleek dark aesthetic with vibrant reward highlights.
 */
private val GenZDarkColorScheme = darkColorScheme(
    primary = GenZColors.FaveMagenta,
    onPrimary = Color.White,
    primaryContainer = GenZColors.FavePurple,
    onPrimaryContainer = GenZColors.NeonLime,

    secondary = GenZColors.SkyBlue,
    onSecondary = Color.Black,
    secondaryContainer = GenZColors.SkyBlue.copy(alpha = 0.3f),
    onSecondaryContainer = Color.Black,

    tertiary = GenZColors.NeonEmerald,
    onTertiary = Color.Black,

    background = GenZColors.DarkBackground,
    onBackground = GenZColors.DarkTextPrimary,

    surface = GenZColors.DarkSurface,
    onSurface = GenZColors.DarkTextPrimary,
    surfaceVariant = GenZColors.DarkSurfaceVariant,
    onSurfaceVariant = GenZColors.DarkTextSecondary,

    // Fave-styled error & inverse
    error = GenZColors.HyperPink,
    onError = Color.Black,

    inverseOnSurface = Color(0xFF1E0E34),
    inverseSurface = Color(0xFFE9D5FF),

    // Glow outline for dark mode
    outline = GenZColors.FaveMagenta.copy(alpha = 0.7f),
    outlineVariant = GenZColors.FaveCyan.copy(alpha = 0.5f)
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

/** Alias for UberTheme, using Monee branding */
@Composable
fun MoneeTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) = UberTheme(themeMode = themeMode, content = content)
