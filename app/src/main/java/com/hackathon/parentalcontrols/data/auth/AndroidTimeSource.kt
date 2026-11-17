package com.hackathon.parentalcontrols.data.auth

import android.content.Context
import android.os.SystemClock
import android.provider.Settings

/** Real time sources. The boot counter lets a lock know whether the monotonic clock survived since it began. */
class AndroidTimeSource(private val context: Context) : TimeSource {
    override fun wallMillis() = System.currentTimeMillis()
    override fun elapsedMillis() = SystemClock.elapsedRealtime()
    override fun bootCount() = runCatching { Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT) }.getOrDefault(0)
}
