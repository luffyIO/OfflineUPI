package com.v.monee.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Supported blockchains for native coin wallets.
 * Each blockchain has its own token standard and explorer URL.
 */
enum class Blockchain(
    val chainId: Long,
    val symbol: String,
    val explorerUrl: String,
    val nativeToken: String
) {
    BITCOIN(0, "BTC", "https://blockstream.info", "BTC"),
    ETHEREUM(1, "ETH", "https://etherscan.io", "ETH"),
    BSC(56, "BSC", "https://bscscan.com", "BNB"),
    POLYGON(137, "MATIC", "https://polygonscan.com", "MATIC"),
    TRON(726, "TRX", "https://tronscan.org", "TRX"),
    SOLANA(1, "SOL", "https://solscan.io", "SOL");

    companion object {
        fun fromSymbol(symbol: String): Blockchain? = values().find { it.symbol == symbol }
    }
}

/**
 * Represents a token held on a specific blockchain.
 * Tokens are fetched from CoinGecko or similar APIs.
 */
@Entity(tableName = "tokens")
data class CryptoToken(
    @PrimaryKey val contractAddress: String,  // For native coins, use chain-specific address
    val chainId: Long,
    val symbol: String,
    val name: String,
    val decimals: Int,
    val logoUrl: String,
    val priceUsd: Double = 0.0,
    val priceInr: Double = 0.0,
    val balance: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
) {
    /** For native coins, contractAddress is empty and this returns the native symbol */
    val isNative: Boolean get() = contractAddress.isEmpty()

    companion object {
        fun native(chain: Blockchain, balance: Double = 0.0): CryptoToken {
            return CryptoToken(
                contractAddress = "",
                chainId = chain.chainId,
                symbol = chain.symbol,
                name = "${chain.name}",
                decimals = when (chain) {
                    Blockchain.BITCOIN -> 8
                    Blockchain.ETHEREUM -> 18
                    Blockchain.BSC -> 18
                    Blockchain.POLYGON -> 18
                    Blockchain.TRON -> 6
                    Blockchain.SOLANA -> 9
                },
                logoUrl = "",
                balance = balance
            )
        }
    }
}