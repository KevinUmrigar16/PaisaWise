package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.DefaultCategories
import com.example.ui.components.ExportReportDialog
import com.example.ui.components.CategoryBarChart
import com.example.ui.components.DonutChart
import com.example.ui.components.ModernCardStack
import com.example.ui.components.SpendSplitMeter
import com.example.ui.components.motionStaggerReveal
import com.example.ui.theme.AmberCash
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.Emerald500
import com.example.ui.theme.NeoGlassCard
import com.example.ui.theme.OutfitFamily
import com.example.ui.theme.PurpleCard
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.neoMeshBackground
import com.example.viewmodel.CategorySpend
import com.example.viewmodel.ExpenseViewModel
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Shield
import java.util.Calendar
import java.util.Locale

enum class ChartDisplayMode {
    PIE,
    BAR,
    BOTH
}

enum class AnalyticsTimeRange(val label: String) {
    THIS_MONTH("This Month"),
    LAST_7_DAYS("Last 7 Days"),
    ALL_TIME("All Time")
}

@Composable
fun AnalyticsScreen(
    viewModel: ExpenseViewModel,
    modifier: Modifier = Modifier
) {
    val currency by viewModel.currencySymbol.collectAsStateWithLifecycle()
    val appRole by viewModel.appRole.collectAsStateWithLifecycle()
    val healthScore by viewModel.spendingHealthScore.collectAsStateWithLifecycle()
    val allExpenses by viewModel.allExpenses.collectAsStateWithLifecycle()
    val weeklyTrend by viewModel.weeklyTrend.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val userBio by viewModel.userBio.collectAsStateWithLifecycle()
    val overallBudget by viewModel.overallBudget.collectAsStateWithLifecycle()

    var selectedChartMode by remember { mutableStateOf(ChartDisplayMode.BOTH) }
    var isSolidPieMode by remember { mutableStateOf(false) }
    var selectedTimeRange by remember { mutableStateOf(AnalyticsTimeRange.THIS_MONTH) }
    var isSamplePreviewEnabled by remember { mutableStateOf(false) }
    var showExportReportDialog by remember { mutableStateOf(false) }

    // Filter expenses based on selected time range
    val now = System.currentTimeMillis()
    val filteredExpenses = remember(allExpenses, selectedTimeRange) {
        when (selectedTimeRange) {
            AnalyticsTimeRange.THIS_MONTH -> {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val startOfMonth = cal.timeInMillis
                val endOfMonth = (cal.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                    set(Calendar.MILLISECOND, 999)
                }.timeInMillis
                allExpenses.filter { it.timestamp in startOfMonth..endOfMonth && it.type == "EXPENSE" }
            }
            AnalyticsTimeRange.LAST_7_DAYS -> {
                val sevenDaysAgo = now - (7 * 24 * 3600 * 1000L)
                allExpenses.filter { it.timestamp >= sevenDaysAgo && it.type == "EXPENSE" }
            }
            AnalyticsTimeRange.ALL_TIME -> {
                allExpenses.filter { it.type == "EXPENSE" }
            }
        }
    }

    // Dynamic category breakdown computation
    val computedTotalSpend = filteredExpenses.sumOf { it.amount }
    val realCategoryBreakdown = remember(filteredExpenses, computedTotalSpend) {
        if (computedTotalSpend <= 0.0) emptyList()
        else {
            filteredExpenses
                .groupBy { it.category }
                .map { (cat, list) ->
                    val amt = list.sumOf { it.amount }
                    CategorySpend(
                        categoryName = cat,
                        amount = amt,
                        percentage = (amt / computedTotalSpend).toFloat(),
                        count = list.size
                    )
                }
                .sortedByDescending { it.amount }
        }
    }

    // Sample data for preview mode (when user wants to test D3/Recharts charts before real expenses accumulate)
    val sampleSpends = remember(appRole) {
        listOf(
            CategorySpend("Food & Dining", 6800.0, 0.34f, 14),
            CategorySpend("Groceries", 4500.0, 0.225f, 8),
            CategorySpend("Shopping", 3600.0, 0.18f, 5),
            CategorySpend(
                if (appRole == com.example.model.AppRole.STUDENT) "Hostel & Supplies" else "Utilities & Bills",
                2600.0, 0.13f, 3
            ),
            CategorySpend("Transport", 1500.0, 0.075f, 9),
            CategorySpend("Entertainment", 1000.0, 0.05f, 2)
        )
    }
    val sampleTotal = sampleSpends.sumOf { it.amount }

    val displayCategoryBreakdown = if (allExpenses.isEmpty() && isSamplePreviewEnabled) sampleSpends else realCategoryBreakdown
    val displayTotalSpend = if (allExpenses.isEmpty() && isSamplePreviewEnabled) sampleTotal else computedTotalSpend

    val totalCount = if (allExpenses.isEmpty() && isSamplePreviewEnabled) 41 else filteredExpenses.size
    val dailyAvg = if (allExpenses.isEmpty() && isSamplePreviewEnabled) 666.0 else (if (weeklyTrend.isNotEmpty()) weeklyTrend.map { it.amount }.average() else 0.0)
    val highestDay = weeklyTrend.maxByOrNull { it.amount }

    // Top Category Dominance
    val topCategory = displayCategoryBreakdown.firstOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .neoMeshBackground()
            .testTag("analytics_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Dashboard Title
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Visual Analytics",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Expense distribution by category (Pie & Bar)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = { showExportReportDialog = true },
                    modifier = Modifier.testTag("analytics_export_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.FileDownload,
                        contentDescription = "Export Monthly Report",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Time Range Filter Bar (This Month / Last 7 Days / All Time) with sliding spring indicator
        item {
            com.example.ui.components.AnimatedBackgroundTabs(
                items = AnalyticsTimeRange.entries,
                selectedItem = selectedTimeRange,
                onSelectItem = { selectedTimeRange = it },
                labelProvider = { it.label }
            )
        }

        // Neo-Fintech Financial Health Card Stack (0-100 Gauge, 50/30/20 & Pacing)
        item {
            Box(modifier = Modifier.motionStaggerReveal(index = 0)) {
                ModernCardStack(
                    healthScore = healthScore,
                    currencySymbol = currency
                )
            }
        }

        // Neo-Fintech Financial Health & 50/30/20 Deep-Dive Card
        item {
            NeoGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("analytics_financial_health_deep_dive"),
                borderGlowColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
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
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "FINANCIAL HEALTH BREAKDOWN",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = "${healthScore.score} / 100",
                            fontFamily = OutfitFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = Emerald500
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 4 Health Pillars
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AnalyticsHealthPillarRow(
                            title = "Budget Discipline",
                            subtitle = "Spend pace vs elapsed calendar days",
                            score = healthScore.budgetDisciplineScore,
                            color = Emerald500
                        )
                        AnalyticsHealthPillarRow(
                            title = "Burn Rate Stability",
                            subtitle = "Daily expenditure vs safe allowance",
                            score = healthScore.burnStabilityScore,
                            color = CyanAccent
                        )
                        AnalyticsHealthPillarRow(
                            title = "50/30/20 Rule Compliance",
                            subtitle = "Needs: ${healthScore.needsPct}% • Wants: ${healthScore.wantsPct}% • Savings: ${healthScore.savingsPct}%",
                            score = if (healthScore.needsPct <= 55 && healthScore.wantsPct <= 35) 92 else 68,
                            color = AmberCash
                        )
                        AnalyticsHealthPillarRow(
                            title = "Subscription Overhead",
                            subtitle = "Recurring commitments share of budget",
                            score = healthScore.subscriptionRatioScore,
                            color = PurpleCard
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // AI Insights Tip
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = AmberCash,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = healthScore.actionableTip,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }

        // Fresh Start Notice with Interactive Sample Preview Toggle
        if (allExpenses.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Preview Sample Visuals",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isSamplePreviewEnabled) "Showing sample interactive distribution" else "Turn on to preview D3/Recharts pie & bar charts",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isSamplePreviewEnabled,
                            onCheckedChange = { isSamplePreviewEnabled = it }
                        )
                    }
                }
            }
        }

        // Summary Metric Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Total Spend Metric Card
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.TrendingUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Total Spend",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$currency${String.format(Locale.getDefault(), "%,.0f", displayTotalSpend)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Total Entries / Average Metric Card
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Entries",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$totalCount items",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Top Category Callout (if expenses exist or preview mode)
        if (topCategory != null) {
            item {
                val catObj = DefaultCategories.findByName(topCategory.categoryName)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = catObj.color.copy(alpha = 0.1f)
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, catObj.color.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(catObj.color),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = catObj.icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Highest Spending Category",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${topCategory.categoryName} (${String.format(Locale.getDefault(), "%.0f", topCategory.percentage * 100)}% of total)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$currency${String.format(Locale.getDefault(), "%,.0f", topCategory.amount)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = catObj.color,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Main Visual Analytics Card: Pie & Bar Charts
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("visual_analytics_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    // Header with Chart Type Switcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = "Expense Distribution",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "By category (${selectedTimeRange.label.lowercase(Locale.getDefault())})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Segmented View Toggle
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selectedChartMode == ChartDisplayMode.PIE) MaterialTheme.colorScheme.primary else Color.Transparent,
                                modifier = Modifier
                                    .clickable { selectedChartMode = ChartDisplayMode.PIE }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Pie",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedChartMode == ChartDisplayMode.PIE) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selectedChartMode == ChartDisplayMode.BAR) MaterialTheme.colorScheme.primary else Color.Transparent,
                                modifier = Modifier
                                    .clickable { selectedChartMode = ChartDisplayMode.BAR }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Bar",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedChartMode == ChartDisplayMode.BAR) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selectedChartMode == ChartDisplayMode.BOTH) MaterialTheme.colorScheme.primary else Color.Transparent,
                                modifier = Modifier
                                    .clickable { selectedChartMode = ChartDisplayMode.BOTH }
                                    .padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Both",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedChartMode == ChartDisplayMode.BOTH) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (displayCategoryBreakdown.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "No expenses recorded in this period",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Toggle 'Preview Sample Visuals' above or log an expense",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        // Pie / Donut Chart View
                        if (selectedChartMode == ChartDisplayMode.PIE || selectedChartMode == ChartDisplayMode.BOTH) {
                            // Sub-toggle between Donut and Solid Pie
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isSolidPieMode) "Pie Distribution" else "Donut Distribution",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .padding(2.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (!isSolidPieMode) MaterialTheme.colorScheme.surface else Color.Transparent,
                                        modifier = Modifier
                                            .clickable { isSolidPieMode = false }
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "Donut",
                                            fontSize = 10.sp,
                                            fontWeight = if (!isSolidPieMode) FontWeight.Bold else FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isSolidPieMode) MaterialTheme.colorScheme.surface else Color.Transparent,
                                        modifier = Modifier
                                            .clickable { isSolidPieMode = true }
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "Solid Pie",
                                            fontSize = 10.sp,
                                            fontWeight = if (isSolidPieMode) FontWeight.Bold else FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            DonutChart(
                                categorySpends = displayCategoryBreakdown,
                                totalAmount = displayTotalSpend,
                                currencySymbol = currency,
                                isPieMode = isSolidPieMode
                            )
                        }

                        // Divider if both are shown
                        if (selectedChartMode == ChartDisplayMode.BOTH) {
                            Spacer(modifier = Modifier.height(20.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                        }

                        // Bar Chart View
                        if (selectedChartMode == ChartDisplayMode.BAR || selectedChartMode == ChartDisplayMode.BOTH) {
                            Text(
                                text = "Comparative Category Bars",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            CategoryBarChart(
                                categorySpends = displayCategoryBreakdown,
                                currencySymbol = currency
                            )
                        }
                    }
                }
            }
        }

        // Detailed Category Table
        if (displayCategoryBreakdown.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Category Breakdown Breakdown",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        displayCategoryBreakdown.forEach { item ->
                            val cat = DefaultCategories.findByName(item.categoryName)
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(cat.color.copy(alpha = 0.15f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = cat.icon,
                                                contentDescription = null,
                                                tint = cat.color,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = item.categoryName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "(${item.count})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Text(
                                        text = "$currency${String.format(Locale.getDefault(), "%,.2f", item.amount)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { item.percentage.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = cat.color,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Cash vs Digital Channel Split Meter
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Spending Channels",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Cash vs UPI/Card payments",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    val cashAmount = filteredExpenses.filter { it.isCash }.sumOf { it.amount }
                    val digitalAmount = filteredExpenses.filter { !it.isCash }.sumOf { it.amount }
                    val total = cashAmount + digitalAmount
                    val cashPct = if (total > 0) (cashAmount / total * 100).toFloat() else 0f
                    val digitalPct = if (total > 0) (digitalAmount / total * 100).toFloat() else 0f

                    SpendSplitMeter(
                        cashAmount = if (allExpenses.isEmpty() && isSamplePreviewEnabled) 4200.0 else cashAmount,
                        digitalAmount = if (allExpenses.isEmpty() && isSamplePreviewEnabled) 15800.0 else digitalAmount,
                        percentages = if (allExpenses.isEmpty() && isSamplePreviewEnabled) Pair(21f, 79f) else Pair(cashPct, digitalPct),
                        currencySymbol = currency
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(60.dp))
        }
    }

    if (showExportReportDialog) {
        ExportReportDialog(
            allExpenses = allExpenses,
            currencySymbol = currency,
            userName = userName,
            monthlyBudget = overallBudget,
            userBio = userBio,
            onDismiss = { showExportReportDialog = false }
        )
    }
}

@Composable
private fun AnalyticsHealthPillarRow(
    title: String,
    subtitle: String,
    score: Int,
    color: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "$score%",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = color,
            trackColor = color.copy(alpha = 0.2f),
        )
    }
}
