package com.hackathon.parentalcontrols.data.db

import com.hackathon.parentalcontrols.domain.enforcement.UsageStore

class RoomUsageStore(private val dao: UsageDao) : UsageStore {
    override suspend fun load(dayKey: String, packageName: String) = dao.duration(packageName, dayKey) ?: 0L
    override suspend fun save(dayKey: String, packageName: String, durationMillis: Long, checkpointAt: Long) =
        dao.upsert(UsageCheckpointEntity(packageName, dayKey, durationMillis, checkpointAt))
}
