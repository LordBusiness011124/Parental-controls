package com.hackathon.parentalcontrols.ui.setup

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.hackathon.parentalcontrols.platform.enforcement.GuardAccessibilityService
import com.hackathon.parentalcontrols.platform.usage.UsageStatsReader

/** Missing access must never be displayed as active protection. */
enum class ProtectionState(val label: String) {
    ACTIVE("Active"),
    MISSING_ACCESS("Access not granted"),
    SERVICE_STOPPED("Enabled in Settings but the service is not running"),
    UNSUPPORTED("Not supported on this device"),
}

enum class ProtectionAction { OPEN_ACCESSIBILITY_SETTINGS, OPEN_USAGE_SETTINGS, REQUEST_NOTIFICATIONS }

data class ProtectionItem(val name: String, val purpose: String, val state: ProtectionState, val action: ProtectionAction?)

object ProtectionStatus {
    fun accessibilityEnabledInSettings(ctx: Context): Boolean {
        val enabled = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        val component = "${ctx.packageName}/${GuardAccessibilityService::class.java.name}"
        return enabled.split(':').any { it.equals(component, ignoreCase = true) }
    }

    fun compute(ctx: Context, serviceConnected: Boolean, usage: UsageStatsReader): List<ProtectionItem> {
        val accessibility = when {
            // "Active" needs both: the service says it is connected AND Android's own setting still lists it.
            // The in-app flag alone can be stale if the system unbinds the service at an awkward moment.
            serviceConnected && accessibilityEnabledInSettings(ctx) -> ProtectionState.ACTIVE
            accessibilityEnabledInSettings(ctx) -> ProtectionState.SERVICE_STOPPED
            else -> ProtectionState.MISSING_ACCESS
        }
        val notif = if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
            ProtectionState.ACTIVE else ProtectionState.MISSING_ACCESS
        return listOf(
            ProtectionItem("Accessibility service", "Notices which app is open to block it or count time. Cannot read messages, typing or screens.",
                accessibility, if (accessibility == ProtectionState.ACTIVE) null else ProtectionAction.OPEN_ACCESSIBILITY_SETTINGS),
            ProtectionItem("Usage access", "Lets the app re-check measured app time after a restart.",
                if (usage.hasAccess()) ProtectionState.ACTIVE else ProtectionState.MISSING_ACCESS,
                if (usage.hasAccess()) null else ProtectionAction.OPEN_USAGE_SETTINGS),
            ProtectionItem("Notifications", "Tells a parent when protection stops. Visible on this shared device.",
                notif, if (notif == ProtectionState.ACTIVE) null else ProtectionAction.REQUEST_NOTIFICATIONS),
        )
    }
}
