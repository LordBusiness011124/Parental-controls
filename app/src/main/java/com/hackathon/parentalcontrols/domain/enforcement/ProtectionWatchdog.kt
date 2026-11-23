package com.hackathon.parentalcontrols.domain.enforcement

/**
 * Pure rules for noticing that protection stopped. A background check runs about every 15 minutes and records a
 * heartbeat. It cannot stop anyone, but it lets the parent find out when the accessibility service was switched off,
 * or when this app did not run for a long stretch (phone off, safe mode, force-stopped for a long time).
 */
object ProtectionWatchdog {
    /** Android may delay background work, so only a clearly long silence counts as a gap. */
    const val HEARTBEAT_GAP_MILLIS = 45 * 60_000L

    sealed interface Finding {
        data object ServiceOff : Finding
        data class Gap(val fromMillis: Long, val toMillis: Long) : Finding
        /** With USB debugging on, someone with a cable and a computer can bypass blocking entirely. */
        data object UsbDebuggingOn : Finding
        /** With automatic date and time off, the clock can be changed to reset daily limits. */
        data object AutoTimeOff : Finding
        /** Uninstall protection was on and has been switched off. */
        data object UninstallProtectionOff : Finding
    }

    fun evaluate(
        lastBeatMillis: Long?, nowMillis: Long, serviceEnabled: Boolean,
        usbDebuggingOn: Boolean = false, autoTimeOn: Boolean = true,
        adminWasActive: Boolean = false, adminActive: Boolean = false,
    ): List<Finding> = buildList {
        if (!serviceEnabled) add(Finding.ServiceOff)
        if (lastBeatMillis != null && nowMillis - lastBeatMillis > HEARTBEAT_GAP_MILLIS) add(Finding.Gap(lastBeatMillis, nowMillis))
        if (usbDebuggingOn) add(Finding.UsbDebuggingOn)
        if (!autoTimeOn) add(Finding.AutoTimeOff)
        if (adminWasActive && !adminActive) add(Finding.UninstallProtectionOff)
    }

    /**
     * Reads Settings.Secure "enabled_accessibility_services" (colon-separated "package/class" entries, where the class
     * may be abbreviated with a leading dot) and says whether [pkg]/[cls] is in it.
     */
    fun isServiceEnabled(setting: String?, pkg: String, cls: String): Boolean =
        setting.orEmpty().split(':').any { entry ->
            val parts = entry.trim().split('/', limit = 2)
            if (parts.size != 2) return@any false
            val entryClass = if (parts[1].startsWith(".")) parts[0] + parts[1] else parts[1]
            parts[0] == pkg && entryClass == cls
        }
}
