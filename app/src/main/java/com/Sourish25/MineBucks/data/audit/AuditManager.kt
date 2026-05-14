package com.Sourish25.MineBucks.data.audit

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.auditDataStore: DataStore<Preferences> by preferencesDataStore(name = "audit_log")

class AuditManager(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val AUDIT_LOG_KEY = stringPreferencesKey("audit_log")
    private val MAX_ENTRIES = 100

    val auditLog: Flow<List<AuditEntry>> = context.auditDataStore.data
        .map { preferences ->
            val jsonString = preferences[AUDIT_LOG_KEY] ?: "[]"
            try {
                json.decodeFromString<List<AuditEntry>>(jsonString)
            } catch (e: Exception) {
                emptyList()
            }
        }

    suspend fun log(entry: AuditEntry) {
        context.auditDataStore.edit { preferences ->
            val current = try {
                json.decodeFromString<List<AuditEntry>>(preferences[AUDIT_LOG_KEY] ?: "[]")
            } catch (e: Exception) {
                emptyList()
            }
            val updated = (current + entry).takeLast(MAX_ENTRIES)
            preferences[AUDIT_LOG_KEY] = json.encodeToString(updated)
        }
    }

    suspend fun logSnapshotSaved(total: Double, source: String) {
        log(AuditEntry(System.currentTimeMillis(), "SNAPSHOT_SAVED", "Total: $total from $source"))
    }

    suspend fun logImportCompleted(count: Int) {
        log(AuditEntry(System.currentTimeMillis(), "IMPORT_COMPLETED", "Imported $count snapshots"))
    }

    suspend fun logExportCompleted(count: Int) {
        log(AuditEntry(System.currentTimeMillis(), "EXPORT_COMPLETED", "Exported $count snapshots"))
    }

    suspend fun logDBCleanup(deletedCount: Int) {
        log(AuditEntry(System.currentTimeMillis(), "DB_CLEANUP", "Deleted $deletedCount old snapshots"))
    }

    suspend fun logError(source: String, message: String) {
        log(AuditEntry(System.currentTimeMillis(), "ERROR", "[$source] $message"))
    }

    suspend fun logRevenueChange(delta: Double, source: String) {
        log(AuditEntry(System.currentTimeMillis(), "REVENUE_CHANGE", "Delta: $delta from $source"))
    }

    suspend fun clearLog() {
        context.auditDataStore.edit { it[AUDIT_LOG_KEY] = "[]" }
    }
}
