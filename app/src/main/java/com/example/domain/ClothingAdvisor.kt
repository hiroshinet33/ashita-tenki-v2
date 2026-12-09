package com.example.domain

import com.example.model.CityLocation
import com.example.model.ClothingRecommendation
import com.example.model.DailyForecast
import com.example.model.DayComparison
import com.example.model.HourlyForecast
import com.example.model.LaundryIndex
import com.example.model.LifeIndices
import com.example.model.LocalStyleNote
import com.example.model.OuterwearLevel
import com.example.model.OutfitGender
import com.example.model.OutfitItems
import com.example.model.OutfitStyle
import com.example.model.SunTimes
import com.example.model.ThermalSensitivity
import com.example.model.TimeOfDaySlot
import com.example.model.UmbrellaIndex
import com.example.model.UmbrellaNeedLevel
import com.example.model.WeatherBundle
import com.example.model.WeatherCodeInfo
import com.example.model.WidgetWeatherSnapshot
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt

object ClothingAdvisor {

    private data class PeriodDefinition(
        val period: String,
        val timeRange: String,
        val hours: List<Int>
    )

    private data class TierTemplate(
        val headline: String,
        val summary: String,
        val outerwear: String,
        val top: String,
        val bottom: String,
        val shoes: String,
        val extra: String
    )

    private enum class RegionalZone {
        OKINAWA,
        PHILIPPINES,
        INDONESIA,
        MALAYSIA,
        VIETNAM,
        HONGKONG,
        COLD_REGION,
        DEFAULT
    }

    private val PERIOD_DEFS = listOf(
        PeriodDefinition("朝", "6–9時", listOf(6, 7, 8, 9)),
        PeriodDefinition("昼", "11–15時", listOf(11, 12, 13, 14, 15)),
        PeriodDefinition("夕", "16–19時", listOf(16, 17, 18, 19)),
        PeriodDefinition("夜", "20–23時", listOf(20, 21, 22, 23))
    )

    private fun avg(nums: List<Number>): Double {
        if (nums.isEmpty()) return 0.0
        return nums.sumOf { it.toDouble() } / nums.size
    }

    private fun pickRepresentativeCode(points: List<HourlyForecast>, fallbackCode: Int): Int {
        if (points.isEmpty()) return fallbackCode
        val precipPoint = points.firstOrNull { WeatherCodeInfo.isRainyOrSnowyCode(it.weatherCode) }
        if (precipPoint != null) return precipPoint.weatherCode
        return points[points.size / 2].weatherCode
    }

    private fun getTierFromEffectiveTemp(effectiveTemp: Int): Int = when {
        effectiveTemp < 7 -> 1
        effectiveTemp < 12 -> 2
        effectiveTemp < 16 -> 3
        effectiveTemp < 21 -> 4
        effectiveTemp < 26 -> 5
        else -> 6
    }

    private fun detectRegionalZone(location: CityLocation?): RegionalZone {
        if (location == null) return RegionalZone.DEFAULT
        val text = "${location.id} ${location.name} ${location.region.orEmpty()}".lowercase(Locale.ROOT)
        return when {
            text.contains("naha") || text.contains("那覇") || text.contains("沖縄") -> RegionalZone.OKINAWA
            text.contains("cebu") || text.contains("セブ") || text.contains("フィリピン") || text.contains("マニラ") -> RegionalZone.PHILIPPINES
            text.contains("jakarta") || text.contains("ジャカルタ") || text.contains("インドネシア") || text.contains("バリ") -> RegionalZone.INDONESIA
            text.contains("kualalumpur") || text.contains("クアラルンプール") || text.contains("マレーシア") || text.contains("ペナン") -> RegionalZone.MALAYSIA
            text.contains("danang") || text.contains("ダナン") || text.contains("ベトナム") || text.contains("ホーチミン") || text.contains("ハノイ") -> RegionalZone.VIETNAM
            text.contains("hongkong") || text.contains("香港") -> RegionalZone.HONGKONG
            text.contains("sapporo") || text.contains("札幌") || text.contains("北海道") ||
                text.contains("sendai") || text.contains("仙台") ||
                text.contains("bishkek") || text.contains("ビシュケク") ||
                text.contains("tianjin") || text.contains("天津") -> RegionalZone.COLD_REGION
            else -> RegionalZone.DEFAULT
        }
    }

    private fun buildTimeSlotAdvice(
        periodDef: PeriodDefinition,
        day: DailyForecast,
        style: OutfitStyle,
        sensitivityOffset: Int,
        gender: OutfitGender,
        regionalZone: RegionalZone
    ): TimeOfDaySlot {
        val matching = day.hourly.filter { it.hour in periodDef.hours }
        val temp = if (matching.isNotEmpty()) {
            avg(matching.map { it.temperature }).roundToInt()
        } else {
            ((day.tempMax + day.tempMin) / 2.0).roundToInt()
        }
        val apparentTemp = if (matching.isNotEmpty()) {
            avg(matching.map { it.apparentTemperature }).roundToInt()
        } else {
            ((day.apparentMax + day.apparentMin) / 2.0).roundToInt()
        }
        val precipitationProbability = if (matching.isNotEmpty()) {
            matching.maxOf { it.precipProbability }
        } else {
            day.precipProbMax
        }
        val windSpeed = if (matching.isNotEmpty()) {
            round(matching.maxOf { it.windSpeed } * 10.0) / 10.0
        } else {
            day.windSpeedMaxMs
        }
        val weatherCode = pickRepresentativeCode(matching, day.weatherCode)

        val windPenalty = when {
            windSpeed >= 6.0 -> 2
            windSpeed >= 4.0 -> 1
            else -> 0
        }
        val felt = apparentTemp - windPenalty + sensitivityOffset
        val isWork = style == OutfitStyle.WORK_SMART
        val isMale = gender == OutfitGender.MALE

        var outerwearNeed: String
        var keyItem: String
        var clothingTip: String

        when {
            felt < 8 -> {
                outerwearNeed = "必須"
                keyItem = if (isWork) {
                    if (isMale) "ウールコート＋スーツ/ニット" else "ロングコート＋タートルニット"
                } else {
                    if (isMale) "ダウン・中綿ジャケット" else "ダウンコート＋厚手ニット"
                }
                clothingTip = if (windSpeed >= 5.0) "冷たい風を防ぐ厚手アウターを" else "防寒アウターと首元の保温が安心"
            }
            felt < 13 -> {
                outerwearNeed = "必須"
                keyItem = if (isWork) {
                    if (isMale) "ステンカラーコート・ジャケット" else "トレンチ・ノーカラーコート"
                } else {
                    if (isMale) "マウンテンパーカー・ブルゾン" else "ボア・キルティングブルゾン"
                }
                clothingTip = "裏地付きの上着でしっかり保温"
            }
            felt < 18 -> {
                outerwearNeed = "推奨"
                keyItem = if (isWork) {
                    if (isMale) "テーラードジャケット＋シャツ" else "ジャケット＋とろみブラウス"
                } else {
                    if (isMale) "パーカー・薄手ジャケット" else "カーディガン・ライトブルゾン"
                }
                clothingTip = "さっと羽織れる1枚があると快適"
            }
            felt < 23 -> {
                outerwearNeed = if (windSpeed >= 5.0) "推奨" else "不要"
                keyItem = when {
                    isWork && regionalZone == RegionalZone.OKINAWA ->
                        if (isMale) "長袖/半袖かりゆしウェア" else "かりゆしブラウス＋羽織"
                    isWork && regionalZone == RegionalZone.PHILIPPINES ->
                        if (isMale) "バロン・タガログ＋スラックス" else "薄手ブラウス＋カーディガン"
                    isWork && regionalZone == RegionalZone.INDONESIA ->
                        if (isMale) "長袖バティックシャツ" else "バティックブラウス＋羽織"
                    isWork && regionalZone == RegionalZone.MALAYSIA ->
                        if (isMale) "長袖シャツ / バティック＋羽織" else "きれいめブラウス＋冷房用カーデ"
                    isWork ->
                        if (isMale) "長袖ドレスシャツ・スラックス" else "長袖ブラウス・きれいめパンツ"
                    else ->
                        if (isMale) "長袖Tシャツ・チェックシャツ" else "長袖カットソー・薄手ブラウス"
                }
                clothingTip = if (windSpeed >= 5.0) "風があるため薄手の羽織を携帯" else "長袖1枚で過ごしやすい陽気"
            }
            felt < 27 -> {
                outerwearNeed = "不要"
                keyItem = when {
                    isWork && regionalZone == RegionalZone.OKINAWA ->
                        if (isMale) "かりゆしウェア（開襟・半袖）" else "かりゆしブラウス・ワンピ"
                    isWork && regionalZone == RegionalZone.PHILIPPINES ->
                        if (isMale) "半袖ポロ・バロン / バロン" else "フィリピニアナ風ブラウス"
                    isWork && regionalZone == RegionalZone.INDONESIA ->
                        if (isMale) "長袖・半袖バティックシャツ" else "バティックブラウス・ワンピ"
                    isWork && regionalZone == RegionalZone.MALAYSIA ->
                        if (isMale) "バティックシャツ / クールビズ" else "バティック風ブラウス＋羽織"
                    isWork ->
                        if (isMale) "クールビズ半袖シャツ" else "半袖ブラウス＋冷房用カーデ"
                    else ->
                        if (isMale) "半袖Tシャツ＋薄手シャツ" else "半袖トップス・ワンピース"
                }
                clothingTip = if (
                    regionalZone == RegionalZone.PHILIPPINES ||
                    regionalZone == RegionalZone.INDONESIA ||
                    regionalZone == RegionalZone.MALAYSIA ||
                    regionalZone == RegionalZone.HONGKONG
                ) {
                    "屋外は快適・室内強冷房用に薄手羽織を"
                } else {
                    "通気性のよい軽やかな服装でOK"
                }
            }
            else -> {
                outerwearNeed = "不要"
                keyItem = when {
                    isWork && regionalZone == RegionalZone.OKINAWA ->
                        if (isMale) "かりゆしウェア（通気素材）" else "かりゆしブラウス・涼感ワンピ"
                    isWork && regionalZone == RegionalZone.PHILIPPINES ->
                        if (isMale) "薄手バロン・ポロバロン" else "涼感ブラウス＋冷房用カーデ"
                    isWork && regionalZone == RegionalZone.INDONESIA ->
                        if (isMale) "涼感バティックシャツ" else "バティック半袖ブラウス"
                    isWork && regionalZone == RegionalZone.MALAYSIA ->
                        if (isMale) "薄手長袖バティック / 半袖シャツ" else "涼感ブラウス＋強冷房用羽織"
                    isWork ->
                        if (isMale) "涼感半袖シャツ・スラックス" else "涼感ブラウス・フレアスカート"
                    else ->
                        if (isMale) "風通しのよい半袖・リネン" else "涼感半袖・ワイドパンツ"
                }
                clothingTip = if (
                    regionalZone == RegionalZone.MALAYSIA ||
                    regionalZone == RegionalZone.PHILIPPINES ||
                    regionalZone == RegionalZone.INDONESIA
                ) {
                    "暑さ対策＋室内の強冷房に羽織を携帯"
                } else {
                    "暑さ対策と水分補給を意識して"
                }
            }
        }

        if (precipitationProbability >= 50) {
            clothingTip = "降水確率${precipitationProbability}%。濡れても乾きやすい素材を"
        }

        return TimeOfDaySlot(
            period = periodDef.period,
            timeRange = periodDef.timeRange,
            temp = temp,
            apparentTemp = apparentTemp,
            precipitationProbability = precipitationProbability,
            windSpeed = windSpeed,
            weatherCode = weatherCode,
            outerwearNeed = outerwearNeed,
            keyItem = keyItem,
            clothingTip = clothingTip
        )
    }

    fun buildOutfitRecommendation(
        day: DailyForecast,
        style: OutfitStyle,
        sensitivity: ThermalSensitivity = ThermalSensitivity.STANDARD,
        gender: OutfitGender = OutfitGender.MALE,
        location: CityLocation? = null
    ): ClothingRecommendation {
        val tempRangeDiff = max(0, day.tempMax - day.tempMin)
        val rainy = day.precipProbMax >= 40 || WeatherCodeInfo.isRainyOrSnowyCode(day.weatherCode)
        val windy = day.windSpeedMaxMs >= 5.5
        val sensitivityOffset = sensitivity.tempOffsetCelsius

        val daytimeApparent = (day.apparentMax * 0.72 + day.apparentMin * 0.28).roundToInt()
        val windAdjustedApparent = daytimeApparent - (if (windy) 2 else 0) + sensitivityOffset
        val adjustedMinApparent = day.apparentMin + sensitivityOffset
        val clothingTier = getTierFromEffectiveTemp(windAdjustedApparent)

        val sensitivityNote = when (sensitivity) {
            ThermalSensitivity.COLD_SENSITIVE -> "（寒がり設定に合わせて少し暖かめの基準）"
            ThermalSensitivity.HEAT_SENSITIVE -> "（暑がり設定に合わせて少し軽めの基準）"
            ThermalSensitivity.STANDARD -> ""
        }

        var outerwearLevel: OuterwearLevel
        var outerwearLabel: String
        var outerwearReason: String

        when {
            adjustedMinApparent < 8 || clothingTier <= 2 -> {
                outerwearLevel = OuterwearLevel.HEAVY
                outerwearLabel = "しっかり防寒の上着が必須"
                val windText = if (windy) "・風速${day.windSpeedMaxMs}m/s" else ""
                outerwearReason = "最低体感${day.apparentMin}℃${windText}で冷え込むため、冬物アウターが欠かせません。$sensitivityNote"
            }
            adjustedMinApparent < 14 || clothingTier == 3 -> {
                outerwearLevel = OuterwearLevel.MEDIUM
                outerwearLabel = "ジャケットや上着が必要"
                outerwearReason = if (tempRangeDiff >= 8) {
                    "寒暖差が${tempRangeDiff}℃あり、朝晩は${day.tempMin}℃まで下がるため脱ぎ着しやすい上着が安心です。$sensitivityNote"
                } else {
                    "最高体感${day.apparentMax}℃前後で肌寒さが残るため、羽織れるジャケットがちょうどよい陽気です。$sensitivityNote"
                }
            }
            adjustedMinApparent < 19 || tempRangeDiff >= 8 || windy -> {
                outerwearLevel = OuterwearLevel.LIGHT
                outerwearLabel = "軽い羽織ものがあると安心"
                outerwearReason = if (tempRangeDiff >= 8) {
                    "日中は過ごしやすいものの寒暖差が${tempRangeDiff}℃あるため、朝夕用に薄手のカーディガンやシャツが活躍します。$sensitivityNote"
                } else {
                    val windPart = if (windy) "やや強い風や" else ""
                    "日中は上着いらずでも、${windPart}朝晩の涼しさ対策に薄手の羽織が便利です。$sensitivityNote"
                }
            }
            else -> {
                outerwearLevel = OuterwearLevel.NONE
                outerwearLabel = "上着は基本的に不要"
                outerwearReason = "朝晩も${day.tempMin}℃以上を保ち、冷房対策の薄手アイテム以外は身軽に過ごせます。$sensitivityNote"
            }
        }

        val regionalZone = detectRegionalZone(location)

        val workMaleByTier = mapOf(
            1 to TierTemplate(
                headline = "防寒コートと厚手ニットで冬の通勤防寒",
                summary = "最高${day.tempMax}℃・最低${day.tempMin}℃の厳しい寒さ。保温インナーとスーツの上から羽織れる冬コートで冷気を防ぎましょう。",
                outerwear = "ウールロングコート / 防風ビジネスダウン",
                top = "長袖シャツ＋厚手タートル・Vネックニット",
                bottom = "ウールスラックス（保温インナー推奨）",
                shoes = if (rainy) "防水レザーブーツ・撥水革靴" else "レザービジネスシューズ",
                extra = "マフラー・手袋・保湿リップ"
            ),
            2 to TierTemplate(
                headline = "ビジネスコート＋重ね着で温度調節",
                summary = "体感${day.apparentMin}〜${day.apparentMax}℃の肌寒い一日。移動中と暖房の効いた室内の温度差に重ね着で対応しましょう。",
                outerwear = "チェスターコート / キルティングジャケット",
                top = "長袖ドレスシャツ＋薄手ウールベスト/ニット",
                bottom = "ウール混スラックス",
                shoes = if (rainy) "撥水革靴・ローファー" else "革靴・ビジネスシューズ",
                extra = if (windy) "防風マフラー・折りたたみ傘" else "薄手ネクタイ/ポケットチーフ"
            ),
            3 to TierTemplate(
                headline = "ジャケット・ステンカラーが主役の装い",
                summary = "日中は穏やかでも朝晩は冷えます。きれいめなジャケットや軽めコートを軸に清潔感のある仕事スタイルを。",
                outerwear = "ステンカラーコート / テーラードジャケット",
                top = "オックスフォード・ブロード長袖シャツ",
                bottom = "センタープレススラックス・チノスラックス",
                shoes = if (rainy) "晴雨兼用ビジネスシューズ" else "ローファー・革靴",
                extra = if (tempRangeDiff >= 8) "温度調節用カーディガン" else "ハンカチ・ベルト"
            ),
            4 to TierTemplate(
                headline = "長袖シャツ＋軽めジャケットの快適スタイル",
                summary = "最高${day.tempMax}℃で過ごしやすい陽気。日中はジャケットを脱いで長袖シャツ1枚でも快適に働けます。",
                outerwear = "軽量ジャケット / 薄手カーディガン",
                top = "長袖ドレスシャツ（ノーネクタイ可）",
                bottom = "通気性スラックス・きれいめチノ",
                shoes = if (rainy) "撥水ローファー" else "革靴・ローファー",
                extra = if (day.uvIndexMax >= 5.0) "UVカット眼鏡" else "ハンカチ"
            ),
            5 to TierTemplate(
                headline = "涼感シャツが主役の爽やかビジネス",
                summary = "体感${day.apparentMax}℃と暖かめ。屋外は半袖で快適ですが、会議室や電車の冷房対策に薄手の羽織があると安心です。",
                outerwear = "持ち歩き用の薄手ジャケット・カーディガン",
                top = "半袖ビジネスシャツ・きれいめポロシャツ",
                bottom = "クールビズ用薄手スラックス",
                shoes = "通気性のよい革靴・ローファー",
                extra = if (day.uvIndexMax >= 6.0) "晴雨兼用傘・飲み物" else "汗拭きシート"
            ),
            6 to TierTemplate(
                headline = "吸汗速乾の半袖で暑さ対策を最優先",
                summary = "最高${day.tempMax}℃（体感${day.apparentMax}℃）の暑さ。速乾素材の半袖シャツで蒸れを防ぎ、水分補給をこまめに。",
                outerwear = "基本不要（強冷房用に薄手シャツ/羽織1枚）",
                top = "接触冷感半袖シャツ・通気性ポロシャツ",
                bottom = "軽量サマースラックス",
                shoes = "通気性の高いビジネスシューズ",
                extra = "晴雨兼用傘・ハンカチ・水分補給"
            )
        )

        val workFemaleByTier = mapOf(
            1 to TierTemplate(
                headline = "ロングコートと厚手ニットで冬のきれいめ防寒",
                summary = "最高${day.tempMax}℃・最低${day.tempMin}℃の厳しい寒さ。首元まで暖かいニットとコート、足元の防寒で冷え対策を。",
                outerwear = "ウールロングコート / きれいめダウンコート",
                top = "厚手タートルニット・ブラウス＋保温インナー",
                bottom = "裏起毛ワイドパンツ / 厚手タイツ＋ミモレ丈スカート",
                shoes = if (rainy) "防水ショートブーツ・撥水パンプス" else "ショートブーツ・革パンプス",
                extra = "大判ストール・手袋・保湿リップ"
            ),
            2 to TierTemplate(
                headline = "きれいめコート＋ブラウス＆ニットの重ね着",
                summary = "体感${day.apparentMin}〜${day.apparentMax}℃の肌寒い一日。室内暖房に合わせて脱ぎ着しやすいカーディガン重ね着が便利です。",
                outerwear = "チェスターコート / トレンチ（ライナー付）",
                top = "長袖ブラウス＋薄手ハイゲージニット",
                bottom = "ウール混パンツ / タイツ＋きれいめスカート",
                shoes = if (rainy) "撥水ローファー・レインパンプス" else "パンプス・ローファー",
                extra = if (windy) "防風ストール・折りたたみ傘" else "薄手ストール"
            ),
            3 to TierTemplate(
                headline = "トレンチやノーカラージャケットが映える装い",
                summary = "日中は穏やかでも朝晩はひんやり。軽やかなトレンチやジャケットで上品なオフィススタイルがまとまります。",
                outerwear = "トレンチコート / ノーカラージャケット",
                top = "とろみブラウス・きれいめ長袖カットソー",
                bottom = "センタープレスパンツ / プリーツ・タイトスカート",
                shoes = if (rainy) "晴雨兼用パンプス" else "パンプス・フラットローファー",
                extra = if (tempRangeDiff >= 8) "温度調節用カーディガン" else "スカーフ・ハンカチ"
            ),
            4 to TierTemplate(
                headline = "長袖ブラウスと薄手カーデの軽やかな装い",
                summary = "最高${day.tempMax}℃で快適。日中はブラウス1枚でも過ごしやすい爽やかな陽気です。",
                outerwear = "薄手カーディガン / ノーカラージャケット",
                top = "長袖ブラウス・7分袖きれいめシャツ",
                bottom = "テーパードパンツ / フレアスカート",
                shoes = if (rainy) "撥水フラットシューズ" else "パンプス・ローファー",
                extra = if (day.uvIndexMax >= 5.0) "日焼け止め・UVカット眼鏡" else "軽量の羽織り"
            ),
            5 to TierTemplate(
                headline = "通気性のよいブラウスで爽やかオフィスコーデ",
                summary = "体感${day.apparentMax}℃と暖かめ。オフィスの冷房や夕方の涼しさに備えて薄手のカーディガンをバッグに。",
                outerwear = "持ち歩き用の薄手カーディガン",
                top = "半袖ブラウス・シフォン・リネン混シャツ",
                bottom = "薄手スラックス / 通気性ロングスカート",
                shoes = "通気性のよいパンプス・ローファー",
                extra = if (day.uvIndexMax >= 6.0) "晴雨兼用日傘・飲み物" else "汗拭きシート・日焼け止め"
            ),
            6 to TierTemplate(
                headline = "涼感素材のブラウス・ワンピで暑さ対策",
                summary = "最高${day.tempMax}℃（体感${day.apparentMax}℃）の暑さ。肌離れのよい涼感素材を選び、冷房対策の羽織りも携行を。",
                outerwear = "基本不要（冷房対策に薄手UVカーディガン）",
                top = "接触冷感半袖ブラウス / きれいめサマーワンピース",
                bottom = "軽量ワイドパンツ / 涼しいフレアスカート",
                shoes = "通気性の高いパンプス・きれいめサンダル",
                extra = "晴雨兼用日傘・日焼け止め・水分補給"
            )
        )

        val casualMaleByTier = mapOf(
            1 to TierTemplate(
                headline = "ダウンジャケットで暖かさ最優先の冬コーデ",
                summary = "最高${day.tempMax}℃・最低${day.tempMin}℃の真冬の寒さ。防風ダウンの中にしっかり着込んでお出かけを。",
                outerwear = "ダウンジャケット / 防風ボアブルゾン",
                top = "裏起毛スウェット・厚手ニット＋保温インナー",
                bottom = "暖パン・厚手デニム",
                shoes = if (rainy) "防水スニーカー・アウトドアブーツ" else "レザースニーカー・ブーツ",
                extra = "ニット帽・マフラー・カイロ"
            ),
            2 to TierTemplate(
                headline = "マウンテンパーカーやブルゾンが活躍する日",
                summary = "体感${day.apparentMin}〜${day.apparentMax}℃。動くと少し温まりますが、風を通さないアウターがあると安心です。",
                outerwear = "マウンテンパーカー / 中綿ブルゾン",
                top = "クルーネックニット・スウェット",
                bottom = "デニム・チノパン・カーゴパンツ",
                shoes = if (rainy) "撥水スニーカー" else "スニーカー・カジュアルブーツ",
                extra = if (windy) "ネックウォーマー" else "折りたたみエコバッグ"
            ),
            3 to TierTemplate(
                headline = "ライトアウターを羽織る快適カジュアル",
                summary = "最高${day.tempMax}℃・寒暖差${tempRangeDiff}℃。日中のお出かけは軽やかに、朝晩はサッと羽織れるスタイルが最適です。",
                outerwear = "デニムジャケット / コーチジャケット",
                top = "長袖Tシャツ＋カーディガンやフランネルシャツ",
                bottom = "ワイドデニム・チノパン",
                shoes = if (rainy) "防水スニーカー" else "ローカットスニーカー",
                extra = "上着を入れられるトートバッグ"
            ),
            4 to TierTemplate(
                headline = "ロンTやシャツ1枚で気持ちよく過ごせる日",
                summary = "日中の体感は${day.apparentMax}℃前後。散歩や外出にもぴったりな、動きやすい長袖スタイルがおすすめです。",
                outerwear = "薄手パーカー / 羽織りシャツ",
                top = "長袖カットソー・オックスフォードシャツ",
                bottom = "チノパン・リラックスパンツ",
                shoes = "履き慣れたスニーカー",
                extra = if (day.uvIndexMax >= 5.0) "キャップ・サングラス" else "薄手バッグ"
            ),
            5 to TierTemplate(
                headline = "半袖Tシャツ＋薄手シャツで体温調整",
                summary = "昼間は半袖で快適な暖かさ。夕方以降や冷房の効いた店内向けに薄いシャツを羽織れるようにすると重宝します。",
                outerwear = "肩掛けできる薄手リネンシャツ",
                top = "半袖Tシャツ・ポロシャツ",
                bottom = "軽めデニム・イージーパンツ",
                shoes = "スニーカー・スポーツサンダル",
                extra = "キャップ・こまめな水分補給"
            ),
            6 to TierTemplate(
                headline = "風通しのよい半袖・夏素材で身軽に",
                summary = "最高${day.tempMax}℃の暑さ。綿やリネンなど風を通す素材を選び、直射日光対策も忘れずに。",
                outerwear = "不要（日差しが強い日はUV羽織が便利）",
                top = "綿100%半袖Tシャツ・オープンカラーシャツ",
                bottom = "ショートパンツ・薄手イージーパンツ",
                shoes = "通気性スニーカー・サンダル",
                extra = "キャップ・日焼け止め・マイボトル"
            )
        )

        val casualFemaleByTier = mapOf(
            1 to TierTemplate(
                headline = "ダウンやロングボアコートで暖かさ最優先",
                summary = "最高${day.tempMax}℃・最低${day.tempMin}℃の真冬の寒さ。防風アウターと首元・足元の保温でしっかり暖かく。",
                outerwear = "ダウンコート / 防風ボアジャケット",
                top = "厚手ニット・フリース＋保温インナー",
                bottom = "裏起毛パンツ / 暖かタイツ＋ロングスカート",
                shoes = if (rainy) "防水ブーツ・撥水スニーカー" else "ムートンブーツ・厚底スニーカー",
                extra = "マフラー・手袋・カイロ"
            ),
            2 to TierTemplate(
                headline = "キルティングやブルゾンが活躍する冬カジュアル",
                summary = "体感${day.apparentMin}〜${day.apparentMax}℃。軽くて暖かいブルゾンにニットやスウェットを合わせるのが快適です。",
                outerwear = "キルティングジャケット / マウンテンパーカー",
                top = "ケーブルニット・裏毛スウェット",
                bottom = "ワイドデニム / ニット・ロングスカート",
                shoes = if (rainy) "撥水スニーカー" else "スニーカー・ショートブーツ",
                extra = if (windy) "大判ストール" else "トートバッグ"
            ),
            3 to TierTemplate(
                headline = "ライトアウターやジレで楽しむ春・秋カジュアル",
                summary = "最高${day.tempMax}℃・寒暖差${tempRangeDiff}℃。朝晩は羽織り、日中は軽やかに過ごせるレイヤードが最適です。",
                outerwear = "デニムジャケット / 軽めブルゾン",
                top = "ロンT・薄手ニット＋カーディガン",
                bottom = "デニム・フレアスカート・ワイドパンツ",
                shoes = if (rainy) "防水キャンバススニーカー" else "ローカットスニーカー・ローファー",
                extra = "脱いだ上着を入れられるバッグ"
            ),
            4 to TierTemplate(
                headline = "ブラウスやロンT1枚で軽やかに過ごせる日",
                summary = "日中の体感は${day.apparentMax}℃前後。街歩きやカフェにもぴったりな動きやすい長袖スタイルがおすすめです。",
                outerwear = "薄手カーディガン / ジップパーカー",
                top = "ボーダーロンT・コットンブラウス",
                bottom = "リラックスパンツ・ロングスカート",
                shoes = "履き慣れたスニーカー・バレエシューズ",
                extra = if (day.uvIndexMax >= 5.0) "キャップ・日焼け止め" else "薄手ストール"
            ),
            5 to TierTemplate(
                headline = "半袖トップス＋薄手カーデで快適に",
                summary = "昼間は半袖で過ごせる暖かさ。店内の冷房や日差し対策に薄手のカーディガンやシャツがあると安心です。",
                outerwear = "肩掛けできる薄手カーディガン・シアーシャツ",
                top = "半袖Tシャツ・ブラウス・ワンピース",
                bottom = "リネンパンツ・軽めデニム・スカート",
                shoes = "スニーカー・ストラップサンダル",
                extra = "帽子・日焼け止め・飲み物"
            ),
            6 to TierTemplate(
                headline = "風通しのよいワンピースや半袖で涼しく",
                summary = "最高${day.tempMax}℃の暑さ。綿やリネンなど風を通す素材を選び、日差し・熱中症対策も意識しましょう。",
                outerwear = "不要（屋外ではUVカットパーカーが便利）",
                top = "リネン半袖ブラウス / 涼感ワンピース",
                bottom = "薄手ワイドパンツ・ショートパンツ",
                shoes = "通気性スニーカー・サンダル",
                extra = "日傘・帽子・日焼け止め・マイボトル"
            )
        )

        val chosenTable = when (style) {
            OutfitStyle.WORK_SMART -> if (gender == OutfitGender.MALE) workMaleByTier else workFemaleByTier
            OutfitStyle.HOLIDAY_CASUAL -> if (gender == OutfitGender.MALE) casualMaleByTier else casualFemaleByTier
        }
        val baseChosen = chosenTable.getValue(clothingTier)
        val isMale = gender == OutfitGender.MALE

        var outerwearItem = baseChosen.outerwear
        var topItem = baseChosen.top
        var bottomItem = baseChosen.bottom
        var shoesItem = baseChosen.shoes
        val extraItem = if (rainy) "${baseChosen.extra}・傘" else baseChosen.extra
        var headline = baseChosen.headline
        var summary = baseChosen.summary
        var localStyleNote: LocalStyleNote? = null

        if (style == OutfitStyle.WORK_SMART) {
            when {
                regionalZone == RegionalZone.OKINAWA && clothingTier >= 4 -> {
                    outerwearLevel = OuterwearLevel.NONE
                    outerwearLabel = "ジャケット不要（かりゆし正装OK）"
                    outerwearReason = "沖縄では暖かい時期、ジャケット・ネクタイなしの「かりゆしウェア」が公式のビジネス正装として定着しています。$sensitivityNote"
                    headline = if (isMale) "かりゆしウェアで爽やかな沖縄ビジネス正装" else "かりゆしブラウス・ワンピで涼やかな仕事スタイル"
                    summary = "最高${day.tempMax}℃の沖縄では、伝統柄や涼感素材のかりゆしウェアがスーツと同等の正装として活躍します。"
                    outerwearItem = "基本不要（冷房対策の薄手カーディガン任意）"
                    topItem = if (isMale) "かりゆしウェア（開襟・ボタンダウン）" else "かりゆしブラウス・かりゆしワンピース"
                    bottomItem = if (isMale) "スラックス（裾出し着用可）" else "きれいめパンツ・スカート"
                    localStyleNote = LocalStyleNote(
                        title = "現地の仕事服：沖縄の「かりゆしウェア」",
                        detail = "自治体や企業・冠婚葬祭でも認められた沖縄の正装です。通気性が高く、ジャケットなしで快適にビジネス対応できます。"
                    )
                }
                regionalZone == RegionalZone.PHILIPPINES && clothingTier >= 4 -> {
                    outerwearLevel = OuterwearLevel.NONE
                    outerwearLabel = "バロン等の軽い正装＋室内冷房用羽織"
                    outerwearReason = "セブなどフィリピンでは暑い気候に合わせ、軽い天然繊維のシャツ「バロン・タガログ」等が正装です。一方、オフィス内の冷房は非常に強いため羽織の携帯が安心です。$sensitivityNote"
                    headline = if (isMale) "バロン・タガログ / ポロ・バロンで現地の正装" else "フィリピニアナ風ブラウス＋冷房対策の羽織"
                    summary = "最高${day.tempMax}℃の現地気候に最適。スーツの代わりに薄手の正装シャツを着て、強い室内冷房にはカーディガン等で備えましょう。"
                    outerwearItem = "屋外不要（室内強冷房用に薄手カーデ・ジャケット携帯）"
                    topItem = if (isMale) "バロン・タガログ（長袖正装）または半袖ポロ・バロン" else "フィリピニアナ風ブラウス / きれいめ半袖ブラウス"
                    bottomItem = if (isMale) "黒または濃色のスラックス" else "きれいめスラックス・ミディ丈スカート"
                    localStyleNote = LocalStyleNote(
                        title = "現地の仕事服：フィリピンの「バロン・タガログ / ポロ・バロン」",
                        detail = "パイナップル繊維など通気性の高い軽い刺繍シャツが公式の正装です。日常ビジネスは半袖のポロ・バロン、式典や重要会議は長袖バロンが定番です。"
                    )
                }
                regionalZone == RegionalZone.INDONESIA && clothingTier >= 4 -> {
                    outerwearLevel = OuterwearLevel.NONE
                    outerwearLabel = "ジャケット不要（バティック正装）＋冷房用羽織"
                    outerwearReason = "インドネシアでは「バティック」がスーツと同格の正装です。日中はジャケット不要で過ごせますが、室内の強冷房用に薄手の羽織があると快適です。$sensitivityNote"
                    headline = if (isMale) "伝統柄の長袖バティックシャツで現地ビジネス正装" else "バティックブラウス・ワンピースで品のある仕事服"
                    summary = "最高${day.tempMax}℃のジャカルタでは、通気性のよいバティックがビジネス・公的会議の正式スタイルとして定着しています。"
                    outerwearItem = "基本不要（オフィス冷房対策の薄手ジャケット/カーデ）"
                    topItem = if (isMale) "長袖バティックシャツ（日常業務は半袖も可）" else "バティック柄きれいめブラウス・ワンピース"
                    bottomItem = if (isMale) "ダークスラックス" else "スラックス・ロングスカート"
                    localStyleNote = LocalStyleNote(
                        title = "現地の仕事服：インドネシアの「バティック」",
                        detail = "ジャカルタのオフィスや式典では、ろうけつ染め柄の長袖バティックシャツ／ブラウスがスーツ・ネクタイ同等の公式正装として着用されます。"
                    )
                }
                regionalZone == RegionalZone.MALAYSIA && clothingTier >= 4 -> {
                    outerwearItem = "屋外不要（オフィス・商業施設の強冷房用にジャケット/カーデ必須）"
                    localStyleNote = LocalStyleNote(
                        title = "現地の仕事服：マレーシアの「バティック」と強冷房対策",
                        detail = "クアラルンプールではスーツのほか、木曜や公式場面でマレーシア・バティック（長袖シャツやバジュ・クルン風ブラウス）も正装として親しまれています。室内冷房が非常に強いため、羽織物の携帯が必須です。"
                    )
                }
                regionalZone == RegionalZone.VIETNAM && clothingTier >= 4 -> {
                    localStyleNote = LocalStyleNote(
                        title = "現地の仕事服：クールビズ＋スコール対策",
                        detail = "ダナンなどベトナムの日常ビジネスはノージャケットの涼感シャツが主流です。式典では女性の正装「アオザイ」も選ばれます。急な雨に備え晴雨兼用靴が便利です。"
                    )
                }
                regionalZone == RegionalZone.HONGKONG && clothingTier >= 5 -> {
                    localStyleNote = LocalStyleNote(
                        title = "現地の仕事服：屋外の蒸し暑さと室内の強冷房",
                        detail = "香港のオフィスや商業施設は冷房が非常に強いため、外では涼しい半袖でも必ずバッグに入る薄手ジャケットやカーディガンを持参するのが現地の定番です。"
                    )
                }
                regionalZone == RegionalZone.COLD_REGION && clothingTier <= 2 -> {
                    shoesItem = if (isMale) "防滑ソール防水ビジネスシューズ・ブーツ" else "防滑ソール防水ショートブーツ"
                    localStyleNote = LocalStyleNote(
                        title = "寒冷地の仕事服：足元の防滑・防風対策",
                        detail = "氷点下や積雪の朝晩に備え、滑りにくい防滑ソールの靴と風を通さない防寒アウター、手袋・マフラーの併用をおすすめします。"
                    )
                }
            }
        }

        val timeSlots = PERIOD_DEFS.map { def ->
            buildTimeSlotAdvice(def, day, style, sensitivityOffset, gender, regionalZone)
        }

        return ClothingRecommendation(
            outerwearLevel = outerwearLevel,
            outerwearLabel = outerwearLabel,
            outerwearReason = outerwearReason,
            headline = headline,
            summary = summary,
            tempRangeDiff = tempRangeDiff,
            clothingTier = clothingTier,
            localStyleNote = localStyleNote,
            items = OutfitItems(
                outerwear = outerwearItem,
                top = topItem,
                bottom = bottomItem,
                shoes = shoesItem,
                extra = extraItem
            ),
            timeSlots = timeSlots
        )
    }

    private fun formatHHMM(iso: String): String {
        if (iso.length < 16) return "--:--"
        return iso.substring(11, 16)
    }

    private fun calcDaylightText(sunrise: String, sunset: String): String {
        if (sunrise.isBlank() || sunset.isBlank()) return "—"
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US)
        val sDate = runCatching { fmt.parse(sunrise.take(16)) }.getOrNull() ?: return "—"
        val eDate = runCatching { fmt.parse(sunset.take(16)) }.getOrNull() ?: return "—"
        val diffMins = max(0, ((eDate.time - sDate.time) / 60000.0).roundToInt())
        return "${diffMins / 60}時間${diffMins % 60}分"
    }

    fun computeLifeIndices(day: DailyForecast): LifeIndices {
        val daytimeHours = day.hourly.filter { it.hour in 6..23 }
        val relevantHours = daytimeHours.ifEmpty { day.hourly }
        val maxProb = if (relevantHours.isNotEmpty()) {
            relevantHours.maxOf { it.precipProbability }
        } else {
            day.precipProbMax
        }
        val rainyHours = relevantHours.filter {
            it.precipProbability >= 45 || WeatherCodeInfo.isRainyOrSnowyCode(it.weatherCode)
        }
        val peakHour = relevantHours.maxByOrNull { it.precipProbability }

        val umbrella = when {
            maxProb >= 60 || rainyHours.size >= 4 -> UmbrellaIndex(
                needLevel = UmbrellaNeedLevel.HIGH,
                title = "傘が必須",
                label = "長傘が安心",
                detail = if (peakHour != null) {
                    "${peakHour.hour}時台を中心に降水確率${maxProb}%。外出時はしっかりした傘をお持ちください。"
                } else {
                    "降水確率${maxProb}%のため雨具が必要です。"
                },
                maxProb = maxProb
            )
            maxProb >= 35 || rainyHours.isNotEmpty() -> UmbrellaIndex(
                needLevel = UmbrellaNeedLevel.MEDIUM,
                title = "折りたたみ傘を携帯",
                label = "折りたたみ傘推奨",
                detail = if (peakHour != null) {
                    "${peakHour.hour}時ごろに降水確率${maxProb}%。バッグに折りたたみ傘があると安心です。"
                } else {
                    "にわか雨の可能性があるため折りたたみ傘が安心です。"
                },
                maxProb = maxProb
            )
            maxProb >= 20 -> UmbrellaIndex(
                needLevel = UmbrellaNeedLevel.LOW,
                title = "念のため注意",
                label = "ほぼ不要",
                detail = "最大降水確率${maxProb}%。大きな崩れはなさそうですが、空模様の変化にご注意ください。",
                maxProb = maxProb
            )
            else -> UmbrellaIndex(
                needLevel = UmbrellaNeedLevel.NONE,
                title = "傘は不要",
                label = "傘いらず",
                detail = "一日を通して降水確率${maxProb}%以下。傘を持たずに身軽に出かけられます。",
                maxProb = maxProb
            )
        }

        // Laundry index (focus on 09:00 - 16:00)
        val dryHours = day.hourly.filter { it.hour in 9..16 }
        val sampleHours = dryHours.ifEmpty { day.hourly }
        val avgHumidity = if (sampleHours.isNotEmpty()) avg(sampleHours.map { it.humidity }) else 60.0
        val maxDryRainProb = if (sampleHours.isNotEmpty()) {
            sampleHours.maxOf { it.precipProbability }
        } else {
            day.precipProbMax
        }
        val hasDryRainCode = sampleHours.any { WeatherCodeInfo.isRainyOrSnowyCode(it.weatherCode) }
        val avgTemp = if (sampleHours.isNotEmpty()) avg(sampleHours.map { it.temperature }) else day.tempMax.toDouble()
        val avgWind = if (sampleHours.isNotEmpty()) avg(sampleHours.map { it.windSpeed }) else day.windSpeedMaxMs

        var score = 78
        val sunnyCount = sampleHours.count { it.weatherCode <= 1 }
        val partlyCount = sampleHours.count { it.weatherCode == 2 }
        val halfLen = (sampleHours.size + 1) / 2
        val fourTenthsLen = kotlin.math.ceil(sampleHours.size * 0.4).toInt()

        score += when {
            hasDryRainCode || maxDryRainProb >= 55 -> -55
            maxDryRainProb >= 30 -> -28
            sampleHours.isNotEmpty() && sunnyCount >= halfLen -> 18
            sampleHours.isNotEmpty() && partlyCount >= fourTenthsLen -> 6
            else -> -8
        }

        if (avgHumidity >= 75.0) score -= 16
        else if (avgHumidity <= 50.0) score += 10

        if (avgTemp >= 22.0) score += 6
        else if (avgTemp < 8.0) score -= 10

        if (avgWind in 2.0..6.0) score += 6
        else if (avgWind > 8.5) score -= 12

        score = max(5, min(100, score))

        val laundryLabel: String
        val bestWindow: String
        val laundryDetail: String
        when {
            score >= 80 -> {
                laundryLabel = "よく乾く"
                bestWindow = "9時〜15時が絶好"
                laundryDetail = if (avgWind > 6.0) {
                    "日差しでよく乾きますが風が強め。ハンガーはしっかり固定を。"
                } else {
                    "太陽とほどよい風でシーツや厚手の衣類もすっきり乾きます。"
                }
            }
            score >= 60 -> {
                laundryLabel = "外干しOK"
                bestWindow = "10時〜15時"
                laundryDetail = "日中のうちに十分乾きやすい天気です。厚手ものは風通しのよい場所へ。"
            }
            score >= 40 -> {
                laundryLabel = "乾きにくい"
                bestWindow = "短時間・半日干し"
                laundryDetail = "雲が広がりやすいため、乾き残りに注意。仕上げは室内干しが安心です。"
            }
            else -> {
                laundryLabel = "部屋干し必須"
                bestWindow = "終日・室内干し"
                laundryDetail = "雨や高い湿度が予想されます。無理せず室内干しや乾燥機能を活用しましょう。"
            }
        }

        return LifeIndices(
            umbrella = umbrella,
            laundry = LaundryIndex(
                score = score,
                label = laundryLabel,
                detail = laundryDetail,
                bestWindow = bestWindow
            ),
            sun = SunTimes(
                sunriseTime = formatHHMM(day.sunriseIso),
                sunsetTime = formatHHMM(day.sunsetIso),
                daylightText = calcDaylightText(day.sunriseIso, day.sunsetIso)
            )
        )
    }

    private fun describeTempDeltaPhrase(feltDiff: Int): String = when {
        feltDiff <= -5 -> "ぐっと寒い"
        feltDiff <= -2 -> "少し寒い"
        feltDiff >= 5 -> "ぐっと暖かい"
        feltDiff >= 2 -> "少し暖かい"
        else -> "同じくらい"
    }

    private fun formatSignedDeg(diff: Int): String = when {
        diff > 0 -> "+${diff}℃"
        diff < 0 -> "${diff}℃"
        else -> "±0℃"
    }

    fun buildDayComparison(
        targetDay: DailyForecast,
        selectedDayIndex: Int,
        allDays: List<DailyForecast>,
        yesterday: DailyForecast?
    ): DayComparison? {
        val referenceDay = if (selectedDayIndex == 0) {
            yesterday
        } else {
            allDays.getOrNull(selectedDayIndex - 1)
        } ?: return null

        val referenceLabel = when (selectedDayIndex) {
            0 -> "昨日"
            1 -> "今日（前日）"
            else -> "前日"
        }

        val maxTempDiff = targetDay.tempMax - referenceDay.tempMax
        val minTempDiff = targetDay.tempMin - referenceDay.tempMin
        val apparentMaxDiff = targetDay.apparentMax - referenceDay.apparentMax
        val apparentMinDiff = targetDay.apparentMin - referenceDay.apparentMin
        val feltDiff = (apparentMaxDiff * 0.65 + apparentMinDiff * 0.35).roundToInt()

        val phrase = describeTempDeltaPhrase(feltDiff)
        val verdictLabel = "${referenceLabel}より$phrase"

        val adviceText = when {
            feltDiff <= -5 ->
                "${referenceLabel}より体感で${abs(feltDiff)}℃ほど冷え込みます。${referenceLabel}の服装にもう1枚しっかり防寒を足すのが安心です。"
            feltDiff <= -2 ->
                "${referenceLabel}より少しひんやりした体感です。${referenceLabel}の装いに羽織ものやインナーをプラスすると快適に過ごせます。"
            feltDiff >= 5 ->
                "${referenceLabel}より体感で${feltDiff}℃ほど暖かくなります。厚着しすぎないよう調節しやすい重ね着がおすすめです。"
            feltDiff >= 2 ->
                "${referenceLabel}より穏やかで少し暖かい陽気です。日中は少し軽めの服装でも心地よく過ごせます。"
            minTempDiff <= -3 ->
                "日中は${referenceLabel}と同じくらいですが、朝晩は${abs(minTempDiff)}℃ほど冷え込むため早朝・夜の防寒に注意してください。"
            else ->
                "気温・体感ともに${referenceLabel}と同じくらいのペースです。${referenceLabel}の服装を目安に選んで問題ありません。"
        }

        val yesterdayDiffSummary = if (selectedDayIndex >= 1 && yesterday != null) {
            val yMaxDiff = targetDay.tempMax - yesterday.tempMax
            val yAppDiff = (
                (targetDay.apparentMax - yesterday.apparentMax) * 0.65 +
                    (targetDay.apparentMin - yesterday.apparentMin) * 0.35
                ).roundToInt()
            val yPhrase = describeTempDeltaPhrase(yAppDiff)
            "昨日と比べると 最高${formatSignedDeg(yMaxDiff)}（$yPhrase）"
        } else {
            null
        }

        return DayComparison(
            referenceLabel = referenceLabel,
            maxTempDiff = maxTempDiff,
            minTempDiff = minTempDiff,
            apparentMaxDiff = apparentMaxDiff,
            apparentMinDiff = apparentMinDiff,
            verdictLabel = verdictLabel,
            adviceText = adviceText,
            yesterdayDiffSummary = yesterdayDiffSummary
        )
    }

    fun buildWidgetSnapshot(
        bundle: WeatherBundle,
        style: OutfitStyle,
        sensitivity: ThermalSensitivity,
        gender: OutfitGender = OutfitGender.MALE
    ): WidgetWeatherSnapshot? {
        val tomorrow = bundle.tomorrow ?: return null
        val tomorrowIndex = bundle.days.indexOfFirst { it.dateIso == tomorrow.dateIso }
            .takeIf { it >= 0 } ?: 1
        val clothing = buildOutfitRecommendation(tomorrow, style, sensitivity, gender, bundle.city)
        val comparison = buildDayComparison(tomorrow, tomorrowIndex, bundle.days, bundle.yesterday)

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
        }.getOrDefault("明日")

        val updatedLabel = SimpleDateFormat("HH:mm", Locale.JAPAN).format(Date())
        val shortComp = comparison?.let {
            val sign = if (it.maxTempDiff > 0) "+${it.maxTempDiff}" else "${it.maxTempDiff}"
            "今日比 ${sign}℃（${it.verdictLabel.removePrefix("今日（前日）より")}）"
        } ?: "前日比なし"

        return WidgetWeatherSnapshot(
            cityName = bundle.city.name,
            isCurrentLocation = bundle.city.isCurrentLocation,
            tomorrowDateLabel = dateLabel,
            weatherLabel = tomorrow.weatherInfo.labelJa,
            weatherCategoryName = tomorrow.weatherInfo.category.name,
            tempMax = tomorrow.tempMax,
            tempMin = tomorrow.tempMin,
            precipProbMax = tomorrow.precipProbMax,
            comparisonSummary = shortComp,
            outerwearLabel = clothing.outerwearLabel,
            styleLabel = "${gender.labelJa}・${style.shortLabelJa}・${sensitivity.shortLabelJa}",
            updatedTimeLabel = "$updatedLabel 更新"
        )
    }
}
