package com.hackathon.parentalcontrols.data.ai

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "settings")

/** Feature flag: AI is off until a parent turns it on, and only works when Firebase is configured. */
class AiSettings(private val context: Context) {
    private val key = booleanPreferencesKey("ai_enabled")
    val enabled: Flow<Boolean> = context.settingsStore.data.map { it[key] ?: false }
    suspend fun setEnabled(v: Boolean) { context.settingsStore.edit { it[key] = v } }
}
