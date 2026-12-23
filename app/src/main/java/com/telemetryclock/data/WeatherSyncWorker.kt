package com.telemetryclock.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.telemetryclock.widget.ClockWeatherWidgetProvider
import java.util.concurrent.TimeUnit

class WeatherSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = ClockPreferences(applicationContext)
        val client = OpenMeteoClient(applicationContext)
        val settings = prefs.loadSettings()

        val (lat, lon, city) = resolveTargetLocation(settings, client)
        val result = client.fetchWeather(lat, lon, city)
        return result.fold(
            onSuccess = { snapshot ->
                prefs.saveCachedWeather(snapshot)
                ClockWeatherWidgetProvider.updateAll(applicationContext)
                Result.success()
            },
            onFailure = {
                Result.retry()
            }
        )
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "telemetry_clock_weather_sync"

        suspend fun resolveTargetLocation(
            settings: ClockSettings,
            client: OpenMeteoClient
        ): Triple<Double, Double, String> {
            if (settings.useAutoLocation) {
                val coords = client.getCoarseLocation()
                if (coords != null) {
                    val city = client.reverseGeocodeCity(coords.first, coords.second, settings.manualCityName)
                    return Triple(coords.first, coords.second, city)
                }
            }
            return Triple(settings.manualLat, settings.manualLon, settings.manualCityName)
        }

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<WeatherSyncWorker>(
                30L,
                TimeUnit.MINUTES
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
