package com.hackathon.parentalcontrols.platform.enforcement

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.hackathon.parentalcontrols.ParentalApp

/** Runs about every 15 minutes: records a heartbeat and tells the parent if protection was switched off or went quiet. */
class ProtectionWatchdogWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = try {
        (applicationContext as ParentalApp).container.runWatchdog()
        Result.success()
    } catch (e: Exception) {
        Result.retry()
    }
}
