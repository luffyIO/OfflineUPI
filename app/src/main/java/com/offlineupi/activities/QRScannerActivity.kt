package com.offlineupi.activities

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.common.util.concurrent.ListenableFuture
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.offlineupi.R
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class QRScannerActivity : AppCompatActivity() {
    
    companion object {
        private const val TAG = "QRScanner"
        private const val CAMERA_PERMISSION_REQUEST_CODE = 101
    }
    
    private lateinit var viewFinder: PreviewView
    private lateinit var cameraExecutor: ExecutorService
    private var cameraProvider: ProcessCameraProvider? = null
    private var imageAnalysis: ImageAnalysis? = null
    private var isScanning = true
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_qr_scanner)
        
        viewFinder = findViewById(R.id.viewFinder)
        findViewById<android.view.View>(R.id.btnClose).setOnClickListener { finish() }
        cameraExecutor = Executors.newSingleThreadExecutor()
        
        if (checkCameraPermission()) {
            startCamera()
        } else {
            requestCameraPermission()
        }
    }
    
    private fun checkCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }
    
    private fun requestCameraPermission() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.CAMERA),
            CAMERA_PERMISSION_REQUEST_CODE
        )
    }
    
    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        
        cameraProviderFuture.addListener({
            try {
                cameraProvider = cameraProviderFuture.get()
                bindCameraUseCases()
            } catch (e: Exception) {
                Log.e(TAG, "Use case binding failed", e)
                Toast.makeText(this, "Failed to start camera", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }
    
    private fun bindCameraUseCases() {
        val cameraProvider = cameraProvider ?: return
        
        // Preview
        val preview = Preview.Builder()
            .build()
            .also {
                it.setSurfaceProvider(viewFinder.surfaceProvider)
            }
        
        // Image analysis for QR scanning
        imageAnalysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also {
                it.setAnalyzer(cameraExecutor) { imageProxy ->
                    if (isScanning) {
                        processImage(imageProxy)
                    } else {
                        imageProxy.close()
                    }
                }
            }
        
        // Select back camera
        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
        
        try {
            // Unbind use cases before rebinding
            cameraProvider.unbindAll()
            
            // Bind use cases to camera
            cameraProvider.bindToLifecycle(
                this, cameraSelector, preview, imageAnalysis
            )
        } catch (e: Exception) {
            Log.e(TAG, "Use case binding failed", e)
        }
    }
    
    private fun processImage(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = InputImage.fromMediaImage(
                mediaImage,
                imageProxy.imageInfo.rotationDegrees
            )
            
            val scanner = BarcodeScanning.getClient()
            
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    for (barcode in barcodes) {
                        if (isScanning) {
                            handleBarcode(barcode)
                        }
                    }
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Barcode scanning failed", e)
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }
    
    private fun handleBarcode(barcode: Barcode) {
        val value = barcode.rawValue
        if (value != null) {
            Log.d(TAG, "QR Code detected: $value")
            
            // Check if it's a UPI QR code
            if (value.startsWith("upi://") || value.contains("@")) {
                isScanning = false
                parseUpiQrCode(value)
            }
        }
    }
    
    private fun parseUpiQrCode(qrData: String) {
        runOnUiThread {
            // Parse UPI QR code parameters
            val upiData = parseUpiData(qrData)
            
            Toast.makeText(this, "UPI ID found: ${upiData["pa"]}", Toast.LENGTH_SHORT).show()
            
            // Start payment activity with scanned data
            val intent = android.content.Intent(this, PaymentActivity::class.java).apply {
                putExtra("upi_id", upiData["pa"] ?: "")
                putExtra("payee_name", upiData["pn"] ?: "")
                putExtra("amount", upiData["am"] ?: "")
                putExtra("remarks", upiData["tn"] ?: "")
                putExtra("mode", upiData["mode"] ?: "")
            }
            startActivity(intent)
            finish()
        }
    }
    
    private fun parseUpiData(upiString: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        
        try {
            // Remove upi://pay? prefix
            val queryString = upiString.replace("upi://pay?", "")
                .replace("upi://", "")
            
            // Split by &
            val pairs = queryString.split("&")
            
            for (pair in pairs) {
                val keyValue = pair.split("=", limit = 2)
                if (keyValue.size == 2) {
                    val key = keyValue[0]
                    val value = java.net.URLDecoder.decode(keyValue[1], "UTF-8")
                    result[key] = value
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing UPI data", e)
        }
        
        return result
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startCamera()
            } else {
                Toast.makeText(this, "Camera permission is required", Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }
}