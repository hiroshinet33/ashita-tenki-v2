package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SouthEast
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.CityPreferencesDataStore
import com.example.model.CityLocation
import com.example.model.ClothingRecommendation
import com.example.model.DailyForecast
import com.example.model.DayComparison
import com.example.model.DayTabView
import com.example.model.OutfitGender
import com.example.model.OutfitStyle
import com.example.model.ThermalSensitivity
import com.example.model.WeatherBundle
import com.example.ui.RainRadarUiState
import com.example.ui.WeatherUiState
import com.example.ui.components.HourlyTempChartCard
import com.example.ui.components.IllustrationSize
import com.example.ui.components.LifeIndicesSection
import com.example.ui.components.OutfitAdvisorCard
import com.example.ui.components.RainRadarCard
import com.example.ui.components.SevenDayForecastCard
import com.example.ui.components.WeatherIllustration
import com.example.ui.components.WebSkyBackdrop
import com.example.ui.components.formatDayLabel
import com.example.ui.components.heroAtmosphereColors
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberLight
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.OnSkyContainer
import com.example.ui.theme.SkyBorder
import com.example.ui.theme.SkyBright
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyInk
import com.example.ui.theme.SkyLight
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SkySoftBg
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import com.example.ui.theme.Slate700
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WeatherHomeScreen(
    uiState: WeatherUiState,
    radarState: RainRadarUiState,
    isLocating: Boolean,
    locationMessage: String?,
    shouldPromptInitialLocation: Boolean,
    onInitialLocationHandled: () -> Unit,
    onOpenCitySearch: () -> Unit,
    onSelectCity: (CityLocation) -> Unit,
    onToggleFavoriteCity: (CityLocation) -> Unit,
    onRequestCurrentLocation: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onSelectDayTab: (DayTabView) -> Unit,
    onSelectDayFromSevenDay: (Int) -> Unit,
    onSelectOutfitStyle: (OutfitStyle) -> Unit,
    onSelectOutfitGender: (OutfitGender) -> Unit,
    onSelectThermalSensitivity: (ThermalSensitivity) -> Unit,
    onToggleRadarPlay: () -> Unit,
    onSelectRadarFrame: (Int) -> Unit,
    onRadarZoomIn: () -> Unit,
    onRadarZoomOut: () -> Unit,
    onSetRadarZoom: (Int) -> Unit,
    onRetryRadar: () -> Unit
) {
    val context = LocalContext.current

    val manualLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onRequestCurrentLocation(true)
        }
    }

    val initialLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onRequestCurrentLocation(false)
        }
    }

    LaunchedEffect(shouldPromptInitialLocation) {
        if (shouldPromptInitialLocation) {
            onInitialLocationHandled()
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                onRequestCurrentLocation(false)
            } else {
                initialLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        }
    }

    val currentCity: CityLocation? = when (uiState) {
        is WeatherUiState.Loading -> uiState.city
        is WeatherUiState.Success -> uiState.bundle.city
        is WeatherUiState.Error -> uiState.city
    }

    val isCurrentFavorite = (uiState as? WeatherUiState.Success)?.isCurrentFavorite == true

    Box(modifier = Modifier.fillMaxSize()) {
        WebSkyBackdrop()
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                StickyBrandHeader(
                    city = currentCity,
                    isCurrentFavorite = isCurrentFavorite,
                    onOpenCitySearch = onOpenCitySearch,
                    onToggleFavorite = { currentCity?.let(onToggleFavoriteCity) }
                )

                val requestLocationWithPerm = {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        onRequestCurrentLocation(true)
                    } else {
                        manualLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                }

                when (uiState) {
                    is WeatherUiState.Loading -> {
                        LoadingSkeletonContent(
                            isLocating = isLocating,
                            locationMessage = locationMessage,
                            onRequestCurrentLocation = requestLocationWithPerm,
                            onOpenCitySearch = onOpenCitySearch
                        )
                    }
                    is WeatherUiState.Error -> {
                        ErrorContent(
                            message = uiState.message,
                            onRetry = onRefresh
                        )
                    }
                    is WeatherUiState.Success -> {
                        WeatherSuccessBody(
                            state = uiState,
                            radarState = radarState,
                            isLocating = isLocating,
                            locationMessage = locationMessage,
                            onOpenCitySearch = onOpenCitySearch,
                            onSelectCity = onSelectCity,
                            onRequestCurrentLocation = requestLocationWithPerm,
                            onRefresh = onRefresh,
                            onSelectDayTab = onSelectDayTab,
                            onSelectDayFromSevenDay = onSelectDayFromSevenDay,
                            onSelectOutfitStyle = onSelectOutfitStyle,
                            onSelectOutfitGender = onSelectOutfitGender,
                            onSelectThermalSensitivity = onSelectThermalSensitivity,
                            onToggleRadarPlay = onToggleRadarPlay,
                            onSelectRadarFrame = onSelectRadarFrame,
                            onRadarZoomIn = onRadarZoomIn,
                            onRadarZoomOut = onRadarZoomOut,
                            onSetRadarZoom = onSetRadarZoom,
                            onRetryRadar = onRetryRadar
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StickyBrandHeader(
    city: CityLocation?,
    isCurrentFavorite: Boolean,
    onOpenCitySearch: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    Surface(
        color = if (isDark) {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
        } else {
            Color.White.copy(alpha = 0.88f)
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Brand Logo + Title
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_brand_logo),
                        contentDescription = null,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }

                // Location Picker Pill + Favorite Star Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = onOpenCitySearch,
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDark) MaterialTheme.colorScheme.surfaceVariant else SkySoftBg,
                        border = BorderStroke(1.dp, if (isDark) MaterialTheme.colorScheme.outline else SkyBorder),
                        modifier = Modifier
                            .widthIn(max = 190.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("city_selector_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (city?.isCurrentLocation == true) {
                                    Icons.Rounded.MyLocation
                                } else {
                                    Icons.Rounded.LocationOn
                                },
                                contentDescription = stringResource(R.string.cd_change_city),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = city?.name ?: "東京",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isDark) Color(0xFFE0F2FE) else SkyInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onToggleFavorite,
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (isCurrentFavorite) {
                                AmberLight.copy(alpha = 0.8f)
                            } else {
                                if (isDark) MaterialTheme.colorScheme.outline else Slate200
                            }
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("favorite_toggle_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = if (isCurrentFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = stringResource(R.string.cd_toggle_favorite),
                                tint = if (isCurrentFavorite) AmberLight else Slate400,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = if (isDark) MaterialTheme.colorScheme.outline else SkyContainer)
        }
    }
}

@Composable
private fun StatusNoticeBanner(
    isLocating: Boolean,
    noticeText: String?,
    onRequestCurrentLocation: () -> Unit,
    onOpenCitySearch: () -> Unit
) {
    if (!isLocating && noticeText.isNullOrBlank()) return
    val isDark = isSystemInDarkTheme()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isDark) MaterialTheme.colorScheme.outline else SkyContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isLocating) "現在地を確認しています…" else noticeText.orEmpty(),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Slate700,
                modifier = Modifier.weight(1f)
            )
            if (!isLocating) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = onRequestCurrentLocation,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "現在地を再取得",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    TextButton(
                        onClick = onOpenCitySearch,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "都市を選ぶ",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayAndQuickCityBar(
    activeTab: DayTabView,
    activeCity: CityLocation,
    favorites: List<CityLocation>,
    isRefreshing: Boolean,
    onSelectDayTab: (DayTabView) -> Unit,
    onSelectCity: (CityLocation) -> Unit,
    onRefresh: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val quickCities = remember(favorites) {
        (favorites.ifEmpty { CityPreferencesDataStore.MAJOR_CITIES.take(4) }).take(5)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Primary Segmented Day Selector + Refresh Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isDark) MaterialTheme.colorScheme.surfaceVariant else SkyContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, if (isDark) MaterialTheme.colorScheme.outline else SkyBorder.copy(alpha = 0.65f)),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DayTabView.entries.forEach { tab ->
                        val active = activeTab == tab
                        Surface(
                            onClick = { onSelectDayTab(tab) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) {
                                if (isDark) Color(0xFF1F385E) else Color.White
                            } else {
                                Color.Transparent
                            },
                            shadowElevation = if (active) 1.dp else 0.dp,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("quick_day_tab_${tab.name}")
                        ) {
                            Text(
                                text = tab.labelJa,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                color = if (active) {
                                    if (isDark) Color(0xFFE0F2FE) else OnSkyContainer
                                } else {
                                    if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Slate600
                                },
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                onClick = onRefresh,
                enabled = !isRefreshing,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (isDark) MaterialTheme.colorScheme.outline else Slate200),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("refresh_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(40.dp)
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh_weather),
                            tint = Slate500,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Quick Favorite / Major City Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(quickCities, key = { it.id }) { city ->
                val isSelected = !activeCity.isCurrentLocation && activeCity.id == city.id
                Surface(
                    onClick = { onSelectCity(city) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else if (isDark) {
                            MaterialTheme.colorScheme.outline
                        } else {
                            Slate200
                        }
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("quick_city_chip_${city.id}")
                ) {
                    Text(
                        text = city.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else if (isDark) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            Slate600
                        },
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherSuccessBody(
    state: WeatherUiState.Success,
    radarState: RainRadarUiState,
    isLocating: Boolean,
    locationMessage: String?,
    onOpenCitySearch: () -> Unit,
    onSelectCity: (CityLocation) -> Unit,
    onRequestCurrentLocation: () -> Unit,
    onRefresh: () -> Unit,
    onSelectDayTab: (DayTabView) -> Unit,
    onSelectDayFromSevenDay: (Int) -> Unit,
    onSelectOutfitStyle: (OutfitStyle) -> Unit,
    onSelectOutfitGender: (OutfitGender) -> Unit,
    onSelectThermalSensitivity: (ThermalSensitivity) -> Unit,
    onToggleRadarPlay: () -> Unit,
    onSelectRadarFrame: (Int) -> Unit,
    onRadarZoomIn: () -> Unit,
    onRadarZoomOut: () -> Unit,
    onSetRadarZoom: (Int) -> Unit,
    onRetryRadar: () -> Unit
) {
    val dayLabelInfo = formatDayLabel(state.selectedDay.dateIso, state.selectedDayIndex)
    val isRainy = state.selectedDay.precipProbMax >= 40 ||
        com.example.model.WeatherCodeInfo.isRainyOrSnowyCode(state.selectedDay.weatherCode)

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 840.dp

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 1120.dp)
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val notice = state.offlineNotice ?: locationMessage
            if (isLocating || !notice.isNullOrBlank()) {
                item {
                    StatusNoticeBanner(
                        isLocating = isLocating,
                        noticeText = notice,
                        onRequestCurrentLocation = onRequestCurrentLocation,
                        onOpenCitySearch = onOpenCitySearch
                    )
                }
            }

            item {
                DayAndQuickCityBar(
                    activeTab = state.activeTab,
                    activeCity = state.bundle.city,
                    favorites = state.favorites,
                    isRefreshing = state.isRefreshing,
                    onSelectDayTab = onSelectDayTab,
                    onSelectCity = onSelectCity,
                    onRefresh = onRefresh
                )
            }

            if (state.activeTab == DayTabView.WEEKLY) {
                if (isWide) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            SevenDayForecastCard(
                                days = state.bundle.days,
                                selectedDayIndex = state.selectedDayIndex,
                                onSelectDay = onSelectDayFromSevenDay,
                                expanded = true,
                                modifier = Modifier.weight(7f)
                            )
                            OutfitAdvisorCard(
                                recommendation = state.clothing,
                                styleMode = state.outfitStyle,
                                onChangeStyleMode = onSelectOutfitStyle,
                                gender = state.outfitGender,
                                onChangeGender = onSelectOutfitGender,
                                sensitivity = state.thermalSensitivity,
                                onChangeSensitivity = onSelectThermalSensitivity,
                                isRainy = isRainy,
                                dayLabel = dayLabelInfo.short,
                                modifier = Modifier.weight(5f)
                            )
                        }
                    }
                } else {
                    item {
                        SevenDayForecastCard(
                            days = state.bundle.days,
                            selectedDayIndex = state.selectedDayIndex,
                            onSelectDay = onSelectDayFromSevenDay,
                            expanded = true
                        )
                    }
                    item {
                        OutfitAdvisorCard(
                            recommendation = state.clothing,
                            styleMode = state.outfitStyle,
                            onChangeStyleMode = onSelectOutfitStyle,
                            gender = state.outfitGender,
                            onChangeGender = onSelectOutfitGender,
                            sensitivity = state.thermalSensitivity,
                            onChangeSensitivity = onSelectThermalSensitivity,
                            isRainy = isRainy,
                            dayLabel = dayLabelInfo.short
                        )
                    }
                }
            } else if (isWide) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            HeroWeatherCard(
                                bundle = state.bundle,
                                selectedDay = state.selectedDay,
                                selectedDayIndex = state.selectedDayIndex,
                                clothing = state.clothing,
                                comparison = state.comparison
                            )
                            OutfitAdvisorCard(
                                recommendation = state.clothing,
                                styleMode = state.outfitStyle,
                                onChangeStyleMode = onSelectOutfitStyle,
                                gender = state.outfitGender,
                                onChangeGender = onSelectOutfitGender,
                                sensitivity = state.thermalSensitivity,
                                onChangeSensitivity = onSelectThermalSensitivity,
                                isRainy = isRainy,
                                dayLabel = dayLabelInfo.short
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            HourlyTempChartCard(hourly = state.selectedDay.hourly)
                            LifeIndicesSection(indices = state.lifeIndices)
                            if (state.activeTab == DayTabView.TODAY) {
                                RainRadarCard(
                                    city = state.bundle.city,
                                    radarState = radarState,
                                    onTogglePlay = onToggleRadarPlay,
                                    onSelectFrame = onSelectRadarFrame,
                                    onZoomIn = onRadarZoomIn,
                                    onZoomOut = onRadarZoomOut,
                                    onSetZoom = onSetRadarZoom,
                                    onRetry = onRetryRadar
                                )
                            }
                            SevenDayForecastCard(
                                days = state.bundle.days,
                                selectedDayIndex = state.selectedDayIndex,
                                onSelectDay = onSelectDayFromSevenDay
                            )
                            if (state.activeTab != DayTabView.TODAY) {
                                RainRadarCard(
                                    city = state.bundle.city,
                                    radarState = radarState,
                                    onTogglePlay = onToggleRadarPlay,
                                    onSelectFrame = onSelectRadarFrame,
                                    onZoomIn = onRadarZoomIn,
                                    onZoomOut = onRadarZoomOut,
                                    onSetZoom = onSetRadarZoom,
                                    onRetry = onRetryRadar
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    HeroWeatherCard(
                        bundle = state.bundle,
                        selectedDay = state.selectedDay,
                        selectedDayIndex = state.selectedDayIndex,
                        clothing = state.clothing,
                        comparison = state.comparison
                    )
                }
                item {
                    OutfitAdvisorCard(
                        recommendation = state.clothing,
                        styleMode = state.outfitStyle,
                        onChangeStyleMode = onSelectOutfitStyle,
                        gender = state.outfitGender,
                        onChangeGender = onSelectOutfitGender,
                        sensitivity = state.thermalSensitivity,
                        onChangeSensitivity = onSelectThermalSensitivity,
                        isRainy = isRainy,
                        dayLabel = dayLabelInfo.short
                    )
                }
                item {
                    HourlyTempChartCard(hourly = state.selectedDay.hourly)
                }
                item {
                    LifeIndicesSection(indices = state.lifeIndices)
                }
                if (state.activeTab == DayTabView.TODAY) {
                    item {
                        RainRadarCard(
                            city = state.bundle.city,
                            radarState = radarState,
                            onTogglePlay = onToggleRadarPlay,
                            onSelectFrame = onSelectRadarFrame,
                            onZoomIn = onRadarZoomIn,
                            onZoomOut = onRadarZoomOut,
                            onSetZoom = onSetRadarZoom,
                            onRetry = onRetryRadar
                        )
                    }
                }
                item {
                    SevenDayForecastCard(
                        days = state.bundle.days,
                        selectedDayIndex = state.selectedDayIndex,
                        onSelectDay = onSelectDayFromSevenDay
                    )
                }
                if (state.activeTab != DayTabView.TODAY) {
                    item {
                        RainRadarCard(
                            city = state.bundle.city,
                            radarState = radarState,
                            onTogglePlay = onToggleRadarPlay,
                            onSelectFrame = onSelectRadarFrame,
                            onZoomIn = onRadarZoomIn,
                            onZoomOut = onRadarZoomOut,
                            onSetZoom = onSetRadarZoom,
                            onRetry = onRetryRadar
                        )
                    }
                }
            }

            item {
                FooterAttribution()
            }
        }
    }
}

@Composable
private fun HeroWeatherCard(
    bundle: WeatherBundle,
    selectedDay: DailyForecast,
    selectedDayIndex: Int,
    clothing: ClothingRecommendation,
    comparison: DayComparison?
) {
    val isDark = isSystemInDarkTheme()
    val info = selectedDay.weatherInfo
    val dayLabel = formatDayLabel(selectedDay.dateIso, selectedDayIndex)
    val gradColors = heroAtmosphereColors(info.atmosphere, isDark)
    val updatedTimeText = remember(bundle.updatedAtMillis) {
        val fmt = SimpleDateFormat("HH:mm", Locale.JAPAN)
        "${fmt.format(Date(bundle.updatedAtMillis))} 更新"
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.9f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_weather_card")
    ) {
        AnimatedContent(
            targetState = selectedDay.dateIso,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "hero_day_transition"
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(colors = gradColors))
                    .padding(20.dp)
            ) {
                // Unboxed quiet metadata header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val regionText = bundle.city.region?.takeIf { it.isNotBlank() && it != bundle.city.name }
                        ?.let { "（$it）" }.orEmpty()
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = dayLabel.full,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isDark) SkyLight else Color(0xFF075985),
                            maxLines = 1
                        )
                        Text(
                            text = "·",
                            style = MaterialTheme.typography.labelMedium,
                            color = Slate400
                        )
                        Text(
                            text = "${bundle.city.name}$regionText",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Slate600,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = updatedTimeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Hero Illustration + Weather Label & Temperatures
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = info.labelJa,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "最高",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Slate500,
                                    modifier = Modifier.padding(bottom = 8.dp, end = 4.dp)
                                )
                                Text(
                                    text = "${selectedDay.tempMax}°",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "/",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Light),
                                color = if (isDark) Slate600 else Color(0xFFCBD5E1),
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "最低",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Slate500,
                                    modifier = Modifier.padding(bottom = 6.dp, end = 4.dp)
                                )
                                Text(
                                    text = "${selectedDay.tempMin}°",
                                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 28.sp),
                                    color = if (isDark) SkyLight else Color(0xFF0369A1),
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                        }

                        if (selectedDayIndex == 0 && bundle.currentTemp != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            val appPart = bundle.currentApparentTemp?.let { " · 体感 ${it}°C" }.orEmpty()
                            Text(
                                text = "現在の気温 ${bundle.currentTemp}°C$appPart",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    WeatherIllustration(
                        weatherCode = selectedDay.weatherCode,
                        size = IllustrationSize.HERO
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = if (isDark) MaterialTheme.colorScheme.outline else SkyBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(14.dp))

                // 4-Metric Weather Strip (2x2 on mobile)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HeroMetricItem(
                            icon = Icons.Rounded.Thermostat,
                            iconTint = AmberAccent,
                            label = "体感温度",
                            value = "${selectedDay.apparentMin}° 〜 ${selectedDay.apparentMax}°",
                            modifier = Modifier.weight(1f)
                        )
                        HeroMetricItem(
                            icon = Icons.Rounded.Air,
                            iconTint = SkyBright,
                            label = "最大風速",
                            value = "${selectedDay.windSpeedMaxMs} m/s",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HeroMetricItem(
                            icon = null,
                            iconTint = Color.Transparent,
                            label = "寒暖差",
                            value = "${clothing.tempRangeDiff}℃",
                            modifier = Modifier.weight(1f)
                        )
                        HeroMetricItem(
                            icon = Icons.Rounded.WaterDrop,
                            iconTint = SkyPrimary,
                            label = "降水確率",
                            value = "${selectedDay.precipProbMax}%",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Embedded Day Comparison Box (Previous day / Yesterday)
                comparison?.let { comp ->
                    Spacer(modifier = Modifier.height(14.dp))
                    val (arrowIcon, arrowTint) = when {
                        comp.maxTempDiff <= -2 -> Icons.Rounded.SouthEast to (if (isDark) SkyLight else SkyPrimary)
                        comp.maxTempDiff >= 2 -> Icons.Rounded.NorthEast to AmberAccent
                        else -> Icons.AutoMirrored.Rounded.ArrowForward to EmeraldAccent
                    }
                    val maxSigned = if (comp.maxTempDiff > 0) "+${comp.maxTempDiff}" else "${comp.maxTempDiff}"
                    val minSigned = if (comp.minTempDiff > 0) "+${comp.minTempDiff}" else "${comp.minTempDiff}"

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isDark) MaterialTheme.colorScheme.surface.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.85f)
                            )
                            .border(
                                1.dp,
                                if (isDark) MaterialTheme.colorScheme.outline else SkyContainer,
                                RoundedCornerShape(16.dp)
                            )
                            .padding(14.dp)
                            .testTag("day_comparison_card")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = arrowIcon,
                                        contentDescription = null,
                                        tint = arrowTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = comp.verdictLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "最高 ${maxSigned}℃ · 最低 ${minSigned}℃",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Slate700
                                )
                            }

                            Text(
                                text = comp.adviceText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            comp.yesterdayDiffSummary?.let { ySummary ->
                                Text(
                                    text = "※ $ySummary",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = if (isDark) SkyLight else Color(0xFF075985)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetricItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    iconTint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Slate500
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun FooterAttribution() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "何着る天気 · 気象データ提供: Open-Meteo",
            style = MaterialTheme.typography.labelSmall,
            color = Slate500
        )
    }
}

@Composable
private fun LoadingSkeletonContent(
    isLocating: Boolean,
    locationMessage: String?,
    onRequestCurrentLocation: () -> Unit,
    onOpenCitySearch: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isLocating || !locationMessage.isNullOrBlank()) {
            StatusNoticeBanner(
                isLocating = isLocating,
                noticeText = locationMessage,
                onRequestCurrentLocation = onRequestCurrentLocation,
                onOpenCitySearch = onOpenCitySearch
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f), RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.loading_weather),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
        )
    }
}

@Composable
private fun ErrorContent(
    message: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(stringResource(R.string.retry))
                }
            }
        }
    }
}
