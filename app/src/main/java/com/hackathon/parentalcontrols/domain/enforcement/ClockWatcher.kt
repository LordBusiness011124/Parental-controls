package com.hackathon.parentalcontrols.domain.enforcement

import kotlin.math.abs

/**
 * Flags wall-clock or timezone changes rather than promising resistance to tampering: if wall time
 * and monotonic time drift apart between checks, or the zone changes, a parent should look.
 */
class ClockWatcher(private val toleranceMillis: Long = 2 * 60_000L) {
    private var lastWall = 0L
    private var lastElapsed = 0L
    private var lastZone: String? = null

    /** Returns a human-readable anomaly or null. Call regularly (and once at start). */
    fun check(wall: Long, elapsed: Long, zoneId: String): String? {
        var out: String? = null
        if (lastZone != null) {
            if (zoneId != lastZone) out = "Time zone changed ($lastZone → $zoneId). Daily limits reset on local midnight."
            else if (abs((wall - lastWall) - (elapsed - lastElapsed)) > toleranceMillis) out = "The device clock was changed. Daily time totals may be unreliable."
        }
        lastWall = wall; lastElapsed = elapsed; lastZone = zoneId
        return out
    }
}
