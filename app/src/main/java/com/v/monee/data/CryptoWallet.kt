package com.v.monee.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.*

/**
 * Represents a cryptocurrency wallet in Monee app.
 * Demo data only — balances are simulated, no real keys or funds are managed.
 */
@Entity(tableName = "crypto_wallets")
data class CryptoWallet(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val currency: String, // BTC, ETH, etc.
    val symbol: String, // ₿, Ξ, etc.
    val balance: Double,
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val BTC = "BTC"
        const val ETH = "ETH"
        const val USDT = "USDT"
        const val LTC = "LTC"
        const val XRP = "XRP"

        fun createBitcoinWallet(): CryptoWallet = CryptoWallet(
            currency = BTC,
            symbol = "₿",
            balance = 0.00000001 // Small initial balance for demo
        )

        fun createEthereumWallet(): CryptoWallet = CryptoWallet(
            currency = ETH,
            symbol = "Ξ",
            balance = 0.00000001
        )

        fun createUsdtWallet(): CryptoWallet = CryptoWallet(
            currency = USDT,
            symbol = "₮",
            balance = 0.00000001
        )

        fun createLitecoinWallet(): CryptoWallet = CryptoWallet(
            currency = LTC,
            symbol = "Ł",
            balance = 0.00000001
        )

        fun createXrpWallet(): CryptoWallet = CryptoWallet(
            currency = XRP,
            symbol = "X",
            balance = 0.00000001
        )

        /** Factory for the currency picker; returns null for unsupported codes. */
        fun forCurrency(currency: String): CryptoWallet? = when (currency) {
            BTC -> createBitcoinWallet()
            ETH -> createEthereumWallet()
            USDT -> createUsdtWallet()
            LTC -> createLitecoinWallet()
            XRP -> createXrpWallet()
            else -> null
        }
    }
}