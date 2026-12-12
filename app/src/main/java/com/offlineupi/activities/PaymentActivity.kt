package com.offlineupi.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.offlineupi.R
import com.offlineupi.ussd.USSDHelper

class PaymentActivity : AppCompatActivity() {
    
    private lateinit var ussdHelper: USSDHelper
    private lateinit var etUpiId: TextInputEditText
    private lateinit var etAmount: TextInputEditText
    private lateinit var etRemarks: TextInputEditText
    private lateinit var etPayeeName: TextInputEditText
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_payment)
        
        ussdHelper = USSDHelper(this)
        
        // Initialize views
        etUpiId = findViewById(R.id.etUpiId)
        etAmount = findViewById(R.id.etAmount)
        etRemarks = findViewById(R.id.etRemarks)
        etPayeeName = findViewById(R.id.etPayeeName)
        
        // Get data from intent
        intent?.let {
            val upiId = it.getStringExtra("upi_id") ?: ""
            val payeeName = it.getStringExtra("payee_name") ?: ""
            val amount = it.getStringExtra("amount") ?: ""
            val remarks = it.getStringExtra("remarks") ?: ""

            etUpiId.setText(upiId)
            etPayeeName.setText(payeeName)
            etAmount.setText(amount)
            etRemarks.setText(remarks)
        }

        // Raw QR payload (e.g. from gallery picker): parse upi://pay?pa=...&pn=...&am=...&tn=...
        intent?.getStringExtra("qr_data")?.let { qrData ->
            parseQrPayload(qrData)?.let { fields ->
                fields["pa"]?.let { v -> etUpiId.setText(v) }
                fields["pn"]?.let { v -> etPayeeName.setText(v) }
                fields["am"]?.let { v -> etAmount.setText(v) }
                fields["tn"]?.let { v -> etRemarks.setText(v) }
            }
        }
        
        // Setup buttons
        findViewById<MaterialButton>(R.id.btnPayViaUssd).setOnClickListener {
            initiateUssdPayment()
        }
        
        findViewById<MaterialButton>(R.id.btnPayViaUpi).setOnClickListener {
            initiateUpiPayment()
        }
        
        findViewById<MaterialButton>(R.id.btnCancel).setOnClickListener {
            finish()
        }
    }
    
    private fun initiateUssdPayment() {
        val upiId = etUpiId.text.toString().trim()
        val amount = etAmount.text.toString().trim()
        
        if (upiId.isEmpty()) {
            etUpiId.error = "UPI ID is required"
            return
        }
        
        if (amount.isEmpty()) {
            etAmount.error = "Amount is required"
            return
        }
        
        // Validate amount
        val amountValue = amount.toDoubleOrNull()
        if (amountValue == null || amountValue <= 0) {
            etAmount.error = "Enter valid amount"
            return
        }
        
        // Use USSD for offline payment
        ussdHelper.sendMoney(upiId, amount, "upi_id")
        
        Toast.makeText(this, "Initiating USSD payment...", Toast.LENGTH_SHORT).show()
    }
    
    private fun initiateUpiPayment() {
        val upiId = etUpiId.text.toString().trim()
        val amount = etAmount.text.toString().trim()
        val remarks = etRemarks.text.toString().trim()
        val payeeName = etPayeeName.text.toString().trim()
        
        if (upiId.isEmpty()) {
            etUpiId.error = "UPI ID is required"
            return
        }
        
        if (amount.isEmpty()) {
            etAmount.error = "Amount is required"
            return
        }
        
        // Create UPI intent
        val uri = Uri.parse("upi://pay?pa=$upiId&pn=$payeeName&am=$amount&cu=INR&tn=$remarks")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "No UPI app found. Please use USSD option.", Toast.LENGTH_LONG).show()
        }
    }

    private fun parseQrPayload(qrData: String): Map<String, String>? {
        if (!qrData.startsWith("upi://")) return null
        return try {
            val query = qrData.substringAfter('?', "")
            query.split('&')
                .mapNotNull { pair ->
                    val kv = pair.split('=', limit = 2)
                    if (kv.size == 2) kv[0] to java.net.URLDecoder.decode(kv[1], "UTF-8") else null
                }
                .toMap()
        } catch (e: Exception) {
            null
        }
    }
}
