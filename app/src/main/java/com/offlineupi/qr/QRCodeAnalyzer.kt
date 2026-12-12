package com.offlineupi.qr

import android.content.Context
import android.graphics.ImageFormat
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.nio.ByteBuffer

data class UpiData(
    val upiId: String? = null,
    val payeeName: String? = null,
    val amount: String? = null,
    val transactionNote: String? = null,
    val currency: String = "INR",
    val merchantCode: String? = null
)

class QRCodeAnalyzer(
    private val context: Context,
    private val onQrDetected: (UpiData) -> Unit
) : ImageAnalysis.Analyzer {
    
    private val scanner = BarcodeScanning.getClient()
    
    @androidx.camera.core.ExperimentalGetImage
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = InputImage.fromMediaImage(
                mediaImage,
                imageProxy.imageInfo.rotationDegrees
            )
            
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    for (barcode in barcodes) {
                        barcode.rawValue?.let { rawValue ->
                            parseUpiQrCode(rawValue)?.let { upiData ->
                                onQrDetected(upiData)
                            }
                        }
                    }
                }
                .addOnFailureListener { e ->
                    Log.e("QRAnalyzer", "Error scanning: ${e.message}")
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }
    
    private fun parseUpiQrCode(rawData: String): UpiData? {
        // Check if it's a UPI QR code
        if (!rawData.startsWith("upi://")) {
            return null
        }
        
        var upiData = UpiData()

        try {
            // Remove upi://pay? prefix
            val queryString = rawData.replace("upi://pay?", "")
                .replace("upi://", "")

            // Parse parameters
            val params = queryString.split("&")

            for (param in params) {
                val keyValue = param.split("=", limit = 2)
                if (keyValue.size == 2) {
                    val key = keyValue[0]
                    val value = java.net.URLDecoder.decode(keyValue[1], "UTF-8")

                    upiData = when (key) {
                        "pa" -> upiData.copy(upiId = value)
                        "pn" -> upiData.copy(payeeName = value)
                        "am" -> upiData.copy(amount = value)
                        "tn" -> upiData.copy(transactionNote = value)
                        "cu" -> upiData.copy(currency = value)
                        "mc" -> upiData.copy(merchantCode = value)
                        else -> upiData
                    }
                }
            }
            
            return upiData
        } catch (e: Exception) {
            Log.e("QRAnalyzer", "Error parsing UPI data: ${e.message}")
            return null
        }
    }
    
    // Generate UPI QR code data
    fun generateUpiQrData(
        upiId: String,
        amount: String? = null,
        payeeName: String? = null,
        note: String? = null
    ): String {
        val builder = StringBuilder("upi://pay?pa=$upiId")
        
        amount?.let { builder.append("&am=$it") }
        payeeName?.let { builder.append("&pn=${java.net.URLEncoder.encode(it, "UTF-8")}") }
        note?.let { builder.append("&tn=${java.net.URLEncoder.encode(it, "UTF-8")}") }
        builder.append("&cu=INR")
        
        return builder.toString()
    }
}