package com.offlineupi.data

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
import kotlinx.coroutines.flow.Flow
import kotlinx.parcelize.Parcelize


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
    val isSynced: Boolean = false,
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

@Database(
    entities = [Transaction::class, ExpenseGroup::class, Expense::class, ExpenseSplit::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun expenseGroupDao(): ExpenseGroupDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun expenseSplitDao(): ExpenseSplitDao
}