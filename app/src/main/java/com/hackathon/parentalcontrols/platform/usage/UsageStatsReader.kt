package com.hackathon.parentalcontrols.platform.usage

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process

/** Reads UsageStatsManager events (needs user-granted usage access). Measures use; it cannot suspend apps. */
class UsageStatsReader(private val context: Context) {
    fun hasAccess(): Boolean {
        val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        return ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED
    }

    /**
     * Foreground milliseconds for [packages] in [from, to). A package is foreground while at least one
     * of its activities is resumed, so several activities of one app are not double counted.
     */
    fun foregroundMillis(packages: Set<String>, from: Long, to: Long): Map<String, Long> {
        if (packages.isEmpty() || !hasAccess()) return emptyMap()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val events = usm.queryEvents(from, to)
        val e = UsageEvents.Event()
        val resumed = HashMap<String, MutableSet<String>>()
        val since = HashMap<String, Long>()
        val total = HashMap<String, Long>()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            val pkg = e.packageName ?: continue
            if (pkg !in packages) continue
            val set = resumed.getOrPut(pkg) { mutableSetOf() }
            when (e.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> { if (set.isEmpty()) since[pkg] = e.timeStamp; set += e.className.orEmpty() }
                UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED -> {
                    if (set.remove(e.className.orEmpty()) && set.isEmpty()) {
                        since.remove(pkg)?.let { total[pkg] = (total[pkg] ?: 0L) + (e.timeStamp - it) }
                    }
                }
            }
        }
        since.forEach { (pkg, start) -> total[pkg] = (total[pkg] ?: 0L) + (to - start) }
        return total
    }
}
