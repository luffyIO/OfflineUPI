package com.v.monee.ui.kit

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v.monee.ui.theme.GenZColors
import kotlinx.coroutines.launch

/*────────────────────────────────────────────────────────────
  Design tokens — single source of truth for spacing, radius,
  durations and easing.
────────────────────────────────────────────────────────────*/
object MoneeTokens {
    val RadiusSm = RoundedCornerShape(10.dp)
    val RadiusMd = RoundedCornerShape(16.dp)
    val RadiusLg = RoundedCornerShape(24.dp)
    val RadiusPill = RoundedCornerShape(50.dp)

    val SpaceXs = 4.dp
    val SpaceSm = 8.dp
    val SpaceMd = 16.dp
    val SpaceLg = 24.dp
    val SpaceXl = 32.dp

    val DurFast = 150
    val DurNormal = 300
    val DurSlow = 500

    val EaseStandard = FastOutSlowInEasing
}

/*────────────────────────────────────────────────
  Animated visibility — privacy reveals, loading swaps,
  empty→content transitions.
────────────────────────────────────────────────*/
@Composable
fun MoneeAnimatedVisibility(
    visible: Boolean,
    content: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enter: EnterTransition = fadeIn(animationSpec = tween(durationMillis = MoneeTokens.DurNormal, easing = MoneeTokens.EaseStandard)),
    exit: ExitTransition = fadeOut(animationSpec = tween(durationMillis = MoneeTokens.DurFast, easing = MoneeTokens.EaseStandard))
) {
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = enter,
        exit = exit
    ) {
        content()
    }
}

/*────────────────────────────────────────────────
  Shimmer / skeleton loader.
────────────────────────────────────────────────*/
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    width: Dp,
    height: Dp,
    shape: Shape = MoneeTokens.RadiusMd,
    baseColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    highlightColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
) {
    val shimmer = animateFloatAsState(
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, delayMillis = 500, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        )
    )
    Box(
        modifier = modifier
            .size(width, height)
            .clip(shape)
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(baseColor, highlightColor, baseColor)
                )
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.4f),
                            Color.Transparent
                        )
                    ),
                    alpha = shimmer.value
                )
        )
    }
}

/*────────────────────────────────────────────────
  Gradient primary button — hero action button.
────────────────────────────────────────────────*/
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoneePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    gradientColors: List<Color> = listOf(GenZColors.FaveMagenta, GenZColors.FavePurple),
    height: Dp = 56.dp
) {
    Box(
        modifier = modifier
            .height(height)
            .clickable(enabled = enabled && !loading, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(MoneeTokens.RadiusLg)
                .background(
                    brush = if (enabled && !loading)
                        Brush.horizontalGradient(colors = gradientColors)
                    else
                        Brush.horizontalGradient(colors = gradientColors.map { it.copy(alpha = 0.4f) })
                )
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/*────────────────────────────────────────────────
  Glass card — frosted surface for dark mode.
────────────────────────────────────────────────*/
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoneeGlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
    borderColor: Color = Color(0x33FFFFFF),
    background: Color = Color(0x88170E24)
) {
    Card(
        modifier = modifier
            .border(1.dp, borderColor, MoneeTokens.RadiusLg)
            .clip(MoneeTokens.RadiusLg),
        shape = MoneeTokens.RadiusLg,
        colors = CardDefaults.cardColors(containerColor = background)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}

/*────────────────────────────────────────────────
  Outlined secondary button — tertiary actions.
────────────────────────────────────────────────*/
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoneeSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 56.dp
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(height)
            .clip(MoneeTokens.RadiusLg),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.primary,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
        ),
        shape = MoneeTokens.RadiusLg
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = 1.5.dp,
                    color = if (enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                    shape = MoneeTokens.RadiusLg
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

/*────────────────────────────────────────────────
  Icon pill button — quick action chip with colored
  background glow.
────────────────────────────────────────────────*/
@Composable
fun MoneeActionPill(
    icon: ImageVector,
    title: String,
    subtitle: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false
) {
    Box(
        modifier = modifier
            .clickable(onClick = onClick)
            .background(
                brush = if (selected)
                    Brush.horizontalGradient(colors = listOf(color, color.copy(alpha = 0.6f)))
                else
                    Brush.horizontalGradient(colors = listOf(color.copy(alpha = 0.1f))),
                shape = MoneeTokens.RadiusPill
            )
            .border(
                width = if (selected) 1.5.dp else 0.dp,
                color = if (selected) color.copy(alpha = 0.4f) else Color.Transparent,
                shape = MoneeTokens.RadiusPill
            )
            .padding(vertical = 10.dp, horizontal = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    maxLines = 1
                )
            }
        }
    }
}

/*────────────────────────────────────────────────
  Empty state illustration.
────────────────────────────────────────────────*/
@Composable
fun MoneeEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    onPrimaryAction: (() -> Unit)? = null,
    primaryActionLabel: String? = null,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(modifier = Modifier.height(MoneeTokens.SpaceLg))
        Text(
            text = title,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(MoneeTokens.SpaceSm))
        Text(
            text = description,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
        Spacer(modifier = Modifier.height(MoneeTokens.SpaceLg))
        onPrimaryAction?.let {
            primaryActionLabel?.let { label ->
                MoneePrimaryButton(
                    text = label,
                    onClick = it,
                    modifier = Modifier
                        .fillMaxWidth()
                        .width(220.dp),
                    height = 50.dp
                )
            }
        }
    }
}

/*────────────────────────────────────────────────
  Status pill — transaction status badge.
────────────────────────────────────────────────*/
@Composable
fun MoneeStatusPill(
    status: String,
    color: Color = MaterialTheme.colorScheme.primary
) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.12f), MoneeTokens.RadiusPill)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = status.uppercase(),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

/*────────────────────────────────────────────────
  Section header — uppercase small label.
────────────────────────────────────────────────*/
@Composable
fun MoneeSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
) {
    Text(
        text = title.uppercase(),
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = color,
        modifier = modifier.padding(bottom = 8.dp)
    )
}

/*────────────────────────────────────────────────
  List divider.
────────────────────────────────────────────────*/
@Composable
fun MoneeDivider(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
) {
    HorizontalDivider(modifier = modifier, color = color)
}

/*────────────────────────────────────────────────
  Privacy toggle text — shows masked or real amount.
────────────────────────────────────────────────*/
@Composable
fun MoneeAmount(
    amount: String,
    hidden: Boolean,
    fontSize: TextUnit = 16.sp,
    weight: FontWeight = FontWeight.SemiBold,
    color: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Text(
        text = if (hidden) "••••" else amount,
        fontSize = fontSize,
        fontWeight = weight,
        color = color,
        modifier = modifier
    )
}

/*────────────────────────────────────────────────
  Floating action "Offline Shield" badge.
────────────────────────────────────────────────*/
@Composable
fun OfflineShieldBadge(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .clickable(onClick = onClick ?: {})
    ) {
        Icon(
            imageVector = Icons.Default.WifiOff,
            contentDescription = "Offline mode — no internet",
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
    }
}
