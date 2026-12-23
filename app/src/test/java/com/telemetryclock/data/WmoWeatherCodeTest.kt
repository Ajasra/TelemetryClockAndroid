package com.telemetryclock.data

import org.junit.Assert.assertEquals
import org.junit.Test

class WmoWeatherCodeTest {
    @Test
    fun formatsCelsiusAndFahrenheit() {
        assertEquals("-10°C", WmoWeatherCode.formatTemp(-10.0, useFahrenheit = false))
        assertEquals("32°F", WmoWeatherCode.formatTemp(0.0, useFahrenheit = true))
        assertEquals("SNOW", WmoWeatherCode.label(71))
        assertEquals("CLEAR", WmoWeatherCode.label(0))
    }
}
