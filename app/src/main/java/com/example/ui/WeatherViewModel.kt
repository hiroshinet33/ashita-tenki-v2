package com.example.ui

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.CityPreferencesDataStore
import com.example.data.local.LocationHelper
import com.example.data.repository.WeatherRepository
import com.example.domain.ClothingAdvisor
import com.example.model.CityLocation
import com.example.model.ClothingRecommendation
import com.example.model.DailyForecast
import com.example.model.DayComparison
import com.example.model.HourlyForecast
import com.example.model.LifestyleIndices
import com.example.model.OutfitStyle
import com.example.model.RainRadarData
import com.example.model.ThermalSensitivity
import com.example.model.WeatherBundle
import com.example.widget.AshitaTenkiWidget
import com.example.widget.WeatherWidgetSyncWorker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface WeatherUiState {
    data class Loading(val city: CityLocation?) : WeatherUiState

    data class Success(
        val bundle: WeatherBundle,
        val selectedDayOffset: Int,
        val selectedDay: DailyForecast,
        val selectedHourly: List<HourlyForecast>,
        val clothing: ClothingRecommendation,
        val comparison: DayComparison?,
        val lifestyle: LifestyleIndices,
        val outfitStyle: OutfitStyle,
        val thermalSensitivity: ThermalSensitivity,
        val isRefreshing: Boolean = false
    ) : WeatherUiState

    data class Error(
        val city: CityLocation?,
        val message: String
    ) : WeatherUiState
}

data class CitySearchUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val results: List<CityLocation> = emptyList(),
    val searchError: String? = null,
    val savedCities: List<CityLocation> = emptyList(),
    val popularCities: List<CityLocation> = CityPreferencesDataStore.POPULAR_CITIES,
    val isLocating: Boolean = false,
    val locationMessage: String? = null
)

data class RainRadarUiState(
    val isLoading: Boolean = false,
    val radarData: RainRadarData? = null,
    val selectedFrameIndex: Int = 0,
    val isPlaying: Boolean = false,
    val zoomLevel: Int = 8,
    val errorMessage: String? = null
)

class WeatherViewModel(
    private val appContext: Context,
    private val repository: WeatherRepository,
    private val locationHelper: LocationHelper
) : ViewModel() {

    private val _weatherState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading(null))
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    private val _searchState = MutableStateFlow(CitySearchUiState())
    val searchState: StateFlow<CitySearchUiState> = _searchState.asStateFlow()

    private val _radarState = MutableStateFlow(RainRadarUiState())
    val radarState: StateFlow<RainRadarUiState> = _radarState.asStateFlow()

    private val _shouldPromptInitialLocation = MutableStateFlow(false)
    val shouldPromptInitialLocation: StateFlow<Boolean> = _shouldPromptInitialLocation.asStateFlow()

    private var currentCity: CityLocation = CityPreferencesDataStore.DEFAULT_TOKYO
    private var currentBundle: WeatherBundle? = null
    private var selectedDayOffset: Int = 1 // Default to Tomorrow ("明日の天気")
    private var currentStyle: OutfitStyle = OutfitStyle.HOLIDAY_CASUAL
    private var currentSensitivity: ThermalSensitivity = ThermalSensitivity.STANDARD
    private var searchJob: Job? = null
    private var radarPlayJob: Job? = null

    init {
        observeSavedCities()
        observeUserPreferencesAndCity()
        observeInitialLocationPrompt()
        loadRainRadar()
        WeatherWidgetSyncWorker.schedulePeriodic(appContext)
    }

    private fun observeInitialLocationPrompt() {
        viewModelScope.launch {
            repository.hasRequestedInitialLocationFlow.collectLatest { requested ->
                _shouldPromptInitialLocation.value = !requested
            }
        }
    }

    private fun observeSavedCities() {
        viewModelScope.launch {
            repository.savedCitiesFlow.collectLatest { saved ->
                _searchState.update { it.copy(savedCities = saved) }
            }
        }
    }

    private fun observeUserPreferencesAndCity() {
        viewModelScope.launch {
            combine(
                repository.selectedCityFlow,
                repository.outfitStyleFlow,
                repository.thermalSensitivityFlow
            ) { city, style, sensitivity ->
                Triple(city, style, sensitivity)
            }.collectLatest { (city, style, sensitivity) ->
                val cityChanged = currentBundle == null || currentCity.id != city.id ||
                    currentCity.latitude != city.latitude || currentCity.longitude != city.longitude
                val prefsChanged = currentStyle != style || currentSensitivity != sensitivity
                currentCity = city
                currentStyle = style
                currentSensitivity = sensitivity

                if (cityChanged) {
                    loadWeather(city = city, isRefresh = false)
                } else if (prefsChanged) {
                    currentBundle?.let { bundle ->
                        emitSuccess(bundle, isRefreshing = false)
                        syncWidgetSnapshot(bundle)
                    }
                }
            }
        }
    }

    fun markInitialLocationPromptHandled() {
        _shouldPromptInitialLocation.value = false
        viewModelScope.launch {
            repository.markInitialLocationRequested()
        }
    }

    fun refreshWeather() {
        loadWeather(city = currentCity, isRefresh = true)
        loadRainRadar()
    }

    fun selectDayByOffset(dayOffset: Int) {
        val bundle = currentBundle ?: return
        if (bundle.allDailyIncludingYesterday.none { it.dayOffset == dayOffset }) return
        selectedDayOffset = dayOffset
        emitSuccess(bundle, isRefreshing = false)
    }

    fun selectTomorrow() {
        selectDayByOffset(1)
    }

    fun selectCity(city: CityLocation) {
        viewModelScope.launch {
            selectedDayOffset = 1
            repository.selectCity(city)
        }
    }

    fun removeSavedCity(cityId: String) {
        viewModelScope.launch {
            repository.removeSavedCity(cityId)
        }
    }

    fun setOutfitStyle(style: OutfitStyle) {
        viewModelScope.launch {
            repository.setOutfitStyle(style)
        }
    }

    fun setThermalSensitivity(sensitivity: ThermalSensitivity) {
        viewModelScope.launch {
            repository.setThermalSensitivity(sensitivity)
        }
    }

    fun updateSearchQuery(newQuery: String) {
        _searchState.update { it.copy(query = newQuery, searchError = null) }
        searchJob?.cancel()
        val trimmed = newQuery.trim()
        if (trimmed.isEmpty()) {
            _searchState.update { it.copy(isSearching = false, results = emptyList()) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(300)
            _searchState.update { it.copy(isSearching = true, searchError = null) }
            repository.searchCities(trimmed)
                .onSuccess { list ->
                    _searchState.update {
                        it.copy(isSearching = false, results = list, searchError = null)
                    }
                }
                .onFailure {
                    _searchState.update {
                        it.copy(
                            isSearching = false,
                            results = emptyList(),
                            searchError = "地域の検索に失敗しました。通信環境をご確認ください。"
                        )
                    }
                }
        }
    }

    fun fetchCurrentLocationWeather(
        showFailureMessage: Boolean = true,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _searchState.update { it.copy(isLocating = true, locationMessage = null) }
            locationHelper.getCurrentCityLocation()
                .onSuccess { gpsCity ->
                    _searchState.update { it.copy(isLocating = false, locationMessage = null) }
                    selectedDayOffset = 1
                    repository.selectCity(gpsCity)
                    onSuccess()
                }
                .onFailure { err ->
                    _searchState.update {
                        it.copy(
                            isLocating = false,
                            locationMessage = if (showFailureMessage) {
                                err.message ?: "現在地を取得できませんでした。"
                            } else null
                        )
                    }
                }
        }
    }

    fun clearLocationMessage() {
        _searchState.update { it.copy(locationMessage = null) }
    }

    fun loadRainRadar() {
        viewModelScope.launch {
            _radarState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.fetchRainRadar()
                .onSuccess { data ->
                    val defaultIdx = data.frames.indexOfLast { !it.isForecast }
                        .takeIf { it >= 0 } ?: 0
                    _radarState.update {
                        it.copy(
                            isLoading = false,
                            radarData = data,
                            selectedFrameIndex = defaultIdx,
                            errorMessage = null
                        )
                    }
                }
                .onFailure {
                    _radarState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "雨雲レーダーを取得できませんでした"
                        )
                    }
                }
        }
    }

    fun toggleRadarPlay() {
        val current = _radarState.value
        val frames = current.radarData?.frames.orEmpty()
        if (frames.isEmpty()) return

        if (current.isPlaying) {
            radarPlayJob?.cancel()
            _radarState.update { it.copy(isPlaying = false) }
        } else {
            _radarState.update { it.copy(isPlaying = true) }
            radarPlayJob?.cancel()
            radarPlayJob = viewModelScope.launch {
                while (true) {
                    delay(700)
                    _radarState.update { state ->
                        val size = state.radarData?.frames?.size ?: 1
                        val next = (state.selectedFrameIndex + 1) % size.coerceAtLeast(1)
                        state.copy(selectedFrameIndex = next)
                    }
                }
            }
        }
    }

    fun selectRadarFrame(index: Int) {
        val frames = _radarState.value.radarData?.frames.orEmpty()
        if (frames.isEmpty()) return
        radarPlayJob?.cancel()
        _radarState.update {
            it.copy(
                isPlaying = false,
                selectedFrameIndex = index.coerceIn(0, frames.lastIndex)
            )
        }
    }

    fun zoomRadarIn() {
        _radarState.update { it.copy(zoomLevel = (it.zoomLevel + 1).coerceAtMost(11)) }
    }

    fun zoomRadarOut() {
        _radarState.update { it.copy(zoomLevel = (it.zoomLevel - 1).coerceAtLeast(4)) }
    }

    fun setRadarZoom(zoom: Int) {
        _radarState.update { it.copy(zoomLevel = zoom.coerceIn(4, 11)) }
    }

    private fun loadWeather(city: CityLocation, isRefresh: Boolean) {
        viewModelScope.launch {
            val existing = _weatherState.value
            if (isRefresh && existing is WeatherUiState.Success) {
                _weatherState.value = existing.copy(isRefreshing = true)
            } else {
                _weatherState.value = WeatherUiState.Loading(city)
            }

            repository.fetchWeather(city)
                .onSuccess { bundle ->
                    currentBundle = bundle
                    if (bundle.allDailyIncludingYesterday.none { it.dayOffset == selectedDayOffset }) {
                        selectedDayOffset = if (bundle.tomorrow != null) 1 else 0
                    }
                    emitSuccess(bundle, isRefreshing = false)
                    syncWidgetSnapshot(bundle)
                }
                .onFailure {
                    _weatherState.value = WeatherUiState.Error(
                        city = city,
                        message = "天気データの取得に失敗しました。ネットワーク接続を確認して再試行してください。"
                    )
                }
        }
    }

    private fun emitSuccess(bundle: WeatherBundle, isRefreshing: Boolean) {
        val day = bundle.allDailyIncludingYesterday.firstOrNull { it.dayOffset == selectedDayOffset }
            ?: bundle.tomorrow
            ?: bundle.today
            ?: return
        val previousDay = bundle.allDailyIncludingYesterday.firstOrNull {
            it.dayOffset == day.dayOffset - 1
        }
        val hourly = bundle.allHourlyByDay[day.dateIso].orEmpty()
        val clothing = ClothingAdvisor.recommendClothing(
            day = day,
            hourly = hourly,
            style = currentStyle,
            sensitivity = currentSensitivity
        )
        val comparison = ClothingAdvisor.compareWithPreviousDay(
            targetDay = day,
            previousDay = previousDay
        )
        val lifestyle = ClothingAdvisor.buildLifestyleIndices(
            targetDay = day,
            today = bundle.today
        )
        _weatherState.value = WeatherUiState.Success(
            bundle = bundle,
            selectedDayOffset = day.dayOffset,
            selectedDay = day,
            selectedHourly = hourly,
            clothing = clothing,
            comparison = comparison,
            lifestyle = lifestyle,
            outfitStyle = currentStyle,
            thermalSensitivity = currentSensitivity,
            isRefreshing = isRefreshing
        )
    }

    private fun syncWidgetSnapshot(bundle: WeatherBundle) {
        viewModelScope.launch {
            val snapshot = ClothingAdvisor.buildWidgetSnapshot(bundle, currentStyle, currentSensitivity)
            if (snapshot != null) {
                repository.saveWidgetSnapshot(snapshot)
                runCatching { AshitaTenkiWidget().updateAll(appContext) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        radarPlayJob?.cancel()
    }

    class Factory(
        private val appContext: Context,
        private val repository: WeatherRepository,
        private val locationHelper: LocationHelper
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WeatherViewModel(appContext, repository, locationHelper) as T
        }
    }
}
