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
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v.monee.data.AppRepository
import com.v.monee.data.CreditCardEntity
import com.v.monee.data.CardType
import com.v.monee.data.CoinTransactionType
import com.v.monee.ui.kit.*
import com.v.monee.ui.theme.GenZColors
import kotlinx.coroutines.launch

/**
 * Credit Card Management Screen — CRED-style.
 * Add credit cards, view outstanding balances, due dates, and pay bills.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditCardScreen(
    repository: AppRepository,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var cards by remember { mutableStateOf(listOf<CreditCardEntity>()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var cardHolderName by remember { mutableStateOf("") }
    var cardNumber by remember { mutableStateOf("") }
    var expiryDate by remember { mutableStateOf("") }
    var cvv by remember { mutableStateOf("") }
    var bankName by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        scope.launch {
            repository.seedInitialData()
        }
        repository.allCreditCards.collect { cards = it }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("Credit Cards", color = Color.White) },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Welcome header
            Text(
                text = "My Credit Cards",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = "Manage all your credit cards in one place",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // Total outstanding
            val totalOutstanding = cards.sumOf { it.outstandingBalance }
            val totalLimit = cards.sumOf { it.creditLimit }
            val utilization = if (totalLimit > 0) (totalOutstanding / totalLimit * 100).toInt() else 0

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Total Outstanding",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                            Text(
                                text = "₹${totalOutstanding.toInt()}",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Credit Utilization",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                            Text(
                                text = "$utilization%",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (utilization > 70) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    val progress = if (totalLimit > 0) (totalOutstanding / totalLimit).toFloat() else 0f
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        progress = progress.coerceIn(0f, 1f),
                        color = if (progress > 0.7f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Cards list
            Text(
                text = "Credit Cards",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            if (cards.isEmpty()) {
                MoneeEmptyState(
                    icon = Icons.Default.CreditCard,
                    title = "No credit cards added",
                    description = "Add your first credit card to track dues and earn CRED coins",
                    onPrimaryAction = { showAddDialog = true },
                    primaryActionLabel = "Add Card",
                    modifier = Modifier.fillMaxWidth(),
                    accentColor = MaterialTheme.colorScheme.primary
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(cards, key = { it.id }) { card ->
                        CreditCardItem(
                            card = card,
                            onPay = {
                                scope.launch {
                                    repository.updateCardBalance(
                                        card.id,
                                        card.outstandingBalance,
                                        System.currentTimeMillis(),
                                        card.outstandingBalance
                                    )
                                    repository.earnCoins(
                                        (card.outstandingBalance / 100).toInt(),
                                        "Paid ${card.bankName} credit card bill",
                                        CoinTransactionType.PAYMENT_MADE,
                                        card.id
                                    )
                                    Toast.makeText(context, "₹${card.outstandingBalance.toInt()} paid to ${card.bankName}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onEdit = { },
                            onDelete = {
                                scope.launch {
                                    repository.deleteCreditCard(card)
                                    cards = cards.filter { it.id != card.id }
                                }
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            MoneePrimaryButton(
                text = "Add Credit Card",
                onClick = { showAddDialog = true },
                icon = Icons.Default.Add,
                modifier = Modifier.fillMaxWidth().height(56.dp)
            )
        }
    }

    // Add card dialog
    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Credit Card") },
            text = {
                Column(modifier = Modifier.width(280.dp)) {
                    OutlinedTextField(
                        value = cardHolderName,
                        onValueChange = { cardHolderName = it },
                        label = { Text("Card Holder Name") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = cardNumber,
                        onValueChange = { cardNumber = it.filter { it.isDigit() }.take(16) },
                        label = { Text("Card Number") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = expiryDate,
                            onValueChange = { expiryDate = it.filter { it.isDigit() }.take(4) },
                            label = { Text("MM/YY") },
                            modifier = Modifier.weight(0.5f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = cvv,
                            onValueChange = { cvv = it.filter { it.isDigit() }.take(3) },
                            label = { Text("CVV") },
                            modifier = Modifier.weight(0.3f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = bankName,
                            onValueChange = { bankName = it },
                            label = { Text("Bank") },
                            modifier = Modifier.weight(0.5f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (cardHolderName.isBlank() || cardNumber.length < 4 || expiryDate.length < 4 || cvv.length < 3 || bankName.isBlank()) {
                        Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
                        return@TextButton
                    }
                    scope.launch {
                        val last4 = cardNumber.takeLast(4)
                        val masked = "XXXX-XXXX-XXXX-$last4"
                        val expiryParts = expiryDate.split("/")
                        val month = if (expiryParts.isNotEmpty()) expiryParts[0].toIntOrNull() ?: 1 else 1
                        val yearPart = if (expiryParts.size > 1) expiryParts[1] else "25"
                        val year = ("20$yearPart").toIntOrNull() ?: 2025
                        val card = CreditCardEntity(
                            userId = "local_user",
                            cardHolderName = cardHolderName,
                            cardNumberLast4 = last4,
                            cardNumberMasked = masked,
                            expiryMonth = month,
                            expiryYear = year,
                            bankName = bankName,
                            cardType = CardType.CREDIT.name,
                            creditLimit = 100000.0,
                            outstandingBalance = 0.0,
                            dueDate = 5,
                            statementDate = 20,
                            isDefault = cards.isEmpty(),
                            cardColor = "#FF6B6B",
                            cardGradientStart = "#FF6B6B",
                            cardGradientEnd = "#4ECDC4"
                        )
                        repository.addCreditCard(card)
                        cards = cards + card
                        cardHolderName = ""
                        cardNumber = ""
                        expiryDate = ""
                        cvv = ""
                        bankName = ""
                        showAddDialog = false
                        Toast.makeText(context, "Card added successfully!", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text("Add Card", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CreditCardItem(
    card: CreditCardEntity,
    onPay: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = card.bankName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = card.cardNumberMasked,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = FontFamily.Monospace
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${card.expiryMonth.toString().padStart(2, '0')}/${card.expiryYear % 100}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Text(
                    text = card.cardHolderName.take(1).uppercase(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Outstanding",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "₹${card.outstandingBalance.toInt()}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Column {
                    Text(
                        text = "Due Date",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "${card.dueDate}th",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            MoneePrimaryButton(
                text = "Pay Now",
                onClick = onPay,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                gradientColors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
            )
        }
    }
}
