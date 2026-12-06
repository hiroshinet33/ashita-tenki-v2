package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Dehaze
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.HourlyForecast
import com.example.model.OuterwearLevel
import com.example.model.WeatherCategory
import com.example.model.WeatherCodeInfo
import com.example.ui.theme.MorningCloudBackground
import com.example.ui.theme.OuterwearHeavyBg
import com.example.ui.theme.OuterwearHeavyFg
import com.example.ui.theme.OuterwearJacketBg
import com.example.ui.theme.OuterwearJacketFg
import com.example.ui.theme.OuterwearLightBg
import com.example.ui.theme.OuterwearLightFg
import com.example.ui.theme.OuterwearNoneBg
import com.example.ui.theme.OuterwearNoneFg
import com.example.ui.theme.OuterwearWarmBg
import com.example.ui.theme.OuterwearWarmFg
import com.example.ui.theme.SkyTopTint
import com.example.ui.theme.TwilightNavyBackground
import com.example.ui.theme.WarmSunlightBottom
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun SunlitSkyBackdrop(modifier: Modifier = Modifier) {
    val isDark = isSystemInDarkTheme()
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (isDark) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF102242),
                        TwilightNavyBackground,
                        Color(0xFF0A1426)
                    )
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x28FBBF24),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.85f, h * 0.06f),
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = Offset(w * 0.85f, h * 0.06f)
            )
        } else {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        SkyTopTint,
                        MorningCloudBackground,
                        WarmSunlightBottom
                    )
                )
            )
            // Soft warm sun halo in upper-right sky
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x55FFE082),
                        Color(0x1FFDE68A),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.86f, h * 0.05f),
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = Offset(w * 0.86f, h * 0.05f)
            )
            // Subtle drifting cloud highlight on upper-left
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x70FFFFFF),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.14f, h * 0.14f),
                    radius = w * 0.45f
                ),
                radius = w * 0.45f,
                center = Offset(w * 0.14f, h * 0.14f)
            )
        }
    }
}

@Composable
fun WeatherConditionIcon(
    weatherCode: Int,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    tintOverride: Color? = null
) {
    val info = WeatherCodeInfo.fromWmoCode(weatherCode)
    val (vector, defaultTint) = when (info.category) {
        WeatherCategory.SUNNY -> Icons.Rounded.WbSunny to Color(0xFFF59E0B)
        WeatherCategory.PARTLY_CLOUDY -> Icons.Rounded.WbCloudy to Color(0xFFF59E0B)
        WeatherCategory.CLOUDY -> Icons.Rounded.Cloud to Color(0xFF7B93B0)
        WeatherCategory.FOG -> Icons.Rounded.Dehaze to Color(0xFF7B93B0)
        WeatherCategory.RAIN -> Icons.Rounded.WaterDrop to Color(0xFF0EA5E9)
        WeatherCategory.SNOW -> Icons.Rounded.AcUnit to Color(0xFF38BDF8)
        WeatherCategory.THUNDERSTORM -> Icons.Rounded.Thunderstorm to Color(0xFF6366F1)
    }
    Icon(
        imageVector = vector,
        contentDescription = info.labelJa,
        tint = tintOverride ?: defaultTint,
        modifier = modifier.size(size)
    )
}

@DrawableRes
fun heroBannerResFor(category: WeatherCategory): Int = when (category) {
    WeatherCategory.SUNNY, WeatherCategory.PARTLY_CLOUDY -> R.drawable.img_weather_sunny
    WeatherCategory.CLOUDY, WeatherCategory.FOG -> R.drawable.img_weather_cloudy
    WeatherCategory.RAIN, WeatherCategory.SNOW, WeatherCategory.THUNDERSTORM -> R.drawable.img_weather_rainy
}

fun outerwearColors(level: OuterwearLevel): Pair<Color, Color> = when (level) {
    OuterwearLevel.HEAVY_COAT -> OuterwearHeavyBg to OuterwearHeavyFg
    OuterwearLevel.WARM_COAT -> OuterwearWarmBg to OuterwearWarmFg
    OuterwearLevel.JACKET -> OuterwearJacketBg to OuterwearJacketFg
    OuterwearLevel.LIGHT_LAYER -> OuterwearLightBg to OuterwearLightFg
    OuterwearLevel.NO_OUTERWEAR -> OuterwearNoneBg to OuterwearNoneFg
}

@Composable
fun HourlyTemperatureCurve(
    hourly: List<HourlyForecast>,
    modifier: Modifier = Modifier
) {
    if (hourly.size < 2) return
    val lineColor = MaterialTheme.colorScheme.primary
    val rainBarColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.28f)
    val pointCenterColor = MaterialTheme.colorScheme.surface
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(110.dp)
    ) {
        val w = size.width
        val h = size.height
        val topPad = 14.dp.toPx()
        val bottomPad = 14.dp.toPx()
        val usableH = (h - topPad - bottomPad).coerceAtLeast(10f)

        val temps = hourly.map { it.temperature }
        val minT = (temps.minOrNull() ?: 0.0) - 1.5
        val maxT = (temps.maxOrNull() ?: 25.0) + 1.5
        val span = (maxT - minT).coerceAtLeast(1.0)

        drawLine(
            color = gridColor,
            start = Offset(0f, h - bottomPad),
            end = Offset(w, h - bottomPad),
            strokeWidth = 1.dp.toPx()
        )

        val stepX = w / (hourly.size - 1).coerceAtLeast(1)

        hourly.forEachIndexed { idx, item ->
            if (item.precipProbability > 0) {
                val barW = (stepX * 0.45f).coerceIn(3.dp.toPx(), 10.dp.toPx())
                val barH = (item.precipProbability / 100f) * (usableH * 0.45f)
                val x = idx * stepX - barW / 2f
                drawRoundRect(
                    color = rainBarColor,
                    topLeft = Offset(x.coerceIn(0f, w - barW), h - bottomPad - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }
        }

        val points = hourly.mapIndexed { idx, item ->
            val norm = ((item.temperature - minT) / span).toFloat().coerceIn(0f, 1f)
            val x = idx * stepX
            val y = topPad + usableH * (1f - norm)
            Offset(x, y)
        }

        val strokePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.size - 1) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(strokePath)
            lineTo(points.last().x, h - bottomPad)
            lineTo(points.first().x, h - bottomPad)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    lineColor.copy(alpha = 0.25f),
                    lineColor.copy(alpha = 0.02f)
                ),
                startY = topPad,
                endY = h - bottomPad
            )
        )

        drawPath(
            path = strokePath,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        points.forEachIndexed { idx, pt ->
            if (idx % 3 == 0 || idx == points.lastIndex) {
                drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = pt)
                drawCircle(color = pointCenterColor, radius = 2.2.dp.toPx(), center = pt)
            }
        }
    }
}

fun formatJapaneseDayTitle(dateIso: String, dayOffset: Int): String {
    val prefix = when (dayOffset) {
        -1 -> "昨日 "
        0 -> "今日 "
        1 -> "明日 "
        2 -> "明後日 "
        else -> ""
    }
    val parsed = parseDateIso(dateIso) ?: return "$prefix$dateIso"
    val cal = Calendar.getInstance().apply { time = parsed }
    val month = cal.get(Calendar.MONTH) + 1
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val dow = dayOfWeekJa(cal.get(Calendar.DAY_OF_WEEK))
    return "$prefix${month}月${day}日($dow)"
}

fun formatShortDayLabel(dateIso: String, dayOffset: Int): String {
    if (dayOffset == -1) return "昨日"
    if (dayOffset == 0) return "今日"
    if (dayOffset == 1) return "明日"
    val parsed = parseDateIso(dateIso) ?: return dateIso
    val cal = Calendar.getInstance().apply { time = parsed }
    val month = cal.get(Calendar.MONTH) + 1
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val dow = dayOfWeekJa(cal.get(Calendar.DAY_OF_WEEK))
    return "$month/$day($dow)"
}

fun formatSunTime(iso: String): String {
    val timePart = iso.substringAfter('T', "")
    return if (timePart.length >= 5) timePart.substring(0, 5) else "--:--"
}

private fun parseDateIso(dateIso: String): java.util.Date? {
    return runCatching {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateIso)
    }.getOrNull()
}

private fun dayOfWeekJa(dayOfWeek: Int): String = when (dayOfWeek) {
    Calendar.SUNDAY -> "日"
    Calendar.MONDAY -> "月"
    Calendar.TUESDAY -> "火"
    Calendar.WEDNESDAY -> "水"
    Calendar.THURSDAY -> "木"
    Calendar.FRIDAY -> "金"
    Calendar.SATURDAY -> "土"
    else -> ""
}
