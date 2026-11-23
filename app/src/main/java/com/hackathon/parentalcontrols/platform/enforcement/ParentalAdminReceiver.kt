package com.hackathon.parentalcontrols.platform.enforcement

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import com.hackathon.parentalcontrols.platform.notifications.Notifier

/**
 * Being an active device administrator stops this app being uninstalled until the admin is turned off. No policies are
 * requested. The page that turns it off is locked behind the parent PIN in Child mode, and turning it off notifies the parent.
 */
class ParentalAdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence =
        "Turning this off lets Family App Check be uninstalled. Only a parent should do this."

    override fun onDisabled(context: Context, intent: Intent) {
        Notifier(context).notify(
            Notifier.ID_PROTECTION_LOST, "Uninstall protection is off",
            "Family App Check can now be uninstalled. A parent can turn this protection back on in the app (Family tab).",
        )
    }
}
