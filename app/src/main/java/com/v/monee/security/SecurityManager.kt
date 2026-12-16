package com.v.monee.security

import android.content.Context
import android.os.Build
import android.util.Base64
import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.google.gson.Gson
import com.v.monee.data.SecuritySettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.security.KeyStore
import java.security.SecureRandom
import java.util.*
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

class SecurityManager(private val context: Context) {

    private val biometricManager = BiometricManager.from(context)
    private val securePrefs = context.getSharedPreferences("security_prefs", Context.MODE_PRIVATE)
    private val rateLimitPrefs = context.getSharedPreferences("rate_limit_prefs", Context.MODE_PRIVATE)

    private val _securitySettings = MutableStateFlow(SecuritySettings())
    val securitySettings: StateFlow<SecuritySettings> = _securitySettings

    private val fraudPatterns = FraudPatternDetector()
    private val transactionHistory = mutableListOf<TransactionPattern>()

    // Rate limiting for payment attempts - persisted to survive app restarts
    private val paymentAttempts = mutableListOf<Long>()

    init {
        loadPaymentAttempts()
    }

    companion object {
        private const val TAG = "SecurityManager"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val SIGNING_KEY_ALIAS = "offline_upi_tx_signing_key"
        private const val AES_MODE = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH = 128
        private const val PBKDF2_ITERATIONS = 120_000
        private const val PBKDF2_KEY_BITS = 256
        private const val MAX_DAILY_AMOUNT = 100000.0
        private const val MAX_HOURLY_TRANSACTIONS = 10
        private const val VELOCITY_CHECK_WINDOW = 60 * 60 * 1000 // 1 hour
        private const val MAX_ATTEMPTS_PER_MINUTE = 5
        private const val ATTEMPT_WINDOW_MS = 60 * 1000 // 1 minute
        private const val ATTEMPTS_KEY = "payment_attempts_json"
    }
    
    fun canUseBiometric(): Boolean {
        return when (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS -> true
            else -> false
        }
    }

    fun isRooted(): Boolean {
        return checkRootBuildTags() || checkRootPaths() || checkRootWhichSu()
    }

    private fun checkRootBuildTags(): Boolean {
        val buildTags = android.os.Build.TAGS
        return buildTags != null && buildTags.contains("test-keys")
    }

    private fun checkRootPaths(): Boolean {
        val suPaths = listOf(
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/data/local/su"
        )
        return suPaths.any { java.io.File(it).exists() }
    }

    private fun checkRootWhichSu(): Boolean {
        return try {
            val process = java.lang.Runtime.getRuntime().exec("which su")
            process.waitFor() == 0
        } catch (e: Exception) {
            false
        }
    }
    
    fun authenticateWithBiometric(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(context)
        
        val biometricPrompt = BiometricPrompt(activity, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }
                
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    onError(errString.toString())
                }
                
                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("Authentication failed")
                }
            })
        
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Authenticate")
            .setSubtitle("Use your biometric credential")
            .setNegativeButtonText("Cancel")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()
        
        biometricPrompt.authenticate(promptInfo)
    }
    
    fun verifyPin(enteredPin: String): Boolean {
        val storedPinHash = securePrefs.getString("pin_hash", null)
        return storedPinHash != null && hashPin(enteredPin) == storedPinHash
    }
    
    fun setPin(newPin: String) {
        securePrefs.edit()
            .putString("pin_hash", hashPin(newPin))
            .putLong("pin_set_at", System.currentTimeMillis())
            .apply()
    }
    
    fun isTransactionSuspicious(
        amount: Double,
        recipient: String
    ): SuspiciousCheckResult {
        val currentTime = System.currentTimeMillis()

        // Rate limiting: check payment attempts per minute
        if (!checkRateLimit(currentTime)) {
            return SuspiciousCheckResult(
                isSuspicious = true,
                riskScore = 0.95f,
                reason = "Too many payment attempts. Please wait before trying again."
            )
        }

        val oneHourAgo = currentTime - VELOCITY_CHECK_WINDOW
        
        // Check velocity - too many transactions in short time
        val recentTransactions = transactionHistory.count { it.timestamp > oneHourAgo }
        if (recentTransactions >= MAX_HOURLY_TRANSACTIONS) {
            return SuspiciousCheckResult(
                isSuspicious = true,
                riskScore = 0.9f,
                reason = "Too many transactions in the last hour"
            )
        }
        
        // Check daily limit
        val todaySpent = calculateTodaySpending()
        if (todaySpent + amount >= MAX_DAILY_AMOUNT) {
            return SuspiciousCheckResult(
                isSuspicious = true,
                riskScore = 0.8f,
                reason = "Daily limit exceeded"
            )
        }
        
        // Check for unusual amount patterns
        if (isUnusualAmount(amount)) {
            return SuspiciousCheckResult(
                isSuspicious = true,
                riskScore = 0.7f,
                reason = "Unusual transaction amount"
            )
        }
        
        // Check for new/unusual recipient
        if (isNewRecipient(recipient)) {
            return SuspiciousCheckResult(
                isSuspicious = amount > 10000,
                riskScore = 0.6f,
                reason = "New recipient with high amount"
            )
        }
        
        // Check fraud patterns
        val fraudScore = fraudPatterns.analyze(amount, currentTime)
        if (fraudScore > 0.7f) {
            return SuspiciousCheckResult(
                isSuspicious = true,
                riskScore = fraudScore,
                reason = "Matches known fraud patterns"
            )
        }
        
        return SuspiciousCheckResult(isSuspicious = false, riskScore = 0.1f)
    }
    
    fun recordTransaction(amount: Double, recipient: String, timestamp: Long) {
        transactionHistory.add(TransactionPattern(amount, recipient, timestamp))

        // Keep only last 100 transactions
        if (transactionHistory.size > 100) {
            transactionHistory.removeAt(0)
        }
    }

    // Record a payment attempt for rate limiting (persisted)
    fun recordPaymentAttempt() {
        val currentTime = System.currentTimeMillis()
        paymentAttempts.add(currentTime)

        // Clean old attempts outside the window
        val cutoff = currentTime - ATTEMPT_WINDOW_MS
        paymentAttempts.removeIf { it < cutoff }

        // Persist to SharedPreferences
        savePaymentAttempts()
    }

    // Check if we're within rate limits
    private fun checkRateLimit(currentTime: Long): Boolean {
        val cutoff = currentTime - ATTEMPT_WINDOW_MS
        paymentAttempts.removeIf { it < cutoff }
        return paymentAttempts.size < MAX_ATTEMPTS_PER_MINUTE
    }

    private fun loadPaymentAttempts() {
        val json = rateLimitPrefs.getString(ATTEMPTS_KEY, "[]")
        try {
            val list = com.google.gson.Gson().fromJson(json, Array<Long>::class.java).toMutableList()
            val cutoff = System.currentTimeMillis() - ATTEMPT_WINDOW_MS
            paymentAttempts.addAll(list.filter { it > cutoff })
        } catch (e: Exception) {
            // Ignore corrupt data
        }
    }

    private fun savePaymentAttempts() {
        val json = com.google.gson.Gson().toJson(paymentAttempts)
        rateLimitPrefs.edit().putString(ATTEMPTS_KEY, json).apply()
    }

    fun generateTransactionSignature(
        transactionId: String,
        amount: Double,
        timestamp: Long,
        recipient: String
    ): String {
        val data = "$transactionId|$amount|$timestamp|$recipient"
        val key = getOrCreateSigningKey()
        return signData(data, key)
    }

    fun verifyTransactionSignature(
        signature: String,
        transactionId: String,
        amount: Double,
        timestamp: Long,
        recipient: String
    ): Boolean {
        val data = "$transactionId|$amount|$timestamp|$recipient"
        val key = getOrCreateSigningKey()
        return try {
            verifySignature(data, signature, key)
        } catch (e: Exception) {
            false
        }
    }

    private fun hashPin(pin: String): String {
        val saltString = securePrefs.getString("pin_salt", null) ?: generateSalt()
        val salt = Base64.decode(saltString, Base64.DEFAULT)
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hash = factory.generateSecret(spec).encoded
        return Base64.encodeToString(hash, Base64.NO_WRAP)
    }

    private fun generateSalt(): String {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val saltString = Base64.encodeToString(salt, Base64.NO_WRAP)
        securePrefs.edit().putString("pin_salt", saltString).apply()
        return saltString
    }

    private fun getOrCreateSigningKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

        if (!keyStore.containsAlias(SIGNING_KEY_ALIAS)) {
            val keyGenerator = KeyGenerator.getInstance(
                "AES",
                ANDROID_KEYSTORE
            )
            val builder = android.security.keystore.KeyGenParameterSpec.Builder(
                SIGNING_KEY_ALIAS,
                android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or
                android.security.keystore.KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
             .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
             .setKeySize(256)
             .build()

            keyGenerator.init(builder)
            keyGenerator.generateKey()
        }

        return (keyStore.getEntry(SIGNING_KEY_ALIAS, null) as KeyStore.SecretKeyEntry).secretKey
    }

    private fun signData(data: String, key: SecretKey): String {
        val cipher = Cipher.getInstance(AES_MODE)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val encrypted = cipher.doFinal(data.toByteArray())

        val combined = iv + encrypted
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun verifySignature(data: String, signature: String, key: SecretKey): Boolean {
        return try {
            val combined = Base64.decode(signature, Base64.DEFAULT)
            val iv = combined.sliceArray(0 until 12)
            val encrypted = combined.sliceArray(12 until combined.size)

            val cipher = Cipher.getInstance(AES_MODE)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH, iv))
            val decrypted = String(cipher.doFinal(encrypted))

            decrypted == data
        } catch (e: Exception) {
            false
        }
    }

    private fun calculateTodaySpending(): Double {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        val startOfDay = calendar.timeInMillis

        return transactionHistory
            .filter { it.timestamp >= startOfDay }
            .sumOf { it.amount }
    }

    private fun isUnusualAmount(amount: Double): Boolean {
        if (transactionHistory.isEmpty()) return amount > 50000

        val avgAmount = transactionHistory.map { it.amount }.average()
        val threshold = avgAmount * 5 // 5x average is unusual

        return amount > threshold
    }

    private fun isNewRecipient(recipient: String): Boolean {
        return transactionHistory.none { it.recipient == recipient }
    }

    fun clearSecurityData() {
        securePrefs.edit().clear().apply()
        transactionHistory.clear()
    }
}

data class SuspiciousCheckResult(
    val isSuspicious: Boolean,
    val riskScore: Float,
    val reason: String? = null
)

private data class TransactionPattern(
    val amount: Double,
    val recipient: String,
    val timestamp: Long
)

private class FraudPatternDetector {
    
    private val velocityThreshold = 5 // transactions per hour
    private val amountThreshold = 50000.0
    
    fun analyze(amount: Double, timestamp: Long): Float {
        var riskScore = 0.0f
        
        // High amount risk
        if (amount > amountThreshold) {
            riskScore += 0.3f
        }
        
        // Round number risk (fraudsters often use round numbers)
        if (amount % 1000 == 0.0 && amount > 10000) {
            riskScore += 0.2f
        }
        
        // Time-based risk (unusual hours)
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = timestamp
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        if (hour in 0..5) {
            riskScore += 0.2f
        }
        
        return riskScore.coerceIn(0.0f, 1.0f)
    }
}