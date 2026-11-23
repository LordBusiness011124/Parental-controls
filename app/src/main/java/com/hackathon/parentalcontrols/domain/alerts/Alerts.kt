package com.hackathon.parentalcontrols.domain.alerts

import kotlinx.coroutines.flow.Flow

enum class AlertType(val label: String) {
    DEMO_ADVISORY("Demo advisory"),
    EVIDENCE_UPDATED("Evidence updated"),
    PERMISSION_CHANGED("Permission change"),
    NEW_APP_INSTALLED("New app visible on device"),
    PROTECTION_OFF("Protection was off"),
    EVIDENCE_REVIEW_SUGGESTED("Evidence may be outdated (AI suggestion, unverified)"),
}

/** Acknowledgement ("I have seen this") is separate from resolution ("I dealt with it"). */
data class SecurityAlert(
    val id: Long,
    val packageName: String,
    val evidenceRevision: String,
    val type: AlertType,
    val message: String,
    val createdAt: Long,
    val acknowledgedAt: Long?,
    val resolvedAt: Long?,
    val isDemo: Boolean,
) {
    val statusLabel get() = when { resolvedAt != null -> "Resolved"; acknowledgedAt != null -> "Acknowledged, not resolved"; else -> "New" }
}

interface AlertRepository {
    fun observeAll(): Flow<List<SecurityAlert>>
    /** Deduplicated by (package, evidence revision, type). Returns the new alert id, or null if it already existed. */
    suspend fun raise(packageName: String, evidenceRevision: String, type: AlertType, message: String, isDemo: Boolean = false): Long?
    suspend fun acknowledge(id: Long)
    suspend fun resolve(id: Long)
}
