package com.hackathon.parentalcontrols.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChildProfileDao {
    @Query("SELECT * FROM child_profile ORDER BY id LIMIT 1")
    fun observeFirst(): Flow<ChildProfileEntity?>

    @Query("SELECT * FROM child_profile ORDER BY id")
    fun observeAll(): Flow<List<ChildProfileEntity>>

    @Insert
    suspend fun insert(entity: ChildProfileEntity): Long
}
