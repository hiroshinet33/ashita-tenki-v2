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
    val isDark = isSystemInDarkTheme()

    val outerColor = if (isFemale) {
        if (isWork) {
            when (tier) {
                1 -> Color(0xFFC07D6B) // Warm rose-camel long coat
                2 -> Color(0xFFD6A48E) // Soft taupe-beige trench
                else -> Color(0xFFE8B4BC) // Dusty rose jacket
            }
        } else {
            when (tier) {
                1 -> Color(0xFFE11D48).copy(alpha = 0.82f) // Berry-rose winter down coat
                2 -> Color(0xFFEC4899).copy(alpha = 0.78f) // Soft coral-pink blouson
                else -> Color(0xFFF472B6).copy(alpha = 0.85f) // Light pink cardigan/jacket
            }
        }
    } else {
        if (isWork) {
            when (tier) {
                1 -> Color(0xFF1E293B) // Charcoal navy coat
                2 -> Color(0xFF334155) // Slate chester coat
                else -> Color(0xFF64748B) // Cool slate tailored jacket
            }
        } else {
            when (tier) {
                1 -> Color(0xFF0284C7) // Sky-blue winter down jacket
                2 -> Color(0xFF0369A1) // Deep marine mountain parka
                else -> Color(0xFF38BDF8) // Light blue denim/coach jacket
            }
        }
    }

    val topColor = when {
        regionalFormal -> if (isFemale) Color(0xFFFFF1F2) else Color(0xFFF0F9FF)
        isFemale && isWork -> Color(0xFFFFF5F7)
        isFemale && !isWork -> when (tier) {
            1, 2 -> Color(0xFFFCE7F3)
            5, 6 -> Color(0xFFFDA4AF)
            else -> Color(0xFFFFF1F2)
        }
        isWork -> if (tier <= 2) Color(0xFFE2E8F0) else Color.White
        tier <= 2 -> Color(0xFFE0F2FE)
        tier == 5 || tier == 6 -> Color(0xFFFEF3C7)
        else -> Color(0xFFF8FAFC)
    }

    val bottomColor = when {
        isFemale && isWork -> Color(0xFF475569)
        isFemale -> Color(0xFF64748B)
        isWork -> Color(0xFF0F172A)
        else -> Color(0xFF1E3A5F)
    }

    val frameBgColors = if (isFemale) {
        if (isDark) listOf(Color(0xFF351D2B), Color(0xFF1E2538))
        else listOf(Color(0xFFFFF1F2), Color.White)
    } else {
        if (isDark) listOf(Color(0xFF142C47), Color(0xFF162540))
        else listOf(SkySoftBg, Color.White)
    }
    val frameBorder = if (isFemale) {
        if (isDark) Color(0xFF6B2D47) else Color(0xFFFECDD3)
    } else {
        if (isDark) Color(0xFF284B75) else SkyContainer
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(width = 96.dp, height = 112.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(colors = frameBgColors))
            .border(1.dp, frameBorder, RoundedCornerShape(16.dp))
    ) {
        Canvas(modifier = Modifier.size(width = 78.dp, height = 96.dp)) {
            val sx = size.width / 96f
            val sy = size.height / 112f

            // 1. Bottoms (Female: A-line skirt in all tiers; Male: straight trousers or shorts)
            val bottomPath = when {
                isFemale -> {
                    // Flared midi/A-line skirt so female silhouette is unmistakable in every tier (including winter)
                    Path().apply {
                        moveTo(35f * sx, 60f * sy)
                        lineTo(61f * sx, 60f * sy)
                        lineTo(72f * sx, 94f * sy)
                        lineTo(24f * sx, 94f * sy)
                        close()
                    }
                }
                tier == 6 && !isWork -> {
                    Path().apply {
                        moveTo(33f * sx, 62f * sy)
                        lineTo(63f * sx, 62f * sy)
                        lineTo(66f * sx, 84f * sy)
                        lineTo(52f * sx, 84f * sy)
                        lineTo(48f * sx, 72f * sy)
                        lineTo(44f * sx, 84f * sy)
                        lineTo(30f * sx, 84f * sy)
                        close()
                    }
                }
                else -> {
                    Path().apply {
                        moveTo(33f * sx, 62f * sy)
                        lineTo(63f * sx, 62f * sy)
                        lineTo(66f * sx, 102f * sy)
                        lineTo(52f * sx, 102f * sy)
                        lineTo(48f * sx, 78f * sy)
                        lineTo(44f * sx, 102f * sy)
                        lineTo(30f * sx, 102f * sy)
                        close()
                    }
                }
            }
            drawPath(bottomPath, bottomColor)

            // Female winter tights/boots accent lines below skirt in cold tiers 1..2
            if (isFemale && tier <= 2) {
                drawLine(
                    color = Color(0xFF1E293B),
                    start = Offset(40f * sx, 94f * sy),
                    end = Offset(40f * sx, 104f * sy),
                    strokeWidth = 5.5f * sx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFF1E293B),
                    start = Offset(56f * sx, 94f * sy),
                    end = Offset(56f * sx, 104f * sy),
                    strokeWidth = 5.5f * sx,
                    cap = StrokeCap.Round
                )
            }

            // 2. Inner Top (Female has softer slightly tapered waist; Male has broader squared shoulders)
            val topPath = if (tier <= 4 && !regionalFormal) {
                if (isFemale) {
                    Path().apply {
                        moveTo(34f * sx, 22f * sy)
                        lineTo(42f * sx, 18f * sy)
                        lineTo(54f * sx, 18f * sy)
                        lineTo(62f * sx, 22f * sy)
                        lineTo(74f * sx, 44f * sy)
                        lineTo(67f * sx, 49f * sy)
                        lineTo(60f * sx, 36f * sy)
                        lineTo(60f * sx, 62f * sy)
                        lineTo(36f * sx, 62f * sy)
                        lineTo(36f * sx, 36f * sy)
                        lineTo(29f * sx, 49f * sy)
                        lineTo(22f * sx, 44f * sy)
                        close()
                    }
                } else {
                    Path().apply {
                        moveTo(31f * sx, 22f * sy)
                        lineTo(42f * sx, 18f * sy)
                        lineTo(54f * sx, 18f * sy)
                        lineTo(65f * sx, 22f * sy)
                        lineTo(78f * sx, 45f * sy)
                        lineTo(69f * sx, 50f * sy)
                        lineTo(62f * sx, 35f * sy)
                        lineTo(62f * sx, 65f * sy)
                        lineTo(34f * sx, 65f * sy)
                        lineTo(34f * sx, 35f * sy)
                        lineTo(27f * sx, 50f * sy)
                        lineTo(18f * sx, 45f * sy)
                        close()
                    }
                }
            } else {
                if (isFemale) {
                    Path().apply {
                        moveTo(34f * sx, 22f * sy)
                        lineTo(42f * sx, 18f * sy)
                        lineTo(54f * sx, 18f * sy)
                        lineTo(62f * sx, 22f * sy)
                        lineTo(72f * sx, 35f * sy)
                        lineTo(65f * sx, 41f * sy)
                        lineTo(60f * sx, 34f * sy)
                        lineTo(61f * sx, 62f * sy)
                        lineTo(35f * sx, 62f * sy)
                        lineTo(36f * sx, 34f * sy)
                        lineTo(31f * sx, 41f * sy)
                        lineTo(24f * sx, 35f * sy)
                        close()
                    }
                } else {
                    Path().apply {
                        moveTo(31f * sx, 22f * sy)
                        lineTo(42f * sx, 18f * sy)
                        lineTo(54f * sx, 18f * sy)
                        lineTo(65f * sx, 22f * sy)
                        lineTo(75f * sx, 36f * sy)
                        lineTo(68f * sx, 42f * sy)
                        lineTo(62f * sx, 34f * sy)
                        lineTo(62f * sx, 65f * sy)
                        lineTo(34f * sx, 65f * sy)
                        lineTo(34f * sx, 34f * sy)
                        lineTo(28f * sx, 42f * sy)
                        lineTo(21f * sx, 36f * sy)
                        close()
                    }
                }
            }
            drawPath(topPath, topColor)
            drawPath(
                topPath,
                color = when {
                    regionalFormal -> Color(0xFF7DD3FC)
                    isFemale -> Color(0xFFFBCFE8)
                    else -> Color(0xFFCBD5E1)
                },
                style = Stroke(1.3f * sx, join = StrokeJoin.Round)
            )

            // 3. Collar / Neckline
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
                !isFemale -> {
                    val vCollar = Path().apply {
                        moveTo(42f * sx, 18f * sy)
                        lineTo(48f * sx, 26f * sy)
                        lineTo(54f * sx, 18f * sy)
                    }
                    drawPath(
                        vCollar,
                        if (isWork) Color(0xFF475569) else Color(0xFF64748B),
                        style = Stroke(1.7f * sx, cap = StrokeCap.Round)
                    )
                    if (isWork) {
                        // Subtle necktie accent for male business look
                        val tie = Path().apply {
                            moveTo(48f * sx, 25f * sy)
                            lineTo(50.2f * sx, 37f * sy)
                            lineTo(48f * sx, 43f * sy)
                            lineTo(45.8f * sx, 37f * sy)
                            close()
                        }
                        drawPath(tie, Color(0xFF0284C7))
                    }
                }
                else -> {
                    // Female rounded scoop neckline + subtle necklace/ribbon dot
                    val scoop = Path().apply {
                        moveTo(40f * sx, 19f * sy)
                        cubicTo(44f * sx, 25f * sy, 52f * sx, 25f * sy, 56f * sx, 19f * sy)
                    }
                    drawPath(scoop, Color(0xFFBE185D).copy(alpha = 0.55f), style = Stroke(1.6f * sx, cap = StrokeCap.Round))
                }
            }

            // 4. Outerwear layer for tiers 1, 2, 3 (distinct Female A-line/cropped cut vs Male straight boxy cut)
            if (tier <= 3 && !regionalFormal) {
                when (tier) {
                    1 -> {
                        if (isFemale) {
                            // Female A-line flared winter coat (leaving skirt flare visible below)
                            val coat = Path().apply {
                                moveTo(32f * sx, 20f * sy)
                                lineTo(41f * sx, 16f * sy)
                                lineTo(55f * sx, 16f * sy)
                                lineTo(64f * sx, 20f * sy)
                                lineTo(76f * sx, 45f * sy)
                                lineTo(68f * sx, 50f * sy)
                                lineTo(61f * sx, 36f * sy)
                                lineTo(64f * sx, 73f * sy)
                                lineTo(51f * sx, 73f * sy)
                                lineTo(50f * sx, 36f * sy)
                                lineTo(46f * sx, 36f * sy)
                                lineTo(45f * sx, 73f * sy)
                                lineTo(32f * sx, 73f * sy)
                                lineTo(35f * sx, 36f * sy)
                                lineTo(28f * sx, 50f * sy)
                                lineTo(20f * sx, 45f * sy)
                                close()
                            }
                            drawPath(coat, outerColor.copy(alpha = 0.95f))
                        } else {
                            // Male broad boxy winter coat / down jacket
                            val coat = Path().apply {
                                moveTo(29f * sx, 20f * sy)
                                lineTo(41f * sx, 16f * sy)
                                lineTo(55f * sx, 16f * sy)
                                lineTo(67f * sx, 20f * sy)
                                lineTo(80f * sx, 46f * sy)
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
                                lineTo(16f * sx, 46f * sy)
                                close()
                            }
                            drawPath(coat, outerColor.copy(alpha = 0.95f))
                            // Puffer quilt seams for male casual winter
                            if (!isWork) {
                                drawLine(Color.White.copy(alpha = 0.25f), Offset(33f * sx, 49f * sy), Offset(45f * sx, 49f * sy), 1.4f * sx)
                                drawLine(Color.White.copy(alpha = 0.25f), Offset(51f * sx, 49f * sy), Offset(63f * sx, 49f * sy), 1.4f * sx)
                                drawLine(Color.White.copy(alpha = 0.25f), Offset(33f * sx, 62f * sy), Offset(45f * sx, 62f * sy), 1.4f * sx)
                                drawLine(Color.White.copy(alpha = 0.25f), Offset(51f * sx, 62f * sy), Offset(63f * sx, 62f * sy), 1.4f * sx)
                            }
                        }
                    }
                    2 -> {
                        val hemY = if (isFemale) 62f else 69f
                        val shoulderShift = if (isFemale) 2f else 0f
                        val jacket = Path().apply {
                            moveTo((30f + shoulderShift) * sx, 20f * sy)
                            lineTo(41f * sx, 16f * sy)
                            lineTo(55f * sx, 16f * sy)
                            lineTo((66f - shoulderShift) * sx, 20f * sy)
                            lineTo((79f - shoulderShift) * sx, 44f * sy)
                            lineTo((70f - shoulderShift) * sx, 49f * sy)
                            lineTo(62f * sx, 35f * sy)
                            lineTo(62f * sx, hemY * sy)
                            lineTo(51f * sx, hemY * sy)
                            lineTo(51f * sx, 34f * sy)
                            lineTo(45f * sx, 34f * sy)
                            lineTo(45f * sx, hemY * sy)
                            lineTo(34f * sx, hemY * sy)
                            lineTo(34f * sx, 35f * sy)
                            lineTo((26f + shoulderShift) * sx, 49f * sy)
                            lineTo((17f + shoulderShift) * sx, 44f * sy)
                            close()
                        }
                        drawPath(jacket, outerColor.copy(alpha = 0.92f))
                    }
                    else -> {
                        val hemY = if (isFemale) 60f else 65f
                        val leftOpen = Path().apply {
                            moveTo(31f * sx, 21f * sy)
                            lineTo(41f * sx, 17f * sy)
                            lineTo(45f * sx, 17f * sy)
                            lineTo(45f * sx, hemY * sy)
                            lineTo(34f * sx, hemY * sy)
                            lineTo(34f * sx, 36f * sy)
                            lineTo(27f * sx, 49f * sy)
                            lineTo(19f * sx, 44f * sy)
                            close()
                        }
                        val rightOpen = Path().apply {
                            moveTo(65f * sx, 21f * sy)
                            lineTo(55f * sx, 17f * sy)
                            lineTo(51f * sx, 17f * sy)
                            lineTo(51f * sx, hemY * sy)
                            lineTo(62f * sx, hemY * sy)
                            lineTo(62f * sx, 36f * sy)
                            lineTo(69f * sx, 49f * sy)
                            lineTo(77f * sx, 44f * sy)
                            close()
                        }
                        drawPath(leftOpen, outerColor.copy(alpha = 0.92f))
                        drawPath(rightOpen, outerColor.copy(alpha = 0.92f))
                    }
                }
            }

            // 5. Scarf/Stole accent on tier 1 (Female: cozy cream/gold-rose stole; Male: Amber neck warmer/scarf)
            if (tier == 1) {
                val scarfColor = if (isFemale) Color(0xFFFDE68A) else Color(0xFFF59E0B)
                val scarf = Path().apply {
                    moveTo(40f * sx, 18f * sy)
                    cubicTo(44f * sx, 22f * sy, 52f * sx, 22f * sy, 56f * sx, 18f * sy)
                    lineTo(56f * sx, 25f * sy)
                    cubicTo(52f * sx, 28f * sy, 44f * sx, 28f * sy, 40f * sx, 25f * sy)
                    close()
                    moveTo(50f * sx, 23f * sy)
                    lineTo(if (isFemale) 57f * sx else 55f * sx, if (isFemale) 43f * sy else 39f * sy)
                    lineTo(49f * sx, if (isFemale) 43f * sy else 39f * sy)
                    lineTo(45f * sx, 23f * sy)
                    close()
                }
                drawPath(scarf, scarfColor)
            }

            // 6. Small umbrella badge when rainy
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
