package com.v.monee.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v.monee.data.AppRepository
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import com.google.gson.Gson

/**
 * Currency Converter - Interactive tool to convert between currencies.
 * Uses live exchange rates from the forex API when online.
 * Falls back to static rates when offline or API unavailable.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyConverterScreen(
    repository: AppRepository,
    viewModel: CurrencyConverterViewModel = remember { CurrencyConverterViewModel() }
) {
    var amountInRupees by remember { mutableStateOf("") }
    var selectedFromCurrency by remember { mutableStateOf("INR") }
    var selectedToCurrency by remember { mutableStateOf("USD") }
    var convertedAmount by remember { mutableStateOf("") }
    var exchangeRates by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
    var isLoadingRates by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // Available currencies for conversion
    val currencies = listOf(
        "INR" to "₹ Indian Rupee",
        "USD" to "$ US Dollar",
        "EUR" to "€ Euro",
        "GBP" to "£ Pound Sterling",
        "AED" to "د.إ UAE Dirham",
        "AUD" to "A$ Australian Dollar",
        "CAD" to "C$ Canadian Dollar",
        "CNY" to "¥ Chinese Yuan",
        "JPY" to "¥ Japanese Yen",
        "SGD" to "S$ Singapore Dollar"
    )

    LaunchedEffect(Unit) {
        scope.launch {
            isLoadingRates = true
            exchangeRates = viewModel.fetchExchangeRates()
            isLoadingRates = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Text(
            text = "Currency Converter",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        // Amount input
        Text(
            text = "Amount in INR",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        OutlinedTextField(
            value = amountInRupees,
            onValueChange = { amountInRupees = it.filter { char -> char.isDigit() || char == '.' } },
            placeholder = { Text("Enter amount") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
            )
        )

        // Currency selection row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // From currency (always INR for simplicity)
            Text(
                text = "From:",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )

            // To currency dropdown
            Box {
                OutlinedButton(
                    onClick = { /* Will implement dropdown later */ },
                    modifier = Modifier
                        .width(120.dp)
                        .height(48.dp)
                ) {
                    Text(text = selectedToCurrency, fontSize = 14.sp)
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Select currency",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Conversion result
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = MaterialTheme.shapes.medium
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Converted Amount",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                Text(
                    text = if (convertedAmount.isNotBlank()) convertedAmount else "—",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )

                Text(
                    text = "1 INR = ${exchangeRates[selectedToCurrency]?.let { String.format("%.4f", it) } ?: "--"} $selectedToCurrency",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }

        // Action buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(
                onClick = {
                    amountInRupees = ""
                    convertedAmount = ""
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Clear")
            }

            Spacer(modifier = Modifier.width(12.dp))

            Button(
                onClick = {
                    if (amountInRupees.isNotEmpty()) {
                        val inr = amountInRupees.toDouble()
                        val rate = exchangeRates[selectedToCurrency] ?: 0.01
                        convertedAmount = String.format("%.4f", inr * rate)
                    }
                },
                enabled = amountInRupees.isNotEmpty() && exchangeRates.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Text("Convert")
            }
        }

        // Loading indicator
        if (isLoadingRates) {
            Spacer(modifier = Modifier.height(16.dp))
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }

        // Offline fallback indicator
        if (amountInRupees.isNotEmpty() && exchangeRates.isEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Using offline rates",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
    }
}

/** ViewModel for currency conversion with network requests */
class CurrencyConverterViewModel {
    private val client = OkHttpClient()
    private val gson = Gson()

    suspend fun fetchExchangeRates(): Map<String, Double> {
        return try {
            val request = Request.Builder()
                .url("https://api.exchangerate-api.com/v4/latest/INR")
                .build()
            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: return defaultRates()
            val json = gson.fromJson(body, CurrencyResponse::class.java)
            json.rates.filterValues { it.toDouble() < 100 }.mapValues { it.value.toDouble() }
        } catch (e: Exception) {
            defaultRates()
        }
    }

    private fun defaultRates(): Map<String, Double> {
        return mapOf(
            "USD" to 0.012,
            "EUR" to 0.011,
            "GBP" to 0.0095,
            "AED" to 0.044,
            "AUD" to 0.018,
            "CAD" to 0.016,
            "CNY" to 0.085,
            "JPY" to 1.8,
            "SGD" to 0.016
        )
    }
}

data class CurrencyResponse(val rates: Map<String, Number>)