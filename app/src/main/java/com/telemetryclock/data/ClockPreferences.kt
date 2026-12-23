package com.telemetryclock.data

import android.content.Context
import android.content.SharedPreferences

data class ClockSettings(
    val useAutoLocation: Boolean = true,
    val manualCityName: String = "Edmonton",
    val manualLat: Double = 53.5461,
    val manualLon: Double = -113.4938,
    val secondClockLabel: String = "EDMONTON",
    val secondClockTimezoneId: String = "America/Edmonton",
    val useFahrenheit: Boolean = false
)

class ClockPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): ClockSettings {
        return ClockSettings(
            useAutoLocation = prefs.getBoolean(KEY_AUTO_LOCATION, true),
            manualCityName = prefs.getString(KEY_MANUAL_CITY, "Edmonton") ?: "Edmonton",
            manualLat = prefs.getString(KEY_MANUAL_LAT, "53.5461")?.toDoubleOrNull() ?: 53.5461,
            manualLon = prefs.getString(KEY_MANUAL_LON, "-113.4938")?.toDoubleOrNull() ?: -113.4938,
            secondClockLabel = prefs.getString(KEY_SECOND_LABEL, "EDMONTON") ?: "EDMONTON",
            secondClockTimezoneId = prefs.getString(KEY_SECOND_TZ, "America/Edmonton") ?: "America/Edmonton",
            useFahrenheit = prefs.getBoolean(KEY_USE_F, false)
        )
    }

    fun saveSettings(s: ClockSettings) {
        prefs.edit()
            .putBoolean(KEY_AUTO_LOCATION, s.useAutoLocation)
            .putString(KEY_MANUAL_CITY, s.manualCityName)
            .putString(KEY_MANUAL_LAT, s.manualLat.toString())
            .putString(KEY_MANUAL_LON, s.manualLon.toString())
            .putString(KEY_SECOND_LABEL, s.secondClockLabel)
            .putString(KEY_SECOND_TZ, s.secondClockTimezoneId)
            .putBoolean(KEY_USE_F, s.useFahrenheit)
            .apply()
    }

    fun loadCachedWeather(): WeatherSnapshot? {
        val raw = prefs.getString(KEY_WEATHER_CACHE, null) ?: return null
        return WeatherSnapshot.fromJson(raw)
    }

    fun saveCachedWeather(snapshot: WeatherSnapshot) {
        prefs.edit().putString(KEY_WEATHER_CACHE, snapshot.toJson()).apply()
    }

    companion object {
        private const val PREFS_NAME = "telemetry_clock_prefs"
        private const val KEY_AUTO_LOCATION = "use_auto_location"
        private const val KEY_MANUAL_CITY = "manual_city"
        private const val KEY_MANUAL_LAT = "manual_lat"
        private const val KEY_MANUAL_LON = "manual_lon"
        private const val KEY_SECOND_LABEL = "second_clock_label"
        private const val KEY_SECOND_TZ = "second_clock_tz"
        private const val KEY_USE_F = "use_fahrenheit"
        private const val KEY_WEATHER_CACHE = "weather_cache_json"
    }
}
