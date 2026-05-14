package com.Sourish25.MineBucks.data.backup

import android.content.Context
import com.Sourish25.MineBucks.data.database.ExpenseEntity
import com.Sourish25.MineBucks.data.database.RevenueSnapshot
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Serializable
data class BackupData(
    val version: Int = 1,
    val exportDate: Long = System.currentTimeMillis(),
    val snapshots: List<RevenueSnapshot>,
    val expenses: List<ExpenseEntity> = emptyList()
)

class BackupManager(private val context: Context) {
    
    private val json = Json { 
        prettyPrint = true
        ignoreUnknownKeys = true 
    }
    
    suspend fun exportToJson(
        snapshots: List<RevenueSnapshot>,
        expenses: List<ExpenseEntity> = emptyList()
    ): String {
        val backup = BackupData(snapshots = snapshots, expenses = expenses)
        return json.encodeToString(BackupData.serializer(), backup)
    }
    
    suspend fun importFromJson(jsonString: String): Pair<List<RevenueSnapshot>, List<ExpenseEntity>> {
        return try {
            val backup = json.decodeFromString(BackupData.serializer(), jsonString)
            Pair(backup.snapshots, backup.expenses)
        } catch (e: Exception) {
            Pair(emptyList(), emptyList())
        }
    }
    
    fun getExportFileName(): String {
        val date = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.getDefault()).format(Date())
        return "MineBucks_Backup_$date.json"
    }
}
