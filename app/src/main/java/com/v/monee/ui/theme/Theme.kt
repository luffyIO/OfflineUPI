package com.v.monee.ui.theme

import android.app.Activity
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Monee — the single committed dark-luxury theme.
 *
 * Near-black ground (#0A0A0A), gold primary accent (#D4AF37), minimal sophisticated
 * surfaces. Structure and navigation follow Material 3; brand is expressed through
 * Material theming (color roles, type scale, shape, motion).
 */
object MoneeColors {
    // Ground
    val Background = Color(0xFF0A0A0A) // Near-black background
    val Surface = Color(0xFF121212)    // Slightly lighter surface
    val SurfaceVariant = Color(0xFF1C1C1C) // Card surface
    val SurfaceElevated = Color(0xFF222222) // Elevated card

    // Text
    val TextPrimary = Color(0xFFFFFFFF)     // Pure white
    val TextSecondary = Color(0xFFB3B3B3)   // Light gray
    val TextTertiary = Color(0xFF808080)    // Muted gray

    // Accent
    val Gold = Color(0xFFD4AF37)        // Primary accent
    val GoldLight = Color(0xFFE6C26E)   // Pressed state
    val GoldDark = Color(0xFFB8902F)    // Disabled state
    val RoyalBlue = Color(0xFF1B263B)   // Secondary

    // Status
    val Success = Color(0xFF4CAF50)
    val Error = Color(0xFFF44336)
    val Warning = Color(0xFFFF9800)

    // Gradients
    val GoldGradient = Brush.horizontalGradient(colors = listOf(Gold, GoldLight))
}

private val DarkColorScheme = darkColorScheme(
    primary = MoneeColors.Gold,
    onPrimary = Color.Black,
    primaryContainer = MoneeColors.GoldLight,
    onPrimaryContainer = Color.Black,

    secondary = MoneeColors.RoyalBlue,
    onSecondary = Color.White,
    secondaryContainer = MoneeColors.RoyalBlue.copy(alpha = 0.2f),
    onSecondaryContainer = MoneeColors.RoyalBlue,

    background = MoneeColors.Background,
    onBackground = MoneeColors.TextPrimary,

    surface = MoneeColors.Surface,
    onSurface = MoneeColors.TextPrimary,
    surfaceVariant = MoneeColors.SurfaceVariant,
    onSurfaceVariant = MoneeColors.TextSecondary,

    error = MoneeColors.Error,
    onError = Color.White
)

@Composable
fun MoneeTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = MoneeColors.Background.toArgb()
            window.navigationBarColor = MoneeColors.Background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}
