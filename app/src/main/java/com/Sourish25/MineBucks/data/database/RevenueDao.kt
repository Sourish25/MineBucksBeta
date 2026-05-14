package com.Sourish25.MineBucks.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RevenueDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshot(snapshot: RevenueSnapshot)

    @Query("SELECT * FROM revenue_snapshots WHERE userId = :userId ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentSnapshots(userId: String, limit: Int = 30): Flow<List<RevenueSnapshot>>

    @Query("SELECT * FROM revenue_snapshots WHERE userId = :userId AND timestamp >= :startTime ORDER BY timestamp ASC")
    fun getSnapshotsSince(userId: String, startTime: Long): Flow<List<RevenueSnapshot>>

    @Query("SELECT * FROM revenue_snapshots WHERE userId = :userId AND timestamp >= :startTime ORDER BY timestamp ASC LIMIT 1")
    suspend fun getFirstSnapshotOfDay(userId: String, startTime: Long): RevenueSnapshot?

    @Query("SELECT * FROM revenue_snapshots WHERE userId = :userId ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestSnapshot(userId: String): RevenueSnapshot?

    @Query("DELETE FROM revenue_snapshots WHERE timestamp < :threshold")
    suspend fun deleteOldSnapshots(threshold: Long): Int

    @Query("DELETE FROM revenue_snapshots WHERE userId = :userId")
    suspend fun deleteHistoryForUser(userId: String)

    @Query("DELETE FROM revenue_snapshots")
    suspend fun deleteAll()

    // NEW: Export/Import Support
    @Query("SELECT * FROM revenue_snapshots WHERE userId = :userId ORDER BY timestamp ASC")
    suspend fun getAllSnapshotsForUser(userId: String): List<RevenueSnapshot>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnapshots(snapshots: List<RevenueSnapshot>)

    @Query("SELECT COUNT(*) FROM revenue_snapshots WHERE userId = :userId")
    suspend fun getSnapshotCount(userId: String): Int
}
