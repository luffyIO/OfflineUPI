package com.v.monee.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.QueryMap

/**
 * Service to fetch cryptocurrency prices from CoinGecko API.
 * Free tier allows 50 calls/minute without API key.
 */
interface CryptoPriceService {
    @GET("simple/price")
    suspend fun getPrices(
        @QueryMap params: Map<String, String>
    ): CryptoPriceResponse

    companion object {
        private const val BASE_URL = "https://api.coingecko.com/api/v3/"

        fun create(): CryptoPriceService {
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(CryptoPriceService::class.java)
        }
    }
}

data class CryptoPriceResponse(
    val bitcoin: CryptoPriceData? = null,
    val ethereum: CryptoPriceData? = null,
    val tether: CryptoPriceData? = null,
    val ripple: CryptoPriceData? = null,
    val litecoin: CryptoPriceData? = null
) {
    operator fun get(currency: String): CryptoPriceData? {
        return when (currency.lowercase()) {
            "btc" -> bitcoin
            "eth" -> ethereum
            "usdt" -> tether
            "xrp" -> ripple
            "ltc" -> litecoin
            else -> null
        }
    }
}

data class CryptoPriceData(
    val usd: Double,
    val inr: Double? = null,
    val change_24h: Double? = null
)