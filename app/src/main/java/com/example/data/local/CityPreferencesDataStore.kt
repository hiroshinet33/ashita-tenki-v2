package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CityLocation
import com.example.model.DailyForecast
import com.example.model.HourlyForecast
import com.example.model.OutfitGender
import com.example.model.OutfitStyle
import com.example.model.ThermalSensitivity
import com.example.model.WeatherBundle
import com.example.model.WidgetWeatherSnapshot
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.math.abs

private val Context.cityDataStore: DataStore<Preferences> by preferencesDataStore(name = "city_preferences")

@JsonClass(generateAdapter = true)
data class StoredCityDto(
    val id: String,
    val name: String,
    val region: String? = null,
    val latitude: Double,
    val longitude: Double,
    val isCurrentLocation: Boolean = false
) {
    fun toDomain(): CityLocation = CityLocation(
        id = id,
        name = name,
        region = region,
        latitude = latitude,
        longitude = longitude,
        isCurrentLocation = isCurrentLocation
    )

    companion object {
        fun fromDomain(city: CityLocation): StoredCityDto = StoredCityDto(
            id = city.id,
            name = city.name,
            region = city.region,
            latitude = city.latitude,
            longitude = city.longitude,
            isCurrentLocation = city.isCurrentLocation
        )
    }
}

@JsonClass(generateAdapter = true)
data class StoredHourlyDto(
    val timeIso: String,
    val hour: Int,
    val temperature: Int,
    val apparentTemperature: Int,
    val precipProbability: Int,
    val windSpeed: Double,
    val humidity: Int,
    val weatherCode: Int,
    val isDay: Boolean
) {
    fun toDomain() = HourlyForecast(
        timeIso = timeIso,
        hour = hour,
        temperature = temperature,
        apparentTemperature = apparentTemperature,
        precipProbability = precipProbability,
        windSpeed = windSpeed,
        humidity = humidity,
        weatherCode = weatherCode,
        isDay = isDay
    )

    companion object {
        fun fromDomain(h: HourlyForecast) = StoredHourlyDto(
            timeIso = h.timeIso,
            hour = h.hour,
            temperature = h.temperature,
            apparentTemperature = h.apparentTemperature,
            precipProbability = h.precipProbability,
            windSpeed = h.windSpeed,
            humidity = h.humidity,
            weatherCode = h.weatherCode,
            isDay = h.isDay
        )
    }
}

@JsonClass(generateAdapter = true)
data class StoredDailyDto(
    val dateIso: String,
    val dayOffset: Int,
    val weatherCode: Int,
    val tempMax: Int,
    val tempMin: Int,
    val apparentMax: Int,
    val apparentMin: Int,
    val precipProbMax: Int,
    val windSpeedMaxMs: Double,
    val sunriseIso: String,
    val sunsetIso: String,
    val uvIndexMax: Double,
    val hourly: List<StoredHourlyDto>
) {
    fun toDomain() = DailyForecast(
        dateIso = dateIso,
        dayOffset = dayOffset,
        weatherCode = weatherCode,
        tempMax = tempMax,
        tempMin = tempMin,
        apparentMax = apparentMax,
        apparentMin = apparentMin,
        precipProbMax = precipProbMax,
        windSpeedMaxMs = windSpeedMaxMs,
        sunriseIso = sunriseIso,
        sunsetIso = sunsetIso,
        uvIndexMax = uvIndexMax,
        hourly = hourly.map { it.toDomain() }
    )

    companion object {
        fun fromDomain(d: DailyForecast) = StoredDailyDto(
            dateIso = d.dateIso,
            dayOffset = d.dayOffset,
            weatherCode = d.weatherCode,
            tempMax = d.tempMax,
            tempMin = d.tempMin,
            apparentMax = d.apparentMax,
            apparentMin = d.apparentMin,
            precipProbMax = d.precipProbMax,
            windSpeedMaxMs = d.windSpeedMaxMs,
            sunriseIso = d.sunriseIso,
            sunsetIso = d.sunsetIso,
            uvIndexMax = d.uvIndexMax,
            hourly = d.hourly.map { StoredHourlyDto.fromDomain(it) }
        )
    }
}

@JsonClass(generateAdapter = true)
data class StoredForecastCacheDto(
    val city: StoredCityDto,
    val timezone: String,
    val updatedAtMillis: Long,
    val currentTemp: Int?,
    val currentApparentTemp: Int?,
    val currentHumidity: Int?,
    val currentWindSpeedMs: Double?,
    val currentWeatherCode: Int?,
    val isCurrentDay: Boolean,
    val yesterday: StoredDailyDto?,
    val days: List<StoredDailyDto>
) {
    fun toDomain() = WeatherBundle(
        city = city.toDomain(),
        timezone = timezone,
        updatedAtMillis = updatedAtMillis,
        currentTemp = currentTemp,
        currentApparentTemp = currentApparentTemp,
        currentHumidity = currentHumidity,
        currentWindSpeedMs = currentWindSpeedMs,
        currentWeatherCode = currentWeatherCode,
        isCurrentDay = isCurrentDay,
        yesterday = yesterday?.toDomain(),
        days = days.map { it.toDomain() }
    )

    companion object {
        fun fromDomain(b: WeatherBundle) = StoredForecastCacheDto(
            city = StoredCityDto.fromDomain(b.city),
            timezone = b.timezone,
            updatedAtMillis = b.updatedAtMillis,
            currentTemp = b.currentTemp,
            currentApparentTemp = b.currentApparentTemp,
            currentHumidity = b.currentHumidity,
            currentWindSpeedMs = b.currentWindSpeedMs,
            currentWeatherCode = b.currentWeatherCode,
            isCurrentDay = b.isCurrentDay,
            yesterday = b.yesterday?.let { StoredDailyDto.fromDomain(it) },
            days = b.days.map { StoredDailyDto.fromDomain(it) }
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
    val outerwearLabel: String,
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
        outerwearLabel = outerwearLabel,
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
            outerwearLabel = s.outerwearLabel,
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
    private val forecastCacheAdapter = moshi.adapter(StoredForecastCacheDto::class.java)

    val selectedCityFlow: Flow<CityLocation> = context.cityDataStore.data.map { prefs ->
        val raw = prefs[KEY_SELECTED_CITY]
        runCatching { raw?.let { singleCityAdapter.fromJson(it)?.toDomain() } }
            .getOrNull() ?: DEFAULT_TOKYO
    }

    val savedCitiesFlow: Flow<List<CityLocation>> = context.cityDataStore.data.map { prefs ->
        val raw = prefs[KEY_SAVED_CITIES]
        runCatching {
            raw?.let { cityListAdapter.fromJson(it)?.map { dto -> dto.toDomain() } }
        }.getOrNull() ?: emptyList()
    }

    val outfitStyleFlow: Flow<OutfitStyle> = context.cityDataStore.data.map { prefs ->
        val name = prefs[KEY_OUTFIT_STYLE]
        runCatching { name?.let { OutfitStyle.valueOf(it) } }.getOrNull() ?: OutfitStyle.WORK_SMART
    }

    val outfitGenderFlow: Flow<OutfitGender> = context.cityDataStore.data.map { prefs ->
        val name = prefs[KEY_OUTFIT_GENDER]
        runCatching { name?.let { OutfitGender.valueOf(it) } }.getOrNull() ?: OutfitGender.MALE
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

    suspend fun getCachedForecastOnce(): WeatherBundle? {
        val prefs = context.cityDataStore.data.first()
        val raw = prefs[KEY_FORECAST_CACHE] ?: return null
        return runCatching { forecastCacheAdapter.fromJson(raw)?.toDomain() }.getOrNull()
    }

    suspend fun saveCachedForecast(bundle: WeatherBundle) {
        context.cityDataStore.edit { prefs ->
            prefs[KEY_FORECAST_CACHE] = forecastCacheAdapter.toJson(
                StoredForecastCacheDto.fromDomain(bundle)
            )
        }
    }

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
        }
    }

    suspend fun toggleFavoriteCity(city: CityLocation) {
        context.cityDataStore.edit { prefs ->
            val existing = runCatching {
                prefs[KEY_SAVED_CITIES]?.let { cityListAdapter.fromJson(it) }
            }.getOrNull().orEmpty()

            val exists = existing.any {
                it.id == city.id ||
                    (abs(it.latitude - city.latitude) < 0.02 && abs(it.longitude - city.longitude) < 0.02)
            }

            val updated = if (exists) {
                existing.filterNot {
                    it.id == city.id ||
                        (abs(it.latitude - city.latitude) < 0.02 && abs(it.longitude - city.longitude) < 0.02)
                }
            } else {
                listOf(StoredCityDto.fromDomain(city.copy(isCurrentLocation = false))) + existing
            }
            prefs[KEY_SAVED_CITIES] = cityListAdapter.toJson(updated.take(16))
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

    suspend fun setOutfitGender(gender: OutfitGender) {
        context.cityDataStore.edit { prefs ->
            prefs[KEY_OUTFIT_GENDER] = gender.name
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
        private val KEY_SAVED_CITIES = stringPreferencesKey("saved_cities_v2")
        private val KEY_OUTFIT_STYLE = stringPreferencesKey("outfit_style")
        private val KEY_OUTFIT_GENDER = stringPreferencesKey("outfit_gender")
        private val KEY_THERMAL_SENSITIVITY = stringPreferencesKey("thermal_sensitivity")
        private val KEY_INITIAL_LOCATION_REQUESTED = booleanPreferencesKey("initial_location_requested")
        private val KEY_WIDGET_SNAPSHOT = stringPreferencesKey("widget_snapshot_v2")
        private val KEY_FORECAST_CACHE = stringPreferencesKey("forecast_cache_v1")

        val DEFAULT_TOKYO = CityLocation(
            id = "tokyo",
            name = "東京",
            region = "東京都",
            latitude = 35.6762,
            longitude = 139.6503
        )

        val MAJOR_CITIES = listOf(
            DEFAULT_TOKYO,
            CityLocation("osaka", "大阪", "大阪府", 34.6937, 135.5023),
            CityLocation("sapporo", "札幌", "北海道", 43.0618, 141.3545),
            CityLocation("sendai", "仙台", "宮城県", 38.2682, 140.8694),
            CityLocation("kanazawa", "金沢", "石川県", 36.5613, 136.6562),
            CityLocation("fukuoka", "福岡", "福岡県", 33.5902, 130.4017),
            CityLocation("naha", "那覇", "沖縄県", 26.2124, 127.6809),
            CityLocation("tianjin", "天津", "中国", 39.1352, 117.2010),
            CityLocation("shanghai", "上海", "中国", 31.2304, 121.4737),
            CityLocation("xian", "西安", "中国", 34.3416, 108.9398),
            CityLocation("hongkong", "香港", "香港", 22.3193, 114.1694),
            CityLocation("jakarta", "ジャカルタ", "インドネシア", -6.2088, 106.8456),
            CityLocation("kualalumpur", "クアラルンプール", "マレーシア", 3.1390, 101.6869),
            CityLocation("cebu", "セブ", "フィリピン", 10.3157, 123.8854),
            CityLocation("danang", "ダナン", "ベトナム", 16.0544, 108.2022),
            CityLocation("bishkek", "ビシュケク", "キルギス", 42.8746, 74.5698)
        )
    }
}
