package com.example.data.model

import kotlin.math.roundToInt

enum class TemperatureUnit(val symbol: String, val label: String) {
    CELSIUS("°C", "Celsius (°C)"),
    FAHRENHEIT("°F", "Fahrenheit (°F)")
}

enum class WindUnit(val symbol: String, val label: String) {
    KMH("km/h", "km/h"),
    MPH("mph", "mph")
}

enum class WeatherCondition(val label: String) {
    CLEAR("Clear Sky"),
    MAINLY_CLEAR("Mostly Clear"),
    PARTLY_CLOUDY("Partly Cloudy"),
    OVERCAST("Overcast"),
    FOG("Haze & Fog"),
    DRIZZLE("Light Drizzle"),
    RAIN("Rain"),
    SNOW("Snowfall"),
    THUNDERSTORM("Thunderstorm");

    companion object {
        fun fromWmoCode(code: Int): WeatherCondition = when (code) {
            0 -> CLEAR
            1 -> MAINLY_CLEAR
            2 -> PARTLY_CLOUDY
            3 -> OVERCAST
            45, 48 -> FOG
            51, 53, 55, 56, 57 -> DRIZZLE
            61, 63, 65, 66, 67, 80, 81, 82 -> RAIN
            71, 73, 75, 77, 85, 86 -> SNOW
            95, 96, 99 -> THUNDERSTORM
            else -> PARTLY_CLOUDY
        }

        fun detailLabelFromWmoCode(code: Int): String = when (code) {
            0 -> "Clear sky"
            1 -> "Mainly clear"
            2 -> "Partly cloudy"
            3 -> "Overcast clouds"
            45 -> "Foggy & misty"
            48 -> "Freezing fog"
            51 -> "Light drizzle"
            53 -> "Moderate drizzle"
            55 -> "Dense drizzle"
            56, 57 -> "Freezing drizzle"
            61 -> "Light rain"
            63 -> "Moderate rain"
            65 -> "Heavy rain"
            66, 67 -> "Freezing rain"
            71 -> "Light snow"
            73 -> "Moderate snow"
            75 -> "Heavy snow"
            77 -> "Snow grains"
            80 -> "Passing showers"
            81 -> "Moderate showers"
            82 -> "Heavy showers"
            85, 86 -> "Snow showers"
            95 -> "Thunderstorm"
            96, 99 -> "Storm with hail"
            else -> "Variable clouds"
        }
    }
}

enum class AdvisorySeverity {
    INFO,
    CAUTION,
    WARNING
}

data class WeatherAdvisory(
    val title: String,
    val detail: String,
    val severity: AdvisorySeverity,
    val category: String
)

data class CurrentWeather(
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val precipitationMm: Double,
    val weatherCode: Int,
    val cloudCoverPercent: Int,
    val pressureHpa: Double,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val windGustsKmh: Double,
    val isDay: Boolean,
    val uvIndex: Double,
    val visibilityKm: Double,
    val observedAtIso: String
) {
    val condition: WeatherCondition get() = WeatherCondition.fromWmoCode(weatherCode)
    val conditionDetail: String get() = WeatherCondition.detailLabelFromWmoCode(weatherCode)
}

data class HourlyPoint(
    val timeIso: String,
    val hourLabel: String,
    val temperatureC: Double,
    val precipitationProb: Int,
    val weatherCode: Int,
    val windSpeedKmh: Double,
    val isDay: Boolean
) {
    val condition: WeatherCondition get() = WeatherCondition.fromWmoCode(weatherCode)
}

data class DailyForecast(
    val dateIso: String,
    val dayLabel: String,
    val shortDateLabel: String,
    val weatherCode: Int,
    val maxTempC: Double,
    val minTempC: Double,
    val precipitationProbMax: Int,
    val precipitationSumMm: Double,
    val sunriseIso: String,
    val sunsetIso: String,
    val uvIndexMax: Double,
    val windSpeedMaxKmh: Double
) {
    val condition: WeatherCondition get() = WeatherCondition.fromWmoCode(weatherCode)
}

data class AirQualityData(
    val usAqi: Int,
    val pm25: Double,
    val pm10: Double,
    val categoryLabel: String,
    val guidance: String
) {
    companion object {
        fun fromMetrics(usAqi: Int, pm25: Double, pm10: Double): AirQualityData {
            val (label, tip) = when {
                usAqi <= 50 -> "Good" to "Clean air across the area. Great conditions for outdoor activity."
                usAqi <= 100 -> "Moderate" to "Acceptable air quality. Sensitive individuals should watch for symptoms during prolonged exertion."
                usAqi <= 150 -> "Sensitive" to "Unhealthy for sensitive groups. Limit intense outdoor exercise and keep windows closed at dusk."
                usAqi <= 200 -> "Unhealthy" to "Elevated pollution levels. Wear a protective mask outdoors and reduce strenuous activity."
                usAqi <= 300 -> "Very Unhealthy" to "Heavy smog or dust. Avoid unnecessary outdoor exposure and run indoor air filtration if available."
                else -> "Hazardous" to "Severe air quality warning. Stay indoors with windows sealed and use N95 masks if going outside."
            }
            return AirQualityData(
                usAqi = usAqi.coerceAtLeast(0),
                pm25 = pm25.coerceAtLeast(0.0),
                pm10 = pm10.coerceAtLeast(0.0),
                categoryLabel = label,
                guidance = tip
            )
        }
    }
}

data class CityWeather(
    val city: PakistanCity,
    val current: CurrentWeather,
    val hourly: List<HourlyPoint>,
    val daily: List<DailyForecast>,
    val airQuality: AirQualityData?,
    val advisories: List<WeatherAdvisory>,
    val fetchedAtMillis: Long,
    val isFromCache: Boolean = false
)

data class CitySummary(
    val city: PakistanCity,
    val temperatureC: Double,
    val highC: Double?,
    val lowC: Double?,
    val weatherCode: Int,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val isDay: Boolean,
    val usAqi: Int?
) {
    val condition: WeatherCondition get() = WeatherCondition.fromWmoCode(weatherCode)
}

fun Double.formatTemp(unit: TemperatureUnit, withUnit: Boolean = false): String {
    val converted = when (unit) {
        TemperatureUnit.CELSIUS -> this
        TemperatureUnit.FAHRENHEIT -> (this * 9.0 / 5.0) + 32.0
    }
    val rounded = converted.roundToInt()
    return if (withUnit) "$rounded${unit.symbol}" else "$rounded°"
}

fun Double.formatWind(unit: WindUnit): String {
    val converted = when (unit) {
        WindUnit.KMH -> this
        WindUnit.MPH -> this * 0.621371
    }
    return "${converted.roundToInt()} ${unit.symbol}"
}

fun Int.compassDirection(): String {
    val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val index = (((this % 360) + 360) % 360 + 22.5) / 45.0
    return dirs[index.toInt() % 8]
}
