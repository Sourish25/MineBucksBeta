package com.Sourish25.MineBucks.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.Sourish25.MineBucks.ModRevenueApplication
import com.Sourish25.MineBucks.data.database.ExpenseDao
import com.Sourish25.MineBucks.data.database.ExpenseEntity
import com.Sourish25.MineBucks.data.repository.DataStoreManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

class ExpenseViewModel(
    private val expenseDao: ExpenseDao,
    private val dataStoreManager: DataStoreManager
) : ViewModel() {

    private val _expenseTimeRange = MutableStateFlow(-1)
    val expenseTimeRange: StateFlow<Int> = _expenseTimeRange.asStateFlow()

    val expenses: Flow<List<ExpenseEntity>> = dataStoreManager.userId.flatMapLatest { userId ->
        if (userId.isNullOrBlank()) flowOf(emptyList())
        else expenseDao.getAllExpenses(userId)
    }

    val filteredExpenses: Flow<List<ExpenseEntity>> = combine(expenses, _expenseTimeRange) { list, days ->
        if (days <= 0) list
        else list.filter { it.timestamp >= System.currentTimeMillis() - days * 24 * 60 * 60 * 1000L }
    }

    val totalExpenses: Flow<Double> = expenses.map { list ->
        list.sumOf { it.amount }
    }

    val filteredTotal: Flow<Double> = filteredExpenses.map { list ->
        list.sumOf { it.amount }
    }

    val categoryTotals: Flow<Map<String, Double>> = filteredExpenses.map { list ->
        list.groupBy({ it.category }, { it.amount }).mapValues { it.value.sum() }
    }

    fun setExpenseTimeRange(days: Int) {
        _expenseTimeRange.value = days
    }

    fun addExpense(amount: Double, category: String, note: String) {
        viewModelScope.launch {
            val userId = dataStoreManager.userId.first() ?: return@launch
            val expense = ExpenseEntity(
                timestamp = System.currentTimeMillis(),
                amount = amount,
                category = category,
                note = note,
                userId = userId
            )
            expenseDao.insertExpense(expense)
        }
    }

    fun updateExpense(expense: ExpenseEntity, newAmount: Double, newCategory: String, newNote: String) {
        viewModelScope.launch {
            val updated = expense.copy(amount = newAmount, category = newCategory, note = newNote)
            expenseDao.insertExpense(updated)
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            expenseDao.deleteExpense(expense)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val app = checkNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]) as ModRevenueApplication
                return ExpenseViewModel(app.database.expenseDao(), app.dataStoreManager) as T
            }
        }
    }
}
