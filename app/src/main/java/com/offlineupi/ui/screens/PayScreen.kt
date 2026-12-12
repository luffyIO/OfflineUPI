package com.offlineupi.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.offlineupi.data.AppRepository
import com.offlineupi.data.Transaction
import com.offlineupi.data.TransactionStatus
import com.offlineupi.data.TransactionType
import com.offlineupi.data.PaymentMode
import com.offlineupi.payment.PaymentProcessor
import com.offlineupi.receipt.ReceiptManager
import com.offlineupi.security.SecurityManager
import com.offlineupi.utils.formatCurrency
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayScreen(
    repository: AppRepository,
    onUssdPayment: () -> Unit,
    onBackClick: () -> Unit,
    appState: AppState? = null,
    prefill: Transaction? = null,
    onPrefillConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val paymentProcessor = remember { PaymentProcessor(context) }
    val receiptManager = remember { ReceiptManager(context) }
    val securityManager = remember { SecurityManager(context) }

    var upiId by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var remarks by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }
    var successTxn by remember { mutableStateOf<Transaction?>(null) }

    // Apply prefill from "Pay again" once when arriving
    LaunchedEffect(prefill) {
        prefill?.let { txn ->
            upiId = txn.recipientUpiId ?: ""
            amount = if (txn.amount % 1.0 == 0.0) txn.amount.toInt().toString() else txn.amount.toString()
            remarks = txn.remarks
            onPrefillConsumed()
        }
    }

    fun processPayment(mode: PaymentMode) {
        val amountValue = amount.toDoubleOrNull()
        if (upiId.isBlank() || amountValue == null) {
            Toast.makeText(context, "Enter a valid UPI ID and amount", Toast.LENGTH_SHORT).show()
            return
        }
        if (!paymentProcessor.isValidUpiId(upiId.trim())) {
            Toast.makeText(context, "Invalid UPI ID format (e.g., name@bank)", Toast.LENGTH_SHORT).show()
            return
        }
        if (!paymentProcessor.isValidAmount(amount)) {
            Toast.makeText(context, "Amount must be between ₹1 and ₹1,00,000", Toast.LENGTH_SHORT).show()
            return
        }

        isProcessing = true

        // Fraud screening before initiating
        val risk = securityManager.isTransactionSuspicious(
            amount = amountValue,
            recipient = upiId.trim(),
            isOffline = true
        )
        securityManager.recordTransaction(amountValue, upiId.trim(), System.currentTimeMillis())

        scope.launch {
            val result = when (mode) {
                PaymentMode.USSD -> paymentProcessor.initiateUssdPayment(upiId.trim(), amount)
                PaymentMode.UPI_APP -> paymentProcessor.initiateUpiPayment(upiId.trim(), amount, remarks)
                else -> PaymentProcessor.PaymentResult(false, "Unsupported mode")
            }

            // Record the transaction locally (offline-first; status reflects initiation)
            val transaction = Transaction(
                userId = "local_user",
                recipientName = upiId.trim().substringBefore("@"),
                recipientUpiId = upiId.trim(),
                amount = amountValue,
                type = TransactionType.PAYMENT,
                status = if (result.success) TransactionStatus.PENDING else TransactionStatus.FAILED,
                paymentMode = mode,
                remarks = remarks
            )
            repository.addTransaction(transaction)

            if (result.success) {
                // Generate a PDF receipt for the initiated payment
                val receipt = receiptManager.generateReceipt(transaction)
                successTxn = transaction
                amount = ""
                remarks = ""
                if (risk.isSuspicious) {
                    Toast.makeText(context, "Flagged: ${risk.reason}", Toast.LENGTH_LONG).show()
                }
                if (!receipt.success) {
                    Toast.makeText(context, "Receipt could not be saved", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
            }
            isProcessing = false
        }
    }

    // Success screen after initiation
    successTxn?.let { txn ->
        Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Payment initiated",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Payment Initiated",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = formatCurrency(txn.amount),
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "To ${txn.recipientName} (${txn.recipientUpiId})",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Receipt saved to Documents/Receipts",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                )

                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = {
                        successTxn = null
                        upiId = ""
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Make Another Payment", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(onClick = onBackClick) {
                    Text("Back to Home", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Make Payment", color = MaterialTheme.colorScheme.onBackground) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Payment Options
            Text(
                text = "Payment Method",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // USSD Button (Primary)
            Button(
                onClick = {
                    if (upiId.isNotBlank() && amount.isNotBlank()) {
                        processPayment(PaymentMode.USSD)
                    } else {
                        onUssdPayment()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = !isProcessing
            ) {
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pay via USSD (*99#)",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Or Divider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                )
                Text(
                    text = "  OR  ",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    fontSize = 14.sp
                )
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Direct Payment Form
            Text(
                text = "Direct Payment",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // UPI ID Input
            OutlinedTextField(
                value = upiId,
                onValueChange = { upiId = it },
                label = { Text("UPI ID (e.g., name@upi)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Amount Input
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it },
                label = { Text("Amount (₹)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Quick-amount chips — most-requested UX shortcut
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("100", "200", "500", "1000").forEach { quick ->
                    val selected = amount == quick
                    FilterChip(
                        selected = selected,
                        onClick = { amount = quick },
                        label = { Text("₹$quick") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Remarks Input
            OutlinedTextField(
                value = remarks,
                onValueChange = { remarks = it },
                label = { Text("Remarks (optional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Pay Button
            Button(
                onClick = { processPayment(PaymentMode.UPI_APP) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = upiId.isNotBlank() && amount.isNotBlank() && !isProcessing
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "Pay Now",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Info Text
            Text(
                text = "USSD payments work without internet using *99# service",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}
