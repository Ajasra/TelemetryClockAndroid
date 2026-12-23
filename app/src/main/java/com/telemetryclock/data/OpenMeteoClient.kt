package com.telemetryclock.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Free, no-API-key global weather client powered by Open-Meteo
 * (blends Environment Canada HRDPS/GEM, ECMWF, NOAA, and DWD).
 */
class OpenMeteoClient(private val context: Context) {

    suspend fun searchCities(query: String): List<CityOption> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=en&format=json"
        val body = httpGet(url) ?: return@withContext emptyList()
        runCatching {
            val results = JSONObject(body).optJSONArray("results") ?: return@runCatching emptyList()
            (0 until results.length()).map { i ->
                val item = results.getJSONObject(i)
                val admin = item.optString("admin1", "")
                val country = item.optString("country_code", "")
                val region = listOf(admin, country).filter { it.isNotBlank() }.joinToString(", ")
                CityOption(
                    name = item.getString("name"),
                    region = region,
                    latitude = item.getDouble("latitude"),
                    longitude = item.getDouble("longitude"),
                    timezoneId = item.optString("timezone", "UTC")
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchWeather(
        latitude: Double,
        longitude: Double,
        cityName: String
    ): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val url = buildString {
                append("https://api.open-meteo.com/v1/forecast")
                append("?latitude=").append(latitude)
                append("&longitude=").append(longitude)
                append("&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m")
                append("&hourly=temperature_2m,precipitation_probability,weather_code")
                append("&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset")
                append("&timezone=auto&forecast_days=7")
            }
            val body = httpGet(url) ?: error("Unable to reach Open-Meteo")
            val root = JSONObject(body)
            val current = root.getJSONObject("current")
            val hourlyObj = root.getJSONObject("hourly")
            val dailyObj = root.getJSONObject("daily")

            val currentTimeStr = current.optString("time", "") // e.g. "2026-12-23T08:45"
            val currentHourPrefix = if (currentTimeStr.length >= 13) currentTimeStr.substring(0, 13) else ""

            val hTimes = hourlyObj.getJSONArray("time")
            val hTemps = hourlyObj.getJSONArray("temperature_2m")
            val hPrecip = hourlyObj.getJSONArray("precipitation_probability")
            val hCodes = hourlyObj.getJSONArray("weather_code")

            var startIdx = 0
            if (currentHourPrefix.isNotEmpty()) {
                for (i in 0 until hTimes.length()) {
                    if (hTimes.getString(i).startsWith(currentHourPrefix)) {
                        startIdx = i
                        break
                    }
                }
            }
            val hourly = mutableListOf<HourlyForecastPoint>()
            val endIdx = minOf(hTimes.length(), startIdx + 24)
            for (i in startIdx until endIdx) {
                val iso = hTimes.getString(i)
                val label = if (iso.length >= 16) iso.substring(11, 16) else iso
                hourly.add(
                    HourlyForecastPoint(
                        timeLabel = label,
                        tempC = hTemps.getDouble(i),
                        precipProb = hPrecip.optInt(i, 0),
                        weatherCode = hCodes.optInt(i, 0)
                    )
                )
            }

            val dDates = dailyObj.getJSONArray("time")
            val dMax = dailyObj.getJSONArray("temperature_2m_max")
            val dMin = dailyObj.getJSONArray("temperature_2m_min")
            val dPrecip = dailyObj.getJSONArray("precipitation_probability_max")
            val dCodes = dailyObj.getJSONArray("weather_code")
            val dSunrise = dailyObj.optJSONArray("sunrise")
            val dSunset = dailyObj.optJSONArray("sunset")

            val daily = (0 until dDates.length()).map { i ->
                val dateIso = dDates.getString(i)
                val dayShort = runCatching {
                    LocalDate.parse(dateIso).dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US).uppercase(Locale.US)
                }.getOrDefault("---")
                DailyForecastPoint(
                    dateIso = dateIso,
                    dayShort = dayShort,
                    tempMaxC = dMax.getDouble(i),
                    tempMinC = dMin.getDouble(i),
                    precipProb = dPrecip.optInt(i, 0),
                    weatherCode = dCodes.optInt(i, 0)
                )
            }

            fun extractTime(arrValue: String?): String {
                if (arrValue.isNullOrBlank()) return "--:--"
                return if (arrValue.length >= 16) arrValue.substring(11, 16) else arrValue
            }

            WeatherSnapshot(
                cityName = cityName,
                latitude = latitude,
                longitude = longitude,
                tempC = current.getDouble("temperature_2m"),
                feelsLikeC = current.optDouble("apparent_temperature", current.getDouble("temperature_2m")),
                humidityPct = current.optInt("relative_humidity_2m", 0),
                windKmh = current.optDouble("wind_speed_10m", 0.0),
                weatherCode = current.optInt("weather_code", 0),
                isDay = current.optInt("is_day", 1) == 1,
                sunrise = extractTime(dSunrise?.optString(0)),
                sunset = extractTime(dSunset?.optString(0)),
                fetchedAtMs = System.currentTimeMillis(),
                hourly = hourly,
                daily = daily
            )
        }
    }

    /**
     * Resolves low-battery network/coarse last-known location (no GPS wake lock).
     */
    @SuppressLint("MissingPermission")
    suspend fun getCoarseLocation(): Pair<Double, Double>? = withContext(Dispatchers.IO) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return@withContext null

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        val best: Location = providers.mapNotNull { provider ->
            runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time } ?: return@withContext null

        best.latitude to best.longitude
    }

    @Suppress("DEPRECATION")
    suspend fun reverseGeocodeCity(lat: Double, lon: Double, fallback: String): String = withContext(Dispatchers.IO) {
        runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            val list = geocoder.getFromLocation(lat, lon, 1)
            val addr = list?.firstOrNull()
            addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea ?: fallback
        }.getOrDefault(fallback)
    }

    private fun httpGet(urlString: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 10_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "TelemetryClock-Android/1.0")
            }
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
