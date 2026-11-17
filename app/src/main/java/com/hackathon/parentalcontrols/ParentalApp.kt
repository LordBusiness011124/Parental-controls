package com.hackathon.parentalcontrols

import android.app.Application
import androidx.work.Configuration
import kotlinx.coroutines.launch

/**
 * WorkManager is initialized on demand (its default start-up initializer is removed in the manifest) and our first use is
 * scheduled from a background coroutine, so building it never blocks the main thread during launch.
 */
class ParentalApp : Application(), Configuration.Provider {
    val container: AppContainer by lazy { AppContainer(this) }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setMinimumLoggingLevel(android.util.Log.ERROR).build()

    override fun onCreate() {
        super.onCreate()
        container.appScope.launch { container.scheduleBackgroundChecks() }
    }
}
