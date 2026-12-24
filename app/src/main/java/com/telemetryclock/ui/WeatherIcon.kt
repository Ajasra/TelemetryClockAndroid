package com.telemetryclock.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Crisp monochrome vector weather icons rendered on Compose Canvas
 * (zero emoji colors, zero external icon packs, matches telemetry aesthetic).
 */
@Composable
fun WeatherIcon(
    weatherCode: Int,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = ClockColors.InkBright
) {
    Canvas(modifier = modifier.size(size)) {
        val strokeW = (this.size.minDimension * 0.085f).coerceAtLeast(1.4f)
        when (weatherCode) {
            0, 1 -> drawSun(tint, strokeW)
            2 -> drawPartlyCloudy(tint, strokeW)
            3 -> drawCloud(tint, strokeW, offsetY = this.size.height * 0.06f)
            45, 48 -> drawFog(tint, strokeW)
            51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> drawRain(tint, strokeW)
            71, 73, 75, 77, 85, 86 -> drawSnow(tint, strokeW)
            95, 96, 99 -> drawStorm(tint, strokeW)
            else -> drawCloud(tint, strokeW, offsetY = this.size.height * 0.06f)
        }
    }
}

private fun DrawScope.drawSun(color: Color, strokeW: Float) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.22f
    val rIn = size.minDimension * 0.34f
    val rOut = size.minDimension * 0.45f
    drawCircle(color = color, radius = r, center = Offset(cx, cy), style = Stroke(strokeW))
    for (i in 0 until 8) {
        val angle = Math.toRadians(i * 45.0)
        val sx = cx + (rIn * cos(angle)).toFloat()
        val sy = cy + (rIn * sin(angle)).toFloat()
        val ex = cx + (rOut * cos(angle)).toFloat()
        val ey = cy + (rOut * sin(angle)).toFloat()
        drawLine(color, Offset(sx, sy), Offset(ex, ey), strokeW, StrokeCap.Round)
    }
}

private fun DrawScope.drawCloud(color: Color, strokeW: Float, offsetY: Float = 0f, scale: Float = 1f) {
    val w = size.width * scale
    val h = size.height * scale
    val ox = (size.width - w) / 2f
    val oy = offsetY
    val baseY = oy + h * 0.68f
    val path = Path().apply {
        moveTo(ox + w * 0.22f, baseY)
        lineTo(ox + w * 0.78f, baseY)
        cubicTo(
            ox + w * 0.94f, baseY,
            ox + w * 0.94f, oy + h * 0.42f,
            ox + w * 0.72f, oy + h * 0.42f
        )
        cubicTo(
            ox + w * 0.68f, oy + h * 0.18f,
            ox + w * 0.36f, oy + h * 0.18f,
            ox + w * 0.32f, oy + h * 0.38f
        )
        cubicTo(
            ox + w * 0.10f, oy + h * 0.38f,
            ox + w * 0.08f, baseY,
            ox + w * 0.22f, baseY
        )
        close()
    }
    drawPath(path, color = color, style = Stroke(strokeW, cap = StrokeCap.Round))
}

private fun DrawScope.drawPartlyCloudy(color: Color, strokeW: Float) {
    // Small sun peeking at top-right
    val sx = size.width * 0.66f
    val sy = size.height * 0.28f
    val sr = size.minDimension * 0.14f
    drawCircle(color = color.copy(alpha = 0.85f), radius = sr, center = Offset(sx, sy), style = Stroke(strokeW * 0.9f))
    drawCloud(color = color, strokeW = strokeW, offsetY = size.height * 0.14f, scale = 0.88f)
}

private fun DrawScope.drawFog(color: Color, strokeW: Float) {
    val ys = listOf(0.32f, 0.50f, 0.68f)
    val xs = listOf(0.14f to 0.86f, 0.22f to 0.78f, 0.12f to 0.88f)
    ys.forEachIndexed { idx, y ->
        drawLine(
            color = color,
            start = Offset(size.width * xs[idx].first, size.height * y),
            end = Offset(size.width * xs[idx].second, size.height * y),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawRain(color: Color, strokeW: Float) {
    drawCloud(color = color, strokeW = strokeW, offsetY = -size.height * 0.06f, scale = 0.92f)
    val startY = size.height * 0.70f
    val endY = size.height * 0.88f
    listOf(0.32f, 0.52f, 0.72f).forEach { xf ->
        val x = size.width * xf
        drawLine(color, Offset(x, startY), Offset(x - size.width * 0.07f, endY), strokeW * 0.9f, StrokeCap.Round)
    }
}

private fun DrawScope.drawSnow(color: Color, strokeW: Float) {
    drawCloud(color = color, strokeW = strokeW, offsetY = -size.height * 0.06f, scale = 0.92f)
    val dotR = (size.minDimension * 0.055f).coerceAtLeast(1.4f)
    listOf(0.30f to 0.78f, 0.50f to 0.84f, 0.70f to 0.78f).forEach { (xf, yf) ->
        drawCircle(color = color, radius = dotR, center = Offset(size.width * xf, size.height * yf))
    }
    // Tiny top center flake cap for instant distinction vs rain
    drawRect(
        color = color.copy(alpha = 0.0f),
        topLeft = Offset.Zero,
        size = Size(1f, 1f)
    )
}

private fun DrawScope.drawStorm(color: Color, strokeW: Float) {
    drawCloud(color = color, strokeW = strokeW, offsetY = -size.height * 0.08f, scale = 0.90f)
    val bolt = Path().apply {
        moveTo(size.width * 0.55f, size.height * 0.58f)
        lineTo(size.width * 0.42f, size.height * 0.75f)
        lineTo(size.width * 0.53f, size.height * 0.75f)
        lineTo(size.width * 0.45f, size.height * 0.94f)
    }
    drawPath(bolt, color = color, style = Stroke(strokeW, cap = StrokeCap.Round))
}
