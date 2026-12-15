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

/**
 * App lock / biometric gate. Shown before the main app if the user has
 * enabled app lock. Supports biometric (fingerprint/face) and PIN fallback.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLockScreen(
    securityManager: MoneeSecurityManager,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var isUnlocking by remember { mutableStateOf(false) }
    var biometricAvailable by remember { mutableStateOf(securityManager.canUseBiometric()) }
    var useBiometric by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        biometricAvailable = securityManager.canUseBiometric()
    }

    fun attemptUnlock() {
        if (pin.length < 4) {
            error = "Enter your 4-digit PIN"
            return
        }
        isUnlocking = true
        if (securityManager.verifyPin(pin)) {
            error = ""
            isUnlocking = false
            onUnlock()
        } else {
            isUnlocking = false
            error = "Incorrect PIN"
            pin = ""
        }
    }

    fun attemptBiometric() {
        securityManager.authenticateWithBiometric(
            activity = context as androidx.fragment.app.FragmentActivity,
            onSuccess = {
                error = ""
                onUnlock()
            },
            onError = { msg ->
                error = msg
                useBiometric = false // fall back to PIN
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Unlock",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
            Text(
                text = "Welcome back to Monee",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Unlock to access your payments",
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))

            // Biometric button
            if (biometricAvailable && useBiometric) {
                MoneePrimaryButton(
                    text = "Use Biometric",
                    onClick = { attemptBiometric() },
                    icon = Icons.Default.Fingerprint,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    gradientColors = listOf(Color(0xFF00D2FF), Color(0xFF7000FF)),
                    loading = isUnlocking
                )
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = { useBiometric = false }
                ) {
                    Text("Use PIN instead", style = MaterialTheme.typography.labelSmall)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            // PIN entry
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (error.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = error,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // PIN dots
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    repeat(4) { index ->
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (index < pin.length) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                                )
                                .animateContentSize(
                                    animationSpec = tween(durationMillis = 200)
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter { it.isDigit() }.take(4)
                        if (pin.length == 4) attemptUnlock()
                    },
                    label = { Text("") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp)
                        .background(Color.Transparent),
                    shape = RoundedCornerShape(12.dp),
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 0.sp,
                        color = Color.Transparent
                    )
                )
            }
        }
    }
}
