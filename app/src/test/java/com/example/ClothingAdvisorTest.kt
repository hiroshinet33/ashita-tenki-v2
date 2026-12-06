package com.example

import com.example.domain.ClothingAdvisor
import com.example.model.DailyForecast
import com.example.model.HourlyForecast
import com.example.model.OuterwearLevel
import com.example.model.OutfitStyle
import com.example.model.ThermalComparisonLevel
import com.example.model.ThermalSensitivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClothingAdvisorTest {

    private fun sampleDay(
        dayOffset: Int = 1,
        weatherCode: Int = 1,
        tempMax: Double,
        tempMin: Double,
        apparentMax: Double = tempMax,
        apparentMin: Double = tempMin,
        precipProbMax: Int = 10,
        precipSum: Double = 0.0,
        windSpeedMaxMs: Double = 2.5
    ) = DailyForecast(
        dateIso = "2026-12-06",
        dayOffset = dayOffset,
        weatherCode = weatherCode,
        tempMax = tempMax,
        tempMin = tempMin,
        apparentMax = apparentMax,
        apparentMin = apparentMin,
        sunriseIso = "2026-12-06T06:36",
        sunsetIso = "2026-12-06T16:28",
        uvIndexMax = 3.0,
        precipSum = precipSum,
        precipProbMax = precipProbMax,
        windSpeedMaxMs = windSpeedMaxMs
    )

    private fun sampleHourly(minT: Double, maxT: Double): List<HourlyForecast> =
        (0..23).map { hour ->
            val factor = when (hour) {
                in 12..15 -> 1.0
                in 6..9 -> 0.25
                in 17..19 -> 0.55
                else -> 0.15
            }
            HourlyForecast(
                timeIso = "2026-12-06T${hour.toString().padStart(2, '0')}:00",
                hour = hour,
                temperature = minT + (maxT - minT) * factor,
                precipProbability = 10,
                weatherCode = 1,
                isDay = hour in 6..17
            )
        }

    @Test
    fun freezingWeatherRecommendsHeavyCoat() {
        val day = sampleDay(tempMax = 7.0, tempMin = 1.0)
        val rec = ClothingAdvisor.recommendClothing(day, sampleHourly(1.0, 7.0))
        assertEquals(OuterwearLevel.HEAVY_COAT, rec.outerwearLevel)
        assertTrue(rec.outerwearBadge.contains("ダウン"))
        assertEquals(4, rec.timeBlockOutfits.size)
    }

    @Test
    fun workSmartStyleRecommendsTailoredOuterwear() {
        val day = sampleDay(tempMax = 17.0, tempMin = 10.0)
        val rec = ClothingAdvisor.recommendClothing(
            day = day,
            hourly = sampleHourly(10.0, 17.0),
            style = OutfitStyle.WORK_SMART
        )
        assertEquals(OuterwearLevel.JACKET, rec.outerwearLevel)
        assertTrue(rec.recommendedItems.any { it.contains("トレンチ") || it.contains("テーラード") })
    }

    @Test
    fun thermalSensitivityShiftsRecommendation() {
        val day = sampleDay(tempMax = 16.0, tempMin = 9.0)
        val coldSensitive = ClothingAdvisor.recommendClothing(
            day = day,
            hourly = sampleHourly(9.0, 16.0),
            sensitivity = ThermalSensitivity.COLD_SENSITIVE
        )
        val heatSensitive = ClothingAdvisor.recommendClothing(
            day = day,
            hourly = sampleHourly(9.0, 16.0),
            sensitivity = ThermalSensitivity.HEAT_SENSITIVE
        )
        assertEquals(OuterwearLevel.WARM_COAT, coldSensitive.outerwearLevel)
        assertEquals(OuterwearLevel.JACKET, heatSensitive.outerwearLevel)
    }

    @Test
    fun previousDayComparisonClassifiesAllFiveTiers() {
        val prev = sampleDay(dayOffset = -1, tempMax = 16.0, tempMin = 8.0)

        val muchColder = ClothingAdvisor.compareWithPreviousDay(
            sampleDay(dayOffset = 0, tempMax = 10.0, tempMin = 4.0), prev
        )
        val slightlyColder = ClothingAdvisor.compareWithPreviousDay(
            sampleDay(dayOffset = 0, tempMax = 14.0, tempMin = 6.0), prev
        )
        val same = ClothingAdvisor.compareWithPreviousDay(
            sampleDay(dayOffset = 0, tempMax = 16.5, tempMin = 8.0), prev
        )
        val slightlyWarmer = ClothingAdvisor.compareWithPreviousDay(
            sampleDay(dayOffset = 0, tempMax = 18.5, tempMin = 10.0), prev
        )
        val muchWarmer = ClothingAdvisor.compareWithPreviousDay(
            sampleDay(dayOffset = 0, tempMax = 22.0, tempMin = 13.0), prev
        )

        assertEquals(ThermalComparisonLevel.MUCH_COLDER, muchColder?.level)
        assertEquals("昨日よりぐっと寒い", muchColder?.headline)
        assertEquals(ThermalComparisonLevel.SLIGHTLY_COLDER, slightlyColder?.level)
        assertEquals(ThermalComparisonLevel.SAME, same?.level)
        assertEquals(ThermalComparisonLevel.SLIGHTLY_WARMER, slightlyWarmer?.level)
        assertEquals(ThermalComparisonLevel.MUCH_WARMER, muchWarmer?.level)
    }

    @Test
    fun largeTemperatureSwingHighlightsLayeringNote() {
        val day = sampleDay(tempMax = 22.0, tempMin = 11.0)
        val rec = ClothingAdvisor.recommendClothing(day, sampleHourly(11.0, 22.0))
        assertEquals(OuterwearLevel.LIGHT_LAYER, rec.outerwearLevel)
        assertNotNull(rec.diurnalSwingNote)
        assertTrue(rec.essentials.any { it.contains("重ね着") })
    }
}
