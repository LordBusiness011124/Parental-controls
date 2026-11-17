package com.hackathon.parentalcontrols.domain.enforcement

/**
 * Best-effort protection for the guard itself. Settings stays reachable (Wi-Fi, display, etc.), but the pages that
 * can switch this app off, wipe its data or change the clock are blocked in Child mode unless a parent entered the PIN recently.
 * Matching is by window class name, which varies by manufacturer, so this raises the bar but is NOT tamper-proof;
 * a durable fix needs Device Owner provisioning.
 */
object SettingsGuard {
    const val SETTINGS_PACKAGE = "com.android.settings"
    /** How long after a parent unlocks that sensitive Settings pages stay open. */
    const val PARENT_GRACE_MILLIS = 5 * 60_000L

    private val SENSITIVE = Regex("(?i)(accessibility|installedappdetails|appinfo|applicationdetail|datetime|date_time|deviceadmin|specialaccess)")

    fun isSensitive(packageName: String, className: String?): Boolean =
        packageName == SETTINGS_PACKAGE && className != null && SENSITIVE.containsMatchIn(className)
}
