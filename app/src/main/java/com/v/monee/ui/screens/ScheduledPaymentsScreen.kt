package com.v.monee.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v.monee.data.AppRepository
import com.v.monee.data.PaymentMode
import com.v.monee.data.PendingTransaction
import com.v.monee.data.Transaction
import com.v.monee.data.TransactionStatus
import com.v.monee.data.TransactionType
import com.v.monee.ui.kit.*
import com.v.monee.utils.formatCurrency
import com.v.monee.utils.formatRelativeTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.*

/**
 * Scheduled payments — set up recurring transfers that queue offline
 * and retry via USSD when signal returns. All scheduling is local-only.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduledPaymentsScreen(
    repository: AppRepository,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pending by remember { mutableStateOf(listOf<PendingTransaction>()) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var schedUpiId by remember { mutableStateOf("") }
    var schedAmount by remember { mutableStateOf("") }
    var schedRemarks by remember { mutableStateOf("") }
    var schedIntervalDays by remember { mutableStateOf(1) }

    // Define loadPending before first use
    fun loadPending() {
        scope.launch {
            val pendingList = mutableListOf<PendingTransaction>()
            repository.allTransactions.first().forEach { txn ->
                if (txn.status == TransactionStatus.PENDING && txn.paymentMode == PaymentMode.USSD) {
                    pendingList.add(PendingTransaction(
                        transaction = txn,
                        scheduledAt = txn.timestamp,
                        retryAttempts = txn.retryCount
                    ))
                }
            }
            pending = pendingList
        }
    }

    LaunchedEffect(Unit) {
        loadPending()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("Scheduled payments", color = MaterialTheme.colorScheme.onBackground) },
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
            // Explainer card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Offline payment queue",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Payments queued while offline retry automatically via *99# when signal returns.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Schedule new payment button
            MoneePrimaryButton(
                text = "Schedule a payment",
                onClick = { showScheduleDialog = true },
                icon = Icons.Default.Add,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Queue header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Payment queue",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${pending.size} pending",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (pending.isEmpty()) {
                MoneeEmptyState(
                    icon = Icons.Default.Schedule,
                    title = "Queue is empty",
                    description = "Scheduled payments will appear here.",
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(pending, key = { it.transaction.id }) { pt ->
                        ScheduledItem(
                            pending = pt,
                            onRetry = {
                                scope.launch {
                                    repository.addTransaction(pt.transaction.copy(
                                        status = TransactionStatus.PENDING,
                                        paymentMode = PaymentMode.USSD
                                    ))
                                    Toast.makeText(context, "Payment re-queued", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onCancel = {
                                scope.launch {
                                    repository.deleteTransaction(pt.transaction)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // Schedule dialog
    if (showScheduleDialog) {
        AlertDialog(
            onDismissRequest = { showScheduleDialog = false },
            title = { Text("Schedule payment") },
            text = {
                Column(modifier = Modifier.width(280.dp)) {
                    OutlinedTextField(
                        value = schedUpiId,
                        onValueChange = { schedUpiId = it },
                        label = { Text("UPI ID (e.g., name@upi)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = schedAmount,
                        onValueChange = { schedAmount = it },
                        label = { Text("Amount (₹)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = schedRemarks,
                        onValueChange = { schedRemarks = it },
                        label = { Text("Remarks (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Repeat every",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedTextField(
                            value = schedIntervalDays.toString(),
                            onValueChange = {
                                schedIntervalDays = it.toIntOrNull()?.coerceIn(1, 365) ?: 1
                            },
                            label = { Text("Days") },
                            modifier = Modifier.width(70.dp),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amountVal = schedAmount.toDoubleOrNull()
                    if (schedUpiId.isBlank() || amountVal == null || amountVal <= 0) {
                        Toast.makeText(context, "Enter valid UPI ID and amount", Toast.LENGTH_SHORT).show()
                        return@TextButton
                    }
                    if (!schedUpiId.matches(Regex("^[a-zA-Z0-9._-]+@[a-zA-Z0-9._-]+\\.[a-zA-Z]{2,}$"))) {
                        Toast.makeText(context, "Invalid UPI ID format (e.g., name@bank)", Toast.LENGTH_SHORT).show()
                        return@TextButton
                    }
                    scope.launch {
                        val txn = Transaction(
                            userId = "local_user",
                            recipientName = schedUpiId.substringBefore("@"),
                            recipientUpiId = schedUpiId.trim(),
                            amount = amountVal,
                            type = TransactionType.PAYMENT,
                            status = TransactionStatus.PENDING,
                            paymentMode = PaymentMode.USSD,
                            remarks = schedRemarks
                        )
                        repository.addTransaction(txn)
                        showScheduleDialog = false
                        schedUpiId = ""
                        schedAmount = ""
                        schedRemarks = ""
                        schedIntervalDays = 1
                    }
                    Toast.makeText(context, "Payment scheduled", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Schedule", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showScheduleDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ScheduledItem(
    pending: PendingTransaction,
    onRetry: () -> Unit,
    onCancel: () -> Unit
) {
    val txn = pending.transaction
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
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
                Column {
                    Text(
                        text = txn.recipientName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = txn.recipientUpiId ?: "",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        maxLines = 1
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatCurrency(txn.amount),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Queued",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MoneeSecondaryButton(
                    text = "Retry now",
                    onClick = onRetry,
                    modifier = Modifier.weight(1f).height(44.dp)
                )
                MoneeSecondaryButton(
                    text = "Cancel",
                    onClick = onCancel,
                    modifier = Modifier.weight(1f).height(44.dp)
                )
            }
        }
    }
}
