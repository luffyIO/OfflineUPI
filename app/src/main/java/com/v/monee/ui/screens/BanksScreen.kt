package com.v.monee.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v.monee.data.AppRepository
import com.v.monee.data.BankAccountEntity
import com.v.monee.payment.PaymentProcessor
import com.v.monee.utils.formatCurrency
import com.v.monee.utils.formatRelativeTime
import kotlinx.coroutines.launch

/**
 * Multi-bank balance dashboard. Balances are user-recorded: the app dials
 * *99*3# (NPCI's USSD session, voice network only) and the user types in
 * what the session reports. Nothing is ever fetched from the internet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BanksScreen(
    repository: AppRepository,
    onBackClick: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val paymentProcessor = remember { PaymentProcessor(context) }

    var accounts by remember { mutableStateOf(listOf<BankAccountEntity>()) }
    var showAddSheet by remember { mutableStateOf(false) }
    var recordingFor by remember { mutableStateOf<BankAccountEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<BankAccountEntity?>(null) }

    LaunchedEffect(Unit) {
        repository.allBankAccounts.collect { accounts = it }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bank Balances", color = MaterialTheme.colorScheme.onBackground) },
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
        },
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add bank")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // How-it-works explainer
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                )
            ) {
                Text(
                    text = "Balances are recorded by you: tap the phone icon, the app dials " +
                        "*99*3# (no internet, no data), the USSD session asks for your UPI PIN " +
                        "on the operator network, then type the balance it reports below.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (accounts.isEmpty()) {
                EmptyBanks()
            } else {
                // Total across banks
                val total = accounts.sumOf { it.lastKnownBalance ?: 0.0 }
                val anyUnknown = accounts.any { it.lastKnownBalance == null }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Total across ${accounts.size} bank${if (accounts.size == 1) "" else "s"}",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (anyUnknown) "≥ ${formatCurrency(total)}" else formatCurrency(total),
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (anyUnknown) {
                            Text(
                                text = "Some balances not recorded yet",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                accounts.forEach { account ->
                    BankCard(
                        account = account,
                        onRecordBalance = { recordingFor = account },
                        onDelete = { deleteCandidate = account },
                        onSetDefault = {
                            scope.launch { repository.setDefaultBankAccount(account) }
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            Spacer(modifier = Modifier.height(88.dp)) // FAB clearance
        }
    }

    // Add-bank sheet
    if (showAddSheet) {
        AddBankSheet(
            onDismiss = { showAddSheet = false },
            onAdd = { bankName, nickname, lastFour, upiId ->
                scope.launch {
                    repository.addBankAccount(
                        BankAccountEntity(
                            bankName = bankName,
                            accountNickname = nickname,
                            lastFourDigits = lastFour,
                            upiId = upiId,
                            isDefault = false
                        )
                    )
                }
                showAddSheet = false
            }
        )
    }

    // Record-balance dialog
    recordingFor?.let { account ->
        RecordBalanceDialog(
            account = account,
            onDismiss = { recordingFor = null },
            onConfirm = { balanceText ->
                val value = balanceText.toDoubleOrNull()
                when {
                    value == null || value.isNaN() || value.isInfinite() ->
                        Toast.makeText(context, "Enter a valid amount", Toast.LENGTH_SHORT).show()
                    value < 0 ->
                        Toast.makeText(context, "Balance cannot be negative", Toast.LENGTH_SHORT).show()
                    value > 99_999_999.0 ->
                        Toast.makeText(context, "Amount too large", Toast.LENGTH_SHORT).show()
                    else -> {
                        scope.launch {
                            repository.recordBankBalance(account.id, value)
                        }
                        Toast.makeText(context, "Balance saved for ${account.bankName}", Toast.LENGTH_SHORT).show()
                    }
                }
                recordingFor = null
            },
            onDialUssd = {
                val result = paymentProcessor.checkBalance()
                Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
            }
        )
    }

    // Delete confirmation
    deleteCandidate?.let { account ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Remove ${account.bankName}?") },
            text = { Text("This removes the account from the dashboard. Your transactions are not affected.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { repository.deleteBankAccount(account) }
                    deleteCandidate = null
                }) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun BankCard(
    account: BankAccountEntity,
    onRecordBalance: () -> Unit,
    onDelete: () -> Unit,
    onSetDefault: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalance,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = account.bankName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        val subtitle = buildString {
                            if (account.accountNickname.isNotBlank()) append(account.accountNickname)
                            if (account.lastFourDigits.isNotBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append("A/C ••${account.lastFourDigits}")
                            }
                            if (account.upiId.isNotBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append(account.upiId)
                            }
                        }
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (!account.isDefault) {
                    AssistChip(
                        onClick = onSetDefault,
                        label = { Text("Set default", fontSize = 11.sp) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = account.lastKnownBalance?.let { formatCurrency(it) } ?: "Not recorded",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (account.lastKnownBalance != null) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                    Text(
                        text = account.balanceUpdatedAt?.let { "Updated ${formatRelativeTime(it)}" }
                            ?: "Never updated",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Remove account",
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                    // Dial *99*3# right from the card
                    FilledTonalIconButton(onClick = onRecordBalance) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = "Record balance (dials *99*3#)",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyBanks() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.AccountBalance,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No banks added",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Add each bank linked to your *99# profile,\nthen record its balance after checking via USSD",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddBankSheet(
    onDismiss: () -> Unit,
    onAdd: (bankName: String, nickname: String, lastFour: String, upiId: String) -> Unit
) {
    var bankName by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var lastFour by remember { mutableStateOf("") }
    var upiId by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "Add a bank",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = bankName,
                onValueChange = { bankName = it },
                label = { Text("Bank name (e.g., SBI)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it },
                label = { Text("Nickname (optional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = lastFour,
                onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) lastFour = it },
                label = { Text("Last 4 digits of account (optional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = upiId,
                onValueChange = { upiId = it },
                label = { Text("UPI ID for this bank (optional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = { if (bankName.isNotBlank()) onAdd(bankName.trim(), nickname.trim(), lastFour.trim(), upiId.trim()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = bankName.isNotBlank()
            ) {
                Text("Add Bank", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun RecordBalanceDialog(
    account: BankAccountEntity,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    onDialUssd: () -> Unit
) {
    var balanceText by remember { mutableStateOf(account.lastKnownBalance?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record balance — ${account.bankName}") },
        text = {
            Column {
                Text(
                    text = "After the *99*3# session shows your balance, type it here. Stored on-device only.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { balanceText = it },
                    label = { Text("Balance (₹)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onDialUssd) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Dial *99*3# first")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(balanceText) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
