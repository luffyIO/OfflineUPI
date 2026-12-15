package com.v.monee.data

import android.content.Context
import android.os.Parcelable
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.parcelize.Parcelize
import java.util.UUID

/**
 * Represents a cryptocurrency transaction for the wallet feature
 */
@Parcelize
@Entity(tableName = "crypto_transactions")
data class CryptoTransaction(
    @PrimaryKey val id: String = java.util.UUID.randomUUID().toString(),
    val walletId: String,
    val type: TransactionType,
    val amount: Double,
    val toOrFrom: String,
    val valueInr: Double,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "Pending"
) : Parcelable


class Converters {
    @TypeConverter
    fun fromGeoLocation(geoLocation: GeoLocation?): String? {
        return geoLocation?.let { "${it.latitude},${it.longitude},${it.accuracy}" }
    }

    @TypeConverter
    fun toGeoLocation(data: String?): GeoLocation? {
        return data?.let {
            val parts = it.split(',')
            GeoLocation(parts[0].toDouble(), parts[1].toDouble(), parts.getOrNull(2)?.toFloat())
        }
    }
}

@Parcelize
@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey val id: String = java.util.UUID.randomUUID().toString(),
    val userId: String,
    val type: TransactionType,
    val amount: Double,
    val currency: String = "INR",
    val recipientName: String,
    val recipientUpiId: String? = null,
    val recipientMobile: String? = null,
    val remarks: String = "",
    val status: TransactionStatus,
    val paymentMode: PaymentMode,
    val timestamp: Long = System.currentTimeMillis(),
    val receiptId: String? = null,
    val isOffline: Boolean = true,
    val qrData: String? = null,
    val location: GeoLocation? = null,
    val signature: String? = null,
    val retryCount: Int = 0,
    val failureReason: String? = null
) : Parcelable

@Entity(tableName = "expense_groups")
data class ExpenseGroup(
    @PrimaryKey val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val totalAmount: Double = 0.0,
    val isSettled: Boolean = false
)

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey val id: String = java.util.UUID.randomUUID().toString(),
    val groupId: String,
    val description: String,
    val amount: Double,
    val paidBy: String, // Person name
    val timestamp: Long = System.currentTimeMillis(),
    val splitEqually: Boolean = true
)

@Entity(tableName = "expense_splits")
data class ExpenseSplit(
    @PrimaryKey val id: String = java.util.UUID.randomUUID().toString(),
    val expenseId: String,
    val personName: String,
    val amount: Double,
    val isPaid: Boolean = false
)

/**
 * A bank account the user registered with *99#, with the last-known balance
 * they recorded. Balances are never fetched from anywhere — the app dials
 * *99*3# and the user types in what the USSD session reports.
 */
@Entity(tableName = "bank_accounts")
data class BankAccountEntity(
    @PrimaryKey val id: String = java.util.UUID.randomUUID().toString(),
    val bankName: String,
    val accountNickname: String = "",
    val lastFourDigits: String = "",
    val upiId: String = "",
    val lastKnownBalance: Double? = null,
    val balanceUpdatedAt: Long? = null,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

/*────────────────────────────────────────────────────────────
  CRED-like: Credit Card entities
────────────────────────────────────────────────────────────*/

@Entity(tableName = "credit_cards")
@Parcelize
data class CreditCardEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val cardHolderName: String,
    val cardNumberLast4: String,
    val cardNumberMasked: String,
    val expiryMonth: Int,
    val expiryYear: Int,
    val bankName: String,
    val cardType: String = "CREDIT",
    val creditLimit: Double = 0.0,
    val outstandingBalance: Double = 0.0,
    val dueDate: Int = 1,
    val statementDate: Int = 15,
    val isAutoPayEnabled: Boolean = false,
    val upiId: String? = null,
    val cardColor: String = "#FF6B6B",
    val cardGradientStart: String = "#FF6B6B",
    val cardGradientEnd: String = "#4ECDC4",
    val isDefault: Boolean = false,
    val isActive: Boolean = true,
    val addedAt: Long = System.currentTimeMillis(),
    val lastPaymentDate: Long? = null,
    val lastPaymentAmount: Double = 0.0
) : Parcelable

@Entity(tableName = "credit_scores")
@Parcelize
data class CreditScoreEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val score: Int,
    val bureau: String = "CRIF",
    val category: String = "GOOD",
    val factors: String = "[]",
    val checkedAt: Long = System.currentTimeMillis(),
    val previousScore: Int? = null
) : Parcelable

@Entity(tableName = "cred_coins")
@Parcelize
data class CredCoinsEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val balance: Int = 0,
    val totalEarned: Int = 0,
    val totalRedeemed: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
) : Parcelable

@Entity(tableName = "coin_transactions")
@Parcelize
data class CoinTransactionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val amount: Int,
    val type: String,
    val description: String,
    val referenceId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) : Parcelable

@Entity(tableName = "rewards")
@Parcelize
data class RewardEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String,
    val coinsRequired: Int,
    val category: String,
    val imageUrl: String? = null,
    val brandName: String? = null,
    val discountPercentage: Int? = null,
    val maxDiscount: Double? = null,
    val minSpend: Double? = null,
    val validUntil: Long? = null,
    val isActive: Boolean = true,
    val stockCount: Int? = null,
    val createdAt: Long = System.currentTimeMillis()
) : Parcelable

@Entity(tableName = "reward_redemptions")
@Parcelize
data class RewardRedemptionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val rewardId: String,
    val rewardTitle: String,
    val coinsSpent: Int,
    val status: String = "PENDING",
    val redeemedAt: Long = System.currentTimeMillis(),
    val couponCode: String? = null
) : Parcelable

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE timestamp > :startTime ORDER BY timestamp DESC")
    fun getTransactionsSince(startTime: Long): Flow<List<Transaction>>

    @Query("SELECT SUM(amount) FROM transactions WHERE type = 'PAYMENT'")
    fun getTotalSpent(): Flow<Double?>

    @Query("SELECT SUM(amount) FROM transactions WHERE type = 'RECEIPT'")
    fun getTotalReceived(): Flow<Double?>

    @Insert
    suspend fun insertTransaction(transaction: Transaction)

    @Delete
    suspend fun deleteTransaction(transaction: Transaction)

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun getTransactionCount(): Int

    @Query("SELECT * FROM transactions WHERE recipientName LIKE '%' || :query || '%' OR remarks LIKE '%' || :query || '%' OR recipientUpiId LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    fun searchTransactions(query: String): Flow<List<Transaction>>
}

@Dao
interface ExpenseGroupDao {
    @Query("SELECT * FROM expense_groups ORDER BY createdAt DESC")
    fun getAllGroups(): Flow<List<ExpenseGroup>>

    @Query("SELECT * FROM expense_groups WHERE isSettled = 0 ORDER BY createdAt DESC")
    fun getActiveGroups(): Flow<List<ExpenseGroup>>

    @Insert
    suspend fun insertGroup(group: ExpenseGroup)

    @Update
    suspend fun updateGroup(group: ExpenseGroup)

    @Delete
    suspend fun deleteGroup(group: ExpenseGroup)

    @Query("SELECT * FROM expense_groups WHERE id = :groupId")
    suspend fun getGroupById(groupId: String): ExpenseGroup?
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses WHERE groupId = :groupId ORDER BY timestamp DESC")
    fun getExpensesForGroup(groupId: String): Flow<List<Expense>>

    @Query("SELECT SUM(amount) FROM expenses WHERE groupId = :groupId")
    fun getTotalForGroup(groupId: String): Flow<Double?>

    @Insert
    suspend fun insertExpense(expense: Expense)

    @Delete
    suspend fun deleteExpense(expense: Expense)
}

@Dao
interface ExpenseSplitDao {
    @Query("SELECT * FROM expense_splits WHERE expenseId = :expenseId")
    fun getSplitsForExpense(expenseId: String): Flow<List<ExpenseSplit>>

    @Query("SELECT * FROM expense_splits WHERE personName = :personName AND isPaid = 0")
    fun getPendingSplitsForPerson(personName: String): Flow<List<ExpenseSplit>>

    @Insert
    suspend fun insertSplit(split: ExpenseSplit)

    @Update
    suspend fun updateSplit(split: ExpenseSplit)

    @Query("UPDATE expense_splits SET isPaid = 1 WHERE id = :splitId")
    suspend fun markSplitAsPaid(splitId: String)
}

@Dao
interface CryptoWalletDao {
    @Query("SELECT * FROM crypto_wallets ORDER BY createdAt ASC")
    suspend fun getAllWallets(): List<CryptoWallet>

    @Insert
    suspend fun insertWallet(wallet: CryptoWallet)

    @Update
    suspend fun updateWallet(wallet: CryptoWallet)
}

@Dao
interface CryptoTransactionDao {
    @Query("SELECT * FROM crypto_transactions ORDER BY timestamp DESC")
    suspend fun getAllTransactions(): List<CryptoTransaction>

    @Insert
    suspend fun insertTransaction(transaction: CryptoTransaction)

    @Update
    suspend fun updateTransaction(transaction: CryptoTransaction)
}

@Dao
interface PriceAlertDao {
    @Query("SELECT * FROM price_alerts WHERE isActive = 1 ORDER BY createdAt DESC")
    fun getActiveAlerts(): kotlinx.coroutines.flow.Flow<List<PriceAlert>>

    @Insert
    suspend fun insertAlert(alert: PriceAlert)

    @Query("UPDATE price_alerts SET isActive = 0 WHERE id = :alertId")
    suspend fun deactivateAlert(alertId: String)

    @Query("DELETE FROM price_alerts WHERE id = :alertId")
    suspend fun deleteAlert(alertId: String)
}

@Dao
interface TokenDao {
    @Query("SELECT * FROM tokens WHERE chainId = :chainId ORDER BY symbol ASC")
    suspend fun getTokensForChain(chainId: Long): List<CryptoToken>

    @Query("SELECT * FROM tokens ORDER BY symbol ASC")
    suspend fun getAllTokens(): List<CryptoToken>

    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun insertToken(token: CryptoToken)

    @Update
    suspend fun updateToken(token: CryptoToken)

    @Query("SELECT * FROM tokens WHERE contractAddress = :contractAddress LIMIT 1")
    suspend fun getTokenByAddress(contractAddress: String): CryptoToken?
}

@Dao
interface BankAccountDao {
    @Query("SELECT * FROM bank_accounts ORDER BY isDefault DESC, createdAt ASC")
    fun getAllAccounts(): Flow<List<BankAccountEntity>>

    @Insert
    suspend fun insertAccount(account: BankAccountEntity)

    @Update
    suspend fun updateAccount(account: BankAccountEntity)

    @Delete
    suspend fun deleteAccount(account: BankAccountEntity)

    @Query("UPDATE bank_accounts SET lastKnownBalance = :balance, balanceUpdatedAt = :updatedAt WHERE id = :accountId")
    suspend fun updateBalance(accountId: String, balance: Double, updatedAt: Long)

    @Query("UPDATE bank_accounts SET isDefault = 0")
    suspend fun clearDefault()

    @Query("SELECT COUNT(*) FROM bank_accounts")
    suspend fun getAccountCount(): Int

    @Query("DELETE FROM bank_accounts")
    suspend fun deleteAllAccounts()
}

/*────────────────────────────────────────────────────────────
  CRED-like DAOs
────────────────────────────────────────────────────────────*/

@Dao
interface CreditCardDao {
    @Query("SELECT * FROM credit_cards WHERE userId = :userId ORDER BY isDefault DESC, addedAt DESC")
    fun getAllCards(userId: String): Flow<List<CreditCardEntity>>

    @Query("SELECT * FROM credit_cards WHERE id = :id")
    suspend fun getCardById(id: String): CreditCardEntity?

    @Query("SELECT * FROM credit_cards WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefaultCard(): CreditCardEntity?

    @Insert
    suspend fun insertCard(card: CreditCardEntity)

    @Update
    suspend fun updateCard(card: CreditCardEntity)

    @Delete
    suspend fun deleteCard(card: CreditCardEntity)

    @Query("UPDATE credit_cards SET outstandingBalance = :balance, lastPaymentDate = :date, lastPaymentAmount = :amount WHERE id = :cardId")
    suspend fun updateCardBalance(cardId: String, balance: Double, date: Long, amount: Double)

    @Query("UPDATE credit_cards SET isDefault = 0")
    suspend fun clearDefaultCard()
}

@Dao
interface CreditScoreDao {
    @Query("SELECT * FROM credit_scores WHERE userId = :userId ORDER BY checkedAt DESC LIMIT 1")
    suspend fun getLatestScore(userId: String): CreditScoreEntity?

    @Query("SELECT * FROM credit_scores WHERE userId = :userId ORDER BY checkedAt DESC")
    fun getAllScores(userId: String): Flow<List<CreditScoreEntity>>

    @Insert
    suspend fun insertScore(score: CreditScoreEntity)
}

@Dao
interface CredCoinsDao {
    @Query("SELECT * FROM cred_coins WHERE userId = :userId")
    suspend fun getCoins(userId: String): CredCoinsEntity?

    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun upsertCoins(coins: CredCoinsEntity)

    @Query("SELECT * FROM coin_transactions WHERE userId = :userId ORDER BY createdAt DESC")
    fun getCoinTransactions(userId: String): Flow<List<CoinTransactionEntity>>

    @Insert
    suspend fun insertCoinTransaction(txn: CoinTransactionEntity)
}

@Dao
interface RewardDao {
    @Query("SELECT * FROM rewards WHERE isActive = 1 ORDER BY category ASC, coinsRequired ASC")
    fun getActiveRewards(): Flow<List<RewardEntity>>

    @Query("SELECT * FROM rewards WHERE id = :id")
    suspend fun getRewardById(id: String): RewardEntity?

    @Insert
    suspend fun insertReward(reward: RewardEntity)

    @Query("SELECT * FROM reward_redemptions WHERE userId = :userId ORDER BY redeemedAt DESC")
    fun getUserRedemptions(userId: String): Flow<List<RewardRedemptionEntity>>

    @Insert
    suspend fun insertRedemption(redemption: RewardRedemptionEntity)

    @Update
    suspend fun updateRedemption(redemption: RewardRedemptionEntity)
}

/** v5→v6: add CRED-like credit card, score, coins, and rewards tables. */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `credit_cards` (" +
                "`id` TEXT NOT NULL PRIMARY KEY, " +
                "`userId` TEXT NOT NULL, " +
                "`cardHolderName` TEXT NOT NULL, " +
                "`cardNumberLast4` TEXT NOT NULL, " +
                "`cardNumberMasked` TEXT NOT NULL, " +
                "`expiryMonth` INTEGER NOT NULL, " +
                "`expiryYear` INTEGER NOT NULL, " +
                "`bankName` TEXT NOT NULL, " +
                "`cardType` TEXT NOT NULL, " +
                "`creditLimit` REAL NOT NULL, " +
                "`outstandingBalance` REAL NOT NULL, " +
                "`dueDate` INTEGER NOT NULL, " +
                "`statementDate` INTEGER NOT NULL, " +
                "`isAutoPayEnabled` INTEGER NOT NULL, " +
                "`upiId` TEXT, " +
                "`cardColor` TEXT NOT NULL, " +
                "`cardGradientStart` TEXT NOT NULL, " +
                "`cardGradientEnd` TEXT NOT NULL, " +
                "`isDefault` INTEGER NOT NULL, " +
                "`isActive` INTEGER NOT NULL, " +
                "`addedAt` INTEGER NOT NULL, " +
                "`lastPaymentDate` INTEGER, " +
                "`lastPaymentAmount` REAL NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `credit_scores` (" +
                "`id` TEXT NOT NULL PRIMARY KEY, " +
                "`userId` TEXT NOT NULL, " +
                "`score` INTEGER NOT NULL, " +
                "`bureau` TEXT NOT NULL, " +
                "`category` TEXT NOT NULL, " +
                "`factors` TEXT NOT NULL, " +
                "`checkedAt` INTEGER NOT NULL, " +
                "`previousScore` INTEGER)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `cred_coins` (" +
                "`id` TEXT NOT NULL PRIMARY KEY, " +
                "`userId` TEXT NOT NULL, " +
                "`balance` INTEGER NOT NULL, " +
                "`totalEarned` INTEGER NOT NULL, " +
                "`totalRedeemed` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `coin_transactions` (" +
                "`id` TEXT NOT NULL PRIMARY KEY, " +
                "`userId` TEXT NOT NULL, " +
                "`amount` INTEGER NOT NULL, " +
                "`type` TEXT NOT NULL, " +
                "`description` TEXT NOT NULL, " +
                "`referenceId` TEXT, " +
                "`createdAt` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `rewards` (" +
                "`id` TEXT NOT NULL PRIMARY KEY, " +
                "`title` TEXT NOT NULL, " +
                "`description` TEXT NOT NULL, " +
                "`coinsRequired` INTEGER NOT NULL, " +
                "`category` TEXT NOT NULL, " +
                "`imageUrl` TEXT, " +
                "`brandName` TEXT, " +
                "`discountPercentage` INTEGER, " +
                "`maxDiscount` REAL, " +
                "`minSpend` REAL, " +
                "`validUntil` INTEGER, " +
                "`isActive` INTEGER NOT NULL, " +
                "`stockCount` INTEGER, " +
                "`createdAt` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `reward_redemptions` (" +
                "`id` TEXT NOT NULL PRIMARY KEY, " +
                "`userId` TEXT NOT NULL, " +
                "`rewardId` TEXT NOT NULL, " +
                "`rewardTitle` TEXT NOT NULL, " +
                "`coinsSpent` INTEGER NOT NULL, " +
                "`status` TEXT NOT NULL, " +
                "`redeemedAt` INTEGER NOT NULL, " +
                "`couponCode` TEXT)"
        )
    }
}

/** v1→v2: drop dead sync scaffolding (isSynced) and add the bank_accounts table. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `bank_accounts` (" +
                "`id` TEXT NOT NULL PRIMARY KEY, " +
                "`bankName` TEXT NOT NULL, " +
                "`accountNickname` TEXT NOT NULL, " +
                "`lastFourDigits` TEXT NOT NULL, " +
                "`upiId` TEXT NOT NULL, " +
                "`lastKnownBalance` REAL, " +
                "`balanceUpdatedAt` INTEGER, " +
                "`isDefault` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL)"
        )
        // isSynced had a default of 0; recreate the transactions table without it
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `transactions_new` (" +
                "`id` TEXT NOT NULL PRIMARY KEY, " +
                "`userId` TEXT NOT NULL, " +
                "`type` TEXT NOT NULL, " +
                "`amount` REAL NOT NULL, " +
                "`currency` TEXT NOT NULL, " +
                "`recipientName` TEXT NOT NULL, " +
                "`recipientUpiId` TEXT, " +
                "`recipientMobile` TEXT, " +
                "`remarks` TEXT NOT NULL, " +
                "`status` TEXT NOT NULL, " +
                "`paymentMode` TEXT NOT NULL, " +
                "`timestamp` INTEGER NOT NULL, " +
                "`receiptId` TEXT, " +
                "`isOffline` INTEGER NOT NULL, " +
                "`qrData` TEXT, " +
                "`location` TEXT, " +
                "`signature` TEXT, " +
                "`retryCount` INTEGER NOT NULL, " +
                "`failureReason` TEXT)"
        )
        db.execSQL(
            "INSERT INTO `transactions_new` (" +
                "`id`,`userId`,`type`,`amount`,`currency`,`recipientName`,`recipientUpiId`," +
                "`recipientMobile`,`remarks`,`status`,`paymentMode`,`timestamp`,`receiptId`," +
                "`isOffline`,`qrData`,`location`,`signature`,`retryCount`,`failureReason`) " +
                "SELECT `id`,`userId`,`type`,`amount`,`currency`,`recipientName`,`recipientUpiId`," +
                "`recipientMobile`,`remarks`,`status`,`paymentMode`,`timestamp`,`receiptId`," +
                "`isOffline`,`qrData`,`location`,`signature`,`retryCount`,`failureReason` " +
                "FROM `transactions`"
        )
        db.execSQL("DROP TABLE `transactions`")
        db.execSQL("ALTER TABLE `transactions_new` RENAME TO `transactions`")
    }
}

/** v2→v3: add the crypto wallet/transaction tables. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `crypto_wallets` (" +
                "`id` TEXT NOT NULL PRIMARY KEY, " +
                "`currency` TEXT NOT NULL, " +
                "`symbol` TEXT NOT NULL, " +
                "`balance` REAL NOT NULL, " +
                "`createdAt` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `crypto_transactions` (" +
                "`id` TEXT NOT NULL PRIMARY KEY, " +
                "`walletId` TEXT NOT NULL, " +
                "`type` TEXT NOT NULL, " +
                "`amount` REAL NOT NULL, " +
                "`toOrFrom` TEXT NOT NULL, " +
                "`valueInr` REAL NOT NULL, " +
                "`timestamp` INTEGER NOT NULL, " +
                "`status` TEXT NOT NULL)"
        )
    }
}

/** v3→v4: add price alerts table for CoinDCX-style price notifications. */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `price_alerts` (" +
                "`id` TEXT NOT NULL PRIMARY KEY, " +
                "`currency` TEXT NOT NULL, " +
                "`targetPrice` REAL NOT NULL, " +
                "`isAbove` INTEGER NOT NULL, " +
                "`isActive` INTEGER NOT NULL DEFAULT 1, " +
                "`createdAt` INTEGER NOT NULL)"
        )
    }
}

/** v4→v5: add tokens table for multi-chain wallet support. */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `tokens` (" +
                "`contractAddress` TEXT NOT NULL PRIMARY KEY, " +
                "`chainId` INTEGER NOT NULL, " +
                "`symbol` TEXT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`decimals` INTEGER NOT NULL, " +
                "`logoUrl` TEXT NOT NULL, " +
                "`priceUsd` REAL NOT NULL, " +
                "`priceInr` REAL NOT NULL, " +
                "`balance` REAL NOT NULL, " +
                "`createdAt` INTEGER NOT NULL)"
        )
    }
}

@Database(
    entities = [Transaction::class, ExpenseGroup::class, Expense::class, ExpenseSplit::class, BankAccountEntity::class, CryptoWallet::class, CryptoTransaction::class, PriceAlert::class, CryptoToken::class, CreditCardEntity::class, CreditScoreEntity::class, CredCoinsEntity::class, CoinTransactionEntity::class, RewardEntity::class, RewardRedemptionEntity::class],
    version = 6,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun expenseGroupDao(): ExpenseGroupDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun expenseSplitDao(): ExpenseSplitDao
    abstract fun bankAccountDao(): BankAccountDao
    abstract fun cryptoWalletDao(): CryptoWalletDao
    abstract fun cryptoTransactionDao(): CryptoTransactionDao
    abstract fun priceAlertDao(): PriceAlertDao
    abstract fun tokenDao(): TokenDao
    abstract fun creditCardDao(): CreditCardDao
    abstract fun creditScoreDao(): CreditScoreDao
    abstract fun credCoinsDao(): CredCoinsDao
    abstract fun rewardDao(): RewardDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "offline_upi_db"
                )
                    // v2→v3 adds crypto_wallets / crypto_transactions tables (no prior data to keep)
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}