package com.Sourish25.MineBucks.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "expenses")
@Serializable
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long,
    val amount: Double,
    val category: String, // Server, Software, Marketing, Domain, Other
    val note: String,
    val userId: String
)
