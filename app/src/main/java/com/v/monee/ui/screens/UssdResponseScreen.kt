package com.v.monee.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v.monee.data.AppRepository
import com.v.monee.data.PaymentMode
import com.v.monee.data.Transaction
import com.v.monee.data.TransactionStatus
import com.v.monee.data.TransactionType
import com.v.monee.ui.kit.*
import com.v.monee.ussd.UssdResponseParser
import com.v.monee.utils.formatCurrency
import kotlinx.coroutines.launch

/**
 * USSD Response screen — paste raw USSD session text to auto-parse balance
 * or payment status. Since third-party Android apps cannot programmatically
 * read USSD sessions (system restriction), users paste the response text here
 * and Monee extracts the balance / transaction status automatically.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UssdResponseScreen(
    repository: AppRepository,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var rawText by remember { mutableStateOf("") }
    var parsed by remember { mutableStateOf<UssdResponseParser.ParsedResponse?>(null) }
    var isParsing by remember { mutableStateOf(false) }
    var showApplyDialog by remember { mutableStateOf(false) }

    val parser = remember { UssdResponseParser }

    fun parseText() {
        if (rawText.isBlank()) return
        isParsing = true
        scope.launch {
            val result = parser.parse(rawText)
            parsed = result
            isParsing = false
        }
    }

    fun applyToTransaction() {
        val p = parsed ?: return
        when (p.type) {
            UssdResponseParser.ResponseType.BALANCE_CHECK -> {
                showApplyDialog = false
                Toast.makeText(context, "Go to Banks to record this balance", Toast.LENGTH_SHORT).show()
            }
            UssdResponseParser.ResponseType.PAYMENT_SUCCESS,
            UssdResponseParser.ResponseType.PAYMENT_FAILED,
            UssdResponseParser.ResponseType.PAYMENT_PENDING -> {
                scope.launch {
                    val txn = Transaction(
                        userId = "local_user",
                        recipientName = p.payee ?: "USSD Payment",
                        recipientUpiId = null,
                        amount = p.amount ?: 0.0,
                        type = TransactionType.PAYMENT,
                        status = p.status,
                        paymentMode = PaymentMode.USSD,
                        remarks = p.remarks ?: "Via USSD *99#",
                        signature = p.reference
                    )
                    repository.addTransaction(txn)
                    showApplyDialog = false
                    parsed = null
                    rawText = ""
                    Toast.makeText(context, "Transaction recorded from USSD response", Toast.LENGTH_SHORT).show()
                }
            }
            UssdResponseParser.ResponseType.UNKNOWN -> {
                Toast.makeText(context, "Could not parse USSD response", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("USSD Response", color = MaterialTheme.colorScheme.onBackground) },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                titleContentColor = MaterialTheme.colorScheme.onBackground
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Explainer
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Paste USSD response",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Copy the text from your *99# USSD session and paste it here. " +
                                    "Monee will auto-detect balance or payment status.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Text input
            OutlinedTextField(
                value = rawText,
                onValueChange = { rawText = it },
                label = { Text("USSD response text") },
                placeholder = { Text("Paste USSD session text here…") },
                singleLine = false,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MoneePrimaryButton(
                    text = "Parse",
                    onClick = { parseText() },
                    modifier = Modifier.weight(1f).height(52.dp),
                    loading = isParsing
                )
                MoneeSecondaryButton(
                    text = "Paste",
                    onClick = {
                        Toast.makeText(context, "Paste from clipboard", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(0.4f).height(52.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Parsed result
            parsed?.let { p ->
                ResultCard(
                    response = p,
                    onApply = { showApplyDialog = true }
                )
            }

            if (parsed == null && rawText.isNotBlank()) {
                Text(
                    text = "Tap Parse to analyze the USSD response",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }

    // Apply dialog
    if (showApplyDialog && parsed != null) {
        val p = parsed!!
        AlertDialog(
            onDismissRequest = { showApplyDialog = false },
            title = { Text("Apply parsed USSD response?") },
            text = {
                Column {
                    Text(
                        text = UssdResponseParser.summary(p),
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "This will record the transaction in your history.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { applyToTransaction() }) {
                    Text("Apply", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showApplyDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ResultCard(
    response: UssdResponseParser.ParsedResponse,
    onApply: () -> Unit
) {
    val accent = when (response.type) {
        UssdResponseParser.ResponseType.PAYMENT_SUCCESS -> MaterialTheme.colorScheme.tertiary
        UssdResponseParser.ResponseType.PAYMENT_FAILED -> MaterialTheme.colorScheme.error
        UssdResponseParser.ResponseType.PAYMENT_PENDING -> Color(0xFFD97706)
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when (response.type) {
                        UssdResponseParser.ResponseType.PAYMENT_SUCCESS -> Icons.Default.Done
                        UssdResponseParser.ResponseType.PAYMENT_FAILED -> Icons.Default.Error
                        UssdResponseParser.ResponseType.PAYMENT_PENDING -> Icons.Default.AccessTime
                        else -> Icons.Default.AccountBalanceWallet
                    },
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "Confidence: ${(response.confidence * 100).toInt()}%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = UssdResponseParser.summary(response),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            response.reference?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Reference: $it",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            MoneePrimaryButton(
                text = "Apply to History",
                onClick = onApply,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                gradientColors = listOf(accent, accent.copy(alpha = 0.8f))
            )
        }
    }
}
