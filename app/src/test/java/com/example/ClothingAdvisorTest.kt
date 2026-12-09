package com.example

import com.example.domain.ClothingAdvisor
import com.example.model.CityLocation
import com.example.model.DailyForecast
import com.example.model.HourlyForecast
import com.example.model.OuterwearLevel
import com.example.model.OutfitGender
import com.example.model.OutfitStyle
import com.example.model.ThermalSensitivity
import com.example.model.UmbrellaNeedLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClothingAdvisorTest {

    private fun sampleHourly(
        minT: Int,
        maxT: Int,
        weatherCode: Int = 1,
        precipProb: Int = 10,
        humidity: Int = 45
    ): List<HourlyForecast> = (0..23).map { hour ->
        val factor = when (hour) {
            in 12..15 -> 1.0
            in 6..9 -> 0.25
            in 17..19 -> 0.55
            else -> 0.15
        }
        val t = (minT + (maxT - minT) * factor).toInt()
        HourlyForecast(
            timeIso = "2026-12-06T${hour.toString().padStart(2, '0')}:00",
            hour = hour,
            temperature = t,
            apparentTemperature = t,
            precipProbability = precipProb,
            windSpeed = 2.5,
            humidity = humidity,
            weatherCode = weatherCode,
            isDay = hour in 6..17
        )
    }

    private fun sampleDay(
        dayOffset: Int = 1,
        weatherCode: Int = 1,
        tempMax: Int,
        tempMin: Int,
        apparentMax: Int = tempMax,
        apparentMin: Int = tempMin,
        precipProbMax: Int = 10,
        windSpeedMaxMs: Double = 2.5,
        humidity: Int = 45
    ) = DailyForecast(
        dateIso = "2026-12-06",
        dayOffset = dayOffset,
        weatherCode = weatherCode,
        tempMax = tempMax,
        tempMin = tempMin,
        apparentMax = apparentMax,
        apparentMin = apparentMin,
        precipProbMax = precipProbMax,
        windSpeedMaxMs = windSpeedMaxMs,
        sunriseIso = "2026-12-06T06:36",
        sunsetIso = "2026-12-06T16:28",
        uvIndexMax = 3.0,
        hourly = sampleHourly(tempMin, tempMax, weatherCode, precipProbMax, humidity)
    )

    @Test
    fun freezingWeatherRecommendsHeavyOuterwearAndFourSlots() {
        val day = sampleDay(tempMax = 7, tempMin = 1)
        val rec = ClothingAdvisor.buildOutfitRecommendation(
            day = day,
            style = OutfitStyle.HOLIDAY_CASUAL,
            gender = OutfitGender.MALE
        )
        assertEquals(OuterwearLevel.HEAVY, rec.outerwearLevel)
        assertEquals(1, rec.clothingTier)
        assertEquals(4, rec.timeSlots.size)
        assertTrue(rec.items.outerwear.contains("ダウン"))
    }

    @Test
    fun workStyleAndGenderProduceDistinctRecommendations() {
        val day = sampleDay(tempMax = 15, tempMin = 9)
        val maleWork = ClothingAdvisor.buildOutfitRecommendation(
            day = day,
            style = OutfitStyle.WORK_SMART,
            gender = OutfitGender.MALE
        )
        val femaleWork = ClothingAdvisor.buildOutfitRecommendation(
            day = day,
            style = OutfitStyle.WORK_SMART,
            gender = OutfitGender.FEMALE
        )
        assertEquals(3, maleWork.clothingTier)
        assertTrue(maleWork.items.outerwear.contains("ステンカラー") || maleWork.items.outerwear.contains("テーラード"))
        assertTrue(femaleWork.items.outerwear.contains("トレンチ") || femaleWork.items.outerwear.contains("ノーカラー"))
    }

    @Test
    fun thermalSensitivityShiftsClothingTier() {
        val day = sampleDay(tempMax = 17, tempMin = 10)
        val coldSensitive = ClothingAdvisor.buildOutfitRecommendation(
            day = day,
            style = OutfitStyle.WORK_SMART,
            sensitivity = ThermalSensitivity.COLD_SENSITIVE
        )
        val heatSensitive = ClothingAdvisor.buildOutfitRecommendation(
            day = day,
            style = OutfitStyle.WORK_SMART,
            sensitivity = ThermalSensitivity.HEAT_SENSITIVE
        )
        assertTrue(coldSensitive.clothingTier < heatSensitive.clothingTier)
    }

    @Test
    fun okinawaWorkWearSuggestsKariyushi() {
        val naha = CityLocation("naha", "那覇", "沖縄県", 26.2124, 127.6809)
        val warmDay = sampleDay(tempMax = 27, tempMin = 21)
        val rec = ClothingAdvisor.buildOutfitRecommendation(
            day = warmDay,
            style = OutfitStyle.WORK_SMART,
            gender = OutfitGender.MALE,
            location = naha
        )
        assertNotNull(rec.localStyleNote)
        assertTrue(rec.items.top.contains("かりゆし"))
        assertEquals(OuterwearLevel.NONE, rec.outerwearLevel)
    }

    @Test
    fun lifeIndicesComputeUmbrellaAndLaundryScore() {
        val sunnyWarmDay = sampleDay(weatherCode = 0, tempMax = 24, tempMin = 14, precipProbMax = 5, humidity = 40)
        val sunnyLife = ClothingAdvisor.computeLifeIndices(sunnyWarmDay)
        assertEquals(UmbrellaNeedLevel.NONE, sunnyLife.umbrella.needLevel)
        assertTrue(sunnyLife.laundry.score >= 80)

        val rainyDay = sampleDay(weatherCode = 63, tempMax = 14, tempMin = 9, precipProbMax = 80, humidity = 85)
        val rainyLife = ClothingAdvisor.computeLifeIndices(rainyDay)
        assertEquals(UmbrellaNeedLevel.HIGH, rainyLife.umbrella.needLevel)
        assertTrue(rainyLife.laundry.score < 40)
    }

    @Test
    fun dayComparisonClassifiesDeltasAndYesterdaySummary() {
        val yesterday = sampleDay(dayOffset = -1, tempMax = 16, tempMin = 8)
        val today = sampleDay(dayOffset = 0, tempMax = 16, tempMin = 8)
        val tomorrowColder = sampleDay(dayOffset = 1, tempMax = 10, tempMin = 4)
        val tomorrowWarmer = sampleDay(dayOffset = 1, tempMax = 22, tempMin = 13)

        val compColder = ClothingAdvisor.buildDayComparison(
            targetDay = tomorrowColder,
            selectedDayIndex = 1,
            allDays = listOf(today, tomorrowColder),
            yesterday = yesterday
        )
        val compWarmer = ClothingAdvisor.buildDayComparison(
            targetDay = tomorrowWarmer,
            selectedDayIndex = 1,
            allDays = listOf(today, tomorrowWarmer),
            yesterday = yesterday
        )

        assertNotNull(compColder)
        assertEquals(-6, compColder?.maxTempDiff)
        assertTrue(compColder?.verdictLabel?.contains("ぐっと寒い") == true)
        assertNotNull(compColder?.yesterdayDiffSummary)

        assertNotNull(compWarmer)
        assertEquals(6, compWarmer?.maxTempDiff)
        assertTrue(compWarmer?.verdictLabel?.contains("ぐっと暖かい") == true)
    }
}
