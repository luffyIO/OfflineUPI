package com.offlineupi.activities

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.offlineupi.R
import com.offlineupi.data.AppRepository
import com.offlineupi.data.PaymentMode
import com.offlineupi.data.Transaction
import com.offlineupi.data.TransactionStatus
import com.offlineupi.data.TransactionType
import com.offlineupi.payment.PaymentProcessor
import com.offlineupi.qr.UpiQrParser
import com.offlineupi.receipt.ReceiptManager
import com.offlineupi.security.SecurityManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Payment screen reached from QR scans (camera + gallery). Keeps a View-based
 * layout but mirrors PayScreen's flow: fraud screening, USSD initiation,
 * transaction recording, and receipt generation — previously a payment made
 * here was never recorded and never showed up in History.
 */
class PaymentActivity : AppCompatActivity() {

    private lateinit var paymentProcessor: PaymentProcessor
    private lateinit var repository: AppRepository
    private lateinit var receiptManager: ReceiptManager
    private lateinit var securityManager: SecurityManager

    private lateinit var etUpiId: TextInputEditText
    private lateinit var etAmount: TextInputEditText
    private lateinit var etRemarks: TextInputEditText
    private lateinit var etPayeeName: TextInputEditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_payment)

        paymentProcessor = PaymentProcessor(this)
        repository = AppRepository.get(this)
        receiptManager = ReceiptManager(this)
        securityManager = SecurityManager(this)

        // Initialize views
        etUpiId = findViewById(R.id.etUpiId)
        etAmount = findViewById(R.id.etAmount)
        etRemarks = findViewById(R.id.etRemarks)
        etPayeeName = findViewById(R.id.etPayeeName)

        // Get data from intent (extras from the camera scanner)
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

        // Raw QR payload (e.g. from gallery picker): parse both upi://pay?...
        // URIs and bare name@bank codes
        intent?.getStringExtra("qr_data")?.let { qrData ->
            UpiQrParser.parse(qrData)?.let { fields ->
                etUpiId.setText(fields.upiId)
                fields.payeeName?.let { v -> etPayeeName.setText(v) }
                fields.amount?.let { v -> etAmount.setText(v) }
                fields.note?.let { v -> etRemarks.setText(v) }
            }
        }

        findViewById<MaterialToolbar>(R.id.toolbar).setNavigationOnClickListener {
            finish()
        }

        // Setup buttons — USSD only: this app never delegates to internet UPI apps
        findViewById<MaterialButton>(R.id.btnPayViaUssd).setOnClickListener {
            initiateUssdPayment()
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
        if (!paymentProcessor.isValidUpiId(upiId)) {
            etUpiId.error = "Invalid UPI ID (e.g., name@bank)"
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
        if (!paymentProcessor.isValidAmount(amount)) {
            etAmount.error = "Amount must be between ₹1 and ₹1,00,000"
            return
        }

        // Fraud screening before initiating — same as PayScreen
        val risk = securityManager.isTransactionSuspicious(
            amount = amountValue,
            recipient = upiId,
            isOffline = true
        )
        securityManager.recordTransaction(amountValue, upiId, System.currentTimeMillis())

        // Dial *99*1*1*{payee}*{amount}# over the voice network
        val result = paymentProcessor.initiateUssdPayment(upiId, amount)
        Toast.makeText(this, result.message, Toast.LENGTH_SHORT).show()

        if (result.success) {
            // Record the transaction so it shows up in History like every other payment
            val payeeName = etPayeeName.text.toString().trim()
                .ifBlank { upiId.substringBefore("@") }
            val transaction = Transaction(
                userId = "local_user",
                recipientName = payeeName,
                recipientUpiId = upiId,
                amount = amountValue,
                type = TransactionType.PAYMENT,
                status = TransactionStatus.PENDING,
                paymentMode = PaymentMode.QR_SCAN,
                remarks = etRemarks.text.toString().trim(),
                qrData = intent?.getStringExtra("qr_data")
            )

            lifecycleScope.launch(Dispatchers.IO) {
                repository.addTransaction(transaction)
                val receipt = receiptManager.generateReceipt(transaction)
                if (!receipt.success) {
                    runOnUiThread {
                        Toast.makeText(
                            this@PaymentActivity,
                            "Receipt could not be saved",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

            if (risk.isSuspicious) {
                Toast.makeText(this, "Flagged: ${risk.reason}", Toast.LENGTH_LONG).show()
            }
            finish()
        }
    }
}
