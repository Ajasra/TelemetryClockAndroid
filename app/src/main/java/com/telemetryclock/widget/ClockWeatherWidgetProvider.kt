package com.telemetryclock.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.telemetryclock.MainActivity
import com.telemetryclock.R
import com.telemetryclock.data.ClockPreferences
import com.telemetryclock.data.OpenMeteoClient
import com.telemetryclock.data.WeatherSyncWorker
import com.telemetryclock.data.WmoWeatherCode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ClockWeatherWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds, fetchFresh = false)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val mgr = AppWidgetManager.getInstance(context)
                    val ids = mgr.getAppWidgetIds(ComponentName(context, ClockWeatherWidgetProvider::class.java))
                    if (ids.isNotEmpty()) {
                        updateWidgets(context, mgr, ids, fetchFresh = true)
                    }
                } finally {
                    pending.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.telemetryclock.widget.ACTION_REFRESH"

        fun updateAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, ClockWeatherWidgetProvider::class.java))
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                updateWidgets(context, mgr, ids, fetchFresh = false)
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
            fetchFresh: Boolean
        ) {
            val prefs = ClockPreferences(context)
            val settings = prefs.loadSettings()

            var weather = prefs.loadCachedWeather()
            if (fetchFresh || weather == null) {
                val client = OpenMeteoClient(context)
                val (lat, lon, city) = WeatherSyncWorker.resolveTargetLocation(settings, client, prefs)
                client.fetchWeather(lat, lon, city).onSuccess { fresh ->
                    prefs.saveCachedWeather(fresh)
                    weather = fresh
                }
            }

            val tempText = weather?.let {
                WmoWeatherCode.formatTemp(it.tempC, settings.useFahrenheit)
            } ?: "--°"
            val condText = weather?.let {
                "${WmoWeatherCode.shortGlyph(it.weatherCode)} ${WmoWeatherCode.label(it.weatherCode)}  •  ${it.cityName.uppercase()}"
            } ?: "NO WEATHER DATA"
            val metaText = weather?.let {
                val feels = WmoWeatherCode.formatTemp(it.feelsLikeC, settings.useFahrenheit)
                "FEELS $feels  •  WIND ${it.windKmh.toInt()} km/h  •  HUM ${it.humidityPct}%"
            } ?: "OPEN APP OR TAP ↻"

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val launchPending = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val refreshIntent = Intent(context, ClockWeatherWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                1,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (id in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_clock_weather).apply {
                    setTextViewText(R.id.widget_second_label, settings.secondClockLabel.uppercase())
                    setString(R.id.widget_clock_second, "setTimeZone", settings.secondClockTimezoneId)
                    setString(R.id.widget_date_second, "setTimeZone", settings.secondClockTimezoneId)
                    setTextViewText(R.id.widget_weather_temp, tempText)
                    setTextViewText(R.id.widget_weather_condition, condText)
                    setTextViewText(R.id.widget_weather_meta, metaText)
                    setOnClickPendingIntent(R.id.widget_root, launchPending)
                    setOnClickPendingIntent(R.id.widget_refresh, refreshPending)
                }
                appWidgetManager.updateAppWidget(id, views)
            }
        }
    }
}
