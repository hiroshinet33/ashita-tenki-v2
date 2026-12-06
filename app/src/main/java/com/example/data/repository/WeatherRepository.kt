package com.example.data.repository

import com.example.data.local.CityPreferencesDataStore
import com.example.data.remote.OpenMeteoForecastApi
import com.example.data.remote.OpenMeteoForecastResponse
import com.example.data.remote.OpenMeteoGeocodingApi
import com.example.data.remote.RainViewerApi
import com.example.model.CityLocation
import com.example.model.DailyForecast
import com.example.model.HourlyForecast
import com.example.model.OutfitStyle
import com.example.model.RainRadarData
import com.example.model.RainRadarFrame
import com.example.model.ThermalSensitivity
import com.example.model.WeatherBundle
import com.example.model.WidgetWeatherSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class WeatherRepository(
    private val forecastApi: OpenMeteoForecastApi,
    private val geocodingApi: OpenMeteoGeocodingApi,
    private val rainViewerApi: RainViewerApi,
    private val cityPreferences: CityPreferencesDataStore
) {
    val selectedCityFlow: Flow<CityLocation> = cityPreferences.selectedCityFlow
    val savedCitiesFlow: Flow<List<CityLocation>> = cityPreferences.savedCitiesFlow
    val outfitStyleFlow: Flow<OutfitStyle> = cityPreferences.outfitStyleFlow
    val thermalSensitivityFlow: Flow<ThermalSensitivity> = cityPreferences.thermalSensitivityFlow
    val hasRequestedInitialLocationFlow: Flow<Boolean> = cityPreferences.hasRequestedInitialLocationFlow

    suspend fun selectCity(city: CityLocation) {
        cityPreferences.selectCity(city)
    }

    suspend fun removeSavedCity(cityId: String) {
        cityPreferences.removeSavedCity(cityId)
    }

    suspend fun setOutfitStyle(style: OutfitStyle) {
        cityPreferences.setOutfitStyle(style)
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

    suspend fun fetchWeather(city: CityLocation): Result<WeatherBundle> = withContext(Dispatchers.IO) {
        runCatching {
            val response = forecastApi.getForecast(
                latitude = city.latitude,
                longitude = city.longitude
            )
            mapResponseToBundle(city, response)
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
                CityLocation(
                    id = "geo_${dto.id}",
                    name = dto.name,
                    admin1 = dto.admin1,
                    country = dto.country,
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
        val dailyDto = response.daily
        val dailyList = if (dailyDto != null) {
            dailyDto.time.indices.map { i ->
                // past_days=1 puts yesterday at index 0, today at index 1, tomorrow at index 2
                val offset = i - 1
                DailyForecast(
                    dateIso = dailyDto.time[i],
                    dayOffset = offset,
                    weatherCode = dailyDto.weatherCode.getOrNull(i) ?: 2,
                    tempMax = dailyDto.temperature2mMax.getOrNull(i) ?: 18.0,
                    tempMin = dailyDto.temperature2mMin.getOrNull(i) ?: 10.0,
                    apparentMax = dailyDto.apparentTemperatureMax.getOrNull(i)
                        ?: (dailyDto.temperature2mMax.getOrNull(i) ?: 18.0),
                    apparentMin = dailyDto.apparentTemperatureMin.getOrNull(i)
                        ?: (dailyDto.temperature2mMin.getOrNull(i) ?: 10.0),
                    sunriseIso = dailyDto.sunrise.getOrNull(i).orEmpty(),
                    sunsetIso = dailyDto.sunset.getOrNull(i).orEmpty(),
                    uvIndexMax = dailyDto.uvIndexMax.getOrNull(i) ?: 3.0,
                    precipSum = dailyDto.precipitationSum.getOrNull(i) ?: 0.0,
                    precipProbMax = dailyDto.precipitationProbabilityMax.getOrNull(i) ?: 0,
                    windSpeedMaxMs = dailyDto.windSpeed10mMax.getOrNull(i) ?: 2.5
                )
            }
        } else {
            emptyList()
        }

        val hourlyDto = response.hourly
        val hourlyByDay = mutableMapOf<String, MutableList<HourlyForecast>>()
        if (hourlyDto != null) {
            hourlyDto.time.indices.forEach { i ->
                val timeStr = hourlyDto.time[i]
                val datePart = timeStr.substringBefore('T')
                val hourPart = timeStr.substringAfter('T', "00:00").substringBefore(':').toIntOrNull() ?: 0
                val item = HourlyForecast(
                    timeIso = timeStr,
                    hour = hourPart,
                    temperature = hourlyDto.temperature2m.getOrNull(i) ?: 15.0,
                    precipProbability = hourlyDto.precipitationProbability.getOrNull(i) ?: 0,
                    weatherCode = hourlyDto.weatherCode.getOrNull(i) ?: 2,
                    isDay = (hourlyDto.isDay.getOrNull(i) ?: 1) == 1
                )
                hourlyByDay.getOrPut(datePart) { mutableListOf() }.add(item)
            }
        }

        val current = response.current
        val todayFallback = dailyList.firstOrNull { it.dayOffset == 0 } ?: dailyList.firstOrNull()

        return WeatherBundle(
            city = city,
            currentTemp = current?.temperature2m ?: (todayFallback?.tempMax ?: 15.0),
            currentApparentTemp = current?.apparentTemperature ?: (current?.temperature2m ?: 15.0),
            currentHumidity = current?.relativeHumidity2m ?: 55,
            currentWindSpeedMs = current?.windSpeed10m ?: 2.0,
            currentWeatherCode = current?.weatherCode ?: (todayFallback?.weatherCode ?: 2),
            isCurrentDay = (current?.isDay ?: 1) == 1,
            allDailyIncludingYesterday = dailyList,
            allHourlyByDay = hourlyByDay,
            fetchedAtMillis = System.currentTimeMillis()
        )
    }
}
