package com.Sourish25.MineBucks.data.audit

import kotlinx.serialization.Serializable

@Serializable
data class AuditEntry(
    val timestamp: Long,
    val action: String,
    val details: String
)
