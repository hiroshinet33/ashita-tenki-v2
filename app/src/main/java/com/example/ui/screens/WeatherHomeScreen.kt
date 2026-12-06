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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.CityLocation
import com.example.model.ClothingRecommendation
import com.example.model.DailyForecast
import com.example.model.DayComparison
import com.example.model.HourlyForecast
import com.example.model.LifestyleIndices
import com.example.model.OutfitStyle
import com.example.model.ThermalComparisonLevel
import com.example.model.ThermalSensitivity
import com.example.model.WeatherBundle
import com.example.model.WeatherCodeInfo
import com.example.ui.RainRadarUiState
import com.example.ui.WeatherUiState
import com.example.ui.components.HourlyTemperatureCurve
import com.example.ui.components.RainRadarCard
import com.example.ui.components.SunlitSkyBackdrop
import com.example.ui.components.WeatherConditionIcon
import com.example.ui.components.formatJapaneseDayTitle
import com.example.ui.components.formatShortDayLabel
import com.example.ui.components.formatSunTime
import com.example.ui.components.heroBannerResFor
import com.example.ui.components.outerwearColors
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WeatherHomeScreen(
    uiState: WeatherUiState,
    radarState: RainRadarUiState,
    locationMessage: String?,
    shouldPromptInitialLocation: Boolean,
    onInitialLocationHandled: () -> Unit,
    onOpenCitySearch: () -> Unit,
    onRequestCurrentLocation: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onSelectDayOffset: (Int) -> Unit,
    onSelectOutfitStyle: (OutfitStyle) -> Unit,
    onSelectThermalSensitivity: (ThermalSensitivity) -> Unit,
    onToggleRadarPlay: () -> Unit,
    onSelectRadarFrame: (Int) -> Unit,
    onRadarZoomIn: () -> Unit,
    onRadarZoomOut: () -> Unit,
    onSetRadarZoom: (Int) -> Unit,
    onRetryRadar: () -> Unit,
    onDismissLocationMessage: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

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

    LaunchedEffect(locationMessage) {
        if (!locationMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(locationMessage)
            onDismissLocationMessage()
        }
    }

    val currentCity: CityLocation? = when (uiState) {
        is WeatherUiState.Loading -> uiState.city
        is WeatherUiState.Success -> uiState.bundle.city
        is WeatherUiState.Error -> uiState.city
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SunlitSkyBackdrop()
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.navigationBarsPadding()
                )
            }
        ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
        ) {
            WeatherTopHeader(
                city = currentCity,
                isRefreshing = (uiState as? WeatherUiState.Success)?.isRefreshing == true,
                onOpenCitySearch = onOpenCitySearch,
                onCurrentLocationClick = {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        onRequestCurrentLocation(true)
                    } else {
                        manualLocationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                },
                onRefresh = onRefresh
            )

            when (uiState) {
                is WeatherUiState.Loading -> {
                    LoadingStateView(modifier = Modifier.fillMaxSize())
                }
                is WeatherUiState.Error -> {
                    ErrorStateView(
                        message = uiState.message,
                        onRetry = onRefresh,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                is WeatherUiState.Success -> {
                    WeatherContentBody(
                        state = uiState,
                        radarState = radarState,
                        onSelectDayOffset = onSelectDayOffset,
                        onSelectOutfitStyle = onSelectOutfitStyle,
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
private fun WeatherTopHeader(
    city: CityLocation?,
    isRefreshing: Boolean,
    onOpenCitySearch: () -> Unit,
    onCurrentLocationClick: () -> Unit,
    onRefresh: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            onClick = onOpenCitySearch,
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            shadowElevation = 2.dp,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("city_selector_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = stringResource(R.string.cd_change_city),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = city?.name ?: "地域を選択",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!city?.admin1.isNullOrBlank() && city?.admin1 != city?.name) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = city?.admin1.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onCurrentLocationClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("current_location_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MyLocation,
                    contentDescription = stringResource(R.string.cd_current_location),
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("refresh_button")
            ) {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh_weather),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherContentBody(
    state: WeatherUiState.Success,
    radarState: RainRadarUiState,
    onSelectDayOffset: (Int) -> Unit,
    onSelectOutfitStyle: (OutfitStyle) -> Unit,
    onSelectThermalSensitivity: (ThermalSensitivity) -> Unit,
    onToggleRadarPlay: () -> Unit,
    onSelectRadarFrame: (Int) -> Unit,
    onRadarZoomIn: () -> Unit,
    onRadarZoomOut: () -> Unit,
    onSetRadarZoom: (Int) -> Unit,
    onRetryRadar: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 720.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .widthIn(max = 1040.dp)
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        DayQuickToggleBar(
                            selectedDayOffset = state.selectedDayOffset,
                            onSelectDayOffset = onSelectDayOffset
                        )
                    }
                    item {
                        TomorrowHeroCard(
                            bundle = state.bundle,
                            day = state.selectedDay,
                            lifestyle = state.lifestyle
                        )
                    }
                    state.comparison?.let { comp ->
                        item {
                            DayComparisonCard(comparison = comp)
                        }
                    }
                    item {
                        ClothingAdviceCard(
                            clothing = state.clothing,
                            dayOffset = state.selectedDayOffset,
                            selectedStyle = state.outfitStyle,
                            selectedSensitivity = state.thermalSensitivity,
                            onSelectOutfitStyle = onSelectOutfitStyle,
                            onSelectThermalSensitivity = onSelectThermalSensitivity
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        HourlyForecastCard(
                            hourly = state.selectedHourly,
                            dayOffset = state.selectedDayOffset
                        )
                    }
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
                    item {
                        LifestyleIndicesSection(
                            day = state.selectedDay,
                            lifestyle = state.lifestyle
                        )
                    }
                    item {
                        WeeklyForecastCard(
                            daily = state.bundle.forecastDays,
                            selectedDayOffset = state.selectedDayOffset,
                            onSelectDayOffset = onSelectDayOffset
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    DayQuickToggleBar(
                        selectedDayOffset = state.selectedDayOffset,
                        onSelectDayOffset = onSelectDayOffset
                    )
                }
                item {
                    TomorrowHeroCard(
                        bundle = state.bundle,
                        day = state.selectedDay,
                        lifestyle = state.lifestyle
                    )
                }
                state.comparison?.let { comp ->
                    item {
                        DayComparisonCard(comparison = comp)
                    }
                }
                item {
                    ClothingAdviceCard(
                        clothing = state.clothing,
                        dayOffset = state.selectedDayOffset,
                        selectedStyle = state.outfitStyle,
                        selectedSensitivity = state.thermalSensitivity,
                        onSelectOutfitStyle = onSelectOutfitStyle,
                        onSelectThermalSensitivity = onSelectThermalSensitivity
                    )
                }
                item {
                    HourlyForecastCard(
                        hourly = state.selectedHourly,
                        dayOffset = state.selectedDayOffset
                    )
                }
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
                item {
                    LifestyleIndicesSection(
                        day = state.selectedDay,
                        lifestyle = state.lifestyle
                    )
                }
                item {
                    WeeklyForecastCard(
                        daily = state.bundle.forecastDays,
                        selectedDayOffset = state.selectedDayOffset,
                        onSelectDayOffset = onSelectDayOffset
                    )
                }
            }
        }
    }
}

@Composable
private fun DayQuickToggleBar(
    selectedDayOffset: Int,
    onSelectDayOffset: (Int) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val options = listOf(1 to "明日の天気", 0 to "今日", 2 to "明後日")
        options.forEach { (offset, label) ->
            val selected = selectedDayOffset == offset
            Surface(
                onClick = { onSelectDayOffset(offset) },
                shape = RoundedCornerShape(22.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.84f)
                },
                shadowElevation = if (selected) 3.dp else 1.dp,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("quick_day_tab_$offset")
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
private fun TomorrowHeroCard(
    bundle: WeatherBundle,
    day: DailyForecast,
    lifestyle: LifestyleIndices
) {
    val info = day.weatherInfo
    val bannerRes = heroBannerResFor(info.category)
    val cardSurface = MaterialTheme.colorScheme.surface

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = cardSurface.copy(alpha = 0.96f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_weather_card")
    ) {
        AnimatedContent(
            targetState = day.dateIso,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "hero_day_transition"
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Bright, unobstructed sky & sunlight illustration window
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                ) {
                    Image(
                        painter = painterResource(id = bannerRes),
                        contentDescription = stringResource(R.string.cd_weather_illustration),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Gentle mist fade only at the bottom edge into the card body
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        cardSurface.copy(alpha = 0.72f),
                                        cardSurface.copy(alpha = 0.96f)
                                    )
                                )
                            )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                            shape = RoundedCornerShape(16.dp),
                            shadowElevation = 2.dp
                        ) {
                            Text(
                                text = formatJapaneseDayTitle(day.dateIso, day.dayOffset),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                            shape = RoundedCornerShape(16.dp),
                            shadowElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WaterDrop,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "降水確率 ${day.precipProbMax}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 22.dp, end = 22.dp, bottom = 22.dp)
                ) {
                    Text(
                        text = lifestyle.verdictHeadline,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = lifestyle.verdictSubtext,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${day.tempMax.roundToInt()}°",
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.padding(bottom = 10.dp)) {
                                Text(
                                    text = "最高 ${day.tempMax.roundToInt()}°C",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "最低 ${day.tempMin.roundToInt()}°C",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    WeatherConditionIcon(
                                        weatherCode = day.weatherCode,
                                        size = 40.dp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = info.labelJa,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val currentInfo = WeatherCodeInfo.fromWmoCode(bundle.currentWeatherCode)
                            Text(
                                text = "現在: ${bundle.currentTemp.roundToInt()}°C・${currentInfo.labelJa}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "湿度 ${bundle.currentHumidity}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayComparisonCard(comparison: DayComparison) {
    val (accentBg, accentFg, icon) = when (comparison.level) {
        ThermalComparisonLevel.MUCH_COLDER,
        ThermalComparisonLevel.SLIGHTLY_COLDER ->
            Triple(Color(0xFFE0F2FE), Color(0xFF0369A1), Icons.Rounded.AcUnit)
        ThermalComparisonLevel.SAME ->
            Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant, Icons.Rounded.CompareArrows)
        ThermalComparisonLevel.SLIGHTLY_WARMER,
        ThermalComparisonLevel.MUCH_WARMER ->
            Triple(Color(0xFFFEF3C7), Color(0xFFB45309), Icons.Rounded.WbSunny)
    }

    val maxDiffInt = comparison.maxTempDiff.roundToInt()
    val minDiffInt = comparison.minTempDiff.roundToInt()
    val maxDiffText = if (maxDiffInt >= 0) "+${maxDiffInt}°C" else "${maxDiffInt}°C"
    val minDiffText = if (minDiffInt >= 0) "+${minDiffInt}°C" else "${minDiffInt}°C"

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("day_comparison_card")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = accentBg,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentFg,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = comparison.headline,
                            style = MaterialTheme.typography.labelLarge,
                            color = accentFg
                        )
                    }
                }

                Text(
                    text = "${comparison.previousDayLabel}との差",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "最高気温差",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = maxDiffText,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "最低気温差",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = minDiffText,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = comparison.adjustmentAdvice,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClothingAdviceCard(
    clothing: ClothingRecommendation,
    dayOffset: Int,
    selectedStyle: OutfitStyle,
    selectedSensitivity: ThermalSensitivity,
    onSelectOutfitStyle: (OutfitStyle) -> Unit,
    onSelectThermalSensitivity: (ThermalSensitivity) -> Unit
) {
    val (badgeBg, badgeFg) = outerwearColors(clothing.outerwearLevel)
    val dayTitlePrefix = when (dayOffset) {
        0 -> "今日の服装・上着アドバイス"
        1 -> "明日の服装・上着アドバイス"
        else -> "この日の服装・上着アドバイス"
    }

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("clothing_advice_card")
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Checkroom,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = dayTitlePrefix,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Style Switcher: 仕事（きれいめ）／休日（カジュアル）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutfitStyle.entries.forEach { style ->
                    val isSelected = selectedStyle == style
                    Surface(
                        onClick = { onSelectOutfitStyle(style) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("style_toggle_${style.name}")
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = style.labelJa,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Thermal Sensitivity Switcher: 寒がり(-3℃) / 標準 / 暑がり(+3℃)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThermalSensitivity.entries.forEach { sensitivity ->
                    val isSelected = selectedSensitivity == sensitivity
                    Surface(
                        onClick = { onSelectThermalSensitivity(sensitivity) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("sensitivity_toggle_${sensitivity.name}")
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = sensitivity.labelJa,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onSecondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Outerwear necessity badge
            Surface(
                color = badgeBg,
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = clothing.outerwearBadge,
                    style = MaterialTheme.typography.labelLarge,
                    color = badgeFg,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = clothing.headline,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = clothing.detailAdvice,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            clothing.diurnalSwingNote?.let { swingNote ->
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Thermostat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = swingNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "おすすめアイテム",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                clothing.recommendedItems.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = item,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                clothing.essentials.forEach { tag ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "時間帯別の体感と服装目安",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                clothing.timeBlockOutfits.forEach { slot ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = slot.periodLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = slot.timeRangeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            slot.weatherCode?.let { code ->
                                WeatherConditionIcon(weatherCode = code, size = 22.dp)
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            Text(
                                text = slot.temperature?.let { "${it.roundToInt()}°" } ?: "--°",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = slot.advice,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HourlyForecastCard(
    hourly: List<HourlyForecast>,
    dayOffset: Int
) {
    val title = when (dayOffset) {
        0 -> "今日の時間ごとの推移"
        1 -> "明日の時間ごとの推移"
        else -> "時間ごとの推移"
    }

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(vertical = 18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (hourly.isNotEmpty()) {
                HourlyTemperatureCurve(
                    hourly = hourly,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))

                val keySlots = hourly.filter { it.hour % 3 == 0 }.ifEmpty { hourly }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(keySlots, key = { it.timeIso }) { item ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${item.hour}時",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                WeatherConditionIcon(weatherCode = item.weatherCode, size = 24.dp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${item.temperature.roundToInt()}°",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${item.precipProbability}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "時間帯別データは利用できません",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
    }
}

@Composable
private fun LifestyleIndicesSection(
    day: DailyForecast,
    lifestyle: LifestyleIndices
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.lifestyle_section_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricInfoTile(
                icon = Icons.Rounded.Umbrella,
                iconTint = if (lifestyle.umbrellaRequired) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.primary
                },
                label = "傘の必要度",
                headline = lifestyle.umbrellaTitle,
                detail = lifestyle.umbrellaDetail,
                modifier = Modifier.weight(1f)
            )
            MetricInfoTile(
                icon = Icons.Rounded.LocalLaundryService,
                iconTint = MaterialTheme.colorScheme.secondary,
                label = "洗濯アドバイス",
                headline = lifestyle.laundryTitle,
                detail = lifestyle.laundryDetail,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val windDisplay = String.format(Locale.JAPAN, "%.1f m/s", day.windSpeedMaxMs)
            MetricInfoTile(
                icon = Icons.Rounded.Air,
                iconTint = MaterialTheme.colorScheme.primary,
                label = "最大風速・UV",
                headline = windDisplay,
                detail = "UV指数 最大 ${day.uvIndexMax.roundToInt()} / 降水量 ${String.format(Locale.JAPAN, "%.1f", day.precipSum)}mm",
                modifier = Modifier.weight(1f)
            )
            MetricInfoTile(
                icon = Icons.Rounded.WbTwilight,
                iconTint = MaterialTheme.colorScheme.secondary,
                label = "日の出・日の入",
                headline = "${formatSunTime(day.sunriseIso)} / ${formatSunTime(day.sunsetIso)}",
                detail = "体感温度 ${day.apparentMin.roundToInt()}°〜${day.apparentMax.roundToInt()}°C",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MetricInfoTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    headline: String,
    detail: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = headline,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WeeklyForecastCard(
    daily: List<DailyForecast>,
    selectedDayOffset: Int,
    onSelectDayOffset: (Int) -> Unit
) {
    if (daily.isEmpty()) return
    val weekMin = daily.minOf { it.tempMin }
    val weekMax = daily.maxOf { it.tempMax }
    val totalSpan = (weekMax - weekMin).coerceAtLeast(1.0)

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.weekly_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "タップで詳細と服装を表示",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            daily.forEach { item ->
                val isSelected = item.dayOffset == selectedDayOffset
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        Color.Transparent
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectDayOffset(item.dayOffset) }
                        .minimumInteractiveComponentSize()
                        .testTag("day_row_${item.dayOffset}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatShortDayLabel(item.dateIso, item.dayOffset),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.width(72.dp)
                        )

                        WeatherConditionIcon(weatherCode = item.weatherCode, size = 24.dp)

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "${item.precipProbMax}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.width(34.dp)
                        )

                        Text(
                            text = "${item.tempMin.roundToInt()}°",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(32.dp)
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            val startFrac = ((item.tempMin - weekMin) / totalSpan).toFloat().coerceIn(0f, 0.9f)
                            val endFrac = ((item.tempMax - weekMin) / totalSpan).toFloat().coerceIn(startFrac + 0.08f, 1f)
                            Row(modifier = Modifier.fillMaxSize()) {
                                if (startFrac > 0.01f) {
                                    Spacer(modifier = Modifier.weight(startFrac))
                                }
                                Box(
                                    modifier = Modifier
                                        .weight((endFrac - startFrac).coerceAtLeast(0.08f))
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color(0xFF38BDF8),
                                                    Color(0xFFF59E0B)
                                                )
                                            )
                                        )
                                )
                                val tail = (1f - endFrac)
                                if (tail > 0.01f) {
                                    Spacer(modifier = Modifier.weight(tail))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "${item.tempMax.roundToInt()}°",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.width(32.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingStateView(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.loading_weather),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .width(160.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}

@Composable
private fun ErrorStateView(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.error_loading_weather),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("retry_button")
                ) {
                    Text(text = stringResource(R.string.retry))
                }
            }
        }
    }
}
