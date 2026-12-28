package com.telemetryclock.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.telemetryclock.data.ClockSettings
import com.telemetryclock.data.DailyForecastPoint
import com.telemetryclock.data.HourlyForecastPoint
import com.telemetryclock.data.WeatherSnapshot
import com.telemetryclock.data.WmoWeatherCode
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun WeatherScreen(
    snapshot: WeatherSnapshot?,
    settings: ClockSettings,
    isLoading: Boolean,
    errorText: String?,
    onRefresh: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ClockColors.BgVoid)
            .padding(horizontal = 16.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "● WEATHER // OPEN-METEO",
                    color = ClockColors.InkMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    letterSpacing = 1.4.sp
                )
                Text(
                    text = if (isLoading) "SYNCING..." else "REFRESH",
                    color = if (isLoading) ClockColors.InkHairline else ClockColors.InkPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable(enabled = !isLoading, onClick = onRefresh)
                        .padding(vertical = 4.dp)
                )
            }
            snapshot?.let {
                val updated = LocalDateTime.ofInstant(Instant.ofEpochMilli(it.fetchedAtMs), ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("HH:mm"))
                Text(
                    text = "${it.cityName.uppercase()}  •  UPDATED $updated",
                    color = ClockColors.InkHairline,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
                )
            } ?: Spacer(modifier = Modifier.height(12.dp))
        }

        errorText?.let { err ->
            item {
                Text(
                    text = "! $err",
                    color = ClockColors.InkSecondary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
        }

        if (snapshot == null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isLoading) "FETCHING FORECAST..." else "NO WEATHER DATA",
                        color = ClockColors.InkPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap REFRESH or configure a city in SETTINGS.",
                        color = ClockColors.InkHairline,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }
            }
            return@LazyColumn
        }

        // Hero current weather
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = WmoWeatherCode.formatTemp(snapshot.tempC, settings.useFahrenheit),
                    color = ClockColors.InkPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Bold
                )
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WeatherIcon(weatherCode = snapshot.weatherCode, size = 22.dp, tint = ClockColors.InkPrimary)
                        Text(
                            text = WmoWeatherCode.label(snapshot.weatherCode),
                            color = ClockColors.InkBright,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "FEELS ${WmoWeatherCode.formatTemp(snapshot.feelsLikeC, settings.useFahrenheit)}",
                        color = ClockColors.InkHairline,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }
            }

            HorizontalDivider(color = ClockColors.BorderSubtle, thickness = 0.5.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricCol("WIND", "${snapshot.windKmh.toInt()} km/h")
                MetricCol("HUMIDITY", "${snapshot.humidityPct}%")
                MetricCol("SUNRISE", snapshot.sunrise)
                MetricCol("SUNSET", snapshot.sunset)
            }

            HorizontalDivider(color = ClockColors.BorderSubtle, thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Interactive 24h temperature + rain chart
        if (snapshot.hourly.isNotEmpty()) {
            item {
                HourlyTempChart(
                    points = snapshot.hourly,
                    useFahrenheit = settings.useFahrenheit,
                    modifier = Modifier.padding(bottom = 18.dp)
                )
            }
        }

        // 7-day forecast
        item {
            Text(
                text = "7-DAY FORECAST",
                color = ClockColors.InkMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                letterSpacing = 1.2.sp,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            HorizontalDivider(color = ClockColors.BorderSubtle, thickness = 0.5.dp)
        }

        val weekMin = snapshot.daily.minOfOrNull { it.tempMinC } ?: 0.0
        val weekMax = snapshot.daily.maxOfOrNull { it.tempMaxC } ?: 1.0

        items(snapshot.daily, key = { it.dateIso }) { day ->
            DailyRow(
                day = day,
                weekMinC = weekMin,
                weekMaxC = weekMax,
                useFahrenheit = settings.useFahrenheit
            )
            HorizontalDivider(color = ClockColors.BorderSubtle, thickness = 0.5.dp)
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun MetricCol(label: String, value: String) {
    Column {
        Text(
            text = label,
            color = ClockColors.InkHairline,
            fontFamily = FontFamily.Monospace,
            fontSize = 8.sp,
            letterSpacing = 1.sp
        )
        Text(
            text = value,
            color = ClockColors.InkPrimary,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun HourlyTempChart(
    points: List<HourlyForecastPoint>,
    useFahrenheit: Boolean,
    modifier: Modifier = Modifier
) {
    var selectedIdx by remember(points) { mutableStateOf<Int?>(null) }
    val minT = remember(points) { points.minOf { it.tempC } }
    val maxT = remember(points) { points.maxOf { it.tempC } }
    val span = (maxT - minT).coerceAtLeast(1.0)

    val inspected = selectedIdx?.let { points.getOrNull(it) }
    val readout = if (inspected != null) {
        "CURSOR [ ${inspected.timeLabel} ]  ${WmoWeatherCode.formatTemp(inspected.tempC, useFahrenheit)}  •  ${WmoWeatherCode.label(inspected.weatherCode)}  •  RAIN ${inspected.precipProb}%"
    } else {
        "MIN ${WmoWeatherCode.formatTemp(minT, useFahrenheit)}  •  MAX ${WmoWeatherCode.formatTemp(maxT, useFahrenheit)}  •  SLIDE TO INSPECT"
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "NEXT 24 HOURS // TEMP & PRECIP",
            color = ClockColors.InkMuted,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            letterSpacing = 1.2.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            text = readout,
            color = if (inspected != null) ClockColors.InkPrimary else ClockColors.InkSecondary,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .background(ClockColors.BgSubtle)
                .border(0.5.dp, ClockColors.BorderSubtle)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val idx = ((offset.x / size.width) * points.size).toInt().coerceIn(0, points.lastIndex)
                        selectedIdx = if (selectedIdx == idx) null else idx
                    }
                }
                .pointerInput(points) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val idx = ((change.position.x / size.width) * points.size).toInt().coerceIn(0, points.lastIndex)
                        selectedIdx = idx
                    }
                }
                .padding(horizontal = 6.dp, vertical = 10.dp)
        ) {
            val count = points.size
            if (count < 2) return@Canvas
            val stepX = size.width / (count - 1).coerceAtLeast(1)
            val usableH = size.height - 6.dp.toPx()

            // Precip probability bars along bottom
            points.forEachIndexed { i, p ->
                if (p.precipProb > 0) {
                    val h = (p.precipProb / 100f) * usableH * 0.45f
                    drawRect(
                        color = ClockColors.InkPrimary.copy(alpha = 0.16f),
                        topLeft = Offset(i * stepX - 2f, size.height - h),
                        size = Size(4f, h)
                    )
                }
            }

            // Temperature curve
            val path = Path()
            points.forEachIndexed { i, p ->
                val x = i * stepX
                val y = size.height - ((p.tempC - minT) / span).toFloat() * usableH - 3.dp.toPx()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path,
                color = ClockColors.InkPrimary,
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            )

            // Dashed midline
            drawLine(
                color = ClockColors.BorderSubtle,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 0.7.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
            )

            // Scrub crosshair
            selectedIdx?.let { i ->
                val cx = i * stepX
                val cy = size.height - ((points[i].tempC - minT) / span).toFloat() * usableH - 3.dp.toPx()
                drawLine(
                    color = ClockColors.InkPrimary.copy(alpha = 0.7f),
                    start = Offset(cx, 0f),
                    end = Offset(cx, size.height),
                    strokeWidth = 0.9.dp.toPx()
                )
                drawCircle(color = ClockColors.InkPrimary, radius = 3.dp.toPx(), center = Offset(cx, cy))
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(points.first().timeLabel, color = ClockColors.InkHairline, fontFamily = FontFamily.Monospace, fontSize = 8.sp)
            Text(points[points.size / 2].timeLabel, color = ClockColors.InkHairline, fontFamily = FontFamily.Monospace, fontSize = 8.sp)
            Text(points.last().timeLabel, color = ClockColors.InkHairline, fontFamily = FontFamily.Monospace, fontSize = 8.sp)
        }
    }
}

@Composable
private fun DailyRow(
    day: DailyForecastPoint,
    weekMinC: Double,
    weekMaxC: Double,
    useFahrenheit: Boolean
) {
    val span = (weekMaxC - weekMinC).coerceAtLeast(1.0)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val dateShort = if (day.dateIso.length >= 10) day.dateIso.substring(5, 10) else day.dateIso
        Column(modifier = Modifier.width(44.dp).padding(end = 8.dp)) {
            Text(
                text = day.dayShort,
                color = ClockColors.InkPrimary,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 13.sp
            )
            Text(
                text = dateShort,
                color = ClockColors.InkHairline,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                lineHeight = 10.sp
            )
        }
        WeatherIcon(
            weatherCode = day.weatherCode,
            size = 20.dp,
            tint = ClockColors.InkBright,
            modifier = Modifier.padding(end = 8.dp)
        )
        Column(modifier = Modifier.padding(end = 8.dp)) {
            Text(
                text = WmoWeatherCode.shortLabel(day.weatherCode),
                color = ClockColors.InkSecondary,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${day.precipProb}%",
                color = ClockColors.InkHairline,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp
            )
        }
        Text(
            text = WmoWeatherCode.formatTemp(day.tempMinC, useFahrenheit),
            color = ClockColors.InkSecondary,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .padding(horizontal = 8.dp)
        ) {
            drawLine(
                color = ClockColors.BorderSubtle,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 2.dp.toPx()
            )
            val startFrac = ((day.tempMinC - weekMinC) / span).toFloat().coerceIn(0f, 1f)
            val endFrac = ((day.tempMaxC - weekMinC) / span).toFloat().coerceIn(startFrac, 1f)
            drawLine(
                color = ClockColors.InkPrimary,
                start = Offset(startFrac * size.width, size.height / 2f),
                end = Offset(endFrac * size.width, size.height / 2f),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Square
            )
        }
        Text(
            text = WmoWeatherCode.formatTemp(day.tempMaxC, useFahrenheit),
            color = ClockColors.InkPrimary,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
