package com.hackathon.parentalcontrols.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.strictStore by preferencesDataStore(name = "strict_mode")

/**
 * Strict mode: apps the child has installed are blocked until a parent decides about them.
 * Off by default, so turning the prototype on never surprises anyone. System apps are never affected.
 */
class StrictModeSettings(private val context: Context) {
    private val key = booleanPreferencesKey("block_unreviewed")
    val enabled: Flow<Boolean> = context.strictStore.data.map { it[key] ?: false }
    suspend fun setEnabled(v: Boolean) { context.strictStore.edit { it[key] = v } }
}
