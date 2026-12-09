package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.CityLocation
import com.example.ui.CitySearchUiState
import com.example.ui.components.WebSkyBackdrop
import com.example.ui.theme.AmberLight
import com.example.ui.theme.SkyBorder
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyInk
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SkySoftBg
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate700
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitySearchScreen(
    searchState: CitySearchUiState,
    activeCity: CityLocation?,
    onQueryChange: (String) -> Unit,
    onSelectCity: (CityLocation) -> Unit,
    onToggleFavorite: (CityLocation) -> Unit,
    onUseCurrentLocation: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val isDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUseCurrentLocation()
        }
    }

    fun isFavorite(loc: CityLocation): Boolean {
        return searchState.savedCities.any {
            it.id == loc.id ||
                (abs(it.latitude - loc.latitude) < 0.02 && abs(it.longitude - loc.longitude) < 0.02)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WebSkyBackdrop()
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.search_city_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (isDark) {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                        } else {
                            Color.White.copy(alpha = 0.85f)
                        }
                    )
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = searchState.query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = if (isDark) MaterialTheme.colorScheme.surface else Color(0xFFF8FAFC),
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = if (isDark) MaterialTheme.colorScheme.outline else Slate200
                            ),
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.search_city_hint),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = Slate400
                                )
                            },
                            trailingIcon = {
                                if (searchState.query.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onQueryChange("") },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.cd_clear_search)
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("city_search_input")
                        )
                    }

                    // GPS Current Location Action Card
                    item {
                        Surface(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    onUseCurrentLocation()
                                } else {
                                    permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isDark) Color(0xFF172F4F) else SkySoftBg,
                            border = BorderStroke(1.dp, if (isDark) MaterialTheme.colorScheme.outline else SkyBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("use_gps_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(SkyPrimary)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MyLocation,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = if (searchState.isLocating) {
                                                "現在地を取得しています…"
                                            } else {
                                                stringResource(R.string.use_current_location)
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isDark) Color(0xFFE0F2FE) else SkyInk
                                        )
                                        Text(
                                            text = "GPS・位置情報を使って自動設定",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1)
                                        )
                                    }
                                }
                                if (searchState.isLocating) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            }
                        }

                        searchState.locationMessage?.let { msg ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    // Search Results (when query is entered)
                    if (searchState.query.isNotBlank()) {
                        item {
                            Text(
                                text = stringResource(R.string.search_results_title),
                                style = MaterialTheme.typography.labelMedium,
                                color = Slate500
                            )
                        }

                        if (searchState.isSearching) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 20.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                }
                            }
                        } else if (searchState.searchError != null) {
                            item {
                                Text(
                                    text = searchState.searchError,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        } else if (searchState.results.isEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.no_search_results),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            item {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f))
                                ) {
                                    Column {
                                        searchState.results.forEachIndexed { idx, city ->
                                            val starred = isFavorite(city)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onSelectCity(city) }
                                                    .minimumInteractiveComponentSize()
                                                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                                                    .testTag("city_row_${city.id}"),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.LocationOn,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = city.name,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if (city.displaySubtitle.isNotBlank()) {
                                                        Text(
                                                            text = city.displaySubtitle,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Slate500
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { onToggleFavorite(city) },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        imageVector = if (starred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                        contentDescription = stringResource(R.string.cd_toggle_favorite),
                                                        tint = if (starred) AmberLight else Slate400
                                                    )
                                                }
                                            }
                                            if (idx < searchState.results.lastIndex) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Saved Favorites Section
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "お気に入り登録（${searchState.savedCities.size}件）",
                                style = MaterialTheme.typography.labelMedium,
                                color = Slate500
                            )
                            if (searchState.savedCities.isEmpty()) {
                                Text(
                                    text = "よく確認する都市の星マークを押してお気に入りに保存できます。",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Slate500
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    searchState.savedCities.forEach { city ->
                                        val isCurrent = activeCity != null &&
                                            !activeCity.isCurrentLocation &&
                                            activeCity.id == city.id
                                        FavoriteCityRowCard(
                                            city = city,
                                            isCurrent = isCurrent,
                                            isDark = isDark,
                                            onSelect = { onSelectCity(city) },
                                            onToggleFavorite = { onToggleFavorite(city) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 16 Major Cities Quick Select Grid
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.popular_cities_title),
                                style = MaterialTheme.typography.labelMedium,
                                color = Slate500
                            )
                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val cols = if (maxWidth >= 480.dp) 3 else 2
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    searchState.popularCities.chunked(cols).forEach { rowCities ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowCities.forEach { city ->
                                                val isSelected = activeCity != null &&
                                                    !activeCity.isCurrentLocation &&
                                                    activeCity.id == city.id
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
                                                        .weight(1f)
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("popular_city_${city.name}")
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 11.dp)
                                                    ) {
                                                        Text(
                                                            text = city.name,
                                                            style = MaterialTheme.typography.labelLarge.copy(
                                                                fontWeight = FontWeight.Medium
                                                            ),
                                                            color = if (isSelected) {
                                                                MaterialTheme.colorScheme.onPrimary
                                                            } else if (isDark) {
                                                                MaterialTheme.colorScheme.onSurface
                                                            } else {
                                                                Slate700
                                                            },
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            repeat(cols - rowCities.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteCityRowCard(
    city: CityLocation,
    isCurrent: Boolean,
    isDark: Boolean,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Surface(
        onClick = onSelect,
        shape = RoundedCornerShape(16.dp),
        color = when {
            isCurrent && isDark -> Color(0xFF172F4F)
            isCurrent -> SkySoftBg
            isDark -> MaterialTheme.colorScheme.surface
            else -> Color(0xFFF8FAFC)
        },
        border = BorderStroke(
            1.dp,
            if (isCurrent) SkyBorder else if (isDark) MaterialTheme.colorScheme.outline else Slate200
        ),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("city_row_${city.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = city.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (city.displaySubtitle.isNotBlank()) {
                    Text(
                        text = city.displaySubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate500,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = stringResource(R.string.cd_remove_saved_city),
                    tint = AmberLight
                )
            }
        }
    }
}
