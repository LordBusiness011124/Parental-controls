package com.hackathon.parentalcontrols.platform.enforcement

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.telecom.TelecomManager
import android.view.inputmethod.InputMethodManager

/**
 * Surfaces that must never be blocked or counted: this controller, the launcher, dialer and
 * emergency functions, permission/settings/installer screens and core system UI, so a child can
 * always call for help and a parent can always repair access.
 */
class Allowlist(private val context: Context) {
    private val fixed = setOf(
        context.packageName,
        "com.android.settings", "com.android.systemui", "android",
        "com.google.android.permissioncontroller", "com.android.permissioncontroller",
        "com.google.android.packageinstaller", "com.android.packageinstaller",
        "com.android.phone", "com.android.server.telecom", "com.android.emergency",
        "com.android.dialer", "com.google.android.dialer", "com.android.contacts",
        "com.google.android.apps.nexuslauncher", "com.android.launcher3",
    )

    /** Resolved at call time: the default launcher/dialer can change. */
    fun dynamic(): Set<String> {
        val pm = context.packageManager
        val out = mutableSetOf<String>()
        pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)
            .forEach { out += it.activityInfo.packageName }
        pm.queryIntentActivities(Intent(Intent.ACTION_DIAL), PackageManager.MATCH_DEFAULT_ONLY)
            .forEach { out += it.activityInfo.packageName }
        (context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager)?.defaultDialerPackage?.let(out::add)
        return out
    }

    fun inputMethods(): Set<String> =
        (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).enabledInputMethodList.map { it.packageName }.toSet()

    fun isAllowlisted(pkg: String) = pkg in fixed || pkg in dynamic()
    fun isIgnorable(pkg: String) = pkg == "com.android.systemui" || pkg in inputMethods()
}
