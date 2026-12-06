package com.example.model

enum class WeatherCategory {
    SUNNY,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    RAIN,
    SNOW,
    THUNDERSTORM
}

enum class WeatherCodeInfo(
    val labelJa: String,
    val shortLabelJa: String,
    val category: WeatherCategory,
    val isGoodWeather: Boolean
) {
    CLEAR_SKY("快晴", "快晴", WeatherCategory.SUNNY, true),
    MAINLY_CLEAR("晴れ", "晴れ", WeatherCategory.SUNNY, true),
    PARTLY_CLOUDY("晴れ時々曇り", "晴時々曇", WeatherCategory.PARTLY_CLOUDY, true),
    OVERCAST("曇り", "曇り", WeatherCategory.CLOUDY, false),
    FOG("霧", "霧", WeatherCategory.FOG, false),
    DRIZZLE("霧雨", "霧雨", WeatherCategory.RAIN, false),
    LIGHT_RAIN("小雨", "小雨", WeatherCategory.RAIN, false),
    MODERATE_RAIN("雨", "雨", WeatherCategory.RAIN, false),
    HEAVY_RAIN("強い雨", "大雨", WeatherCategory.RAIN, false),
    FREEZING_RAIN("みぞれ", "みぞれ", WeatherCategory.SNOW, false),
    LIGHT_SNOW("小雪", "小雪", WeatherCategory.SNOW, false),
    SNOW("雪", "雪", WeatherCategory.SNOW, false),
    RAIN_SHOWERS("にわか雨", "にわか雨", WeatherCategory.RAIN, false),
    SNOW_SHOWERS("にわか雪", "にわか雪", WeatherCategory.SNOW, false),
    THUNDERSTORM("雷雨", "雷雨", WeatherCategory.THUNDERSTORM, false);

    companion object {
        fun fromWmoCode(code: Int): WeatherCodeInfo = when (code) {
            0 -> CLEAR_SKY
            1 -> MAINLY_CLEAR
            2 -> PARTLY_CLOUDY
            3 -> OVERCAST
            45, 48 -> FOG
            51, 53, 55 -> DRIZZLE
            56, 57, 66, 67 -> FREEZING_RAIN
            61 -> LIGHT_RAIN
            63 -> MODERATE_RAIN
            65 -> HEAVY_RAIN
            71, 77 -> LIGHT_SNOW
            73, 75 -> SNOW
            80, 81, 82 -> RAIN_SHOWERS
            85, 86 -> SNOW_SHOWERS
            95, 96, 99 -> THUNDERSTORM
            else -> PARTLY_CLOUDY
        }
    }
}

enum class OutfitStyle(val labelJa: String, val shortLabelJa: String) {
    WORK_SMART("仕事（きれいめ）", "仕事"),
    HOLIDAY_CASUAL("休日（カジュアル）", "休日")
}

enum class ThermalSensitivity(
    val labelJa: String,
    val shortLabelJa: String,
    val tempOffsetCelsius: Double
) {
    COLD_SENSITIVE("寒がり（-3℃）", "寒がり", -3.0),
    STANDARD("標準", "標準", 0.0),
    HEAT_SENSITIVE("暑がり（+3℃）", "暑がり", 3.0)
}

data class CityLocation(
    val id: String,
    val name: String,
    val admin1: String? = null,
    val country: String? = null,
    val latitude: Double,
    val longitude: Double,
    val isCurrentLocation: Boolean = false
) {
    val displaySubtitle: String
        get() = listOfNotNull(
            admin1?.takeIf { it.isNotBlank() && it != name },
            country?.takeIf { it.isNotBlank() }
        ).joinToString("・")
}

data class HourlyForecast(
    val timeIso: String,
    val hour: Int,
    val temperature: Double,
    val precipProbability: Int,
    val weatherCode: Int,
    val isDay: Boolean
)

/**
 * @param dayOffset Relative to today: -1 = 昨日, 0 = 今日, 1 = 明日, 2 = 明後日, 3..6 = 以降
 */
data class DailyForecast(
    val dateIso: String,
    val dayOffset: Int,
    val weatherCode: Int,
    val tempMax: Double,
    val tempMin: Double,
    val apparentMax: Double,
    val apparentMin: Double,
    val sunriseIso: String,
    val sunsetIso: String,
    val uvIndexMax: Double,
    val precipSum: Double,
    val precipProbMax: Int,
    val windSpeedMaxMs: Double
) {
    val weatherInfo: WeatherCodeInfo
        get() = WeatherCodeInfo.fromWmoCode(weatherCode)
}

enum class OuterwearLevel {
    HEAVY_COAT,
    WARM_COAT,
    JACKET,
    LIGHT_LAYER,
    NO_OUTERWEAR
}

enum class ThermalComparisonLevel(val badgeLabelJa: String) {
    MUCH_COLDER("昨日よりぐっと寒い"),
    SLIGHTLY_COLDER("昨日より少し寒い"),
    SAME("昨日と同じくらい"),
    SLIGHTLY_WARMER("昨日より少し暖かい"),
    MUCH_WARMER("昨日よりぐっと暖かい")
}

data class DayComparison(
    val level: ThermalComparisonLevel,
    val headline: String,
    val previousDayLabel: String,
    val maxTempDiff: Double,
    val minTempDiff: Double,
    val adjustmentAdvice: String,
    val widgetShortSummary: String
)

data class TimeBlockOutfit(
    val periodLabel: String,
    val timeRangeLabel: String,
    val temperature: Double?,
    val precipProb: Int?,
    val weatherCode: Int?,
    val advice: String
)

data class ClothingRecommendation(
    val outerwearLevel: OuterwearLevel,
    val outerwearBadge: String,
    val headline: String,
    val recommendedItems: List<String>,
    val detailAdvice: String,
    val diurnalSwingNote: String?,
    val essentials: List<String>,
    val timeBlockOutfits: List<TimeBlockOutfit>
)

data class LifestyleIndices(
    val verdictHeadline: String,
    val verdictSubtext: String,
    val umbrellaTitle: String,
    val umbrellaDetail: String,
    val umbrellaRequired: Boolean,
    val laundryTitle: String,
    val laundryDetail: String,
    val tempDiffVsTodayMax: Double?
)

data class RainRadarFrame(
    val timestampSec: Long,
    val path: String,
    val isForecast: Boolean
)

data class RainRadarData(
    val host: String,
    val frames: List<RainRadarFrame>
)

data class WeatherBundle(
    val city: CityLocation,
    val currentTemp: Double,
    val currentApparentTemp: Double,
    val currentHumidity: Int,
    val currentWindSpeedMs: Double,
    val currentWeatherCode: Int,
    val isCurrentDay: Boolean,
    val allDailyIncludingYesterday: List<DailyForecast>,
    val allHourlyByDay: Map<String, List<HourlyForecast>>,
    val fetchedAtMillis: Long
) {
    val yesterday: DailyForecast? get() = allDailyIncludingYesterday.firstOrNull { it.dayOffset == -1 }
    val today: DailyForecast? get() = allDailyIncludingYesterday.firstOrNull { it.dayOffset == 0 }
    val tomorrow: DailyForecast? get() = allDailyIncludingYesterday.firstOrNull { it.dayOffset == 1 }
    val forecastDays: List<DailyForecast> get() = allDailyIncludingYesterday.filter { it.dayOffset >= 0 }
}

data class WidgetWeatherSnapshot(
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
)
