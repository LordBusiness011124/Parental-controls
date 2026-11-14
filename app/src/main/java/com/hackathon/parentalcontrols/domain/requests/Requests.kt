package com.hackathon.parentalcontrols.domain.requests

import com.hackathon.parentalcontrols.domain.policies.AppPolicy
import com.hackathon.parentalcontrols.domain.policies.PolicyDecision
import kotlinx.coroutines.flow.Flow

enum class RequestStatus(val label: String) {
    PENDING("Waiting for a parent"),
    APPROVED("Approved"),
    APPROVED_WITH_CONDITIONS("Approved with conditions"),
    DENIED("Denied"),
}

data class AppRequest(
    val id: Long,
    val childId: Long,
    val packageName: String,
    val reason: String,
    val status: RequestStatus,
    val createdAt: Long,
    val decisionAt: Long?,
    val decisionNote: String?,
)

data class DecisionAudit(
    val id: Long,
    val requestId: Long?,
    val oldPolicy: String?,
    val newPolicy: String,
    /** Assessment id plus evidence-hash prefix; null for unknown apps that have no assessment. */
    val assessmentId: String?,
    val timestamp: Long,
)

sealed interface SubmitResult {
    data class Created(val id: Long) : SubmitResult
    /** A pending request for this child/app already exists; no duplicate was written. */
    data class AlreadyPending(val id: Long) : SubmitResult
}

interface RequestRepository {
    fun observeRequests(childId: Long): Flow<List<AppRequest>>
    fun observePending(childId: Long): Flow<List<AppRequest>>
    fun observePolicies(childId: Long): Flow<List<AppPolicy>>
    fun observeAudits(): Flow<List<DecisionAudit>>
    suspend fun submit(childId: Long, packageName: String, reason: String): SubmitResult

    /** Decides a pending request; request update, policy write and audit are one transaction. */
    suspend fun decide(
        requestId: Long, decision: PolicyDecision, dailyLimitMinutes: Int?, note: String?, assessmentId: String?,
    ): AppPolicy

    /** Revises policy outside a request (e.g. revoke or reverse a denial). Always audited. */
    suspend fun changePolicy(
        childId: Long, packageName: String, decision: PolicyDecision, dailyLimitMinutes: Int?, assessmentId: String?,
    ): AppPolicy
}
