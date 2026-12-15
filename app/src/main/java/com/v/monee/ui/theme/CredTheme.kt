package com.v.monee.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.compose.foundation.shape.RoundedCornerShape

/** CRED-style luxury dark theme: deep blacks, gold accents, minimal typography */
enum class CredThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    CREDS("CRED")
}

/** CRED color palette — dark luxury with gold accents */
object CredColors {
    // Deep blacks / darks
    val Background = Color(0xFF0A0A0A)    // Near-black background
    val Surface = Color(0xFF121212)       // Slightly lighter surface
    val SurfaceVariant = Color(0xFF1C1C1C) // Card surface
    val SurfaceElevated = Color(0xFF222222) // Elevated card

    // Text
    val TextPrimary = Color(0xFFFFFFFF)    // Pure white
    val TextSecondary = Color(0xFFB3B3B3)  // Light gray
    val TextTertiary = Color(0xFF808080)   // Muted gray

    // Gold accent — CRED signature
    val Gold = Color(0xFFD4AF37)         // Gold
    val GoldLight = Color(0xFFE6C26E)    // Light gold
    val GoldDark = Color(0xFFB8902F)     // Dark gold

    // Deep blue/purple accents
    val DeepBlue = Color(0xFF0D1B2A)     // Deep navy
    val RoyalBlue = Color(0xFF1B263B)    // Royal blue
    val Platinum = Color(0xFFE0E0E0)     // Platinum

    // Status
    val Success = Color(0xFF4CAF50)
    val Error = Color(0xFFF44336)
    val Warning = Color(0xFFFF9800)

    // Gradients
    val GoldGradient = Brush.horizontalGradient(
        colors = listOf(Gold, GoldLight)
    )
    val DeepGradient = Brush.linearGradient(
        colors = listOf(DeepBlue, RoyalBlue)
    )
}

/** Light color scheme — minimal luxury */
private val CredLightColorScheme = lightColorScheme(
    primary = CredColors.Gold,
    onPrimary = Color.Black,
    primaryContainer = CredColors.GoldLight,
    onPrimaryContainer = Color.Black,

    secondary = CredColors.DeepBlue,
    onSecondary = Color.White,
    secondaryContainer = CredColors.DeepBlue.copy(alpha = 0.1f),
    onSecondaryContainer = CredColors.DeepBlue,

    background = Color.White,
    onBackground = Color.Black,

    surface = Color.White,
    onSurface = Color.Black,
    surfaceVariant = CredColors.SurfaceVariant,

    error = CredColors.Error,
    onError = Color.White
)

/** Dark color scheme — CRED signature dark luxury */
private val CredDarkColorScheme = darkColorScheme(
    primary = CredColors.Gold,
    onPrimary = Color.Black,
    primaryContainer = CredColors.GoldLight,
    onPrimaryContainer = Color.Black,

    secondary = CredColors.RoyalBlue,
    onSecondary = Color.White,
    secondaryContainer = CredColors.RoyalBlue.copy(alpha = 0.2f),
    onSecondaryContainer = CredColors.RoyalBlue,

    background = CredColors.Background,
    onBackground = CredColors.TextPrimary,

    surface = CredColors.Surface,
    onSurface = CredColors.TextPrimary,
    surfaceVariant = CredColors.SurfaceVariant,

    error = CredColors.Error,
    onError = Color.White
)

/** CRED Theme composable */
@Composable
fun CredTheme(
    themeMode: CredThemeMode = CredThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        CredThemeMode.SYSTEM -> systemDark
        CredThemeMode.LIGHT -> false
        CredThemeMode.DARK -> true
        CredThemeMode.CREDS -> true // Always dark for CRED look
    }
    val colorScheme = when (themeMode) {
        CredThemeMode.CREDS -> CredDarkColorScheme
        else -> if (darkTheme) CredDarkColorScheme else CredLightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            window.navigationBarColor = colorScheme.background.toArgb()
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
