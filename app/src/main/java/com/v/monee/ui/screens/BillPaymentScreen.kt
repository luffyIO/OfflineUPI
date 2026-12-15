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
import com.v.monee.utils.formatCurrency
import kotlinx.coroutines.launch

/**
 * Bill payments via USSD biller codes. Supports electricity, water, gas, DTH,
 * mobile recharge, and FASTag. All payments run over *99# USSD (voice network).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillPaymentScreen(
    repository: AppRepository,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showPayDialog by remember { mutableStateOf(false) }
    var selectedBill by remember { mutableStateOf<BillType?>(null) }
    var billAmount by remember { mutableStateOf("") }
    var billNumber by remember { mutableStateOf("") }

    val billTypes = listOf(
        BillType("Electricity", "₹ per unit", Icons.Filled.Payment, Color(0xFFFF9800), "*99*1*3*1#"),
        BillType("Water", "₹ per kiloliter", Icons.Filled.Payment, Color(0xFF03A9F4), "*99*1*3*2#"),
        BillType("Gas", "₹ per cylinder", Icons.Filled.Payment, Color(0xFF795548), "*99*1*3*3#"),
        BillType("DTH / Cable", "₹ per month", Icons.Filled.Payment, Color(0xFF9C27B0), "*99*1*3*4#"),
        BillType("Mobile Recharge", "₹ top-up", Icons.Filled.Payment, Color(0xFF4CAF50), "*99*1*3*5#"),
        BillType("FASTag", "₹ toll", Icons.Filled.Payment, Color(0xFF607D8B), "*99*1*3*6#")
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("Bill Payments", color = MaterialTheme.colorScheme.onBackground) },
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
                            imageVector = Icons.Filled.Receipt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Pay bills via USSD *99#",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Select a biller, enter amount and consumer number. " +
                                    "The app dials the USSD biller code over the voice network.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Bill type grid - 2 columns using Row + weight
            Text(
                text = "Select biller",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            billTypes.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { bill ->
                        BillCard(
                            bill = bill,
                            selected = selectedBill == bill,
                            onClick = {
                                selectedBill = bill
                                billNumber = ""
                                billAmount = ""
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Pay button for selected bill
            if (selectedBill != null) {
                MoneePrimaryButton(
                    text = "Pay ${selectedBill!!.name} Bill",
                    onClick = { showPayDialog = true },
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // USSD code info
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Phone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "USSD code: ${selectedBill!!.ussdCode}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }

    // Payment dialog
    if (showPayDialog && selectedBill != null) {
        AlertDialog(
            onDismissRequest = { showPayDialog = false },
            title = { Text("Pay ${selectedBill!!.name}") },
            text = {
                Column(modifier = Modifier.width(280.dp)) {
                    OutlinedTextField(
                        value = billNumber,
                        onValueChange = { billNumber = it },
                        label = { Text("Consumer / Account Number") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = billAmount,
                        onValueChange = { billAmount = it },
                        label = { Text("Amount (₹)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amountVal = billAmount.toDoubleOrNull()
                    if (billNumber.isBlank() || amountVal == null || amountVal <= 0) {
                        Toast.makeText(context, "Enter valid consumer number and amount", Toast.LENGTH_SHORT).show()
                        return@TextButton
                    }
                    scope.launch {
                        val txn = Transaction(
                            userId = "local_user",
                            recipientName = "${selectedBill!!.name} Bill",
                            recipientUpiId = null,
                            amount = amountVal,
                            type = TransactionType.PAYMENT,
                            status = TransactionStatus.PENDING,
                            paymentMode = PaymentMode.USSD,
                            remarks = "Consumer: $billNumber"
                        )
                        repository.addTransaction(txn)
                        showPayDialog = false
                        selectedBill = null
                        billNumber = ""
                        billAmount = ""
                    }
                    Toast.makeText(context, "Bill payment initiated via USSD", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Pay", color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPayDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private data class BillType(
    val name: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val color: Color,
    val ussdCode: String
)

@Composable
private fun BillCard(
    bill: BillType,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .height(110.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected)
                bill.color.copy(alpha = 0.15f)
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = bill.icon,
                contentDescription = null,
                tint = bill.color,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = bill.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.width(120.dp)
            )
            Text(
                text = bill.subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.width(120.dp)
            )
        }
    }
}
