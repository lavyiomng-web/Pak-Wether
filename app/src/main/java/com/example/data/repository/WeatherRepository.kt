package com.example.data.repository

import com.example.data.local.AppPreferenceEntity
import com.example.data.local.CachedForecastEntity
import com.example.data.local.MausamDao
import com.example.data.local.SavedCityEntity
import com.example.data.model.AdvisorySeverity
import com.example.data.model.AirQualityData
import com.example.data.model.AirQualityResponse
import com.example.data.model.CitySummary
import com.example.data.model.CityWeather
import com.example.data.model.CurrentWeather
import com.example.data.model.DailyForecast
import com.example.data.model.HourlyPoint
import com.example.data.model.OpenMeteoForecastResponse
import com.example.data.model.PakistanCities
import com.example.data.model.PakistanCity
import com.example.data.model.TemperatureUnit
import com.example.data.model.WeatherAdvisory
import com.example.data.model.WeatherCondition
import com.example.data.model.WindUnit
import com.example.data.remote.OpenMeteoClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

data class UserPreferences(
    val selectedCityId: String = PakistanCities.defaultCity().id,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val windUnit: WindUnit = WindUnit.KMH
)

class WeatherRepository(
    private val dao: MausamDao
) {
    private val pktTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Karachi")
    private val forecastAdapter = OpenMeteoClient.moshi.adapter(OpenMeteoForecastResponse::class.java)
    private val aqiAdapter = OpenMeteoClient.moshi.adapter(AirQualityResponse::class.java)

    val preferences: Flow<UserPreferences> = dao.observePreferences().map { rows ->
        val map = rows.associate { it.key to it.value }
        UserPreferences(
            selectedCityId = map[KEY_SELECTED_CITY] ?: PakistanCities.defaultCity().id,
            temperatureUnit = if (map[KEY_TEMP_UNIT] == TemperatureUnit.FAHRENHEIT.name) {
                TemperatureUnit.FAHRENHEIT
            } else {
                TemperatureUnit.CELSIUS
            },
            windUnit = if (map[KEY_WIND_UNIT] == WindUnit.MPH.name) {
                WindUnit.MPH
            } else {
                WindUnit.KMH
            }
        )
    }

    val savedCities: Flow<List<SavedCityEntity>> = dao.observeSavedCities()

    suspend fun ensureSeededCities() = withContext(Dispatchers.IO) {
        val defaultPinned = setOf("islamabad", "lahore", "karachi", "skardu")
        PakistanCities.curated.forEach { city ->
            if (dao.getSavedCityById(city.id) == null) {
                dao.upsertSavedCity(
                    SavedCityEntity(
                        id = city.id,
                        name = city.name,
                        urduName = city.urduName,
                        province = city.province,
                        latitude = city.latitude,
                        longitude = city.longitude,
                        isCustom = false,
                        isPinned = city.id in defaultPinned
                    )
                )
            }
        }
    }

    suspend fun resolveCity(cityId: String): PakistanCity = withContext(Dispatchers.IO) {
        PakistanCities.findById(cityId)?.let { return@withContext it }
        dao.getSavedCityById(cityId)?.let { entity ->
            return@withContext entity.toDomainCity()
        }
        PakistanCities.defaultCity()
    }

    suspend fun setSelectedCity(city: PakistanCity) = withContext(Dispatchers.IO) {
        val existing = dao.getSavedCityById(city.id)
        if (existing == null) {
            dao.upsertSavedCity(
                SavedCityEntity(
                    id = city.id,
                    name = city.name,
                    urduName = city.urduName,
                    province = city.province,
                    latitude = city.latitude,
                    longitude = city.longitude,
                    isCustom = city.isCustom,
                    isPinned = true
                )
            )
        }
        dao.upsertPreference(AppPreferenceEntity(KEY_SELECTED_CITY, city.id))
    }

    suspend fun togglePinCity(city: PakistanCity, shouldPin: Boolean) = withContext(Dispatchers.IO) {
        val existing = dao.getSavedCityById(city.id)
        if (existing == null) {
            dao.upsertSavedCity(
                SavedCityEntity(
                    id = city.id,
                    name = city.name,
                    urduName = city.urduName,
                    province = city.province,
                    latitude = city.latitude,
                    longitude = city.longitude,
                    isCustom = city.isCustom,
                    isPinned = shouldPin
                )
            )
        } else {
            dao.updatePinned(city.id, shouldPin)
        }
    }

    suspend fun setTemperatureUnit(unit: TemperatureUnit) = withContext(Dispatchers.IO) {
        dao.upsertPreference(AppPreferenceEntity(KEY_TEMP_UNIT, unit.name))
    }

    suspend fun setWindUnit(unit: WindUnit) = withContext(Dispatchers.IO) {
        dao.upsertPreference(AppPreferenceEntity(KEY_WIND_UNIT, unit.name))
    }

    suspend fun getCachedWeather(city: PakistanCity): CityWeather? = withContext(Dispatchers.IO) {
        val cached = dao.getCachedForecast(city.id) ?: return@withContext null
        val forecast = runCatching { forecastAdapter.fromJson(cached.forecastJson) }.getOrNull()
            ?: return@withContext null
        val aqi = cached.airQualityJson?.let { json ->
            runCatching { aqiAdapter.fromJson(json) }.getOrNull()
        }
        mapToCityWeather(city, forecast, aqi, cached.fetchedAtMillis, isFromCache = true)
    }

    suspend fun fetchCityWeather(city: PakistanCity): Result<CityWeather> = withContext(Dispatchers.IO) {
        try {
            val (forecast, aqi) = coroutineScope {
                val forecastDef = async {
                    OpenMeteoClient.forecastApi.getForecast(
                        latitude = city.latitude,
                        longitude = city.longitude
                    )
                }
                val aqiDef = async {
                    runCatching {
                        OpenMeteoClient.airQualityApi.getAirQuality(
                            latitude = city.latitude,
                            longitude = city.longitude
                        )
                    }.getOrNull()
                }
                forecastDef.await() to aqiDef.await()
            }
            val now = System.currentTimeMillis()
            val mapped = mapToCityWeather(city, forecast, aqi, now, isFromCache = false)
                ?: return@withContext Result.failure(IllegalStateException("Incomplete weather response"))

            dao.upsertCachedForecast(
                CachedForecastEntity(
                    cityId = city.id,
                    forecastJson = forecastAdapter.toJson(forecast),
                    airQualityJson = aqi?.let { aqiAdapter.toJson(it) },
                    fetchedAtMillis = now
                )
            )
            val existing = dao.getSavedCityById(city.id)
            dao.upsertSavedCity(
                SavedCityEntity(
                    id = city.id,
                    name = city.name,
                    urduName = city.urduName,
                    province = city.province,
                    latitude = city.latitude,
                    longitude = city.longitude,
                    isCustom = city.isCustom,
                    isPinned = existing?.isPinned ?: false,
                    lastTempC = mapped.current.temperatureC,
                    lastHighC = mapped.daily.firstOrNull()?.maxTempC,
                    lastLowC = mapped.daily.firstOrNull()?.minTempC,
                    lastWeatherCode = mapped.current.weatherCode,
                    lastHumidity = mapped.current.humidityPercent,
                    lastWindKmh = mapped.current.windSpeedKmh,
                    lastIsDay = mapped.current.isDay,
                    lastAqi = mapped.airQuality?.usAqi,
                    updatedAtMillis = now
                )
            )
            Result.success(mapped)
        } catch (e: Exception) {
            val fallback = getCachedWeather(city)
            if (fallback != null) {
                Result.success(fallback)
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun refreshBatchCitySummaries(): Result<List<CitySummary>> = withContext(Dispatchers.IO) {
        try {
            val cities = PakistanCities.curated
            val lats = cities.joinToString(",") { String.format(Locale.US, "%.4f", it.latitude) }
            val lons = cities.joinToString(",") { String.format(Locale.US, "%.4f", it.longitude) }

            val (weatherList, aqiList) = coroutineScope {
                val weatherDef = async {
                    OpenMeteoClient.forecastApi.getBatchSummaries(lats, lons)
                }
                val aqiDef = async {
                    runCatching {
                        OpenMeteoClient.airQualityApi.getBatchAirQuality(lats, lons)
                    }.getOrNull()
                }
                weatherDef.await() to aqiDef.await()
            }

            val now = System.currentTimeMillis()
            val summaries = mutableListOf<CitySummary>()
            val entitiesToSave = mutableListOf<SavedCityEntity>()

            cities.forEachIndexed { index, city ->
                val weather = weatherList.getOrNull(index)
                val current = weather?.current ?: return@forEachIndexed
                val temp = current.temperature2m ?: return@forEachIndexed
                val aqiValue = aqiList?.getOrNull(index)?.current?.usAqi
                val high = weather.daily?.temperature2mMax?.firstOrNull()
                val low = weather.daily?.temperature2mMin?.firstOrNull()
                val code = current.weatherCode ?: 0
                val humidity = current.relativeHumidity2m ?: 0
                val wind = current.windSpeed10m ?: 0.0
                val isDay = (current.isDay ?: 1) == 1

                summaries += CitySummary(
                    city = city,
                    temperatureC = temp,
                    highC = high,
                    lowC = low,
                    weatherCode = code,
                    humidityPercent = humidity,
                    windSpeedKmh = wind,
                    isDay = isDay,
                    usAqi = aqiValue
                )

                val existing = dao.getSavedCityById(city.id)
                entitiesToSave += SavedCityEntity(
                    id = city.id,
                    name = city.name,
                    urduName = city.urduName,
                    province = city.province,
                    latitude = city.latitude,
                    longitude = city.longitude,
                    isCustom = false,
                    isPinned = existing?.isPinned ?: (city.id in setOf("islamabad", "lahore", "karachi", "skardu")),
                    lastTempC = temp,
                    lastHighC = high,
                    lastLowC = low,
                    lastWeatherCode = code,
                    lastHumidity = humidity,
                    lastWindKmh = wind,
                    lastIsDay = isDay,
                    lastAqi = aqiValue,
                    updatedAtMillis = now
                )
            }

            if (entitiesToSave.isNotEmpty()) {
                dao.upsertSavedCities(entitiesToSave)
            }
            Result.success(summaries)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchCitiesInPakistan(query: String): Result<List<PakistanCity>> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.length < 2) return@withContext Result.success(emptyList())
            val localMatches = PakistanCities.curated.filter {
                it.name.contains(trimmed, ignoreCase = true) ||
                    it.province.contains(trimmed, ignoreCase = true) ||
                    it.urduName.contains(trimmed)
            }
            runCatching {
                val response = OpenMeteoClient.geocodingApi.searchCitiesInPakistan(trimmed)
                val remoteMatches = response.results.orEmpty()
                    .filter { it.countryCode.equals("PK", ignoreCase = true) && it.name != null && it.latitude != null && it.longitude != null }
                    .map { dto ->
                        val lat = dto.latitude!!
                        val lon = dto.longitude!!
                        val normalizedProvince = PakistanCities.normalizeProvince(dto.admin1, lat)
                        val existingCurated = PakistanCities.curated.find {
                            it.name.equals(dto.name, ignoreCase = true)
                        }
                        existingCurated ?: PakistanCity(
                            id = "pk_${dto.id ?: "${dto.name!!.lowercase()}_${lat.roundToInt()}"}",
                            name = dto.name!!,
                            urduName = dto.admin2 ?: normalizedProvince,
                            province = normalizedProvince,
                            latitude = lat,
                            longitude = lon,
                            region = PakistanCities.inferRegion(normalizedProvince, lat),
                            isCustom = true
                        )
                    }
                (localMatches + remoteMatches).distinctBy { it.name.lowercase() to it.province.lowercase() }
            }.recover { localMatches }
        }

    fun findNearestCity(latitude: Double, longitude: Double): PakistanCity {
        val nearest = PakistanCities.curated.minByOrNull { city ->
            val dLat = city.latitude - latitude
            val dLon = city.longitude - longitude
            dLat * dLat + dLon * dLon
        }
        return if (nearest != null) {
            val distSq = (nearest.latitude - latitude).let { it * it } +
                (nearest.longitude - longitude).let { it * it }
            if (distSq < 0.16) {
                nearest
            } else {
                val province = PakistanCities.normalizeProvince(null, latitude)
                PakistanCity(
                    id = "gps_${(latitude * 100).roundToInt()}_${(longitude * 100).roundToInt()}",
                    name = "Near ${nearest.name}",
                    urduName = "موجودہ مقام",
                    province = province,
                    latitude = latitude,
                    longitude = longitude,
                    region = PakistanCities.inferRegion(province, latitude),
                    isCustom = true
                )
            }
        } else {
            PakistanCities.defaultCity()
        }
    }

    private fun mapToCityWeather(
        city: PakistanCity,
        forecast: OpenMeteoForecastResponse,
        aqiResponse: AirQualityResponse?,
        fetchedAtMillis: Long,
        isFromCache: Boolean
    ): CityWeather? {
        val currentDto = forecast.current ?: return null
        val hourlyDto = forecast.hourly
        val dailyDto = forecast.daily

        val observedIso = currentDto.time.orEmpty()
        val hourlyTimes = hourlyDto?.time.orEmpty()
        val startIdx = hourlyTimes.indexOfFirst { it >= observedIso.take(13) }.coerceAtLeast(0)

        val currentUv = hourlyDto?.uvIndex?.getOrNull(startIdx) ?: 0.0
        val currentVisKm = ((hourlyDto?.visibility?.getOrNull(startIdx) ?: 10000.0) / 1000.0)

        val current = CurrentWeather(
            temperatureC = currentDto.temperature2m ?: 0.0,
            feelsLikeC = currentDto.apparentTemperature ?: currentDto.temperature2m ?: 0.0,
            humidityPercent = currentDto.relativeHumidity2m ?: 0,
            precipitationMm = currentDto.precipitation ?: 0.0,
            weatherCode = currentDto.weatherCode ?: 0,
            cloudCoverPercent = currentDto.cloudCover ?: 0,
            pressureHpa = currentDto.pressureMsl ?: 1013.0,
            windSpeedKmh = currentDto.windSpeed10m ?: 0.0,
            windDirectionDeg = currentDto.windDirection10m ?: 0,
            windGustsKmh = currentDto.windGusts10m ?: currentDto.windSpeed10m ?: 0.0,
            isDay = (currentDto.isDay ?: 1) == 1,
            uvIndex = currentUv,
            visibilityKm = currentVisKm,
            observedAtIso = observedIso
        )

        val hourlyList = (startIdx until (startIdx + 24).coerceAtMost(hourlyTimes.size)).map { idx ->
            val tIso = hourlyTimes[idx]
            HourlyPoint(
                timeIso = tIso,
                hourLabel = if (idx == startIdx) "Now" else formatHourLabel(tIso),
                temperatureC = hourlyDto?.temperature2m?.getOrNull(idx) ?: current.temperatureC,
                precipitationProb = hourlyDto?.precipitationProbability?.getOrNull(idx) ?: 0,
                weatherCode = hourlyDto?.weatherCode?.getOrNull(idx) ?: current.weatherCode,
                windSpeedKmh = hourlyDto?.windSpeed10m?.getOrNull(idx) ?: 0.0,
                isDay = (hourlyDto?.isDay?.getOrNull(idx) ?: 1) == 1
            )
        }

        val dailyTimes = dailyDto?.time.orEmpty()
        val dailyList = dailyTimes.indices.map { idx ->
            val dIso = dailyTimes[idx]
            val (dayLabel, shortDate) = formatDayLabels(dIso, idx)
            DailyForecast(
                dateIso = dIso,
                dayLabel = dayLabel,
                shortDateLabel = shortDate,
                weatherCode = dailyDto?.weatherCode?.getOrNull(idx) ?: 0,
                maxTempC = dailyDto?.temperature2mMax?.getOrNull(idx) ?: current.temperatureC,
                minTempC = dailyDto?.temperature2mMin?.getOrNull(idx) ?: current.temperatureC,
                precipitationProbMax = dailyDto?.precipitationProbabilityMax?.getOrNull(idx) ?: 0,
                precipitationSumMm = dailyDto?.precipitationSum?.getOrNull(idx) ?: 0.0,
                sunriseIso = dailyDto?.sunrise?.getOrNull(idx).orEmpty(),
                sunsetIso = dailyDto?.sunset?.getOrNull(idx).orEmpty(),
                uvIndexMax = dailyDto?.uvIndexMax?.getOrNull(idx) ?: 0.0,
                windSpeedMaxKmh = dailyDto?.windSpeed10mMax?.getOrNull(idx) ?: 0.0
            )
        }

        val aqi = aqiResponse?.current?.usAqi?.let { value ->
            AirQualityData.fromMetrics(
                usAqi = value,
                pm25 = aqiResponse.current.pm25 ?: 0.0,
                pm10 = aqiResponse.current.pm10 ?: 0.0
            )
        }

        val advisories = buildAdvisories(city, current, dailyList.firstOrNull(), hourlyList, aqi)

        return CityWeather(
            city = city,
            current = current,
            hourly = hourlyList,
            daily = dailyList,
            airQuality = aqi,
            advisories = advisories,
            fetchedAtMillis = fetchedAtMillis,
            isFromCache = isFromCache
        )
    }

    private fun buildAdvisories(
        city: PakistanCity,
        current: CurrentWeather,
        today: DailyForecast?,
        hourly: List<HourlyPoint>,
        aqi: AirQualityData?
    ): List<WeatherAdvisory> {
        val list = mutableListOf<WeatherAdvisory>()

        if (aqi != null && aqi.usAqi >= 151) {
            list += WeatherAdvisory(
                title = "Smog & Air Quality Alert (${aqi.categoryLabel})",
                detail = "US AQI is ${aqi.usAqi} in ${city.name} with PM2.5 at ${String.format(Locale.US, "%.1f", aqi.pm25)} µg/m³. Consider wearing a mask outdoors.",
                severity = if (aqi.usAqi >= 201) AdvisorySeverity.WARNING else AdvisorySeverity.CAUTION,
                category = "Air Quality"
            )
        } else if (aqi != null && aqi.usAqi >= 101) {
            list += WeatherAdvisory(
                title = "Sensitive Air Quality",
                detail = "AQI ${aqi.usAqi} in ${city.name}. Sensitive groups should pace outdoor exertion.",
                severity = AdvisorySeverity.INFO,
                category = "Air Quality"
            )
        }

        if (current.temperatureC >= 40.0 || (today?.maxTempC ?: 0.0) >= 42.0) {
            list += WeatherAdvisory(
                title = "Extreme Heat Advisory",
                detail = "Peak heat near ${(today?.maxTempC ?: current.temperatureC).roundToInt()}°C. Stay hydrated and avoid direct sun between 12 PM and 4 PM PKT.",
                severity = AdvisorySeverity.WARNING,
                category = "Heat"
            )
        } else if (current.temperatureC <= 2.0 || (today?.minTempC ?: 10.0) <= 0.0) {
            list += WeatherAdvisory(
                title = "Cold & Frost Conditions",
                detail = "Low temperatures down to ${(today?.minTempC ?: current.temperatureC).roundToInt()}°C expected in ${city.name}. Dress in insulated layers.",
                severity = AdvisorySeverity.CAUTION,
                category = "Cold"
            )
        }

        val maxPrecipProb = hourly.take(12).maxOfOrNull { it.precipitationProb } ?: 0
        if (current.condition == WeatherCondition.THUNDERSTORM || maxPrecipProb >= 65) {
            list += WeatherAdvisory(
                title = if (current.condition == WeatherCondition.THUNDERSTORM) "Thunderstorm Active" else "Rain Expected Soon",
                detail = "Up to $maxPrecipProb% chance of precipitation over the next 12 hours. Keep travel plans flexible.",
                severity = if (current.condition == WeatherCondition.THUNDERSTORM) AdvisorySeverity.WARNING else AdvisorySeverity.CAUTION,
                category = "Rain"
            )
        }

        if (current.uvIndex >= 7.0 || (today?.uvIndexMax ?: 0.0) >= 8.0) {
            val uvVal = maxOf(current.uvIndex, today?.uvIndexMax ?: 0.0)
            list += WeatherAdvisory(
                title = "High UV Exposure",
                detail = "UV index reaches ${String.format(Locale.US, "%.1f", uvVal)} today. Use SPF 30+ sunscreen and sunglasses midday.",
                severity = AdvisorySeverity.CAUTION,
                category = "UV"
            )
        }

        if (current.windGustsKmh >= 42.0) {
            list += WeatherAdvisory(
                title = "Gusty Winds",
                detail = "Wind gusts reaching ${current.windGustsKmh.roundToInt()} km/h. Secure loose rooftop items and expect dust in open plains.",
                severity = AdvisorySeverity.INFO,
                category = "Wind"
            )
        }

        if (current.condition == WeatherCondition.FOG || current.visibilityKm < 2.5) {
            list += WeatherAdvisory(
                title = "Reduced Visibility / Fog",
                detail = "Visibility is around ${String.format(Locale.US, "%.1f", current.visibilityKm)} km. Drive carefully on highways and motorways.",
                severity = AdvisorySeverity.CAUTION,
                category = "Visibility"
            )
        }

        if (list.isEmpty()) {
            list += WeatherAdvisory(
                title = "Comfortable Conditions",
                detail = "${current.conditionDetail} with steady winds and favorable skies across ${city.name}.",
                severity = AdvisorySeverity.INFO,
                category = "Outlook"
            )
        }

        return list
    }

    private fun formatHourLabel(iso: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US).apply { timeZone = pktTimeZone }
            val date = parser.parse(iso) ?: return iso.takeLast(5)
            val formatter = SimpleDateFormat("h a", Locale.US).apply { timeZone = pktTimeZone }
            formatter.format(date)
        } catch (_: Exception) {
            iso.takeLast(5)
        }
    }

    private fun formatDayLabels(iso: String, index: Int): Pair<String, String> {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = pktTimeZone }
            val date = parser.parse(iso) ?: return iso to ""
            val dayName = if (index == 0) "Today" else {
                SimpleDateFormat("EEE", Locale.US).apply { timeZone = pktTimeZone }.format(date)
            }
            val shortDate = SimpleDateFormat("d MMM", Locale.US).apply { timeZone = pktTimeZone }.format(date)
            dayName to shortDate
        } catch (_: Exception) {
            iso to ""
        }
    }

    private fun SavedCityEntity.toDomainCity(): PakistanCity {
        PakistanCities.findById(id)?.let { return it }
        return PakistanCity(
            id = id,
            name = name,
            urduName = urduName,
            province = province,
            latitude = latitude,
            longitude = longitude,
            region = PakistanCities.inferRegion(province, latitude),
            isCustom = isCustom
        )
    }

    companion object {
        private const val KEY_SELECTED_CITY = "selected_city_id"
        private const val KEY_TEMP_UNIT = "temperature_unit"
        private const val KEY_WIND_UNIT = "wind_unit"

        fun formatTimePkt(iso: String): String {
            if (iso.isBlank()) return "--:--"
            return try {
                val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("Asia/Karachi")
                }
                val date = parser.parse(iso) ?: return iso.takeLast(5)
                val formatter = SimpleDateFormat("h:mm a", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("Asia/Karachi")
                }
                formatter.format(date)
            } catch (_: Exception) {
                iso.takeLast(5)
            }
        }

        fun sunProgress(sunriseIso: String, sunsetIso: String): Float {
            return try {
                val tz = TimeZone.getTimeZone("Asia/Karachi")
                val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US).apply { timeZone = tz }
                val rise = parser.parse(sunriseIso)?.time ?: return 0.5f
                val set = parser.parse(sunsetIso)?.time ?: return 0.5f
                val now = Calendar.getInstance(tz).timeInMillis
                if (set <= rise) return 0.5f
                ((now - rise).toFloat() / (set - rise).toFloat()).coerceIn(0f, 1f)
            } catch (_: Exception) {
                0.5f
            }
        }

        fun formatUpdatedTime(epochMillis: Long): String {
            if (epochMillis <= 0L) return ""
            val formatter = SimpleDateFormat("h:mm a", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("Asia/Karachi")
            }
            return formatter.format(epochMillis)
        }
    }
}
