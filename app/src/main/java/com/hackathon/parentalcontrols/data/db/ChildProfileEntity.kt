package com.hackathon.parentalcontrols.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.hackathon.parentalcontrols.domain.profile.AgeBand
import com.hackathon.parentalcontrols.domain.profile.ChildProfile

@Entity(tableName = "child_profile")
data class ChildProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nickname: String,
    val ageBand: AgeBand,
) {
    fun toDomain() = ChildProfile(id, nickname, ageBand)
}
