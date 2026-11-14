package com.hackathon.parentalcontrols

import android.app.Application

class ParentalApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        container.scheduleBackgroundChecks()
    }
}
