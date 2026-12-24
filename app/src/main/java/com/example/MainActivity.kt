package com.example

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.BiometricLockScreen
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import android.content.res.Configuration
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ExpenseEntity
import com.example.data.local.UserSettingsManager
import com.example.ui.components.AddExpenseDialog
import com.example.ui.components.AutoTagRulesDialog
import com.example.ui.components.BuiltInCalculatorDialog
import com.example.ui.components.CreateSplitBillDialog
import com.example.ui.components.FloatingBottomDock
import com.example.ui.components.LandscapeNavRail
import com.example.ui.components.MoreHubModalSheet
import com.example.ui.components.QuickActionLauncherSheet
import com.example.ui.components.QuickCashBottomSheet
import com.example.ui.components.SimulatePaymentDialog
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.filled.Repeat
import com.example.ui.screens.AboutUsScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplitsScreen
import com.example.ui.screens.SubscriptionsHubScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.Emerald500
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.ExpenseViewModel
import com.example.viewmodel.ExpenseViewModelFactory

enum class AppTab(val title: String, val icon: ImageVector, val tag: String) {
    DASHBOARD("Home", Icons.Default.Home, "tab_dashboard"),
    TRANSACTIONS("Records", Icons.AutoMirrored.Filled.List, "tab_transactions"),
    BUDGETS("Budgets", Icons.Default.AccountBalanceWallet, "tab_budgets"),
    SUBSCRIPTIONS("Bills", Icons.Default.Repeat, "tab_subscriptions"),
    SPLITS("Splits", Icons.Default.Group, "tab_splits"),
    REPORTS("Reports", Icons.Default.Description, "tab_reports"),
    ANALYTICS("Insights", Icons.Default.BarChart, "tab_analytics"),
    SETTINGS("Settings", Icons.Default.Settings, "tab_settings"),
    ABOUT("About Us", Icons.Default.Info, "tab_about")
}

class MainActivity : FragmentActivity() {

    private val viewModel: ExpenseViewModel by viewModels {
        val app = application as PaisaWiseApplication
        ExpenseViewModelFactory(app, app.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val activeRole by viewModel.appRole.collectAsStateWithLifecycle()
            val isSystemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                UserSettingsManager.THEME_LIGHT -> false
                UserSettingsManager.THEME_DARK -> true
                else -> isSystemDark
            }
            MyApplicationTheme(darkTheme = isDark, appRole = activeRole) {
                MainContent(
                    viewModel = viewModel,
                    initialIntent = intent
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Only lock when app is actually sent to background or screen is turned off.
        // Prevent relocking when tilting/rotating the device between portrait and landscape.
        if (!isChangingConfigurations) {
            viewModel.lockApp()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == "com.example.ACTION_QUICK_CASH") {
            // Handled in Compose state
        }
    }
}

@Composable
fun MainContent(
    viewModel: ExpenseViewModel,
    initialIntent: Intent?
) {
    val context = LocalContext.current

    val isBiometricLockEnabled by viewModel.isBiometricLockEnabled.collectAsStateWithLifecycle()
    val isAppLocked by viewModel.isAppLocked.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val appRole by viewModel.appRole.collectAsStateWithLifecycle()
    val hasCompletedRoleOnboarding by viewModel.hasCompletedRoleOnboarding.collectAsStateWithLifecycle()
    val currencySymbol by viewModel.currencySymbol.collectAsStateWithLifecycle()
    val allExpenses by viewModel.allExpenses.collectAsStateWithLifecycle()
    val roleBudgetSnapshot by viewModel.roleBudgetSnapshot.collectAsStateWithLifecycle()
    val userUpiId by viewModel.userUpiId.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.checkAndAdvanceBudgetCycle()
    }

    if (isBiometricLockEnabled && isAppLocked) {
        BiometricLockScreen(
            userName = userName,
            onUnlockSuccess = {
                viewModel.unlockApp()
            }
        )
        return
    }

    if (!hasCompletedRoleOnboarding) {
        com.example.ui.screens.RoleOnboardingScreen(
            currencySymbol = currencySymbol,
            initialRole = appRole,
            onComplete = { chosenRole, baselineBudget ->
                viewModel.completeRoleOnboarding(chosenRole, baselineBudget)
            }
        )
        return
    }

    // Request notification permission for Android 13+
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasPermission) {
                try {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } catch (e: Exception) {
                    android.util.Log.e("MainActivity", "Notification permission request error: ${e.message}")
                }
            }
        }
    }

    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    val visibleTabs = remember(appRole) {
        if (appRole.capabilities.showBillsTab) {
            AppTab.entries.toList()
        } else {
            AppTab.entries.filter { it != AppTab.SUBSCRIPTIONS }
        }
    }
    val pagerState = androidx.compose.foundation.pager.rememberPagerState(
        initialPage = 0,
        pageCount = { visibleTabs.size }
    )
    val safePageIndex = pagerState.currentPage.coerceIn(0, visibleTabs.lastIndex)
    val currentTab = visibleTabs[safePageIndex]

    val navigateToTab: (AppTab) -> Unit = remember(visibleTabs, appRole, coroutineScope, pagerState) {
        { targetTab ->
            val resolvedTab = if (!appRole.capabilities.showBillsTab && targetTab == AppTab.SUBSCRIPTIONS) {
                AppTab.SPLITS
            } else {
                targetTab
            }
            val targetIndex = visibleTabs.indexOf(resolvedTab)
            if (targetIndex != -1 && targetIndex != pagerState.currentPage) {
                val isAdjacent = kotlin.math.abs(targetIndex - pagerState.currentPage) == 1
                coroutineScope.launch {
                    if (isAdjacent) {
                        pagerState.animateScrollToPage(
                            page = targetIndex,
                            animationSpec = androidx.compose.animation.core.tween(durationMillis = 220)
                        )
                    } else {
                        pagerState.scrollToPage(targetIndex)
                    }
                }
            }
        }
    }

    // Clamp pager index immediately when role changes remove a tab (never flash hidden Bills screen)
    LaunchedEffect(visibleTabs) {
        if (pagerState.currentPage > visibleTabs.lastIndex) {
            pagerState.scrollToPage(visibleTabs.lastIndex)
        }
    }

    var showQuickCashSheet by remember { mutableStateOf(false) }
    var showAddExpenseDialog by remember { mutableStateOf(false) }
    var showSimulateDialog by remember { mutableStateOf(false) }
    var showCalculatorDialog by remember { mutableStateOf(false) }
    var showAutoTagRulesDialog by remember { mutableStateOf(false) }
    var showMoreHubSheet by remember { mutableStateOf(false) }
    var showQuickActionSheet by remember { mutableStateOf(false) }
    var expenseToEdit by remember { mutableStateOf<ExpenseEntity?>(null) }
    var expenseToSplit by remember { mutableStateOf<ExpenseEntity?>(null) }

    // Handle deep links from notifications & widgets
    LaunchedEffect(initialIntent) {
        when (initialIntent?.action) {
            "com.example.ACTION_QUICK_CASH" -> showQuickCashSheet = true
            "com.example.ACTION_ADD_EXPENSE" -> {
                expenseToEdit = null
                showAddExpenseDialog = true
            }
            "com.example.ACTION_OPEN_CALCULATOR" -> showCalculatorDialog = true
            "com.example.ACTION_TAG_EXPENSE" -> {
                val expenseId = initialIntent.getLongExtra("EXTRA_EXPENSE_ID", -1L)
                if (expenseId != -1L) {
                    navigateToTab(AppTab.DASHBOARD)
                }
            }
        }
    }

    // Register broadcast receiver for in-app detection alerts
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == "com.example.ACTION_PAYMENT_DETECTED") {
                    val expenseId = intent.getLongExtra("EXTRA_EXPENSE_ID", -1L)
                    val amount = intent.getDoubleExtra("EXTRA_AMOUNT", 0.0)
                    val merchant = intent.getStringExtra("EXTRA_MERCHANT") ?: "Payment"
                    val appName = intent.getStringExtra("EXTRA_APP_NAME") ?: "Bank / UPI"
                    val isDebit = intent.getBooleanExtra("EXTRA_IS_DEBIT", true)
                    val type = intent.getStringExtra("EXTRA_TYPE") ?: if (isDebit) "EXPENSE" else "INCOME"

                    val dummy = ExpenseEntity(
                        id = expenseId,
                        title = merchant,
                        amount = amount,
                        type = type,
                        category = if (isDebit) "Food & Dining" else "Income & Salary",
                        paymentMethod = "BANK_UPI",
                        status = "PENDING_REVIEW"
                    )
                    viewModel.setInAppDetectedPayment(dummy)
                }
            }
        }
        val filter = IntentFilter("com.example.ACTION_PAYMENT_DETECTED")
        try {
            androidx.core.content.ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
            )
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Receiver registration failed: ${e.message}")
        }

        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {}
        }
    }

    // Intercept back button to return to Home dashboard when on any sub-tab
    BackHandler(enabled = currentTab != AppTab.DASHBOARD) {
        navigateToTab(AppTab.DASHBOARD)
    }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val pagerContent: @Composable (PaddingValues) -> Unit = { paddingValues ->
        androidx.compose.foundation.pager.HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            beyondViewportPageCount = 0,
            key = { index -> visibleTabs.getOrNull(index)?.name ?: index }
        ) { page ->
            val tab = visibleTabs.getOrNull(page) ?: AppTab.DASHBOARD
            when (tab) {
                AppTab.DASHBOARD -> DashboardScreen(
                    viewModel = viewModel,
                    onNavigateToTransactions = { navigateToTab(AppTab.TRANSACTIONS) },
                    onNavigateToBudgets = { navigateToTab(AppTab.BUDGETS) },
                    onNavigateToSubscriptions = {
                        val target = if (appRole.capabilities.showBillsTab) AppTab.SUBSCRIPTIONS else AppTab.SPLITS
                        navigateToTab(target)
                    },
                    onNavigateToSplits = { navigateToTab(AppTab.SPLITS) },
                    onOpenQuickCash = { showQuickCashSheet = true },
                    onOpenAddExpense = {
                        expenseToEdit = null
                        showAddExpenseDialog = true
                    },
                    onOpenCalculator = { showCalculatorDialog = true },
                    onEditExpense = { expense ->
                        expenseToEdit = expense
                        showAddExpenseDialog = true
                    },
                    onNavigateToAboutUs = { navigateToTab(AppTab.ABOUT) },
                    onSplitExpense = { expense ->
                        expenseToSplit = expense
                    },
                    onNavigateToInsights = { navigateToTab(AppTab.ANALYTICS) }
                )
                AppTab.TRANSACTIONS -> TransactionsScreen(
                    viewModel = viewModel,
                    onOpenAddExpense = {
                        expenseToEdit = null
                        showAddExpenseDialog = true
                    },
                    onOpenQuickCash = { showQuickCashSheet = true },
                    onOpenCalculator = { showCalculatorDialog = true },
                    onEditExpense = { expense ->
                        expenseToEdit = expense
                        showAddExpenseDialog = true
                    },
                    onSplitExpense = { expense ->
                        expenseToSplit = expense
                    }
                )
                AppTab.BUDGETS -> BudgetsScreen(
                    viewModel = viewModel
                )
                AppTab.SUBSCRIPTIONS -> SubscriptionsHubScreen(
                    viewModel = viewModel
                )
                AppTab.SPLITS -> SplitsScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navigateToTab(AppTab.DASHBOARD) }
                )
                AppTab.REPORTS -> ReportsScreen(
                    viewModel = viewModel,
                    onNavigateBack = { navigateToTab(AppTab.DASHBOARD) }
                )
                AppTab.ANALYTICS -> AnalyticsScreen(viewModel = viewModel)
                AppTab.SETTINGS -> SettingsScreen(
                    viewModel = viewModel,
                    onOpenSimulateDialog = { showSimulateDialog = true },
                    onOpenAutoTagRules = { showAutoTagRulesDialog = true },
                    onOpenReports = { navigateToTab(AppTab.REPORTS) },
                    onOpenAboutUs = { navigateToTab(AppTab.ABOUT) }
                )
                AppTab.ABOUT -> AboutUsScreen(
                    onNavigateToExport = { navigateToTab(AppTab.REPORTS) }
                )
            }
        }
    }

    if (isLandscape) {
        Row(modifier = Modifier.fillMaxSize()) {
            LandscapeNavRail(
                currentTab = currentTab,
                appRole = appRole,
                onSelectTab = navigateToTab,
                onQuickActionClick = {
                    showQuickActionSheet = true
                },
                onMoreClick = {
                    showMoreHubSheet = true
                }
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                pagerContent(PaddingValues(0.dp))
            }
        }
    } else {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                FloatingBottomDock(
                    currentTab = currentTab,
                    appRole = appRole,
                    onSelectTab = navigateToTab,
                    onQuickActionClick = {
                        showQuickActionSheet = true
                    },
                    onMoreClick = {
                        showMoreHubSheet = true
                    }
                )
            }
        ) { innerPadding ->
            pagerContent(innerPadding)
        }
    }

    // Quick Cash Bottom Sheet
    if (showQuickCashSheet) {
        QuickCashBottomSheet(
            currencySymbol = viewModel.currencySymbol.value,
            onDismiss = { showQuickCashSheet = false },
            onSaveCashExpense = { title, amount, category, note ->
                viewModel.addExpense(
                    title = title,
                    amount = amount,
                    category = category,
                    paymentMethod = com.example.model.PaymentMethod.CASH,
                    isCash = true,
                    note = note
                )
            }
        )
    }

    // Add or Edit Expense Dialog (Role-Aware)
    if (showAddExpenseDialog) {
        val linkableExpenses = remember(allExpenses) {
            allExpenses.filter { it.type.equals("EXPENSE", ignoreCase = true) }.take(20)
        }
        AddExpenseDialog(
            currencySymbol = currencySymbol,
            expenseToEdit = expenseToEdit,
            appRole = appRole,
            linkableExpenses = linkableExpenses,
            linkedRecoveredByExpenseId = roleBudgetSnapshot.linkedRecoveredByExpenseId,
            onDismiss = {
                showAddExpenseDialog = false
                expenseToEdit = null
            },
            onSave = { title, amount, category, paymentMethod, isCash, note, tags ->
                val editing = expenseToEdit
                if (editing != null) {
                    viewModel.updateExpense(
                        editing.copy(
                            title = title,
                            amount = amount,
                            category = category,
                            paymentMethod = paymentMethod.code,
                            isCash = isCash,
                            note = note,
                            tags = tags,
                            status = "TAGGED"
                        )
                    )
                } else {
                    viewModel.addExpense(
                        title = title,
                        amount = amount,
                        category = category,
                        paymentMethod = paymentMethod,
                        isCash = isCash,
                        note = note,
                        tags = tags
                    )
                }
                showAddExpenseDialog = false
                expenseToEdit = null
            },
            onSaveWithRole = { title, amount, category, paymentMethod, isCash, note, tags, isReimbursement, linkedExpenseId, creditScope, typeOverride ->
                val editing = expenseToEdit
                if (editing != null) {
                    viewModel.updateExpense(
                        editing.copy(
                            title = title,
                            amount = amount,
                            category = category,
                            type = typeOverride ?: editing.type,
                            paymentMethod = paymentMethod.code,
                            isCash = isCash,
                            note = note,
                            tags = tags,
                            status = "TAGGED",
                            isReimbursement = isReimbursement,
                            linkedExpenseId = linkedExpenseId,
                            creditScope = creditScope
                        )
                    )
                } else {
                    viewModel.addExpense(
                        title = title,
                        amount = amount,
                        category = category,
                        paymentMethod = paymentMethod,
                        isCash = isCash,
                        note = note,
                        tags = tags,
                        isReimbursement = isReimbursement,
                        linkedExpenseId = linkedExpenseId,
                        creditScope = creditScope,
                        typeOverride = typeOverride
                    )
                }
                showAddExpenseDialog = false
                expenseToEdit = null
            }
        )
    }

    // Smart Auto-Tag Rules Manager Dialog
    if (showAutoTagRulesDialog) {
        AutoTagRulesDialog(
            viewModel = viewModel,
            onDismiss = { showAutoTagRulesDialog = false }
        )
    }

    // Create Split Bill from Expense Dialog
    expenseToSplit?.let { exp ->
        CreateSplitBillDialog(
            initialExpense = exp,
            defaultUpiId = userUpiId,
            onDismiss = { expenseToSplit = null },
            onSave = { title, amount, splitType, payer, upi, note, participants, expenseId ->
                viewModel.createSplitBill(
                    title = title,
                    totalAmount = amount,
                    splitType = splitType,
                    payerName = payer,
                    upiId = upi,
                    note = note,
                    participants = participants,
                    expenseId = expenseId
                )
                expenseToSplit = null
            }
        )
    }

    // Simulate Payment Notification Dialog (Debug builds only)
    if (BuildConfig.DEBUG && showSimulateDialog) {
        SimulatePaymentDialog(
            currencySymbol = viewModel.currencySymbol.value,
            onDismiss = { showSimulateDialog = false },
            onSimulate = { method, amount, merchant, isDebit, customSms ->
                viewModel.simulatePaymentNotification(
                    paymentMethod = method,
                    amount = amount,
                    merchant = merchant,
                    isDebit = isDebit,
                    customSms = customSms
                )
            }
        )
    }

    // Built-In Expense Calculator Dialog (Role-Aware: hides tax/GST for Student)
    if (showCalculatorDialog) {
        BuiltInCalculatorDialog(
            currencySymbol = currencySymbol,
            appRole = appRole,
            onDismiss = { showCalculatorDialog = false },
            onLogAsExpense = { calculatedAmount ->
                expenseToEdit = ExpenseEntity(
                    title = "Calculated Expense",
                    amount = calculatedAmount,
                    category = "Food & Dining",
                    paymentMethod = "GPAY",
                    status = "TAGGED"
                )
                showAddExpenseDialog = true
            },
            onLogAsCash = { calculatedAmount ->
                viewModel.addExpense(
                    title = "Calculated Cash Expense",
                    amount = calculatedAmount,
                    category = "Food & Dining",
                    paymentMethod = com.example.model.PaymentMethod.CASH,
                    isCash = true,
                    note = "Logged via Built-In Calculator"
                )
            }
        )
    }

    // Sleek Quick Action Launcher Sheet (Center Inset Action)
    if (showQuickActionSheet) {
        QuickActionLauncherSheet(
            onDismiss = { showQuickActionSheet = false },
            onAddExpense = {
                expenseToEdit = null
                showAddExpenseDialog = true
            },
            onQuickCash = {
                showQuickCashSheet = true
            },
            onOpenCalculator = {
                showCalculatorDialog = true
            }
        )
    }

    // Expandable "More Hub" Modal Sheet (Role-Aware: hides Bills for Student)
    if (showMoreHubSheet) {
        MoreHubModalSheet(
            currentTab = currentTab,
            appRole = appRole,
            onDismiss = { showMoreHubSheet = false },
            onSelectTab = navigateToTab,
            onOpenQuickCash = { showQuickCashSheet = true },
            onOpenCalculator = { showCalculatorDialog = true },
            onOpenAutoTagRules = { showAutoTagRulesDialog = true }
        )
    }
}
