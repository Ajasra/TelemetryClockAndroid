package com.telemetryclock.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.telemetryclock.data.CityOption
import com.telemetryclock.data.ClockSettings

private data class TimezonePreset(
    val label: String,
    val timezoneId: String,
    val lat: Double,
    val lon: Double
)

private val TIMEZONE_PRESETS = listOf(
    TimezonePreset("EDMONTON", "America/Edmonton", 53.5461, -113.4938),
    TimezonePreset("TORONTO", "America/Toronto", 43.6532, -79.3832),
    TimezonePreset("VANCOUVER", "America/Vancouver", 49.2827, -123.1207),
    TimezonePreset("LONDON", "Europe/London", 51.5072, -0.1276),
    TimezonePreset("MOSCOW", "Europe/Moscow", 55.7558, 37.6173),
    TimezonePreset("SHANGHAI", "Asia/Shanghai", 31.2304, 121.4737),
    TimezonePreset("TOKYO", "Asia/Tokyo", 35.6762, 139.6503),
    TimezonePreset("UTC", "UTC", 51.4779, -0.0015)
)

@Composable
fun SettingsScreen(
    settings: ClockSettings,
    hasLocationPermission: Boolean,
    searchResults: List<CityOption>,
    onToggleAutoLocation: (Boolean) -> Unit,
    onRequestLocationPermission: () -> Unit,
    onToggleUnits: () -> Unit,
    onSearchCity: (String) -> Unit,
    onSelectWeatherCity: (CityOption) -> Unit,
    onSelectSecondClock: (label: String, tzId: String, lat: Double?, lon: Double?) -> Unit
) {
    var cityQuery by remember { mutableStateOf("") }
    var secondCityQuery by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClockColors.BgVoid)
            .padding(horizontal = 16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "SETTINGS",
                color = ClockColors.InkMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                letterSpacing = 1.6.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            HorizontalDivider(color = ClockColors.BorderSubtle, thickness = 0.5.dp)
        }

        // General
        item {
            SectionLabel("WEATHER LOCATION")
            SettingRow(
                title = "AUTO LOCATION (NETWORK)",
                status = if (settings.useAutoLocation && hasLocationPermission) "ON" else if (settings.useAutoLocation) "GRANT" else "OFF"
            ) {
                if (!hasLocationPermission) {
                    onRequestLocationPermission()
                } else {
                    onToggleAutoLocation(!settings.useAutoLocation)
                }
            }
            HorizontalDivider(color = ClockColors.BorderSubtle, thickness = 0.5.dp)
            SettingRow(
                title = "UNITS",
                status = if (settings.useFahrenheit) "°F" else "°C",
                onClick = onToggleUnits
            )
            HorizontalDivider(color = ClockColors.BorderSubtle, thickness = 0.5.dp)
            Text(
                text = "MANUAL / FALLBACK: ${settings.manualCityName.uppercase()}",
                color = ClockColors.InkHairline,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)
            )
            SearchBar(
                value = cityQuery,
                placeholder = "Search weather city...",
                onValueChange = { cityQuery = it },
                onSubmit = { onSearchCity(cityQuery) }
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        items(searchResults, key = { "${it.name}_${it.latitude}_${it.longitude}" }) { city ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectWeatherCity(city) }
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${city.name}${if (city.region.isNotBlank()) ", ${city.region}" else ""}",
                    color = ClockColors.InkPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
                Text(
                    text = "USE",
                    color = ClockColors.InkSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            HorizontalDivider(color = ClockColors.BorderSubtle, thickness = 0.5.dp)
        }

        // Second clock timezone
        item {
            Spacer(modifier = Modifier.height(10.dp))
            SectionLabel("SECOND CLOCK (WIDGET)")
            Text(
                text = "ACTIVE: ${settings.secondClockLabel} (${settings.secondClockTimezoneId})",
                color = ClockColors.InkSecondary,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TIMEZONE_PRESETS.take(4).forEach { preset ->
                    val active = settings.secondClockTimezoneId == preset.timezoneId
                    Text(
                        text = preset.label,
                        color = if (active) ClockColors.InkPrimary else ClockColors.InkHairline,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier
                            .clickable { onSelectSecondClock(preset.label, preset.timezoneId, preset.lat, preset.lon) }
                            .padding(vertical = 6.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TIMEZONE_PRESETS.drop(4).forEach { preset ->
                    val active = settings.secondClockTimezoneId == preset.timezoneId
                    Text(
                        text = preset.label,
                        color = if (active) ClockColors.InkPrimary else ClockColors.InkHairline,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier
                            .clickable { onSelectSecondClock(preset.label, preset.timezoneId, preset.lat, preset.lon) }
                            .padding(vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            SearchBar(
                value = secondCityQuery,
                placeholder = "Custom IANA zone (e.g. America/Edmonton)",
                onValueChange = { secondCityQuery = it },
                onSubmit = {
                    val tz = secondCityQuery.trim()
                    if (tz.isNotEmpty()) {
                        val label = tz.substringAfterLast('/').replace('_', ' ').uppercase()
                        onSelectSecondClock(label, tz, null, null)
                        secondCityQuery = ""
                    }
                }
            )
            Text(
                text = "SOURCE: OPEN-METEO  •  NO API KEY  •  NO ADS",
                color = ClockColors.InkHairline,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                modifier = Modifier.padding(top = 20.dp, bottom = 24.dp)
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = ClockColors.InkHairline,
        fontFamily = FontFamily.Monospace,
        fontSize = 8.sp,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
    )
}

@Composable
private fun SettingRow(title: String, status: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = ClockColors.InkPrimary,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )
        Text(
            text = status,
            color = ClockColors.InkSecondary,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SearchBar(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(0.75.dp, ClockColors.BorderSubtle)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            cursorBrush = SolidColor(ClockColors.InkPrimary),
            textStyle = TextStyle(
                color = ClockColors.InkPrimary,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            ),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = ClockColors.InkHairline,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }
                inner()
            }
        )
        Text(
            text = "SET",
            color = ClockColors.InkPrimary,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clickable(onClick = onSubmit)
                .padding(start = 10.dp)
        )
    }
}
