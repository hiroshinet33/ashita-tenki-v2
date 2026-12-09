package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.OutfitGender
import com.example.model.OutfitStyle
import com.example.model.SkyAtmosphere
import com.example.model.WeatherCategory
import com.example.model.WeatherCodeInfo
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkySoftBg
import com.example.ui.theme.TwilightNavyBackground
import com.example.ui.theme.WebPageBackground
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WebSkyBackdrop(modifier: Modifier = Modifier) {
    val isDark = isSystemInDarkTheme()
    Canvas(modifier = modifier.fillMaxSize()) {
        val h = size.height
        if (isDark) {
            drawRect(color = TwilightNavyBackground)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F294A),
                        Color(0x000F294A)
                    ),
                    startY = 0f,
                    endY = h * 0.4f
                )
            )
        } else {
            drawRect(color = WebPageBackground)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xB3E0F2FE), // sky-100/70
                        Color(0x59F0F9FF), // sky-50/35
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = h * 0.36f
                )
            )
        }
    }
}

fun heroAtmosphereColors(atmosphere: SkyAtmosphere?, isDark: Boolean): List<Color> {
    if (isDark) {
        return when (atmosphere) {
            SkyAtmosphere.SUNNY -> listOf(Color(0xFF15325B), Color(0xFF162540), Color(0xFF28241C))
            SkyAtmosphere.PARTLY -> listOf(Color(0xFF15325B), Color(0xFF162540), Color(0xFF212420))
            SkyAtmosphere.CLOUDY -> listOf(Color(0xFF1B293E), Color(0xFF162540), Color(0xFF182233))
            SkyAtmosphere.RAINY -> listOf(Color(0xFF122C4D), Color(0xFF162540), Color(0xFF1B2344))
            SkyAtmosphere.SNOWY -> listOf(Color(0xFF142D4A), Color(0xFF182740), Color(0xFF1D293B))
            null -> listOf(Color(0xFF15325B), Color(0xFF162540), Color(0xFF28241C))
        }
    }
    return when (atmosphere) {
        SkyAtmosphere.SUNNY -> listOf(Color(0xF2E0F2FE), Color(0xFFF7FBFF), Color(0xE6FFFBEB))
        SkyAtmosphere.PARTLY -> listOf(Color(0xE6E0F2FE), Color(0xFFFFFFFF), Color(0x99FFFBEB))
        SkyAtmosphere.CLOUDY -> listOf(Color(0xE6F1F5F9), Color(0x99F0F9FF), Color(0xFFFFFFFF))
        SkyAtmosphere.RAINY -> listOf(Color(0xCCE0F2FE), Color(0xFFF8FAFC), Color(0x80EEF2FF))
        SkyAtmosphere.SNOWY -> listOf(Color(0xFFF0F9FF), Color(0xFFFFFFFF), Color(0xCCF1F5F9))
        null -> listOf(Color(0xFFE0F2FE), Color(0xFFFFFFFF), Color(0xB3FFFBEB))
    }
}

enum class IllustrationSize(val dp: Dp) {
    HERO(116.dp),
    MD(56.dp),
    SM(28.dp)
}

@Composable
fun WeatherIllustration(
    weatherCode: Int,
    size: IllustrationSize = IllustrationSize.HERO,
    modifier: Modifier = Modifier
) {
    val info = WeatherCodeInfo.fromWmoCode(weatherCode)
    Canvas(
        modifier = modifier
            .size(size.dp)
            .semantics { contentDescription = info.labelJa }
    ) {
        val s = this.size.minDimension / 120f
        when (info.category) {
            WeatherCategory.CLEAR -> {
                drawSun(center = Offset(60f * s, 60f * s), radius = 26f * s, rayInner = 35f * s, rayOuter = 43f * s, s = s)
            }
            WeatherCategory.PARTLY_CLOUDY -> {
                drawSun(center = Offset(75f * s, 44f * s), radius = 19f * s, rayInner = 24f * s, rayOuter = 30f * s, s = s, rayStroke = 3.2f)
                drawSoftCloud(offsetX = 4f * s, offsetY = 12f * s, scale = 0.90f * s, fillTop = Color.White, fillBottom = Color(0xFFE0F2FE))
            }
            WeatherCategory.CLOUDY -> {
                drawSoftCloud(offsetX = 16f * s, offsetY = -4f * s, scale = 0.78f * s, fillTop = Color(0xFFF0F9FF), fillBottom = Color(0xFFBAE6FD))
                drawSoftCloud(offsetX = 2f * s, offsetY = 12f * s, scale = 0.90f * s, fillTop = Color.White, fillBottom = Color(0xFFE0F2FE))
            }
            WeatherCategory.FOG -> {
                drawSoftCloud(offsetX = 2f * s, offsetY = 0f, scale = 0.92f * s, fillTop = Color(0xFFF0F9FF), fillBottom = Color(0xFFBAE6FD))
                drawLine(Color(0xB394A3B8), Offset(22f * s, 84f * s), Offset(96f * s, 84f * s), strokeWidth = 4.5f * s, cap = StrokeCap.Round)
                drawLine(Color(0xFFCBD5E1), Offset(32f * s, 95f * s), Offset(88f * s, 95f * s), strokeWidth = 4.5f * s, cap = StrokeCap.Round)
            }
            WeatherCategory.RAIN, WeatherCategory.HEAVY_RAIN -> {
                val isHeavy = info.category == WeatherCategory.HEAVY_RAIN
                drawSoftCloud(
                    offsetX = 2f * s,
                    offsetY = 2f * s,
                    scale = 0.92f * s,
                    fillTop = if (isHeavy) Color(0xFFE2E8F0) else Color(0xFFF0F9FF),
                    fillBottom = if (isHeavy) Color(0xFF94A3B8) else Color(0xFFBAE6FD)
                )
                drawLine(Color(0xFF0EA5E9), Offset(40f * s, 84f * s), Offset(35f * s, 98f * s), strokeWidth = 4f * s, cap = StrokeCap.Round)
                drawLine(Color(0xFF0EA5E9), Offset(58f * s, 84f * s), Offset(53f * s, 101f * s), strokeWidth = 4f * s, cap = StrokeCap.Round)
                drawLine(Color(0xFF0EA5E9), Offset(76f * s, 84f * s), Offset(71f * s, 98f * s), strokeWidth = 4f * s, cap = StrokeCap.Round)
                if (isHeavy) {
                    drawLine(Color(0xFF0284C7), Offset(49f * s, 92f * s), Offset(44f * s, 106f * s), strokeWidth = 4f * s, cap = StrokeCap.Round)
                    drawLine(Color(0xFF0284C7), Offset(67f * s, 92f * s), Offset(62f * s, 106f * s), strokeWidth = 4f * s, cap = StrokeCap.Round)
                }
            }
            WeatherCategory.SNOW -> {
                drawSoftCloud(offsetX = 2f * s, offsetY = 2f * s, scale = 0.92f * s, fillTop = Color.White, fillBottom = Color(0xFFE0F2FE))
                listOf(
                    Triple(40f, 90f, 3.5f),
                    Triple(60f, 96f, 4.0f),
                    Triple(80f, 89f, 3.5f),
                    Triple(50f, 105f, 2.8f),
                    Triple(72f, 105f, 2.8f)
                ).forEach { (cx, cy, r) ->
                    drawCircle(Color(0xFF7DD3FC), radius = r * s, center = Offset(cx * s, cy * s))
                    drawCircle(Color(0xFF38BDF8), radius = r * s, center = Offset(cx * s, cy * s), style = Stroke(1.5f * s))
                }
            }
            WeatherCategory.THUNDER -> {
                drawSoftCloud(offsetX = 2f * s, offsetY = 2f * s, scale = 0.92f * s, fillTop = Color(0xFFE2E8F0), fillBottom = Color(0xFF94A3B8))
                val bolt = Path().apply {
                    moveTo(62f * s, 72f * s)
                    lineTo(50f * s, 90f * s)
                    lineTo(60f * s, 90f * s)
                    lineTo(54f * s, 108f * s)
                    lineTo(74f * s, 85f * s)
                    lineTo(63f * s, 85f * s)
                    close()
                }
                drawPath(bolt, Color(0xFFFACC15))
                drawPath(bolt, Color(0xFFF59E0B), style = Stroke(1.5f * s, join = StrokeJoin.Round))
                drawLine(Color(0xFF0EA5E9), Offset(39f * s, 83f * s), Offset(34f * s, 96f * s), strokeWidth = 3.8f * s, cap = StrokeCap.Round)
                drawLine(Color(0xFF0EA5E9), Offset(82f * s, 83f * s), Offset(77f * s, 96f * s), strokeWidth = 3.8f * s, cap = StrokeCap.Round)
            }
        }
    }
}

private fun DrawScope.drawSun(
    center: Offset,
    radius: Float,
    rayInner: Float,
    rayOuter: Float,
    s: Float,
    rayStroke: Float = 4f
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x73FDE047), Color(0x1FFBBF24), Color.Transparent),
            center = center,
            radius = radius * 1.75f
        ),
        radius = radius * 1.75f,
        center = center
    )
    for (angleDeg in 0 until 360 step 45) {
        val rad = angleDeg * (PI / 180.0)
        val x1 = center.x + (cos(rad) * rayInner).toFloat()
        val y1 = center.y + (sin(rad) * rayInner).toFloat()
        val x2 = center.x + (cos(rad) * rayOuter).toFloat()
        val y2 = center.y + (sin(rad) * rayOuter).toFloat()
        drawLine(Color(0xFFFBBF24), Offset(x1, y1), Offset(x2, y2), strokeWidth = rayStroke * s, cap = StrokeCap.Round)
    }
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFFEF08A), Color(0xFFFACC15), Color(0xFFF59E0B)),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius)
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = Color(0xA6FEF9C3),
        radius = radius * 0.27f,
        center = Offset(center.x - radius * 0.3f, center.y - radius * 0.3f)
    )
}

private fun DrawScope.drawSoftCloud(
    offsetX: Float,
    offsetY: Float,
    scale: Float,
    fillTop: Color,
    fillBottom: Color
) {
    fun p(x: Float, y: Float) = Offset(offsetX + x * scale, offsetY + y * scale)
    val cloudPath = Path().apply {
        moveTo(p(32f, 88f).x, p(32f, 88f).y)
        lineTo(p(88f, 88f).x, p(88f, 88f).y)
        cubicTo(p(99f, 88f).x, p(88f, 88f).y, p(108f, 79.1f).x, p(108f, 79.1f).y, p(108f, 68f).x, p(108f, 68f).y)
        cubicTo(p(108f, 57.9f).x, p(108f, 57.9f).y, p(100.5f, 49.5f).x, p(100.5f, 49.5f).y, p(90.8f, 48.2f).x, p(90.8f, 48.2f).y)
        cubicTo(p(87.9f, 35.6f).x, p(87.9f, 35.6f).y, p(76.6f, 26f).x, p(76.6f, 26f).y, p(63f, 26f).x, p(63f, 26f).y)
        cubicTo(p(48.5f, 26f).x, p(48.5f, 26f).y, p(36.4f, 36.7f).x, p(36.4f, 36.7f).y, p(34.3f, 50.7f).x, p(34.3f, 50.7f).y)
        cubicTo(p(32f, 50f).x, p(32f, 50f).y, p(29.6f, 49.7f).x, p(29.6f, 49.7f).y, p(27f, 49.7f).x, p(27f, 49.7f).y)
        cubicTo(p(14f, 49.7f).x, p(14f, 49.7f).y, p(3.5f, 60.2f).x, p(3.5f, 60.2f).y, p(3.5f, 73.2f).x, p(3.5f, 73.2f).y)
        cubicTo(p(3.5f, 81.4f).x, p(3.5f, 81.4f).y, p(10.1f, 88f).x, p(10.1f, 88f).y, p(18.3f, 88f).x, p(18.3f, 88f).y)
        close()
    }
    drawPath(
        path = cloudPath,
        brush = Brush.verticalGradient(
            colors = listOf(fillTop, fillBottom),
            startY = offsetY + 26f * scale,
            endY = offsetY + 88f * scale
        )
    )
}

@Composable
fun OutfitIllustration(
    tier: Int,
    style: OutfitStyle,
    gender: OutfitGender,
    rainy: Boolean,
    regionalFormal: Boolean,
    modifier: Modifier = Modifier
) {
    val isWork = style == OutfitStyle.WORK_SMART
    val isFemale = gender == OutfitGender.FEMALE

    val outerColor = if (isWork) {
        when (tier) {
            1 -> Color(0xFF334155)
            2 -> Color(0xFF475569)
            else -> Color(0xFFD6B88D)
        }
    } else {
        when (tier) {
            1 -> Color(0xFF0284C7)
            2 -> Color(0xFF0369A1)
            else -> Color(0xFF38BDF8)
        }
    }

    val topColor = when {
        regionalFormal -> if (isFemale) Color(0xFFFFF7ED) else Color(0xFFF0F9FF)
        isWork -> if (tier <= 2) Color(0xFFF1F5F9) else Color.White
        tier <= 2 -> Color(0xFFE0F2FE)
        tier == 5 || tier == 6 -> Color(0xFFFEF3C7)
        else -> Color(0xFFF8FAFC)
    }

    val bottomColor = when {
        isFemale && isWork -> Color(0xFF334155)
        isWork -> Color(0xFF1E293B)
        else -> Color(0xFF334155)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(width = 92.dp, height = 108.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(SkySoftBg, Color.White)
                )
            )
            .border(1.dp, SkyContainer, RoundedCornerShape(16.dp))
    ) {
        Canvas(modifier = Modifier.size(width = 76.dp, height = 92.dp)) {
            val sx = size.width / 96f
            val sy = size.height / 112f

            // Bottoms
            val bottomPath = if (isFemale && (isWork || tier >= 4)) {
                Path().apply {
                    moveTo(35f * sx, 61f * sy)
                    lineTo(61f * sx, 61f * sy)
                    lineTo(69f * sx, 95f * sy)
                    lineTo(27f * sx, 95f * sy)
                    close()
                }
            } else if (tier == 6 && !isWork) {
                Path().apply {
                    moveTo(34f * sx, 62f * sy)
                    lineTo(62f * sx, 62f * sy)
                    lineTo(65f * sx, 84f * sy)
                    lineTo(52f * sx, 84f * sy)
                    lineTo(48f * sx, 72f * sy)
                    lineTo(44f * sx, 84f * sy)
                    lineTo(31f * sx, 84f * sy)
                    close()
                }
            } else {
                Path().apply {
                    moveTo(34f * sx, 62f * sy)
                    lineTo(62f * sx, 62f * sy)
                    lineTo(66f * sx, 100f * sy)
                    lineTo(52f * sx, 100f * sy)
                    lineTo(48f * sx, 78f * sy)
                    lineTo(44f * sx, 100f * sy)
                    lineTo(30f * sx, 100f * sy)
                    close()
                }
            }
            drawPath(bottomPath, bottomColor)

            // Inner Top
            val topPath = if (tier <= 4 && !regionalFormal) {
                Path().apply {
                    moveTo(32f * sx, 22f * sy)
                    lineTo(42f * sx, 18f * sy)
                    lineTo(54f * sx, 18f * sy)
                    lineTo(64f * sx, 22f * sy)
                    lineTo(76f * sx, 44f * sy)
                    lineTo(68f * sx, 49f * sy)
                    lineTo(61f * sx, 35f * sy)
                    lineTo(61f * sx, 65f * sy)
                    lineTo(35f * sx, 65f * sy)
                    lineTo(35f * sx, 35f * sy)
                    lineTo(28f * sx, 49f * sy)
                    lineTo(20f * sx, 44f * sy)
                    close()
                }
            } else {
                Path().apply {
                    moveTo(32f * sx, 22f * sy)
                    lineTo(42f * sx, 18f * sy)
                    lineTo(54f * sx, 18f * sy)
                    lineTo(64f * sx, 22f * sy)
                    lineTo(74f * sx, 36f * sy)
                    lineTo(67f * sx, 42f * sy)
                    lineTo(61f * sx, 34f * sy)
                    lineTo(61f * sx, 65f * sy)
                    lineTo(35f * sx, 65f * sy)
                    lineTo(35f * sx, 34f * sy)
                    lineTo(29f * sx, 42f * sy)
                    lineTo(22f * sx, 36f * sy)
                    close()
                }
            }
            drawPath(topPath, topColor)
            drawPath(
                topPath,
                color = if (regionalFormal) Color(0xFF7DD3FC) else Color(0xFFCBD5E1),
                style = Stroke(1.2f * sx, join = StrokeJoin.Round)
            )

            // Collar / Embroidery
            when {
                regionalFormal -> {
                    val vCollar = Path().apply {
                        moveTo(42f * sx, 18f * sy)
                        lineTo(48f * sx, 26f * sy)
                        lineTo(54f * sx, 18f * sy)
                    }
                    drawPath(vCollar, Color(0xFF0284C7), style = Stroke(1.6f * sx, cap = StrokeCap.Round))
                    drawLine(
                        color = Color(0xFF38BDF8),
                        start = Offset(48f * sx, 27f * sy),
                        end = Offset(48f * sx, 54f * sy),
                        strokeWidth = 1.6f * sx,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * sy, 3f * sy))
                    )
                }
                isWork && !isFemale -> {
                    val vCollar = Path().apply {
                        moveTo(42f * sx, 18f * sy)
                        lineTo(48f * sx, 25f * sy)
                        lineTo(54f * sx, 18f * sy)
                    }
                    drawPath(vCollar, Color(0xFF64748B), style = Stroke(1.6f * sx, cap = StrokeCap.Round))
                }
                isWork && isFemale -> {
                    val scoop = Path().apply {
                        moveTo(40f * sx, 19f * sy)
                        cubicTo(44f * sx, 24f * sy, 52f * sx, 24f * sy, 56f * sx, 19f * sy)
                    }
                    drawPath(scoop, Color(0xFF64748B), style = Stroke(1.6f * sx, cap = StrokeCap.Round))
                }
            }

            // Outerwear layer for tiers 1, 2, 3
            if (tier <= 3 && !regionalFormal) {
                when (tier) {
                    1 -> {
                        val coat = Path().apply {
                            moveTo(30f * sx, 20f * sy)
                            lineTo(41f * sx, 16f * sy)
                            lineTo(55f * sx, 16f * sy)
                            lineTo(66f * sx, 20f * sy)
                            lineTo(79f * sx, 46f * sy)
                            lineTo(70f * sx, 51f * sy)
                            lineTo(63f * sx, 35f * sy)
                            lineTo(63f * sx, 77f * sy)
                            lineTo(51f * sx, 77f * sy)
                            lineTo(51f * sx, 36f * sy)
                            lineTo(45f * sx, 36f * sy)
                            lineTo(45f * sx, 77f * sy)
                            lineTo(33f * sx, 77f * sy)
                            lineTo(33f * sx, 35f * sy)
                            lineTo(26f * sx, 51f * sy)
                            lineTo(17f * sx, 46f * sy)
                            close()
                        }
                        drawPath(coat, outerColor.copy(alpha = 0.95f))
                    }
                    2 -> {
                        val jacket = Path().apply {
                            moveTo(30f * sx, 20f * sy)
                            lineTo(41f * sx, 16f * sy)
                            lineTo(55f * sx, 16f * sy)
                            lineTo(66f * sx, 20f * sy)
                            lineTo(79f * sx, 44f * sy)
                            lineTo(70f * sx, 49f * sy)
                            lineTo(63f * sx, 35f * sy)
                            lineTo(63f * sx, 69f * sy)
                            lineTo(51f * sx, 69f * sy)
                            lineTo(51f * sx, 34f * sy)
                            lineTo(45f * sx, 34f * sy)
                            lineTo(45f * sx, 69f * sy)
                            lineTo(33f * sx, 69f * sy)
                            lineTo(33f * sx, 35f * sy)
                            lineTo(26f * sx, 49f * sy)
                            lineTo(17f * sx, 44f * sy)
                            close()
                        }
                        drawPath(jacket, outerColor.copy(alpha = 0.92f))
                    }
                    else -> {
                        val leftOpen = Path().apply {
                            moveTo(30f * sx, 21f * sy)
                            lineTo(41f * sx, 17f * sy)
                            lineTo(45f * sx, 17f * sy)
                            lineTo(45f * sx, 65f * sy)
                            lineTo(33f * sx, 65f * sy)
                            lineTo(33f * sx, 36f * sy)
                            lineTo(26f * sx, 49f * sy)
                            lineTo(18f * sx, 44f * sy)
                            close()
                        }
                        val rightOpen = Path().apply {
                            moveTo(66f * sx, 21f * sy)
                            lineTo(55f * sx, 17f * sy)
                            lineTo(51f * sx, 17f * sy)
                            lineTo(51f * sx, 65f * sy)
                            lineTo(63f * sx, 65f * sy)
                            lineTo(63f * sx, 36f * sy)
                            lineTo(70f * sx, 49f * sy)
                            lineTo(78f * sx, 44f * sy)
                            close()
                        }
                        drawPath(leftOpen, outerColor.copy(alpha = 0.92f))
                        drawPath(rightOpen, outerColor.copy(alpha = 0.92f))
                    }
                }
            }

            // Scarf accent on tier 1
            if (tier == 1) {
                val scarf = Path().apply {
                    moveTo(40f * sx, 18f * sy)
                    cubicTo(44f * sx, 22f * sy, 52f * sx, 22f * sy, 56f * sx, 18f * sy)
                    lineTo(56f * sx, 25f * sy)
                    cubicTo(52f * sx, 28f * sy, 44f * sx, 28f * sy, 40f * sx, 25f * sy)
                    close()
                    moveTo(50f * sx, 23f * sy)
                    lineTo(55f * sx, 39f * sy)
                    lineTo(49f * sx, 39f * sy)
                    lineTo(45f * sx, 23f * sy)
                    close()
                }
                drawPath(scarf, Color(0xFFF59E0B))
            }

            // Small umbrella badge when rainy
            if (rainy) {
                val cx = 78f * sx
                val cy = 82f * sy
                val r = 12f * sx
                drawCircle(Color(0xFF0EA5E9), radius = r, center = Offset(cx, cy))
                val canopy = Path().apply {
                    moveTo(70f * sx, 82.5f * sy)
                    cubicTo(70f * sx, 77.5f * sy, 73.5f * sx, 76f * sy, 78f * sx, 76f * sy)
                    cubicTo(82.5f * sx, 76f * sy, 86f * sx, 77.5f * sy, 86f * sx, 82.5f * sy)
                    close()
                }
                drawPath(canopy, Color.White, style = Stroke(1.6f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round))
                val handle = Path().apply {
                    moveTo(78f * sx, 82.5f * sy)
                    lineTo(78f * sx, 88f * sy)
                    cubicTo(78f * sx, 89.8f * sy, 75f * sx, 89.8f * sy, 75f * sx, 88f * sy)
                }
                drawPath(handle, Color.White, style = Stroke(1.6f * sx, cap = StrokeCap.Round))
            }
        }
    }
}

data class FormattedDayLabel(
    val short: String,
    val full: String,
    val weekday: String
)

private val WEEKDAYS_JA = listOf("日", "月", "火", "水", "木", "金", "土")

fun formatDayLabel(dateIso: String, index: Int): FormattedDayLabel {
    val parsed = runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateIso) }.getOrNull()
    if (parsed == null) {
        return FormattedDayLabel(short = dateIso, full = dateIso, weekday = dateIso)
    }
    val cal = Calendar.getInstance().apply { time = parsed }
    val m = cal.get(Calendar.MONTH) + 1
    val d = cal.get(Calendar.DAY_OF_MONTH)
    val wd = WEEKDAYS_JA.getOrElse(cal.get(Calendar.DAY_OF_WEEK) - 1) { "" }
    val dateText = "$m/$d($wd)"
    return when (index) {
        0 -> FormattedDayLabel("今日", "今日 · ${m}月${d}日($wd)", dateText)
        1 -> FormattedDayLabel("明日", "明日 · ${m}月${d}日($wd)", dateText)
        2 -> FormattedDayLabel("明後日", "明後日 · ${m}月${d}日($wd)", dateText)
        else -> FormattedDayLabel(dateText, "${m}月${d}日($wd)", dateText)
    }
}
