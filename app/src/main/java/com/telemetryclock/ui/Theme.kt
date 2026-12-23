package com.telemetryclock.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object ClockColors {
    val BgVoid = Color(0xFF000000)
    val BgSubtle = Color(0xFF08090B)
    val SurfaceNode = Color(0xFF0D0F12)
    val InkPrimary = Color(0xFFFFFFFF)
    val InkBright = Color(0xFFE4E7EC)
    val InkSecondary = Color(0xFF9AA2B1)
    val InkMuted = Color(0xFF8A909E)
    val InkHairline = Color(0xFF717684)
    val BorderSubtle = Color.White.copy(alpha = 0.15f)
    val BorderStandard = Color.White.copy(alpha = 0.25f)
    val BorderBracket = Color.White.copy(alpha = 0.42f)
}

private val DarkScheme = darkColorScheme(
    primary = ClockColors.InkPrimary,
    onPrimary = ClockColors.BgVoid,
    background = ClockColors.BgVoid,
    onBackground = ClockColors.InkPrimary,
    surface = ClockColors.SurfaceNode,
    onSurface = ClockColors.InkPrimary
)

@Composable
fun TelemetryClockTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkScheme, content = content)
}
