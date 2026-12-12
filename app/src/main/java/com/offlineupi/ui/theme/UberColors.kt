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

// GenZ palette — full dopamine maximalism: hot pink, lilac, aqua, buttercup,
// and chrome gradients. Light mode = frosted pastel wash, dark mode = neon glow.
object GenZColors {
    // Primary gradient stops — we pick the first for Material3 primary
    val HotPink = Color(0xFFFF3BA5)       // dopamine hot pink (Instagram Story era)
    val Lilac = Color(0xFFA78BFA)         // Y2K lilac
    val Aqua = Color(0xFF00D9C8)          // cyber aqua
    val Buttercup = Color(0xFFFFD166)     // warm yellow
    val DeepLavender = Color(0xFF7C3AED)  // deep violet for contrast

    // Error / warning / success - more saturated for GenZ pop
    val HyperPink = Color(0xFFFF5DA2)     // error / negative
    val Sunshine = Color(0xFFFFC75C)      // warning
    val ElectricMint = Color(0xFF34E4B2)  // success / received

    // Secondary / tertiary
    val SkyBlue = Color(0xFF67C3FF)       // secondary
    val Lavender = Color(0xFFCAA9FF)      // tertiary accent

    // Light mode: frosted pastel gradient surfaces
    // Using soft gradients that work with light/dark status bar
    val LightBackground = Color(0xFFFDF7FF)         // frosted pastel
    val LightSurface = Color(0xFFF6EEFF)            // slightly deeper frosted
    val LightSurfaceVariant = Color(0xFFEDE2FF)     // gradient stop 2
    val LightTextPrimary = Color(0xFF231A33)        // deep lavender for readability
    val LightTextSecondary = Color(0xFF5D5474)
    val LightTextTertiary = Color(0xFF8E85A3)

    // Dark mode: neon glow on midnight purple
    // Deep purple base lets vivid primaries pop
    val DarkBackground = Color(0xFF120A1C)          // almost black purple
    val DarkSurface = Color(0xFF1C1629)             // deep gray-purple
    val DarkSurfaceVariant = Color(0xFF282038)      // gradient stop 2
    val DarkTextPrimary = Color(0xFFFFF0FF)         // frosted white with hint of pink
    val DarkTextSecondary = Color(0xFFD8D1FF)
    val DarkTextTertiary = Color(0xFFA89FCC)
}