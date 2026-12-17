package com.v.monee.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v.monee.security.SecurityManager as MoneeSecurityManager
import com.v.monee.ui.kit.*
import kotlinx.coroutines.launch

/** First-run onboarding — explains offline UPI *99#, SIM requirement,
  and sets up the app PIN. Shown only once unless the user resets data. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    securityManager: MoneeSecurityManager,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Slide state: 0 = welcome, 1 = how it works, 2 = pin setup
    var slide by remember { mutableIntStateOf(0) }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }

    val slideAnimation by animateFloatAsState(
        targetValue = slide.toFloat(),
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
    )

    val slides = listOf(
        OnboardingSlide(
            title = "Pay anyone, anywhere.",
            subtitle = "Even with zero internet.",
            body = "Monee uses NPCI's *99# USSD service over the cellular voice network. Payments work where data drops out.",
            icon = Icons.Default.WifiOff,
            color = Color(0xFFFF0055)
        ),
        OnboardingSlide(
            title = "Offline by design.",
            subtitle = "No internet permission.",
            body = "Payments run over the *99# USSD voice channel. No network socket is ever opened by this app.",
            icon = Icons.Default.Security,
            color = Color(0xFF7000FF)
        ),
        OnboardingSlide(
            title = "Set your PIN.",
            subtitle = "Protect your payments.",
            body = "PIN is hashed with PBKDF2 (120k iterations) and stored on this device only. Required before every payment.",
            icon = Icons.Default.Lock,
            color = Color(0xFF00D2FF)
        )
    )

    val currentSlide = slides[slide]

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        // Progress indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slides.indices.forEach { index ->
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (index <= slide) currentSlide.color
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                        )
                        .animateContentSize(
                            animationSpec = tween(durationMillis = 300)
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Slide content with slide animation
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .offset(x = (-slideAnimation * 300).dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(currentSlide.color.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = currentSlide.icon,
                        contentDescription = null,
                        tint = currentSlide.color,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(modifier = Modifier.height(32.dp))
                Text(
                    text = currentSlide.title,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = currentSlide.subtitle,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = currentSlide.color,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = currentSlide.body,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 40.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // PIN setup slide (slide 2)
        if (slide == 2) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 40.dp)
            ) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { 
                        val digits = it.filter { it.isDigit() }
                        pin = digits.take(4)
                        // Only show error if user typed more than 4 digits AND pin is not yet 4
                        if (digits.length > 4 && pin.length < 4) {
                            pinError = "PIN must be exactly 4 digits"
                        } else {
                            pinError = ""
                        }
                    },
                    label = { Text("Enter 4-digit PIN") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { confirmPin = it.filter { it.isDigit() }.take(4) },
                    label = { Text("Confirm PIN") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    shape = RoundedCornerShape(12.dp)
                )
                if (pinError.isNotEmpty()) {
                    Text(
                        text = pinError,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }
        }

        // Bottom actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (slide > 0) {
                MoneeSecondaryButton(
                    text = "Back",
                    onClick = { slide = slide - 1 },
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
            }

            val isLastSlide = slide == slides.lastIndex
            val canProceed = when {
                slide == 2 -> pin.isNotEmpty() && pin == confirmPin && pin.length == 4
                else -> true
            }

            MoneePrimaryButton(
                text = if (isLastSlide) "Get Started" else "Next",
                onClick = {
                    if (slide == 2) {
                        if (pin.length != 4) {
                            pinError = "PIN must be 4 digits"
                            return@MoneePrimaryButton
                        }
                        if (pin != confirmPin) {
                            pinError = "PINs do not match"
                            return@MoneePrimaryButton
                        }
                        scope.launch {
                            securityManager.setPin(pin)
                        }
                    }
                    if (isLastSlide) {
                        context.getSharedPreferences("onboarding", android.content.Context.MODE_PRIVATE)
                            .edit()
                            .putBoolean("completed", true)
                            .apply()
                        onComplete()
                    } else {
                        slide = slide + 1
                    }
                },
                enabled = canProceed,
                icon = if (isLastSlide) Icons.Filled.ArrowForward else null,
                modifier = Modifier.weight(1f)
            )
        }

        // Skip on first two slides only
        if (slide < 2) {
            Spacer(modifier = Modifier.height(12.dp))
            TextButton(
                onClick = {
                    context.getSharedPreferences("onboarding", android.content.Context.MODE_PRIVATE)
                        .edit()
                        .putBoolean("completed", true)
                        .apply()
                    onComplete()
                }
            ) {
                Text("Skip setup", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

private data class OnboardingSlide(
    val title: String,
    val subtitle: String,
    val body: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val color: Color
)
