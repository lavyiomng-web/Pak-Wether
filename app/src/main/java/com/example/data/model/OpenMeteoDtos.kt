package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class OpenMeteoForecastResponse(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val timezone: String? = null,
    val current: CurrentDto? = null,
    val hourly: HourlyDto? = null,
    val daily: DailyDto? = null
)

@JsonClass(generateAdapter = true)
data class CurrentDto(
    val time: String? = null,
    @param:Json(name = "temperature_2m") val temperature2m: Double? = null,
    @param:Json(name = "relative_humidity_2m") val relativeHumidity2m: Int? = null,
    @param:Json(name = "apparent_temperature") val apparentTemperature: Double? = null,
    @param:Json(name = "is_day") val isDay: Int? = null,
    val precipitation: Double? = null,
    @param:Json(name = "weather_code") val weatherCode: Int? = null,
    @param:Json(name = "cloud_cover") val cloudCover: Int? = null,
    @param:Json(name = "pressure_msl") val pressureMsl: Double? = null,
    @param:Json(name = "wind_speed_10m") val windSpeed10m: Double? = null,
    @param:Json(name = "wind_direction_10m") val windDirection10m: Int? = null,
    @param:Json(name = "wind_gusts_10m") val windGusts10m: Double? = null
)

@JsonClass(generateAdapter = true)
data class HourlyDto(
    val time: List<String> = emptyList(),
    @param:Json(name = "temperature_2m") val temperature2m: List<Double?> = emptyList(),
    @param:Json(name = "precipitation_probability") val precipitationProbability: List<Int?> = emptyList(),
    @param:Json(name = "weather_code") val weatherCode: List<Int?> = emptyList(),
    @param:Json(name = "wind_speed_10m") val windSpeed10m: List<Double?> = emptyList(),
    @param:Json(name = "uv_index") val uvIndex: List<Double?> = emptyList(),
    val visibility: List<Double?> = emptyList(),
    @param:Json(name = "is_day") val isDay: List<Int?> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DailyDto(
    val time: List<String> = emptyList(),
    @param:Json(name = "weather_code") val weatherCode: List<Int?> = emptyList(),
    @param:Json(name = "temperature_2m_max") val temperature2mMax: List<Double?> = emptyList(),
    @param:Json(name = "temperature_2m_min") val temperature2mMin: List<Double?> = emptyList(),
    val sunrise: List<String?> = emptyList(),
    val sunset: List<String?> = emptyList(),
    @param:Json(name = "uv_index_max") val uvIndexMax: List<Double?> = emptyList(),
    @param:Json(name = "precipitation_sum") val precipitationSum: List<Double?> = emptyList(),
    @param:Json(name = "precipitation_probability_max") val precipitationProbabilityMax: List<Int?> = emptyList(),
    @param:Json(name = "wind_speed_10m_max") val windSpeed10mMax: List<Double?> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AirQualityResponse(
    val current: AirQualityCurrentDto? = null
)

@JsonClass(generateAdapter = true)
data class AirQualityCurrentDto(
    val time: String? = null,
    @param:Json(name = "us_aqi") val usAqi: Int? = null,
    @param:Json(name = "pm2_5") val pm25: Double? = null,
    val pm10: Double? = null
)

@JsonClass(generateAdapter = true)
data class GeocodingResponse(
    val results: List<GeocodingResultDto>? = null
)

@JsonClass(generateAdapter = true)
data class GeocodingResultDto(
    val id: Long? = null,
    val name: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @param:Json(name = "country_code") val countryCode: String? = null,
    val admin1: String? = null,
    val admin2: String? = null
)
