package com.hackathon.parentalcontrols.data.db

import com.hackathon.parentalcontrols.data.settings.ActiveChildStore
import com.hackathon.parentalcontrols.domain.profile.AgeBand
import com.hackathon.parentalcontrols.domain.profile.ChildProfile
import com.hackathon.parentalcontrols.domain.profile.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** [active] is optional so tests can build this with just a DAO; without it the first child is the active one. */
class RoomProfileRepository(private val dao: ChildProfileDao, private val active: ActiveChildStore? = null) : ProfileRepository {
    override fun observeProfile(): Flow<ChildProfile?> =
        combine(dao.observeAll(), active?.activeId ?: flowOf(null)) { list, id ->
            (list.firstOrNull { it.id == id } ?: list.firstOrNull())?.toDomain()
        }.distinctUntilChanged()

    override fun observeAll(): Flow<List<ChildProfile>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun createProfile(nickname: String, ageBand: AgeBand): ChildProfile {
        val entity = ChildProfileEntity(nickname = nickname.trim(), ageBand = ageBand)
        return entity.copy(id = dao.insert(entity)).toDomain()
    }

    override suspend fun setActive(id: Long) { active?.set(id) }
}
