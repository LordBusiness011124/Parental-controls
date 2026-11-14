package com.hackathon.parentalcontrols.platform.inspection

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.hackathon.parentalcontrols.ParentalApp

/** Periodic and on-demand background check (evidence revisions and package changes). */
class EvidenceRefreshWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = try {
        (applicationContext as ParentalApp).container.checkForAlerts()
        Result.success()
    } catch (e: Exception) {
        Result.retry()
    }
}
