package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import com.example.ui.theme.isAppInDarkTheme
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberCash
import com.example.ui.theme.AttentionHealthBrush
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.ExcellentHealthBrush
import com.example.ui.theme.FairHealthBrush
import com.example.ui.theme.HealthyHealthBrush
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.OutfitFamily
import com.example.ui.theme.PurpleCard
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.TealAccent
import com.example.ui.theme.currentRolePalette
import com.example.util.SpendingHealthScore
import com.example.util.SpendingHealthTier
import java.text.NumberFormat
import java.util.Locale

@Composable
fun ModernCardStack(
    healthScore: SpendingHealthScore,
    currencySymbol: String,
    onInspectInsights: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activeCardIndex by remember { mutableIntStateOf(0) }
    val isDark = isAppInDarkTheme()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("modern_card_stack_container")
    ) {
        // Card Stack Navigation Switcher Tabs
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
                CardStackTabPill(
                    title = "Health Score",
                    icon = Icons.Default.Shield,
                    isSelected = activeCardIndex == 0,
                    onClick = { activeCardIndex = 0 },
                    testTag = "tab_health_score"
                )
                CardStackTabPill(
                    title = "50/30/20 Rule",
                    icon = Icons.Default.PieChart,
                    isSelected = activeCardIndex == 1,
                    onClick = { activeCardIndex = 1 },
                    testTag = "tab_503020_rule"
                )
                CardStackTabPill(
                    title = "Smart Pacing",
                    icon = Icons.Default.AutoAwesome,
                    isSelected = activeCardIndex == 2,
                    onClick = { activeCardIndex = 2 },
                    testTag = "tab_smart_pacing"
                )
            }

            // Quick Cycle Arrow
            Surface(
                onClick = { activeCardIndex = (activeCardIndex + 1) % 3 },
                shape = CircleShape,
                color = if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0),
                modifier = Modifier
                    .size(28.dp)
                    .testTag("cycle_card_stack_btn")
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Next Card",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // Tactile Stacked Physical Layers
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            // Layer 2: Subtle peeking shadow layer behind
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(20.dp)
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        if (isDark) Color(0xFF0F172A).copy(alpha = 0.5f)
                        else Color(0xFFCBD5E1).copy(alpha = 0.5f)
                    )
            )

            // Layer 1: Near peeking layer behind
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.96f)
                    .height(28.dp)
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        if (isDark) Color(0xFF1E293B).copy(alpha = 0.65f)
                        else Color(0xFFE2E8F0).copy(alpha = 0.7f)
                    )
            )

            // Primary Active Card
            AnimatedContent(
                targetState = activeCardIndex,
                transitionSpec = {
                    fadeIn(animationSpec = tween(300)) togetherWith
                            fadeOut(animationSpec = tween(200))
                },
                label = "card_stack_transition"
            ) { targetIndex ->
                when (targetIndex) {
                    0 -> SpendingHealthGaugeCard(
                        healthScore = healthScore,
                        currencySymbol = currencySymbol,
                        onInspectInsights = onInspectInsights
                    )
                    1 -> FiftyThirtyTwentyBudgetCard(
                        healthScore = healthScore,
                        onInspectInsights = onInspectInsights
                    )
                    else -> SmartPacingActionCard(
                        healthScore = healthScore,
                        currencySymbol = currencySymbol,
                        onInspectInsights = onInspectInsights
                    )
                }
            }
        }
    }
}

@Composable
private fun CardStackTabPill(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val isDark = isAppInDarkTheme()
    val bg = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        if (isDark) Color(0xFF131B2E) else Color(0xFFF1F5F9)
    }

    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = bg,
        border = if (isSelected) {
            androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        } else {
            androidx.compose.foundation.BorderStroke(1.dp, Color.Transparent)
        },
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = contentColor
            )
        }
    }
}

/**
 * Top Card 1: Interactive Radial Gauge Spending Health Score
 */
@Composable
fun SpendingHealthGaugeCard(
    healthScore: SpendingHealthScore,
    currencySymbol: String,
    onInspectInsights: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isAppInDarkTheme()
    val animatedProgress = remember { Animatable(0f) }

    LaunchedEffect(healthScore.score) {
        animatedProgress.animateTo(
            targetValue = healthScore.score / 100f,
            animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
        )
    }

    val tierBrush = when (healthScore.tier) {
        SpendingHealthTier.EXCELLENT -> ExcellentHealthBrush
        SpendingHealthTier.HEALTHY -> HealthyHealthBrush
        SpendingHealthTier.FAIR -> FairHealthBrush
        SpendingHealthTier.ATTENTION -> AttentionHealthBrush
    }

    val tierBadgeColor = when (healthScore.tier) {
        SpendingHealthTier.EXCELLENT -> Emerald400
        SpendingHealthTier.HEALTHY -> CyanAccent
        SpendingHealthTier.FAIR -> AmberCash
        SpendingHealthTier.ATTENTION -> RoseExpense
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("health_score_gauge_card"),
        borderGlowColor = tierBadgeColor.copy(alpha = 0.35f),
        meshGlowColors = if (isDark) listOf(
            tierBadgeColor.copy(alpha = 0.22f),
            Color(0xFF1E1B4B).copy(alpha = 0.35f),
            Color(0xFF0F172A).copy(alpha = 0.70f)
        ) else listOf(
            tierBadgeColor.copy(alpha = 0.15f),
            Color(0xFFF1F5F9).copy(alpha = 0.60f),
            Color.White.copy(alpha = 0.85f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Header Row with Score Tier Badge & Pacing Tag
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(tierBadgeColor)
                    )
                    Text(
                        text = "FINANCIAL HEALTH SCORE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tierBadgeColor.copy(alpha = 0.15f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, tierBadgeColor.copy(alpha = 0.4f)),
                    modifier = Modifier.testTag("health_tier_badge")
                ) {
                    Text(
                        text = healthScore.tier.label.uppercase(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tierBadgeColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Center: Circular Arc Gauge + Big Metric
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Circular Neon Arc
                Box(
                    modifier = Modifier
                        .size(118.dp)
                        .testTag("health_gauge_arc_canvas"),
                    contentAlignment = Alignment.Center
                ) {
                    val trackColor = if (isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 12.dp.toPx()
                        val arcPadding = strokeWidth / 2
                        val arcSize = Size(size.width - arcPadding * 2, size.height - arcPadding * 2)
                        val topLeft = Offset(arcPadding, arcPadding)

                        // Background track (260 degree arc)
                        drawArc(
                            color = trackColor,
                            startAngle = 140f,
                            sweepAngle = 260f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )

                        // Progress arc
                        val sweep = 260f * animatedProgress.value
                        if (sweep > 0f) {
                            drawArc(
                                brush = tierBrush,
                                startAngle = 140f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                    }

                    // Score inside the arc
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "${healthScore.score}",
                            fontFamily = OutfitFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 32.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "/ 100",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Right Column: Summary & Daily Burn Metrics
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = healthScore.summaryTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = healthScore.summarySubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Daily Burn Pill
                    val burnFormatted = NumberFormat.getNumberInstance(Locale.getDefault())
                        .format(healthScore.dailyBurnAmount.toInt())
                    val safeFormatted = NumberFormat.getNumberInstance(Locale.getDefault())
                        .format(healthScore.safeDailyAllowance.toInt())

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDark) Color(0xFF0F172A).copy(alpha = 0.6f) else Color(0xFFF1F5F9),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Today's Pace",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$currencySymbol$burnFormatted / $currencySymbol$safeFormatted",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (healthScore.dailyBurnAmount <= healthScore.safeDailyAllowance) Emerald500 else RoseExpense
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bottom Mini Pillars: Budget Discipline & Savings Buffer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ScorePillarItem(
                    label = "Budget Discipline",
                    value = "${healthScore.budgetDisciplineScore}%",
                    progress = healthScore.budgetDisciplineScore / 100f,
                    color = Emerald500,
                    modifier = Modifier.weight(1f)
                )
                ScorePillarItem(
                    label = "Burn Stability",
                    value = "${healthScore.burnStabilityScore}%",
                    progress = healthScore.burnStabilityScore / 100f,
                    color = CyanAccent,
                    modifier = Modifier.weight(1f)
                )
                ScorePillarItem(
                    label = "Savings Buffer",
                    value = "${healthScore.savingsPct}%",
                    progress = healthScore.savingsPct / 50f,
                    color = PurpleCard,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ScorePillarItem(
    label: String,
    value: String,
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val isDark = isAppInDarkTheme()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isDark) Color(0xFF0F172A).copy(alpha = 0.4f) else Color(0xFFF8FAFC))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(CircleShape),
            color = color,
            trackColor = color.copy(alpha = 0.2f),
        )
    }
}

/**
 * Card 2: 50 / 30 / 20 Budget Distribution Card
 */
@Composable
fun FiftyThirtyTwentyBudgetCard(
    healthScore: SpendingHealthScore,
    onInspectInsights: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isAppInDarkTheme()

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("fifty_thirty_twenty_card"),
        borderGlowColor = CyanAccent.copy(alpha = 0.35f),
        onClick = onInspectInsights,
        meshGlowColors = if (isDark) listOf(
            CyanAccent.copy(alpha = 0.20f),
            IndigoAccent.copy(alpha = 0.25f),
            Color(0xFF0F172A).copy(alpha = 0.70f)
        ) else listOf(
            CyanAccent.copy(alpha = 0.15f),
            Color(0xFFF1F5F9).copy(alpha = 0.60f),
            Color.White.copy(alpha = 0.85f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PieChart,
                        contentDescription = null,
                        tint = CyanAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "50 / 30 / 20 BUDGET ALLOCATION",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "Tap for Analytics",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Multi-segment horizontal progress bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(CircleShape)
            ) {
                val total = (healthScore.needsPct + healthScore.wantsPct + healthScore.savingsPct).coerceAtLeast(1)
                val needsWeight = healthScore.needsPct.toFloat() / total
                val wantsWeight = healthScore.wantsPct.toFloat() / total
                val savingsWeight = healthScore.savingsPct.toFloat() / total

                Box(
                    modifier = Modifier
                        .weight(needsWeight.coerceAtLeast(0.05f))
                        .fillMaxSize()
                        .background(Emerald500)
                )
                Box(
                    modifier = Modifier
                        .weight(wantsWeight.coerceAtLeast(0.05f))
                        .fillMaxSize()
                        .background(AmberCash)
                )
                Box(
                    modifier = Modifier
                        .weight(savingsWeight.coerceAtLeast(0.05f))
                        .fillMaxSize()
                        .background(IndigoAccent)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3 Pillar Breakdowns: Needs (50%), Wants (30%), Savings (20%)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RuleSegmentPill(
                    title = "Needs (50%)",
                    actualPct = "${healthScore.needsPct}%",
                    isGood = healthScore.needsPct <= 55,
                    color = Emerald500,
                    modifier = Modifier.weight(1f)
                )
                RuleSegmentPill(
                    title = "Wants (30%)",
                    actualPct = "${healthScore.wantsPct}%",
                    isGood = healthScore.wantsPct <= 35,
                    color = AmberCash,
                    modifier = Modifier.weight(1f)
                )
                RuleSegmentPill(
                    title = "Savings (20%)",
                    actualPct = "${healthScore.savingsPct}%",
                    isGood = healthScore.savingsPct >= 15,
                    color = IndigoAccent,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "PaisaWise balances essential groceries & utilities under Needs while capping discretionary leisure under Wants.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun RuleSegmentPill(
    title: String,
    actualPct: String,
    isGood: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val isDark = isAppInDarkTheme()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isDark) Color(0xFF0F172A).copy(alpha = 0.5f) else Color(0xFFF1F5F9))
            .border(
                1.dp,
                if (isGood) color.copy(alpha = 0.4f) else RoseExpense.copy(alpha = 0.4f),
                RoundedCornerShape(12.dp)
            )
            .padding(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = title,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = actualPct,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (isGood) color else RoseExpense
        )
    }
}

/**
 * Card 3: Smart Pacing & Actionable AI Insights Card
 */
@Composable
fun SmartPacingActionCard(
    healthScore: SpendingHealthScore,
    currencySymbol: String,
    onInspectInsights: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isAppInDarkTheme()
    val rolePalette = currentRolePalette()

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("smart_pacing_card"),
        borderGlowColor = rolePalette.accentLight.copy(alpha = 0.35f),
        onClick = onInspectInsights,
        meshGlowColors = if (isDark) listOf(
            rolePalette.accent.copy(alpha = 0.20f),
            rolePalette.secondaryPop.copy(alpha = 0.14f),
            rolePalette.cardBaseTint.copy(alpha = 0.72f)
        ) else listOf(
            rolePalette.accent.copy(alpha = 0.12f),
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            Color.White.copy(alpha = 0.88f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = rolePalette.accentLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "SMART FINANCIAL RECOMMENDATION",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = rolePalette.accentLight,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = healthScore.actionableTip,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Top category pacing: ${healthScore.topSpendingCategory}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Safe Allowance: $currencySymbol${healthScore.safeDailyAllowance.toInt()}/d",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Emerald500
                    )
                }
            }
        }
    }
}
