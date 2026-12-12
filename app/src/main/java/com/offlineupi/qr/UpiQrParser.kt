package com.offlineupi.qr

/**
 * Parses scanned QR payloads into UPI payment fields.
 *
 * Accepts the standard UPI deep-link format
 * (`upi://pay?pa=...&pn=...&am=...&tn=...`) as well as bare UPI IDs
 * (`name@bank`) that many merchants print directly on their QR codes —
 * the old parsers silently dropped those, so nothing was pre-filled.
 */
object UpiQrParser {

    /** Fields extracted from a scanned QR code; any except [upiId] may be null. */
    data class UpiPayment(
        val upiId: String,
        val payeeName: String? = null,
        val amount: String? = null,
        val note: String? = null,
        val merchantCode: String? = null
    )

    // Bare UPI ID: handle@psp (e.g. shop@ybl, name@okhdfcbank)
    private val BARE_UPI_ID = Regex("^[a-zA-Z0-9._-]{2,}@[a-zA-Z0-9.-]{2,}$")

    /** Returns the payment fields encoded in [raw], or null if it isn't a UPI QR. */
    fun parse(raw: String): UpiPayment? {
        val payload = raw.trim()
        if (payload.isEmpty()) return null

        return if (payload.startsWith("upi://", ignoreCase = true)) {
            parseUpiUri(payload)
        } else if (BARE_UPI_ID.matches(payload)) {
            UpiPayment(upiId = payload)
        } else {
            null
        }
    }

    private fun parseUpiUri(uri: String): UpiPayment? {
        val query = uri.substringAfter('?', "")
        if (query.isEmpty()) return null

        return try {
            var upiId: String? = null
            var payeeName: String? = null
            var amount: String? = null
            var note: String? = null
            var merchantCode: String? = null

            for (pair in query.split('&')) {
                val kv = pair.split('=', limit = 2)
                if (kv.size != 2) continue
                val value = java.net.URLDecoder.decode(kv[1], "UTF-8")
                when (kv[0].lowercase()) {
                    "pa" -> if (upiId == null) upiId = value
                    "pn" -> if (payeeName == null) payeeName = value
                    "am" -> if (amount == null) amount = value
                    "tn" -> if (note == null) note = value
                    "mc" -> if (merchantCode == null) merchantCode = value
                }
            }

            upiId?.trim()?.takeIf { it.isNotEmpty() }?.let { id ->
                UpiPayment(
                    upiId = id,
                    payeeName = payeeName?.trim()?.takeIf { it.isNotEmpty() },
                    amount = amount?.trim()?.takeIf { it.isNotEmpty() },
                    note = note?.trim()?.takeIf { it.isNotEmpty() },
                    merchantCode = merchantCode?.trim()?.takeIf { it.isNotEmpty() }
                )
            }
        } catch (e: Exception) {
            null
        }
    }
}
