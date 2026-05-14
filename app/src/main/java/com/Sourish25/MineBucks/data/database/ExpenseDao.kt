package com.Sourish25.MineBucks.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<ExpenseEntity>)

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)

    @Query("SELECT * FROM expenses WHERE userId = :userId ORDER BY timestamp DESC")
    fun getAllExpenses(userId: String): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE userId = :userId AND timestamp >= :startTime ORDER BY timestamp DESC")
    fun getExpensesSince(userId: String, startTime: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT SUM(amount) FROM expenses WHERE userId = :userId AND timestamp >= :startTime")
    suspend fun getTotalExpensesSince(userId: String, startTime: Long): Double?

    @Query("SELECT * FROM expenses WHERE userId = :userId ORDER BY timestamp ASC LIMIT 1")
    suspend fun getFirstExpense(userId: String): ExpenseEntity?

    @Query("SELECT * FROM expenses WHERE userId = :userId")
    suspend fun getAllExpensesSync(userId: String): List<ExpenseEntity>
}
