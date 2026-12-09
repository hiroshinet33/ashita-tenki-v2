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
import com.example.model.DayTabView
import com.example.model.LifeIndices
import com.example.model.OutfitGender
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
import kotlin.math.abs

sealed interface WeatherUiState {
    data class Loading(val city: CityLocation?) : WeatherUiState

    data class Success(
        val bundle: WeatherBundle,
        val activeTab: DayTabView,
        val selectedDayIndex: Int,
        val selectedDay: DailyForecast,
        val clothing: ClothingRecommendation,
        val comparison: DayComparison?,
        val lifeIndices: LifeIndices,
        val outfitStyle: OutfitStyle,
        val outfitGender: OutfitGender,
        val thermalSensitivity: ThermalSensitivity,
        val favorites: List<CityLocation>,
        val isCurrentFavorite: Boolean,
        val isRefreshing: Boolean = false,
        val offlineNotice: String? = null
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
    val popularCities: List<CityLocation> = CityPreferencesDataStore.MAJOR_CITIES,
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
    private var selectedDayIndex: Int = 1 // Default to Tomorrow ("明日")
    private var activeTab: DayTabView = DayTabView.TOMORROW
    private var currentStyle: OutfitStyle = OutfitStyle.WORK_SMART
    private var currentGender: OutfitGender = OutfitGender.MALE
    private var currentSensitivity: ThermalSensitivity = ThermalSensitivity.STANDARD
    private var currentFavorites: List<CityLocation> = emptyList()
    private var currentOfflineNotice: String? = null
    private var searchJob: Job? = null
    private var radarPlayJob: Job? = null

    init {
        loadCachedForecastFast()
        observeSavedCities()
        observeUserPreferencesAndCity()
        observeInitialLocationPrompt()
        loadRainRadar()
        WeatherWidgetSyncWorker.schedulePeriodic(appContext)
    }

    private fun loadCachedForecastFast() {
        viewModelScope.launch {
            val cached = repository.getCachedForecast()
            if (cached != null && currentBundle == null) {
                currentBundle = cached
                currentCity = cached.city
                emitSuccess(cached, isRefreshing = true)
            }
        }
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
                currentFavorites = saved
                _searchState.update { it.copy(savedCities = saved) }
                currentBundle?.let { bundle ->
                    emitSuccess(bundle, isRefreshing = (_weatherState.value as? WeatherUiState.Success)?.isRefreshing == true)
                }
            }
        }
    }

    private fun observeUserPreferencesAndCity() {
        viewModelScope.launch {
            combine(
                repository.selectedCityFlow,
                repository.outfitStyleFlow,
                repository.outfitGenderFlow,
                repository.thermalSensitivityFlow
            ) { city, style, gender, sensitivity ->
                listOf(city, style, gender, sensitivity)
            }.collectLatest { values ->
                val city = values[0] as CityLocation
                val style = values[1] as OutfitStyle
                val gender = values[2] as OutfitGender
                val sensitivity = values[3] as ThermalSensitivity

                val cityChanged = currentBundle == null || currentCity.id != city.id ||
                    abs(currentCity.latitude - city.latitude) > 0.005 ||
                    abs(currentCity.longitude - city.longitude) > 0.005
                val prefsChanged = currentStyle != style ||
                    currentGender != gender ||
                    currentSensitivity != sensitivity

                currentCity = city
                currentStyle = style
                currentGender = gender
                currentSensitivity = sensitivity

                if (cityChanged) {
                    loadWeather(city = city, isRefresh = currentBundle != null)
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

    fun selectDayTab(tab: DayTabView) {
        val bundle = currentBundle ?: return
        activeTab = tab
        when (tab) {
            DayTabView.TODAY -> selectedDayIndex = 0
            DayTabView.TOMORROW -> selectedDayIndex = if (bundle.days.size > 1) 1 else 0
            DayTabView.DAY_AFTER -> selectedDayIndex = if (bundle.days.size > 2) 2 else bundle.days.lastIndex.coerceAtLeast(0)
            DayTabView.WEEKLY -> Unit
        }
        emitSuccess(bundle, isRefreshing = false)
    }

    fun selectDayFromSevenDay(index: Int) {
        val bundle = currentBundle ?: return
        if (index !in bundle.days.indices) return
        selectedDayIndex = index
        activeTab = when (index) {
            0 -> DayTabView.TODAY
            1 -> DayTabView.TOMORROW
            2 -> DayTabView.DAY_AFTER
            else -> DayTabView.WEEKLY
        }
        emitSuccess(bundle, isRefreshing = false)
    }

    fun selectTomorrow() {
        selectDayTab(DayTabView.TOMORROW)
    }

    fun selectCity(city: CityLocation) {
        viewModelScope.launch {
            activeTab = DayTabView.TOMORROW
            selectedDayIndex = 1
            repository.selectCity(city)
        }
    }

    fun toggleFavoriteCity(city: CityLocation) {
        viewModelScope.launch {
            repository.toggleFavoriteCity(city)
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

    fun setOutfitGender(gender: OutfitGender) {
        viewModelScope.launch {
            repository.setOutfitGender(gender)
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
                            searchError = "検索に失敗しました。通信環境をご確認ください。"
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
                    activeTab = DayTabView.TOMORROW
                    selectedDayIndex = 1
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
                        .takeIf { it >= 0 } ?: (data.frames.lastIndex.coerceAtLeast(0))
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
                            errorMessage = "雨雲レーダーデータを取得できませんでした。"
                        )
                    }
                }
        }
    }

    fun toggleRadarPlay() {
        val current = _radarState.value
        val frames = current.radarData?.frames.orEmpty()
        if (frames.size <= 1) return

        if (current.isPlaying) {
            radarPlayJob?.cancel()
            _radarState.update { it.copy(isPlaying = false) }
        } else {
            _radarState.update { it.copy(isPlaying = true) }
            radarPlayJob?.cancel()
            radarPlayJob = viewModelScope.launch {
                while (true) {
                    delay(650)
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
                    currentOfflineNotice = null
                    if (selectedDayIndex !in bundle.days.indices) {
                        selectedDayIndex = if (bundle.days.size > 1) 1 else 0
                    }
                    emitSuccess(bundle, isRefreshing = false)
                    syncWidgetSnapshot(bundle)
                }
                .onFailure {
                    val cached = currentBundle ?: repository.getCachedForecast()
                    if (cached != null) {
                        currentBundle = cached
                        currentOfflineNotice = "最新の予報を取得できなかったため、保存済みのデータを表示しています。"
                        emitSuccess(cached, isRefreshing = false)
                    } else {
                        _weatherState.value = WeatherUiState.Error(
                            city = city,
                            message = "天気データを取得できませんでした。通信環境をご確認のうえ再試行してください。"
                        )
                    }
                }
        }
    }

    private fun emitSuccess(bundle: WeatherBundle, isRefreshing: Boolean) {
        val day = bundle.days.getOrNull(selectedDayIndex) ?: bundle.days.firstOrNull() ?: return
        val clothing = ClothingAdvisor.buildOutfitRecommendation(
            day = day,
            style = currentStyle,
            sensitivity = currentSensitivity,
            gender = currentGender,
            location = bundle.city
        )
        val comparison = ClothingAdvisor.buildDayComparison(
            targetDay = day,
            selectedDayIndex = selectedDayIndex,
            allDays = bundle.days,
            yesterday = bundle.yesterday
        )
        val lifeIndices = ClothingAdvisor.computeLifeIndices(day)
        val isFav = currentFavorites.any {
            it.id == bundle.city.id ||
                (abs(it.latitude - bundle.city.latitude) < 0.02 && abs(it.longitude - bundle.city.longitude) < 0.02)
        }

        _weatherState.value = WeatherUiState.Success(
            bundle = bundle,
            activeTab = activeTab,
            selectedDayIndex = selectedDayIndex,
            selectedDay = day,
            clothing = clothing,
            comparison = comparison,
            lifeIndices = lifeIndices,
            outfitStyle = currentStyle,
            outfitGender = currentGender,
            thermalSensitivity = currentSensitivity,
            favorites = currentFavorites,
            isCurrentFavorite = isFav,
            isRefreshing = isRefreshing,
            offlineNotice = currentOfflineNotice
        )
    }

    private fun syncWidgetSnapshot(bundle: WeatherBundle) {
        viewModelScope.launch {
            val snapshot = ClothingAdvisor.buildWidgetSnapshot(
                bundle = bundle,
                style = currentStyle,
                sensitivity = currentSensitivity,
                gender = currentGender
            )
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
