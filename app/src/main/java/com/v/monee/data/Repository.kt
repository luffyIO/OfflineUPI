package com.v.monee.data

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

    private val database = AppDatabase.getInstance(context)

    private val transactionDao = database.transactionDao()
    private val expenseGroupDao = database.expenseGroupDao()
    private val expenseDao = database.expenseDao()
    private val expenseSplitDao = database.expenseSplitDao()
    private val bankAccountDao = database.bankAccountDao()
    private val creditCardDao = database.creditCardDao()
    private val creditScoreDao = database.creditScoreDao()
    private val credCoinsDao = database.credCoinsDao()
    private val rewardDao = database.rewardDao()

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

    /*────────────────────────────────────────────────────────────
      CRED-like Repository methods
    ────────────────────────────────────────────────────────────*/

    // Credit Cards
    val allCreditCards: Flow<List<CreditCardEntity>> = creditCardDao.getAllCards("local_user")

    suspend fun addCreditCard(card: CreditCardEntity) {
        creditCardDao.insertCard(card)
    }

    suspend fun updateCreditCard(card: CreditCardEntity) {
        creditCardDao.updateCard(card)
    }

    suspend fun deleteCreditCard(card: CreditCardEntity) {
        creditCardDao.deleteCard(card)
    }

    suspend fun getDefaultCreditCard(): CreditCardEntity? {
        return creditCardDao.getDefaultCard()
    }

    suspend fun updateCardBalance(cardId: String, balance: Double, date: Long, amount: Double) {
        creditCardDao.updateCardBalance(cardId, balance, date, amount)
    }

    // Credit Score
    suspend fun getLatestCreditScore(): CreditScoreEntity? {
        return creditScoreDao.getLatestScore("local_user")
    }

    val allCreditScores: Flow<List<CreditScoreEntity>> = creditScoreDao.getAllScores("local_user")

    suspend fun insertCreditScore(score: CreditScoreEntity) {
        creditScoreDao.insertScore(score)
    }

    // CRED Coins
    suspend fun getCredCoins(): CredCoinsEntity? {
        return credCoinsDao.getCoins("local_user")
    }

    suspend fun upsertCredCoins(coins: CredCoinsEntity) {
        credCoinsDao.upsertCoins(coins)
    }

    val allCoinTransactions: Flow<List<CoinTransactionEntity>> = credCoinsDao.getCoinTransactions("local_user")

    suspend fun insertCoinTransaction(txn: CoinTransactionEntity) {
        credCoinsDao.insertCoinTransaction(txn)
    }

    suspend fun earnCoins(amount: Int, description: String, type: CoinTransactionType, referenceId: String? = null) {
        val txn = CoinTransactionEntity(
            userId = "local_user",
            amount = amount,
            type = type.name,
            description = description,
            referenceId = referenceId
        )
        credCoinsDao.insertCoinTransaction(txn)

        val current = credCoinsDao.getCoins("local_user") ?: CredCoinsEntity(userId = "local_user")
        val newBalance = current.balance + amount
        val newTotalEarned = current.totalEarned + (if (amount > 0) amount else 0)
        credCoinsDao.upsertCoins(CredCoinsEntity(
            id = current.id,
            userId = "local_user",
            balance = newBalance,
            totalEarned = newTotalEarned,
            totalRedeemed = current.totalRedeemed,
            updatedAt = System.currentTimeMillis()
        ))
    }

    suspend fun redeemCoins(amount: Int, description: String, referenceId: String? = null) {
        val txn = CoinTransactionEntity(
            userId = "local_user",
            amount = -amount,
            type = CoinTransactionType.REDEMPTION.name,
            description = description,
            referenceId = referenceId
        )
        credCoinsDao.insertCoinTransaction(txn)

        val current = credCoinsDao.getCoins("local_user") ?: CredCoinsEntity(userId = "local_user")
        val newBalance = current.balance - amount
        val newTotalRedeemed = current.totalRedeemed + amount
        credCoinsDao.upsertCoins(CredCoinsEntity(
            id = current.id,
            userId = "local_user",
            balance = newBalance,
            totalEarned = current.totalEarned,
            totalRedeemed = newTotalRedeemed,
            updatedAt = System.currentTimeMillis()
        ))
    }

    // Rewards
    val allRewards: Flow<List<RewardEntity>> = rewardDao.getActiveRewards()

    suspend fun getRewardById(id: String): RewardEntity? {
        return rewardDao.getRewardById(id)
    }

    suspend fun insertReward(reward: RewardEntity) {
        rewardDao.insertReward(reward)
    }

    val allRewardRedemptions: Flow<List<RewardRedemptionEntity>> = rewardDao.getUserRedemptions("local_user")

    suspend fun insertRedemption(redemption: RewardRedemptionEntity) {
        rewardDao.insertRedemption(redemption)
    }

    suspend fun redeemReward(reward: RewardEntity): Boolean {
        val current = credCoinsDao.getCoins("local_user") ?: return false
        if (current.balance < reward.coinsRequired) return false

        redeemCoins(reward.coinsRequired, "Redeemed: ${reward.title}", reward.id)

        val redemption = RewardRedemptionEntity(
            userId = "local_user",
            rewardId = reward.id,
            rewardTitle = reward.title,
            coinsSpent = reward.coinsRequired,
            status = RedemptionStatus.COMPLETED.name,
            couponCode = "CRED${System.currentTimeMillis()}"
        )
        rewardDao.insertRedemption(redemption)
        return true
    }

    suspend fun seedInitialRewards() {
        val existing = rewardDao.getActiveRewards().first()
        if (existing.isNotEmpty()) return

        val rewards = listOf(
            RewardEntity(
                title = "₹100 Cashback",
                description = "Get ₹100 cashback on your next credit card payment",
                coinsRequired = 500,
                category = RewardCategory.CASHBACK.name,
                brandName = "CRED",
                discountPercentage = null,
                maxDiscount = 100.0,
                minSpend = 1000.0,
                isActive = true,
                stockCount = null
            ),
            RewardEntity(
                title = "Amazon Gift Card",
                description = "₹500 Amazon.in gift card",
                coinsRequired = 2500,
                category = RewardCategory.DISCOUNT.name,
                brandName = "Amazon",
                discountPercentage = null,
                maxDiscount = 500.0,
                minSpend = null,
                isActive = true,
                stockCount = 100
            ),
            RewardEntity(
                title = "20% Off Dining",
                description = "20% off at partner restaurants",
                coinsRequired = 1000,
                category = RewardCategory.DINING.name,
                brandName = "Partner Restaurants",
                discountPercentage = 20,
                maxDiscount = 500.0,
                minSpend = 1000.0,
                isActive = true,
                stockCount = null
            ),
            RewardEntity(
                title = "Flight Voucher",
                description = "₹2000 off on domestic flights",
                coinsRequired = 5000,
                category = RewardCategory.TRAVEL.name,
                brandName = "MakeMyTrip",
                discountPercentage = null,
                maxDiscount = 2000.0,
                minSpend = 5000.0,
                isActive = true,
                stockCount = 50
            ),
            RewardEntity(
                title = "₹50 Cashback",
                description = "Instant ₹50 cashback on any payment",
                coinsRequired = 250,
                category = RewardCategory.CASHBACK.name,
                brandName = "CRED",
                discountPercentage = null,
                maxDiscount = 50.0,
                minSpend = 500.0,
                isActive = true,
                stockCount = null
            )
        )
        rewards.forEach { rewardDao.insertReward(it) }
    }

    suspend fun seedInitialData() {
        // Seed initial credit score
        val existingScore = creditScoreDao.getLatestScore("local_user")
        if (existingScore == null) {
            creditScoreDao.insertScore(CreditScoreEntity(
                userId = "local_user",
                score = 785,
                bureau = CreditBureau.CRIF.name,
                category = ScoreCategory.EXCELLENT.name,
                factors = """["Payment history","Credit utilization","Credit mix"]""",
                checkedAt = System.currentTimeMillis(),
                previousScore = null
            ))
        }

        // Seed initial CRED coins
        val existingCoins = credCoinsDao.getCoins("local_user")
        if (existingCoins == null) {
            credCoinsDao.upsertCoins(CredCoinsEntity(
                userId = "local_user",
                balance = 5000,
                totalEarned = 5000,
                totalRedeemed = 0,
                updatedAt = System.currentTimeMillis()
            ))
        }

        // Seed rewards
        seedInitialRewards()
    }
}