package com.hackathon.parentalcontrols.domain.profile

import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    /** The child using this phone right now (the parent chooses), or null before setup. */
    fun observeProfile(): Flow<ChildProfile?>
    /** Every child profile on this phone. */
    fun observeAll(): Flow<List<ChildProfile>>
    suspend fun createProfile(nickname: String, ageBand: AgeBand): ChildProfile
    /** Makes [id] the child using this phone. Called only from Parent mode. */
    suspend fun setActive(id: Long)
}
