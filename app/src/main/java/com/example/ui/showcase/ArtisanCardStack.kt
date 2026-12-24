package com.example.ui.showcase

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.SpendingHealthScore
import com.example.util.SpendingHealthTier
import kotlin.math.cos
import kotlin.math.sin

/**
 * ArtisanCardStack:
 * Hardware Synthesizer & Swiss Chronometer Architecture
 * - 60-index illuminated chronometer dial with Acid Lime & Safety Orange
 * - Torx screw fasteners and knurled mechanical selector
 * - Dot-matrix Silkscreen and heavy Unbounded typography
 */
@Composable
fun ArtisanCardStack(
    healthScore: SpendingHealthScore,
    currencySymbol: String,
    showTicks: Boolean = true,
    showEmvChip: Boolean = true,
    showGrain: Boolean = true,
    modifier: Modifier = Modifier
) {
    var activeCardIndex by remember { mutableIntStateOf(0) }
    val isDark = isSystemInDarkTheme()

    Column(modifier = modifier.fillMaxWidth()) {
        // Hardware Module Selector Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HardwareModuleTab(
                    code = "MOD-01",
                    title = "CHRONO",
                    isSelected = activeCardIndex == 0,
                    onClick = { activeCardIndex = 0 }
                )
                HardwareModuleTab(
                    code = "MOD-02",
                    title = "SPECTRUM",
                    isSelected = activeCardIndex == 1,
                    onClick = { activeCardIndex = 1 }
                )
                HardwareModuleTab(
                    code = "MOD-03",
                    title = "TELEMETRY",
                    isSelected = activeCardIndex == 2,
                    onClick = { activeCardIndex = 2 }
                )
            }

            Surface(
                onClick = { activeCardIndex = (activeCardIndex + 1) % 3 },
                shape = RoundedCornerShape(6.dp),
                color = if (isDark) ChassisGunmetalDark else ChassisPaperCard,
                border = androidx.compose.foundation.BorderStroke(1.2.dp, HardwareAcidLime),
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Next Module",
                        tint = HardwareAcidLime,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // Layered Machined Chassis Tray
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            // Layer 2: Deep chassis recess
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(20.dp)
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isDark) Color(0xFF060709) else Color(0xFFC7C1B0))
            )

            // Layer 1: Intermediate anodized bevel
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.96f)
                    .height(28.dp)
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (isDark) Color(0xFF0F1218) else Color(0xFFDDD7C8))
            )

            // Active Hardware Module Card
            AnimatedContent(
                targetState = activeCardIndex,
                transitionSpec = {
                    fadeIn(animationSpec = tween(240)) togetherWith
                            fadeOut(animationSpec = tween(160))
                },
                label = "hardware_card_switch"
            ) { targetIdx ->
                when (targetIdx) {
                    0 -> HardwareChronometerModule(
                        healthScore = healthScore,
                        currencySymbol = currencySymbol,
                        showTicks = showTicks,
                        showEmvChip = showEmvChip,
                        showGrain = showGrain
                    )
                    1 -> HardwareSpectrumModule(
                        healthScore = healthScore,
                        showGrain = showGrain
                    )
                    else -> HardwareTelemetryModule(
                        healthScore = healthScore,
                        currencySymbol = currencySymbol,
                        showGrain = showGrain
                    )
                }
            }
        }
    }
}

@Composable
private fun HardwareModuleTab(
    code: String,
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val activeColor = HardwareAcidLime
    val inactiveColor = if (isDark) ChassisTextMuted else ChassisTextMutedLight

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(6.dp),
        color = if (isSelected) {
            if (isDark) ChassisGunmetalDark else ChassisPaperCard
        } else Color.Transparent,
        border = if (isSelected) {
            androidx.compose.foundation.BorderStroke(1.2.dp, activeColor)
        } else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = code,
                fontSize = 8.sp,
                fontFamily = SilkscreenFont,
                color = if (isSelected) activeColor else inactiveColor
            )
            Text(
                text = title,
                fontSize = 10.sp,
                fontFamily = SilkscreenFont,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) MaterialTheme.colorScheme.onSurface else inactiveColor
            )
        }
    }
}

/**
 * Card 1: Precision Chronometer Horological Dial in Acid Lime
 */
@Composable
private fun HardwareChronometerModule(
    healthScore: SpendingHealthScore,
    currencySymbol: String,
    showTicks: Boolean,
    showEmvChip: Boolean,
    showGrain: Boolean
) {
    val isDark = isSystemInDarkTheme()
    val animatedProgress = remember { Animatable(0f) }

    LaunchedEffect(healthScore.score) {
        animatedProgress.animateTo(
            targetValue = healthScore.score / 100f,
            animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
        )
    }

    val tierAccent = when (healthScore.tier) {
        SpendingHealthTier.EXCELLENT -> HardwareAcidLime
        SpendingHealthTier.HEALTHY -> HardwareBlueprintCyan
        SpendingHealthTier.FAIR -> HardwareSafetyOrange
        SpendingHealthTier.ATTENTION -> HardwareSignalRed
    }

    ArtisanTactileCard(
        modifier = Modifier.fillMaxWidth(),
        showScrews = true,
        showGrain = showGrain,
        accentGlow = tierAccent,
        elevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            // Module Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(tierAccent)
                    )
                    Text(
                        text = "CHRONO.TACHYMETER // 60-SEC DIAL",
                        fontFamily = SilkscreenFont,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (showEmvChip) {
                    // Gold EMV Circuit Badge
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = HardwareGoldFoil.copy(alpha = 0.2f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, HardwareGoldFoil)
                    ) {
                        Text(
                            text = "EMV SEC",
                            fontFamily = SilkscreenFont,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = HardwareGoldFoil,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Horological Dial & Telemetry Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // 60-Tick Chronometer Instrument Canvas
                Box(
                    modifier = Modifier.size(126.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val activeTickCount = (60 * animatedProgress.value).toInt()

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2, size.height / 2)
                        val radius = (size.width / 2) - 8.dp.toPx()

                        // Draw 60 radial chronometer tick marks
                        for (i in 0 until 60) {
                            val angleDeg = 140f + (260f * (i / 59f))
                            val angleRad = Math.toRadians(angleDeg.toDouble())

                            val isMajor = i % 15 == 0
                            val tickLength = if (isMajor) 9.dp.toPx() else 5.dp.toPx()
                            val strokeW = if (isMajor) 2.2f else 1.2f

                            val innerR = radius - tickLength
                            val outerR = radius

                            val startX = center.x + (innerR * cos(angleRad)).toFloat()
                            val startY = center.y + (innerR * sin(angleRad)).toFloat()
                            val endX = center.x + (outerR * cos(angleRad)).toFloat()
                            val endY = center.y + (outerR * sin(angleRad)).toFloat()

                            val isLit = i <= activeTickCount
                            val tickColor = if (isLit) {
                                if (i > 45) HardwareAcidLime else if (i > 25) HardwareBlueprintCyan else HardwareSafetyOrange
                            } else {
                                if (isDark) ChassisBorderMachined else Color(0xFFC7C1B0)
                            }

                            if (showTicks) {
                                drawLine(
                                    color = tickColor,
                                    start = Offset(startX, startY),
                                    end = Offset(endX, endY),
                                    strokeWidth = strokeW
                                )
                            }
                        }
                    }

                    // Digital Readout inside Chronometer
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "${healthScore.score}",
                            fontFamily = UnboundedFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 32.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = healthScore.tier.label.uppercase(),
                            fontFamily = SilkscreenFont,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = tierAccent
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Telemetry Readout Box
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = healthScore.summaryTitle,
                        fontFamily = SpaceGroteskFont,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = healthScore.summarySubtitle,
                        fontFamily = SpaceGroteskFont,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 15.sp
                    )

                    // Daily Burn Hardware Counter
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isDark) ChassisCarbonBlack else Color(0xFFDDD7C8))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "BURN/ALLOW",
                                fontFamily = SilkscreenFont,
                                fontSize = 8.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$currencySymbol${healthScore.dailyBurnAmount.toInt()} / $currencySymbol${healthScore.safeDailyAllowance.toInt()}",
                                fontFamily = SilkscreenFont,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (healthScore.dailyBurnAmount <= healthScore.safeDailyAllowance) HardwareAcidLime else HardwareSafetyOrange
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Sub-modules: 3 Hardware Calibrated Gauges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HardwareCalibrationBar(
                    label = "DISCIPLINE",
                    value = "${healthScore.budgetDisciplineScore}%",
                    progress = healthScore.budgetDisciplineScore / 100f,
                    accent = HardwareAcidLime,
                    modifier = Modifier.weight(1f)
                )
                HardwareCalibrationBar(
                    label = "STABILITY",
                    value = "${healthScore.burnStabilityScore}%",
                    progress = healthScore.burnStabilityScore / 100f,
                    accent = HardwareBlueprintCyan,
                    modifier = Modifier.weight(1f)
                )
                HardwareCalibrationBar(
                    label = "SAVINGS",
                    value = "${healthScore.savingsPct}%",
                    progress = healthScore.savingsPct / 40f,
                    accent = HardwareSafetyOrange,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HardwareCalibrationBar(
    label: String,
    value: String,
    progress: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isDark) ChassisCarbonBlack else Color(0xFFDDD7C8))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontFamily = SilkscreenFont,
                fontSize = 8.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                fontFamily = SilkscreenFont,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.5.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = accent,
            trackColor = accent.copy(alpha = 0.2f)
        )
    }
}

/**
 * Card 2: 50/30/20 Frequency Spectrum Module
 */
@Composable
private fun HardwareSpectrumModule(
    healthScore: SpendingHealthScore,
    showGrain: Boolean
) {
    val isDark = isSystemInDarkTheme()

    ArtisanTactileCard(
        modifier = Modifier.fillMaxWidth(),
        showScrews = true,
        showGrain = showGrain,
        accentGlow = HardwareBlueprintCyan,
        elevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "50/30/20 SPECTRUM // FREQ ALLOC",
                    fontFamily = SilkscreenFont,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "CHANNEL ACTIVE",
                    fontFamily = SilkscreenFont,
                    fontSize = 8.sp,
                    color = HardwareBlueprintCyan
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3-Color Segmented Hardware Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
            ) {
                val total = (healthScore.needsPct + healthScore.wantsPct + healthScore.savingsPct).coerceAtLeast(1)
                val needsWeight = healthScore.needsPct.toFloat() / total
                val wantsWeight = healthScore.wantsPct.toFloat() / total
                val savingsWeight = healthScore.savingsPct.toFloat() / total

                Box(
                    modifier = Modifier
                        .weight(needsWeight.coerceAtLeast(0.05f))
                        .fillMaxSize()
                        .background(HardwareAcidLime)
                )
                Box(
                    modifier = Modifier
                        .weight(wantsWeight.coerceAtLeast(0.05f))
                        .fillMaxSize()
                        .background(HardwareSafetyOrange)
                )
                Box(
                    modifier = Modifier
                        .weight(savingsWeight.coerceAtLeast(0.05f))
                        .fillMaxSize()
                        .background(HardwareBlueprintCyan)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3 Channel Sliders
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SpectrumChannelRow(channel = "CH-01", label = "Core Needs", actual = "${healthScore.needsPct}%", ceiling = "Max 50%", color = HardwareAcidLime)
                SpectrumChannelRow(channel = "CH-02", label = "Discretionary", actual = "${healthScore.wantsPct}%", ceiling = "Max 30%", color = HardwareSafetyOrange)
                SpectrumChannelRow(channel = "CH-03", label = "Capital Buffer", actual = "${healthScore.savingsPct}%", ceiling = "Min 20%", color = HardwareBlueprintCyan)
            }
        }
    }
}

@Composable
private fun SpectrumChannelRow(
    channel: String,
    label: String,
    actual: String,
    ceiling: String,
    color: Color
) {
    val isDark = isSystemInDarkTheme()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (isDark) ChassisCarbonBlack else Color(0xFFDDD7C8))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = channel,
                fontFamily = SilkscreenFont,
                fontSize = 9.sp,
                color = color
            )
            Text(
                text = label,
                fontFamily = SpaceGroteskFont,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = ceiling,
                fontFamily = SilkscreenFont,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = actual,
                fontFamily = SilkscreenFont,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

/**
 * Card 3: Hardware Dispatch & Telemetry Module
 */
@Composable
private fun HardwareTelemetryModule(
    healthScore: SpendingHealthScore,
    currencySymbol: String,
    showGrain: Boolean
) {
    val isDark = isSystemInDarkTheme()

    ArtisanTactileCard(
        modifier = Modifier.fillMaxWidth(),
        showScrews = true,
        showGrain = showGrain,
        accentGlow = HardwareSafetyOrange,
        elevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SYS.BUS // DISPATCH INTEL",
                    fontFamily = SilkscreenFont,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = HardwareAcidLime,
                    modifier = Modifier.size(15.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = healthScore.actionableTip,
                fontFamily = SpaceGroteskFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 19.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (isDark) ChassisCarbonBlack else Color(0xFFDDD7C8),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "HOT VECTOR: ${healthScore.topSpendingCategory.uppercase()}",
                        fontFamily = SilkscreenFont,
                        fontSize = 9.sp,
                        color = HardwareSafetyOrange
                    )
                    Text(
                        text = "SAFE: $currencySymbol${healthScore.safeDailyAllowance.toInt()}/D",
                        fontFamily = SilkscreenFont,
                        fontSize = 9.sp,
                        color = HardwareAcidLime
                    )
                }
            }
        }
    }
}
