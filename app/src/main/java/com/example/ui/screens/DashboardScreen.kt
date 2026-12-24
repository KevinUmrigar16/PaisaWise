package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Money
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material.icons.filled.Widgets
import com.example.model.PaymentMethod
import com.example.ui.components.widgets.QuickLoggerBarCard
import com.example.ui.components.widgets.SafeSpendRadialGaugeCard
import com.example.ui.components.widgets.WidgetStudioSheet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ExpenseEntity
import com.example.ui.components.AdjustCashInHandDialog
import com.example.ui.components.AnimatedAmountText
import com.example.ui.components.AtmWithdrawalPromptDialog
import com.example.ui.components.AutoDetectedRecurringBanner
import com.example.ui.components.CashInHandWalletCard
import com.example.ui.components.motionPressScale
import com.example.ui.components.motionStaggerReveal
import com.example.ui.components.DonutChart
import com.example.ui.components.FintechHeroCard
import com.example.ui.components.PendingPaymentBanner
import com.example.ui.components.SafeToSpendBreakdownSheet
import com.example.ui.components.SafeToSpendHeroCard
import com.example.ui.components.SpendSplitMeter
import com.example.ui.components.TransactionCard
import com.example.ui.components.UserProfileSectionSheet
import com.example.ui.components.WeeklyBarChart
import com.example.ui.theme.neoMeshBackground
import com.example.ui.theme.AmberCash
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald700
import com.example.ui.theme.currentRolePalette
import com.example.ui.theme.PurpleCard
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.TealAccent
import com.example.viewmodel.ExpenseViewModel
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    viewModel: ExpenseViewModel,
    onNavigateToTransactions: () -> Unit,
    onNavigateToBudgets: () -> Unit,
    onNavigateToSubscriptions: () -> Unit = {},
    onNavigateToSplits: () -> Unit = {},
    onOpenQuickCash: () -> Unit,
    onOpenAddExpense: () -> Unit,
    onOpenCalculator: () -> Unit = {},
    onEditExpense: (ExpenseEntity) -> Unit,
    onNavigateToAboutUs: () -> Unit = {},
    onSplitExpense: (ExpenseEntity) -> Unit = {},
    onNavigateToInsights: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currency by viewModel.currencySymbol.collectAsStateWithLifecycle()
    val healthScore by viewModel.spendingHealthScore.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val userEmail by viewModel.userEmail.collectAsStateWithLifecycle()
    val userPhone by viewModel.userPhone.collectAsStateWithLifecycle()
    val userBio by viewModel.userBio.collectAsStateWithLifecycle()
    val userPersona by viewModel.userPersona.collectAsStateWithLifecycle()
    val appRole by viewModel.appRole.collectAsStateWithLifecycle()
    val roleBudgetSnapshot by viewModel.roleBudgetSnapshot.collectAsStateWithLifecycle()
    val cycleRolloverMessage by viewModel.cycleRolloverMessage.collectAsStateWithLifecycle()
    val monthlyIncome by viewModel.monthlyIncome.collectAsStateWithLifecycle()
    val savingsTargetPercent by viewModel.savingsTargetPercent.collectAsStateWithLifecycle()
    val primaryPaymentMethod by viewModel.primaryPaymentMethod.collectAsStateWithLifecycle()
    val defaultCategory by viewModel.defaultCategory.collectAsStateWithLifecycle()
    val monthlySpend by viewModel.monthlyTotalSpend.collectAsStateWithLifecycle()
    val todaySpend by viewModel.todaySpend.collectAsStateWithLifecycle()
    val weekSpend by viewModel.weekSpend.collectAsStateWithLifecycle()
    val overallBudget by viewModel.overallBudget.collectAsStateWithLifecycle()
    val splitData by viewModel.cashAndDigitalSplit.collectAsStateWithLifecycle()
    val categoryBreakdown by viewModel.categoryBreakdown.collectAsStateWithLifecycle()
    val weeklyTrend by viewModel.weeklyTrend.collectAsStateWithLifecycle()
    val pendingExpenses by viewModel.pendingExpenses.collectAsStateWithLifecycle()
    val inAppPayment by viewModel.inAppDetectedPayment.collectAsStateWithLifecycle()
    val hasLoggedCashToday by viewModel.hasLoggedCashToday.collectAsStateWithLifecycle()
    val allExpenses by viewModel.allExpenses.collectAsStateWithLifecycle()

    // v2.0 StateFlows
    val safeToSpendCalc by viewModel.safeToSpendCalculation.collectAsStateWithLifecycle()
    val cashInHandBalance by viewModel.cashInHandBalance.collectAsStateWithLifecycle()
    val rawCashInHandBalance by viewModel.rawCashInHandBalance.collectAsStateWithLifecycle()
    val cashWalletCapacity by viewModel.cashWalletCapacity.collectAsStateWithLifecycle()
    val atmWithdrawalPrompt by viewModel.atmWithdrawalPrompt.collectAsStateWithLifecycle()
    val detectedCandidates by viewModel.detectedRecurringCandidates.collectAsStateWithLifecycle()

    var isBalanceMasked by remember { mutableStateOf(false) }
    var showUserProfileSheet by remember { mutableStateOf(false) }
    var showSafeToSpendBreakdown by remember { mutableStateOf(false) }
    var showAdjustCashDialog by remember { mutableStateOf(false) }
    var showWidgetStudioSheet by remember { mutableStateOf(false) }
    var dismissedRecurringTitles by remember { mutableStateOf(setOf<String>()) }

    val (cashAmount, digitalAmount, splitPercentages) = splitData

    // Dynamic greeting based on time of day
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 4..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val userInitial = remember(userName) {
        if (userName.isNotBlank() && userName != "User") {
            userName.trim().take(1).uppercase()
        } else {
            "P"
        }
    }

    val visibleCandidates = remember(detectedCandidates, dismissedRecurringTitles) {
        detectedCandidates.filter { it.merchantTitle !in dismissedRecurringTitles }
    }
    val recentList = remember(allExpenses) { allExpenses.take(5) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .neoMeshBackground()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Fintech Profile & Branding Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showUserProfileSheet = true }
                        .padding(vertical = 4.dp, horizontal = 4.dp)
                        .testTag("dashboard_user_profile_header"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Profile Avatar with Neon Gradient Border & Click Indicator
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(currentRolePalette().accentLight, MaterialTheme.colorScheme.tertiary)
                                )
                            )
                            .padding(2.dp)
                            .testTag("user_avatar_logo_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = userInitial,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (userName.isNotBlank() && userName != "User") "$greeting, $userName 👋" else "PaisaWise",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(roleAccentColor(appRole))
                            )
                            Text(
                                text = "${appRole.shortBadge} Mode",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = roleAccentColor(appRole),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Header Action Pills
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Widgets Studio quick action
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .size(36.dp)
                            .clickable { showWidgetStudioSheet = true }
                            .testTag("dashboard_widgets_studio_btn")
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Widgets,
                                contentDescription = "Widgets Studio",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Calculator quick action
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .size(36.dp)
                            .clickable { onOpenCalculator() }
                            .testTag("dashboard_calculator_btn")
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Calculate,
                                contentDescription = "Calculator",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // About Us / App Info quick action
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .size(36.dp)
                            .clickable { onNavigateToAboutUs() }
                            .testTag("dashboard_about_us_header_btn")
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "About PaisaWise",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Active In-App or Pending Review Payment Banner
        // Cycle Rollover Info Banner (Employee month transition)
        if (!cycleRolloverMessage.isNullOrBlank()) {
            item(key = "cycle_rollover_banner") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = cycleRolloverMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = { viewModel.dismissCycleRolloverMessage() },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Text("OK", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        val activePending = inAppPayment ?: pendingExpenses.firstOrNull()
        if (activePending != null) {
            item {
                PendingPaymentBanner(
                    expense = activePending,
                    currencySymbol = currency,
                    appRole = appRole,
                    onTagCategory = { cat ->
                        viewModel.tagPendingExpense(activePending.id, cat)
                    },
                    onApproveRoleCredit = { catName, extraTag ->
                        viewModel.approvePendingCreditForRole(
                            expenseId = activePending.id,
                            categoryName = catName,
                            extraTag = extraTag
                        )
                    },
                    onDismiss = {
                        viewModel.dismissPendingExpense(activePending.id)
                    }
                )
            }
        }

        // Classic Safe-to-Spend Today Progress Bar Card
        item {
            SafeToSpendHeroCard(
                calculation = safeToSpendCalc,
                currencySymbol = currency,
                onInspectBreakdown = { showSafeToSpendBreakdown = true },
                modifier = Modifier.motionStaggerReveal(index = 0)
            )
        }

        // Modular 1-Tap Quick Logger Bar Card
        item {
            Box(modifier = Modifier.motionStaggerReveal(index = 1)) {
                QuickLoggerBarCard(
                    currencySymbol = currency,
                    onQuickLogPreset = { amount, note, category ->
                        viewModel.addExpense(
                            title = note,
                            amount = amount,
                            category = category,
                            paymentMethod = PaymentMethod.CASH,
                            isCash = true
                        )
                    },
                    onOpenCashSheet = onOpenQuickCash,
                    onOpenAddExpense = onOpenAddExpense,
                    onOpenCalculator = onOpenCalculator
                )
            }
        }

        // Auto-Detected Recurring Candidate Prompt (Hidden in Student mode — no Bills/Subscriptions!)
        if (appRole.capabilities.showBillsTab && visibleCandidates.isNotEmpty()) {
            val candidate = visibleCandidates.first()
            item(key = "recurring_candidate_${candidate.merchantTitle}", contentType = "banner") {
                AutoDetectedRecurringBanner(
                    candidate = candidate,
                    currencySymbol = currency,
                    onAddSubscription = { cand ->
                        viewModel.addSubscription(
                            merchantTitle = cand.merchantTitle,
                            amount = cand.amount,
                            category = cand.category,
                            billingCycle = cand.billingCycle,
                            nextDueDate = cand.predictedNextDueDate
                        )
                        dismissedRecurringTitles = dismissedRecurringTitles + cand.merchantTitle
                    },
                    onDismiss = { cand ->
                        dismissedRecurringTitles = dismissedRecurringTitles + cand.merchantTitle
                    }
                )
            }
        }

        // Hero Monthly Budget & Spend Fintech Card (Role-Aware)
        item {
            FintechHeroCard(
                monthlySpend = monthlySpend,
                overallBudget = overallBudget,
                currencySymbol = currency,
                isMasked = isBalanceMasked,
                onToggleMask = { isBalanceMasked = !isBalanceMasked },
                onNavigateToBudgets = onNavigateToBudgets,
                roleSnapshot = roleBudgetSnapshot,
                modifier = Modifier.motionStaggerReveal(index = 2)
            )
        }

        // Modern 4-Tile Quick Action Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .motionStaggerReveal(index = 3),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Quick Cash Button
                Surface(
                    onClick = onOpenQuickCash,
                    shape = RoundedCornerShape(16.dp),
                    color = AmberCash.copy(alpha = 0.15f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, AmberCash.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp)
                        .motionPressScale(0.94f)
                        .testTag("quick_cash_fab")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(AmberCash.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Money,
                                contentDescription = null,
                                tint = AmberCash,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "Cash",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AmberCash,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Add Expense Button
                Surface(
                    onClick = onOpenAddExpense,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp)
                        .motionPressScale(0.94f)
                        .testTag("add_expense_fab")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "Add",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Calculator Button
                Surface(
                    onClick = onOpenCalculator,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp)
                        .motionPressScale(0.94f)
                        .testTag("action_bar_calculator_btn")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Calculate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "Calculator",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Budgets Shortcut Button
                Surface(
                    onClick = onNavigateToBudgets,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp)
                        .motionPressScale(0.94f)
                        .testTag("action_bar_budgets_btn")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CreditCard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "Limits",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Role-Aware 4th Shortcut Button: Bills (Employee/Business) vs Splits (Student)
                val showBillsTile = appRole.capabilities.showBillsQuickTile
                Surface(
                    onClick = if (showBillsTile) onNavigateToSubscriptions else onNavigateToSplits,
                    shape = RoundedCornerShape(16.dp),
                    color = PurpleCard.copy(alpha = 0.14f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PurpleCard.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp)
                        .testTag(if (showBillsTile) "action_bar_subscriptions_btn" else "action_bar_splits_btn")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(PurpleCard.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (showBillsTile) Icons.Default.Repeat else Icons.Default.Group,
                                contentDescription = if (showBillsTile) "Bills" else "Splits",
                                tint = PurpleCard,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = if (showBillsTile) "Bills" else "Splits",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PurpleCard,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Mini KPI Stats (Today & This Week) with animated smooth counters
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Today Spend Card
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Today's Spend",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TrendingDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        AnimatedAmountText(
                            amount = todaySpend,
                            currencySymbol = currency,
                            isMasked = isBalanceMasked,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            showDecimals = false
                        )
                    }
                }

                // This Week Spend Card
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Past 7 Days",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(AmberCash.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TrendingUp,
                                    contentDescription = null,
                                    tint = AmberCash,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        AnimatedAmountText(
                            amount = weekSpend,
                            currencySymbol = currency,
                            isMasked = isBalanceMasked,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            showDecimals = false
                        )
                    }
                }
            }
        }

        // Cash Reminder Smart Nudge (When user hasn't logged cash today)
        if (!hasLoggedCashToday) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cash_reminder_nudge_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = AmberCash.copy(alpha = 0.12f)
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, AmberCash.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(AmberCash.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Money,
                                contentDescription = null,
                                tint = AmberCash,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Did you spend cash today?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Paid for chai, auto, or groceries? Keep your records accurate.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = onOpenQuickCash,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AmberCash),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(text = "Log Cash", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.surface)
                        }
                    }
                }
            }
        }

        // Cash vs Digital Split Meter
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Spending Channels",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Physical cash vs digital UPI & cards",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    SpendSplitMeter(
                        cashAmount = cashAmount,
                        digitalAmount = digitalAmount,
                        percentages = splitPercentages,
                        currencySymbol = currency
                    )
                }
            }
        }

        // Cash in Hand Physical Wallet Card (PRD v2.0 Section 6.5)
        item {
            CashInHandWalletCard(
                cashBalance = cashInHandBalance,
                currencySymbol = currency,
                onOpenAdjustDialog = { showAdjustCashDialog = true },
                onLogCashExpense = onOpenQuickCash,
                walletCapacity = cashWalletCapacity,
                rawCashBalance = rawCashInHandBalance,
                modifier = Modifier.motionStaggerReveal(index = 4)
            )
        }

        // Weekly Trend Bar Chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Daily Spending Trend",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Last 7 days expense breakdown",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    WeeklyBarChart(
                        days = weeklyTrend,
                        currencySymbol = currency
                    )
                }
            }
        }

        // Monthly Category Breakdown Donut Chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Category Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Where your money went this month",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    DonutChart(
                        categorySpends = categoryBreakdown,
                        totalAmount = monthlySpend,
                        currencySymbol = currency
                    )
                }
            }
        }

        // Recent Transactions Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Transactions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "See All (${allExpenses.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onNavigateToTransactions() }
                )
            }
        }

        // Recent 5 Transactions
        if (recentList.isEmpty()) {
            item(key = "empty_recent_transactions", contentType = "empty_state") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No Transactions Logged Yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Your live expenses from payment apps and manual cash logs will show up here.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onOpenAddExpense,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Log First Expense", fontWeight = FontWeight.ExtraBold)
                            }
                            OutlinedButton(
                                onClick = onOpenQuickCash,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Log Cash", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        } else {
            items(
                items = recentList,
                key = { it.id },
                contentType = { "transaction" }
            ) { expense ->
                TransactionCard(
                    expense = expense,
                    currencySymbol = currency,
                    onEdit = onEditExpense,
                    onDelete = { viewModel.deleteExpense(it) },
                    onTagClicked = { onEditExpense(it) },
                    onSplit = onSplitExpense
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(60.dp))
        }
    }

    if (showUserProfileSheet) {
        UserProfileSectionSheet(
            userName = userName,
            userEmail = userEmail,
            userPhone = userPhone,
            userBio = userBio,
            userPersona = userPersona,
            monthlyIncome = monthlyIncome,
            savingsTargetPercent = savingsTargetPercent,
            primaryPaymentMethod = primaryPaymentMethod,
            defaultCategory = defaultCategory,
            currencySymbol = currency,
            totalExpensesCount = allExpenses.size,
            monthlySpend = roleBudgetSnapshot.effectiveMonthlySpend,
            onSaveProfile = { name, email, phone, persona, income, savingsPercent, paymentMethod, category, bio ->
                viewModel.updateUserProfile(
                    name = name,
                    email = email,
                    phone = phone,
                    persona = persona,
                    monthlyIncome = income,
                    savingsTargetPercent = savingsPercent,
                    primaryPaymentMethod = paymentMethod,
                    defaultCategory = category,
                    bio = bio
                )
            },
            onDismiss = { showUserProfileSheet = false }
        )
    }

    // Safe-to-Spend Math Breakdown Bottom Sheet (PRD v2.0 Section 6.2)
    if (showSafeToSpendBreakdown) {
        SafeToSpendBreakdownSheet(
            calculation = safeToSpendCalc,
            currencySymbol = currency,
            showRecurringBills = appRole.capabilities.showBillsTab,
            onDismiss = { showSafeToSpendBreakdown = false }
        )
    }

    // Adjust Cash in Hand Physical Balance Dialog (PRD v2.0 Section 6.5)
    if (showAdjustCashDialog) {
        AdjustCashInHandDialog(
            currentBalance = cashInHandBalance,
            currencySymbol = currency,
            onSetBalance = { newBal ->
                viewModel.setCashInHandBalance(newBal)
                showAdjustCashDialog = false
            },
            onDismiss = { showAdjustCashDialog = false }
        )
    }

    // Interactive ATM Withdrawal Detected Prompt (PRD v2.0 Section 6.5)
    atmWithdrawalPrompt?.let { withdrawalAmt ->
        AtmWithdrawalPromptDialog(
            withdrawalAmount = withdrawalAmt,
            currencySymbol = currency,
            onConfirm = { amount ->
                viewModel.confirmAtmWithdrawal(amount)
            },
            onDismiss = {
                viewModel.dismissAtmWithdrawal()
            }
        )
    }

    // Obsidian Dark Glass Widget Studio Sheet
    if (showWidgetStudioSheet) {
        WidgetStudioSheet(
            onDismiss = { showWidgetStudioSheet = false }
        )
    }
}
