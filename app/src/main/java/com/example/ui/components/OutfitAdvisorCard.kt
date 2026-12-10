package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ClothingRecommendation
import com.example.model.OuterwearLevel
import com.example.model.OutfitGender
import com.example.model.OutfitStyle
import com.example.model.ThermalSensitivity
import com.example.model.TimeOfDaySlot
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberSoftBg
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldInk
import com.example.ui.theme.EmeraldSoftBg
import com.example.ui.theme.OnSkyContainer
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.RoseInk
import com.example.ui.theme.SkyBorder
import com.example.ui.theme.SkyBright
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyInk
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SkySoftBg
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate600

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OutfitAdvisorCard(
    recommendation: ClothingRecommendation,
    styleMode: OutfitStyle,
    onChangeStyleMode: (OutfitStyle) -> Unit,
    gender: OutfitGender,
    onChangeGender: (OutfitGender) -> Unit,
    sensitivity: ThermalSensitivity,
    onChangeSensitivity: (ThermalSensitivity) -> Unit,
    isRainy: Boolean,
    dayLabel: String,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()

    val (outerBg, outerBorder, outerTitleColor) = when (recommendation.outerwearLevel) {
        OuterwearLevel.HEAVY -> if (isDark) {
            Triple(Color(0xFF172F4F), Color(0xFF285080), Color(0xFFBAE6FD))
        } else {
            Triple(SkySoftBg, SkyBorder, SkyInk)
        }
        OuterwearLevel.MEDIUM -> if (isDark) {
            Triple(Color(0xFF162A44), Color(0xFF24456E), Color(0xFFE0F2FE))
        } else {
            Triple(SkySoftBg.copy(alpha = 0.72f), SkyBorder.copy(alpha = 0.8f), MaterialTheme.colorScheme.onSurface)
        }
        OuterwearLevel.LIGHT -> if (isDark) {
            Triple(Color(0xFF2C2416), Color(0xFF574421), Color(0xFFFDE68A))
        } else {
            Triple(AmberSoftBg.copy(alpha = 0.85f), Color(0xFFFDE68A), MaterialTheme.colorScheme.onSurface)
        }
        OuterwearLevel.NONE -> if (isDark) {
            Triple(Color(0xFF142A24), Color(0xFF214A3F), Color(0xFFA7F3D0))
        } else {
            Triple(EmeraldSoftBg.copy(alpha = 0.85f), Color(0xFFA7F3D0), MaterialTheme.colorScheme.onSurface)
        }
    }

    val isRegionalFormal = recommendation.localStyleNote != null &&
        styleMode == OutfitStyle.WORK_SMART &&
        recommendation.clothingTier >= 4 &&
        (recommendation.items.top.contains("かりゆし") ||
            recommendation.items.top.contains("バロン") ||
            recommendation.items.top.contains("フィリピニアナ") ||
            recommendation.items.top.contains("バティック"))

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.9f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("clothing_advice_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header + Gender / Style / Thermal Sensitivity Switchers
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    Text(
                        text = "${dayLabel}の服装アドバイス",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "気温・体感・風速・寒暖差（${recommendation.tempRangeDiff}℃）から提案",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Distinct Color-Coded Gender Segmented Group (Sky for 男性, Rose for 女性)
                    SegmentedGroupContainer {
                        OutfitGender.entries.forEach { item ->
                            val selected = item == gender
                            val activeBg = if (item == OutfitGender.MALE) SkyPrimary else Color(0xFFE11D48)
                            SegmentedToggleItem(
                                selected = selected,
                                label = item.labelJa,
                                icon = Icons.Rounded.Person,
                                iconTint = if (selected) Color.White else {
                                    if (item == OutfitGender.MALE) SkyPrimary else RoseAccent
                                },
                                activeBgColor = activeBg,
                                activeTextColor = Color.White,
                                onClick = { onChangeGender(item) },
                                modifier = Modifier.testTag("gender_toggle_${item.name}")
                            )
                        }
                    }

                    // Style Segmented Group
                    SegmentedGroupContainer {
                        OutfitStyle.entries.forEach { item ->
                            val selected = item == styleMode
                            val icon = if (item == OutfitStyle.WORK_SMART) {
                                Icons.Rounded.WorkOutline
                            } else {
                                Icons.Rounded.Checkroom
                            }
                            SegmentedToggleItem(
                                selected = selected,
                                label = item.labelJa,
                                icon = icon,
                                iconTint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                activeBgColor = if (isDark) Color(0xFF1F385E) else Color.White,
                                activeTextColor = if (isDark) Color(0xFFE0F2FE) else OnSkyContainer,
                                onClick = { onChangeStyleMode(item) },
                                modifier = Modifier.testTag("style_toggle_${item.name}")
                            )
                        }
                    }

                    // Thermal Sensitivity Segmented Group
                    SegmentedGroupContainer {
                        ThermalSensitivity.entries.forEach { item ->
                            val selected = item == sensitivity
                            val (icon, iconTint, activeColor) = when (item) {
                                ThermalSensitivity.COLD_SENSITIVE -> Triple(
                                    Icons.Rounded.AcUnit,
                                    SkyBright,
                                    if (isDark) Color(0xFFE0F2FE) else SkyPrimary
                                )
                                ThermalSensitivity.STANDARD -> Triple(
                                    Icons.Rounded.Thermostat,
                                    EmeraldAccent,
                                    MaterialTheme.colorScheme.onSurface
                                )
                                ThermalSensitivity.HEAT_SENSITIVE -> Triple(
                                    Icons.Rounded.LocalFireDepartment,
                                    AmberAccent,
                                    if (isDark) Color(0xFFFDE68A) else Color(0xFF92400E)
                                )
                            }
                            SegmentedToggleItem(
                                selected = selected,
                                label = item.labelJa,
                                icon = icon,
                                iconTint = iconTint,
                                activeBgColor = if (isDark) Color(0xFF1F385E) else Color.White,
                                activeTextColor = activeColor,
                                onClick = { onChangeSensitivity(item) },
                                modifier = Modifier.testTag("sensitivity_toggle_${item.name}")
                            )
                        }
                    }
                }
            }

            // 2. Outfit Preview + Items IMMEDIATELY below the switchers for instant visual feedback
            AnimatedContent(
                targetState = Triple(gender, styleMode, recommendation.clothingTier),
                transitionSpec = {
                    fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(140))
                },
                label = "outfit_gender_style_transition"
            ) {
                val badgeBg = if (gender == OutfitGender.FEMALE) {
                    if (isDark) Color(0xFF4C1D35) else Color(0xFFFFE4E6)
                } else {
                    if (isDark) Color(0xFF163559) else SkyContainer
                }
                val badgeFg = if (gender == OutfitGender.FEMALE) {
                    if (isDark) Color(0xFFFBCFE8) else RoseInk
                } else {
                    if (isDark) Color(0xFFBAE6FD) else OnSkyContainer
                }
                val coordeLabel = if (gender == OutfitGender.MALE) "男性コーデ" else "女性コーデ"
                val styleShort = if (styleMode == OutfitStyle.WORK_SMART) "きれいめ" else "カジュアル"

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        OutfitIllustration(
                            tier = recommendation.clothingTier,
                            style = styleMode,
                            gender = gender,
                            rainy = isRainy,
                            regionalFormal = isRegionalFormal
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = badgeBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (gender == OutfitGender.FEMALE) RoseAccent else AmberAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "$coordeLabel · $styleShort",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = badgeFg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Text(
                                text = recommendation.headline,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = recommendation.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = if (isDark) MaterialTheme.colorScheme.outline else Color(0xFFF1F5F9))

                    // Garment Item Breakdown (2x2 Grid)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            GarmentDetailCell(
                                label = "アウター",
                                value = recommendation.items.outerwear,
                                modifier = Modifier.weight(1f)
                            )
                            GarmentDetailCell(
                                label = "トップス",
                                value = recommendation.items.top,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            GarmentDetailCell(
                                label = "ボトムス",
                                value = recommendation.items.bottom,
                                modifier = Modifier.weight(1f)
                            )
                            GarmentDetailCell(
                                label = "足元・持ち物",
                                value = "${recommendation.items.shoes} · ${recommendation.items.extra}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. Outerwear Necessity Callout
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(outerBg)
                    .border(1.dp, outerBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircleOutline,
                        contentDescription = null,
                        tint = if (recommendation.outerwearLevel == OuterwearLevel.NONE) {
                            if (isDark) Color(0xFF6EE7B7) else EmeraldInk
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp)
                    )
                    Column {
                        Text(
                            text = "上着の必要性",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isDark) Color(0xFF7DD3FC) else Color(0xFF075985)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = recommendation.outerwearLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = outerTitleColor
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = recommendation.outerwearReason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF334155)
                        )
                    }
                }
            }

            // 4. Regional Business / Formal Attire Note (when applicable)
            recommendation.localStyleNote?.let { note ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isDark) Color(0xFF152942) else SkySoftBg.copy(alpha = 0.65f)
                        )
                        .border(
                            1.dp,
                            if (isDark) Color(0xFF284B75) else SkyBorder.copy(alpha = 0.75f),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp)
                        )
                        Column {
                            Text(
                                text = note.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isDark) Color(0xFFBAE6FD) else OnSkyContainer
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = note.detail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF334155)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = if (isDark) MaterialTheme.colorScheme.outline else Color(0xFFF1F5F9))

            // 5. Morning / Noon / Evening / Night Outfit Guide
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "朝・昼・夕・夜の服装目安",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = MaterialTheme.typography.labelLarge.fontSize),
                    color = MaterialTheme.colorScheme.onSurface
                )

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val slots = recommendation.timeSlots
                    if (maxWidth >= 520.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            slots.forEach { slot ->
                                TimeOfDaySlotCard(
                                    slot = slot,
                                    isDark = isDark,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            slots.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { slot ->
                                        TimeOfDaySlotCard(
                                            slot = slot,
                                            isDark = isDark,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pair.size == 1) {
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
}

@Composable
private fun SegmentedGroupContainer(content: @Composable () -> Unit) {
    val isDark = isSystemInDarkTheme()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) MaterialTheme.colorScheme.surfaceVariant else SkySoftBg,
        border = BorderStroke(1.dp, if (isDark) MaterialTheme.colorScheme.outline else SkyContainer)
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
    }
}

@Composable
private fun SegmentedToggleItem(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    iconTint: Color,
    activeBgColor: Color,
    activeTextColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) activeBgColor else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) activeTextColor else Slate600.let {
                    if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else it
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GarmentDetailCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Slate400
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun TimeOfDaySlotCard(
    slot: TimeOfDaySlot,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val cardBg = if (isDark) Color(0xFF192B4A) else SkySoftBg.copy(alpha = 0.55f)
    val cardBorder = if (isDark) MaterialTheme.colorScheme.outline else SkyContainer
    val dividerColor = if (isDark) MaterialTheme.colorScheme.outline else SkyContainer.copy(alpha = 0.8f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = slot.period,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = slot.timeRange,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            WeatherIllustration(
                weatherCode = slot.weatherCode,
                size = IllustrationSize.SM
            )
        }

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = "${slot.temp}°",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "体感 ${slot.apparentTemp}°",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }

        HorizontalDivider(color = dividerColor)

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "上着：${slot.outerwearNeed}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (isDark) Color(0xFF7DD3FC) else Color(0xFF075985)
            )
            Text(
                text = slot.keyItem,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = slot.clothingTip,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
