package com.hackathon.parentalcontrols.domain.enforcement

interface UsageStore {
    suspend fun load(dayKey: String, packageName: String): Long
    suspend fun save(dayKey: String, packageName: String, durationMillis: Long, checkpointAt: Long)
}

/**
 * Counts interactive foreground time per package per local calendar day.
 *  - Only one package is active at a time, so several activities of the same app are never double counted.
 *  - [onForeground] with null (home, controller, overlay, allowlisted, screen off) stops counting.
 *  - Durations come from the monotonic [elapsed] clock; the day label comes from [dayKey] (local calendar day).
 *  - Each [tick] persists a checkpoint, so a process death loses at most one tick of data.
 *  - A session that spans midnight is credited to the day it started in until the next tick, then splits.
 * Limits: multi-window and picture-in-picture are not modelled; only the package that most recently
 * received window focus is counted.
 */
class UsageAccountant(
    private val elapsed: () -> Long,
    private val wallClock: () -> Long,
    private val dayKey: () -> String,
    private val store: UsageStore,
) {
    private val cache = HashMap<Pair<String, String>, Long>()
    var current: String? = null
        private set
    private var currentDay = ""
    private var lastCredit = 0L

    private suspend fun base(day: String, pkg: String): Long = cache.getOrPut(day to pkg) { store.load(day, pkg) }

    /** Time used today including the in-flight session. */
    suspend fun usedToday(pkg: String): Long {
        val day = dayKey()
        val stored = base(day, pkg)
        return stored + if (current == pkg && currentDay == day) elapsed() - lastCredit else 0L
    }

    private suspend fun credit() {
        val pkg = current ?: return
        val now = elapsed()
        val total = base(currentDay, pkg) + (now - lastCredit)
        cache[currentDay to pkg] = total
        lastCredit = now
        store.save(currentDay, pkg, total, wallClock())
    }

    suspend fun onForeground(pkg: String?) {
        if (pkg == current) return
        credit()
        current = pkg
        currentDay = dayKey()
        lastCredit = elapsed()
    }

    suspend fun tick() {
        credit()
        if (current != null && dayKey() != currentDay) { currentDay = dayKey() } // day rollover: new day starts at 0
    }

    /** Raises today's total (never lowers it), e.g. from UsageStatsManager after process death. */
    suspend fun reconcileTo(pkg: String, millis: Long) {
        val day = dayKey()
        val stored = base(day, pkg)
        if (millis > stored) { cache[day to pkg] = millis; store.save(day, pkg, millis, wallClock()) }
    }
}
