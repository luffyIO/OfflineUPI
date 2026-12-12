package com.offlineupi.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Uber-inspired color scheme (Default Theme)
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

/**
 * GenZ Palette & Styling Tokens — Inspired by Fave (Pine Labs), Instagram Story aesthetics,
 * and dopamine maximalism.
 *
 * Features:
 * - Electric Fave Magenta (#FF0055) & Vibrant Violet (#7000FF)
 * - Neon Lime / Emerald Cashback Pop (#00E676 / #A3FF12)
 * - Electric Cyan & Cyber Aqua (#00D2FF / #00D9C8)
 * - Vibrant Gradient Brushes for Hero Buttons, Cashback Badges, and QR Frames
 * - Glassmorphic Dark & Frosted Light Surfaces
 */
object GenZColors {
    // Fave-Inspired Primary Palette - Electric Magenta & Violet
    val FaveMagenta = Color(0xFFFF0055)    // Signature electric magenta
    val FavePurple = Color(0xFF7000FF)     // Vibrant deep violet
    val HotPink = Color(0xFFFF3BA5)        // Dopamine hot pink accent
    val Lilac = Color(0xFFA78BFA)          // Soft Y2K lilac
    val Aqua = Color(0xFF00D9C8)           // Cyber aqua
    val FaveCyan = Color(0xFF00D2FF)       // Electric cyan
    val Buttercup = Color(0xFFFFD166)      // Warm yellow
    val DeepLavender = Color(0xFF7C3AED)   // Deep violet for high contrast

    // Rewards & Cashback Accents (Fave style pop)
    val NeonLime = Color(0xFFA3FF12)       // Dopamine cashback green
    val NeonEmerald = Color(0xFF00E676)    // Rewards received green
    val CashbackGold = Color(0xFFFFB800)   // Gold coins / points

    // Status Colors - Saturated GenZ Pop
    val HyperPink = Color(0xFFFF2A6D)      // Error / Cancelled
    val Sunshine = Color(0xFFFFC75C)       // Warning / Pending
    val ElectricMint = Color(0xFF05FFA1)   // Success / Completed

    // Secondary & Tertiary
    val SkyBlue = Color(0xFF00C8FF)        // Secondary accent
    val Lavender = Color(0xFFCAA9FF)       // Tertiary accent

    // Fave Gradient Brushes for GenZ UI Elements
    val PrimaryGradient = Brush.horizontalGradient(
        colors = listOf(FaveMagenta, FavePurple)
    )

    val RewardsGradient = Brush.horizontalGradient(
        colors = listOf(NeonLime, FaveCyan)
    )

    val CashbackBadgeGradient = Brush.horizontalGradient(
        colors = listOf(Color(0xFFFF007A), Color(0xFF9E00FF))
    )

    val QrBorderGradient = Brush.linearGradient(
        colors = listOf(FaveMagenta, FaveCyan, NeonLime)
    )

    val GlassCardGradientLight = Brush.verticalGradient(
        colors = listOf(Color(0x99FFFFFF), Color(0x66F3E8FF))
    )

    val GlassCardGradientDark = Brush.verticalGradient(
        colors = listOf(Color(0xCC1F1235), Color(0x99130A24))
    )

    // Light Mode Surfaces - Frosted Lavender & Pink Wash
    val LightBackground = Color(0xFFFAF5FF)        // Soft pastel wash
    val LightSurface = Color(0xFFF3E8FF)           // Slightly deeper lavender
    val LightSurfaceVariant = Color(0xFFE9D5FF)    // Card variant
    val LightTextPrimary = Color(0xFF1E0E34)       // Deep purple text for high contrast
    val LightTextSecondary = Color(0xFF5C4775)     // Secondary purple-tinted text
    val LightTextTertiary = Color(0xFF8E7AA6)    // Muted purple text

    // Dark Mode Surfaces - Sleek Fave Midnight Violet with Neon Highlights
    val DarkBackground = Color(0xFF0D0714)         // Fave midnight base
    val DarkSurface = Color(0xFF170E24)            // Rich dark purple surface
    val DarkSurfaceVariant = Color(0xFF241638)     // Card / container surface
    val DarkTextPrimary = Color(0xFFFFF0FA)        // Frosted white with pink tint
    val DarkTextSecondary = Color(0xFFD4C4E8)      // Light lilac secondary text
    val DarkTextTertiary = Color(0xFF9B87B5)       // Muted lilac text

    // Fave-inspired gradient for buttons and accents
    val FaveGradient = Brush.horizontalGradient(
        colors = listOf(FaveMagenta, FavePurple)
    )

    // Neon glow effect for dark mode highlights
    val NeonGlow = Brush.radialGradient(
        center = androidx.compose.ui.geometry.Offset.Zero,
        radius = 0f,
        colors = listOf(
            FaveMagenta.copy(alpha = 0.6f),
            Color.Transparent
        )
    )
}