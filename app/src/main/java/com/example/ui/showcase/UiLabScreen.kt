package com.example.ui.showcase

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import com.example.ui.components.widgets.QuickLoggerBarCard
import com.example.ui.components.widgets.SafeSpendRadialGaugeCard
import com.example.ui.components.widgets.WidgetStudioSheet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.SpendingHealthScore
import com.example.util.SpendingHealthTier

enum class LabScreenMode(val label: String, val icon: ImageVector) {
    HOME("CONSOLE", Icons.Default.Home),
    INSIGHTS("TELEMETRY", Icons.Default.BarChart),
    RECORDS("SLIPS", Icons.Default.List),
    WIDGETS("WIDGETS", Icons.Default.Widgets),
    STUDIO("CALIB", Icons.Default.Tune)
}

@Composable
fun UiLabScreen() {
    var currentScreen by remember { mutableStateOf(LabScreenMode.HOME) }

    // Prototyping live parameters
    var testScore by remember { mutableFloatStateOf(86f) }
    var showGridMatrix by remember { mutableStateOf(true) }
    var showGrainTexture by remember { mutableStateOf(true) }
    var showTicks by remember { mutableStateOf(true) }
    var showEmvChip by remember { mutableStateOf(true) }
    var showWidgetStudioSheet by remember { mutableStateOf(false) }

    val dynamicHealthScore = remember(testScore) {
        val scoreInt = testScore.toInt().coerceIn(15, 99)
        val tier = when {
            scoreInt >= 82 -> SpendingHealthTier.EXCELLENT
            scoreInt >= 70 -> SpendingHealthTier.HEALTHY
            scoreInt >= 52 -> SpendingHealthTier.FAIR
            else -> SpendingHealthTier.ATTENTION
        }
        val title = when (tier) {
            SpendingHealthTier.EXCELLENT -> "Peak Hardware Calibration"
            SpendingHealthTier.HEALTHY -> "Nominal Burn Frequency"
            SpendingHealthTier.FAIR -> "Discretionary Drift Alert"
            SpendingHealthTier.ATTENTION -> "Critical Burn Overdrive"
        }
        val sub = when (tier) {
            SpendingHealthTier.EXCELLENT -> "Burn rate is 18% below monthly planned envelope."
            SpendingHealthTier.HEALTHY -> "Pacing channels and reserve allocations are synchronized."
            SpendingHealthTier.FAIR -> "Channel 2 (Wants) consuming higher quota than planned."
            SpendingHealthTier.ATTENTION -> "Approaching monthly limit with 12 operating days left."
        }
        SpendingHealthScore(
            score = scoreInt,
            tier = tier,
            summaryTitle = title,
            summarySubtitle = sub,
            budgetDisciplineScore = (scoreInt * 1.05).toInt().coerceIn(10, 99),
            burnStabilityScore = (scoreInt * 0.95).toInt().coerceIn(10, 99),
            savingsBufferScore = (scoreInt * 0.9).toInt().coerceIn(10, 99),
            subscriptionRatioScore = 85,
            needsPct = 46,
            wantsPct = 28,
            savingsPct = 26,
            dailyBurnAmount = (2500 - (scoreInt * 18)).toDouble().coerceAtLeast(100.0),
            safeDailyAllowance = 850.0,
            topSpendingCategory = "Dining & Leisure",
            actionableTip = if (scoreInt >= 82) {
                "Nominal parameters: Saving extra 26% this cycle. Auto-sweep into liquid vault."
            } else {
                "Pacing drift: Dining channel is 24% above ceiling. Divert ₹1,200 to restore balance."
            }
        )
    }

    val isDark = isSystemInDarkTheme()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDark) ChassisCarbonBlack else ChassisRawAluminum)
            .then(if (showGridMatrix) Modifier.hardwareChassisGrid() else Modifier)
            .testTag("ui_lab_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Machined Hardware Terminal Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = HardwareAcidLime.copy(alpha = 0.2f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, HardwareAcidLime)
                    ) {
                        Text(
                            text = "OP-WISE",
                            fontFamily = SilkscreenFont,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = HardwareAcidLime,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "TACTILE CONSOLE",
                        fontFamily = UnboundedFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isDark) ChassisGunmetalDark else ChassisPaperCard,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(HardwareSignalGreen)
                        )
                        Text(
                            text = "CALIB LIVE",
                            fontFamily = SilkscreenFont,
                            fontSize = 8.sp,
                            color = HardwareSignalGreen
                        )
                    }
                }
            }

            // Screen Body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(220)) togetherWith
                                fadeOut(animationSpec = tween(140))
                    },
                    label = "lab_screen_transition"
                ) { target ->
                    when (target) {
                        LabScreenMode.HOME -> ArtisanHomeScreen(
                            currencySymbol = "₹",
                            showGrain = showGrainTexture
                        )
                        LabScreenMode.INSIGHTS -> ArtisanInsightsScreen(
                            healthScore = dynamicHealthScore,
                            currencySymbol = "₹",
                            showGrain = showGrainTexture
                        )
                        LabScreenMode.RECORDS -> ArtisanRecordsScreen(
                            currencySymbol = "₹",
                            showGrain = showGrainTexture
                        )
                        LabScreenMode.WIDGETS -> WidgetsLabBay(
                            currencySymbol = "₹",
                            onOpenStudio = { showWidgetStudioSheet = true }
                        )
                        LabScreenMode.STUDIO -> StudioControlsBay(
                            testScore = testScore,
                            onScoreChange = { testScore = it },
                            dynamicHealthScore = dynamicHealthScore,
                            showGridMatrix = showGridMatrix,
                            onGridChange = { showGridMatrix = it },
                            showGrainTexture = showGrainTexture,
                            onGrainChange = { showGrainTexture = it },
                            showTicks = showTicks,
                            onTicksChange = { showTicks = it },
                            showEmvChip = showEmvChip,
                            onEmvChange = { showEmvChip = it }
                        )
                    }
                }
            }

            if (showWidgetStudioSheet) {
                WidgetStudioSheet(
                    onDismiss = { showWidgetStudioSheet = false }
                )
            }

            // Hardware Console Dock (Tactile Pushbutton Strip)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDark) ChassisGunmetalDark else ChassisPaperCard,
                border = androidx.compose.foundation.BorderStroke(1.2.dp, if (isDark) ChassisBorderMachined else ChassisBorderLight),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LabScreenMode.entries.forEach { mode ->
                        val isSelected = currentScreen == mode
                        Surface(
                            onClick = { currentScreen = mode },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) HardwareAcidLime.copy(alpha = 0.2f) else Color.Transparent,
                            border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, HardwareAcidLime) else null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = mode.icon,
                                    contentDescription = mode.label,
                                    tint = if (isSelected) HardwareAcidLime else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = mode.label,
                                    fontFamily = SilkscreenFont,
                                    fontSize = 9.sp,
                                    color = if (isSelected) HardwareAcidLime else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioControlsBay(
    testScore: Float,
    onScoreChange: (Float) -> Unit,
    dynamicHealthScore: SpendingHealthScore,
    showGridMatrix: Boolean,
    onGridChange: (Boolean) -> Unit,
    showGrainTexture: Boolean,
    onGrainChange: (Boolean) -> Unit,
    showTicks: Boolean,
    onTicksChange: (Boolean) -> Unit,
    showEmvChip: Boolean,
    onEmvChange: (Boolean) -> Unit
) {
    val isDark = isSystemInDarkTheme()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hardware Chronometer Scrubber
        item {
            ArtisanTactileCard(
                modifier = Modifier.fillMaxWidth(),
                showScrews = true,
                showGrain = showGrainTexture,
                accentGlow = HardwareAcidLime
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TACHYMETER CALIBRATOR",
                            fontFamily = SilkscreenFont,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${testScore.toInt()} / 100",
                            fontFamily = UnboundedFont,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                testScore >= 82 -> HardwareAcidLime
                                testScore >= 70 -> HardwareBlueprintCyan
                                testScore >= 52 -> HardwareSafetyOrange
                                else -> HardwareSignalRed
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Slider(
                        value = testScore,
                        onValueChange = onScoreChange,
                        valueRange = 15f..99f,
                        colors = SliderDefaults.colors(
                            thumbColor = HardwareAcidLime,
                            activeTrackColor = HardwareAcidLime,
                            inactiveTrackColor = if (isDark) ChassisBorderMachined else Color(0xFFCBD5E1)
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("15 OVERDRIVE", fontSize = 8.sp, color = HardwareSignalRed, fontFamily = SilkscreenFont)
                        Text("55 DRIFT", fontSize = 8.sp, color = HardwareSafetyOrange, fontFamily = SilkscreenFont)
                        Text("75 NOMINAL", fontSize = 8.sp, color = HardwareBlueprintCyan, fontFamily = SilkscreenFont)
                        Text("99 PEAK", fontSize = 8.sp, color = HardwareAcidLime, fontFamily = SilkscreenFont)
                    }
                }
            }
        }

        // Tactile Material Switches
        item {
            ArtisanTactileCard(
                modifier = Modifier.fillMaxWidth(),
                showScrews = true,
                showGrain = showGrainTexture
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "HARDWARE CHASSIS SWITCHES",
                        fontFamily = SilkscreenFont,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    StudioToggleRow("Micro-Perforated Grille", "Architectural chassis grille on background", showGridMatrix, onGridChange)
                    StudioToggleRow("Polycarbonate / Brushed Grain", "Tactile micro-hatch surface lines", showGrainTexture, onGrainChange)
                    StudioToggleRow("60 Chronometer Radial Ticks", "Horological index markers around the dial", showTicks, onTicksChange)
                    StudioToggleRow("EMV Microcircuit Foil", "Physical card contact geometry", showEmvChip, onEmvChange)
                }
            }
        }

        // Live Preview of Artisan Card Stack
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "// LIVE CHRONOMETER HARDWARE PREVIEW",
                    fontFamily = SilkscreenFont,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ArtisanCardStack(
                    healthScore = dynamicHealthScore,
                    currencySymbol = "₹",
                    showTicks = showTicks,
                    showEmvChip = showEmvChip,
                    showGrain = showGrainTexture
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun StudioToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = SpaceGroteskFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                fontFamily = SpaceGroteskFont,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = HardwareAcidLime,
                checkedTrackColor = HardwareAcidLime.copy(alpha = 0.5f)
            )
        )
    }
}

@Composable
fun WidgetsLabBay(
    currencySymbol: String,
    onOpenStudio: () -> Unit
) {
    var liveDailySafeSpend by remember { mutableFloatStateOf(8333f) }
    var liveTodaySpend by remember { mutableFloatStateOf(2450f) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "// OBSIDIAN DARK GLASS WIDGET LABORATORY",
                fontFamily = SilkscreenFont,
                fontSize = 10.sp,
                color = HardwareAcidLime,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Live telemetry prototyping for launcher AppWidgets and in-app modular cards.",
                fontFamily = SpaceGroteskFont,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 1. Live Interactive Radial Gauge Widget Card
        item {
            Text(
                text = "1. SAFE-TO-SPEND CIRCULAR RADIAL GAUGE",
                fontFamily = SilkscreenFont,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            SafeSpendRadialGaugeCard(
                dailySafeSpend = liveDailySafeSpend.toDouble(),
                todaySpend = liveTodaySpend.toDouble(),
                currencySymbol = currencySymbol,
                daysRemainingInMonth = 3,
                onFormulaClick = {}
            )
        }

        // Live Parameter Sliders
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "SIMULATE SPEND TELEMETRY",
                        fontFamily = SilkscreenFont,
                        fontSize = 9.sp,
                        color = HardwareAcidLime
                    )

                    // Daily Safe Spend Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Daily Safe Target: ₹${liveDailySafeSpend.toInt()}",
                                fontFamily = SpaceGroteskFont,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Slider(
                            value = liveDailySafeSpend,
                            onValueChange = { liveDailySafeSpend = it },
                            valueRange = 1000f..20000f,
                            colors = SliderDefaults.colors(
                                thumbColor = HardwareAcidLime,
                                activeTrackColor = HardwareAcidLime
                            )
                        )
                    }

                    // Today's Spend Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Today's Spent: ₹${liveTodaySpend.toInt()}",
                                fontFamily = SpaceGroteskFont,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Slider(
                            value = liveTodaySpend,
                            onValueChange = { liveTodaySpend = it },
                            valueRange = 0f..25000f,
                            colors = SliderDefaults.colors(
                                thumbColor = HardwareSafetyOrange,
                                activeTrackColor = HardwareSafetyOrange
                            )
                        )
                    }
                }
            }
        }

        // 2. Live 1-Tap Quick Logger Bar Card
        item {
            Text(
                text = "2. 1-TAP QUICK LOGGER BAR DOCK",
                fontFamily = SilkscreenFont,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            QuickLoggerBarCard(
                currencySymbol = currencySymbol,
                onQuickLogPreset = { amount, _, _ ->
                    liveTodaySpend += amount.toFloat()
                },
                onOpenCashSheet = {},
                onOpenAddExpense = {},
                onOpenCalculator = {}
            )
        }

        // Launcher Pinning Launcher Studio Button
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = HardwareAcidLime.copy(alpha = 0.15f),
                border = androidx.compose.foundation.BorderStroke(1.dp, HardwareAcidLime.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenStudio() }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Widgets,
                        contentDescription = null,
                        tint = HardwareAcidLime,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "OPEN LAUNCHER WIDGET STUDIO",
                        fontFamily = SilkscreenFont,
                        fontSize = 11.sp,
                        color = HardwareAcidLime
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}
