package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.cloud.CloudSyncRepository
import com.example.data.local.SavedCityEntity
import com.example.data.model.CitySummary
import com.example.data.model.CityWeather
import com.example.data.model.PakistanCities
import com.example.data.model.PakistanCity
import com.example.data.model.TemperatureUnit
import com.example.data.model.WindUnit
import com.example.data.repository.UserPreferences
import com.example.data.repository.WeatherRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MausamTab {
    FORECAST,
    CITIES,
    AIR_AND_TIPS,
    ADVISOR
}

sealed interface ForecastUiState {
    data object Loading : ForecastUiState
    data class Success(val weather: CityWeather) : ForecastUiState
    data class Error(val message: String, val city: PakistanCity) : ForecastUiState
}

data class MausamUiState(
    val activeTab: MausamTab = MausamTab.FORECAST,
    val selectedCity: PakistanCity = PakistanCities.defaultCity(),
    val forecastState: ForecastUiState = ForecastUiState.Loading,
    val isRefreshing: Boolean = false,
    val savedCities: List<SavedCityEntity> = emptyList(),
    val cloudPinnedCityIds: Set<String> = emptySet(),
    val cloudSyncError: String? = null,
    val isBatchLoading: Boolean = false,
    val selectedProvinceFilter: String = "All",
    val searchQuery: String = "",
    val searchResults: List<PakistanCity> = emptyList(),
    val isSearching: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val showPreferencesSheet: Boolean = false
) {
    val pinnedCityIds: Set<String>
        get() = cloudPinnedCityIds.ifEmpty {
            savedCities.filter { it.isPinned }.map { it.id }.toSet()
        }

    val isSelectedCityPinned: Boolean
        get() = selectedCity.id in pinnedCityIds

    val citySummaries: List<CitySummary>
        get() = savedCities.mapNotNull { entity ->
            val temp = entity.lastTempC ?: return@mapNotNull null
            CitySummary(
                city = PakistanCities.findById(entity.id) ?: PakistanCity(
                    id = entity.id,
                    name = entity.name,
                    urduName = entity.urduName,
                    province = entity.province,
                    latitude = entity.latitude,
                    longitude = entity.longitude,
                    region = PakistanCities.inferRegion(entity.province, entity.latitude),
                    isCustom = entity.isCustom
                ),
                temperatureC = temp,
                highC = entity.lastHighC,
                lowC = entity.lastLowC,
                weatherCode = entity.lastWeatherCode ?: 0,
                humidityPercent = entity.lastHumidity ?: 0,
                windSpeedKmh = entity.lastWindKmh ?: 0.0,
                isDay = entity.lastIsDay,
                usAqi = entity.lastAqi
            )
        }
}

class WeatherViewModel(
    private val userId: String,
    private val repository: WeatherRepository,
    private val cloudRepository: CloudSyncRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(MausamUiState())
    val uiState: StateFlow<MausamUiState> = _uiState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureSeededCities()
            val prefs = repository.preferences.first()
            val initialCity = repository.resolveCity(prefs.selectedCityId)
            _uiState.update { it.copy(selectedCity = initialCity, preferences = prefs) }

            launch {
                repository.preferences.collect { updated ->
                    _uiState.update { it.copy(preferences = updated) }
                }
            }
            launch {
                repository.savedCities.collect { cities ->
                    _uiState.update { it.copy(savedCities = cities) }
                }
            }

            // Initialize & observe cloud-synced preferences and pinned cities for signed-in UID
            if (userId.isNotBlank()) {
                launch {
                    cloudRepository.ensureUserPreferences(
                        selectedCityId = initialCity.id,
                        tempUnit = prefs.temperatureUnit,
                        windUnit = prefs.windUnit
                    )
                }
                launch {
                    cloudRepository.observeUserPreferences(userId)
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            val msg = (firestoreError ?: error).message ?: "Cloud sync error"
                            _uiState.update { it.copy(cloudSyncError = msg) }
                        }
                        .collect { cloudPrefs ->
                            if (cloudPrefs != null) {
                                val tempUnit = enumValues<TemperatureUnit>()
                                    .firstOrNull { it.name == cloudPrefs.temperatureUnit }
                                    ?: TemperatureUnit.CELSIUS
                                val windUnit = enumValues<WindUnit>()
                                    .firstOrNull { it.name == cloudPrefs.windUnit }
                                    ?: WindUnit.KMH

                                repository.setTemperatureUnit(tempUnit)
                                repository.setWindUnit(windUnit)

                                _uiState.update {
                                    it.copy(
                                        cloudSyncError = null,
                                        preferences = it.preferences.copy(
                                            selectedCityId = cloudPrefs.selectedCityId,
                                            temperatureUnit = tempUnit,
                                            windUnit = windUnit
                                        )
                                    )
                                }

                                if (cloudPrefs.selectedCityId != _uiState.value.selectedCity.id) {
                                    val resolved = repository.resolveCity(cloudPrefs.selectedCityId)
                                    _uiState.update { it.copy(selectedCity = resolved) }
                                    loadCityForecast(resolved, showLoading = false)
                                }
                            }
                        }
                }
                launch {
                    cloudRepository.observePinnedCities(userId)
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            val msg = (firestoreError ?: error).message ?: "Failed to sync pinned cities"
                            _uiState.update { it.copy(cloudSyncError = msg) }
                        }
                        .collect { pinnedList ->
                            val pinnedIds = pinnedList.map { it.id }.filter { it.isNotBlank() }.toSet()
                            _uiState.update { it.copy(cloudPinnedCityIds = pinnedIds, cloudSyncError = null) }
                        }
                }
            }

            loadCityForecast(initialCity, showLoading = true)
            refreshAllCities()
        }
    }

    fun selectTab(tab: MausamTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectCity(city: PakistanCity, switchToForecast: Boolean = true) {
        viewModelScope.launch {
            repository.setSelectedCity(city)
            _uiState.update {
                it.copy(
                    selectedCity = city,
                    activeTab = if (switchToForecast) MausamTab.FORECAST else it.activeTab,
                    searchQuery = if (switchToForecast) "" else it.searchQuery,
                    searchResults = if (switchToForecast) emptyList() else it.searchResults
                )
            }
            launch {
                val res = cloudRepository.updatePreferences(selectedCityId = city.id)
                res.onFailure { e ->
                    _uiState.update { it.copy(cloudSyncError = e.localizedMessage) }
                }
            }
            loadCityForecast(city, showLoading = true)
        }
    }

    fun selectCityByCoordinates(latitude: Double, longitude: Double) {
        val nearest = repository.findNearestCity(latitude, longitude)
        selectCity(nearest, switchToForecast = true)
        _snackbarEvents.tryEmit("Showing weather for ${nearest.name}")
    }

    fun emitMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun refreshCurrentAndAll() {
        val city = _uiState.value.selectedCity
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            loadCityForecast(city, showLoading = false)
            refreshAllCities()
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }

    fun refreshAllCities() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBatchLoading = true) }
            repository.refreshBatchCitySummaries()
            _uiState.update { it.copy(isBatchLoading = false) }
        }
    }

    fun togglePin(city: PakistanCity) {
        viewModelScope.launch {
            val currentlyPinned = city.id in _uiState.value.pinnedCityIds
            val shouldPin = !currentlyPinned
            repository.togglePinCity(city, shouldPin)

            val cloudResult = if (shouldPin) {
                cloudRepository.pinCity(city)
            } else {
                cloudRepository.unpinCity(city.id)
            }

            cloudResult.fold(
                onSuccess = {
                    _snackbarEvents.tryEmit(
                        if (shouldPin) "${city.name} pinned & synced" else "${city.name} unpinned"
                    )
                },
                onFailure = { err ->
                    _snackbarEvents.tryEmit(
                        err.localizedMessage ?: "Saved locally; cloud sync unavailable."
                    )
                }
            )
        }
    }

    fun setProvinceFilter(filter: String) {
        _uiState.update { it.copy(selectedProvinceFilter = filter) }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(300)
            _uiState.update { it.copy(isSearching = true) }
            val results = repository.searchCitiesInPakistan(query).getOrDefault(emptyList())
            _uiState.update { it.copy(searchResults = results, isSearching = false) }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.update { it.copy(searchQuery = "", searchResults = emptyList(), isSearching = false) }
    }

    fun setTemperatureUnit(unit: TemperatureUnit) {
        viewModelScope.launch {
            repository.setTemperatureUnit(unit)
            cloudRepository.updatePreferences(temperatureUnit = unit).onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Couldn't sync unit preference.")
            }
        }
    }

    fun setWindUnit(unit: WindUnit) {
        viewModelScope.launch {
            repository.setWindUnit(unit)
            cloudRepository.updatePreferences(windUnit = unit).onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Couldn't sync wind preference.")
            }
        }
    }

    fun setPreferencesSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showPreferencesSheet = visible) }
    }

    private suspend fun loadCityForecast(city: PakistanCity, showLoading: Boolean) {
        val cached = repository.getCachedWeather(city)
        if (cached != null) {
            _uiState.update { it.copy(forecastState = ForecastUiState.Success(cached)) }
        } else if (showLoading) {
            _uiState.update { it.copy(forecastState = ForecastUiState.Loading) }
        }

        val result = repository.fetchCityWeather(city)
        result.fold(
            onSuccess = { weather ->
                if (_uiState.value.selectedCity.id == city.id) {
                    _uiState.update { it.copy(forecastState = ForecastUiState.Success(weather)) }
                }
            },
            onFailure = { err ->
                if (cached == null && _uiState.value.selectedCity.id == city.id) {
                    _uiState.update {
                        it.copy(
                            forecastState = ForecastUiState.Error(
                                message = err.message ?: "Unable to reach weather service.",
                                city = city
                            )
                        )
                    }
                } else {
                    _snackbarEvents.tryEmit("Offline — showing last saved forecast for ${city.name}")
                }
            }
        )
    }
}
