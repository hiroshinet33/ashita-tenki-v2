package com.example.domain

import com.example.model.ClothingRecommendation
import com.example.model.DailyForecast
import com.example.model.DayComparison
import com.example.model.HourlyForecast
import com.example.model.LifestyleIndices
import com.example.model.OuterwearLevel
import com.example.model.OutfitStyle
import com.example.model.ThermalComparisonLevel
import com.example.model.ThermalSensitivity
import com.example.model.TimeBlockOutfit
import com.example.model.WeatherBundle
import com.example.model.WeatherCategory
import com.example.model.WidgetWeatherSnapshot
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object ClothingAdvisor {

    fun recommendClothing(
        day: DailyForecast,
        hourly: List<HourlyForecast>,
        style: OutfitStyle = OutfitStyle.HOLIDAY_CASUAL,
        sensitivity: ThermalSensitivity = ThermalSensitivity.STANDARD
    ): ClothingRecommendation {
        val weatherInfo = day.weatherInfo
        val windChillPenalty = when {
            day.windSpeedMaxMs >= 7.0 -> 2.0
            day.windSpeedMaxMs >= 4.5 -> 1.0
            else -> 0.0
        }
        val sensitivityOffset = sensitivity.tempOffsetCelsius
        val effectiveMax = ((day.tempMax + day.apparentMax) / 2.0) - windChillPenalty + sensitivityOffset
        val effectiveMin = ((day.tempMin + day.apparentMin) / 2.0) - windChillPenalty + sensitivityOffset
        val tempSwing = day.tempMax - day.tempMin
        val needsRainGear = day.precipProbMax >= 50 || day.precipSum >= 1.5 ||
            weatherInfo.category == WeatherCategory.RAIN ||
            weatherInfo.category == WeatherCategory.THUNDERSTORM ||
            weatherInfo.category == WeatherCategory.SNOW

        val level: OuterwearLevel
        val badge: String
        val headline: String
        val items = mutableListOf<String>()

        when {
            effectiveMax < 9.0 || effectiveMin < 2.0 -> {
                level = OuterwearLevel.HEAVY_COAT
                badge = "厚手コート・ダウン必須"
                headline = if (style == OutfitStyle.WORK_SMART) {
                    "真冬の防寒が必要。ロングコートやスーツ用ダウンで暖かく"
                } else {
                    "真冬並みの寒さ。しっかり防寒できるダウンや厚手アウターを"
                }
                items += if (style == OutfitStyle.WORK_SMART) {
                    listOf("ウールロングコート・チェスターコート", "ハイゲージニット・ジャケット", "保温インナー・スラックス")
                } else {
                    listOf("ダウンコート・厚手ボアアウター", "ニット・フリース", "保温インナー・暖パン")
                }
                if (effectiveMin < 4.0) {
                    items += "マフラー・手袋"
                }
            }
            effectiveMax < 14.5 -> {
                level = OuterwearLevel.WARM_COAT
                badge = "コート・冬物ジャケットが必要"
                headline = if (style == OutfitStyle.WORK_SMART) {
                    "ひんやりとした空気。きれいめコートが主役の気温です"
                } else {
                    "空気がひんやり。暖かい冬物アウターが活躍する気温です"
                }
                items += if (style == OutfitStyle.WORK_SMART) {
                    listOf("チェスターコート・ステンカラーコート", "きれいめニット・長袖シャツ", "スラックス・タイツ")
                } else {
                    listOf("中綿ジャケット・ブルゾン", "スウェット・セーター", "長袖インナー・ジーンズ")
                }
            }
            effectiveMax < 19.5 -> {
                level = OuterwearLevel.JACKET
                badge = "ジャケット・トレンチが必要"
                headline = if (style == OutfitStyle.WORK_SMART) {
                    "日中は穏やか。ジャケットやトレンチコートで品よく調整"
                } else {
                    "日中は過ごしやすいですが、気軽に羽織れる上着があると安心です"
                }
                items += if (style == OutfitStyle.WORK_SMART) {
                    listOf("トレンチコート・テーラードジャケット", "ブラウス・オックスフォードシャツ", "きれいめパンツ・スカート")
                } else {
                    listOf("マウンテンパーカー・デニムジャケット", "長袖カットソー・薄手ニット", "チノパン・ロングパンツ")
                }
            }
            effectiveMax < 24.5 -> {
                level = OuterwearLevel.LIGHT_LAYER
                if (effectiveMin < 15.0) {
                    badge = "朝晩用に薄手の上着を"
                    headline = "昼は快適、朝晩は少し肌寒いので羽織りものを"
                } else {
                    badge = "薄手の羽織りがあると安心"
                    headline = "長袖1枚で快適。冷房や夜風対策に軽い羽織りを"
                }
                items += if (style == OutfitStyle.WORK_SMART) {
                    listOf("薄手カーディガン・アンサンブル", "長袖シャツ・きれいめブラウス")
                } else {
                    listOf("ライトパーカー・シャツ羽織", "カットソー・七分袖トップス")
                }
            }
            else -> {
                if (effectiveMin < 17.5) {
                    level = OuterwearLevel.LIGHT_LAYER
                    badge = "日中は上着不要・朝晩のみ羽織り"
                    headline = "昼間は半袖でも快適。朝晩の冷え込みに薄手の上着を"
                    items += if (style == OutfitStyle.WORK_SMART) {
                        listOf("半袖ブラウス・ポロシャツ", "持ち運びやすい薄手ジャケット（朝晩用）")
                    } else {
                        listOf("半袖Tシャツ・通気性の良いシャツ", "薄手のカーディガン（朝晩用）")
                    }
                } else {
                    level = OuterwearLevel.NO_OUTERWEAR
                    badge = "上着なしで快適"
                    headline = "暖かく過ごしやすい気温。軽やかな服装でOKです"
                    items += if (style == OutfitStyle.WORK_SMART) {
                        listOf("半袖シャツ・クールビズスタイル", "通気性の良いスラックス・スカート")
                    } else {
                        listOf("半袖Tシャツ・リネンシャツ", "風通しの良いボトムス")
                    }
                }
            }
        }

        val essentials = mutableListOf<String>()
        if (needsRainGear) {
            essentials += if (day.precipProbMax >= 70 || day.precipSum >= 5.0) "長傘・撥水アウター" else "折り畳み傘"
            if (level == OuterwearLevel.JACKET || level == OuterwearLevel.LIGHT_LAYER) {
                items[0] = if (style == OutfitStyle.WORK_SMART) {
                    "撥水ステンカラーコート・レイン対応アウター"
                } else {
                    "撥水マウンテンパーカー・レインジャケット"
                }
            }
        }
        if (day.windSpeedMaxMs >= 5.5) {
            essentials += "防風性のある上着"
        }
        if (day.uvIndexMax >= 6.0 && weatherInfo.category != WeatherCategory.RAIN) {
            essentials += "帽子・日焼け対策"
        }
        if (tempSwing >= 8.0) {
            essentials += "脱ぎ着しやすい重ね着"
        }
        if (essentials.isEmpty()) {
            essentials += "身軽にお出かけOK"
        }

        val swingNote = if (tempSwing >= 8.0) {
            "最低${day.tempMin.roundToInt()}°C〜最高${day.tempMax.roundToInt()}°Cと寒暖差が${tempSwing.roundToInt()}°Cあります。体温調節しやすい重ね着がおすすめです。"
        } else {
            null
        }

        val sensitivityNote = when (sensitivity) {
            ThermalSensitivity.COLD_SENSITIVE -> "【寒がり(-3℃)設定を反映】標準より1段階暖かめの重ね着を提案しています。"
            ThermalSensitivity.STANDARD -> ""
            ThermalSensitivity.HEAT_SENSITIVE -> "【暑がり(+3℃)設定を反映】熱がこもりにくい軽めの着こなしを提案しています。"
        }

        val detailBuilder = StringBuilder()
        detailBuilder.append(
            when (level) {
                OuterwearLevel.HEAVY_COAT ->
                    "最高気温は${day.tempMax.roundToInt()}°C、最低気温は${day.tempMin.roundToInt()}°Cの予想です。風を通しにくい厚手のコートやダウンでしっかり防寒してください。"
                OuterwearLevel.WARM_COAT ->
                    "最高${day.tempMax.roundToInt()}°C・最低${day.tempMin.roundToInt()}°Cで上着が手放せない一日です。中にニットやスウェットを合わせると安心です。"
                OuterwearLevel.JACKET ->
                    "最高${day.tempMax.roundToInt()}°C前後で比較的穏やかですが、ジャケットやトレンチなどしっかりめの上着があると快適に過ごせます。"
                OuterwearLevel.LIGHT_LAYER ->
                    "日中は${day.tempMax.roundToInt()}°Cまで上がりますが、朝晩は${day.tempMin.roundToInt()}°Cまで下がります。さっと羽織れるカーディガンやジャケットが便利です。"
                OuterwearLevel.NO_OUTERWEAR ->
                    "最高${day.tempMax.roundToInt()}°Cと暖かく、日中は上着なしで身軽に動けます。通気性の良い服装がおすすめです。"
            }
        )
        if (day.windSpeedMaxMs >= 5.5) {
            val windDisplay = String.format(Locale.JAPAN, "%.1f", day.windSpeedMaxMs)
            detailBuilder.append(" 風がやや強く（最大${windDisplay}m/s）、体感温度が下がりやすいため風よけのある上着が安心です。")
        }
        if (needsRainGear) {
            detailBuilder.append(" 降水確率が高め（${day.precipProbMax}%）なので、濡れても気になりにくい素材や撥水アウターがおすすめです。")
        }
        if (sensitivityNote.isNotEmpty()) {
            detailBuilder.append(" $sensitivityNote")
        }

        val timeBlocks = buildTimeBlockOutfits(hourly, day, sensitivityOffset)

        return ClothingRecommendation(
            outerwearLevel = level,
            outerwearBadge = badge,
            headline = headline,
            recommendedItems = items.distinct(),
            detailAdvice = detailBuilder.toString(),
            diurnalSwingNote = swingNote,
            essentials = essentials.distinct(),
            timeBlockOutfits = timeBlocks
        )
    }

    fun compareWithPreviousDay(
        targetDay: DailyForecast,
        previousDay: DailyForecast?
    ): DayComparison? {
        val prev = previousDay ?: return null
        val maxDiff = targetDay.tempMax - prev.tempMax
        val minDiff = targetDay.tempMin - prev.tempMin
        val avgDiff = (maxDiff + minDiff) / 2.0

        val prevLabel = when (prev.dayOffset) {
            -1 -> "昨日"
            0 -> "今日（前日）"
            1 -> "明日（前日）"
            else -> "前日"
        }

        val level = when {
            avgDiff <= -4.0 -> ThermalComparisonLevel.MUCH_COLDER
            avgDiff <= -1.5 -> ThermalComparisonLevel.SLIGHTLY_COLDER
            avgDiff < 1.5 -> ThermalComparisonLevel.SAME
            avgDiff < 4.0 -> ThermalComparisonLevel.SLIGHTLY_WARMER
            else -> ThermalComparisonLevel.MUCH_WARMER
        }

        val headline = when (level) {
            ThermalComparisonLevel.MUCH_COLDER ->
                if (prev.dayOffset == -1) "昨日よりぐっと寒い" else "前日よりぐっと寒い"
            ThermalComparisonLevel.SLIGHTLY_COLDER ->
                if (prev.dayOffset == -1) "昨日より少し寒い" else "前日より少し寒い"
            ThermalComparisonLevel.SAME ->
                if (prev.dayOffset == -1) "昨日と同じくらい" else "前日と同じくらい"
            ThermalComparisonLevel.SLIGHTLY_WARMER ->
                if (prev.dayOffset == -1) "昨日より少し暖かい" else "前日より少し暖かい"
            ThermalComparisonLevel.MUCH_WARMER ->
                if (prev.dayOffset == -1) "昨日よりぐっと暖かい" else "前日よりぐっと暖かい"
        }

        val adjustmentAdvice = when (level) {
            ThermalComparisonLevel.MUCH_COLDER ->
                "${prevLabel}より気温が大きく下がります。上着やインナーを1段階厚めにして防寒対策を。"
            ThermalComparisonLevel.SLIGHTLY_COLDER ->
                "${prevLabel}より少し肌寒く感じられそうです。首元や羽織りもので冷え対策をすると安心です。"
            ThermalComparisonLevel.SAME ->
                "${prevLabel}とほぼ同じ体感です。${prevLabel}の服装をベースに天気（雨・風）に合わせて調整しましょう。"
            ThermalComparisonLevel.SLIGHTLY_WARMER ->
                "${prevLabel}より少し暖かくなります。日中暑くなったら脱げる重ね着が便利です。"
            ThermalComparisonLevel.MUCH_WARMER ->
                "${prevLabel}よりぐっと暖かく過ごしやすい見込みです。厚着しすぎない軽やかな服装がおすすめです。"
        }

        val maxSign = if (maxDiff.roundToInt() >= 0) "+${maxDiff.roundToInt()}" else "${maxDiff.roundToInt()}"
        val shortFeeling = when (level) {
            ThermalComparisonLevel.MUCH_COLDER -> "ぐっと寒い"
            ThermalComparisonLevel.SLIGHTLY_COLDER -> "少し寒い"
            ThermalComparisonLevel.SAME -> "同じくらい"
            ThermalComparisonLevel.SLIGHTLY_WARMER -> "少し暖かい"
            ThermalComparisonLevel.MUCH_WARMER -> "ぐっと暖かい"
        }

        return DayComparison(
            level = level,
            headline = headline,
            previousDayLabel = prevLabel,
            maxTempDiff = maxDiff,
            minTempDiff = minDiff,
            adjustmentAdvice = adjustmentAdvice,
            widgetShortSummary = "前日比 ${maxSign}° $shortFeeling"
        )
    }

    private fun buildTimeBlockOutfits(
        hourly: List<HourlyForecast>,
        day: DailyForecast,
        sensitivityOffset: Double
    ): List<TimeBlockOutfit> {
        fun pickPeriod(label: String, rangeLabel: String, hours: IntRange, fallbackTemp: Double): TimeBlockOutfit {
            val slots = hourly.filter { it.hour in hours }
            val rawAvg = if (slots.isNotEmpty()) slots.map { it.temperature }.average() else fallbackTemp
            val adjusted = rawAvg + sensitivityOffset
            val maxProb = slots.maxOfOrNull { it.precipProbability } ?: day.precipProbMax
            val repCode = slots.getOrNull(slots.size / 2)?.weatherCode ?: day.weatherCode
            val advice = when {
                adjusted < 8.0 -> "厚手コート必須"
                adjusted < 14.0 -> "コート・防寒着"
                adjusted < 19.0 -> "ジャケット推奨"
                adjusted < 24.0 -> "薄手の羽織り"
                else -> "軽装で快適"
            }
            return TimeBlockOutfit(
                periodLabel = label,
                timeRangeLabel = rangeLabel,
                temperature = rawAvg,
                precipProb = maxProb,
                weatherCode = repCode,
                advice = advice
            )
        }

        return listOf(
            pickPeriod("朝", "6〜9時", 6..9, day.tempMin + (day.tempMax - day.tempMin) * 0.25),
            pickPeriod("昼", "12〜15時", 12..15, day.tempMax),
            pickPeriod("夕", "17〜19時", 17..19, day.tempMin + (day.tempMax - day.tempMin) * 0.55),
            pickPeriod("夜", "21〜23時", 21..23, day.tempMin + (day.tempMax - day.tempMin) * 0.2)
        )
    }

    fun buildLifestyleIndices(
        targetDay: DailyForecast,
        today: DailyForecast?
    ): LifestyleIndices {
        val info = targetDay.weatherInfo
        val dayWord = when (targetDay.dayOffset) {
            0 -> "今日"
            1 -> "明日"
            2 -> "明後日"
            else -> "この日"
        }

        val verdictHeadline = when (info.category) {
            WeatherCategory.SUNNY ->
                if (targetDay.precipProbMax < 20) "${dayWord}は気持ちよく晴れそうです！"
                else "${dayWord}はおおむね晴れる見込みです"
            WeatherCategory.PARTLY_CLOUDY ->
                "${dayWord}は晴れ時々曇り、お出かけ日和です"
            WeatherCategory.CLOUDY ->
                if (targetDay.precipProbMax >= 40) "${dayWord}は雲が多く、にわか雨に注意"
                else "${dayWord}は穏やかな曇り空になりそうです"
            WeatherCategory.FOG ->
                "${dayWord}は朝霧が出やすい見込みです"
            WeatherCategory.RAIN ->
                if (targetDay.precipSum >= 10.0) "${dayWord}は本降りの雨になりそうです"
                else "${dayWord}は雨が降りやすい空模様です"
            WeatherCategory.SNOW ->
                "${dayWord}は雪の予報。暖かくしてお出かけを"
            WeatherCategory.THUNDERSTORM ->
                "${dayWord}は雷を伴う雨に注意が必要です"
        }

        val verdictSubtext = buildString {
            append(info.labelJa)
            append(" ・ 降水確率 ${targetDay.precipProbMax}%")
            today?.takeIf { targetDay.dayOffset == 1 }?.let { t ->
                val diff = (targetDay.tempMax - t.tempMax).roundToInt()
                when {
                    diff >= 2 -> append(" ・ 今日より+${diff}°C暖かい")
                    diff <= -2 -> append(" ・ 今日より${diff}°C涼しい")
                    else -> append(" ・ 今日と同じくらいの気温")
                }
            }
        }

        val umbrellaRequired = targetDay.precipProbMax >= 40 ||
            targetDay.precipSum >= 1.0 ||
            info.category == WeatherCategory.RAIN ||
            info.category == WeatherCategory.THUNDERSTORM ||
            info.category == WeatherCategory.SNOW

        val (umbrellaTitle, umbrellaDetail) = when {
            targetDay.precipProbMax >= 70 || targetDay.precipSum >= 5.0 ->
                "大きな傘が必須" to "降水確率${targetDay.precipProbMax}%。しっかり雨対策を。"
            targetDay.precipProbMax >= 40 || targetDay.precipSum >= 1.0 ->
                "折り畳み傘を携帯" to "念のためカバンに入れておくと安心です。"
            targetDay.precipProbMax >= 20 ->
                "念のため安心" to "雨の心配は少なめですが空模様の変化に注意。"
            else ->
                "傘は不要です" to "雨の心配はなく、手ぶらでお出かけできます。"
        }

        val (laundryTitle, laundryDetail) = when {
            info.category == WeatherCategory.RAIN ||
                info.category == WeatherCategory.THUNDERSTORM ||
                info.category == WeatherCategory.SNOW ||
                targetDay.precipProbMax >= 50 ->
                "部屋干しがおすすめ" to "雨や湿気のため外干しは避けた方が安心です。"
            info.category == WeatherCategory.SUNNY && targetDay.precipProbMax < 20 ->
                "外干し日和！" to "日差しがあり、洗濯物がしっかり乾きそうです。"
            info.category == WeatherCategory.PARTLY_CLOUDY ->
                "外干しOK" to "雲は出ますが日中なら十分乾く見込みです。"
            else ->
                "乾きにくめ" to "厚手の衣類は室内の風通しの良い場所が安心です。"
        }

        val diffVsToday = today?.takeIf { targetDay.dayOffset == 1 }?.let { targetDay.tempMax - it.tempMax }

        return LifestyleIndices(
            verdictHeadline = verdictHeadline,
            verdictSubtext = verdictSubtext,
            umbrellaTitle = umbrellaTitle,
            umbrellaDetail = umbrellaDetail,
            umbrellaRequired = umbrellaRequired,
            laundryTitle = laundryTitle,
            laundryDetail = laundryDetail,
            tempDiffVsTodayMax = diffVsToday
        )
    }

    fun buildWidgetSnapshot(
        bundle: WeatherBundle,
        style: OutfitStyle,
        sensitivity: ThermalSensitivity
    ): WidgetWeatherSnapshot? {
        val tomorrow = bundle.tomorrow ?: return null
        val tomorrowHourly = bundle.allHourlyByDay[tomorrow.dateIso].orEmpty()
        val clothing = recommendClothing(tomorrow, tomorrowHourly, style, sensitivity)
        val comparison = compareWithPreviousDay(tomorrow, bundle.today)

        val dateLabel = runCatching {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(tomorrow.dateIso)
            val cal = Calendar.getInstance().apply { time = parsed!! }
            val month = cal.get(Calendar.MONTH) + 1
            val day = cal.get(Calendar.DAY_OF_MONTH)
            val dow = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SUNDAY -> "日"
                Calendar.MONDAY -> "月"
                Calendar.TUESDAY -> "火"
                Calendar.WEDNESDAY -> "水"
                Calendar.THURSDAY -> "木"
                Calendar.FRIDAY -> "金"
                Calendar.SATURDAY -> "土"
                else -> ""
            }
            "明日 $month/$day($dow)"
        }.getOrDefault("明日の天気")

        val updatedLabel = SimpleDateFormat("HH:mm", Locale.JAPAN).format(Date())

        return WidgetWeatherSnapshot(
            cityName = bundle.city.name,
            isCurrentLocation = bundle.city.isCurrentLocation,
            tomorrowDateLabel = dateLabel,
            weatherLabel = tomorrow.weatherInfo.labelJa,
            weatherCategoryName = tomorrow.weatherInfo.category.name,
            tempMax = tomorrow.tempMax.roundToInt(),
            tempMin = tomorrow.tempMin.roundToInt(),
            precipProbMax = tomorrow.precipProbMax,
            comparisonSummary = comparison?.widgetShortSummary ?: "前日比較なし",
            outerwearBadge = clothing.outerwearBadge,
            styleLabel = "${style.shortLabelJa}・${sensitivity.shortLabelJa}",
            updatedTimeLabel = "$updatedLabel 更新"
        )
    }
}
