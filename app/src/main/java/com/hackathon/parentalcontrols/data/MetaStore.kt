package com.hackathon.parentalcontrols.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

private val Context.metaStore by preferencesDataStore(name = "meta")

/** Small bookkeeping for alerts: whether the install baseline exists and the last-seen evidence hashes. */
class MetaStore(private val context: Context) {
    private val baselineKey = booleanPreferencesKey("install_baseline_done")
    private val seenKey = stringPreferencesKey("evidence_seen")
    private val ser = MapSerializer(String.serializer(), String.serializer())

    private val heartbeatKey = androidx.datastore.preferences.core.longPreferencesKey("protection_heartbeat")
    suspend fun lastHeartbeat(): Long? = context.metaStore.data.first()[heartbeatKey]
    suspend fun saveHeartbeat(millis: Long) { context.metaStore.edit { it[heartbeatKey] = millis } }

    private val adminKey = androidx.datastore.preferences.core.booleanPreferencesKey("uninstall_protection_was_on")
    suspend fun adminWasActive(): Boolean = context.metaStore.data.first()[adminKey] ?: false
    suspend fun saveAdminWasActive(v: Boolean) { context.metaStore.edit { it[adminKey] = v } }

    suspend fun baselineDone() = context.metaStore.data.first()[baselineKey] ?: false
    suspend fun markBaselineDone() { context.metaStore.edit { it[baselineKey] = true } }
    suspend fun evidenceSeen(): Map<String, String> =
        context.metaStore.data.first()[seenKey]?.let { runCatching { Json.decodeFromString(ser, it) }.getOrNull() } ?: emptyMap()
    suspend fun saveEvidenceSeen(m: Map<String, String>) { context.metaStore.edit { it[seenKey] = Json.encodeToString(ser, m) } }
}
