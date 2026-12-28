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
    val secondCityLat: Double = 53.5461,
    val secondCityLon: Double = -113.4938,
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
            secondCityLat = prefs.getString(KEY_SECOND_LAT, "53.5461")?.toDoubleOrNull() ?: 53.5461,
            secondCityLon = prefs.getString(KEY_SECOND_LON, "-113.4938")?.toDoubleOrNull() ?: -113.4938,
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
            .putString(KEY_SECOND_LAT, s.secondCityLat.toString())
            .putString(KEY_SECOND_LON, s.secondCityLon.toString())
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

    fun loadCachedSecondWeather(): WeatherSnapshot? {
        val raw = prefs.getString(KEY_SECOND_WEATHER_CACHE, null) ?: return null
        return WeatherSnapshot.fromJson(raw)
    }

    fun saveCachedSecondWeather(snapshot: WeatherSnapshot) {
        prefs.edit().putString(KEY_SECOND_WEATHER_CACHE, snapshot.toJson()).apply()
    }

    fun saveLastAutoLocation(lat: Double, lon: Double, cityName: String) {
        prefs.edit()
            .putString(KEY_LAST_AUTO_LAT, lat.toString())
            .putString(KEY_LAST_AUTO_LON, lon.toString())
            .putString(KEY_LAST_AUTO_CITY, cityName)
            .apply()
    }

    fun loadLastAutoLocation(): Triple<Double, Double, String>? {
        val lat = prefs.getString(KEY_LAST_AUTO_LAT, null)?.toDoubleOrNull() ?: return null
        val lon = prefs.getString(KEY_LAST_AUTO_LON, null)?.toDoubleOrNull() ?: return null
        val city = prefs.getString(KEY_LAST_AUTO_CITY, null)?.takeIf { it.isNotBlank() } ?: return null
        return Triple(lat, lon, city)
    }

    companion object {
        private const val PREFS_NAME = "telemetry_clock_prefs"
        private const val KEY_AUTO_LOCATION = "use_auto_location"
        private const val KEY_MANUAL_CITY = "manual_city"
        private const val KEY_MANUAL_LAT = "manual_lat"
        private const val KEY_MANUAL_LON = "manual_lon"
        private const val KEY_SECOND_LABEL = "second_clock_label"
        private const val KEY_SECOND_TZ = "second_clock_tz"
        private const val KEY_SECOND_LAT = "second_city_lat"
        private const val KEY_SECOND_LON = "second_city_lon"
        private const val KEY_USE_F = "use_fahrenheit"
        private const val KEY_WEATHER_CACHE = "weather_cache_json"
        private const val KEY_SECOND_WEATHER_CACHE = "second_weather_cache_json"
        private const val KEY_LAST_AUTO_LAT = "last_auto_lat"
        private const val KEY_LAST_AUTO_LON = "last_auto_lon"
        private const val KEY_LAST_AUTO_CITY = "last_auto_city"
    }
}
