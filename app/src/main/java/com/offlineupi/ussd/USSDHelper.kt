package com.offlineupi.ussd

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.telephony.TelephonyManager
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class USSDHelper(private val context: Context) {

    companion object {
        // The NPCI *99# service is dialed as "tel:*99*<menu>*...*%23" —
        // the # terminator goes at the END of the code, never in the middle.
        const val USSD_CODE = "*99#"
        const val USSD_SERVICE_PREFIX = "*99"
    }

    /**
     * Initiates a USSD call for sending money
         * This uses the official NPCI *99# service for offline UPI
         */
    fun sendMoney(recipient: String, amount: String, type: String) {
        if (!checkPhonePermission()) {
            Toast.makeText(context, "Phone permission required", Toast.LENGTH_SHORT).show()
            return
        }

        // Reject anything that could alter the USSD menu path (injection via * or #)
        val safeRecipient = recipient.takeWhile { it.isLetterOrDigit() || it in "@._-" }
        val safeAmount = amount.takeWhile { it.isDigit() || it == '.' }
        if (safeRecipient != recipient || safeAmount != amount ||
            safeRecipient.isBlank() || safeAmount.isBlank()) {
            Toast.makeText(context, "Invalid characters in UPI ID or amount", Toast.LENGTH_SHORT).show()
            return
        }

        // Format the USSD code based on recipient type
        // e.g. *99*1*1*name@upi*500# (UPI ID), *99*1*2*9876543210*500# (mobile)
        val ussdCode = when (type) {
            "upi_id" -> "$USSD_SERVICE_PREFIX*1*1*$safeRecipient*$safeAmount#"
            "mobile" -> "$USSD_SERVICE_PREFIX*1*2*$safeRecipient*$safeAmount#"
            else -> USSD_CODE
        }

        dialUssd(ussdCode)
    }

    /**
     * Check account balance via USSD
     */
    fun checkBalance() {
        if (!checkPhonePermission()) {
            Toast.makeText(context, "Phone permission required", Toast.LENGTH_SHORT).show()
            return
        }

        // *99*3# is typically for balance check
        dialUssd("$USSD_SERVICE_PREFIX*3#")
    }

    /**
     * Change UPI PIN via USSD
     */
    fun changeUPIPin() {
        if (!checkPhonePermission()) {
            Toast.makeText(context, "Phone permission required", Toast.LENGTH_SHORT).show()
            return
        }

        // *99*7# is typically for PIN management
        dialUssd("$USSD_SERVICE_PREFIX*7#")
    }

    /**
     * View UPI profile via USSD
     */
    fun viewProfile() {
        if (!checkPhonePermission()) {
            Toast.makeText(context, "Phone permission required", Toast.LENGTH_SHORT).show()
            return
        }

        dialUssd("$USSD_SERVICE_PREFIX*4#")
    }

    /**
     * Dial the USSD code. Codes like *99*3# become tel:*99*3%23 — the # is
     * percent-encoded as a whole; the code itself never contains a mid-code #.
     */
    private fun dialUssd(ussdCode: String) {
        try {
            val encodedHash = Uri.encode("#")
            val ussdUri = ussdCode.replace("#", encodedHash)
            
            val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$ussdUri"))
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) 
                == PackageManager.PERMISSION_GRANTED) {
                context.startActivity(intent)
                Toast.makeText(context, "USSD session started", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Call permission not granted", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Failed to dial USSD: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
    
    /**
     * Check if phone permission is granted
     */
    private fun checkPhonePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    /**
     * Check if device supports telephony
     */
    fun isTelephonySupported(): Boolean {
        val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        return telephonyManager?.phoneType != TelephonyManager.PHONE_TYPE_NONE
    }
    
    /**
     * Get formatted USSD help text
     */
    fun getUssdHelpText(): String {
        return """
            USSD Menu Options:
            
            *99*1*1# - Send money (UPI ID)
            *99*1*2# - Send money (Mobile)
            *99*1*3# - Send money (Account + IFSC)
            *99*2# - Receive money
            *99*3# - Check balance
            *99*4# - My profile
            *99*5# - Pending requests
            *99*6# - Transaction history
            *99*7# - UPI PIN
            *99*8# - Service area change
            
            Note: Your mobile number must be registered with your bank for UPI.
        """.trimIndent()
    }
}