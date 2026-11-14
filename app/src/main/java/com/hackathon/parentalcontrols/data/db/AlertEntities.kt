package com.hackathon.parentalcontrols.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.hackathon.parentalcontrols.domain.alerts.AlertRepository
import com.hackathon.parentalcontrols.domain.alerts.AlertType
import com.hackathon.parentalcontrols.domain.alerts.SecurityAlert
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "security_alert", indices = [Index(value = ["packageName", "evidenceRevision", "type"], unique = true)])
data class SecurityAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val evidenceRevision: String,
    val type: AlertType,
    val message: String,
    val createdAt: Long,
    val acknowledgedAt: Long? = null,
    val resolvedAt: Long? = null,
    val isDemo: Boolean = false,
) {
    fun toDomain() = SecurityAlert(id, packageName, evidenceRevision, type, message, createdAt, acknowledgedAt, resolvedAt, isDemo)
}

@Dao
interface AlertDao {
    @Query("SELECT * FROM security_alert ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<SecurityAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(e: SecurityAlertEntity): Long

    @Query("UPDATE security_alert SET acknowledgedAt = :now WHERE id = :id AND acknowledgedAt IS NULL")
    suspend fun acknowledge(id: Long, now: Long)

    @Query("UPDATE security_alert SET resolvedAt = :now, acknowledgedAt = COALESCE(acknowledgedAt, :now) WHERE id = :id AND resolvedAt IS NULL")
    suspend fun resolve(id: Long, now: Long)
}

class RoomAlertRepository(private val dao: AlertDao, private val clock: () -> Long = System::currentTimeMillis) : AlertRepository {
    override fun observeAll(): Flow<List<SecurityAlert>> = dao.observeAll().map { l -> l.map { it.toDomain() } }

    override suspend fun raise(packageName: String, evidenceRevision: String, type: AlertType, message: String, isDemo: Boolean): Long? {
        val id = dao.insert(SecurityAlertEntity(packageName = packageName, evidenceRevision = evidenceRevision, type = type,
            message = message.take(400), createdAt = clock(), isDemo = isDemo))
        return id.takeIf { it != -1L }
    }

    override suspend fun acknowledge(id: Long) = dao.acknowledge(id, clock())
    override suspend fun resolve(id: Long) = dao.resolve(id, clock())
}
