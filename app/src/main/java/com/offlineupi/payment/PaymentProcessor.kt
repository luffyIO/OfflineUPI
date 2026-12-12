package com.offlineupi.payment

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat

class PaymentProcessor(private val context: Context) {

    data class PaymentResult(
        val success: Boolean,
        val message: String,
        val transactionId: String? = null
    )

    // Initiate USSD payment
    fun initiateUssdPayment(recipient: String, amount: String): PaymentResult {
        if (!hasPhonePermission()) {
            return PaymentResult(false, "Phone permission required")
        }

        return try {
            val encodedHash = Uri.encode("#")
            val ussdCode = "*99*1*1*${recipient}*${amount}${encodedHash}"
            val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$ussdCode"))
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK

            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE)
                == PackageManager.PERMISSION_GRANTED) {
                context.startActivity(intent)
                PaymentResult(true, "USSD initiated", java.util.UUID.randomUUID().toString())
            } else {
                PaymentResult(false, "Call permission not granted")
            }
        } catch (e: Exception) {
            PaymentResult(false, "Failed: ${e.message}")
        }
    }

    // Initiate basic USSD session
    fun initiateBasicUssd(): PaymentResult {
        if (!hasPhonePermission()) {
            return PaymentResult(false, "Phone permission required")
        }

        return try {
            val encodedHash = Uri.encode("#")
            val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:*99${encodedHash}"))
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK

            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE)
                == PackageManager.PERMISSION_GRANTED) {
                context.startActivity(intent)
                PaymentResult(true, "USSD menu opened")
            } else {
                PaymentResult(false, "Call permission not granted")
            }
        } catch (e: Exception) {
            PaymentResult(false, "Failed: ${e.message}")
        }
    }

    // Check if UPI app is available
    fun checkUpiAppAvailability(): Boolean {
        val uri = Uri.parse("upi://pay")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        return intent.resolveActivity(context.packageManager) != null
    }

    // Open UPI payment via installed app
    fun initiateUpiPayment(upiId: String, amount: String, note: String): PaymentResult {
        return try {
            val uri = Uri.parse("upi://pay?pa=$upiId&am=$amount&tn=$note&cu=INR")
            val intent = Intent(Intent.ACTION_VIEW, uri)

            if (intent.resolveActivity(context.packageManager) != null) {
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                context.startActivity(intent)
                PaymentResult(true, "UPI app opened", java.util.UUID.randomUUID().toString())
            } else {
                PaymentResult(false, "No UPI app installed")
            }
        } catch (e: Exception) {
            PaymentResult(false, "Failed: ${e.message}")
        }
    }

    // Validate UPI ID format
    fun isValidUpiId(upiId: String): Boolean {
        return upiId.matches(Regex("^[a-zA-Z0-9._-]+@[a-zA-Z]+$"))
    }

    // Validate phone number
    fun isValidPhoneNumber(phone: String): Boolean {
        return phone.matches(Regex("^[0-9]{10}$"))
    }

    // Validate amount
    fun isValidAmount(amount: String): Boolean {
        return try {
            val value = amount.toDouble()
            value > 0 && value <= 100000 // Max 1 lakh per transaction
        } catch (e: NumberFormatException) {
            false
        }
    }

    private fun hasPhonePermission(): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
    }

    companion object {
        // USSD Codes reference
        const val USSD_BALANCE = "*99*3#"
        const val USSD_CHANGE_PIN = "*99*7#"
        const val USSD_SEND_MONEY_UPID = "*99*1*1#"
        const val USSD_SEND_MONEY_PHONE = "*99*1*2#"
        const val USSD_SEND_MONEY_ACCOUNT = "*99*1*3#"
        const val USSD_REQUEST_MONEY = "*99*2#"
        const val USSD_PROFILE = "*99*4#"
        const val USSD_PENDING_REQUESTS = "*99*5#"
        const val USSD_TRANSACTIONS = "*99*6#"
    }
}