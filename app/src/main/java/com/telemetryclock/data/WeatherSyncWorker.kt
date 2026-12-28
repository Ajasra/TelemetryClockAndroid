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

        val (lat, lon, city) = resolveTargetLocation(settings, client, prefs)
        val result = client.fetchWeather(lat, lon, city)
        client.fetchWeather(settings.secondCityLat, settings.secondCityLon, settings.secondClockLabel)
            .onSuccess { secondSnapshot ->
                prefs.saveCachedSecondWeather(secondSnapshot)
            }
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
            client: OpenMeteoClient,
            prefs: ClockPreferences
        ): Triple<Double, Double, String> {
            if (settings.useAutoLocation) {
                val lastAuto = prefs.loadLastAutoLocation()
                val cachedCity = prefs.loadCachedWeather()?.cityName
                val fallbackName = lastAuto?.third ?: cachedCity ?: settings.manualCityName

                val coords = client.getCoarseLocation()
                if (coords != null) {
                    val city = client.reverseGeocodeCity(coords.first, coords.second, fallbackName)
                    prefs.saveLastAutoLocation(coords.first, coords.second, city)
                    return Triple(coords.first, coords.second, city)
                }

                // Background/widget fallback: keep last detected auto location (e.g. Shanghai)
                // instead of silently reverting to the default Edmonton coordinates.
                if (lastAuto != null) {
                    return lastAuto
                }
                val cached = prefs.loadCachedWeather()
                if (cached != null) {
                    return Triple(cached.latitude, cached.longitude, cached.cityName)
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
