package com.offlineupi.utils

import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs
import kotlin.math.roundToInt

fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

fun formatDateOnly(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

/**
 * Formats an amount with Indian digit grouping (lakh/crore style):
 * 1234567.5 -> ₹12,34,567.50
 */
fun formatCurrency(amount: Double): String {
    val negative = amount < 0
    val absAmount = abs(amount)
    val whole = absAmount.toLong()
    val paise = ((absAmount - whole) * 100).roundToInt().let { if (it == 100) 0 else it }

    var digits = whole.toString()
    if (digits.length > 3) {
        val last3 = digits.takeLast(3)
        var rest = digits.dropLast(3)
        val groups = mutableListOf<String>()
        while (rest.length > 2) {
            groups.add(0, rest.takeLast(2))
            rest = rest.dropLast(2)
        }
        if (rest.isNotEmpty()) groups.add(0, rest)
        digits = groups.joinToString(",") + "," + last3
    }

    val paisePart = if (paise > 0) "." + paise.toString().padStart(2, '0') else ""
    val sign = if (negative) "-" else ""
    return "$sign₹$digits$paisePart"
}

/** Compact chart label: 1234567 -> ₹12.3L, 123456789 -> ₹12.3Cr, 1234 -> ₹1.2k */
fun formatCompact(amount: Double): String {
    return when {
        abs(amount) >= 1_00_00_000 -> "₹%.1fCr".format(amount / 1_00_00_000.0)
        abs(amount) >= 1_00_000 -> "₹%.1fL".format(amount / 1_00_000.0)
        abs(amount) >= 1_000 -> "₹%.1fk".format(amount / 1_000.0)
        else -> "₹${amount.roundToInt()}"
    }
}
