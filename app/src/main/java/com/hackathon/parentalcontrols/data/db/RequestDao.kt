package com.hackathon.parentalcontrols.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.hackathon.parentalcontrols.domain.requests.RequestStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface RequestDao {
    @Query("SELECT * FROM app_request WHERE childId = :childId ORDER BY createdAt DESC, id DESC")
    fun observeRequests(childId: Long): Flow<List<AppRequestEntity>>

    @Query("SELECT * FROM app_request WHERE childId = :childId AND status = 'PENDING' ORDER BY createdAt, id")
    fun observePending(childId: Long): Flow<List<AppRequestEntity>>

    @Query("SELECT * FROM app_request WHERE id = :id")
    suspend fun getRequest(id: Long): AppRequestEntity?

    @Query("SELECT * FROM app_request WHERE childId = :childId AND packageName = :pkg AND status = :status LIMIT 1")
    suspend fun findByStatus(childId: Long, pkg: String, status: RequestStatus = RequestStatus.PENDING): AppRequestEntity?

    @Insert suspend fun insertRequest(e: AppRequestEntity): Long
    @Update suspend fun updateRequest(e: AppRequestEntity)

    @Query("SELECT * FROM app_policy WHERE childId = :childId")
    fun observePolicies(childId: Long): Flow<List<AppPolicyEntity>>

    @Query("SELECT * FROM app_policy WHERE childId = :childId AND packageName = :pkg")
    suspend fun getPolicy(childId: Long, pkg: String): AppPolicyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertPolicy(e: AppPolicyEntity)

    @Insert suspend fun insertAudit(e: DecisionAuditEntity): Long

    @Query("SELECT * FROM decision_audit ORDER BY timestamp DESC, id DESC")
    fun observeAudits(): Flow<List<DecisionAuditEntity>>
}
