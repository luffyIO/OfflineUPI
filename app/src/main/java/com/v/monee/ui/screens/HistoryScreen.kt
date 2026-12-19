package com.v.monee.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v.monee.data.*
import com.v.monee.receipt.ReceiptManager
import com.v.monee.ui.theme.MoneeColors
import com.v.monee.utils.formatCurrency
import com.v.monee.utils.formatDayHeader
import com.v.monee.utils.formatRelativeTime
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

enum class HistoryFilter(val label: String) {
    ALL("All"), PAYMENTS("Payments"), RECEIVED("Received"), FAILED("Failed")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    repository: AppRepository,
    appState: AppState? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val receiptManager = remember { ReceiptManager(context) }

    var allTransactions by remember { mutableStateOf(listOf<Transaction>()) }
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(HistoryFilter.ALL) }
    var totalSpent by remember { mutableDoubleStateOf(0.0) }
    var totalReceived by remember { mutableDoubleStateOf(0.0) }
    var selectedTxn by remember { mutableStateOf<Transaction?>(null) }
    val sheetState = rememberModalBottomSheetState()

    LaunchedEffect(Unit) {
        repository.allTransactions.collectLatest { list ->
            allTransactions = list
        }
    }

    LaunchedEffect(Unit) {
        repository.totalSpent.collectLatest { total ->
            totalSpent = total ?: 0.0
        }
    }

    LaunchedEffect(Unit) {
        repository.totalReceived.collectLatest { total ->
            totalReceived = total ?: 0.0
        }
    }

    // Combine live list with local search text + filter chip
    val filtered = remember(allTransactions, searchQuery, activeFilter) {
        allTransactions
            .asSequence()
            .filter { txn ->
                if (searchQuery.isBlank()) true
                else txn.recipientName.contains(searchQuery, ignoreCase = true) ||
                    txn.remarks.contains(searchQuery, ignoreCase = true) ||
                    (txn.recipientUpiId?.contains(searchQuery, ignoreCase = true) ?: false)
            }
            .filter { txn ->
                when (activeFilter) {
                    HistoryFilter.ALL -> true
                    HistoryFilter.PAYMENTS -> txn.type == TransactionType.PAYMENT
                    HistoryFilter.RECEIVED -> txn.type != TransactionType.PAYMENT
                    HistoryFilter.FAILED -> txn.status == TransactionStatus.FAILED
                }
            }
            .toList()
    }

    // Group by calendar day for date headers
    val grouped = remember(filtered) {
        filtered.groupBy { formatDayHeader(it.timestamp) }
    }

    val hidden = appState?.hideBalances ?: false

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Text(
            text = "History",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(16.dp)
        )

        // Summary Card (respects hide-balances)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                SummaryItem(
                    label = "Spent",
                    amount = if (hidden) "••••" else formatCurrency(totalSpent),
                    color = MaterialTheme.colorScheme.onPrimary
                )

                HorizontalDivider(
                    modifier = Modifier
                        .height(40.dp)
                        .width(1.dp),
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.3f)
                )

                SummaryItem(
                    label = "Received",
                    amount = if (hidden) "••••" else formatCurrency(totalReceived),
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search payee, remark, UPI ID…") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HistoryFilter.entries.forEach { filter ->
                FilterChip(
                    selected = activeFilter == filter,
                    onClick = { activeFilter = filter },
                    label = { Text(filter.label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Transactions List
        if (filtered.isEmpty()) {
            EmptyState(hasAny = allTransactions.isNotEmpty(), searching = searchQuery.isNotBlank() || activeFilter != HistoryFilter.ALL)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                grouped.forEach { (dayHeader, txns) ->
                    item(key = "header_$dayHeader") {
                        Text(
                            text = dayHeader,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                        )
                    }
                    items(txns, key = { it.id }) { transaction ->
                        TransactionItem(
                            transaction = transaction,
                            hidden = hidden,
                            onClick = { selectedTxn = transaction }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }
    }

    // Transaction detail bottom sheet
    selectedTxn?.let { txn ->
        ModalBottomSheet(
            onDismissRequest = { selectedTxn = null },
            sheetState = sheetState
        ) {
            TransactionDetailSheet(
                transaction = txn,
                onShareReceipt = {
                    scope.launch {
                        val receipt = receiptManager.generateReceipt(txn)
                        val path = receipt.filePath
                        if (receipt.success && path != null) {
                            receiptManager.shareReceipt(path)
                        } else {
                            Toast.makeText(context, "Could not generate receipt", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onClose = { selectedTxn = null }
            )
        }
    }
}

/** Full transaction details with receipt sharing. */
@Composable
private fun TransactionDetailSheet(
    transaction: Transaction,
    onShareReceipt: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp)
    ) {
        Text(
            text = "Transaction Details",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Text(
            text = "${if (transaction.type == TransactionType.PAYMENT) "-" else "+"}${formatCurrency(transaction.amount)}",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = if (transaction.type == TransactionType.PAYMENT) MoneeColors.Error else MoneeColors.Success
        )

        Spacer(modifier = Modifier.height(4.dp))

        StatusBadge(status = transaction.status)

        Spacer(modifier = Modifier.height(16.dp))

        DetailRow("Payee", transaction.recipientName)
        transaction.recipientUpiId?.let { DetailRow("UPI ID", it) }
        transaction.recipientMobile?.let { DetailRow("Mobile", it) }
        DetailRow("Mode", transaction.paymentMode.name.replace('_', ' '))
        DetailRow("Remarks", transaction.remarks.ifBlank { "—" })
        DetailRow(
            "Date",
            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(transaction.timestamp))
        )
        DetailRow("Transaction ID", transaction.id)
        transaction.receiptId?.let { DetailRow("Receipt ID", it) }
        transaction.failureReason?.let { DetailRow("Failure Reason", it) }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onClose,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Close")
            }

            Button(
                onClick = onShareReceipt,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share Receipt")
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(200.dp)
        )
    }
}

@Composable
private fun StatusBadge(status: TransactionStatus) {
    val (bg, fg, label) = when (status) {
        TransactionStatus.SUCCESS -> Triple(MoneeColors.Success.copy(alpha = 0.15f), MoneeColors.Success, "SUCCESS")
        TransactionStatus.FAILED -> Triple(MoneeColors.Error.copy(alpha = 0.15f), MoneeColors.Error, "FAILED")
        TransactionStatus.PENDING -> Triple(MoneeColors.Warning.copy(alpha = 0.15f), MoneeColors.Warning, "PENDING")
        else -> Triple(MoneeColors.Warning.copy(alpha = 0.15f), MoneeColors.Warning, status.name)
    }

    Box(
        modifier = Modifier
            .background(bg, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = fg
        )
    }
}

@Composable
private fun SummaryItem(label: String, amount: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = color.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = amount,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun TransactionItem(
    transaction: Transaction,
    hidden: Boolean = false,
    onClick: () -> Unit = {}
) {
    val isPayment = transaction.type == TransactionType.PAYMENT
    val failed = transaction.status == TransactionStatus.FAILED

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        color = when {
                            failed -> MoneeColors.Error.copy(alpha = 0.1f)
                            isPayment -> MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                            else -> MoneeColors.Success.copy(alpha = 0.1f)
                        },
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        failed -> Icons.Default.ErrorOutline
                        isPayment -> Icons.Default.ArrowUpward
                        else -> Icons.Default.ArrowDownward
                    },
                    contentDescription = null,
                    tint = when {
                        failed -> MoneeColors.Error
                        isPayment -> MaterialTheme.colorScheme.primary
                        else -> MoneeColors.Success
                    },
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Details
            Column(modifier = Modifier.weight(1f)) {
                val ctx = androidx.compose.ui.platform.LocalContext.current
                Text(
                    text = transaction.recipientName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable {
                        Toast.makeText(ctx, transaction.recipientName, Toast.LENGTH_SHORT).show()
                    }
                )
                Text(
                    text = formatRelativeTime(transaction.timestamp),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                if (transaction.remarks.isNotBlank()) {
                    Text(
                        text = transaction.remarks,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                        maxLines = 1
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (hidden) "••••" else "${if (isPayment) "-" else "+"}${formatCurrency(transaction.amount)}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        failed -> MoneeColors.Error
                        isPayment -> MaterialTheme.colorScheme.onSurface
                        else -> MoneeColors.Success
                    }
                )
                Spacer(modifier = Modifier.height(2.dp))
                StatusBadge(status = transaction.status)
            }
        }
    }
}

@Composable
private fun EmptyState(hasAny: Boolean, searching: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = when {
                searching -> "No matching transactions"
                hasAny -> "Nothing in this filter"
                else -> "No transactions yet"
            },
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = when {
                searching -> "Try a different search or filter"
                hasAny -> "Adjust the filters to see more"
                else -> "Your payment history will appear here"
            },
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
            modifier = Modifier.padding(horizontal = 32.dp)
        )
    }
}
