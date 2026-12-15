package com.v.monee.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents a price alert for a cryptocurrency.
 * When price crosses threshold, a notification is shown.
 * Users can set "notify when BTC > ₹50 lakh" or "notify when ETH < ₹2.5 lakh".
 */
@Entity(tableName = "price_alerts")
data class PriceAlert(
    @PrimaryKey val id: String = java.util.UUID.randomUUID().toString(),
    val currency: String,           // BTC, ETH, etc.
    val targetPrice: Double,      // Target INR price
    val isAbove: Boolean,         // true = notify when price > target, false = notify when price < target
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)