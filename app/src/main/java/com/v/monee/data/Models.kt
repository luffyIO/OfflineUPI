package com.v.monee.data

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import java.util.*

@Parcelize
data class User(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val mobileNumber: String,
    val upiId: String,
    val email: String? = null,
    val profileImageUrl: String? = null,
    val isBiometricEnabled: Boolean = false,
    val dailyLimit: Double = 100000.0,
    val perTransactionLimit: Double = 100000.0,
    val isEmergencyModeEnabled: Boolean = true,
    val preferredLanguage: String = "en",
    val createdAt: Long = System.currentTimeMillis(),
    val lastLoginAt: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
data class BankAccount(
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val bankName: String,
    val accountNumber: String,
    val ifscCode: String,
    val upiId: String,
    val isDefault: Boolean = false,
    val bankLogo: String? = null,
    val ussdCode: String = "*99#",
    val isActive: Boolean = true
) : Parcelable

@Parcelize
data class GeoLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float? = null
) : Parcelable

enum class TransactionType {
    PAYMENT,
    RECEIPT,
    REFUND,
    SPLIT_BILL,
    EMERGENCY_PAYMENT
}

enum class TransactionStatus {
    PENDING,
    SUCCESS,
    FAILED,
    CANCELLED,
    QUEUED,
    PROCESSING
}

enum class PaymentMode {
    USSD,
    SMS,
    UPI_APP,
    QR_SCAN,
    VOICE_COMMAND,
    EMERGENCY,
    SCHEDULED
}

@Parcelize
data class Contact(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val mobileNumber: String? = null,
    val upiId: String? = null,
    val email: String? = null,
    val profileImage: String? = null,
    val isFavorite: Boolean = false,
    val transactionCount: Int = 0,
    val lastTransactionAt: Long? = null,
    val isMerchant: Boolean = false,
    val category: String? = null
) : Parcelable

@Parcelize
data class Receipt(
    val id: String = UUID.randomUUID().toString(),
    val transactionId: String,
    val merchantName: String,
    val amount: Double,
    val timestamp: Long,
    val qrCode: String? = null,
    val signature: String,
    val pdfPath: String? = null,
    val items: List<ReceiptItem> = emptyList(),
    val gstAmount: Double? = null,
    val discount: Double? = null,
    val totalAmount: Double
) : Parcelable

@Parcelize
data class ReceiptItem(
    val name: String,
    val quantity: Int,
    val unitPrice: Double,
    val totalPrice: Double,
    val gstRate: Double? = null
) : Parcelable

@Parcelize
data class SplitBill(
    val id: String = UUID.randomUUID().toString(),
    val creatorId: String,
    val title: String,
    val description: String? = null,
    val totalAmount: Double,
    val createdAt: Long = System.currentTimeMillis(),
    val status: SplitBillStatus = SplitBillStatus.ACTIVE,
    val participants: List<SplitParticipant>,
    val isOffline: Boolean = true
) : Parcelable

@Parcelize
data class SplitParticipant(
    val contactId: String,
    val name: String,
    val upiId: String? = null,
    val mobileNumber: String? = null,
    val shareAmount: Double,
    val status: PaymentStatus = PaymentStatus.PENDING,
    val paidAt: Long? = null
) : Parcelable

enum class SplitBillStatus {
    ACTIVE,
    COMPLETED,
    CANCELLED,
    EXPIRED
}

enum class PaymentStatus {
    PENDING,
    PAID,
    DECLINED,
    REMINDED
}

@Parcelize
data class VoiceCommand(
    val id: String = UUID.randomUUID().toString(),
    val rawText: String,
    val parsedCommand: ParsedCommand,
    val confidence: Float,
    val timestamp: Long = System.currentTimeMillis(),
    val isExecuted: Boolean = false,
    val errorMessage: String? = null
) : Parcelable

@Parcelize
data class ParsedCommand(
    val action: CommandAction,
    val amount: Double? = null,
    val recipient: String? = null,
    val remarks: String? = null,
    val isConfirmation: Boolean = false
) : Parcelable

enum class CommandAction {
    SEND_MONEY,
    CHECK_BALANCE,
    REQUEST_MONEY,
    SHOW_HISTORY,
    SHOW_ANALYTICS,
    EMERGENCY_PAYMENT,
    UNKNOWN
}

@Parcelize
data class SecuritySettings(
    val isBiometricEnabled: Boolean = false,
    val isPinEnabled: Boolean = true,
    val pinLength: Int = 4,
    val autoLockTime: Int = 5, // minutes
    val isScreenshotBlocked: Boolean = true,
    val isAppLockEnabled: Boolean = false,
    val fraudDetectionEnabled: Boolean = true,
    val maxDailyTransactions: Int = 20,
    val suspiciousPatternDetection: Boolean = true,
    val locationTracking: Boolean = true
) : Parcelable

@Parcelize
data class AnalyticsData(
    val totalSpent: Double = 0.0,
    val totalReceived: Double = 0.0,
    val transactionCount: Int = 0,
    val averageTransactionAmount: Double = 0.0,
    val mostUsedCategory: String? = null,
    val spendingByCategory: Map<String, Double> = emptyMap(),
    val dailySpending: Map<Long, Double> = emptyMap(),
    val monthlySpending: Map<String, Double> = emptyMap(),
    val topRecipients: List<ContactSpending> = emptyList()
) : Parcelable

@Parcelize
data class ContactSpending(
    val contactId: String,
    val name: String,
    val totalAmount: Double,
    val transactionCount: Int
) : Parcelable

@Parcelize
data class PendingTransaction(
    val transaction: Transaction,
    val scheduledAt: Long? = null,
    val retryAttempts: Int = 0,
    val lastAttemptAt: Long? = null,
    val nextRetryAt: Long? = null
) : Parcelable

@Parcelize
data class EmergencyContact(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val relationship: String,
    val mobileNumber: String,
    val upiId: String? = null,
    val isTrusted: Boolean = false,
    val maxEmergencyAmount: Double = 5000.0
) : Parcelable

@Parcelize
data class MerchantQRData(
    val upiId: String,
    val merchantName: String,
    val merchantCode: String? = null,
    val amount: Double? = null,
    val category: String? = null,
    val isDynamic: Boolean = false,
    val validUntil: Long? = null
) : Parcelable

/*────────────────────────────────────────────────────────────
  CRED-like features: Credit Card Management
────────────────────────────────────────────────────────────*/

@Parcelize
data class CreditCard(
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val cardHolderName: String,
    val cardNumberLast4: String,
    val cardNumberMasked: String,
    val expiryMonth: Int,
    val expiryYear: Int,
    val cvv: String? = null,
    val bankName: String,
    val cardType: CardType = CardType.CREDIT,
    val creditLimit: Double = 0.0,
    val outstandingBalance: Double = 0.0,
    val dueDate: Int = 1, // Day of month
    val statementDate: Int = 15, // Day of month
    val isAutoPayEnabled: Boolean = false,
    val upiId: String? = null,
    val cardColor: String = "#FF6B6B", // Hex color
    val cardGradientStart: String = "#FF6B6B",
    val cardGradientEnd: String = "#4ECDC4",
    val isDefault: Boolean = false,
    val isActive: Boolean = true,
    val addedAt: Long = System.currentTimeMillis(),
    val lastPaymentDate: Long? = null,
    val lastPaymentAmount: Double = 0.0
) : Parcelable

enum class CardType {
    CREDIT,
    DEBIT,
    PREPAID
}

@Parcelize
data class CreditScore(
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val score: Int, // 300-900
    val bureau: CreditBureau = CreditBureau.CRIF,
    val category: ScoreCategory = ScoreCategory.GOOD,
    val factors: List<CreditFactor> = emptyList(),
    val checkedAt: Long = System.currentTimeMillis(),
    val previousScore: Int? = null
) : Parcelable

enum class CreditBureau {
    CRIF,
    CIBIL,
    EXPERIAN,
    EQUIFAX
}

enum class ScoreCategory(val label: String, val minScore: Int, val maxScore: Int, val color: String) {
    POOR("Poor", 300, 549, "#FF4757"),
    AVERAGE("Average", 550, 649, "#FFA502"),
    GOOD("Good", 650, 749, "#2ED573"),
    EXCELLENT("Excellent", 750, 900, "#1E90FF")
}

@Parcelize
data class CreditFactor(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val impact: FactorImpact,
    val description: String
) : Parcelable

enum class FactorImpact {
    POSITIVE,
    NEGATIVE,
    NEUTRAL
}

/*────────────────────────────────────────────────────────────
  CRED Coins / Rewards System
────────────────────────────────────────────────────────────*/

@Parcelize
data class CREDCoins(
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val balance: Int = 0,
    val totalEarned: Int = 0,
    val totalRedeemed: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
data class CoinTransaction(
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val amount: Int, // Positive = earned, Negative = redeemed
    val type: CoinTransactionType,
    val description: String,
    val referenceId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) : Parcelable

enum class CoinTransactionType {
    PAYMENT_MADE,
    BILL_PAID,
    REFERRAL,
    PROMOTIONAL,
    REDEMPTION,
    EXPIRED
}

/*────────────────────────────────────────────────────────────
  CRED Store / Rewards Catalog
────────────────────────────────────────────────────────────*/

@Parcelize
data class Reward(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String,
    val coinsRequired: Int,
    val category: RewardCategory,
    val imageUrl: String? = null,
    val brandName: String? = null,
    val discountPercentage: Int? = null,
    val maxDiscount: Double? = null,
    val minSpend: Double? = null,
    val validUntil: Long? = null,
    val isActive: Boolean = true,
    val stockCount: Int? = null, // null = unlimited
    val createdAt: Long = System.currentTimeMillis()
) : Parcelable

enum class RewardCategory {
    CASHBACK,
    DISCOUNT,
    PRODUCT,
    EXPERIENCE,
    TRAVEL,
    DINING
}

@Parcelize
data class RewardRedemption(
    val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val rewardId: String,
    val rewardTitle: String,
    val coinsSpent: Int,
    val status: RedemptionStatus = RedemptionStatus.PENDING,
    val redeemedAt: Long = System.currentTimeMillis(),
    val couponCode: String? = null
) : Parcelable

enum class RedemptionStatus {
    PENDING,
    COMPLETED,
    FAILED,
    EXPIRED
}