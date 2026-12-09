package com.example.model

enum class WeatherCategory {
    CLEAR,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    RAIN,
    HEAVY_RAIN,
    SNOW,
    THUNDER
}

enum class SkyAtmosphere {
    SUNNY,
    PARTLY,
    CLOUDY,
    RAINY,
    SNOWY
}

data class WeatherCodeInfo(
    val code: Int,
    val labelJa: String,
    val shortLabelJa: String,
    val category: WeatherCategory,
    val atmosphere: SkyAtmosphere
) {
    companion object {
        private val CODE_MAP = mapOf(
            0 to WeatherCodeInfo(0, "快晴", "快晴", WeatherCategory.CLEAR, SkyAtmosphere.SUNNY),
            1 to WeatherCodeInfo(1, "晴れ", "晴れ", WeatherCategory.CLEAR, SkyAtmosphere.SUNNY),
            2 to WeatherCodeInfo(2, "晴れ時々くもり", "晴時々曇", WeatherCategory.PARTLY_CLOUDY, SkyAtmosphere.PARTLY),
            3 to WeatherCodeInfo(3, "くもり", "くもり", WeatherCategory.CLOUDY, SkyAtmosphere.CLOUDY),
            45 to WeatherCodeInfo(45, "霧", "霧", WeatherCategory.FOG, SkyAtmosphere.CLOUDY),
            48 to WeatherCodeInfo(48, "霧氷・濃霧", "濃霧", WeatherCategory.FOG, SkyAtmosphere.CLOUDY),
            51 to WeatherCodeInfo(51, "弱い霧雨", "霧雨", WeatherCategory.RAIN, SkyAtmosphere.RAINY),
            53 to WeatherCodeInfo(53, "霧雨", "霧雨", WeatherCategory.RAIN, SkyAtmosphere.RAINY),
            55 to WeatherCodeInfo(55, "強い霧雨", "霧雨", WeatherCategory.RAIN, SkyAtmosphere.RAINY),
            56 to WeatherCodeInfo(56, "弱い着氷性霧雨", "氷雨", WeatherCategory.RAIN, SkyAtmosphere.RAINY),
            57 to WeatherCodeInfo(57, "着氷性霧雨", "氷雨", WeatherCategory.RAIN, SkyAtmosphere.RAINY),
            61 to WeatherCodeInfo(61, "小雨", "小雨", WeatherCategory.RAIN, SkyAtmosphere.RAINY),
            63 to WeatherCodeInfo(63, "雨", "雨", WeatherCategory.RAIN, SkyAtmosphere.RAINY),
            65 to WeatherCodeInfo(65, "強い雨", "大雨", WeatherCategory.HEAVY_RAIN, SkyAtmosphere.RAINY),
            66 to WeatherCodeInfo(66, "冷たい小雨", "氷雨", WeatherCategory.RAIN, SkyAtmosphere.RAINY),
            67 to WeatherCodeInfo(67, "強い氷雨", "氷雨", WeatherCategory.HEAVY_RAIN, SkyAtmosphere.RAINY),
            71 to WeatherCodeInfo(71, "小雪", "小雪", WeatherCategory.SNOW, SkyAtmosphere.SNOWY),
            73 to WeatherCodeInfo(73, "雪", "雪", WeatherCategory.SNOW, SkyAtmosphere.SNOWY),
            75 to WeatherCodeInfo(75, "大雪", "大雪", WeatherCategory.SNOW, SkyAtmosphere.SNOWY),
            77 to WeatherCodeInfo(77, "霧雪", "雪", WeatherCategory.SNOW, SkyAtmosphere.SNOWY),
            80 to WeatherCodeInfo(80, "にわか雨", "にわか雨", WeatherCategory.RAIN, SkyAtmosphere.RAINY),
            81 to WeatherCodeInfo(81, "断続的な雨", "雨", WeatherCategory.RAIN, SkyAtmosphere.RAINY),
            82 to WeatherCodeInfo(82, "激しいにわか雨", "豪雨", WeatherCategory.HEAVY_RAIN, SkyAtmosphere.RAINY),
            85 to WeatherCodeInfo(85, "にわか雪", "にわか雪", WeatherCategory.SNOW, SkyAtmosphere.SNOWY),
            86 to WeatherCodeInfo(86, "強い雪", "大雪", WeatherCategory.SNOW, SkyAtmosphere.SNOWY),
            95 to WeatherCodeInfo(95, "雷雨", "雷雨", WeatherCategory.THUNDER, SkyAtmosphere.RAINY),
            96 to WeatherCodeInfo(96, "雹を伴う雷雨", "雷雨", WeatherCategory.THUNDER, SkyAtmosphere.RAINY),
            99 to WeatherCodeInfo(99, "激しい雷雨", "激しい雷雨", WeatherCategory.THUNDER, SkyAtmosphere.RAINY)
        )

        fun fromWmoCode(code: Int): WeatherCodeInfo {
            CODE_MAP[code]?.let { return it }
            return when {
                code >= 95 -> WeatherCodeInfo(code, "雷雨", "雷雨", WeatherCategory.THUNDER, SkyAtmosphere.RAINY)
                code in 71..86 -> WeatherCodeInfo(code, "雪", "雪", WeatherCategory.SNOW, SkyAtmosphere.SNOWY)
                code >= 51 -> WeatherCodeInfo(code, "雨", "雨", WeatherCategory.RAIN, SkyAtmosphere.RAINY)
                else -> WeatherCodeInfo(code, "晴れ", "晴れ", WeatherCategory.CLEAR, SkyAtmosphere.SUNNY)
            }
        }

        fun isRainyOrSnowyCode(code: Int): Boolean {
            return when (fromWmoCode(code).category) {
                WeatherCategory.RAIN,
                WeatherCategory.HEAVY_RAIN,
                WeatherCategory.SNOW,
                WeatherCategory.THUNDER -> true
                else -> false
            }
        }
    }
}

enum class OutfitGender(val labelJa: String) {
    MALE("男性"),
    FEMALE("女性")
}

enum class OutfitStyle(val labelJa: String, val shortLabelJa: String) {
    WORK_SMART("仕事（きれいめ）", "仕事"),
    HOLIDAY_CASUAL("休日（カジュアル）", "休日")
}

enum class ThermalSensitivity(
    val labelJa: String,
    val shortLabelJa: String,
    val tempOffsetCelsius: Int
) {
    COLD_SENSITIVE("寒がり", "寒がり", -3),
    STANDARD("標準", "標準", 0),
    HEAT_SENSITIVE("暑がり", "暑がり", 3)
}

enum class DayTabView(val labelJa: String) {
    TODAY("今日"),
    TOMORROW("明日"),
    DAY_AFTER("明後日"),
    WEEKLY("7日間予報")
}

data class CityLocation(
    val id: String,
    val name: String,
    val region: String? = null,
    val latitude: Double,
    val longitude: Double,
    val isCurrentLocation: Boolean = false
) {
    val displaySubtitle: String
        get() = region?.takeIf { it.isNotBlank() && it != name }.orEmpty()
}

data class HourlyForecast(
    val timeIso: String,
    val hour: Int,
    val temperature: Int,
    val apparentTemperature: Int,
    val precipProbability: Int,
    val windSpeed: Double,
    val humidity: Int,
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
    val tempMax: Int,
    val tempMin: Int,
    val apparentMax: Int,
    val apparentMin: Int,
    val precipProbMax: Int,
    val windSpeedMaxMs: Double,
    val sunriseIso: String,
    val sunsetIso: String,
    val uvIndexMax: Double,
    val hourly: List<HourlyForecast> = emptyList()
) {
    val weatherInfo: WeatherCodeInfo
        get() = WeatherCodeInfo.fromWmoCode(weatherCode)
}

enum class OuterwearLevel {
    HEAVY,
    MEDIUM,
    LIGHT,
    NONE
}

data class OutfitItems(
    val outerwear: String,
    val top: String,
    val bottom: String,
    val shoes: String,
    val extra: String
)

data class LocalStyleNote(
    val title: String,
    val detail: String
)

data class TimeOfDaySlot(
    val period: String,
    val timeRange: String,
    val temp: Int,
    val apparentTemp: Int,
    val precipitationProbability: Int,
    val windSpeed: Double,
    val weatherCode: Int,
    val outerwearNeed: String,
    val keyItem: String,
    val clothingTip: String
)

data class ClothingRecommendation(
    val outerwearLevel: OuterwearLevel,
    val outerwearLabel: String,
    val outerwearReason: String,
    val headline: String,
    val summary: String,
    val tempRangeDiff: Int,
    val clothingTier: Int,
    val localStyleNote: LocalStyleNote? = null,
    val items: OutfitItems,
    val timeSlots: List<TimeOfDaySlot>
)

data class DayComparison(
    val referenceLabel: String,
    val maxTempDiff: Int,
    val minTempDiff: Int,
    val apparentMaxDiff: Int,
    val apparentMinDiff: Int,
    val verdictLabel: String,
    val adviceText: String,
    val yesterdayDiffSummary: String? = null
)

enum class UmbrellaNeedLevel {
    HIGH,
    MEDIUM,
    LOW,
    NONE
}

data class UmbrellaIndex(
    val needLevel: UmbrellaNeedLevel,
    val title: String,
    val label: String,
    val detail: String,
    val maxProb: Int
)

data class LaundryIndex(
    val score: Int,
    val label: String,
    val detail: String,
    val bestWindow: String
)

data class SunTimes(
    val sunriseTime: String,
    val sunsetTime: String,
    val daylightText: String
)

data class LifeIndices(
    val umbrella: UmbrellaIndex,
    val laundry: LaundryIndex,
    val sun: SunTimes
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
    val timezone: String,
    val updatedAtMillis: Long,
    val currentTemp: Int?,
    val currentApparentTemp: Int?,
    val currentHumidity: Int?,
    val currentWindSpeedMs: Double?,
    val currentWeatherCode: Int?,
    val isCurrentDay: Boolean,
    val yesterday: DailyForecast?,
    val days: List<DailyForecast>
) {
    val today: DailyForecast? get() = days.firstOrNull { it.dayOffset == 0 }
    val tomorrow: DailyForecast? get() = days.firstOrNull { it.dayOffset == 1 }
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
    val outerwearLabel: String,
    val styleLabel: String,
    val updatedTimeLabel: String
)
