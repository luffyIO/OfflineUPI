package com.offlineupi.receipt

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.element.Paragraph
import com.itextpdf.layout.element.Table
import com.itextpdf.layout.properties.TextAlignment
import com.offlineupi.data.Transaction
import com.offlineupi.utils.formatCurrency
import com.offlineupi.utils.formatDate
import java.io.File
import java.util.*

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

    // Generate PDF receipt
    fun generateReceipt(transaction: Transaction): ReceiptResult {
        return try {
            val fileName = "Receipt_${transaction.id.take(8)}_${System.currentTimeMillis()}.pdf"
            val filePath = File(receiptsDir, fileName).absolutePath

            val pdfWriter = PdfWriter(filePath)
            val pdfDocument = PdfDocument(pdfWriter)
            val document = Document(pdfDocument)

            // Header
            document.add(
                Paragraph("PAYMENT RECEIPT")
                    .setTextAlignment(TextAlignment.CENTER)
                    .setFontSize(24f)
                    .setBold()
            )

            document.add(
                Paragraph("Offline UPI")
                    .setTextAlignment(TextAlignment.CENTER)
                    .setFontSize(12f)
                    .setItalic()
            )

            document.add(Paragraph(""))

            // Transaction Details
            val table = Table(floatArrayOf(200f, 300f))

            table.addCell("Transaction ID:").setBold()
            table.addCell(transaction.id.take(12).uppercase())

            table.addCell("Date:").setBold()
            table.addCell(formatDate(transaction.timestamp))

            table.addCell("Recipient:").setBold()
            table.addCell(transaction.recipientName)

            table.addCell("UPI ID/Phone:").setBold()
            table.addCell(transaction.recipientUpiId ?: transaction.recipientMobile ?: "N/A")

            table.addCell("Payment Method:").setBold()
            table.addCell(transaction.paymentMode.name.replace("_", " "))

            table.addCell("Status:").setBold()
            table.addCell(transaction.status.name)

            document.add(table)

            document.add(Paragraph(""))

            // Amount
            document.add(
                Paragraph("Amount: ${formatCurrency(transaction.amount)}")
                    .setTextAlignment(TextAlignment.CENTER)
                    .setFontSize(20f)
                    .setBold()
            )

            // Notes
            if (transaction.remarks.isNotBlank()) {
                document.add(Paragraph(""))
                document.add(
                    Paragraph("Notes: ${transaction.remarks}")
                        .setItalic()
                )
            }

            document.add(Paragraph(""))

            // Footer
            document.add(
                Paragraph("Thank you for using Offline UPI")
                    .setTextAlignment(TextAlignment.CENTER)
                    .setFontSize(10f)
            )

            document.add(
                Paragraph("This is a computer-generated receipt")
                    .setTextAlignment(TextAlignment.CENTER)
                    .setFontSize(8f)
                    .setItalic()
            )

            document.close()
            pdfDocument.close()

            ReceiptResult(true, filePath)
        } catch (e: Exception) {
            ReceiptResult(false, error = e.message)
        }
    }

    // Share receipt
    fun shareReceipt(filePath: String) {
        try {
            val file = File(filePath)
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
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

    // Get all receipts
    fun getAllReceipts(): List<File> {
        return receiptsDir.listFiles()?.filter { it.extension == "pdf" } ?: emptyList()
    }

    // Delete receipt
    fun deleteReceipt(filePath: String): Boolean {
        return try {
            File(filePath).delete()
        } catch (e: Exception) {
            false
        }
    }

    // Generate simple bitmap receipt for sharing
    fun generateReceiptBitmap(transaction: Transaction): Bitmap {
        val width = 800
        val height = 1000
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // White background
        canvas.drawColor(Color.WHITE)

        val paint = Paint().apply {
            color = Color.BLACK
            textSize = 40f
            isFakeBoldText = true
        }

        var y = 80f

        // Title
        canvas.drawText("PAYMENT RECEIPT", 250f, y, paint)
        y += 60f

        paint.textSize = 30f
        paint.isFakeBoldText = false
        canvas.drawText("Offline UPI", 320f, y, paint)
        y += 80f

        paint.textSize = 24f
        canvas.drawText("Transaction ID: ${transaction.id.take(12).uppercase()}", 50f, y, paint)
        y += 50f

        canvas.drawText("Date: ${formatDate(transaction.timestamp)}", 50f, y, paint)
        y += 50f

        canvas.drawText("Recipient: ${transaction.recipientName}", 50f, y, paint)
        y += 50f

        canvas.drawText("UPI ID: ${transaction.recipientUpiId ?: transaction.recipientMobile ?: "N/A"}", 50f, y, paint)
        y += 80f

        // Amount
        paint.textSize = 50f
        paint.isFakeBoldText = true
        paint.color = Color.parseColor("#276EF1") // Uber blue
        canvas.drawText(formatCurrency(transaction.amount), 50f, y, paint)

        return bitmap
    }
}
