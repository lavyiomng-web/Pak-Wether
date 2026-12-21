package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.data.model.AdvisorySeverity
import com.example.data.model.WeatherCondition
import com.example.ui.theme.AqiGood
import com.example.ui.theme.AqiHazardous
import com.example.ui.theme.AqiModerate
import com.example.ui.theme.AqiSensitive
import com.example.ui.theme.AqiUnhealthy
import com.example.ui.theme.AqiVeryUnhealthy
import com.example.ui.theme.ClearDayBottom
import com.example.ui.theme.ClearDayMid
import com.example.ui.theme.ClearDayTop
import com.example.ui.theme.ClearNightBottom
import com.example.ui.theme.ClearNightMid
import com.example.ui.theme.ClearNightTop
import com.example.ui.theme.CrescentAmber
import com.example.ui.theme.HazeBottom
import com.example.ui.theme.HazeMid
import com.example.ui.theme.HazeTop
import com.example.ui.theme.IndusCerulean
import com.example.ui.theme.MargallaEmerald
import com.example.ui.theme.RainBottom
import com.example.ui.theme.RainMid
import com.example.ui.theme.RainTop
import com.example.ui.theme.SnowBottom
import com.example.ui.theme.SnowMid
import com.example.ui.theme.SnowTop
import com.example.ui.theme.TempCool
import com.example.ui.theme.TempExtreme
import com.example.ui.theme.TempFreezing
import com.example.ui.theme.TempHot
import com.example.ui.theme.TempMild
import com.example.ui.theme.TempWarm

data class AtmosphericPalette(
    val backgroundBrush: Brush,
    val accentGlow: Color,
    val topColor: Color
)

@Composable
fun atmosphericPaletteFor(
    condition: WeatherCondition,
    isDay: Boolean
): AtmosphericPalette {
    val stops = when {
        condition == WeatherCondition.RAIN ||
            condition == WeatherCondition.DRIZZLE ||
            condition == WeatherCondition.THUNDERSTORM -> Triple(RainTop, RainMid, RainBottom)
        condition == WeatherCondition.SNOW -> Triple(SnowTop, SnowMid, SnowBottom)
        condition == WeatherCondition.FOG -> Triple(HazeTop, HazeMid, HazeBottom)
        isDay -> Triple(ClearDayTop, ClearDayMid, ClearDayBottom)
        else -> Triple(ClearNightTop, ClearNightMid, ClearNightBottom)
    }

    val accent = when {
        condition == WeatherCondition.RAIN ||
            condition == WeatherCondition.DRIZZLE ||
            condition == WeatherCondition.THUNDERSTORM -> MargallaEmerald
        condition == WeatherCondition.SNOW -> TempFreezing
        isDay -> CrescentAmber
        else -> IndusCerulean
    }

    return AtmosphericPalette(
        backgroundBrush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to stops.first,
                0.42f to stops.second,
                1.0f to stops.third
            )
        ),
        accentGlow = accent,
        topColor = stops.first
    )
}

fun aqiColorFor(aqi: Int?): Color = when {
    aqi == null -> IndusCerulean
    aqi <= 50 -> AqiGood
    aqi <= 100 -> AqiModerate
    aqi <= 150 -> AqiSensitive
    aqi <= 200 -> AqiUnhealthy
    aqi <= 300 -> AqiVeryUnhealthy
    else -> AqiHazardous
}

fun aqiLabelFor(aqi: Int): String = when {
    aqi <= 50 -> "Good"
    aqi <= 100 -> "Moderate"
    aqi <= 150 -> "Sensitive"
    aqi <= 200 -> "Unhealthy"
    aqi <= 300 -> "Very Unhealthy"
    else -> "Hazardous"
}

fun tempColorForCelsius(tempC: Double): Color = when {
    tempC <= 2.0 -> TempFreezing
    tempC <= 14.0 -> TempCool
    tempC <= 25.0 -> TempMild
    tempC <= 33.0 -> TempWarm
    tempC <= 40.0 -> TempHot
    else -> TempExtreme
}

fun advisoryColorFor(severity: AdvisorySeverity): Color = when (severity) {
    AdvisorySeverity.INFO -> MargallaEmerald
    AdvisorySeverity.CAUTION -> CrescentAmber
    AdvisorySeverity.WARNING -> AqiUnhealthy
}

fun uvLabelFor(uv: Double): String = when {
    uv < 3.0 -> "Low"
    uv < 6.0 -> "Moderate"
    uv < 8.0 -> "High"
    uv < 11.0 -> "Very High"
    else -> "Extreme"
}
