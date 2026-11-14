package com.hackathon.parentalcontrols.domain.profile

import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    /** The single child profile of this one-device prototype, or null before setup. */
    fun observeProfile(): Flow<ChildProfile?>
    suspend fun createProfile(nickname: String, ageBand: AgeBand): ChildProfile
}
