package com.Sourish25.MineBucks.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class DataStoreManager(private val context: Context) {


    val modrinthToken: Flow<String?> = context.dataStore.data
        .map { preferences -> preferences[MODRINTH_TOKEN] }

    val curseForgeCookies: Flow<String?> = context.dataStore.data
        .map { preferences -> preferences[CURSEFORGE_COOKIES] }

    val curseForgePoints: Flow<Double> = context.dataStore.data
        .map { preferences -> preferences[CURSEFORGE_POINTS] ?: 0.0 }
        
    val userName: Flow<String?> = context.dataStore.data
        .map { preferences -> preferences[USER_NAME] }
        
    val targetCurrency: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[TARGET_CURRENCY] ?: "USD" }

    val themeMode: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[THEME_MODE] ?: "SYSTEM" }

    val uiTheme: Flow<String> = context.dataStore.data
        .map { preferences -> preferences[UI_THEME] ?: "ORE_OBSIDIAN" }

    val notificationsEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences -> preferences[NOTIFICATIONS_ENABLED] ?: true }

    val notificationThreshold: Flow<Double> = context.dataStore.data
        .map { preferences -> preferences[NOTIFICATION_THRESHOLD] ?: 0.50 }

    val userAvatar: Flow<String?> = context.dataStore.data
        .map { preferences -> preferences[USER_AVATAR] }

    val deviceId: Flow<String?> = context.dataStore.data
        .map { preferences -> preferences[DEVICE_ID] }

    suspend fun getOrCreateDeviceId(): String {
        // Atomic read-and-set: DataStore.edit is transactional, so this is safe.
        // First, try to read an existing ID.
        val existing = context.dataStore.data.first()[DEVICE_ID]
        if (existing != null) return existing

        // No existing ID — generate and store one atomically.
        val newId = java.util.UUID.randomUUID().toString()
        context.dataStore.edit { prefs ->
            // Re-check inside the edit in case another coroutine wrote it concurrently
            if (prefs[DEVICE_ID] == null) {
                prefs[DEVICE_ID] = newId
            }
        }
        return context.dataStore.data.first()[DEVICE_ID] ?: newId
    }

    suspend fun saveModrinthToken(token: String) {
        context.dataStore.edit { it[MODRINTH_TOKEN] = token }
    }

    suspend fun saveCurseForgePoints(points: Double) {
        context.dataStore.edit { it[CURSEFORGE_POINTS] = points }
    }
    
    suspend fun saveCurseForgeCookies(cookies: String) {
        context.dataStore.edit { it[CURSEFORGE_COOKIES] = cookies }
    }
    
    suspend fun saveUserName(name: String) {
        context.dataStore.edit { it[USER_NAME] = name }
    }
    
    suspend fun saveUserAvatar(url: String) {
        context.dataStore.edit { it[USER_AVATAR] = url }
    }
    
    suspend fun saveTargetCurrency(currency: String) {
        context.dataStore.edit { it[TARGET_CURRENCY] = currency }
    }
    
    suspend fun saveThemeMode(mode: String) {
        context.dataStore.edit { it[THEME_MODE] = mode }
    }

    suspend fun saveUiTheme(theme: String) {
        context.dataStore.edit { it[UI_THEME] = theme }
    }

    suspend fun saveNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun saveNotificationThreshold(threshold: Double) {
        context.dataStore.edit { it[NOTIFICATION_THRESHOLD] = threshold }
    }

    val lastKnownTotal: Flow<Double> = context.dataStore.data
        .map { preferences -> preferences[LAST_KNOWN_TOTAL_USD] ?: 0.0 }

    suspend fun saveLastKnownTotal(total: Double) {
        context.dataStore.edit { it[LAST_KNOWN_TOTAL_USD] = total }
    }

    val lastSnapshotTime: Flow<Long> = context.dataStore.data
        .map { preferences -> preferences[LAST_SNAPSHOT_TIME] ?: 0L }

    suspend fun saveLastSnapshotTime(time: Long) {
        context.dataStore.edit { it[LAST_SNAPSHOT_TIME] = time }
    }

    val lastUpdateTime: Flow<Long> = context.dataStore.data
        .map { preferences -> preferences[LAST_UPDATE_TIME] ?: 0L }

    suspend fun saveLastUpdateTime(time: Long) {
        context.dataStore.edit { it[LAST_UPDATE_TIME] = time }
    }

    // Batched edit for snapshot metadata to avoid race conditions
    suspend fun saveSnapshotMetadata(total: Double, timestamp: Long) {
        context.dataStore.edit {
            it[LAST_KNOWN_TOTAL_USD] = total
            it[LAST_SNAPSHOT_TIME] = timestamp
            it[LAST_UPDATE_TIME] = timestamp
        }
    }

    val lastApiCallTime: Flow<Long> = context.dataStore.data
        .map { preferences -> preferences[LAST_API_CALL_TIME] ?: 0L }

    suspend fun saveLastApiCallTime(time: Long) {
        context.dataStore.edit { it[LAST_API_CALL_TIME] = time }
    }

    val dailyGoal: Flow<Double> = context.dataStore.data
        .map { preferences -> preferences[DAILY_GOAL] ?: 0.0 }

    suspend fun saveDailyGoal(goal: Double) {
        context.dataStore.edit { it[DAILY_GOAL] = goal }
    }

    val monthlyGoal: Flow<Double> = context.dataStore.data
        .map { preferences -> preferences[MONTHLY_GOAL] ?: 0.0 }

    suspend fun saveMonthlyGoal(goal: Double) {
        context.dataStore.edit { it[MONTHLY_GOAL] = goal }
    }

    val userId: Flow<String?> = context.dataStore.data
        .map { preferences -> preferences[USER_ID] }

    suspend fun saveUserId(id: String) {
        context.dataStore.edit { it[USER_ID] = id }
    }
    
    companion object {
        val MODRINTH_TOKEN = stringPreferencesKey("modrinth_token")
        val CURSEFORGE_POINTS = doublePreferencesKey("curseforge_points")
        val CURSEFORGE_COOKIES = stringPreferencesKey("curseforge_cookies")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_AVATAR = stringPreferencesKey("user_avatar")
        val USER_ID = stringPreferencesKey("user_id")
        val TARGET_CURRENCY = stringPreferencesKey("target_currency")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val UI_THEME = stringPreferencesKey("ui_theme")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFICATION_THRESHOLD = doublePreferencesKey("notification_threshold")
        val DEVICE_ID = stringPreferencesKey("device_id")
        val LAST_KNOWN_TOTAL_USD = doublePreferencesKey("last_known_total_usd")
        val LAST_SNAPSHOT_TIME = longPreferencesKey("last_snapshot_time")
        val LAST_UPDATE_TIME = longPreferencesKey("last_update_time")
        val LAST_API_CALL_TIME = longPreferencesKey("last_api_call_time")
        val DAILY_GOAL = doublePreferencesKey("daily_goal")
        val MONTHLY_GOAL = doublePreferencesKey("monthly_goal")
        val RATE_LIMIT_MS = 5 * 60 * 1000L
    }
}
