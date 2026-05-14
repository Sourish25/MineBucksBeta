package com.Sourish25.MineBucks.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.Sourish25.MineBucks.data.audit.AuditManager
import com.Sourish25.MineBucks.data.repository.DataStoreManager
import com.Sourish25.MineBucks.data.repository.RevenueRepository
import kotlinx.coroutines.flow.*
import com.Sourish25.MineBucks.ModRevenueApplication
import com.Sourish25.MineBucks.data.database.RevenueDao
import com.Sourish25.MineBucks.data.database.RevenueSnapshot
import androidx.lifecycle.viewmodel.CreationExtras
import android.content.Context
import java.util.Locale
import kotlinx.coroutines.launch

data class DailyRevenue(val dateMillis: Long, val amount: Double)

data class RevenueUiState(
    val modrinthRevenue: Double? = null,
    val modrinthRevenueLast24h: Double? = null,
    val curseForgePoints: Double = 0.0,
    val curseForgeRevenueUSD: Double? = null,
    val totalRevenue: Double? = null,
    val targetCurrency: String = "USD",
    val userName: String = "Author",
    val isLoading: Boolean = false,
    val onboarded: Boolean = false,
    val maskedToken: String = "",
    val curseForgeCookies: String = "",
    val appTheme: String = "SYSTEM",
    val userAvatarUrl: String? = null,
    val history: List<RevenueSnapshot> = emptyList(),
    val dailyHistory: List<DailyRevenue> = emptyList(),
    val dailyRecents: List<DailyRevenue> = emptyList(),
    val currentWeekOffset: Int = 0,
    val isMock: Boolean = false,
    val error: String? = null,
    val connectionError: Boolean = false,
    val avgEarnings7d: Double? = null,
    val avgEarnings30d: Double? = null,
    val avgEarnings180d: Double? = null,
    val avgEarnings365d: Double? = null,
    val notificationsEnabled: Boolean = true,
    val notificationThreshold: Double = 0.50,
    val lastKnownTotal: Double = 0.0,
    val bestEarningDay: DailyRevenue? = null,
    val worstEarningDay: DailyRevenue? = null,
    val totalEarningsAllTime: Double? = null,
    val lastUpdateText: String? = null,
    val rateLimited: Boolean = false,
    val dailyGoal: Double = 0.0,
    val monthlyGoal: Double = 0.0,
    val dailyGoalProgress: Float? = null,
    val monthlyGoalProgress: Float? = null,
    val uiTheme: String = "ORE_OBSIDIAN"
)

class RevenueViewModel(
    private val repository: RevenueRepository,
    private val dataStoreManager: DataStoreManager,
    private val revenueDao: RevenueDao,
    private val expenseDao: com.Sourish25.MineBucks.data.database.ExpenseDao,
    private val appContext: Context,
    private val auditManager: AuditManager
) : ViewModel() {

    private val backupManager = com.Sourish25.MineBucks.data.backup.BackupManager(appContext)

    private val _apiState = MutableStateFlow(RevenueUiState())
    private val _weekOffset = MutableStateFlow(0)
    private val _graphTimeRange = MutableStateFlow(7)
    private val _rateLimited = MutableStateFlow(false)
    private val _lastUpdateTime = dataStoreManager.lastUpdateTime
    private val _error = MutableStateFlow<String?>(null)

    companion object {
        private val calThreadLocal = ThreadLocal.withInitial { java.util.Calendar.getInstance() }
        fun getDayStart(time: Long): Long {
            val cal = calThreadLocal.get()
            cal.timeInMillis = time
            cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
            cal.set(java.util.Calendar.MINUTE, 0)
            cal.set(java.util.Calendar.SECOND, 0)
            cal.set(java.util.Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }
        fun getWeekStart(weekOffset: Int): Long {
            val cal = calThreadLocal.get()
            cal.timeInMillis = getDayStart(System.currentTimeMillis())
            cal.set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.SUNDAY)
            cal.add(java.util.Calendar.WEEK_OF_YEAR, weekOffset)
            return cal.timeInMillis
        }
        fun getMonthStart(): Long {
            val cal = calThreadLocal.get()
            cal.timeInMillis = getDayStart(System.currentTimeMillis())
            cal.set(java.util.Calendar.DAY_OF_MONTH, 1)
            return cal.timeInMillis
        }
    }

    private data class Averages(val avg7d: Double?, val avg30d: Double?, val avg180d: Double?, val avg365d: Double?)

    companion object {
        val DAY_MILLIS = 24 * 60 * 60 * 1000L
        val CUTOFF_DAYS = listOf(7, 30, 180, 365)
    }

    private fun calculateAverages(dailyEarnings: List<DailyRevenue>): Averages {
        if (dailyEarnings.isEmpty()) return Averages(null, null, null, null)
        val now = System.currentTimeMillis()
        val dayStart = getDayStart(now)
        val cutoffs = companionObject.CUTOFF_DAYS.map { days -> days to (dayStart - days * DAY_MILLIS) }
        val sums = mutableMapOf<Int, Double>()
        val counts = mutableMapOf<Int, Int>()
        dailyEarnings.forEach { daily ->
            cutoffs.forEach { (days, cutoff) ->
                if (daily.dateMillis >= cutoff) {
                    sums[days] = (sums[days] ?: 0.0) + daily.amount
                    counts[days] = (counts[days] ?: 0) + 1
                }
            }
        }
        return Averages(
            avg7d = counts[7]?.let { sums[7]!! / it },
            avg30d = counts[30]?.let { sums[30]!! / it },
            avg180d = counts[180]?.let { sums[180]!! / it },
            avg365d = counts[365]?.let { sums[365]!! / it }
        )
    }

    private val _settingsFlow = combine(
        dataStoreManager.targetCurrency, dataStoreManager.userName,
        dataStoreManager.themeMode, dataStoreManager.userAvatar,
        dataStoreManager.notificationsEnabled, dataStoreManager.notificationThreshold,
        dataStoreManager.lastKnownTotal
    ) { currency, name, theme, avatar, notifEnabled, notifThreshold, lastKnown ->
        SettingsData(currency, name, theme, avatar, notifEnabled, notifThreshold, lastKnown)
    }

    private val _sessionFlow = combine(
        dataStoreManager.modrinthToken, dataStoreManager.curseForgePoints,
        dataStoreManager.curseForgeCookies
    ) { token, points, cookies -> SessionData(token, points, cookies) }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val _historyFlow: Flow<List<RevenueSnapshot>> = dataStoreManager.userId.flatMapLatest { userId ->
        if (userId.isNullOrBlank()) flowOf(emptyList())
        else revenueDao.getRecentSnapshots(userId, limit = 90)
    }

    val uiState: StateFlow<RevenueUiState> = combine(
        _settingsFlow, _sessionFlow, _historyFlow, _weekOffset, _lastUpdateTime, _rateLimited,
        _graphTimeRange, dataStoreManager.dailyGoal, dataStoreManager.monthlyGoal, dataStoreManager.uiTheme,
        _apiState
    ) { settings, session, history, weekOffset, lastUpdateTime, rateLimited, graphTimeRange, dailyGoal, monthlyGoal, uiTheme, apiState ->
        val (currency, name, theme, avatar, notifEnabled, notifThreshold, lastKnownTotal) = settings
        val (token, cfPoints, cfCookies) = session
        // History is already sorted DESC by the DAO query; reverse once for chronological order
        val sorted = history.reversed()

        // Calculate last update text
                val lastUpdateText = if (lastUpdateTime > 0) {
            val diff = System.currentTimeMillis() - lastUpdateTime
            when {
                diff < 60 * 1000 -> "Just now"
                diff < 60 * 60 * 1000 -> {
                    val mins = diff / (60 * 1000)
                    "$mins min${if (mins == 1L) "" else "s"} ago"
                }
                diff < 24 * 60 * 60 * 1000 -> {
                    val hours = diff / (60 * 60 * 1000)
                    "$hours hour${if (hours == 1L) "" else "s"} ago"
                }
                else -> {
                    val days = diff / (24 * 60 * 60 * 1000)
                    "$days day${if (days == 1L) "" else "s"} ago"
                }
            }
        } else null

        // New logic: calculate daily earnings by summing deltas between consecutive snapshots
        var graphData = emptyList<DailyRevenue>()
        val dailyEarnings = mutableListOf<DailyRevenue>()
        val dayDeltas = mutableMapOf<Long, Double>() // dayStart -> total delta for that day

        if (sorted.isNotEmpty()) {
            // Calculate deltas between consecutive snapshots
            for (i in sorted.indices) {
                val curr = sorted[i]
                val currTotal = curr.modrinthRevenue + curr.curseForgeRevenue
                val currDay = getDayStart(curr.timestamp)

                if (i == 0) {
                    // First snapshot: use lastKnownTotal as baseline
                    val baseline = if (lastKnownTotal > 0) lastKnownTotal else 0.0
                    dayDeltas[currDay] = currTotal - baseline
                } else {
                    val prev = sorted[i - 1]
                    val prevTotal = prev.modrinthRevenue + prev.curseForgeRevenue
                    val delta = currTotal - prevTotal
                    dayDeltas[currDay] = (dayDeltas[currDay] ?: 0.0) + delta
                }
            }

            // Convert to dailyEarnings list (sorted by day)
            dayDeltas.toSortedMap().forEach { (day, total) ->
                dailyEarnings.add(DailyRevenue(day, total))
            }

            // Filter for graph display based on graphTimeRange
            graphData = if (_graphTimeRange.value > 0) {
                val cutoff = getDayStart(System.currentTimeMillis()) - (_graphTimeRange.value * 24 * 60 * 60 * 1000L)
                dailyEarnings.filter { it.dateMillis >= cutoff }
            } else {
                dailyEarnings
            }
        } else {
            graphData = emptyList<DailyRevenue>()
        }

        // Calculate goal progress
        val dailyGoalProgress = if (dailyGoal > 0 && dailyEarnings.isNotEmpty()) {
            val todayEarnings = dailyEarnings.find { it.dateMillis == getDayStart(System.currentTimeMillis()) }
            val todayAmount = todayEarnings?.amount ?: 0.0
            (todayAmount / dailyGoal).toFloat().coerceIn(0f, 1f)
        } else null

        val monthlyGoalProgress = if (monthlyGoal > 0 && dailyEarnings.isNotEmpty()) {
            val monthStartMillis = getMonthStart()
            val monthEarnings = dailyEarnings.filter { it.dateMillis >= monthStartMillis }.sumOf { it.amount }
            (monthEarnings / monthlyGoal).toFloat().coerceIn(0f, 1f)
        } else null

        // weeklyData removed: unused dead code

        // Calculate insights
        val bestDay = dailyEarnings.maxByOrNull { it.amount }
        val worstDay = dailyEarnings.minByOrNull { it.amount }
        val totalAllTime = dailyEarnings.sumOf { it.amount }.let { if (it == 0.0) null else it }

        val averages = calculateAverages(dailyEarnings)

        RevenueUiState(
            curseForgePoints = cfPoints, curseForgeCookies = cfCookies ?: "",
            targetCurrency = currency, userName = name ?: "Author", appTheme = theme,
            userAvatarUrl = avatar, onboarded = !token.isNullOrBlank() || cfPoints > 0.0,
            maskedToken = if (!token.isNullOrBlank()) token.take(8) + "..." else "None",
            modrinthRevenue = apiState.modrinthRevenue,
            modrinthRevenueLast24h = apiState.modrinthRevenueLast24h,
            curseForgeRevenueUSD = apiState.curseForgeRevenueUSD,
            totalRevenue = apiState.totalRevenue,
            isLoading = apiState.isLoading,
            error = _error.value,
            history = sorted, dailyHistory = graphData,
            dailyGoal = dailyGoal,
            monthlyGoal = monthlyGoal,
            dailyGoalProgress = dailyGoalProgress,
            monthlyGoalProgress = monthlyGoalProgress,
            graphTimeRange = _graphTimeRange.value,
            dailyRecents = dailyEarnings.sortedByDescending { it.dateMillis }.take(7),
            currentWeekOffset = weekOffset,
            avgEarnings7d = averages.avg7d,
            avgEarnings30d = averages.avg30d,
            avgEarnings180d = averages.avg180d,
            avgEarnings365d = averages.avg365d,
            notificationsEnabled = notifEnabled,
            notificationThreshold = notifThreshold,
            lastKnownTotal = lastKnownTotal,
            lastUpdateText = lastUpdateText,
            bestEarningDay = bestDay,
            worstEarningDay = worstDay,
            totalEarningsAllTime = totalAllTime,
            rateLimited = rateLimited,
            uiTheme = uiTheme
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RevenueUiState())

    suspend fun exportData(): String {
        val userId = dataStoreManager.userId.first() ?: return "{}"
        val snapshots = revenueDao.getAllSnapshotsForUser(userId)
        val expenses = expenseDao.getAllExpensesSync(userId)
        val json = backupManager.exportToJson(snapshots, expenses)
        auditManager.logExportCompleted(snapshots.size + expenses.size)
        return json
    }

    suspend fun importData(json: String): Boolean {
        return try {
            val (snapshots, expenses) = backupManager.importFromJson(json)
            if (snapshots.isNotEmpty()) {
                revenueDao.insertSnapshots(snapshots)
            }
            if (expenses.isNotEmpty()) {
                expenseDao.insertExpenses(expenses)
            }
            auditManager.logImportCompleted(snapshots.size + expenses.size)
            snapshots.isNotEmpty() || expenses.isNotEmpty()
        } catch (e: Exception) { false }
    }

    fun nextWeek() { if (_weekOffset.value < 0) _weekOffset.value++ }
    fun prevWeek() { if (_weekOffset.value > -52) _weekOffset.value-- }
    fun resetWeek() { _weekOffset.value = 0 }
    fun saveModrinthToken(token: String) { viewModelScope.launch { dataStoreManager.saveModrinthToken(token) } }
    fun setCurrency(code: String) { viewModelScope.launch { dataStoreManager.saveTargetCurrency(code) } }
    fun setTheme(mode: String) { viewModelScope.launch { dataStoreManager.saveThemeMode(mode) } }
    fun setNotificationsEnabled(enabled: Boolean) { viewModelScope.launch { dataStoreManager.saveNotificationsEnabled(enabled) } }
    fun setNotificationThreshold(threshold: Double) { viewModelScope.launch { dataStoreManager.saveNotificationThreshold(threshold) } }
    fun setGraphTimeRange(days: Int) { _graphTimeRange.value = days }
    fun setRateLimited(limited: Boolean) { _rateLimited.value = limited }

    fun refreshData() {
        viewModelScope.launch {
            val lastCallTime = dataStoreManager.lastApiCallTime.first()
            if (System.currentTimeMillis() - lastCallTime < dataStoreManager.RATE_LIMIT_MS) {
                _rateLimited.value = true
                return@launch
            }
            _rateLimited.value = false
            fetchRevenueData()
        }
    }

    suspend fun fetchRevenueData() {
        _apiState.value = _apiState.value.copy(isLoading = true)
        try {
            val modResult = repository.getModrinthRevenue()
            val cfRevenue = repository.getCurseForgeRevenueInUSD()
            val total = modResult.totalAmount + cfRevenue
            val currency = dataStoreManager.targetCurrency.first()
            val totalConverted = repository.convertCurrency(total) ?: total
            val displayCurrency = if (totalConverted == total) "USD" else currency

            _apiState.value = _apiState.value.copy(
                modrinthRevenue = modResult.totalAmount,
                modrinthRevenueLast24h = modResult.last24Hours,
                curseForgeRevenueUSD = cfRevenue,
                totalRevenue = totalConverted,
                isLoading = false
            )

            // Save snapshot metadata (total + timestamps) in a single batched edit
            dataStoreManager.saveSnapshotMetadata(total, System.currentTimeMillis())

            // Trigger widget update
            com.Sourish25.MineBucks.widget.RevenueWidget.updateRevenueWidget(appContext, totalConverted, displayCurrency)
        } catch (e: Exception) {
            _error.value = e.message ?: "Unknown error"
            _apiState.value = _apiState.value.copy(isLoading = false)
            android.util.Log.e("RevenueViewModel", "Fetch failed", e)
        }
    }

    fun clearError() { _error.value = null }

    fun getGreeting(): String {
        val hour = Companion.calThreadLocal.get().get(java.util.Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..21 -> "Good Evening"
            else -> "Hello"
        }
    }

    fun resetCurseForgeSession() {
        viewModelScope.launch {
            dataStoreManager.saveCurseForgePoints(0.0)
            dataStoreManager.saveCurseForgeCookies("")
        }
    }

    fun saveLastKnownTotal(total: Double) { viewModelScope.launch { dataStoreManager.saveLastKnownTotal(total) } }
    fun saveDailyGoal(goal: Double) { viewModelScope.launch { dataStoreManager.saveDailyGoal(goal) } }
    fun saveMonthlyGoal(goal: Double) { viewModelScope.launch { dataStoreManager.saveMonthlyGoal(goal) } }

    fun exportGraphAsCsv(context: Context, dailyHistory: List<DailyRevenue>, currency: String): String {
        return try {
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "minebucks_graph_$timeStamp.csv"
            val content = StringBuilder()
            content.append("Date,Amount ($currency)\n")
            dailyHistory.sortedBy { it.dateMillis }.forEach { daily ->
                val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(daily.dateMillis))
                content.append("$date,${CurrencyUtils.format(daily.amount, currency)}\n")
            }
            val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS)
            val file = java.io.File(downloadsDir, fileName)
            file.writeText(content.toString())
            "Saved to Downloads: $fileName"
        } catch (e: Exception) {
            "Export failed: ${e.message}"
        }
    }

    fun getDebugInfo(callback: (String) -> Unit) {
        viewModelScope.launch {
            val prefs = dataStoreManager.dataStore.data.first()
            val userId = prefs[dataStoreManager.USER_ID] ?: "Not set"
            val token = prefs[dataStoreManager.MODRINTH_TOKEN]
            val tokenStatus = if (token.isNullOrBlank()) "Not set" else "Set (${token.take(8)}...)"
            val lastKnown = prefs[dataStoreManager.LAST_KNOWN_TOTAL_USD] ?: 0.0
            val lastUpdate = prefs[dataStoreManager.LAST_UPDATE_TIME] ?: 0L
            val lastUpdateStr = if (lastUpdate > 0) {
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(lastUpdate))
            } else "Never"
            val debugInfo = """
                User ID: $userId
                Token: $tokenStatus
                Last Known Total: $lastKnown
                Last Update: $lastUpdateStr
            """.trimIndent()
            callback(debugInfo)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val app = checkNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]) as ModRevenueApplication
                return RevenueViewModel(app.repository, app.dataStoreManager, app.database.revenueDao(), app.database.expenseDao(), app, app.auditManager) as T
            }
        }
    }

    private data class SettingsData(val currency: String, val name: String?, val theme: String, val avatar: String?, val notificationsEnabled: Boolean, val notificationThreshold: Double, val lastKnownTotal: Double)
    private data class SessionData(val token: String?, val points: Double, val cookies: String?)
}












