package com.hackathon.parentalcontrols.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.hackathon.parentalcontrols.domain.policies.AppPolicy
import com.hackathon.parentalcontrols.domain.policies.PolicyDecision
import com.hackathon.parentalcontrols.domain.requests.AppRequest
import com.hackathon.parentalcontrols.domain.requests.DecisionAudit
import com.hackathon.parentalcontrols.domain.requests.RequestStatus

@Entity(tableName = "app_request", indices = [Index("childId", "packageName", "status")])
data class AppRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val childId: Long,
    val packageName: String,
    val reason: String,
    val status: RequestStatus,
    val createdAt: Long,
    val decisionAt: Long? = null,
    val decisionNote: String? = null,
) {
    fun toDomain() = AppRequest(id, childId, packageName, reason, status, createdAt, decisionAt, decisionNote)
}

@Entity(tableName = "app_policy", primaryKeys = ["childId", "packageName"])
data class AppPolicyEntity(
    val childId: Long,
    val packageName: String,
    val decision: PolicyDecision,
    val dailyLimitMinutes: Int?,
    val revision: Int,
    val updatedAt: Long,
) {
    fun toDomain() = AppPolicy(childId, packageName, decision, dailyLimitMinutes, revision, updatedAt)
}

@Entity(tableName = "decision_audit")
data class DecisionAuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val requestId: Long?,
    val oldPolicy: String?,
    val newPolicy: String,
    val assessmentId: String?,
    val timestamp: Long,
) {
    fun toDomain() = DecisionAudit(id, requestId, oldPolicy, newPolicy, assessmentId, timestamp)
}
