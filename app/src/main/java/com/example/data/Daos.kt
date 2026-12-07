package com.pesalytics.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Delete
import androidx.room.Update
import com.pesalytics.model.Bill
import com.pesalytics.model.Budget
import com.pesalytics.model.CustomRule
import com.pesalytics.model.Transaction
import com.pesalytics.model.AppNotificationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC, id DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: Transaction)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<Transaction>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTransactionsIgnore(transactions: List<Transaction>)

    @Query("SELECT * FROM transactions WHERE remoteRef = :ref LIMIT 1")
    suspend fun getTransactionByRef(ref: String): Transaction?

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransaction(id: Int)

    @Query("""
        SELECT SUM(amount) FROM transactions
        WHERE type IN ('RECEIVE_MONEY', 'MANUAL_INCOME', 'POCHI_RECEIVE')
        AND isFeeTransaction = 0
        AND timestamp >= :startOfMonth AND timestamp < :endOfMonth
    """)
    fun getMonthlyIncome(startOfMonth: Long, endOfMonth: Long): Flow<Double?>

    @Query("""
        SELECT SUM(amount) FROM transactions
        WHERE type NOT IN ('RECEIVE_MONEY', 'MANUAL_INCOME', 'MANUAL_TRANSFER',
                           'MSHWARI_TRANSFER', 'POCHI_TRANSFER', 'POCHI_RECEIVE', 'FULIZA')
        AND isFeeTransaction = 0
        AND timestamp >= :startOfMonth AND timestamp < :endOfMonth
    """)
    fun getMonthlyExpense(startOfMonth: Long, endOfMonth: Long): Flow<Double?>

    @Query("UPDATE transactions SET category = :newCategory WHERE id = :id")
    suspend fun updateTransactionCategory(id: Int, newCategory: String)

    @Query("UPDATE transactions SET category = :newCategory WHERE LOWER(payee) = LOWER(:payee)")
    suspend fun updateCategoryForPayee(payee: String, newCategory: String)

    @Query("UPDATE transactions SET fulizaOutstandingBalance = :outstandingBalance, fulizaDueDate = :dueDate, fee = fee + :accessFee, usedFulizaAmount = :fulizaAmount WHERE remoteRef = :ref AND isFeeTransaction = 0")
    suspend fun enrichFulizaTransaction(ref: String, outstandingBalance: Double, dueDate: String?, accessFee: Double = 0.0, fulizaAmount: Double = 0.0)

    @Query("""
        SELECT SUM(amount) FROM transactions
        WHERE type NOT IN ('RECEIVE_MONEY', 'MANUAL_INCOME', 'MANUAL_TRANSFER',
                           'MSHWARI_TRANSFER', 'POCHI_TRANSFER', 'POCHI_RECEIVE', 'FULIZA')
        AND isFeeTransaction = 0
        AND timestamp >= :startOfDay AND timestamp < :endOfDay
    """)
    suspend fun getDailyExpense(startOfDay: Long, endOfDay: Long): Double?

    @Query("SELECT * FROM transactions")
    suspend fun getAllTransactionsOnce(): List<Transaction>

    @Query("DELETE FROM transactions")
    suspend fun deleteAllTransactions()
}

@Dao
interface CustomRuleDao {
    @Query("SELECT * FROM custom_rules")
    fun getAllRules(): Flow<List<CustomRule>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: CustomRule)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRules(rules: List<CustomRule>)

    @Query("SELECT * FROM custom_rules")
    suspend fun getCustomRulesOnce(): List<CustomRule>

    @Query("DELETE FROM custom_rules")
    suspend fun deleteAllRules()
}

@Dao
interface BillDao {
    @Query("SELECT * FROM bills ORDER BY nextDueDate ASC")
    fun getAllBills(): Flow<List<Bill>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: Bill)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBills(bills: List<Bill>)

    @Query("DELETE FROM bills WHERE id = :id")
    suspend fun deleteBill(id: Int)

    @Update
    suspend fun updateBill(bill: Bill)

    @Query("DELETE FROM bills")
    suspend fun deleteAllBills()

    @Query("SELECT * FROM bills")
    suspend fun getBillsOnce(): List<Bill>
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE monthYear = :monthYear")
    fun getBudgetsForMonth(monthYear: String): Flow<List<Budget>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: Budget)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBudgets(budgets: List<Budget>)

    @Query("DELETE FROM budgets WHERE category = :category AND monthYear = :monthYear")
    suspend fun deleteBudgetByCategory(category: String, monthYear: String)

    @Query("DELETE FROM budgets")
    suspend fun deleteAllBudgets()

    @Query("SELECT * FROM budgets")
    suspend fun getBudgetsOnce(): List<Budget>
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY targetDate ASC")
    fun getAllGoals(): Flow<List<com.pesalytics.model.Goal>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: com.pesalytics.model.Goal)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGoals(goals: List<com.pesalytics.model.Goal>)

    @Query("UPDATE goals SET savedAmount = savedAmount + :amount WHERE id = :id")
    suspend fun addGoalContribution(id: Int, amount: Double)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoal(id: Int)

    @Query("DELETE FROM goals")
    suspend fun deleteAllGoals()

    @Query("SELECT * FROM goals")
    suspend fun getGoalsOnce(): List<com.pesalytics.model.Goal>

    @Query("SELECT * FROM goal_transactions ORDER BY timestamp DESC, id DESC")
    suspend fun getGoalTransactionsOnce(): List<com.pesalytics.model.GoalTransaction>

    @Query("SELECT * FROM goal_transactions WHERE goalId = :goalId ORDER BY timestamp DESC, id DESC")
    fun getTransactionsForGoal(goalId: Int): Flow<List<com.pesalytics.model.GoalTransaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoalTransaction(transaction: com.pesalytics.model.GoalTransaction)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGoalTransactions(transactions: List<com.pesalytics.model.GoalTransaction>)

    @Query("DELETE FROM goal_transactions WHERE id = :transactionId")
    suspend fun deleteGoalTransaction(transactionId: Int)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM app_notifications ORDER BY timestamp DESC")
    fun getAllNotifications(): Flow<List<AppNotificationEntity>>

    @Query("SELECT COUNT(*) FROM app_notifications WHERE isRead = 0")
    fun getUnreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: AppNotificationEntity)

    @Query("UPDATE app_notifications SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: Long)

    @Query("UPDATE app_notifications SET isRead = 1")
    suspend fun markAllAsRead()

    @Query("DELETE FROM app_notifications WHERE id = :id")
    suspend fun deleteNotification(id: Long)

    @Query("DELETE FROM app_notifications")
    suspend fun clearAll()
}
