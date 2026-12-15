package com.v.monee.utils

import android.content.Context
import android.widget.Toast
import com.v.monee.data.Transaction
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Exports transactions to a CSV file stored on-device only (Documents/Export).
 * No internet involved — file is shareable via the system share sheet.
 */
object CsvExport {
    private val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    fun exportTransactions(
        context: Context,
        transactions: List<Transaction>,
        onComplete: (success: Boolean, path: String?) -> Unit
    ) {
        try {
            val receiptsDir = File(context.getExternalFilesDir(null), "Receipts")
            val exportDir = File(receiptsDir.parentFile, "Export")
            if (!exportDir.exists()) {
                exportDir.mkdirs()
            }

            val fileName = "monee_transactions_${System.currentTimeMillis()}.csv"
            val csvFile = File(exportDir, fileName)

            csvFile.bufferedWriter().use { writer ->
                // Header
                writer.write("Transaction ID,Date,Type,Status,Amount (INR),Currency,Recipient Name,UPI ID,Mobile,Remarks,Mode,Offline\n")
                // Rows
                for (txn in transactions) {
                    writer.write(
                        "${txn.id}," +
                            "${dateFormat.format(java.util.Date(txn.timestamp))}," +
                            "${txn.type}," +
                            "${txn.status}," +
                            "${txn.amount}," +
                            "${txn.currency}," +
                            "\"${txn.recipientName.replace("\"", "\"\"")}\"," +
                            "${txn.recipientUpiId ?: ""}," +
                            "${txn.recipientMobile ?: ""}," +
                            "\"${txn.remarks.replace("\"", "\"\"")}\"," +
                            "${txn.paymentMode}," +
                            "${txn.isOffline}\n"
                    )
                }
            }

            onComplete(true, csvFile.absolutePath)
        } catch (e: Exception) {
            onComplete(false, null)
        }
    }
}
