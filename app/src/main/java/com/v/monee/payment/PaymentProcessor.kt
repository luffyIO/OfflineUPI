package com.v.monee.payment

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

    // Check account balance via USSD (*99*3#) — the NPCI session handles PIN entry
    fun checkBalance(): PaymentResult {
        return dialUssdCode(USSD_BALANCE, "Balance check initiated")
    }

    // Dial a *99# menu code (e.g. *99*3# for balance). The trailing # is
    // stripped if present and re-appended exactly once, percent-encoded,
    // so the tel: URI never contains a raw # (fragment delimiter) and
    // never ends up with a doubled terminator.
    private fun dialUssdCode(code: String, successMessage: String): PaymentResult {
        if (!hasPhonePermission()) {
            return PaymentResult(false, "Phone permission required")
        }

        return try {
            val encodedHash = Uri.encode("#")
            val ussdCode = code.trimEnd('#')
            val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$ussdCode$encodedHash"))
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK

            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE)
                == PackageManager.PERMISSION_GRANTED) {
                context.startActivity(intent)
                PaymentResult(true, successMessage, java.util.UUID.randomUUID().toString())
            } else {
                PaymentResult(false, "Call permission not granted")
            }
        } catch (e: Exception) {
            PaymentResult(false, "Failed: ${e.message}")
        }
    }

    // Validate UPI ID format
    fun isValidUpiId(upiId: String): Boolean {
        return upiId.matches(Regex("^[a-zA-Z0-9._-]+@[a-zA-Z0-9._-]+\\.[a-zA-Z]{2,}$"))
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