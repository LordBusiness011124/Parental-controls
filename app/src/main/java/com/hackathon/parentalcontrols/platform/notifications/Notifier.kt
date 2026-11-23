package com.hackathon.parentalcontrols.platform.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/**
 * Local notifications are visible on this shared device; private remote parent alerts need the
 * future backend. Nothing here sends data anywhere.
 */
class Notifier(private val context: Context) {
    private val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun canPost() = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun notify(id: Int, title: String, text: String) {
        if (!canPost()) return
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Family App Check alerts", NotificationManager.IMPORTANCE_DEFAULT))
        nm.notify(id, NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title).setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text)).setAutoCancel(true).build())
    }

    companion object {
        const val CHANNEL = "alerts"
        const val ID_PROTECTION_LOST = 1
        const val ID_REVIEW = 2
        const val ID_NEW_APP = 3
    }
}
