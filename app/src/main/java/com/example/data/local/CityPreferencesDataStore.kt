package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CityLocation
import com.example.model.OutfitStyle
import com.example.model.ThermalSensitivity
import com.example.model.WidgetWeatherSnapshot
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.cityDataStore: DataStore<Preferences> by preferencesDataStore(name = "city_preferences")

@JsonClass(generateAdapter = true)
data class StoredCityDto(
    val id: String,
    val name: String,
    val admin1: String? = null,
    val country: String? = null,
    val latitude: Double,
    val longitude: Double,
    val isCurrentLocation: Boolean = false
) {
    fun toDomain(): CityLocation = CityLocation(
        id = id,
        name = name,
        admin1 = admin1,
        country = country,
        latitude = latitude,
        longitude = longitude,
        isCurrentLocation = isCurrentLocation
    )

    companion object {
        fun fromDomain(city: CityLocation): StoredCityDto = StoredCityDto(
            id = city.id,
            name = city.name,
            admin1 = city.admin1,
            country = city.country,
            latitude = city.latitude,
            longitude = city.longitude,
            isCurrentLocation = city.isCurrentLocation
        )
    }
}

@JsonClass(generateAdapter = true)
data class StoredWidgetSnapshotDto(
    val cityName: String,
    val isCurrentLocation: Boolean,
    val tomorrowDateLabel: String,
    val weatherLabel: String,
    val weatherCategoryName: String,
    val tempMax: Int,
    val tempMin: Int,
    val precipProbMax: Int,
    val comparisonSummary: String,
    val outerwearBadge: String,
    val styleLabel: String,
    val updatedTimeLabel: String
) {
    fun toDomain() = WidgetWeatherSnapshot(
        cityName = cityName,
        isCurrentLocation = isCurrentLocation,
        tomorrowDateLabel = tomorrowDateLabel,
        weatherLabel = weatherLabel,
        weatherCategoryName = weatherCategoryName,
        tempMax = tempMax,
        tempMin = tempMin,
        precipProbMax = precipProbMax,
        comparisonSummary = comparisonSummary,
        outerwearBadge = outerwearBadge,
        styleLabel = styleLabel,
        updatedTimeLabel = updatedTimeLabel
    )

    companion object {
        fun fromDomain(s: WidgetWeatherSnapshot) = StoredWidgetSnapshotDto(
            cityName = s.cityName,
            isCurrentLocation = s.isCurrentLocation,
            tomorrowDateLabel = s.tomorrowDateLabel,
            weatherLabel = s.weatherLabel,
            weatherCategoryName = s.weatherCategoryName,
            tempMax = s.tempMax,
            tempMin = s.tempMin,
            precipProbMax = s.precipProbMax,
            comparisonSummary = s.comparisonSummary,
            outerwearBadge = s.outerwearBadge,
            styleLabel = s.styleLabel,
            updatedTimeLabel = s.updatedTimeLabel
        )
    }
}

class CityPreferencesDataStore(private val context: Context) {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val singleCityAdapter = moshi.adapter(StoredCityDto::class.java)
    private val cityListType = Types.newParameterizedType(List::class.java, StoredCityDto::class.java)
    private val cityListAdapter = moshi.adapter<List<StoredCityDto>>(cityListType)
    private val widgetSnapshotAdapter = moshi.adapter(StoredWidgetSnapshotDto::class.java)

    val selectedCityFlow: Flow<CityLocation> = context.cityDataStore.data.map { prefs ->
        val raw = prefs[KEY_SELECTED_CITY]
        runCatching { raw?.let { singleCityAdapter.fromJson(it)?.toDomain() } }
            .getOrNull() ?: DEFAULT_TOKYO
    }

    val savedCitiesFlow: Flow<List<CityLocation>> = context.cityDataStore.data.map { prefs ->
        val raw = prefs[KEY_SAVED_CITIES]
        runCatching {
            raw?.let { cityListAdapter.fromJson(it)?.map { dto -> dto.toDomain() } }
        }.getOrNull() ?: listOf(DEFAULT_TOKYO)
    }

    val outfitStyleFlow: Flow<OutfitStyle> = context.cityDataStore.data.map { prefs ->
        val name = prefs[KEY_OUTFIT_STYLE]
        runCatching { name?.let { OutfitStyle.valueOf(it) } }.getOrNull() ?: OutfitStyle.HOLIDAY_CASUAL
    }

    val thermalSensitivityFlow: Flow<ThermalSensitivity> = context.cityDataStore.data.map { prefs ->
        val name = prefs[KEY_THERMAL_SENSITIVITY]
        runCatching { name?.let { ThermalSensitivity.valueOf(it) } }.getOrNull()
            ?: ThermalSensitivity.STANDARD
    }

    val hasRequestedInitialLocationFlow: Flow<Boolean> = context.cityDataStore.data.map { prefs ->
        prefs[KEY_INITIAL_LOCATION_REQUESTED] ?: false
    }

    val widgetSnapshotFlow: Flow<WidgetWeatherSnapshot?> = context.cityDataStore.data.map { prefs ->
        val raw = prefs[KEY_WIDGET_SNAPSHOT]
        runCatching { raw?.let { widgetSnapshotAdapter.fromJson(it)?.toDomain() } }.getOrNull()
    }

    suspend fun getWidgetSnapshotOnce(): WidgetWeatherSnapshot? = widgetSnapshotFlow.first()

    suspend fun saveWidgetSnapshot(snapshot: WidgetWeatherSnapshot) {
        context.cityDataStore.edit { prefs ->
            prefs[KEY_WIDGET_SNAPSHOT] = widgetSnapshotAdapter.toJson(
                StoredWidgetSnapshotDto.fromDomain(snapshot)
            )
        }
    }

    suspend fun selectCity(city: CityLocation) {
        context.cityDataStore.edit { prefs ->
            prefs[KEY_SELECTED_CITY] = singleCityAdapter.toJson(StoredCityDto.fromDomain(city))
            if (!city.isCurrentLocation) {
                val existing = runCatching {
                    prefs[KEY_SAVED_CITIES]?.let { cityListAdapter.fromJson(it) }
                }.getOrNull().orEmpty()
                val updated = listOf(StoredCityDto.fromDomain(city)) +
                    existing.filterNot { it.id == city.id }
                prefs[KEY_SAVED_CITIES] = cityListAdapter.toJson(updated.take(12))
            }
        }
    }

    suspend fun removeSavedCity(cityId: String) {
        context.cityDataStore.edit { prefs ->
            val existing = runCatching {
                prefs[KEY_SAVED_CITIES]?.let { cityListAdapter.fromJson(it) }
            }.getOrNull().orEmpty()
            val updated = existing.filterNot { it.id == cityId }
            prefs[KEY_SAVED_CITIES] = cityListAdapter.toJson(updated)
        }
    }

    suspend fun setOutfitStyle(style: OutfitStyle) {
        context.cityDataStore.edit { prefs ->
            prefs[KEY_OUTFIT_STYLE] = style.name
        }
    }

    suspend fun setThermalSensitivity(sensitivity: ThermalSensitivity) {
        context.cityDataStore.edit { prefs ->
            prefs[KEY_THERMAL_SENSITIVITY] = sensitivity.name
        }
    }

    suspend fun markInitialLocationRequested() {
        context.cityDataStore.edit { prefs ->
            prefs[KEY_INITIAL_LOCATION_REQUESTED] = true
        }
    }

    companion object {
        private val KEY_SELECTED_CITY = stringPreferencesKey("selected_city")
        private val KEY_SAVED_CITIES = stringPreferencesKey("saved_cities")
        private val KEY_OUTFIT_STYLE = stringPreferencesKey("outfit_style")
        private val KEY_THERMAL_SENSITIVITY = stringPreferencesKey("thermal_sensitivity")
        private val KEY_INITIAL_LOCATION_REQUESTED = booleanPreferencesKey("initial_location_requested")
        private val KEY_WIDGET_SNAPSHOT = stringPreferencesKey("widget_snapshot")

        val DEFAULT_TOKYO = CityLocation(
            id = "tokyo_1850147",
            name = "東京",
            admin1 = "東京都",
            country = "日本",
            latitude = 35.6895,
            longitude = 139.6917
        )

        val POPULAR_CITIES = listOf(
            DEFAULT_TOKYO,
            CityLocation("osaka_1853909", "大阪", "大阪府", "日本", 34.6937, 135.5023),
            CityLocation("nagoya_1856057", "名古屋", "愛知県", "日本", 35.1815, 136.9066),
            CityLocation("sapporo_2128295", "札幌", "北海道", "日本", 43.0618, 141.3545),
            CityLocation("fukuoka_1863967", "福岡", "福岡県", "日本", 33.5902, 130.4017),
            CityLocation("sendai_2111149", "仙台", "宮城県", "日本", 38.2682, 140.8694),
            CityLocation("kanazawa_1860243", "金沢", "石川県", "日本", 36.5613, 136.6562),
            CityLocation("naha_1856035", "那覇", "沖縄県", "日本", 26.2124, 127.6809),
            CityLocation("shanghai_1796236", "上海", "上海市", "中国", 31.2304, 121.4737),
            CityLocation("hongkong_1819729", "香港", null, "香港", 22.3193, 114.1694),
            CityLocation("jakarta_1642911", "ジャカルタ", "ジャカルタ特別州", "インドネシア", -6.2088, 106.8456),
            CityLocation("bishkek_1528675", "ビシュケク", null, "キルギス", 42.8746, 74.5698)
        )
    }
}
