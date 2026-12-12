package com.offlineupi.data

import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class AppRepository(context: Context) {

    companion object {
        // One Room instance per process — building a new AppRepository per
        // activity (e.g. every QR scan) would leak connection pools.
        @Volatile
        private var instance: AppRepository? = null

        fun get(context: Context): AppRepository =
            instance ?: synchronized(this) {
                instance ?: AppRepository(context.applicationContext).also { instance = it }
            }
    }

    private val database = Room.databaseBuilder(
        context.applicationContext,
        AppDatabase::class.java,
        "offline_upi.db"
    )
        .addMigrations(MIGRATION_1_2)
        .build()

    private val transactionDao = database.transactionDao()
    private val expenseGroupDao = database.expenseGroupDao()
    private val expenseDao = database.expenseDao()
    private val expenseSplitDao = database.expenseSplitDao()
    private val bankAccountDao = database.bankAccountDao()

    // Transactions
    val allTransactions: Flow<List<Transaction>> = transactionDao.getAllTransactions()
    val totalSpent: Flow<Double?> = transactionDao.getTotalSpent()
    val totalReceived: Flow<Double?> = transactionDao.getTotalReceived()

    fun searchTransactions(query: String): Flow<List<Transaction>> =
        transactionDao.searchTransactions(query)

    fun getTransactionsSince(startTime: Long): Flow<List<Transaction>> =
        transactionDao.getTransactionsSince(startTime)

    suspend fun addTransaction(
        userId: String,
        recipientName: String,
        recipientUpiId: String? = null,
        recipientMobile: String? = null,
        amount: Double,
        type: TransactionType,
        status: TransactionStatus,
        paymentMode: PaymentMode,
        remarks: String = ""
    ) {
        val transaction = Transaction(
            userId = userId,
            recipientName = recipientName,
            recipientUpiId = recipientUpiId,
            recipientMobile = recipientMobile,
            amount = amount,
            type = type,
            status = status,
            paymentMode = paymentMode,
            remarks = remarks
        )
        transactionDao.insertTransaction(transaction)
    }

    suspend fun addTransaction(transaction: Transaction) {
        transactionDao.insertTransaction(transaction)
    }

    suspend fun deleteTransaction(transaction: Transaction) {
        transactionDao.deleteTransaction(transaction)
    }

    // Expense Groups
    val allGroups: Flow<List<ExpenseGroup>> = expenseGroupDao.getAllGroups()
    val activeGroups: Flow<List<ExpenseGroup>> = expenseGroupDao.getActiveGroups()

    suspend fun createGroup(name: String, description: String = ""): String {
        val group = ExpenseGroup(name = name, description = description)
        expenseGroupDao.insertGroup(group)
        return group.id
    }

    suspend fun addExpenseToGroup(
        groupId: String,
        description: String,
        amount: Double,
        paidBy: String,
        splitWith: List<String>
    ) {
        val expense = Expense(
            groupId = groupId,
            description = description,
            amount = amount,
            paidBy = paidBy,
            splitEqually = true
        )
        expenseDao.insertExpense(expense)

        // Create equal splits for everyone
        val participants = (splitWith + paidBy).distinct()
        val splitAmount = amount / participants.size

        participants.forEach { person ->
            val split = ExpenseSplit(
                expenseId = expense.id,
                personName = person,
                amount = splitAmount,
                isPaid = person == paidBy // Payer has already "paid" their share
            )
            expenseSplitDao.insertSplit(split)
        }

        // Update group total
        val group = expenseGroupDao.getGroupById(groupId)
        group?.let {
            val updatedGroup = it.copy(totalAmount = it.totalAmount + amount)
            expenseGroupDao.updateGroup(updatedGroup)
        }
    }

    fun getExpensesForGroup(groupId: String): Flow<List<Expense>> {
        return expenseDao.getExpensesForGroup(groupId)
    }

    fun getTotalForGroup(groupId: String): Flow<Double?> {
        return expenseDao.getTotalForGroup(groupId)
    }

    fun getSplitsForExpense(expenseId: String): Flow<List<ExpenseSplit>> {
        return expenseSplitDao.getSplitsForExpense(expenseId)
    }

    suspend fun markSplitPaid(splitId: String) {
        expenseSplitDao.markSplitAsPaid(splitId)
    }

    suspend fun settleGroup(groupId: String) {
        val group = expenseGroupDao.getGroupById(groupId)
        group?.let {
            expenseGroupDao.updateGroup(it.copy(isSettled = true))
        }
    }

    suspend fun deleteGroup(group: ExpenseGroup) {
        expenseGroupDao.deleteGroup(group)
    }

    // Calculate balances for a group
    suspend fun calculateBalances(groupId: String): Map<String, Double> {
        val expenses = expenseDao.getExpensesForGroup(groupId).first()
        val balances = mutableMapOf<String, Double>()

        expenses.forEach { expense ->
            // Add what person paid (full amount)
            balances[expense.paidBy] = (balances[expense.paidBy] ?: 0.0) + expense.amount

            // Get splits for this expense
            val splits = expenseSplitDao.getSplitsForExpense(expense.id).first()

            splits.forEach { split ->
                // Subtract what they owe (including the payer's own share)
                balances[split.personName] = (balances[split.personName] ?: 0.0) - split.amount
            }
        }

        return balances
    }

    // Bank accounts (multi-bank balance dashboard)
    val allBankAccounts: Flow<List<BankAccountEntity>> = bankAccountDao.getAllAccounts()

    suspend fun addBankAccount(account: BankAccountEntity) {
        if (account.isDefault) {
            // Clear the old default before inserting the new one — only one at a time
            bankAccountDao.clearDefault()
        }
        bankAccountDao.insertAccount(account)
    }

    suspend fun updateBankAccount(account: BankAccountEntity) {
        bankAccountDao.updateAccount(account)
    }

    suspend fun deleteBankAccount(account: BankAccountEntity) {
        bankAccountDao.deleteAccount(account)
    }

    suspend fun setDefaultBankAccount(account: BankAccountEntity) {
        bankAccountDao.clearDefault()
        bankAccountDao.updateAccount(account.copy(isDefault = true))
    }

    suspend fun recordBankBalance(accountId: String, balance: Double) {
        bankAccountDao.updateBalance(accountId, balance, System.currentTimeMillis())
    }

    suspend fun deleteAllBankAccounts() {
        bankAccountDao.deleteAllAccounts()
    }
}