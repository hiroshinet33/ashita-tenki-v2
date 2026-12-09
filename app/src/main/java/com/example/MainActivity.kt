package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.local.CityPreferencesDataStore
import com.example.data.local.LocationHelper
import com.example.data.remote.NetworkModule
import com.example.data.repository.WeatherRepository
import com.example.ui.WeatherUiState
import com.example.ui.WeatherViewModel
import com.example.ui.screens.CitySearchScreen
import com.example.ui.screens.WeatherHomeScreen
import com.example.ui.theme.AshitaTenkiTheme
import com.example.widget.AshitaTenkiWidget

const val ROUTE_HOME = "home"
const val ROUTE_CITY_SEARCH = "city_search"

class MainActivity : ComponentActivity() {

    private var activeViewModel: WeatherViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = WeatherRepository(
            forecastApi = NetworkModule.forecastApi,
            geocodingApi = NetworkModule.geocodingApi,
            rainViewerApi = NetworkModule.rainViewerApi,
            cityPreferences = CityPreferencesDataStore(applicationContext)
        )
        val locationHelper = LocationHelper(applicationContext)
        val factory = WeatherViewModel.Factory(applicationContext, repository, locationHelper)
        val openedFromWidgetTomorrow = intent?.getBooleanExtra(
            AshitaTenkiWidget.PARAM_OPEN_TOMORROW.name,
            false
        ) == true

        setContent {
            AshitaTenkiTheme {
                val navController = rememberNavController()
                val viewModel: WeatherViewModel = viewModel(factory = factory)
                activeViewModel = viewModel

                val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
                val searchState by viewModel.searchState.collectAsStateWithLifecycle()
                val radarState by viewModel.radarState.collectAsStateWithLifecycle()
                val shouldPromptInitialLocation by viewModel.shouldPromptInitialLocation.collectAsStateWithLifecycle()

                LaunchedEffect(openedFromWidgetTomorrow) {
                    if (openedFromWidgetTomorrow) {
                        viewModel.selectTomorrow()
                    }
                }

                val activeCity = when (val s = weatherState) {
                    is WeatherUiState.Loading -> s.city
                    is WeatherUiState.Success -> s.bundle.city
                    is WeatherUiState.Error -> s.city
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME
                ) {
                    composable(ROUTE_HOME) {
                        WeatherHomeScreen(
                            uiState = weatherState,
                            radarState = radarState,
                            isLocating = searchState.isLocating,
                            locationMessage = searchState.locationMessage,
                            shouldPromptInitialLocation = shouldPromptInitialLocation,
                            onInitialLocationHandled = { viewModel.markInitialLocationPromptHandled() },
                            onOpenCitySearch = { navController.navigate(ROUTE_CITY_SEARCH) },
                            onSelectCity = { city -> viewModel.selectCity(city) },
                            onToggleFavoriteCity = { city -> viewModel.toggleFavoriteCity(city) },
                            onRequestCurrentLocation = { showError ->
                                viewModel.fetchCurrentLocationWeather(showFailureMessage = showError)
                            },
                            onRefresh = { viewModel.refreshWeather() },
                            onSelectDayTab = { tab -> viewModel.selectDayTab(tab) },
                            onSelectDayFromSevenDay = { index -> viewModel.selectDayFromSevenDay(index) },
                            onSelectOutfitStyle = { style -> viewModel.setOutfitStyle(style) },
                            onSelectOutfitGender = { gender -> viewModel.setOutfitGender(gender) },
                            onSelectThermalSensitivity = { sens -> viewModel.setThermalSensitivity(sens) },
                            onToggleRadarPlay = { viewModel.toggleRadarPlay() },
                            onSelectRadarFrame = { idx -> viewModel.selectRadarFrame(idx) },
                            onRadarZoomIn = { viewModel.zoomRadarIn() },
                            onRadarZoomOut = { viewModel.zoomRadarOut() },
                            onSetRadarZoom = { z -> viewModel.setRadarZoom(z) },
                            onRetryRadar = { viewModel.loadRainRadar() }
                        )
                    }
                    composable(ROUTE_CITY_SEARCH) {
                        CitySearchScreen(
                            searchState = searchState,
                            activeCity = activeCity,
                            onQueryChange = { viewModel.updateSearchQuery(it) },
                            onSelectCity = { city ->
                                viewModel.selectCity(city)
                                navController.popBackStack()
                            },
                            onToggleFavorite = { city -> viewModel.toggleFavoriteCity(city) },
                            onUseCurrentLocation = {
                                viewModel.fetchCurrentLocationWeather(
                                    showFailureMessage = true,
                                    onSuccess = { navController.popBackStack() }
                                )
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val openTomorrow = intent.getBooleanExtra(
            AshitaTenkiWidget.PARAM_OPEN_TOMORROW.name,
            false
        )
        if (openTomorrow) {
            activeViewModel?.selectTomorrow()
        }
    }
}
