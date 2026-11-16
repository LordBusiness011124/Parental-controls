package com.hackathon.parentalcontrols.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.hackathon.parentalcontrols.domain.research.AutoResearch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

@Entity(tableName = "auto_research")
data class AutoResearchEntity(@PrimaryKey val packageName: String, val json: String, val researchedAt: Long)

@Dao
interface AutoResearchDao {
    @Query("SELECT * FROM auto_research WHERE packageName = :pkg")
    fun observe(pkg: String): Flow<AutoResearchEntity?>

    @Query("SELECT * FROM auto_research")
    fun observeAll(): Flow<List<AutoResearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(e: AutoResearchEntity)
}

class AutoResearchRepository(private val dao: AutoResearchDao) {
    private val json = Json { ignoreUnknownKeys = true }
    fun observe(pkg: String): Flow<AutoResearch?> = dao.observe(pkg).map { e -> e?.let { runCatching { json.decodeFromString(AutoResearch.serializer(), it.json) }.getOrNull() } }
    fun observeAll(): Flow<List<AutoResearch>> = dao.observeAll().map { l -> l.mapNotNull { e -> runCatching { json.decodeFromString(AutoResearch.serializer(), e.json) }.getOrNull() } }
    suspend fun save(r: AutoResearch) = dao.upsert(AutoResearchEntity(r.packageName, json.encodeToString(AutoResearch.serializer(), r), r.researchedAtMillis))
}
