package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DailyForecast
import com.example.model.HourlyForecast
import com.example.model.LifeIndices
import com.example.model.UmbrellaNeedLevel
import com.example.model.WeatherCodeInfo
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberLight
import com.example.ui.theme.EmeraldInk
import com.example.ui.theme.OnSkyContainer
import com.example.ui.theme.SkyBorder
import com.example.ui.theme.SkyBright
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyLight
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SkySoftBg
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate500
import com.example.ui.theme.Slate600
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun HourlyTempChartCard(
    hourly: List<HourlyForecast>,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val points = remember(hourly) { hourly.sortedBy { it.hour } }
    var selectedHour by remember(points) {
        mutableStateOf(
            points.firstOrNull { it.hour == 12 }?.hour
                ?: points.getOrNull(points.size / 2)?.hour
        )
    }

    val activePoint = remember(points, selectedHour) {
        points.firstOrNull { it.hour == selectedHour }
            ?: points.firstOrNull { it.hour == 12 }
            ?: points.getOrNull(points.size / 2)
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.9f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("hourly_chart_card")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            if (points.isEmpty() || activePoint == null) {
                Text(
                    text = "時間帯別のデータを読み込んでいます…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }

            val activeInfo = WeatherCodeInfo.fromWmoCode(activePoint.weatherCode)

            // Header + Selected Hour Readout
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    Text(
                        text = "時間帯別の気温推移",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "実線: 気温 · 破線: 体感温度（タップで各時刻の詳細を確認）",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isDark) MaterialTheme.colorScheme.surfaceVariant else SkySoftBg)
                        .border(1.dp, if (isDark) MaterialTheme.colorScheme.outline else SkyContainer, RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    WeatherIllustration(
                        weatherCode = activePoint.weatherCode,
                        size = IllustrationSize.SM
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${activePoint.hour}時 · ${activeInfo.shortLabelJa}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${activePoint.temperature}°C（体感 ${activePoint.apparentTemperature}°C） · 降水 ${activePoint.precipProbability}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Dual-curve interactive Canvas Chart
            HourlyTempCanvas(
                points = points,
                activeHour = activePoint.hour,
                isDark = isDark,
                onSelectHour = { selectedHour = it }
            )

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = if (isDark) MaterialTheme.colorScheme.outline else Color(0xFFF1F5F9))
            Spacer(modifier = Modifier.height(10.dp))

            // 3-hour quick scroll/grid strip (8 points -> 2 rows of 4 on phone)
            val threeHourPoints = remember(points) { points.filter { it.hour % 3 == 0 } }
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val singleRow = maxWidth >= 520.dp
                if (singleRow) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        threeHourPoints.forEach { p ->
                            HourlyStripChip(
                                point = p,
                                selected = p.hour == activePoint.hour,
                                isDark = isDark,
                                onClick = { selectedHour = p.hour },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        threeHourPoints.chunked(4).forEach { rowPoints ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowPoints.forEach { p ->
                                    HourlyStripChip(
                                        point = p,
                                        selected = p.hour == activePoint.hour,
                                        isDark = isDark,
                                        onClick = { selectedHour = p.hour },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(4 - rowPoints.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HourlyTempCanvas(
    points: List<HourlyForecast>,
    activeHour: Int,
    isDark: Boolean,
    onSelectHour: (Int) -> Unit
) {
    val textMeasurer = rememberTextMeasurer()
    val axisColor = if (isDark) Color(0xFF94A3B8) else Slate400
    val tempLabelColor = if (isDark) Color(0xFFE2E8F0) else Color(0xFF334155)
    val gridColor = if (isDark) Color(0xFF2E4469) else Slate200
    val lineColor = if (isDark) SkyLight else SkyPrimary

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .pointerInput(points) {
                detectTapGestures { offset ->
                    val padX = 16.dp.toPx()
                    val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                    val ratio = ((offset.x - padX) / usableW).coerceIn(0f, 1f)
                    val idx = (ratio * (points.size - 1)).roundToInt().coerceIn(0, points.lastIndex)
                    onSelectHour(points[idx].hour)
                }
            }
    ) {
        val padX = 16.dp.toPx()
        val padTop = 26.dp.toPx()
        val padBottom = 26.dp.toPx()
        val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
        val usableH = (size.height - padTop - padBottom).coerceAtLeast(1f)
        val baselineY = size.height - padBottom

        val allTemps = points.flatMap { listOf(it.temperature, it.apparentTemperature) }
        val minT = (allTemps.minOrNull() ?: 0) - 2
        val maxT = (allTemps.maxOrNull() ?: 20) + 2
        val span = max(4, maxT - minT).toFloat()

        data class PtCoord(
            val p: HourlyForecast,
            val x: Float,
            val y: Float,
            val yApp: Float
        )

        val coords = points.mapIndexed { idx, p ->
            val x = padX + (idx.toFloat() / max(1, points.size - 1).toFloat()) * usableW
            val y = padTop + ((maxT - p.temperature) / span) * usableH
            val yApp = padTop + ((maxT - p.apparentTemperature) / span) * usableH
            PtCoord(p, x, y, yApp)
        }

        // Daytime highlight band (09:00 - 17:00)
        if (coords.size >= 18) {
            val bandLeft = coords[9].x
            val bandRight = coords[17].x
            drawRoundRect(
                color = if (isDark) Color(0x1FFDE047) else Color(0x42FEF9C3),
                topLeft = Offset(bandLeft, 12.dp.toPx()),
                size = Size(bandRight - bandLeft, baselineY - 12.dp.toPx()),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            )
        }

        // Baseline hairline
        drawLine(
            color = gridColor,
            start = Offset(padX, baselineY),
            end = Offset(size.width - padX, baselineY),
            strokeWidth = 1.dp.toPx()
        )

        // Precipitation probability bars at base
        val barWidth = 5.dp.toPx()
        coords.forEach { c ->
            val barH = (c.p.precipProbability / 100f) * 24.dp.toPx()
            if (barH > 1f) {
                drawRoundRect(
                    color = SkyBright.copy(alpha = 0.24f),
                    topLeft = Offset(c.x - barWidth / 2f, baselineY - barH),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
        }

        fun buildSmoothPath(pts: List<Offset>): Path {
            val path = Path()
            if (pts.isEmpty()) return path
            path.moveTo(pts.first().x, pts.first().y)
            if (pts.size == 1) return path
            for (i in 0 until pts.size - 1) {
                val p0 = pts[if (i == 0) 0 else i - 1]
                val p1 = pts[i]
                val p2 = pts[i + 1]
                val p3 = pts[if (i + 2 < pts.size) i + 2 else i + 1]
                val cp1x = p1.x + (p2.x - p0.x) / 6f
                val cp1y = p1.y + (p2.y - p0.y) / 6f
                val cp2x = p2.x - (p3.x - p1.x) / 6f
                val cp2y = p2.y - (p3.y - p1.y) / 6f
                path.cubicTo(cp1x, cp1y, cp2x, cp2y, p2.x, p2.y)
            }
            return path
        }

        val tempOffsets = coords.map { Offset(it.x, it.y) }
        val appOffsets = coords.map { Offset(it.x, it.yApp) }
        val tempPath = buildSmoothPath(tempOffsets)
        val appPath = buildSmoothPath(appOffsets)

        // Area gradient under temperature curve
        val areaPath = Path().apply {
            addPath(tempPath)
            lineTo(tempOffsets.last().x, baselineY)
            lineTo(tempOffsets.first().x, baselineY)
            close()
        }
        drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(
                colors = listOf(SkyLight.copy(alpha = 0.28f), SkyLight.copy(alpha = 0.02f)),
                startY = padTop,
                endY = baselineY
            )
        )

        // Apparent temperature dashed curve
        drawPath(
            path = appPath,
            color = AmberAccent.copy(alpha = 0.78f),
            style = Stroke(
                width = 1.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
                cap = StrokeCap.Round
            )
        )

        // Main temperature curve
        drawPath(
            path = tempPath,
            color = lineColor,
            style = Stroke(
                width = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        )

        // Dots, dashed active guide, and labels
        coords.forEach { c ->
            val isKeyHour = c.p.hour % 3 == 0
            val isActive = c.p.hour == activeHour

            if (isActive) {
                drawLine(
                    color = lineColor.copy(alpha = 0.5f),
                    start = Offset(c.x, 14.dp.toPx()),
                    end = Offset(c.x, baselineY),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))
                )
            }

            if (isKeyHour || isActive) {
                val dotRadius = if (isActive) 5.dp.toPx() else 3.dp.toPx()
                drawCircle(
                    color = if (isActive) AmberAccent else Color.White,
                    radius = dotRadius,
                    center = Offset(c.x, c.y)
                )
                drawCircle(
                    color = if (isActive) Color.White else lineColor,
                    radius = dotRadius,
                    center = Offset(c.x, c.y),
                    style = Stroke(width = 2.dp.toPx())
                )

                val tempText = "${c.p.temperature}°"
                val measuredTemp = textMeasurer.measure(
                    text = tempText,
                    style = TextStyle(
                        fontSize = 10.5.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isActive) lineColor else tempLabelColor
                    )
                )
                drawText(
                    textLayoutResult = measuredTemp,
                    topLeft = Offset(
                        x = (c.x - measuredTemp.size.width / 2f).coerceIn(0f, size.width - measuredTemp.size.width),
                        y = (c.y - measuredTemp.size.height - 6.dp.toPx()).coerceAtLeast(0f)
                    )
                )
            }

            if (isKeyHour) {
                val hourText = "${c.p.hour}時"
                val measuredHour = textMeasurer.measure(
                    text = hourText,
                    style = TextStyle(
                        fontSize = 10.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                        color = if (isActive) lineColor else axisColor
                    )
                )
                drawText(
                    textLayoutResult = measuredHour,
                    topLeft = Offset(
                        x = (c.x - measuredHour.size.width / 2f).coerceIn(0f, size.width - measuredHour.size.width),
                        y = baselineY + 6.dp.toPx()
                    )
                )
            }
        }
    }
}

@Composable
private fun HourlyStripChip(
    point: HourlyForecast,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            if (isDark) Color(0xFF1A365D) else SkySoftBg
        } else {
            Color.Transparent
        },
        border = if (selected) {
            BorderStroke(1.dp, if (isDark) Color(0xFF38BDF8) else SkyBorder)
        } else {
            null
        },
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "${point.hour}時",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${point.temperature}°",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${point.precipProbability}%",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = if (isDark) SkyLight else SkyPrimary
            )
        }
    }
}

@Composable
fun LifeIndicesSection(
    indices: LifeIndices,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val umbrella = indices.umbrella
    val laundry = indices.laundry
    val sun = indices.sun

    val umbrellaAccent = when (umbrella.needLevel) {
        UmbrellaNeedLevel.HIGH -> if (isDark) SkyLight else SkyPrimary
        UmbrellaNeedLevel.MEDIUM -> if (isDark) SkyLight else SkyBright
        UmbrellaNeedLevel.LOW, UmbrellaNeedLevel.NONE -> if (isDark) Color(0xFF6EE7B7) else EmeraldInk
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isWideRow = maxWidth >= 560.dp
        if (isWideRow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                UmbrellaCard(umbrella, umbrellaAccent, isDark, Modifier.weight(1f))
                LaundryCard(laundry, isDark, Modifier.weight(1f))
                SunCard(sun, isDark, Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                UmbrellaCard(umbrella, umbrellaAccent, isDark, Modifier.fillMaxWidth())
                LaundryCard(laundry, isDark, Modifier.fillMaxWidth())
                SunCard(sun, isDark, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun UmbrellaCard(
    umbrella: com.example.model.UmbrellaIndex,
    accentColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.9f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "傘の必要度",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = Icons.Rounded.Umbrella,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = umbrella.title,
                style = MaterialTheme.typography.titleLarge,
                color = accentColor
            )
            Text(
                text = "最大降水確率 ${umbrella.maxProb}% · ${umbrella.label}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(color = if (isDark) MaterialTheme.colorScheme.outline else Color(0xFFF1F5F9))
            Text(
                text = umbrella.detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LaundryCard(
    laundry: com.example.model.LaundryIndex,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.9f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "洗濯指数",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = Icons.Rounded.Air,
                    contentDescription = null,
                    tint = SkyBright,
                    modifier = Modifier.size(18.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(56.dp)
                ) {
                    Canvas(modifier = Modifier.size(56.dp)) {
                        val strokeW = 5.dp.toPx()
                        drawCircle(
                            color = if (isDark) Color(0xFF203457) else SkyContainer,
                            style = Stroke(width = strokeW)
                        )
                        drawArc(
                            color = if (laundry.score >= 60) SkyBright else Slate400,
                            startAngle = -90f,
                            sweepAngle = 360f * (laundry.score.coerceIn(0, 100) / 100f),
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "${laundry.score}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column {
                    Text(
                        text = laundry.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = laundry.bestWindow,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isDark) SkyLight else SkyPrimary
                    )
                }
            }

            HorizontalDivider(color = if (isDark) MaterialTheme.colorScheme.outline else Color(0xFFF1F5F9))
            Text(
                text = laundry.detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SunCard(
    sun: com.example.model.SunTimes,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.9f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "日の出・日の入",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "昼 ${sun.daylightText}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isDark) AmberLight else Color(0xFFB45309)
                )
            }

            // Gentle Sun Arc Canvas matching Web SVG
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                val horizonY = size.height - 8.dp.toPx()
                val leftX = 16.dp.toPx()
                val rightX = size.width - 16.dp.toPx()
                val arcLeft = leftX + 8.dp.toPx()
                val arcRight = rightX - 8.dp.toPx()
                val arcW = (arcRight - arcLeft).coerceAtLeast(1f)
                val arcTop = 8.dp.toPx()

                drawLine(
                    color = if (isDark) Color(0xFF2E4469) else Slate200,
                    start = Offset(leftX, horizonY),
                    end = Offset(rightX, horizonY),
                    strokeWidth = 1.5.dp.toPx()
                )

                drawArc(
                    color = Color(0xFFFCD34D),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(arcLeft, arcTop),
                    size = Size(arcW, (horizonY - arcTop) * 2f),
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
                        cap = StrokeCap.Round
                    )
                )

                drawCircle(
                    color = AmberLight,
                    radius = 6.5.dp.toPx(),
                    center = Offset((arcLeft + arcRight) / 2f, arcTop + 2.dp.toPx())
                )
                drawCircle(
                    color = AmberAccent,
                    radius = 3.5.dp.toPx(),
                    center = Offset(arcLeft, horizonY)
                )
                drawCircle(
                    color = Color(0xFFEA580C),
                    radius = 3.5.dp.toPx(),
                    center = Offset(arcRight, horizonY)
                )
            }

            HorizontalDivider(color = if (isDark) MaterialTheme.colorScheme.outline else Color(0xFFF1F5F9))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = AmberAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "日の出",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400
                        )
                        Text(
                            text = sun.sunriseTime,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbTwilight,
                        contentDescription = null,
                        tint = Color(0xFFF97316),
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "日の入",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400
                        )
                        Text(
                            text = sun.sunsetTime,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SevenDayForecastCard(
    days: List<DailyForecast>,
    selectedDayIndex: Int,
    onSelectDay: (Int) -> Unit,
    expanded: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (days.isEmpty()) return
    val isDark = isSystemInDarkTheme()
    val weekMin = remember(days) { days.minOf { it.tempMin } }
    val weekMax = remember(days) { days.maxOf { it.tempMax } }
    val totalSpan = max(1, weekMax - weekMin).toFloat()

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.9f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("weekly_forecast_card")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "7日間の天気と気温",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "気になる日をタップすると服装と時間別予報に切り替わります",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            days.forEachIndexed { idx, day ->
                val info = day.weatherInfo
                val labels = formatDayLabel(day.dateIso, idx)
                val isSelected = idx == selectedDayIndex
                val leftRatio = ((day.tempMin - weekMin) / totalSpan).coerceIn(0f, 0.92f)
                val widthRatio = (((day.tempMax - day.tempMin) / totalSpan).coerceAtLeast(0.08f))
                    .coerceAtMost(1f - leftRatio)

                val rowBg = if (isSelected) {
                    if (isDark) Color(0xFF1A365D) else SkySoftBg
                } else {
                    Color.Transparent
                }
                val rowBorder = if (isSelected) {
                    BorderStroke(1.dp, if (isDark) SkyLight else SkyBorder)
                } else {
                    null
                }

                Surface(
                    onClick = { onSelectDay(idx) },
                    shape = RoundedCornerShape(16.dp),
                    color = rowBg,
                    border = rowBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("seven_day_row_$idx")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.width(68.dp)) {
                            Text(
                                text = labels.short,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) {
                                    if (isDark) Color(0xFFE0F2FE) else OnSkyContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (idx <= 2) labels.weekday else info.shortLabelJa,
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.width(if (expanded) 92.dp else 34.dp)
                        ) {
                            WeatherIllustration(
                                weatherCode = day.weatherCode,
                                size = IllustrationSize.SM
                            )
                            if (expanded) {
                                Text(
                                    text = info.shortLabelJa,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.width(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WaterDrop,
                                contentDescription = null,
                                tint = if (isDark) SkyLight else SkyPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${day.precipProbMax}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isDark) SkyLight else SkyPrimary
                            )
                        }

                        // Min Temp - Bar - Max Temp
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${day.tempMin}°",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isDark) SkyLight else Color(0xFF0369A1),
                                modifier = Modifier.width(26.dp)
                            )
                            BoxWithConstraints(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (isDark) Color(0xFF203457) else Color(0xFFF1F5F9))
                            ) {
                                val trackW = maxWidth
                                Box(
                                    modifier = Modifier
                                        .offset(x = trackW * leftRatio)
                                        .width(trackW * widthRatio)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(SkyLight, AmberLight)
                                            )
                                        )
                                )
                            }
                            Text(
                                text = "${day.tempMax}°",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.width(28.dp)
                            )
                        }

                        if (expanded) {
                            Text(
                                text = "風 ${day.windSpeedMaxMs}m/s",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate500
                            )
                        }
                    }
                }

                if (idx < days.lastIndex && !isSelected) {
                    HorizontalDivider(
                        color = if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.5f) else Color(0xFFF1F5F9),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}
