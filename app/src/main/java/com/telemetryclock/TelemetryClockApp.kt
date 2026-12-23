package com.telemetryclock

import android.app.Application
import com.telemetryclock.data.WeatherSyncWorker

class TelemetryClockApp : Application() {
    override fun onCreate() {
        super.onCreate()
        WeatherSyncWorker.schedule(this)
    }
}
