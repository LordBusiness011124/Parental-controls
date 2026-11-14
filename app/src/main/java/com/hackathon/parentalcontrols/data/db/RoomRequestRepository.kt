package com.hackathon.parentalcontrols.data.db

import androidx.room.withTransaction
import com.hackathon.parentalcontrols.domain.policies.AppPolicy
import com.hackathon.parentalcontrols.domain.policies.PolicyDecision
import com.hackathon.parentalcontrols.domain.requests.AppRequest
import com.hackathon.parentalcontrols.domain.requests.DecisionAudit
import com.hackathon.parentalcontrols.domain.requests.RequestRepository
import com.hackathon.parentalcontrols.domain.requests.RequestStatus
import com.hackathon.parentalcontrols.domain.requests.SubmitResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomRequestRepository(
    private val db: AppDatabase,
    private val clock: () -> Long = System::currentTimeMillis,
) : RequestRepository {
    private val dao = db.requestDao()

    override fun observeRequests(childId: Long): Flow<List<AppRequest>> = dao.observeRequests(childId).map { l -> l.map { it.toDomain() } }
    override fun observePending(childId: Long): Flow<List<AppRequest>> = dao.observePending(childId).map { l -> l.map { it.toDomain() } }
    override fun observePolicies(childId: Long): Flow<List<AppPolicy>> = dao.observePolicies(childId).map { l -> l.map { it.toDomain() } }
    override fun observeAudits(): Flow<List<DecisionAudit>> = dao.observeAudits().map { l -> l.map { it.toDomain() } }

    override suspend fun submit(childId: Long, packageName: String, reason: String): SubmitResult = db.withTransaction {
        dao.findByStatus(childId, packageName)?.let { return@withTransaction SubmitResult.AlreadyPending(it.id) }
        val id = dao.insertRequest(
            AppRequestEntity(childId = childId, packageName = packageName, reason = reason.trim().take(MAX_REASON),
                status = RequestStatus.PENDING, createdAt = clock()),
        )
        SubmitResult.Created(id)
    }

    override suspend fun decide(
        requestId: Long, decision: PolicyDecision, dailyLimitMinutes: Int?, note: String?, assessmentId: String?,
    ): AppPolicy = db.withTransaction {
        val request = dao.getRequest(requestId) ?: error("No such request")
        check(request.status == RequestStatus.PENDING) { "Request already decided" }
        val policy = writePolicy(request.childId, request.packageName, decision, dailyLimitMinutes, requestId, assessmentId)
        dao.updateRequest(
            request.copy(
                status = when (decision) {
                    PolicyDecision.APPROVED -> RequestStatus.APPROVED
                    PolicyDecision.APPROVED_WITH_LIMIT -> RequestStatus.APPROVED_WITH_CONDITIONS
                    PolicyDecision.DENIED -> RequestStatus.DENIED
                },
                decisionAt = policy.updatedAt, decisionNote = note?.trim()?.take(MAX_NOTE)?.ifEmpty { null },
            ),
        )
        policy
    }

    override suspend fun changePolicy(
        childId: Long, packageName: String, decision: PolicyDecision, dailyLimitMinutes: Int?, assessmentId: String?,
    ): AppPolicy = db.withTransaction { writePolicy(childId, packageName, decision, dailyLimitMinutes, null, assessmentId) }

    private suspend fun writePolicy(
        childId: Long, pkg: String, decision: PolicyDecision, limit: Int?, requestId: Long?, assessmentId: String?,
    ): AppPolicy {
        val old = dao.getPolicy(childId, pkg)?.toDomain()
        val now = clock()
        val new = AppPolicy(childId, pkg, decision, limit, (old?.revision ?: 0) + 1, now)
        dao.upsertPolicy(AppPolicyEntity(childId, pkg, decision, limit, new.revision, now))
        dao.insertAudit(DecisionAuditEntity(requestId = requestId, oldPolicy = old?.describe(), newPolicy = new.describe(),
            assessmentId = assessmentId, timestamp = now))
        return new
    }

    companion object {
        const val MAX_REASON = 300
        const val MAX_NOTE = 300
    }
}
