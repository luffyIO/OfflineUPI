package com.v.monee.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.v.monee.data.AppDatabase
import com.v.monee.data.CryptoPriceService
import com.v.monee.data.CryptoWallet
import com.v.monee.data.CryptoTransaction
import com.v.monee.data.TransactionType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale

/**
 * ViewModel for managing cryptocurrency wallets, prices, and transactions.
 * Balances and transaction history persist in Room; prices are live from
 * CoinGecko with an offline fallback table.
 * Demo feature: balances are simulated — no real keys or funds are managed.
 */
class CryptoWalletViewModel(
    private val priceService: CryptoPriceService = CryptoPriceService.create(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    // State holders for UI
    val wallets = androidx.compose.runtime.mutableStateListOf<CryptoWallet>()
    val transactions = androidx.compose.runtime.mutableStateListOf<CryptoTransaction>()
    val prices = androidx.compose.runtime.mutableStateOf<Map<String, Double>>(emptyMap())
    val isLoadingPrices = androidx.compose.runtime.mutableStateOf(false)
    val error = androidx.compose.runtime.mutableStateOf<String?>(null)
    val isProcessing = androidx.compose.runtime.mutableStateOf(false)

    // Room DAOs, attached from the UI layer (null until then; mutations stay in-memory)
    private var walletDao: com.v.monee.data.CryptoWalletDao? = null
    private var txnDao: com.v.monee.data.CryptoTransactionDao? = null

    init {
        // In-memory seed so the UI is never empty while Room loads
        loadWallets()
        loadTransactions()
    }

    /**
     * Attach Room storage and swap the seed data for whatever is persisted.
     * Called once from the UI; safe to call repeatedly.
     */
    fun attachDatabase(context: Context) {
        if (walletDao != null) return
        val db = AppDatabase.getInstance(context)
        walletDao = db.cryptoWalletDao()
        txnDao = db.cryptoTransactionDao()
        viewModelScope.launch(ioDispatcher) {
            try {
                val storedWallets = walletDao?.getAllWallets().orEmpty()
                if (storedWallets.isEmpty()) {
                    // First launch: persist the demo seed
                    wallets.forEach { walletDao?.insertWallet(it) }
                } else {
                    wallets.clear()
                    wallets.addAll(storedWallets)
                }
                val storedTxns = txnDao?.getAllTransactions().orEmpty()
                if (storedTxns.isNotEmpty()) {
                    transactions.clear()
                    transactions.addAll(storedTxns)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Storage is best-effort in this demo; keep in-memory state
            }
        }
    }

    private fun persistWallet(wallet: CryptoWallet) {
        val dao = walletDao ?: return
        viewModelScope.launch(ioDispatcher) { dao.updateWallet(wallet) }
    }

    private fun persistTransaction(txn: CryptoTransaction) {
        val dao = txnDao ?: return
        viewModelScope.launch(ioDispatcher) { dao.insertTransaction(txn) }
    }

    private fun loadWallets() {
        // Load sample wallets with small initial balances for demo
        wallets.addAll(listOf(
            CryptoWallet.createBitcoinWallet().copy(balance = 0.015),  // ~₹64,000
            CryptoWallet.createEthereumWallet().copy(balance = 0.5),   // ~₹65,000
            CryptoWallet.createUsdtWallet().copy(balance = 50.0)       // ~₹4,600
        ))
    }

    private fun loadTransactions() {
        if (wallets.isEmpty()) return
        transactions.addAll(listOf(
            CryptoTransaction(
                walletId = wallets[0].id,
                type = TransactionType.RECEIPT,
                amount = 0.02,
                toOrFrom = "1A1zP1eP5QGefi2DMPTfTL5SLmv7DivfNa",
                valueInr = 90000.0,
                timestamp = System.currentTimeMillis() - 3600000, // 1 hour ago
                status = "Completed"
            ),
            CryptoTransaction(
                walletId = wallets[1].id,
                type = TransactionType.PAYMENT,
                amount = 0.1,
                toOrFrom = "Vitalik Buterin",
                valueInr = 3000.0,
                timestamp = System.currentTimeMillis() - 7200000, // 2 hours ago
                status = "Completed"
            )
        ))
    }

    suspend fun fetchPrices() {
        isLoadingPrices.value = true
        error.value = null
        try {
            // Network + parsing off the main thread
            val response = withContext(ioDispatcher) {
                priceService.getPrices(
                    mapOf(
                        "ids" to "bitcoin,ethereum,tether,ripple,litecoin",
                        "vs_currencies" to "usd,inr",
                        "include_24hr_change" to "true"
                    )
                )
            }

            val priceMap = mutableMapOf<String, Double>()
            response.bitcoin?.let { priceMap["BTC"] = it.inr ?: it.usd * USD_TO_INR }
            response.ethereum?.let { priceMap["ETH"] = it.inr ?: it.usd * USD_TO_INR }
            response.tether?.let { priceMap["USDT"] = it.inr ?: it.usd * USD_TO_INR }
            response.ripple?.let { priceMap["XRP"] = it.inr ?: it.usd * USD_TO_INR }
            response.litecoin?.let { priceMap["LTC"] = it.inr ?: it.usd * USD_TO_INR }

            prices.value = priceMap
        } catch (e: CancellationException) {
            throw e // never swallow structured-cancellation
        } catch (e: Exception) {
            // Fallback to static prices (marked as offline, not an error)
            prices.value = mapOf(
                "BTC" to 4500000.0,      // ₹45 lakh
                "ETH" to 300000.0,       // ₹3 lakh
                "USDT" to 83.0,
                "XRP" to 5800.0,
                "LTC" to 91000.0
            )
            error.value = "Using offline prices"
        } finally {
            isLoadingPrices.value = false
        }
    }

    fun addWallet(currency: String, symbol: String) {
        val newWallet = CryptoWallet.forCurrency(currency) ?: return
        val wallet = newWallet.copy(symbol = symbol)
        wallets.add(wallet)
        val dao = walletDao ?: return
        viewModelScope.launch(ioDispatcher) { dao.insertWallet(wallet) }
    }

    fun updateBalance(walletId: String, newBalance: Double) {
        val index = wallets.indexOfFirst { it.id == walletId }
        if (index >= 0) {
            // Never allow a negative balance
            val updated = wallets[index].copy(balance = newBalance.coerceAtLeast(0.0))
            wallets[index] = updated
            persistWallet(updated)
        }
    }

    /**
     * Send crypto out of a wallet. Validates recipient, amount positivity and
     * balance sufficiency, records the transaction, then deducts.
     * Returns null on success or a user-readable error message.
     */
    fun sendCrypto(walletId: String, recipient: String, amount: Double): String? {
        if (recipient.isBlank()) return "Enter a recipient address"
        if (amount.isNaN() || amount <= 0.0) return "Enter an amount greater than 0"
        val index = wallets.indexOfFirst { it.id == walletId }
        if (index < 0) return "Wallet not found"
        val wallet = wallets[index]
        if (wallet.balance < amount) return "Insufficient balance"

        val price = prices.value[wallet.currency] ?: 0.0
        updateBalance(walletId, wallet.balance - amount)
        val txn = CryptoTransaction(
            walletId = walletId,
            type = TransactionType.PAYMENT,
            amount = amount,
            toOrFrom = recipient.trim(),
            valueInr = amount * price,
            status = "Completed"
        )
        transactions.add(0, txn)
        persistTransaction(txn)
        return null
    }

    /**
     * Convert crypto to INR and initiate a bank transfer (simulation).
     * Validates amount, re-reads balance at deduction time (no stale-snapshot
     * double-spend), and records a transaction through its lifecycle.
     */
    fun funneledgeToBank(
        walletId: String,
        amountInCrypto: Double,
        upiId: String,
        recipientName: String,
        onSuccess: (transactionId: String, amountInr: Double) -> Unit,
        onError: (error: String) -> Unit
    ) {
        if (recipientName.isBlank() || upiId.isBlank()) {
            onError("Enter recipient name and UPI ID")
            return
        }
        if (amountInCrypto.isNaN() || amountInCrypto <= 0.0) {
            onError("Enter an amount greater than 0")
            return
        }

        isProcessing.value = true
        viewModelScope.launch {
            try {
                val walletIndex = wallets.indexOfFirst { it.id == walletId }
                if (walletIndex < 0) {
                    onError("Wallet not found")
                    return@launch
                }

                val price = prices.value[wallets[walletIndex].currency] ?: 0.0
                if (price <= 0.0) {
                    onError("Prices not loaded yet — try again")
                    return@launch
                }
                val amountInr = amountInCrypto * price

                // Simulate network delay for bank transfer
                kotlinx.coroutines.delay(1500)

                // Re-check and deduct atomically against current state (not a stale snapshot)
                val current = wallets[walletIndex]
                if (current.id != walletId || current.balance < amountInCrypto) {
                    onError("Insufficient balance")
                    return@launch
                }
                updateBalance(walletId, current.balance - amountInCrypto)

                val transaction = CryptoTransaction(
                    walletId = walletId,
                    type = TransactionType.PAYMENT,
                    amount = amountInCrypto,
                    toOrFrom = "$recipientName ($upiId)",
                    valueInr = amountInr,
                    status = "Pending Bank Transfer"
                )
                transactions.add(0, transaction)
                persistTransaction(transaction)

                // Simulate settlement
                kotlinx.coroutines.delay(1000)

                val idx = transactions.indexOfFirst { it.id == transaction.id }
                if (idx >= 0) {
                    val completed = transaction.copy(status = "Completed")
                    transactions[idx] = completed
                    txnDao?.let { dao ->
                        viewModelScope.launch(ioDispatcher) { dao.updateTransaction(completed) }
                    }
                }

                onSuccess(transaction.id, amountInr)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError("Transfer failed")
            } finally {
                isProcessing.value = false
            }
        }
    }

    /**
     * Receive crypto into a wallet (QR simulation)
     */
    fun receiveCrypto(walletId: String, amountInCrypto: Double) {
        if (amountInCrypto.isNaN() || amountInCrypto <= 0.0) return
        viewModelScope.launch {
            val walletIndex = wallets.indexOfFirst { it.id == walletId }
            if (walletIndex < 0) return@launch
            val wallet = wallets[walletIndex]

            updateBalance(walletId, wallet.balance + amountInCrypto)

            val price = prices.value[wallet.currency] ?: 0.0
            val txn = CryptoTransaction(
                walletId = walletId,
                type = TransactionType.RECEIPT,
                amount = amountInCrypto,
                toOrFrom = "QR Code Payment",
                valueInr = amountInCrypto * price,
                status = "Completed"
            )
            transactions.add(0, txn)
            persistTransaction(txn)
        }
    }

    fun getPortfolioValue(): Double {
        val currentPrices = prices.value
        return wallets.sumOf { wallet ->
            wallet.balance * (currentPrices[wallet.currency] ?: 0.0)
        }
    }

    fun getTransactionsForWallet(walletId: String): List<CryptoTransaction> {
        return transactions.filter { it.walletId == walletId }
            .sortedByDescending { it.timestamp }
    }

    companion object {
        const val USD_TO_INR = 83.0

        fun formatInr(value: Double): String =
            NumberFormat.getNumberInstance(Locale.getDefault()).apply {
                maximumFractionDigits = 2
                minimumFractionDigits = 2
            }.format(value)

        /** Hides float artifacts: 0.009999999999999998 -> "0.01", 0.5 -> "0.5". */
        fun formatCrypto(value: Double): String =
            java.math.BigDecimal(value)
                .setScale(8, java.math.RoundingMode.HALF_DOWN)
                .stripTrailingZeros()
                .toPlainString()
    }
}