package com.v.monee.ui.screens

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Snackbar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Shield
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Floating Offline Shield - A FAB that toggles between online and offline modes.
 * - Shows a shield icon that changes color based on internet state
 * - Tapping opens the native Settings panel for quick Wi-Fi/Cellular toggle
 * - When "Offline Mode" is active, the app shows a subtle banner reminding the user
 *   the app is running without internet.
 *
 * Usage: Place inside Scaffold's content or within individual screens.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FloatingOfflineShield(
    modifier: Modifier = Modifier,
    isOfflineMode: Boolean = false,
    onOfflineModeChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val isConnected by rememberConnectivityState()

    // Launcher to open Internet Connectivity Settings panel (Android 10+)
    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        // After returning from settings, re-check connectivity
        val newConnected = checkConnectivity(context)
        onOfflineModeChange(!newConnected)
    }

    // Animation value for the slash icon
    val slashAlpha = remember { Animatable(0f) }

    LaunchedEffect(isOfflineMode, isConnected) {
        slashAlpha.animateTo(
            targetValue = if (isOfflineMode || !isConnected) 1f else 0f,
            animationSpec = tween(durationMillis = 300)
        )
    }

    var showingBanner by remember { mutableStateOf(false) }

    LaunchedEffect(isOfflineMode) {
        if (isOfflineMode) showingBanner = true
        else showingBanner = false
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Offline banner - subtle reminder
        if (showingBanner) {
            OfflineBanner(
                onDismiss = { showingBanner = false }
            )
        }

        // Main FAB
        FloatingActionButton(
            onClick = {
                val currentOffline = isOfflineMode || !isConnected
                if (currentOffline) {
                    // Already offline - open settings to enable connection
                    val settingsIntent = Intent().apply {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            action = Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                        } else {
                            action = Settings.ACTION_WIFI_SETTINGS
                        }
                    }
                    settingsLauncher.launch(settingsIntent)
                } else {
                    // Online - enable offline mode
                    onOfflineModeChange(true)
                    // Open settings to disable connection
                    val settingsIntent = Intent().apply {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            action = Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                        } else {
                            action = Settings.ACTION_WIRELESS_SETTINGS
                        }
                    }
                    settingsLauncher.launch(settingsIntent)
                }
            },
            containerColor = if (isOfflineMode || !isConnected) Color(0xFFEF4444) else MaterialTheme.colorScheme.primary,
            contentColor = Color.White
        ) {
            // Shield icon with slash when offline
            Box(
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = if (isOfflineMode || !isConnected) "Offline Mode On" else "Enable Offline Mode",
                    modifier = Modifier.size(24.dp)
                )
                // Slash overlay when offline
                if (isOfflineMode || !isConnected) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Airplane mode indicator",
                        tint = Color.White,
                        modifier = Modifier
                            .size(16.dp)
                            .alpha(slashAlpha.value)
                    )
                }
            }
        }
    }
}

/**
 * Remembered connectivity state using NetworkCallback
 */
@Composable
fun rememberConnectivityState(): State<Boolean> {
    val context = LocalContext.current
    val networkCallback = remember { ConnectivityCallback() }

    DisposableEffect(Unit) {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        connectivityManager.registerNetworkCallback(request, networkCallback)
        onDispose {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        }
    }

    return networkCallback.isConnected
}

private class ConnectivityCallback : ConnectivityManager.NetworkCallback() {
    private val _isConnected = MutableStateFlow(false)
    private val _state = mutableStateOf(false)

    val isConnected: State<Boolean>
        get() = _state

    override fun onAvailable(network: Network) {
        _isConnected.value = true
        _state.value = true
    }

    override fun onLost(network: Network) {
        _isConnected.value = false
        _state.value = false
    }
}

private fun checkConnectivity(context: Context): Boolean {
    val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        val network = connectivityManager.activeNetwork
        val capabilities = connectivityManager.getNetworkCapabilities(network)
        capabilities != null &&
                (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR))
    } else {
        @Suppress("DEPRECATION")
        connectivityManager.activeNetworkInfo?.isConnected == true
    }
}

/**
 * Offline Mode Banner - Appears when app is in offline-only mode
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineBanner(onDismiss: () -> Unit) {
    var visible by remember { mutableStateOf(true) }

    if (visible) {
        LaunchedEffect(Unit) {
            // Auto-dismiss after 5 seconds, or user can swipe
        }

        Snackbar(
            modifier = Modifier.padding(16.dp),
            action = {
                TextButton(onClick = { onDismiss(); visible = false }) {
                    Text("×", color = MaterialTheme.colorScheme.onSurface)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Text(
                text = "Offline Shield Active • Internet connection disabled",
                fontSize = 14.sp
            )
        }
    }
}