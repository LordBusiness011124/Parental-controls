package com.hackathon.parentalcontrols.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "usage_checkpoint", primaryKeys = ["packageName", "dayKey"])
data class UsageCheckpointEntity(val packageName: String, val dayKey: String, val durationMillis: Long, val checkpointAt: Long)

@Entity(tableName = "permission_snapshot", primaryKeys = ["packageName"])
data class PermissionSnapshotEntity(
    val packageName: String,
    val versionCode: Long,
    val requestedPermissions: String,
    val grantedPermissions: String,
    val observedAt: Long,
)

@Dao
interface UsageDao {
    @Query("SELECT durationMillis FROM usage_checkpoint WHERE packageName = :pkg AND dayKey = :day")
    suspend fun duration(pkg: String, day: String): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(e: UsageCheckpointEntity)

    @Query("SELECT * FROM usage_checkpoint WHERE dayKey = :day")
    fun observeDay(day: String): Flow<List<UsageCheckpointEntity>>

    @Query("SELECT * FROM permission_snapshot WHERE packageName = :pkg")
    suspend fun snapshot(pkg: String): PermissionSnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertSnapshot(e: PermissionSnapshotEntity)
}
