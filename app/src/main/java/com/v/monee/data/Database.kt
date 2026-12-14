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

@Database(
    entities = [Transaction::class, ExpenseGroup::class, Expense::class, ExpenseSplit::class, BankAccountEntity::class, CryptoWallet::class, CryptoTransaction::class],
    version = 3,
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}