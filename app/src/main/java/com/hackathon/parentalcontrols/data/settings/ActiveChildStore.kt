package com.hackathon.parentalcontrols.data.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.activeChildStore by preferencesDataStore(name = "active_child")

/** Which child is using this phone right now. Only a parent changes it (from Parent mode), so a child cannot pick a looser profile. */
class ActiveChildStore(private val context: Context) {
    private val key = longPreferencesKey("active_child_id")
    val activeId: Flow<Long?> = context.activeChildStore.data.map { it[key] }
    suspend fun set(id: Long) { context.activeChildStore.edit { it[key] = id } }
}
