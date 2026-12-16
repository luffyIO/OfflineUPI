package com.v.monee.activities

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import com.v.monee.data.AppRepository
import com.v.monee.payment.PaymentProcessor
import com.v.monee.receipt.ReceiptManager
import com.v.monee.security.SecurityManager as MoneeSecurityManager
import com.v.monee.ui.screens.AppLockScreen
import com.v.monee.ui.screens.AppNavigation
import com.v.monee.ui.screens.OnboardingScreen
import com.v.monee.ui.theme.CredThemeMode
import com.v.monee.ui.theme.CredTheme

class MainActivity : ComponentActivity() {

    private val TAG = "MainActivity"

    private lateinit var repository: AppRepository
    private lateinit var paymentProcessor: PaymentProcessor
    private lateinit var receiptManager: ReceiptManager
    private lateinit var securityManager: MoneeSecurityManager

    private val requiredPermissions = arrayOf(
        Manifest.permission.CALL_PHONE,
        Manifest.permission.CAMERA
    )

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        Log.d(TAG, "Permission results: $permissions")
        initializeApp()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Prevent screenshots on all screens (banking app security)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

        Log.d(TAG, "Starting Monee (Offline UPI)")

        try {
            // Initialize core components
            repository = AppRepository(this)
            paymentProcessor = PaymentProcessor(this)
            receiptManager = ReceiptManager(this)
            securityManager = MoneeSecurityManager(this)

            // Block rooted devices
            if (securityManager.isRooted()) {
                Toast.makeText(this, "Rooted device detected. Monee cannot run on rooted devices.", Toast.LENGTH_LONG).show()
                finish()
                return
            }

            // Check permissions
            if (checkPermissions()) {
                initializeApp()
            } else {
                permissionLauncher.launch(requiredPermissions)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error starting app", e)
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun checkPermissions(): Boolean {
        return requiredPermissions.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun initializeApp() {
        setContent {
                CredTheme(
                    themeMode = CredThemeMode.DARK
                ) {
                    AppBootstrapper(
                        securityManager = securityManager,
                        repository = repository,
                        receiptManager = receiptManager,
                        onScanQR = {
                            startActivity(Intent(this@MainActivity, QRScannerActivity::class.java))
                        },
                        onCheckBalance = {
                            val result = paymentProcessor.checkBalance()
                            Toast.makeText(this@MainActivity, result.message, Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
    }
}

/**
 * Bootstrapper that manages the launch flow:
 * 1. Onboarding (first run only)
 * 2. App Lock (if PIN is set and app lock enabled)
 * 3. Main App Navigation
 *
 * Uses state-based rendering so all @Composable calls stay in composable context.
 */
@Composable
private fun AppBootstrapper(
    securityManager: MoneeSecurityManager,
    repository: AppRepository,
    receiptManager: ReceiptManager,
    onScanQR: () -> Unit,
    onCheckBalance: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current

    // Persisted flags
    val prefs = remember {
        context.getSharedPreferences("app_state", android.content.Context.MODE_PRIVATE)
    }
    var onboardingComplete by remember { mutableStateOf(prefs.getBoolean("onboarding_completed", false)) }
    var appLockEnabled by remember { mutableStateOf(prefs.getBoolean("app_lock_enabled", false)) }
    var unlocked by remember { mutableStateOf(false) }

    // Show content based on state — all branches are @Composable
    when {
        !onboardingComplete -> {
            OnboardingScreen(
                securityManager = securityManager,
                onComplete = {
                    onboardingComplete = true
                    prefs.edit().putBoolean("onboarding_completed", true).apply()
                }
            )
        }

        appLockEnabled && !unlocked -> {
            AppLockScreen(
                securityManager = securityManager,
                onUnlock = {
                    unlocked = true
                    prefs.edit().putBoolean("app_lock_enabled", true).apply()
                }
            )
        }

        else -> {
            AppNavigation(
                onScanQR = onScanQR,
                onCheckBalance = onCheckBalance,
                repository = repository,
                receiptManager = receiptManager,
                securityManager = securityManager
            )
        }
    }
}
