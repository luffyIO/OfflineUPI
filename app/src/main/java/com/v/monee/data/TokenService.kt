package com.v.monee.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * Service to fetch token prices and handle blockchain queries.
 * Integrates with CoinGecko for price discovery and DeFiLlama for chain data.
 */
class TokenService private constructor() {
    private val client = OkHttpClient()

    suspend fun fetchTokenPrices(tokenSymbols: List<String>): Map<String, Double> = withContext(Dispatchers.IO) {
        val result = mutableMapOf<String, Double>()
        if (tokenSymbols.isEmpty()) return@withContext result

        try {
            val symbolsParam = tokenSymbols.joinToString(",")
            val url = "https://api.coingecko.com/api/v3/simple/price?ids=${tokenSymbols.joinToString { it.lowercase() }}&vs_currencies=inr"
            val request = Request.Builder().url(url).build()
            val response = client.newCall(request).execute()
            val body = response.body?.string() ?: return@withContext result
            val json = JSONObject(body)

            tokenSymbols.forEach { symbol ->
                val price = json.optJSONObject(symbol.lowercase())?.optDouble("inr")
                if (price != null) {
                    result[symbol] = price
                }
            }
        } catch (_: Exception) {
            // Network error - return empty map
        }
        result
    }

    suspend fun getCoinGeckoId(symbol: String): String {
        return when (symbol.lowercase()) {
            "btc" -> "bitcoin"
            "eth" -> "ethereum"
            "usdt" -> "tether"
            "xrp" -> "ripple"
            "ltc" -> "litecoin"
            "bnb" -> "binancecoin"
            "matic" -> "matic-network"
            "sol" -> "solana"
            "trx" -> "tron"
            else -> symbol.lowercase()
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: TokenService? = null

        fun getInstance(): TokenService = INSTANCE ?: synchronized(this) {
            INSTANCE ?: TokenService().also { INSTANCE = it }
        }
    }
}