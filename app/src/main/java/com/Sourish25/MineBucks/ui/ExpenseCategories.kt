package com.Sourish25.MineBucks.ui

import androidx.compose.ui.graphics.Color

object ExpenseCategories {
    val CATEGORIES = listOf("Server", "Software", "Marketing", "Domain", "Other")

    val COLORS = mapOf(
        "Server" to Color(0xFFF44336),    // Red
        "Software" to Color(0xFF2196F3), // Blue
        "Marketing" to Color(0xFFFF9800), // Orange
        "Domain" to Color(0xFF4CAF50),   // Green
        "Other" to Color(0xFF9C27B0)      // Purple
    )

    fun getColor(category: String): Color =
        COLORS[category] ?: COLORS["Other"] ?: Color.Gray
}
