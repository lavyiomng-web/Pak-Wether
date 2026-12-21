package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_cities")
data class SavedCityEntity(
    @PrimaryKey val id: String,
    val name: String,
    val urduName: String,
    val province: String,
    val latitude: Double,
    val longitude: Double,
    val isCustom: Boolean,
    val isPinned: Boolean,
    val lastTempC: Double? = null,
    val lastHighC: Double? = null,
    val lastLowC: Double? = null,
    val lastWeatherCode: Int? = null,
    val lastHumidity: Int? = null,
    val lastWindKmh: Double? = null,
    val lastIsDay: Boolean = true,
    val lastAqi: Int? = null,
    val updatedAtMillis: Long = 0L
)

@Entity(tableName = "cached_forecasts")
data class CachedForecastEntity(
    @PrimaryKey val cityId: String,
    val forecastJson: String,
    val airQualityJson: String?,
    val fetchedAtMillis: Long
)

@Entity(tableName = "app_preferences")
data class AppPreferenceEntity(
    @PrimaryKey val key: String,
    val value: String
)
