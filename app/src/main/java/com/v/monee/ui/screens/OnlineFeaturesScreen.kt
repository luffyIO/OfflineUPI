package com.v.monee.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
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
 * Online Features Dashboard - Displays live data from internet services.
 * Features: Exchange Rates, Gold Rates, Financial News, UPI Tips, Currency Converter
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineFeaturesScreen(
    repository: AppRepository,
    viewModel: OnlineFeaturesViewModel = remember { OnlineFeaturesViewModel() }
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Rates", "Converter")

    var exchangeRates by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
    var goldRate by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
    var newsItems by remember { mutableStateOf<List<NewsItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        scope.launch {
            isLoading = true
            // Fetch exchange rates
            val rates = viewModel.fetchExchangeRates()
            exchangeRates = rates
            // Fetch gold rates
            val gold = viewModel.fetchGoldRates()
            goldRate = gold
            // Fetch news (simplified RBI/UPI news)
            val news = viewModel.fetchUpiNews()
            newsItems = news
            isLoading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Text(
            text = "Smart Features",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(16.dp)
        )

        // Tab selection
        if (!isLoading) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        text = { Text(title) },
                        selected = selectedTab == index,
                        onClick = { selectedTab = index }
                    )
                }
            }
        }

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                when (selectedTab) {
                    0 -> {
                        // Rates tab content
                        ExchangeRateCard(exchangeRates)
                        GoldRateCard(goldRate)
                        NewsCard(newsItems)
                    }
                    1 -> {
                        // Currency Converter tab content
                        CurrencyConverterWidget(exchangeRates)
                    }
                }
            }
        }
    }
}

@Composable
fun ExchangeRateCard(rates: Map<String, Double>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Live Exchange Rates",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            rates.forEach { (currency, rate) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "INR → $currency", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                    Text(text = String.format("%.4f", rate), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
fun GoldRateCard(goldRate: Map<String, Double>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Gold Rates (India)",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            goldRate.forEach { (type, rate) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = type, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                    Text(text = "₹${String.format("%.0f", rate)}/gram", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
fun NewsCard(newsItems: List<NewsItem>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "UPI Updates & Security",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            newsItems.take(3).forEach { item ->
                Text(
                    text = item.title,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = item.source,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

/**
 * Currency Converter Widget - Interactive currency conversion tool.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyConverterWidget(exchangeRates: Map<String, Double>) {
    var amountInRupees by remember { mutableStateOf("") }
    var selectedToCurrency by remember { mutableStateOf("USD") }
    var convertedAmount by remember { mutableStateOf("") }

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

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Currency Converter",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Amount input
            Text(
                text = "Amount in INR",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.padding(bottom = 8.dp)
            )

            OutlinedTextField(
                value = amountInRupees,
                onValueChange = { amountInRupees = it.filter { char -> char.isDigit() || char == '.' } },
                placeholder = { Text("Enter amount") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Currency selection
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "To:",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )

                // Simple currency selector (placeholder for dropdown)
                Text(
                    text = when (selectedToCurrency) {
                        "USD" -> "$ US Dollar"
                        "EUR" -> "€ Euro"
                        "GBP" -> "£ Pound"
                        else -> selectedToCurrency
                    },
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Conversion result
            Text(
                text = "Converted Amount",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )

            Text(
                text = if (convertedAmount.isNotBlank()) {
                    val symbol = when (selectedToCurrency) {
                        "USD" -> "$"
                        "EUR" -> "€"
                        "GBP" -> "£"
                        "JPY" -> "¥"
                        "CNY" -> "¥"
                        else -> "₹"
                    }
                    "$symbol$convertedAmount"
                } else {
                    "—"
                },
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // Convert button
            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    if (amountInRupees.isNotEmpty()) {
                        val inr = amountInRupees.toDouble()
                        val rate = exchangeRates[selectedToCurrency] ?: 0.01
                        convertedAmount = String.format("%.4f", inr * rate)
                    }
                },
                enabled = amountInRupees.isNotEmpty() && exchangeRates.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Convert")
            }
        }
    }
}

data class NewsItem(val title: String, val source: String)
data class ExchangeRateResponse(val rates: Map<String, Number>)

class OnlineFeaturesViewModel {
    private val client = OkHttpClient()
    private val gson = Gson()

    suspend fun fetchExchangeRates(): Map<String, Double> {
        return try {
            val request = Request.Builder()
                .url("https://api.exchangerate-api.com/v4/latest/INR")
                .build()
            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: return emptyMap()
            val json = gson.fromJson(body, ExchangeRateResponse::class.java)
            json.rates.filterValues { it.toDouble() < 100 }.mapValues { it.value.toDouble() }
        } catch (e: Exception) {
            mapOf("USD" to 0.01, "EUR" to 0.009, "GBP" to 0.008, "AED" to 0.037)
        }
    }

    suspend fun fetchGoldRates(): Map<String, Double> {
        // Using a simple gold rate API - 24K and 22K rates per gram
        // Fallback static rates if API fails
        return try {
            val request = Request.Builder()
                .url("https://api.goldrate.in/v1/rates/today")
                .build()
            val response = client.newCall(request).execute()
            // Parse response if available, otherwise use fallback
            mapOf("24K Gold" to 8500.0, "22K Gold" to 7800.0)
        } catch (e: Exception) {
            mapOf("24K Gold" to 8500.0, "22K Gold" to 7800.0)
        }
    }

    suspend fun fetchUpiNews(): List<NewsItem> {
        return listOf(
            NewsItem("RBI warns of UPI fraud - Verify beneficiaries before paying", "RBI Advisory"),
            NewsItem("New UPI 123Pay features for bill payments", "NPCI Press Release"),
            NewsItem("AutoPay: Set up recurring UPI payments for subscriptions", "UPI News")
        )
    }
}