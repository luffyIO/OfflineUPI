package com.v.monee.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.telephony.SmsMessage
import android.util.Log
import com.v.monee.data.AppRepository
import com.v.monee.data.Transaction
import com.v.monee.data.TransactionStatus
import com.v.monee.data.TransactionType
import com.v.monee.data.PaymentMode
import com.v.monee.utils.formatCurrency
import kotlinx.coroutines.runBlocking
import java.util.regex.Matcher
import java.util.regex.Pattern

/**
 * SMS BroadcastReceiver — auto-detects bank debit/credit SMS and records
 * transactions locally. Runs fully on-device; no internet required.
 *
 * Detected patterns (Indian banks):
 * - Debit: "Rs 500.00 debited from A/C XX1234 on 12-Dec-26. UPI ref: ABC123"
 * - Credit: "Rs 1000.00 credited to A/C XX1234 on 12-Dec-26. UPI ref: XYZ789"
 * - UPI: "You have received ₹500 from ravi@upi (UPI ref: UPI123)"
 */
class SmsReceiver : BroadcastReceiver() {

    private companion object {
        private const val TAG = "SmsReceiver"

        // Debit pattern: amount debited from account
        private val debitPattern = Pattern.compile(
            "(?:₹|Rs\\.?|INR)\\s*([\\d,]+(?:\\.\\d{1,2})?)\\s*(?:debited|debit|withdrawn|spent|paid)",
            Pattern.CASE_INSENSITIVE
        )

        // Credit pattern: amount credited to account
        private val creditPattern = Pattern.compile(
            "(?:₹|Rs\\.?|INR)\\s*([\\d,]+(?:\\.\\d{1,2})?)\\s*(?:credited|credit|deposited|received)",
            Pattern.CASE_INSENSITIVE
        )

        // UPI receive pattern
        private val upiReceivePattern = Pattern.compile(
            "(?:received|got)\\s*(?:₹|Rs\\.?|INR)?\\s*([\\d,]+(?:\\.\\d{1,2})?)\\s*(?:from|by)\\s*([\\w@.\\-]+)",
            Pattern.CASE_INSENSITIVE
        )

        // UPI send pattern
        private val upiSendPattern = Pattern.compile(
            "(?:sent|paid|transfer\\s*₹?)\\s*(?:₹|Rs\\.?|INR)?\\s*([\\d,]+(?:\\.\\d{1,2})?)\\s*(?:to|for)\\s*([\\w@.\\-]+)",
            Pattern.CASE_INSENSITIVE
        )
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "android.provider.Telephony.SMS_RECEIVED") return

        val bundle = intent.extras ?: return
        val pdus = bundle["pdus"] as? Array<*> ?: return

        val messages = pdus.mapNotNull { pdu ->
            SmsMessage.createFromPdu(pdu as ByteArray)
        }

        val repository = AppRepository.get(context.applicationContext)

        messages.forEach { sms ->
            val body = sms.messageBody ?: ""
            val sender = sms.originatingAddress ?: "Unknown"
            val timestamp = sms.timestampMillis

            val detected = parseSms(body)
            if (detected != null) {
                try {
                    val txn = Transaction(
                        userId = "local_user",
                        recipientName = detected.payeeName,
                        recipientUpiId = detected.upiId,
                        amount = detected.amount,
                        type = detected.type,
                        status = TransactionStatus.SUCCESS,
                        paymentMode = PaymentMode.SMS,
                        timestamp = timestamp,
                        remarks = "Auto-detected from SMS ($sender)",
                        qrData = sender
                    )
                    runBlocking {
                        repository.addTransaction(txn)
                    }
                    Log.d(TAG, "Auto-recorded transaction: ${detected.type} ${formatCurrency(detected.amount)} to ${detected.payeeName}")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to record SMS transaction", e)
                }
            }
        }
    }

    private data class DetectedTransaction(
        val type: TransactionType,
        val amount: Double,
        val payeeName: String,
        val upiId: String?
    )

    private fun parseSms(body: String): DetectedTransaction? {
        val trimmed = body.trim()

        // Try debit
        val debitMatcher = debitPattern.matcher(trimmed)
        if (debitMatcher.find()) {
            val amount = debitMatcher.group(1).replace(",", "").toDoubleOrNull() ?: 0.0
            val payee = extractPayee(trimmed)
            val upiId = extractUpiId(trimmed)
            return DetectedTransaction(TransactionType.PAYMENT, amount, payee, upiId)
        }

        // Try credit
        val creditMatcher = creditPattern.matcher(trimmed)
        if (creditMatcher.find()) {
            val amount = creditMatcher.group(1).replace(",", "").toDoubleOrNull() ?: 0.0
            val payee = extractPayee(trimmed)
            val upiId = extractUpiId(trimmed)
            return DetectedTransaction(TransactionType.RECEIPT, amount, payee, upiId)
        }

        // Try UPI receive
        val upiReceiveMatcher = upiReceivePattern.matcher(trimmed)
        if (upiReceiveMatcher.find()) {
            val amount = upiReceiveMatcher.group(1).replace(",", "").toDoubleOrNull() ?: 0.0
            val payee = upiReceiveMatcher.group(2)
            return DetectedTransaction(TransactionType.RECEIPT, amount, payee, null)
        }

        // Try UPI send
        val upiSendMatcher = upiSendPattern.matcher(trimmed)
        if (upiSendMatcher.find()) {
            val amount = upiSendMatcher.group(1).replace(",", "").toDoubleOrNull() ?: 0.0
            val payee = upiSendMatcher.group(2)
            return DetectedTransaction(TransactionType.PAYMENT, amount, payee, null)
        }

        return null
    }

    private fun extractPayee(body: String): String {
        // Try to extract a name after "to" or "from"
        val patterns = listOf(
            Pattern.compile("(?:to|from|for)\\s+([A-Za-z][A-Za-z\\s]{2,20})", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:A/C|account)\\s+XX(\\d{4})", Pattern.CASE_INSENSITIVE)
        )
        for (pattern in patterns) {
            val matcher = pattern.matcher(body)
            if (matcher.find()) {
                return matcher.group(1).trim()
            }
        }
        return "Unknown"
    }

    private fun extractUpiId(body: String): String? {
        val matcher = Pattern.compile("[a-zA-Z0-9._-]+@[a-zA-Z]+", Pattern.CASE_INSENSITIVE).matcher(body)
        return if (matcher.find()) matcher.group() else null
    }
}
