package com.v.monee.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.outlined.History
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.v.monee.data.CryptoTransaction
import com.v.monee.data.CryptoWallet
import com.v.monee.data.TransactionType

/**
 * Full-featured Crypto Wallet Screen with real-time conversion and transactions.
 * Demo feature: balances and transfers are simulated; prices are live.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CryptoWalletScreen(
    viewModel: CryptoWalletViewModel = viewModel()
) {
    var expandedWalletId by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showSendDialog by remember { mutableStateOf<String?>(null) }
    var showReceiveDialog by remember { mutableStateOf<String?>(null) }
    var showTransactionHistory by remember { mutableStateOf<String?>(null) }
    var showConvertDialog by remember { mutableStateOf(false) }

    // Fetch prices when screen loads (survives navigation via androidx ViewModel)
    LaunchedEffect(Unit) {
        viewModel.fetchPrices()
    }

    // Attach Room persistence once
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.attachDatabase(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Portfolio Summary with Real-time Conversion
        val portfolioValue = viewModel.getPortfolioValue()
        val isLoading = viewModel.isLoadingPrices.value
        val error = viewModel.error.value

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Portfolio Value",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (isLoading) "Loading..." else "₹${CryptoWalletViewModel.formatInr(portfolioValue)}",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isLoading) Color.Gray else MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "in Indian Rupees",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )

                if (error != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = error,
                        fontSize = 12.sp,
                        color = if (error == "Using offline prices") {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
            }
        }

        // Quick Conversion Bar
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Real-time Crypto to INR",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    viewModel.wallets.forEach { wallet ->
                        val price = viewModel.prices.value[wallet.currency]
                        if (price != null) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = wallet.symbol,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "₹${CryptoWalletViewModel.formatInr(wallet.balance * price)}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Wallet List with Transactions
        Text(
            text = "Your Crypto Assets",
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        // weight(1f) so the bottom action row stays visible
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(viewModel.wallets) { wallet ->
                CryptoWalletCard(
                    wallet = wallet,
                    price = viewModel.prices.value[wallet.currency],
                    isExpanded = expandedWalletId == wallet.id,
                    onExpandChange = { expandedWalletId = if (expandedWalletId == wallet.id) null else wallet.id },
                    onSendClick = { showSendDialog = wallet.id },
                    onReceiveClick = { showReceiveDialog = wallet.id },
                    onTransactionHistoryClick = { showTransactionHistory = wallet.id }
                )
            }
        }

        // Bottom action buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Wallet")
            }

            Button(
                onClick = { showConvertDialog = true },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.CurrencyExchange, contentDescription = "Convert", modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Convert")
            }
        }
    }

    // Add Wallet Dialog
    if (showAddDialog) {
        AddWalletDialog(
            existingCurrencies = viewModel.wallets.map { it.currency }.toSet(),
            onDismiss = { showAddDialog = false },
            onAdd = { currency, symbol ->
                viewModel.addWallet(currency, symbol)
                showAddDialog = false
            }
        )
    }

    // Convert to Bank (UPI) Dialog — crypto → INR → bank account
    if (showConvertDialog) {
        ConvertToBankDialog(
            wallets = viewModel.wallets,
            prices = viewModel.prices.value,
            isProcessing = viewModel.isProcessing.value,
            onDismiss = { showConvertDialog = false },
            onConvert = { walletId, amountCrypto, upiId, recipientName, onResult ->
                viewModel.funneledgeToBank(
                    walletId = walletId,
                    amountInCrypto = amountCrypto,
                    upiId = upiId,
                    recipientName = recipientName,
                    onSuccess = { _, amountInr ->
                        onResult(null, amountInr)
                    },
                    onError = { onResult(it, 0.0) }
                )
            }
        )
    }

    // Send Crypto Dialog
    showSendDialog?.let { walletId ->
        viewModel.wallets.find { it.id == walletId }?.let { wallet ->
            SendCryptoDialog(
                wallet = wallet,
                onDismiss = { showSendDialog = null },
                onSend = { recipient, amount ->
                    viewModel.sendCrypto(walletId, recipient, amount)
                }
            )
        }
    }

    // Receive Crypto Dialog
    showReceiveDialog?.let { walletId ->
        viewModel.wallets.find { it.id == walletId }?.let { wallet ->
            ReceiveCryptoDialog(
                wallet = wallet,
                onDismiss = { showReceiveDialog = null }
            )
        }
    }

    // Transaction History Dialog — real data from the ViewModel
    showTransactionHistory?.let { walletId ->
        TransactionHistoryDialog(
            transactions = viewModel.getTransactionsForWallet(walletId),
            currency = viewModel.wallets.find { it.id == walletId }?.currency ?: "",
            onDismiss = { showTransactionHistory = null }
        )
    }
}

@Composable
fun CryptoWalletCard(
    wallet: CryptoWallet,
    price: Double?,
    isExpanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    onSendClick: () -> Unit,
    onReceiveClick: () -> Unit,
    onTransactionHistoryClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable { onExpandChange(!isExpanded) },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = wallet.symbol,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = wallet.currency,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "${CryptoWalletViewModel.formatCrypto(wallet.balance)} ${wallet.currency}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Expanded section
            if (isExpanded) {
                Spacer(modifier = Modifier.height(16.dp))

                // Price in INR
                if (price != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Value (INR)",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )

                        Text(
                            text = "₹${CryptoWalletViewModel.formatInr(wallet.balance * price)}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Transaction buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onTransactionHistoryClick) {
                        Icon(Icons.Outlined.History, contentDescription = "History", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("History", fontSize = 12.sp)
                    }

                    TextButton(onClick = onReceiveClick) {
                        Icon(Icons.Default.Add, contentDescription = "Receive", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Receive", fontSize = 12.sp)
                    }

                    TextButton(onClick = onSendClick) {
                        Icon(Icons.Default.Send, contentDescription = "Send", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Send", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun AddWalletDialog(
    existingCurrencies: Set<String>,
    onDismiss: () -> Unit,
    onAdd: (currency: String, symbol: String) -> Unit
) {
    val currencies = listOf(
        "BTC" to "₿",
        "ETH" to "Ξ",
        "USDT" to "₮",
        "LTC" to "Ł",
        "XRP" to "X"
    ).filter { it.first !in existingCurrencies }
    var selectedCurrency by remember { mutableStateOf(currencies.firstOrNull()?.first ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Wallet") },
        text = {
            Column {
                if (currencies.isEmpty()) {
                    Text("You already have all supported wallets.")
                } else {
                    Text("Select cryptocurrency:", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                    Spacer(modifier = Modifier.height(12.dp))
                    currencies.forEach { (currency, symbol) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedCurrency = currency }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedCurrency == currency,
                                onClick = { selectedCurrency = currency }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("$symbol $currency")
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (currencies.isNotEmpty()) {
                TextButton(
                    onClick = {
                        val symbol = currencies.find { it.first == selectedCurrency }?.second ?: return@TextButton
                        onAdd(selectedCurrency, symbol)
                    },
                    enabled = selectedCurrency.isNotEmpty()
                ) {
                    Text("Add Wallet")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SendCryptoDialog(
    wallet: CryptoWallet,
    onDismiss: () -> Unit,
    onSend: (recipient: String, amount: Double) -> Unit
) {
    var recipient by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val amountValue = amount.toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Send ${wallet.symbol} ${wallet.currency}") },
        text = {
            Column {
                Text("Available: ${CryptoWalletViewModel.formatCrypto(wallet.balance)} ${wallet.currency}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = { Text("Address / UPI ID") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount (${wallet.currency})") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = errorMessage != null
                )
                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(errorMessage!!, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amt = amountValue ?: 0.0
                val error = validateSend(wallet.balance, amt)
                if (error != null) {
                    errorMessage = error
                } else {
                    onSend(recipient.trim(), amt)
                    onDismiss()
                }
            }) {
                Text("Send")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/** Shared validation so the dialog shows the same errors the VM would enforce. */
private fun validateSend(balance: Double, amount: Double): String? = when {
    amount.isNaN() || amount <= 0.0 -> "Enter an amount greater than 0"
    amount > balance -> "Insufficient balance (available: $balance)"
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiveCryptoDialog(
    wallet: CryptoWallet,
    onDismiss: () -> Unit
) {
    var showAmountInput by remember { mutableStateOf(false) }
    var amount by remember { mutableStateOf("") }
    val viewModel: CryptoWalletViewModel = viewModel()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Receive ${wallet.symbol} ${wallet.currency}") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "Demo mode — no real ${wallet.currency} address is generated.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(16.dp))
                // QR placeholder — clearly marked as demo
                Box(
                    modifier = Modifier
                        .size(150.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Demo QR\n(${wallet.currency})",
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
                if (showAmountInput) {
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Simulated amount (${wallet.currency})") },
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            if (showAmountInput) {
                TextButton(onClick = {
                    amount.toDoubleOrNull()?.let { viewModel.receiveCrypto(wallet.id, it) }
                    onDismiss()
                }) {
                    Text("Simulate Receive")
                }
            } else {
                TextButton(onClick = { showAmountInput = true }) {
                    Text("Simulate Incoming Payment")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun ConvertToBankDialog(
    wallets: List<CryptoWallet>,
    prices: Map<String, Double>,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onConvert: (
        walletId: String,
        amountCrypto: Double,
        upiId: String,
        recipientName: String,
        onResult: (error: String?, amountInr: Double) -> Unit
    ) -> Unit
) {
    var selectedWalletId by remember { mutableStateOf(wallets.firstOrNull()?.id ?: "") }
    var amount by remember { mutableStateOf("") }
    var upiId by remember { mutableStateOf("") }
    var recipientName by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    val selectedWallet = wallets.find { it.id == selectedWalletId }
    val amountValue = amount.toDoubleOrNull()
    val price = selectedWallet?.currency?.let { prices[it] }

    AlertDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        title = { Text("Convert to Bank") },
        text = {
            Column {
                if (successMessage != null) {
                    Text(
                        successMessage!!,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    // Wallet selector
                    Text("From wallet:", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                    wallets.forEach { wallet ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedWalletId = wallet.id }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedWalletId == wallet.id,
                                onClick = { selectedWalletId = wallet.id }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("${wallet.symbol} ${wallet.currency} — ${CryptoWalletViewModel.formatCrypto(wallet.balance)}")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Amount (${selectedWallet?.currency ?: ""})") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    // Live conversion preview
                    if (selectedWallet != null && price != null && amountValue != null && amountValue > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "≈ ₹${CryptoWalletViewModel.formatInr(amountValue * price)} will be sent to bank",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = recipientName,
                        onValueChange = { recipientName = it },
                        label = { Text("Recipient name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("UPI ID / Bank account") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    if (errorMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(errorMessage!!, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                    }

                    if (isProcessing) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Processing transfer…", fontSize = 13.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (successMessage == null) {
                TextButton(
                    onClick = {
                        val amt = amountValue ?: 0.0
                        val wallet = selectedWallet
                        when {
                            wallet == null -> errorMessage = "Select a wallet"
                            amt.isNaN() || amt <= 0.0 -> errorMessage = "Enter an amount greater than 0"
                            amt > wallet.balance -> errorMessage = "Insufficient balance (available: ${CryptoWalletViewModel.formatCrypto(wallet.balance)})"
                            recipientName.isBlank() -> errorMessage = "Enter recipient name"
                            upiId.isBlank() -> errorMessage = "Enter UPI ID"
                            else -> {
                                errorMessage = null
                                onConvert(wallet.id, amt, upiId.trim(), recipientName.trim()) { err, amountInr ->
                                    if (err != null) {
                                        errorMessage = err
                                    } else {
                                        successMessage = "✓ ₹${CryptoWalletViewModel.formatInr(amountInr)} transfer completed"
                                    }
                                }
                            }
                        }
                    },
                    enabled = !isProcessing
                ) {
                    Text("Convert & Send")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Done")
                }
            }
        },
        dismissButton = {
            if (successMessage == null) {
                TextButton(onClick = onDismiss, enabled = !isProcessing) {
                    Text("Cancel")
                }
            }
        }
    )
}

@Composable
fun TransactionHistoryDialog(
    transactions: List<CryptoTransaction>,
    currency: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Transaction History") },
        text = {
            if (transactions.isEmpty()) {
                Text("No transactions yet.", fontSize = 14.sp)
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(transactions) { txn ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (txn.type == TransactionType.PAYMENT) "Sent" else "Received",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (txn.type == TransactionType.PAYMENT) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                    Text(
                                        text = "${if (txn.type == TransactionType.PAYMENT) "-" else "+"}${txn.amount} $currency",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = txn.toOrFrom, fontSize = 11.sp, maxLines = 1)
                                Text(
                                    text = "₹${CryptoWalletViewModel.formatInr(txn.valueInr)} • ${txn.status}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}