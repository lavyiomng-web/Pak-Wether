package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MausamDao {
    @Query("SELECT * FROM saved_cities ORDER BY isPinned DESC, name ASC")
    fun observeSavedCities(): Flow<List<SavedCityEntity>>

    @Query("SELECT * FROM saved_cities WHERE id = :id LIMIT 1")
    suspend fun getSavedCityById(id: String): SavedCityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedCity(city: SavedCityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedCities(cities: List<SavedCityEntity>)

    @Query("UPDATE saved_cities SET isPinned = :isPinned WHERE id = :cityId")
    suspend fun updatePinned(cityId: String, isPinned: Boolean)

    @Query("SELECT * FROM cached_forecasts WHERE cityId = :cityId LIMIT 1")
    suspend fun getCachedForecast(cityId: String): CachedForecastEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedForecast(cache: CachedForecastEntity)

    @Query("SELECT * FROM app_preferences")
    fun observePreferences(): Flow<List<AppPreferenceEntity>>

    @Query("SELECT value FROM app_preferences WHERE key = :key LIMIT 1")
    suspend fun getPreference(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreference(pref: AppPreferenceEntity)
}
