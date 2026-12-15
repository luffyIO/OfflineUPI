package com.v.monee.ussd

import androidx.compose.ui.graphics.Color
import com.v.monee.data.TransactionStatus
import com.v.monee.utils.formatCurrency

/**
 * Parses raw USSD session response text to extract balance, transaction status,
 * and other fields. Since third-party Android apps cannot programmatically read
 * USSD session responses (system restriction), this parser handles text that the
 * user pastes from the USSD session — e.g. from a screenshot transcription or
 * manual copy-paste.
 *
 * Supported bank response formats (Indian banks via *99#):
 *   - "Your available balance is Rs 12,345.67"
 *   - "A/C XX1234 bal: ₹50,000.00"
 *   - "Transaction successful. Rs 500.00 debited. Ref: UPI123456"
 *   - "Payment failed. Insufficient balance. Ref: UPI789"
 */
object UssdResponseParser {

    data class ParsedResponse(
        val type: ResponseType,
        val amount: Double? = null,
        val balance: Double? = null,
        val reference: String? = null,
        val status: TransactionStatus = TransactionStatus.PENDING,
        val payee: String? = null,
        val remarks: String? = null,
        val confidence: Float = 0.0f,
        val rawText: String = ""
    )

    enum class ResponseType {
        BALANCE_CHECK,
        PAYMENT_SUCCESS,
        PAYMENT_FAILED,
        PAYMENT_PENDING,
        UNKNOWN
    }

    private val balancePatterns = listOf(
        // "Your available balance is Rs 12,345.67"
        java.util.regex.Pattern.compile(
            "(?:available balance|balance|bal|avail bal)[^\\d]*([\\d,]+(?:\\.\\d{1,2})?)",
            java.util.regex.Pattern.CASE_INSENSITIVE
        ),
        // "₹50,000.00"
        java.util.regex.Pattern.compile(
            "(?:₹|Rs\\.?|INR)\\s*([\\d,]+(?:\\.\\d{1,2})?)",
            java.util.regex.Pattern.CASE_INSENSITIVE
        )
    )

    private val successPatterns = listOf(
        java.util.regex.Pattern.compile(
            "(?:success|successful|credited|completed|done)",
            java.util.regex.Pattern.CASE_INSENSITIVE
        )
    )

    private val failedPatterns = listOf(
        java.util.regex.Pattern.compile(
            "(?:fail|failed|declined|insufficient|error|invalid|cancel)",
            java.util.regex.Pattern.CASE_INSENSITIVE
        )
    )

    private val pendingPatterns = listOf(
        java.util.regex.Pattern.compile(
            "(?:pending|processing|in progress|awaiting)",
            java.util.regex.Pattern.CASE_INSENSITIVE
        )
    )

    private val refPattern = java.util.regex.Pattern.compile(
        "(?:ref|reference|txn|transaction|upi)[^\\w]*([A-Z0-9]{6,})",
        java.util.regex.Pattern.CASE_INSENSITIVE
    )

    /**
     * Parse raw USSD response text and return structured data.
     */
    fun parse(rawText: String): ParsedResponse {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            return ParsedResponse(ResponseType.UNKNOWN, rawText = trimmed)
        }

        val lower = trimmed.lowercase()

        // Determine response type
        val type = when {
            pendingPatterns.any { it.matcher(lower).find() } -> ResponseType.PAYMENT_PENDING
            failedPatterns.any { it.matcher(lower).find() } -> ResponseType.PAYMENT_FAILED
            successPatterns.any { it.matcher(lower).find() } -> ResponseType.PAYMENT_SUCCESS
            balancePatterns.any { it.matcher(lower).find() } -> ResponseType.BALANCE_CHECK
            else -> ResponseType.UNKNOWN
        }

        // Extract amount
        val amount = extractAmount(trimmed)

        // Extract balance (for balance check responses)
        var balance: Double? = null
        if (type == ResponseType.BALANCE_CHECK) {
            balance = amount
        }

        // Extract reference
        val refMatcher = refPattern.matcher(trimmed)
        val reference = if (refMatcher.find()) refMatcher.group(1) else null

        // Determine transaction status
        val status = when (type) {
            ResponseType.PAYMENT_SUCCESS -> TransactionStatus.SUCCESS
            ResponseType.PAYMENT_FAILED -> TransactionStatus.FAILED
            ResponseType.PAYMENT_PENDING -> TransactionStatus.PENDING
            else -> TransactionStatus.PENDING
        }

        // Calculate confidence
        val confidence = calculateConfidence(type, amount, reference, trimmed)

        return ParsedResponse(
            type = type,
            amount = amount,
            balance = balance,
            reference = reference,
            status = status,
            confidence = confidence,
            rawText = trimmed
        )
    }

    private fun extractAmount(text: String): Double? {
        for (pattern in balancePatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                val raw = matcher.group(1).replace(",", "")
                return raw.toDoubleOrNull()
            }
        }
        return null
    }

    private fun calculateConfidence(
        type: ResponseType,
        amount: Double?,
        reference: String?,
        text: String
    ): Float {
        var score = 0.0f
        if (type != ResponseType.UNKNOWN) score += 0.3f
        if (amount != null) score += 0.3f
        if (reference != null) score += 0.2f
        if (text.length > 20) score += 0.2f
        return score.coerceIn(0.0f, 1.0f)
    }

    /**
     * Returns a human-readable summary of the parsed response.
     */
    fun summary(response: ParsedResponse): String {
        return when (response.type) {
            ResponseType.BALANCE_CHECK ->
                "Balance: ${response.balance?.let { formatCurrency(it) } ?: "N/A"} " +
                "(confidence: ${(response.confidence * 100).toInt()}%)"
            ResponseType.PAYMENT_SUCCESS ->
                "Payment successful: ${response.amount?.let { formatCurrency(it) } ?: "N/A"} " +
                "Ref: ${response.reference ?: "N/A"}"
            ResponseType.PAYMENT_FAILED ->
                "Payment failed: ${response.amount?.let { formatCurrency(it) } ?: "N/A"} " +
                "Ref: ${response.reference ?: "N/A"}"
            ResponseType.PAYMENT_PENDING ->
                "Payment pending: ${response.amount?.let { formatCurrency(it) } ?: "N/A"} " +
                "Ref: ${response.reference ?: "N/A"}"
            ResponseType.UNKNOWN ->
                "Could not parse USSD response. Please verify manually."
        }
    }
}
