package com.hackathon.parentalcontrols.data.auth

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.pinStore by preferencesDataStore(name = "pin")

class DataStorePinStorage(private val context: Context) : PinStorage {
    private val saltKey = stringPreferencesKey("salt")
    private val hashKey = stringPreferencesKey("hash")
    private val iterKey = intPreferencesKey("iterations")
    private val failedKey = intPreferencesKey("failed_attempts")
    private val lockedKey = longPreferencesKey("locked_until")
    private val lockStartKey = longPreferencesKey("lock_start_elapsed")
    private val lockDurKey = longPreferencesKey("lock_duration")
    private val lockBootKey = intPreferencesKey("lock_boot")

    override suspend fun read(): PinRecord? {
        val p = context.pinStore.data.first()
        val salt = p[saltKey] ?: return null
        val hash = p[hashKey] ?: return null
        return PinRecord(
            salt = Base64.decode(salt, Base64.NO_WRAP),
            hash = Base64.decode(hash, Base64.NO_WRAP),
            iterations = p[iterKey] ?: return null,
            failedAttempts = p[failedKey] ?: 0,
            lockedUntilMillis = p[lockedKey] ?: 0L,
            lockStartElapsed = p[lockStartKey] ?: 0L,
            lockDurationMillis = p[lockDurKey] ?: 0L,
            lockBootCount = p[lockBootKey] ?: -1,
        )
    }

    override suspend fun write(record: PinRecord) {
        context.pinStore.edit {
            it[saltKey] = Base64.encodeToString(record.salt, Base64.NO_WRAP)
            it[hashKey] = Base64.encodeToString(record.hash, Base64.NO_WRAP)
            it[iterKey] = record.iterations
            it[failedKey] = record.failedAttempts
            it[lockedKey] = record.lockedUntilMillis
            it[lockStartKey] = record.lockStartElapsed
            it[lockDurKey] = record.lockDurationMillis
            it[lockBootKey] = record.lockBootCount
        }
    }
}
