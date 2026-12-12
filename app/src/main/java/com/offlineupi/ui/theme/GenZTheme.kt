package com.offlineupi.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.offlineupi.ui.theme.GenZColors

/**
 * GenZ Design Tokens — Fave-inspired interactive elements
 */
object GenZDesignTokens {
    // Shapes - Fave style pill and rounded elements
    val PillShape = RoundedCornerShape(50f)
    val Rounded12 = RoundedCornerShape(12.dp)
    val Rounded16 = RoundedCornerShape(16.dp)
    val Rounded20 = RoundedCornerShape(20.dp)
    val Rounded24 = RoundedCornerShape(24.dp)
    val Rounded32 = RoundedCornerShape(32.dp)

    // Animation durations (milliseconds)
    const val Fast = 150
    const val Normal = 300
    const val Slow = 500
}

/**
 * Fave-style gradient button with pill shape
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenZButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    gradientColors: List<Color> = listOf(GenZColors.FaveMagenta, GenZColors.FavePurple),
    height: Dp = 56.dp,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(height),
        shape = GenZDesignTokens.Rounded24,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (enabled) Color.Transparent else Color.Gray,
            contentColor = Color.White
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.horizontalGradient(colors = gradientColors),
                    shape = GenZDesignTokens.Rounded24
                )
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

/**
 * Fave-style success/cashback badge with gradient background
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenZBadge(
    text: String,
    modifier: Modifier = Modifier,
    gradientColors: List<Color> = listOf(
        Color(0xFFFF007A),
        Color(0xFF9E00FF)
    ),
) {
    Badge(
        containerColor = Color.Transparent,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .background(
                    brush = Brush.horizontalGradient(colors = gradientColors),
                    shape = GenZDesignTokens.Rounded16
                )
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = text,
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Fave-style amount display with rupee badge
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenZAmountDisplay(
    amount: String,
    modifier: Modifier = Modifier,
    currency: String = "₹",
) {
    BadgedBox(
        badge = {
            GenZBadge(text = currency)
        },
        modifier = modifier
    ) {
        Text(
            text = amount,
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = GenZColors.FaveMagenta
        )
    }
}

/**
 * Fave-style pill-shaped icon button with gradient accent
 */
@Composable
fun GenZPillButton(
    icon: ImageVector,
    onClick: () -> Unit,
    text: String? = null,
    modifier: Modifier = Modifier,
    iconColor: Color = GenZColors.FaveMagenta,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(onClick = onClick)
            .clip(GenZDesignTokens.Rounded16)
            .background(iconColor.copy(alpha = 0.1f))
            .padding(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(24.dp)
        )
        if (text != null) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = iconColor,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/**
 * Fave-style card with colored bottom border
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GenZCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier
            .clip(GenZDesignTokens.Rounded16),
        shape = GenZDesignTokens.Rounded16,
        colors = CardDefaults.cardColors()
    ) {
        Box {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(GenZColors.FaveMagenta, GenZColors.FavePurple)
                        )
                    )
            )
            Box(modifier = Modifier.fillMaxSize()) {
                content()
            }
        }
    }
}

/**
 * Gradient color extension for MaterialTheme
 */
@Composable
fun gradientButtonColor(): Color {
    return GenZColors.FaveMagenta
}