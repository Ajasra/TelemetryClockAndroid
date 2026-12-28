package com.telemetryclock

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.telemetryclock.data.CityOption
import com.telemetryclock.data.ClockPreferences
import com.telemetryclock.data.OpenMeteoClient
import com.telemetryclock.data.WeatherSyncWorker
import com.telemetryclock.ui.ClockColors
import com.telemetryclock.ui.SettingsScreen
import com.telemetryclock.ui.TelemetryClockTheme
import com.telemetryclock.ui.WeatherScreen
import com.telemetryclock.widget.ClockWeatherWidgetProvider
import kotlinx.coroutines.launch

private enum class ClockTab(val label: String) {
    WEATHER("WEATHER"),
    SETTINGS("SETTINGS")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TelemetryClockTheme {
                TelemetryClockRoot()
            }
        }
    }
}

@Composable
private fun TelemetryClockRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { ClockPreferences(context) }
    val client = remember { OpenMeteoClient(context) }

    var activeTab by remember { mutableStateOf(ClockTab.WEATHER) }
    var settings by remember { mutableStateOf(prefs.loadSettings()) }
    var snapshot by remember { mutableStateOf(prefs.loadCachedWeather()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var searchResults by remember { mutableStateOf<List<CityOption>>(emptyList()) }
    var hasLocationPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    fun refreshWeather() {
        if (isLoading) return
        scope.launch {
            isLoading = true
            errorText = null
            val (lat, lon, city) = WeatherSyncWorker.resolveTargetLocation(settings, client, prefs)
            client.fetchWeather(lat, lon, city).fold(
                onSuccess = { fresh ->
                    prefs.saveCachedWeather(fresh)
                    snapshot = fresh
                },
                onFailure = { err ->
                    errorText = err.message ?: "WEATHER FETCH FAILED"
                }
            )
            client.fetchWeather(settings.secondCityLat, settings.secondCityLon, settings.secondClockLabel)
                .onSuccess { freshSecond ->
                    prefs.saveCachedSecondWeather(freshSecond)
                }
            ClockWeatherWidgetProvider.updateAll(context)
            isLoading = false
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocationPerm = granted
        if (granted) {
            settings = settings.copy(useAutoLocation = true)
            prefs.saveSettings(settings)
            refreshWeather()
        }
    }

    LaunchedEffect(Unit) {
        if (snapshot == null || System.currentTimeMillis() - (snapshot?.fetchedAtMs ?: 0L) > 20 * 60_000L) {
            refreshWeather()
        }
    }

    BackHandler(enabled = activeTab != ClockTab.WEATHER) {
        activeTab = ClockTab.WEATHER
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ClockColors.BgVoid)
            .safeDrawingPadding()
    ) {
        Box(modifier = Modifier.weight(1f)) {
            when (activeTab) {
                ClockTab.WEATHER -> WeatherScreen(
                    snapshot = snapshot,
                    settings = settings,
                    isLoading = isLoading,
                    errorText = errorText,
                    onRefresh = { refreshWeather() }
                )

                ClockTab.SETTINGS -> SettingsScreen(
                    settings = settings,
                    hasLocationPermission = hasLocationPerm,
                    searchResults = searchResults,
                    onToggleAutoLocation = { enabled ->
                        settings = settings.copy(useAutoLocation = enabled)
                        prefs.saveSettings(settings)
                        refreshWeather()
                    },
                    onRequestLocationPermission = {
                        locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    },
                    onToggleUnits = {
                        settings = settings.copy(useFahrenheit = !settings.useFahrenheit)
                        prefs.saveSettings(settings)
                        ClockWeatherWidgetProvider.updateAll(context)
                    },
                    onSearchCity = { query ->
                        scope.launch {
                            searchResults = client.searchCities(query)
                        }
                    },
                    onSelectWeatherCity = { city ->
                        settings = settings.copy(
                            useAutoLocation = false,
                            manualCityName = city.name,
                            manualLat = city.latitude,
                            manualLon = city.longitude
                        )
                        prefs.saveSettings(settings)
                        searchResults = emptyList()
                        refreshWeather()
                    },
                    onSelectSecondClock = { label, tzId, lat, lon ->
                        scope.launch {
                            val resolved = if (lat != null && lon != null) {
                                lat to lon
                            } else {
                                val hit = client.searchCities(label).firstOrNull()
                                if (hit != null) hit.latitude to hit.longitude
                                else settings.secondCityLat to settings.secondCityLon
                            }
                            settings = settings.copy(
                                secondClockLabel = label,
                                secondClockTimezoneId = tzId,
                                secondCityLat = resolved.first,
                                secondCityLon = resolved.second
                            )
                            prefs.saveSettings(settings)
                            client.fetchWeather(resolved.first, resolved.second, label)
                                .onSuccess { prefs.saveCachedSecondWeather(it) }
                            ClockWeatherWidgetProvider.updateAll(context)
                        }
                    }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(ClockColors.BgVoid)
                .border(0.5.dp, ClockColors.BorderSubtle)
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClockTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Text(
                    text = tab.label,
                    color = if (selected) ClockColors.InkPrimary else ClockColors.InkHairline,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    letterSpacing = 1.4.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { activeTab = tab }
                        .padding(vertical = 2.dp)
                )
            }
        }
    }
}
