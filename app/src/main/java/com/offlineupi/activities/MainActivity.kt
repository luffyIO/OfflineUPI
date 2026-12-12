package com.offlineupi.activities

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.offlineupi.data.AppRepository
import com.offlineupi.payment.PaymentProcessor
import com.offlineupi.receipt.ReceiptManager
import com.offlineupi.security.SecurityManager
import com.offlineupi.ui.screens.AppNavigation
import com.offlineupi.ui.theme.ThemeMode
import com.offlineupi.ui.theme.UberTheme

class MainActivity : ComponentActivity() {

    private val TAG = "MainActivity"

    private lateinit var repository: AppRepository
    private lateinit var paymentProcessor: PaymentProcessor
    private lateinit var receiptManager: ReceiptManager
    private lateinit var securityManager: SecurityManager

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
        Log.d(TAG, "Starting Offline UPI")

        try {
            // Initialize core components
            repository = AppRepository(this)
            paymentProcessor = PaymentProcessor(this)
            receiptManager = ReceiptManager(this)
            securityManager = SecurityManager(this)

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
            // AppNavigation owns the UberTheme wrapper so in-app theme changes apply live
            AppNavigation(
                onScanQR = {
                    // Open the camera-based QR scanner
                    startActivity(Intent(this, QRScannerActivity::class.java))
                },
                onCheckBalance = {
                    // Dial *99*3# — NPCI's USSD session runs over the voice network
                    val result = paymentProcessor.checkBalance()
                    Toast.makeText(this, result.message, Toast.LENGTH_SHORT).show()
                },
                repository = repository,
                receiptManager = receiptManager
            )
        }
    }
}
