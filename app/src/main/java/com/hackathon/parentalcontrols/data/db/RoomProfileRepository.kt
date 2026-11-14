package com.hackathon.parentalcontrols.data.db

import com.hackathon.parentalcontrols.domain.profile.AgeBand
import com.hackathon.parentalcontrols.domain.profile.ChildProfile
import com.hackathon.parentalcontrols.domain.profile.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomProfileRepository(private val dao: ChildProfileDao) : ProfileRepository {
    override fun observeProfile(): Flow<ChildProfile?> = dao.observeFirst().map { it?.toDomain() }

    override suspend fun createProfile(nickname: String, ageBand: AgeBand): ChildProfile {
        val entity = ChildProfileEntity(nickname = nickname.trim(), ageBand = ageBand)
        return entity.copy(id = dao.insert(entity)).toDomain()
    }
}
