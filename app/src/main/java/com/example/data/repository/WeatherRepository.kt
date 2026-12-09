package com.example.data.repository

import com.example.data.local.CityPreferencesDataStore
import com.example.data.remote.OpenMeteoForecastApi
import com.example.data.remote.OpenMeteoForecastResponse
import com.example.data.remote.OpenMeteoGeocodingApi
import com.example.data.remote.RainViewerApi
import com.example.model.CityLocation
import com.example.model.DailyForecast
import com.example.model.HourlyForecast
import com.example.model.OutfitGender
import com.example.model.OutfitStyle
import com.example.model.RainRadarData
import com.example.model.RainRadarFrame
import com.example.model.ThermalSensitivity
import com.example.model.WeatherBundle
import com.example.model.WidgetWeatherSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlin.math.round
import kotlin.math.roundToInt

class WeatherRepository(
    private val forecastApi: OpenMeteoForecastApi,
    private val geocodingApi: OpenMeteoGeocodingApi,
    private val rainViewerApi: RainViewerApi,
    private val cityPreferences: CityPreferencesDataStore
) {
    val selectedCityFlow: Flow<CityLocation> = cityPreferences.selectedCityFlow
    val savedCitiesFlow: Flow<List<CityLocation>> = cityPreferences.savedCitiesFlow
    val outfitStyleFlow: Flow<OutfitStyle> = cityPreferences.outfitStyleFlow
    val outfitGenderFlow: Flow<OutfitGender> = cityPreferences.outfitGenderFlow
    val thermalSensitivityFlow: Flow<ThermalSensitivity> = cityPreferences.thermalSensitivityFlow
    val hasRequestedInitialLocationFlow: Flow<Boolean> = cityPreferences.hasRequestedInitialLocationFlow

    suspend fun selectCity(city: CityLocation) {
        cityPreferences.selectCity(city)
    }

    suspend fun toggleFavoriteCity(city: CityLocation) {
        cityPreferences.toggleFavoriteCity(city)
    }

    suspend fun removeSavedCity(cityId: String) {
        cityPreferences.removeSavedCity(cityId)
    }

    suspend fun setOutfitStyle(style: OutfitStyle) {
        cityPreferences.setOutfitStyle(style)
    }

    suspend fun setOutfitGender(gender: OutfitGender) {
        cityPreferences.setOutfitGender(gender)
    }

    suspend fun setThermalSensitivity(sensitivity: ThermalSensitivity) {
        cityPreferences.setThermalSensitivity(sensitivity)
    }

    suspend fun markInitialLocationRequested() {
        cityPreferences.markInitialLocationRequested()
    }

    suspend fun saveWidgetSnapshot(snapshot: WidgetWeatherSnapshot) {
        cityPreferences.saveWidgetSnapshot(snapshot)
    }

    suspend fun getCachedForecast(): WeatherBundle? = withContext(Dispatchers.IO) {
        cityPreferences.getCachedForecastOnce()
    }

    suspend fun fetchWeather(city: CityLocation): Result<WeatherBundle> = withContext(Dispatchers.IO) {
        runCatching {
            val response = forecastApi.getForecast(
                latitude = city.latitude,
                longitude = city.longitude
            )
            val bundle = mapResponseToBundle(city, response)
            cityPreferences.saveCachedForecast(bundle)
            bundle
        }
    }

    suspend fun fetchRainRadar(): Result<RainRadarData> = withContext(Dispatchers.IO) {
        runCatching {
            val response = rainViewerApi.getWeatherMaps()
            val past = response.radar?.past.orEmpty().map {
                RainRadarFrame(timestampSec = it.time, path = it.path, isForecast = false)
            }
            val nowcast = response.radar?.nowcast.orEmpty().map {
                RainRadarFrame(timestampSec = it.time, path = it.path, isForecast = true)
            }
            RainRadarData(
                host = response.host.trimEnd('/'),
                frames = past + nowcast
            )
        }
    }

    suspend fun searchCities(query: String): Result<List<CityLocation>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext Result.success(emptyList())
        runCatching {
            val response = geocodingApi.searchCities(query = trimmed)
            response.results.orEmpty().map { dto ->
                val region = listOfNotNull(
                    dto.admin1?.takeIf { it.isNotBlank() },
                    dto.country?.takeIf { it.isNotBlank() }
                ).distinct().joinToString(" · ").ifBlank { null }

                CityLocation(
                    id = "geo_${dto.id}",
                    name = dto.name,
                    region = region,
                    latitude = dto.latitude,
                    longitude = dto.longitude
                )
            }
        }
    }

    private fun mapResponseToBundle(
        city: CityLocation,
        response: OpenMeteoForecastResponse
    ): WeatherBundle {
        val hourlyDto = response.hourly
        val hourlyByDate = mutableMapOf<String, MutableList<HourlyForecast>>()
        if (hourlyDto != null) {
            hourlyDto.time.indices.forEach { i ->
                val timeStr = hourlyDto.time[i]
                val datePart = timeStr.substringBefore('T')
                val hourPart = timeStr.substringAfter('T', "00:00")
                    .substringBefore(':').toIntOrNull() ?: 0
                val temp = (hourlyDto.temperature2m.getOrNull(i) ?: 15.0).roundToInt()
                val appTemp = (hourlyDto.apparentTemperature.getOrNull(i)
                    ?: hourlyDto.temperature2m.getOrNull(i) ?: 15.0).roundToInt()
                val wind = ((hourlyDto.windSpeed10m.getOrNull(i) ?: 2.0) * 10.0).roundToInt() / 10.0

                val item = HourlyForecast(
                    timeIso = timeStr,
                    hour = hourPart,
                    temperature = temp,
                    apparentTemperature = appTemp,
                    precipProbability = hourlyDto.precipitationProbability.getOrNull(i) ?: 0,
                    windSpeed = wind,
                    humidity = hourlyDto.relativeHumidity2m.getOrNull(i) ?: 55,
                    weatherCode = hourlyDto.weatherCode.getOrNull(i) ?: 2,
                    isDay = (hourlyDto.isDay.getOrNull(i) ?: 1) == 1
                )
                hourlyByDate.getOrPut(datePart) { mutableListOf() }.add(item)
            }
        }

        val dailyDto = response.daily
        val allDaily = if (dailyDto != null) {
            val hasYesterday = dailyDto.time.size > 7
            dailyDto.time.indices.map { i ->
                val offset = if (hasYesterday) i - 1 else i
                val dateStr = dailyDto.time[i]
                val tMax = (dailyDto.temperature2mMax.getOrNull(i) ?: 18.0).roundToInt()
                val tMin = (dailyDto.temperature2mMin.getOrNull(i) ?: 10.0).roundToInt()
                val aMax = (dailyDto.apparentTemperatureMax.getOrNull(i)
                    ?: dailyDto.temperature2mMax.getOrNull(i) ?: 18.0).roundToInt()
                val aMin = (dailyDto.apparentTemperatureMin.getOrNull(i)
                    ?: dailyDto.temperature2mMin.getOrNull(i) ?: 10.0).roundToInt()
                val windMax = ((dailyDto.windSpeed10mMax.getOrNull(i) ?: 2.5) * 10.0).roundToInt() / 10.0
                val uv = round((dailyDto.uvIndexMax.getOrNull(i) ?: 3.0) * 10.0) / 10.0

                DailyForecast(
                    dateIso = dateStr,
                    dayOffset = offset,
                    weatherCode = dailyDto.weatherCode.getOrNull(i) ?: 2,
                    tempMax = tMax,
                    tempMin = tMin,
                    apparentMax = aMax,
                    apparentMin = aMin,
                    precipProbMax = dailyDto.precipitationProbabilityMax.getOrNull(i) ?: 0,
                    windSpeedMaxMs = windMax,
                    sunriseIso = dailyDto.sunrise.getOrNull(i).orEmpty(),
                    sunsetIso = dailyDto.sunset.getOrNull(i).orEmpty(),
                    uvIndexMax = uv,
                    hourly = hourlyByDate[dateStr].orEmpty()
                )
            }
        } else {
            emptyList()
        }

        val yesterday = allDaily.firstOrNull { it.dayOffset == -1 }
        val days = allDaily.filter { it.dayOffset >= 0 }
        val current = response.current

        return WeatherBundle(
            city = city,
            timezone = response.timezone ?: "Asia/Tokyo",
            updatedAtMillis = System.currentTimeMillis(),
            currentTemp = current?.temperature2m?.roundToInt(),
            currentApparentTemp = current?.apparentTemperature?.roundToInt(),
            currentHumidity = current?.relativeHumidity2m,
            currentWindSpeedMs = current?.windSpeed10m?.let { (it * 10.0).roundToInt() / 10.0 },
            currentWeatherCode = current?.weatherCode,
            isCurrentDay = (current?.isDay ?: 1) == 1,
            yesterday = yesterday,
            days = days
        )
    }
}
