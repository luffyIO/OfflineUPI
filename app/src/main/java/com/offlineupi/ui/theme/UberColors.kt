package com.offlineupi.ui.theme

import androidx.compose.ui.graphics.Color

// Uber-inspired color scheme
object UberColors {
    // Primary - Uber Black
    val Black = Color(0xFF000000)
    val White = Color(0xFFFFFFFF)
    
    // Accent - Uber Blue
    val Blue = Color(0xFF276EF1)
    val BlueLight = Color(0xFF5B9AF5)
    val BlueDark = Color(0xFF1E54C5)
    
    // Backgrounds
    val Background = Color(0xFFFFFFFF)
    val Surface = Color(0xFFF6F6F6)
    val SurfaceVariant = Color(0xFFEEEEEE)
    
    // Text
    val TextPrimary = Color(0xFF000000)
    val TextSecondary = Color(0xFF545454)
    val TextTertiary = Color(0xFF8C8C8C)
    
    // Status
    val Success = Color(0xFF05944F)
    val Error = Color(0xFFE11900)
    val Warning = Color(0xFFFFAD1F)
    
    // Dividers
    val Divider = Color(0xFFE2E2E2)
}

// Dark mode colors
object UberDarkColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF121212)
    val SurfaceVariant = Color(0xFF1E1E1E)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB0B0B0)
    val TextTertiary = Color(0xFF808080)
}

// GenZ palette — Y2K Lilac + Hyper Pop on deep ink.
// Light mode keeps pastel-washed surfaces so text stays readable; dark mode
// goes true "midnight purple" with electric accents.
object GenZColors {
    // Accents
    val Lilac = Color(0xFFA78BFA)        // Y2K lilac — dark-mode primary
    val LilacDeep = Color(0xFF7C3AED)    // deeper violet — light-mode primary (AA contrast)
    val HyperPink = Color(0xFFFF5DA2)    // hyper pop pink — error/negative
    val ElectricMint = Color(0xFF34E4B2) // mint — success/received
    val Sunshine = Color(0xFFFFD166)     // sunshine yellow — warning
    val SkyBlue = Color(0xFF67C3FF)      // sky — secondary

    // Light surfaces (soft washed pastels, high contrast text)
    val LightBackground = Color(0xFFFDF7FF)
    val LightSurface = Color(0xFFF6EEFF)
    val LightSurfaceVariant = Color(0xFFEDE2FF)
    val LightTextPrimary = Color(0xFF231A33)
    val LightTextSecondary = Color(0xFF5D5474)
    val LightTextTertiary = Color(0xFF8E85A3)

    // Dark surfaces (midnight purple, not gray)
    val DarkBackground = Color(0xFF120E1C)
    val DarkSurface = Color(0xFF1C1629)
    val DarkSurfaceVariant = Color(0xFF282038)
    val DarkTextPrimary = Color(0xFFF5F1FF)
    val DarkTextSecondary = Color(0xFFB9B0D6)
    val DarkTextTertiary = Color(0xFF857CA3)
}