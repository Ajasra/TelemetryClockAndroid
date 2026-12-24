package com.telemetryclock.data

import org.json.JSONArray
import org.json.JSONObject

data class CityOption(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String
)

data class HourlyForecastPoint(
    val timeLabel: String,   // "14:00"
    val tempC: Double,
    val precipProb: Int,
    val weatherCode: Int
)

data class DailyForecastPoint(
    val dateIso: String,     // "2026-12-23"
    val dayShort: String,    // "WED"
    val tempMaxC: Double,
    val tempMinC: Double,
    val precipProb: Int,
    val weatherCode: Int
)

data class WeatherSnapshot(
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val tempC: Double,
    val feelsLikeC: Double,
    val humidityPct: Int,
    val windKmh: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val sunrise: String,
    val sunset: String,
    val fetchedAtMs: Long,
    val hourly: List<HourlyForecastPoint>,
    val daily: List<DailyForecastPoint>
) {
    fun toJson(): String {
        val obj = JSONObject().apply {
            put("cityName", cityName)
            put("latitude", latitude)
            put("longitude", longitude)
            put("tempC", tempC)
            put("feelsLikeC", feelsLikeC)
            put("humidityPct", humidityPct)
            put("windKmh", windKmh)
            put("weatherCode", weatherCode)
            put("isDay", isDay)
            put("sunrise", sunrise)
            put("sunset", sunset)
            put("fetchedAtMs", fetchedAtMs)
            put("hourly", JSONArray().apply {
                hourly.forEach { h ->
                    put(JSONObject().apply {
                        put("t", h.timeLabel)
                        put("c", h.tempC)
                        put("p", h.precipProb)
                        put("w", h.weatherCode)
                    })
                }
            })
            put("daily", JSONArray().apply {
                daily.forEach { d ->
                    put(JSONObject().apply {
                        put("date", d.dateIso)
                        put("day", d.dayShort)
                        put("max", d.tempMaxC)
                        put("min", d.tempMinC)
                        put("p", d.precipProb)
                        put("w", d.weatherCode)
                    })
                }
            })
        }
        return obj.toString()
    }

    companion object {
        fun fromJson(raw: String): WeatherSnapshot? = runCatching {
            val obj = JSONObject(raw)
            val hourlyArr = obj.optJSONArray("hourly") ?: JSONArray()
            val hourly = (0 until hourlyArr.length()).map { i ->
                val h = hourlyArr.getJSONObject(i)
                HourlyForecastPoint(
                    timeLabel = h.getString("t"),
                    tempC = h.getDouble("c"),
                    precipProb = h.getInt("p"),
                    weatherCode = h.getInt("w")
                )
            }
            val dailyArr = obj.optJSONArray("daily") ?: JSONArray()
            val daily = (0 until dailyArr.length()).map { i ->
                val d = dailyArr.getJSONObject(i)
                DailyForecastPoint(
                    dateIso = d.getString("date"),
                    dayShort = d.getString("day"),
                    tempMaxC = d.getDouble("max"),
                    tempMinC = d.getDouble("min"),
                    precipProb = d.getInt("p"),
                    weatherCode = d.getInt("w")
                )
            }
            WeatherSnapshot(
                cityName = obj.getString("cityName"),
                latitude = obj.getDouble("latitude"),
                longitude = obj.getDouble("longitude"),
                tempC = obj.getDouble("tempC"),
                feelsLikeC = obj.getDouble("feelsLikeC"),
                humidityPct = obj.getInt("humidityPct"),
                windKmh = obj.getDouble("windKmh"),
                weatherCode = obj.getInt("weatherCode"),
                isDay = obj.optBoolean("isDay", true),
                sunrise = obj.optString("sunrise", "--:--"),
                sunset = obj.optString("sunset", "--:--"),
                fetchedAtMs = obj.optLong("fetchedAtMs", 0L),
                hourly = hourly,
                daily = daily
            )
        }.getOrNull()
    }
}

object WmoWeatherCode {
    fun label(code: Int): String = when (code) {
        0 -> "CLEAR"
        1 -> "MOSTLY CLEAR"
        2 -> "PARTLY CLOUDY"
        3 -> "OVERCAST"
        45, 48 -> "FOG"
        51, 53, 55, 56, 57 -> "DRIZZLE"
        61, 63, 65, 66, 67 -> "RAIN"
        71, 73, 75, 77 -> "SNOW"
        80, 81, 82 -> "SHOWERS"
        85, 86 -> "SNOW SHOWERS"
        95, 96, 99 -> "STORM"
        else -> "UNKNOWN"
    }

    fun shortLabel(code: Int): String = when (code) {
        0 -> "CLEAR"
        1 -> "FAIR"
        2 -> "P.CLOUD"
        3 -> "CLOUD"
        45, 48 -> "FOG"
        51, 53, 55, 56, 57 -> "DRIZZLE"
        61, 63, 65, 66, 67 -> "RAIN"
        71, 73, 75, 77 -> "SNOW"
        80, 81, 82 -> "SHOWER"
        85, 86 -> "SNOW"
        95, 96, 99 -> "STORM"
        else -> "--"
    }

    fun shortGlyph(code: Int): String = when (code) {
        0, 1 -> "○"
        2, 3 -> "≈"
        45, 48 -> "≡"
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> "⋮"
        71, 73, 75, 77, 85, 86 -> "*"
        95, 96, 99 -> "ϟ"
        else -> "·"
    }

    fun formatTemp(tempC: Double, useFahrenheit: Boolean): String {
        val value = if (useFahrenheit) tempC * 9.0 / 5.0 + 32.0 else tempC
        val unit = if (useFahrenheit) "°F" else "°C"
        return "${kotlin.math.round(value).toInt()}$unit"
    }
}
