package com.offlineupi.receipt

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import com.offlineupi.data.Transaction
import com.offlineupi.utils.formatCurrency
import com.offlineupi.utils.formatDate
import java.io.File

class ReceiptManager(private val context: Context) {

    private val receiptsDir: File by lazy {
        File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "Receipts").apply {
            if (!exists()) mkdirs()
        }
    }

    data class ReceiptResult(
        val success: Boolean,
        val filePath: String? = null,
        val error: String? = null
    )

    // Generate bitmap receipt (replaced PDF to save ~10MB)
    fun generateReceipt(transaction: Transaction): ReceiptResult {
        return try {
            val fileName = "Receipt_${transaction.id.take(8)}_${System.currentTimeMillis()}.png"
            val filePath = File(receiptsDir, fileName).absolutePath

            val bitmap = generateReceiptBitmap(transaction)
            bitmap.saveToFile(filePath)

            ReceiptResult(true, filePath)
        } catch (e: Exception) {
            ReceiptResult(false, error = e.message)
        }
    }

    /** Generate simple bitmap receipt for sharing - lightweight alternative to PDF */
    fun generateReceiptBitmap(transaction: Transaction): Bitmap {
        val width = 800
        val height = 1200
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Gradient background
        val gradient = android.graphics.LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            intArrayOf(
                Color.parseColor("#FAF5FF"),
                Color.parseColor("#F3E8FF")
            ),
            null, android.graphics.Shader.TileMode.CLAMP
        )
        val paintBg = Paint().apply { shader = gradient }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paintBg)

        var y = 60f
        val textPaint = Paint().apply {
            color = Color.BLACK
            textSize = 36f
            isAntiAlias = true
        }

        val titlePaint = Paint().apply {
            color = Color.parseColor("#FF0055") // Fave Magenta
            textSize = 42f
            isFakeBoldText = true
            isAntiAlias = true
        }

        val labelPaint = Paint().apply {
            color = Color.parseColor("#6543A1")
            textSize = 28f
            isAntiAlias = true
        }

        // Title
        canvas.drawText("PAYMENT RECEIPT", (width - 400) / 2f, y, titlePaint)
        y += 60f

        canvas.drawText("Offline UPI", (width - 100) / 2f, y, textPaint)
        y += 80f

        // Details
        canvas.drawText("Transaction ID: ${transaction.id.take(12).uppercase()}", 50f, y, labelPaint)
        y += 50f

        canvas.drawText("Date: ${formatDate(transaction.timestamp)}", 50f, y, labelPaint)
        y += 50f

        canvas.drawText("Recipient: ${transaction.recipientName}", 50f, y, labelPaint)
        y += 50f

        canvas.drawText("UPI ID: ${transaction.recipientUpiId ?: "N/A"}", 50f, y, labelPaint)
        y += 50f

        canvas.drawText("Amount:", 50f, y, labelPaint)
        y += 40f
        canvas.drawText(formatCurrency(transaction.amount), 50f, y, titlePaint)
        y += 60f

        if (transaction.remarks.isNotBlank()) {
            canvas.drawText("Notes: ${transaction.remarks}", 50f, y, labelPaint)
            y += 50f
        }

        // Footer
        y = height - 100f
        canvas.drawText("Thank you for using Offline UPI", (width - 350) / 2f, y, textPaint)

        return bitmap
    }

    /** Extension to save bitmap to file */
    private fun Bitmap.saveToFile(filePath: String) {
        val file = File(filePath)
        file.parentFile?.mkdirs()
        val outputStream = java.io.FileOutputStream(file)
        compress(Bitmap.CompressFormat.PNG, 100, outputStream)
        outputStream.flush()
        outputStream.close()
    }

    // Share receipt (PNG image)
    fun shareReceipt(filePath: String) {
        try {
            val file = File(filePath)
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Payment Receipt")
                putExtra(Intent.EXTRA_TEXT, "Here is your payment receipt from Offline UPI")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val chooser = Intent.createChooser(intent, "Share Receipt")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Get all receipts (now PNG images)
    fun getAllReceipts(): List<File> {
        return receiptsDir.listFiles()?.filter { it.extension == "png" } ?: emptyList()
    }

    // Delete receipt
    fun deleteReceipt(filePath: String): Boolean {
        return try {
            File(filePath).delete()
        } catch (e: Exception) {
            false
        }
    }
}