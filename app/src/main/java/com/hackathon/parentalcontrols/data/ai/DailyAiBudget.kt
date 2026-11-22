package com.hackathon.parentalcontrols.data.ai

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hackathon.parentalcontrols.domain.ai.AiBudget
import java.time.LocalDate

private val Context.budgetStore by preferencesDataStore(name = "ai_budget")

/** Persisted per-day cap on real AI calls so a free tier cannot be drained by repeated taps or a restart. */
class DailyAiBudget(
    private val context: Context, private val limit: Int = DEFAULT_LIMIT, private val prefix: String = "",
    private val today: () -> String = { LocalDate.now().toString() },
) : AiBudget {
    private val dayKey = stringPreferencesKey(prefix + "day")
    private val countKey = intPreferencesKey(prefix + "count")

    override suspend fun tryConsume(): Boolean {
        var allowed = false
        context.budgetStore.edit { p ->
            val day = today()
            val count = if (p[dayKey] == day) p[countKey] ?: 0 else 0
            if (count < limit) { p[dayKey] = day; p[countKey] = count + 1; allowed = true } else { p[dayKey] = day; p[countKey] = count }
        }
        return allowed
    }

    companion object { const val DEFAULT_LIMIT = 150 }
}
