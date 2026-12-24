package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.PaisaWiseApplication
import com.example.data.local.BudgetEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.LocalDeviceStorageManager
import com.example.data.local.SubscriptionEntity
import com.example.data.local.UserSettingsManager
import com.example.data.repository.ExpenseRepository
import com.example.model.AppRole
import com.example.model.CreditScope
import com.example.model.DefaultCategories
import com.example.model.DetectedPayment
import com.example.model.PaymentMethod
import com.example.model.RoleCapabilities
import com.example.parser.PaymentNotificationParser
import com.example.reminder.CashReminderManager
import com.example.util.RoleBudgetEngine
import com.example.util.RoleBudgetSnapshot
import com.example.service.PaymentNotificationListenerService
import com.example.util.DetectedRecurringCandidate
import com.example.util.RecurringDetectionEngine
import com.example.util.SafeSpendStatus
import com.example.util.SafeToSpendCalculation
import com.example.util.SafeToSpendEngine
import com.example.util.SpendingHealthEngine
import com.example.util.SpendingHealthScore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class CategorySpend(
    val categoryName: String,
    val amount: Double,
    val percentage: Float,
    val count: Int
)

data class DaySpend(
    val dayLabel: String,
    val dateMillis: Long,
    val amount: Double,
    val isToday: Boolean
)

data class MerchantSpend(
    val merchant: String,
    val amount: Double,
    val count: Int
)

data class BudgetFinancialSnapshot(
    val budget: Double,
    val spent: Double,
    val today: Double,
    val income: Double
)

class ExpenseViewModel(
    application: Application,
    private val repository: ExpenseRepository
) : AndroidViewModel(application) {

    // User Profile & Settings
    private val _userName = MutableStateFlow(UserSettingsManager.getUserName(application))
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _userEmail = MutableStateFlow(UserSettingsManager.getUserEmail(application))
    val userEmail: StateFlow<String> = _userEmail.asStateFlow()

    private val _userPhone = MutableStateFlow(UserSettingsManager.getUserPhone(application))
    val userPhone: StateFlow<String> = _userPhone.asStateFlow()

    private val _userBio = MutableStateFlow(UserSettingsManager.getUserBio(application))
    val userBio: StateFlow<String> = _userBio.asStateFlow()

    private val _userPersona = MutableStateFlow(UserSettingsManager.getUserPersona(application))
    val userPersona: StateFlow<String> = _userPersona.asStateFlow()

    private val _appRole = MutableStateFlow(UserSettingsManager.getAppRole(application))
    val appRole: StateFlow<AppRole> = _appRole.asStateFlow()

    val roleCapabilities: StateFlow<RoleCapabilities> = _appRole
        .map { it.capabilities }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _appRole.value.capabilities)

    private val _hasCompletedRoleOnboarding = MutableStateFlow(
        UserSettingsManager.hasCompletedRoleOnboarding(application)
    )
    val hasCompletedRoleOnboarding: StateFlow<Boolean> = _hasCompletedRoleOnboarding.asStateFlow()

    private val _lastBudgetCycleMonth = MutableStateFlow(
        UserSettingsManager.getLastBudgetCycleMonth(application).ifBlank {
            val current = RoleBudgetEngine.currentCycleKey()
            UserSettingsManager.setLastBudgetCycleMonth(application, current)
            current
        }
    )
    val lastBudgetCycleMonth: StateFlow<String> = _lastBudgetCycleMonth.asStateFlow()

    private val _cycleRolloverMessage = MutableStateFlow<String?>(null)
    val cycleRolloverMessage: StateFlow<String?> = _cycleRolloverMessage.asStateFlow()

    private val _monthlyIncome = MutableStateFlow(UserSettingsManager.getMonthlyIncome(application))
    val monthlyIncome: StateFlow<Double> = _monthlyIncome.asStateFlow()

    private val _savingsTargetPercent = MutableStateFlow(UserSettingsManager.getSavingsTargetPercent(application))
    val savingsTargetPercent: StateFlow<Int> = _savingsTargetPercent.asStateFlow()

    private val _primaryPaymentMethod = MutableStateFlow(UserSettingsManager.getPrimaryPaymentMethod(application))
    val primaryPaymentMethod: StateFlow<String> = _primaryPaymentMethod.asStateFlow()

    private val _defaultCategory = MutableStateFlow(UserSettingsManager.getDefaultCategory(application))
    val defaultCategory: StateFlow<String> = _defaultCategory.asStateFlow()

    // Regional & App Preferences
    private val _weekStartDay = MutableStateFlow(UserSettingsManager.getWeekStartDay(application))
    val weekStartDay: StateFlow<String> = _weekStartDay.asStateFlow()

    private val _showDecimals = MutableStateFlow(UserSettingsManager.isShowDecimalsEnabled(application))
    val showDecimals: StateFlow<Boolean> = _showDecimals.asStateFlow()

    private val _hapticFeedback = MutableStateFlow(UserSettingsManager.isHapticFeedbackEnabled(application))
    val hapticFeedback: StateFlow<Boolean> = _hapticFeedback.asStateFlow()

    private val _highValueAlertEnabled = MutableStateFlow(UserSettingsManager.isHighValueAlertEnabled(application))
    val highValueAlertEnabled: StateFlow<Boolean> = _highValueAlertEnabled.asStateFlow()

    private val _highValueAlertThreshold = MutableStateFlow(UserSettingsManager.getHighValueAlertThreshold(application))
    val highValueAlertThreshold: StateFlow<Double> = _highValueAlertThreshold.asStateFlow()

    private val _budget80PercentAlert = MutableStateFlow(UserSettingsManager.isBudget80PercentAlertEnabled(application))
    val budget80PercentAlert: StateFlow<Boolean> = _budget80PercentAlert.asStateFlow()

    // User preferences & UI filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow("ALL") // "ALL", "CASH", "DIGITAL"
    val selectedFilter: StateFlow<String> = _selectedFilter.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow<String?>(null)
    val selectedCategoryFilter: StateFlow<String?> = _selectedCategoryFilter.asStateFlow()

    private val _currencySymbol = MutableStateFlow(UserSettingsManager.getCurrencySymbol(application))
    val currencySymbol: StateFlow<String> = _currencySymbol.asStateFlow()

    private val _isReminderEnabled = MutableStateFlow(CashReminderManager.isReminderEnabled(application))
    val isReminderEnabled: StateFlow<Boolean> = _isReminderEnabled.asStateFlow()

    private val _reminderTime = MutableStateFlow(CashReminderManager.getReminderTime(application))
    val reminderTime: StateFlow<Pair<Int, Int>> = _reminderTime.asStateFlow()

    private val _themeMode = MutableStateFlow(UserSettingsManager.getThemeMode(application))
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _isBiometricLockEnabled = MutableStateFlow(UserSettingsManager.isBiometricLockEnabled(application))
    val isBiometricLockEnabled: StateFlow<Boolean> = _isBiometricLockEnabled.asStateFlow()

    private val _isAppLocked = MutableStateFlow(UserSettingsManager.isBiometricLockEnabled(application))
    val isAppLocked: StateFlow<Boolean> = _isAppLocked.asStateFlow()

    // Temporary active in-app detected payment alert (for dialog/banner)
    private val _inAppDetectedPayment = MutableStateFlow<ExpenseEntity?>(null)
    val inAppDetectedPayment: StateFlow<ExpenseEntity?> = _inAppDetectedPayment.asStateFlow()

    val allExpenses: StateFlow<List<ExpenseEntity>> = repository.allExpenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingExpenses: StateFlow<List<ExpenseEntity>> = repository.pendingExpenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBudgets: StateFlow<List<BudgetEntity>> = repository.allBudgets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSplitBills: StateFlow<List<com.example.data.local.SplitBillWithParticipants>> = repository.allSplitBills
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSplidGroups: StateFlow<List<com.example.data.local.SplidGroupBundle>> = repository.allSplidGroups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedSplidGroupId = MutableStateFlow<Long?>(null)
    val selectedSplidGroupId: StateFlow<Long?> = _selectedSplidGroupId.asStateFlow()

    private val _initialSplidGroupTab = MutableStateFlow(0)
    val initialSplidGroupTab: StateFlow<Int> = _initialSplidGroupTab.asStateFlow()

    val allAutoTagRules: StateFlow<List<com.example.data.local.AutoTagRuleEntity>> = repository.allAutoTagRules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _userUpiId = MutableStateFlow(UserSettingsManager.getUserUpiId(application))
    val userUpiId: StateFlow<String> = _userUpiId.asStateFlow()

    private val _selectedTagFilter = MutableStateFlow<String?>(null)
    val selectedTagFilter: StateFlow<String?> = _selectedTagFilter.asStateFlow()

    // Filtered expenses based on search, filter chips, category, and tag
    val filteredExpenses: StateFlow<List<ExpenseEntity>> = combine(
        allExpenses,
        _searchQuery,
        _selectedFilter,
        _selectedCategoryFilter,
        _selectedTagFilter
    ) { expenses, query, filter, catFilter, tagFilter ->
        expenses.filter { expense ->
            val matchesQuery = query.isBlank() ||
                    expense.title.contains(query, ignoreCase = true) ||
                    expense.category.contains(query, ignoreCase = true) ||
                    expense.paymentMethod.contains(query, ignoreCase = true) ||
                    expense.note.contains(query, ignoreCase = true) ||
                    expense.tags.contains(query, ignoreCase = true)

            val matchesFilter = when (filter) {
                "CASH" -> expense.isCash
                "DIGITAL" -> !expense.isCash
                else -> true
            }

            val matchesCategory = catFilter == null || expense.category.equals(catFilter, ignoreCase = true)

            val matchesTag = tagFilter == null || expense.tags.split(",").any { it.trim().equals(tagFilter.trim().removePrefix("#"), ignoreCase = true) }

            matchesQuery && matchesFilter && matchesCategory && matchesTag
        }
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Month total spend
    val monthlyTotalSpend: StateFlow<Double> = allExpenses.map { expenses ->
        val calendar = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfMonth = calendar.timeInMillis
        // FIX: Bound month calculation to end of current month so future-dated entries do not skew current month totals
        val endOfMonth = (calendar.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        val rawSum = expenses
            .filter { it.timestamp in startOfMonth..endOfMonth && it.type == "EXPENSE" }
            .sumOf { it.amount }
        // FIX: Round to 2 decimal places to eliminate IEEE 754 floating-point drift (e.g. 0.1 + 0.2 = 0.30000000000000004)
        kotlin.math.round(rawSum * 100.0) / 100.0
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Today spend
    val todaySpend: StateFlow<Double> = allExpenses.map { expenses ->
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = calendar.timeInMillis
        // FIX: Bound today's spend to 23:59:59.999 of today so future-dated transactions are excluded
        val endOfDay = (calendar.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        val rawSum = expenses
            .filter { it.timestamp in startOfDay..endOfDay && it.type == "EXPENSE" }
            .sumOf { it.amount }
        kotlin.math.round(rawSum * 100.0) / 100.0
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Last 7 days spend
    val weekSpend: StateFlow<Double> = allExpenses.map { expenses ->
        val now = System.currentTimeMillis()
        val sevenDaysAgo = now - (7 * 24 * 3600 * 1000L)
        // FIX: Exclude future-dated expenses from rolling 7-day spend and round to 2 decimal places
        val rawSum = expenses
            .filter { it.timestamp in sevenDaysAgo..now && it.type == "EXPENSE" }
            .sumOf { it.amount }
        kotlin.math.round(rawSum * 100.0) / 100.0
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Cash spend vs Digital spend this month
    val cashAndDigitalSplit: StateFlow<Triple<Double, Double, Pair<Float, Float>>> = allExpenses.map { expenses ->
        val calendar = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfMonth = calendar.timeInMillis
        val endOfMonth = (calendar.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        val monthExpenses = expenses.filter { it.timestamp in startOfMonth..endOfMonth && it.type == "EXPENSE" }

        val cashTotal = kotlin.math.round(monthExpenses.filter { it.isCash }.sumOf { it.amount } * 100.0) / 100.0
        val digitalTotal = kotlin.math.round(monthExpenses.filter { !it.isCash }.sumOf { it.amount } * 100.0) / 100.0
        val total = cashTotal + digitalTotal

        // FIX: Ensure cashPercent + digitalPercent sum to exactly 100% when total > 0
        val cashPercent = if (total > 0) (cashTotal / total * 100).toFloat() else 0f
        val digitalPercent = if (total > 0) (100f - cashPercent).coerceAtLeast(0f) else 0f

        Triple(cashTotal, digitalTotal, Pair(cashPercent, digitalPercent))
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Triple(0.0, 0.0, Pair(0f, 0f)))

    // Overall monthly budget limit
    val overallBudget: StateFlow<Double> = allBudgets.map { budgets ->
        budgets.firstOrNull { it.category == "OVERALL" }?.monthlyLimit ?: 25000.0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 25000.0)

    // Subscriptions and Recurring payments
    val allSubscriptions: StateFlow<List<SubscriptionEntity>> = repository.allSubscriptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeSubscriptions: StateFlow<List<SubscriptionEntity>> = repository.activeSubscriptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Running Cash-in-Hand Wallet Balance & Physical Wallet Meter Capacity
    private val _cashInHandBalance = MutableStateFlow(UserSettingsManager.getCashInHandBalance(application))
    val cashInHandBalance: StateFlow<Double> = _cashInHandBalance.asStateFlow()

    private val _rawCashInHandBalance = MutableStateFlow(UserSettingsManager.getRawCashInHandBalance(application))
    val rawCashInHandBalance: StateFlow<Double> = _rawCashInHandBalance.asStateFlow()

    private val _cashWalletCapacity = MutableStateFlow(UserSettingsManager.getCashWalletCapacity(application))
    val cashWalletCapacity: StateFlow<Double> = _cashWalletCapacity.asStateFlow()

    // ATM Withdrawal Sync Prompt
    private val _atmWithdrawalPrompt = MutableStateFlow<Double?>(null)
    val atmWithdrawalPrompt: StateFlow<Double?> = _atmWithdrawalPrompt.asStateFlow()

    // Role-Aware Monthly Budget & Cashflow Snapshot (Student offset, Employee cycle lock, Business cashflow)
    val roleBudgetSnapshot: StateFlow<RoleBudgetSnapshot> = combine(
        _appRole,
        allExpenses,
        overallBudget
    ) { role, expenses, budget ->
        RoleBudgetEngine.computeSnapshot(
            role = role,
            allExpenses = expenses,
            monthlyBudgetCap = budget
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            RoleBudgetEngine.computeSnapshot(_appRole.value, emptyList(), 25000.0)
        )

    // Safe-to-Spend Reactive Calculation (Role-Aware: Student paybacks restore available budget!)
    val safeToSpendCalculation: StateFlow<SafeToSpendCalculation> = combine(
        overallBudget,
        roleBudgetSnapshot,
        todaySpend,
        activeSubscriptions,
        _appRole
    ) { budget, snapshot, todaySpendVal, subs, role ->
        val effectiveSubs = if (role == AppRole.STUDENT) emptyList() else subs
        SafeToSpendEngine.calculate(
            overallMonthlyBudget = budget,
            monthTotalSpent = snapshot.effectiveMonthlySpend,
            todaySpent = todaySpendVal,
            activeSubscriptions = effectiveSubs
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            SafeToSpendEngine.calculate(25000.0, 0.0, 0.0, emptyList())
        )

    // Neo-Fintech Spending Health Score Reactive State (Role-Aware 0-100 Gauge & Breakdown)
    val spendingHealthScore: StateFlow<SpendingHealthScore> = combine(
        combine(overallBudget, roleBudgetSnapshot, todaySpend, monthlyIncome) { b, snap, t, inc ->
            BudgetFinancialSnapshot(b, snap.effectiveMonthlySpend, t, inc)
        },
        combine(savingsTargetPercent, currencySymbol, _appRole) { sav, cur, role ->
            Triple(sav, cur, role)
        },
        allExpenses,
        activeSubscriptions
    ) { snap, meta, expenses, subs ->
        val (savingsTarget, currency, role) = meta
        val effectiveSubs = if (role == AppRole.STUDENT) emptyList() else subs
        SpendingHealthEngine.calculate(
            overallMonthlyBudget = snap.budget,
            monthTotalSpent = snap.spent,
            todaySpent = snap.today,
            monthlyIncome = snap.income,
            savingsTargetPercent = savingsTarget,
            allExpenses = expenses,
            activeSubscriptions = effectiveSubs,
            currencySymbol = currency
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            SpendingHealthEngine.calculate(30000.0, 0.0, 0.0, 50000.0, 20, emptyList(), emptyList())
        )

    // Detected Recurring Candidates (PRD v2.0 Section 6.3)
    val detectedRecurringCandidates: StateFlow<List<DetectedRecurringCandidate>> = combine(
        allExpenses,
        allSubscriptions
    ) { expenses, subs ->
        RecurringDetectionEngine.detect(expenses, subs)
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Category breakdown with amounts & percentages
    val categoryBreakdown: StateFlow<List<CategorySpend>> = allExpenses.map { expenses ->
        val calendar = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfMonth = calendar.timeInMillis
        val endOfMonth = (calendar.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        val monthExpenses = expenses.filter { it.timestamp in startOfMonth..endOfMonth && it.type == "EXPENSE" }
        val total = monthExpenses.sumOf { it.amount }

        val sorted = monthExpenses
            // FIX: Group by canonical category name so aliases ("Transportation" / "Transport & Fuel") merge cleanly
            .groupBy { DefaultCategories.findByName(it.category).name }
            .map { (cat, list) ->
                val amount = kotlin.math.round(list.sumOf { it.amount } * 100.0) / 100.0
                val pct = if (total > 0) (amount / total).toFloat() else 0f
                CategorySpend(
                    categoryName = cat,
                    amount = amount,
                    percentage = pct,
                    count = list.size
                )
            }
            .sortedByDescending { it.amount }

        // FIX: Normalize category percentages so the sum of percentages equals 1.0f (100%) when non-empty
        if (sorted.isNotEmpty() && total > 0) {
            val sumPct = sorted.sumOf { it.percentage.toDouble() }.toFloat()
            val diff = 1.0f - sumPct
            sorted.mapIndexed { idx, item ->
                if (idx == 0) item.copy(percentage = (item.percentage + diff).coerceIn(0f, 1f)) else item
            }
        } else {
            sorted
        }
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Weekly trend (last 7 days breakdown for bar chart)
    val weeklyTrend: StateFlow<List<DaySpend>> = allExpenses.map { expenses ->
        val list = mutableListOf<DaySpend>()
        val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())

        for (i in 6 downTo 0) {
            val c = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -i)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startOfDay = c.timeInMillis
            val endOfDay = startOfDay + (24 * 3600 * 1000L) - 1

            val dayTotal = expenses
                .filter { it.timestamp in startOfDay..endOfDay && it.type == "EXPENSE" }
                .sumOf { it.amount }

            list.add(
                DaySpend(
                    dayLabel = dayFormat.format(Date(startOfDay)),
                    dateMillis = startOfDay,
                    amount = dayTotal,
                    isToday = i == 0
                )
            )
        }
        list
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Top merchants / payees
    val topMerchants: StateFlow<List<MerchantSpend>> = allExpenses.map { expenses ->
        expenses
            .filter { it.type == "EXPENSE" }
            .groupBy { it.title.trim() }
            .map { (merchant, list) ->
                MerchantSpend(
                    merchant = merchant,
                    amount = list.sumOf { it.amount },
                    count = list.size
                )
            }
            .sortedByDescending { it.amount }
            .take(6)
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Has user logged cash today?
    val hasLoggedCashToday: StateFlow<Boolean> = allExpenses.map { expenses ->
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = calendar.timeInMillis
        expenses.any { it.isCash && it.timestamp >= startOfDay }
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private fun safeUpdateWidgets() {
        try {
            com.example.widget.PaisaWiseWidgetProvider.updateAllWidgets(getApplication())
        } catch (e: Exception) {
            android.util.Log.w("ExpenseViewModel", "Widget update skipped: ${e.message}")
        }
    }

    // Actions
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: String) {
        _selectedFilter.value = filter
    }

    fun setCategoryFilter(category: String?) {
        _selectedCategoryFilter.value = category
    }

    fun setCurrency(symbol: String) {
        _currencySymbol.value = symbol
        UserSettingsManager.setCurrencySymbol(getApplication(), symbol)
    }

    fun setUserName(name: String) {
        val cleanName = if (name.isBlank()) "User" else name.trim()
        _userName.value = cleanName
        UserSettingsManager.setUserName(getApplication(), cleanName)
    }

    fun setUserEmail(email: String) {
        val cleanEmail = email.trim()
        _userEmail.value = cleanEmail
        UserSettingsManager.setUserEmail(getApplication(), cleanEmail)
    }

    fun setUserPhone(phone: String) {
        val cleanPhone = phone.trim()
        _userPhone.value = cleanPhone
        UserSettingsManager.setUserPhone(getApplication(), cleanPhone)
    }

    fun setUserBio(bio: String) {
        val cleanBio = bio.trim()
        _userBio.value = cleanBio
        UserSettingsManager.setUserBio(getApplication(), cleanBio)
    }

    fun updateUserProfile(
        name: String,
        email: String,
        phone: String,
        persona: String,
        monthlyIncome: Double,
        savingsTargetPercent: Int,
        primaryPaymentMethod: String,
        defaultCategory: String,
        bio: String = ""
    ) {
        setUserName(name)
        setUserEmail(email)
        setUserPhone(phone)
        setUserPersona(persona)
        setMonthlyIncome(monthlyIncome)
        setSavingsTargetPercent(savingsTargetPercent)
        setPrimaryPaymentMethod(primaryPaymentMethod)
        setDefaultCategory(defaultCategory)
        setUserBio(bio)

        if (monthlyIncome > 0) {
            val safePercent = savingsTargetPercent.coerceIn(5, 75)
            val calculatedSpendBudget = (monthlyIncome * (1.0 - (safePercent / 100.0))).coerceAtLeast(1000.0)
            setOverallBudget(calculatedSpendBudget)
        }
    }

    fun setMonthlyIncome(income: Double) {
        _monthlyIncome.value = income
        UserSettingsManager.setMonthlyIncome(getApplication(), income)
        if (income > 0) {
            val safePercent = _savingsTargetPercent.value.coerceIn(5, 75)
            val calculatedSpendBudget = (income * (1.0 - (safePercent / 100.0))).coerceAtLeast(1000.0)
            setOverallBudget(calculatedSpendBudget)
        }
    }

    fun setPrimaryPaymentMethod(method: String) {
        _primaryPaymentMethod.value = method
        UserSettingsManager.setPrimaryPaymentMethod(getApplication(), method)
    }

    fun setUserPersona(persona: String) {
        val mappedRole = AppRole.fromPersona(persona)
        _userPersona.value = persona
        _appRole.value = mappedRole
        UserSettingsManager.setUserPersona(getApplication(), persona)
    }

    fun setAppRole(role: AppRole) {
        _appRole.value = role
        _userPersona.value = role.defaultPersonaLabel
        UserSettingsManager.setAppRole(getApplication(), role)
    }

    fun completeRoleOnboarding(role: AppRole, monthlyBudget: Double?) {
        setAppRole(role)
        val currentCycle = RoleBudgetEngine.currentCycleKey()
        _lastBudgetCycleMonth.value = currentCycle
        UserSettingsManager.setLastBudgetCycleMonth(getApplication(), currentCycle)

        if (monthlyBudget != null && monthlyBudget > 0.0) {
            val cleanBudget = kotlin.math.round(monthlyBudget.coerceAtLeast(100.0) * 100.0) / 100.0
            when (role) {
                AppRole.EMPLOYEE -> {
                    _monthlyIncome.value = cleanBudget
                    UserSettingsManager.setMonthlyIncome(getApplication(), cleanBudget)
                    val safePercent = _savingsTargetPercent.value.coerceIn(5, 75)
                    val spendingBudget = (cleanBudget * (1.0 - (safePercent / 100.0))).coerceAtLeast(cleanBudget * 0.5)
                    setOverallBudget(kotlin.math.round(spendingBudget * 100.0) / 100.0)
                }
                AppRole.STUDENT, AppRole.BUSINESS_OWNER -> {
                    _monthlyIncome.value = cleanBudget
                    UserSettingsManager.setMonthlyIncome(getApplication(), cleanBudget)
                    setOverallBudget(cleanBudget)
                }
            }
        }

        _hasCompletedRoleOnboarding.value = true
        UserSettingsManager.setCompletedRoleOnboarding(getApplication(), true)
    }

    fun checkAndAdvanceBudgetCycle() {
        val app = getApplication<Application>()
        val stored = UserSettingsManager.getLastBudgetCycleMonth(app)
        val current = RoleBudgetEngine.currentCycleKey()
        if (stored.isNotBlank() && stored != current) {
            UserSettingsManager.setLastBudgetCycleMonth(app, current)
            _lastBudgetCycleMonth.value = current
            if (_appRole.value == AppRole.EMPLOYEE) {
                _cycleRolloverMessage.value = "New monthly budget cycle started. Any previous mid-month credits are now settled in history."
            }
        } else if (stored.isBlank()) {
            UserSettingsManager.setLastBudgetCycleMonth(app, current)
            _lastBudgetCycleMonth.value = current
        }
    }

    fun dismissCycleRolloverMessage() {
        _cycleRolloverMessage.value = null
    }

    fun setSavingsTargetPercent(percent: Int) {
        val safe = percent.coerceIn(5, 75)
        _savingsTargetPercent.value = safe
        UserSettingsManager.setSavingsTargetPercent(getApplication(), safe)
        val currentIncome = _monthlyIncome.value
        if (currentIncome > 0) {
            val calculatedSpendBudget = (currentIncome * (1.0 - (safe / 100.0))).coerceAtLeast(1000.0)
            setOverallBudget(calculatedSpendBudget)
        }
    }

    fun setDefaultCategory(category: String) {
        _defaultCategory.value = category
        UserSettingsManager.setDefaultCategory(getApplication(), category)
    }

    fun setWeekStartDay(day: String) {
        _weekStartDay.value = day
        UserSettingsManager.setWeekStartDay(getApplication(), day)
    }

    fun setShowDecimals(enabled: Boolean) {
        _showDecimals.value = enabled
        UserSettingsManager.setShowDecimalsEnabled(getApplication(), enabled)
    }

    fun setHapticFeedback(enabled: Boolean) {
        _hapticFeedback.value = enabled
        UserSettingsManager.setHapticFeedbackEnabled(getApplication(), enabled)
    }

    fun setHighValueAlert(enabled: Boolean, threshold: Double = _highValueAlertThreshold.value) {
        _highValueAlertEnabled.value = enabled
        _highValueAlertThreshold.value = threshold
        UserSettingsManager.setHighValueAlertEnabled(getApplication(), enabled)
        UserSettingsManager.setHighValueAlertThreshold(getApplication(), threshold)
    }

    fun setBudget80PercentAlert(enabled: Boolean) {
        _budget80PercentAlert.value = enabled
        UserSettingsManager.setBudget80PercentAlertEnabled(getApplication(), enabled)
    }

    fun loadSampleData() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val dayMillis = 86400000L
            // FIX: Use canonical DefaultCategories names so icons, budgets, and filters match 100%
            val samples = listOf(
                ExpenseEntity(title = "Morning Coffee & Croissant", amount = 180.0, type = "EXPENSE", category = DefaultCategories.FOOD.name, paymentMethod = "GPAY", isCash = false, timestamp = now - 2 * 3600000L, note = "Cafe Mocha"),
                ExpenseEntity(title = "Fresh Organic Groceries", amount = 1450.0, type = "EXPENSE", category = DefaultCategories.GROCERIES.name, paymentMethod = "GPAY", isCash = false, timestamp = now - 1 * dayMillis, note = "Supermarket run"),
                ExpenseEntity(title = "Auto Rickshaw Fare", amount = 60.0, type = "EXPENSE", category = DefaultCategories.TRANSPORT.name, paymentMethod = "CASH", isCash = true, timestamp = now - 1 * dayMillis - 4 * 3600000L, note = "Metro to Office"),
                ExpenseEntity(title = "Monthly Fiber Broadband", amount = 999.0, type = "EXPENSE", category = DefaultCategories.BILLS.name, paymentMethod = "PHONEPE", isCash = false, timestamp = now - 3 * dayMillis, note = "Airtel Xstream"),
                ExpenseEntity(title = "Weekend Dinner with Friends", amount = 2100.0, type = "EXPENSE", category = DefaultCategories.FOOD.name, paymentMethod = "CRED", isCash = false, timestamp = now - 4 * dayMillis, note = "Italian Bistro"),
                ExpenseEntity(title = "Pharmacy & Supplements", amount = 420.0, type = "EXPENSE", category = DefaultCategories.HEALTH.name, paymentMethod = "PAYTM", isCash = false, timestamp = now - 5 * dayMillis, note = "Vitamins"),
                ExpenseEntity(title = "Street Food Snacks", amount = 120.0, type = "EXPENSE", category = DefaultCategories.FOOD.name, paymentMethod = "CASH", isCash = true, timestamp = now - 6 * dayMillis, note = "Chaat corner"),
                ExpenseEntity(title = "Index Fund SIP", amount = 2500.0, type = "EXPENSE", category = DefaultCategories.INVESTMENT.name, paymentMethod = "BANK_UPI", isCash = false, timestamp = now - 8 * dayMillis, note = "Monthly Nifty 50 SIP")
            )
            var sampleCashSpent = 0.0
            for (item in samples) {
                repository.insertExpense(item)
                if (item.isCash && item.type == "EXPENSE") {
                    sampleCashSpent += item.amount
                }
            }
            if (sampleCashSpent > 0.0) {
                adjustCashInHand(-sampleCashSpent)
            }
            safeUpdateWidgets()
        }
    }

    fun addExpense(
        title: String,
        amount: Double,
        category: String,
        paymentMethod: PaymentMethod,
        isCash: Boolean,
        note: String = "",
        timestamp: Long = System.currentTimeMillis(),
        tags: String = "",
        isReimbursement: Boolean = false,
        linkedExpenseId: Long? = null,
        creditScope: String? = null,
        typeOverride: String? = null
    ) {
        // FIX: Reject non-positive, NaN, or astronomical amounts at ViewModel boundary
        if (amount <= 0.0 || amount > 99_999_999.99 || amount.isNaN() || amount.isInfinite()) return
        val roundedAmount = kotlin.math.round(amount * 100.0) / 100.0

        viewModelScope.launch {
            val activeRole = _appRole.value
            var finalCat = category
            var finalTags = tags
            if (finalTags.isBlank()) {
                val activeRules = repository.getActiveRulesSync()
                if (activeRules.isNotEmpty()) {
                    val eval = com.example.util.AutoTagEngine.evaluate(title, note, activeRules)
                    if ((finalCat.isBlank() || finalCat == "Other") && !eval.suggestedCategory.isNullOrBlank()) {
                        finalCat = eval.suggestedCategory ?: finalCat
                    }
                    if (eval.tags.isNotEmpty()) {
                        val filteredTags = if (activeRole == AppRole.STUDENT) {
                            eval.tags.filterNot {
                                val l = it.lowercase(Locale.ROOT)
                                l.contains("tax") || l.contains("80c") || l.contains("gst") || l.contains("invoice") || l.contains("reimburs")
                            }
                        } else {
                            eval.tags
                        }
                        finalTags = filteredTags.joinToString(", ")
                    }
                }
            }

            // FIX: Set type to INCOME when user selects "Income & Salary" or explicitly marks as credit/payback
            val resolvedType = when {
                !typeOverride.isNullOrBlank() -> typeOverride.uppercase(Locale.ROOT)
                isReimbursement || linkedExpenseId != null -> "INCOME"
                finalCat.equals(DefaultCategories.INCOME.name, ignoreCase = true) -> "INCOME"
                else -> "EXPENSE"
            }

            val resolvedCreditScope = if (resolvedType == "INCOME") {
                creditScope ?: when {
                    isReimbursement || linkedExpenseId != null -> CreditScope.PAYBACK_OFFSET
                    else -> activeRole.capabilities.defaultCreditScope
                }
            } else {
                CreditScope.LIVE_CASHFLOW
            }

            val resolvedReimbursement = resolvedType == "INCOME" && (
                isReimbursement ||
                    linkedExpenseId != null ||
                    resolvedCreditScope == CreditScope.PAYBACK_OFFSET
                )

            val expense = ExpenseEntity(
                title = title.trim().take(100).ifBlank { if (isCash) "Cash Expense" else "${paymentMethod.displayName} Expense" },
                amount = roundedAmount,
                type = resolvedType,
                category = finalCat,
                paymentMethod = paymentMethod.code,
                isCash = isCash,
                timestamp = timestamp,
                note = note.trim().take(500),
                isAutoDetected = false,
                status = "TAGGED",
                tags = finalTags.trim().take(200),
                isReimbursement = resolvedReimbursement,
                linkedExpenseId = if (resolvedType == "INCOME") linkedExpenseId else null,
                creditScope = resolvedCreditScope
            )
            repository.insertExpense(expense)
            if (isCash && resolvedType == "EXPENSE") {
                adjustCashInHand(-roundedAmount)
            }
            safeUpdateWidgets()
        }
    }

    fun updateExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            // FIX: Reconcile Cash-in-Hand wallet balance when an existing expense's amount or cash status is modified
            val previous = repository.getExpenseById(expense.id)
            val roundedAmount = kotlin.math.round(expense.amount.coerceIn(0.01, 99_999_999.99) * 100.0) / 100.0
            val resolvedType = if (expense.category.equals(DefaultCategories.INCOME.name, ignoreCase = true)) "INCOME" else expense.type
            val sanitized = expense.copy(
                title = expense.title.trim().take(100).ifBlank { "Expense" },
                amount = roundedAmount,
                type = resolvedType,
                note = expense.note.trim().take(500),
                tags = expense.tags.trim().take(200)
            )
            repository.updateExpense(sanitized)

            if (previous != null) {
                val oldCashImpact = if (previous.isCash && previous.type == "EXPENSE") previous.amount else 0.0
                val newCashImpact = if (sanitized.isCash && sanitized.type == "EXPENSE") sanitized.amount else 0.0
                val delta = oldCashImpact - newCashImpact
                if (kotlin.math.abs(delta) >= 0.01) {
                    adjustCashInHand(delta)
                }
            }
            safeUpdateWidgets()
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
            // FIX: Refund Cash-in-Hand wallet balance when a cash expense is deleted
            if (expense.isCash && expense.type == "EXPENSE") {
                adjustCashInHand(expense.amount)
            }
            safeUpdateWidgets()
        }
    }

    // FIX: Support Undo after deleting an expense from TransactionsScreen
    fun restoreDeletedExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.insertExpense(expense)
            if (expense.isCash && expense.type == "EXPENSE") {
                adjustCashInHand(-expense.amount)
            }
            safeUpdateWidgets()
        }
    }

    fun setSelectedTagFilter(tag: String?) {
        _selectedTagFilter.value = tag
    }

    fun setUserUpiId(upi: String) {
        viewModelScope.launch {
            UserSettingsManager.setUserUpiId(getApplication(), upi)
            _userUpiId.value = upi.trim()
        }
    }

    // Split Bills Operations
    fun createSplitBill(
        title: String,
        totalAmount: Double,
        splitType: String,
        payerName: String,
        upiId: String,
        note: String,
        participants: List<com.example.data.local.SplitParticipantEntity>,
        expenseId: Long? = null,
        onSuccess: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val bill = com.example.data.local.SplitBillEntity(
                expenseId = expenseId,
                title = title.ifBlank { "Split Bill" },
                totalAmount = totalAmount,
                splitType = splitType,
                payerName = payerName.ifBlank { "You" },
                upiId = upiId,
                note = note
            )
            val id = repository.createSplitBill(bill, participants)
            onSuccess(id)
        }
    }

    fun setSplitParticipantPaid(billId: Long, participantId: Long, isPaid: Boolean) {
        viewModelScope.launch {
            repository.setParticipantPaid(billId, participantId, isPaid)
        }
    }

    fun deleteSplitBill(billId: Long) {
        viewModelScope.launch {
            repository.deleteSplitBill(billId)
        }
    }

    // Splid Groups & Settlements Operations
    fun selectSplidGroup(groupId: Long?, initialTab: Int = 0) {
        _initialSplidGroupTab.value = initialTab
        _selectedSplidGroupId.value = groupId
    }

    fun createQuickSplitGroupAndOpen(
        groupName: String,
        currencyCode: String,
        currencySymbol: String,
        defaultUpiId: String,
        iconEmoji: String,
        participants: List<com.example.util.QuickSplitParticipantInput>,
        splitMode: com.example.util.SplidSplitMode,
        onCreated: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val preview = com.example.util.SplidEngine.computeQuickSplitPreview(participants, splitMode)
            val cleanGroupName = groupName.trim().ifBlank { "Quick Split" }
            val group = com.example.data.local.SplidGroupEntity(
                name = cleanGroupName,
                currencyCode = currencyCode,
                currencySymbol = currencySymbol,
                defaultUpiId = defaultUpiId.trim(),
                iconEmoji = iconEmoji.ifBlank { "⚡" }
            )

            val membersWithTemp = participants.map { p ->
                p.tempId to com.example.data.local.SplidMemberEntity(
                    groupId = 0L,
                    name = p.name.trim().ifBlank { "Friend" },
                    upiId = p.upiId.trim().ifBlank { if (p.isSelf) defaultUpiId.trim() else "" },
                    isSelf = p.isSelf
                )
            }

            // Collect every positive labeled bill across all participants
            val billRecords = mutableListOf<Triple<com.example.util.QuickSplitParticipantInput, String, Double>>()
            participants.forEach { p ->
                p.bills.forEach { bill ->
                    val amt = com.example.util.SplidEngine.round2(bill.amount)
                    if (amt > 0.0) {
                        val label = bill.label.trim().ifBlank { "${p.name.trim().ifBlank { "Member" }}'s bill" }
                        billRecords.add(Triple(p, label, amt))
                    }
                }
            }

            val allocatedShares = com.example.util.SplidEngine.allocateQuickSplitBillShares(
                bills = billRecords.map { (p, _, amt) -> p.tempId to amt },
                participants = participants,
                splitMode = splitMode,
                targetSharesByTempId = preview.targetSharesByTempId
            )

            val now = System.currentTimeMillis()
            val entriesToSave = billRecords.mapIndexed { idx, (payer, label, amt) ->
                val payerName = payer.name.trim().ifBlank { "Member" }
                val entry = com.example.data.local.SplidEntryEntity(
                    groupId = 0L,
                    title = label,
                    entryType = com.example.util.SplidEntryType.EXPENSE.code,
                    amount = amt,
                    currencyCode = currencyCode,
                    exchangeRate = 1.0,
                    splitMode = splitMode.code,
                    paidBySummary = "$payerName paid",
                    note = "Added via Quick Split",
                    createdAt = now + idx
                )
                val payers = listOf(payer.tempId to amt)
                val shares = allocatedShares[idx].mapNotNull { (tempId, shareAmt) ->
                    val memberInput = participants.firstOrNull { it.tempId == tempId }
                    val weight = if (splitMode == com.example.util.SplidSplitMode.SHARES) {
                        memberInput?.shareWeight?.coerceAtLeast(0.0) ?: 1.0
                    } else {
                        1.0
                    }
                    if (kotlin.math.abs(shareAmt) > 0.001) Triple(tempId, weight, shareAmt) else null
                }
                Triple(entry, payers, shares)
            }

            val groupId = repository.createQuickSplitGroup(group, membersWithTemp, entriesToSave)
            if (groupId > 0L) {
                // Open straight onto Balances tab (index 1) so Mark Paid & UPI QR are immediate!
                _initialSplidGroupTab.value = 1
                _selectedSplidGroupId.value = groupId
            }
            onCreated(groupId)
        }
    }

    fun createSplidGroup(
        name: String,
        currencyCode: String,
        currencySymbol: String,
        defaultUpiId: String,
        iconEmoji: String,
        memberNames: List<String>,
        selfUpiId: String = defaultUpiId,
        openAfterCreate: Boolean = true,
        onCreated: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val cleanName = name.trim().ifBlank { "New Group" }
            val selfName = _userName.value.trim().ifBlank { "You" }
            val group = com.example.data.local.SplidGroupEntity(
                name = cleanName,
                currencyCode = currencyCode,
                currencySymbol = currencySymbol,
                defaultUpiId = defaultUpiId.trim(),
                iconEmoji = iconEmoji.ifBlank { "🧳" }
            )
            val cleanedOthers = memberNames
                .map { it.trim() }
                .filter { it.isNotBlank() && !it.equals(selfName, ignoreCase = true) && !it.equals("You", ignoreCase = true) }
                .distinctBy { it.lowercase(Locale.getDefault()) }

            val members = buildList {
                add(
                    com.example.data.local.SplidMemberEntity(
                        groupId = 0,
                        name = selfName,
                        upiId = selfUpiId.trim(),
                        isSelf = true
                    )
                )
                cleanedOthers.forEach { friend ->
                    add(
                        com.example.data.local.SplidMemberEntity(
                            groupId = 0,
                            name = friend,
                            upiId = "",
                            isSelf = false
                        )
                    )
                }
            }
            val groupId = repository.createSplidGroup(group, members)
            if (groupId > 0L && openAfterCreate) {
                _selectedSplidGroupId.value = groupId
            }
            onCreated(groupId)
        }
    }

    fun updateSplidGroup(group: com.example.data.local.SplidGroupEntity) {
        viewModelScope.launch {
            repository.updateSplidGroup(group)
        }
    }

    fun deleteSplidGroup(groupId: Long) {
        viewModelScope.launch {
            repository.deleteSplidGroup(groupId)
            if (_selectedSplidGroupId.value == groupId) {
                _selectedSplidGroupId.value = null
            }
        }
    }

    fun addSplidMember(groupId: Long, name: String, upiId: String = "", onResult: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val cleanName = name.trim()
            if (cleanName.isBlank()) {
                onResult(-1L)
                return@launch
            }
            val id = repository.addSplidMember(
                com.example.data.local.SplidMemberEntity(
                    groupId = groupId,
                    name = cleanName,
                    upiId = upiId.trim(),
                    isSelf = false
                )
            )
            onResult(id)
        }
    }

    fun updateSplidMember(member: com.example.data.local.SplidMemberEntity) {
        viewModelScope.launch {
            repository.updateSplidMember(member)
        }
    }

    fun deleteSplidMemberIfUnused(memberId: Long, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val deleted = repository.deleteSplidMemberIfUnused(memberId)
            onResult(deleted)
        }
    }

    fun saveSplidEntry(
        entry: com.example.data.local.SplidEntryEntity,
        payers: List<com.example.data.local.SplidEntryPayerEntity>,
        shares: List<com.example.data.local.SplidEntryShareEntity>,
        onSaved: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val id = repository.saveSplidEntry(entry, payers, shares)
            onSaved(id)
        }
    }

    fun deleteSplidEntry(entryId: Long) {
        viewModelScope.launch {
            repository.deleteSplidEntry(entryId)
        }
    }

    fun recordSplidSettlement(
        groupId: Long,
        currencyCode: String,
        transfer: com.example.util.SuggestedTransfer,
        note: String = "Settled up",
        onSaved: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val amount = com.example.util.SplidEngine.round2(transfer.amount)
            val entry = com.example.data.local.SplidEntryEntity(
                groupId = groupId,
                title = "${transfer.fromName} paid ${transfer.toName}",
                entryType = com.example.util.SplidEntryType.PAYMENT.code,
                amount = amount,
                currencyCode = currencyCode,
                exchangeRate = 1.0,
                splitMode = com.example.util.SplidSplitMode.AMOUNT.code,
                paidBySummary = "${transfer.fromName} → ${transfer.toName}",
                note = note
            )
            val payers = listOf(
                com.example.data.local.SplidEntryPayerEntity(
                    entryId = 0,
                    memberId = transfer.fromMemberId,
                    paidAmount = amount
                )
            )
            val shares = listOf(
                com.example.data.local.SplidEntryShareEntity(
                    entryId = 0,
                    memberId = transfer.toMemberId,
                    weight = 1.0,
                    shareAmount = amount
                )
            )
            val id = repository.saveSplidEntry(entry, payers, shares)
            onSaved(id)
        }
    }

    // Auto-Tag Rules Operations
    fun insertAutoTagRule(rule: com.example.data.local.AutoTagRuleEntity) {
        viewModelScope.launch {
            repository.insertRule(rule)
        }
    }

    fun updateAutoTagRule(rule: com.example.data.local.AutoTagRuleEntity) {
        viewModelScope.launch {
            repository.updateRule(rule)
        }
    }

    fun deleteAutoTagRule(ruleId: Long) {
        viewModelScope.launch {
            repository.deleteRule(ruleId)
        }
    }

    fun toggleAutoTagRule(ruleId: Long, isEnabled: Boolean) {
        viewModelScope.launch {
            repository.toggleRule(ruleId, isEnabled)
        }
    }

    // PDF Report Generator (offloaded to Dispatchers.IO so UI stays 60fps responsive)
    fun generateAndSharePdfReport(
        reportTitle: String,
        periodLabel: String,
        filteredList: List<ExpenseEntity>,
        onSuccess: (java.io.File) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val claimant = _userName.value.ifBlank { "PaisaWise User" }
                val email = _userEmail.value
                val currency = _currencySymbol.value
                val activeRole = _appRole.value
                val file = withContext(Dispatchers.IO) {
                    com.example.util.PdfReportGenerator.generatePdfReport(
                        context = getApplication(),
                        reportTitle = reportTitle.ifBlank { activeRole.capabilities.reportDefaultTitle },
                        claimantName = claimant,
                        claimantEmail = email,
                        periodLabel = periodLabel,
                        expenses = filteredList,
                        currencySymbol = currency,
                        role = activeRole
                    )
                }
                onSuccess(file)
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Failed to generate PDF report")
            }
        }
    }

    fun tagPendingExpense(expenseId: Long, categoryName: String) {
        viewModelScope.launch {
            repository.tagExpense(expenseId, categoryName)
            if (_inAppDetectedPayment.value?.id == expenseId) {
                _inAppDetectedPayment.value = null
            }
        }
    }

    fun approvePendingCreditForRole(
        expenseId: Long,
        categoryName: String = DefaultCategories.INCOME.name,
        linkedExpenseId: Long? = null,
        extraTag: String? = null
    ) {
        viewModelScope.launch {
            val expense = repository.getExpenseById(expenseId)
            if (expense != null) {
                val activeRole = _appRole.value
                val scope = activeRole.capabilities.defaultCreditScope
                val existingTags = expense.tags.split(",").map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
                val roleTag = extraTag ?: when (activeRole) {
                    AppRole.STUDENT -> "Payback"
                    AppRole.EMPLOYEE -> "NextMonth"
                    AppRole.BUSINESS_OWNER -> "Invoice"
                }
                if (existingTags.none { it.equals(roleTag, ignoreCase = true) }) {
                    existingTags.add(roleTag)
                }
                repository.updateExpense(
                    expense.copy(
                        category = categoryName,
                        status = "TAGGED",
                        isReimbursement = activeRole == AppRole.STUDENT || linkedExpenseId != null,
                        linkedExpenseId = linkedExpenseId ?: expense.linkedExpenseId,
                        creditScope = scope,
                        tags = existingTags.joinToString(", ")
                    )
                )
            }
            if (_inAppDetectedPayment.value?.id == expenseId) {
                _inAppDetectedPayment.value = null
            }
            safeUpdateWidgets()
        }
    }

    fun dismissPendingExpense(expenseId: Long) {
        viewModelScope.launch {
            // Dismiss review: mark as TAGGED with current category or Other
            val expense = repository.getExpenseById(expenseId)
            if (expense != null) {
                repository.updateExpense(expense.copy(status = "TAGGED"))
            }
            if (_inAppDetectedPayment.value?.id == expenseId) {
                _inAppDetectedPayment.value = null
            }
        }
    }

    fun setInAppDetectedPayment(expense: ExpenseEntity?) {
        _inAppDetectedPayment.value = expense
    }

    fun setOverallBudget(amount: Double) {
        viewModelScope.launch {
            repository.insertOrUpdateBudget(
                BudgetEntity(category = "OVERALL", monthlyLimit = amount)
            )
        }
    }

    fun setCategoryBudget(category: String, amount: Double) {
        viewModelScope.launch {
            repository.insertOrUpdateBudget(
                BudgetEntity(category = category, monthlyLimit = amount)
            )
        }
    }

    fun deleteCategoryBudget(category: String) {
        viewModelScope.launch {
            repository.deleteBudgetByCategory(category)
        }
    }

    fun resetBudgetsToDefault(overallAmount: Double = 25000.0) {
        viewModelScope.launch {
            repository.resetBudgetsToDefault(overallAmount)
        }
    }

    fun updateReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
        _isReminderEnabled.value = enabled
        _reminderTime.value = Pair(hour, minute)
        CashReminderManager.saveReminderSettings(getApplication(), enabled, hour, minute)
    }

    fun triggerTestCashReminder() {
        CashReminderManager.triggerTestReminder(getApplication())
    }

    /**
     * Simulates receiving a payment notification from a selected payment app or bank SMS.
     * Inserts into DB as PENDING_REVIEW, triggers system notification,
     * and sets in-app prompt for live UI verification!
     */
    fun simulatePaymentNotification(
        paymentMethod: PaymentMethod,
        amount: Double,
        merchant: String,
        isDebit: Boolean = true,
        customSms: String? = null
    ) {
        viewModelScope.launch {
            val rawText = customSms ?: if (isDebit) {
                "INR $amount debited from A/c XX1234 on 24-Sep towards $merchant. Bal: INR 15,000"
            } else {
                "INR $amount credited to A/c XX1234 on 24-Sep from $merchant. Bal: INR 65,000"
            }

            var resolvedMerchant = merchant
            var resolvedMethod = paymentMethod

            val parsed = PaymentNotificationParser.parse(
                packageName = paymentMethod.packageName ?: "com.google.android.apps.messaging",
                title = if (paymentMethod == PaymentMethod.BANK_UPI) "HDFC Bank" else paymentMethod.displayName,
                text = rawText,
                smsAndBankOnly = false
            )
            if (parsed != null && parsed.merchantOrPayee.isNotBlank() &&
                !PaymentNotificationParser.isBankSenderOrHeader(parsed.merchantOrPayee) &&
                !parsed.merchantOrPayee.contains("Payee", ignoreCase = true)
            ) {
                resolvedMerchant = parsed.merchantOrPayee
                resolvedMethod = parsed.paymentMethod
            }

            val detected = DetectedPayment(
                amount = amount,
                merchantOrPayee = resolvedMerchant,
                paymentMethod = resolvedMethod,
                rawText = rawText,
                isDebit = isDebit,
                timestamp = System.currentTimeMillis()
            )

            val result = repository.logDetectedPayment(detected)
            val entity = result.entity

            if (detected.isAtmWithdrawal) {
                _atmWithdrawalPrompt.value = amount
            }

            // Post the actual interactive Android notification
            PaymentNotificationListenerService.showPaymentDetectedNotification(
                getApplication(),
                result.expenseId,
                detected.copy(merchantOrPayee = entity.title)
            )

            // Trigger in-app live banner
            _inAppDetectedPayment.value = entity
        }
    }

    // Subscriptions Management
    fun addSubscription(
        merchantTitle: String,
        amount: Double,
        category: String = "Bills & Utilities",
        billingCycle: String = "MONTHLY",
        nextDueDate: Long = System.currentTimeMillis() + (30 * 24 * 3600 * 1000L),
        reminderDaysBefore: Int = 3,
        paymentMethod: String = "BANK_UPI",
        note: String = ""
    ) {
        viewModelScope.launch {
            val sub = SubscriptionEntity(
                merchantTitle = merchantTitle,
                amount = amount,
                category = category,
                billingCycle = billingCycle,
                nextDueDate = nextDueDate,
                reminderDaysBefore = reminderDaysBefore,
                paymentMethod = paymentMethod,
                note = note
            )
            repository.insertSubscription(sub)
        }
    }

    fun updateSubscription(subscription: SubscriptionEntity) {
        viewModelScope.launch {
            repository.updateSubscription(subscription)
        }
    }

    fun toggleSubscriptionActive(subscription: SubscriptionEntity) {
        viewModelScope.launch {
            repository.updateSubscription(subscription.copy(isActive = !subscription.isActive))
        }
    }

    fun deleteSubscription(subscription: SubscriptionEntity) {
        viewModelScope.launch {
            repository.deleteSubscription(subscription)
        }
    }

    // Cash-in-Hand Wallet Operations
    private fun refreshCashInHandState() {
        val app = getApplication<Application>()
        _cashInHandBalance.value = UserSettingsManager.getCashInHandBalance(app)
        _rawCashInHandBalance.value = UserSettingsManager.getRawCashInHandBalance(app)
        _cashWalletCapacity.value = UserSettingsManager.getCashWalletCapacity(app)
    }

    fun setCashInHandBalance(amount: Double) {
        val valid = kotlin.math.round(amount.coerceAtLeast(0.0) * 100.0) / 100.0
        UserSettingsManager.setCashInHandBalance(getApplication(), valid)
        refreshCashInHandState()
    }

    fun adjustCashInHand(delta: Double, isTopUp: Boolean = false) {
        UserSettingsManager.adjustCashInHandBalance(getApplication(), delta, isTopUp = isTopUp)
        refreshCashInHandState()
    }

    fun promptAtmWithdrawal(amount: Double) {
        _atmWithdrawalPrompt.value = amount
    }

    fun confirmAtmWithdrawal(amount: Double) {
        adjustCashInHand(amount, isTopUp = true)
        UserSettingsManager.setLastAtmWithdrawal(getApplication(), amount)
        _atmWithdrawalPrompt.value = null
    }

    fun dismissAtmWithdrawal() {
        _atmWithdrawalPrompt.value = null
    }

    fun clearAllTransactions() {
        viewModelScope.launch {
            // FIX: Refund any active cash expenses being deleted so Cash-in-Hand returns to its pre-expense balance
            val cashToRestore = allExpenses.value
                .filter { it.isCash && it.type == "EXPENSE" }
                .sumOf { it.amount }
            repository.clearAllExpenses()
            if (cashToRestore > 0.0) {
                adjustCashInHand(cashToRestore)
            }
            _inAppDetectedPayment.value = null
            safeUpdateWidgets()
        }
    }

    fun updateThemeMode(mode: String) {
        val app = getApplication<Application>()
        UserSettingsManager.setThemeMode(app, mode)
        _themeMode.value = mode
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        val app = getApplication<Application>()
        UserSettingsManager.setBiometricLockEnabled(app, enabled)
        _isBiometricLockEnabled.value = enabled
        if (!enabled) {
            _isAppLocked.value = false
        }
    }

    fun unlockApp() {
        _isAppLocked.value = false
    }

    fun lockApp() {
        if (_isBiometricLockEnabled.value) {
            _isAppLocked.value = true
        }
    }

    fun resetBudgetsToDefault() {
        viewModelScope.launch {
            val currentOverall = overallBudget.value
            repository.resetBudgetsToDefault(if (currentOverall > 0) currentOverall else 25000.0)
        }
    }

    /**
     * Exports stored expenses into a standard RFC-4180 CSV file off the main thread and opens the external share sheet.
     */
    fun exportToCsv(
        context: Context,
        expensesToExport: List<ExpenseEntity> = allExpenses.value,
        chooserTitle: String = "Export All Expenses (CSV)",
        onComplete: ((Boolean, String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            try {
                val currency = currencySymbol.value
                val file = withContext(Dispatchers.IO) {
                    com.example.util.ReportExporter.exportAllExpensesRawCsv(
                        context = context,
                        expenses = expensesToExport,
                        currencySymbol = currency
                    )
                }
                com.example.util.ReportExporter.shareReportFile(
                    context = context,
                    file = file,
                    mimeType = "text/csv",
                    chooserTitle = chooserTitle
                )
                onComplete?.invoke(true, "Exported ${expensesToExport.size} records to ${file.name}")
            } catch (e: Exception) {
                android.util.Log.e("ExpenseViewModel", "CSV export error: ${e.message}")
                onComplete?.invoke(false, e.localizedMessage ?: "Failed to export CSV")
            }
        }
    }

    /**
     * Saves all stored expenses as a standard CSV file directly to a user-selected document Uri
     * (via ActivityResultContracts.CreateDocument) on Dispatchers.IO.
     */
    fun saveAllExpensesCsvToUri(
        uri: android.net.Uri,
        expensesToExport: List<ExpenseEntity> = allExpenses.value,
        onComplete: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val currency = currencySymbol.value
            val result = withContext(Dispatchers.IO) {
                com.example.util.ReportExporter.exportRawCsvToUri(
                    context = getApplication(),
                    uri = uri,
                    expenses = expensesToExport,
                    currencySymbol = currency
                )
            }
            if (result.isSuccess) {
                val count = result.getOrDefault(expensesToExport.size)
                onComplete(true, "Saved $count expense records to CSV file")
            } else {
                val err = result.exceptionOrNull()?.localizedMessage ?: "Failed to save CSV file"
                onComplete(false, err)
            }
        }
    }

    /**
     * Exports a custom-filtered list of expenses (e.g. from date to date)
     * as an Excel-compatible CSV statement off the main thread.
     */
    fun exportFilteredToCsv(
        context: Context,
        label: String,
        expenses: List<ExpenseEntity>,
        onSuccess: ((java.io.File) -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            try {
                val currency = currencySymbol.value
                val name = userName.value
                val cleanLabel = label.ifBlank { "Custom_Range" }
                val file = withContext(Dispatchers.IO) {
                    com.example.util.ReportExporter.exportMonthlyReportCsv(
                        context = context,
                        monthLabel = cleanLabel,
                        expenses = expenses,
                        currencySymbol = currency,
                        userName = name
                    )
                }
                onSuccess?.invoke(file)
            } catch (e: Exception) {
                onError?.invoke(e.localizedMessage ?: "Failed to generate Excel/CSV statement")
            }
        }
    }

    /**
     * Creates a full JSON snapshot of all expenses and budgets in the device's internal storage on Dispatchers.IO.
     */
    fun backupToDeviceStorage(onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val expenses = allExpenses.value
                val result = withContext(Dispatchers.IO) {
                    val budgets = repository.allBudgetsSync()
                    LocalDeviceStorageManager.createLocalDeviceBackup(
                        getApplication(),
                        expenses,
                        budgets
                    )
                }
                if (result.isSuccess) {
                    val file = result.getOrNull()
                    onComplete(true, "Backup saved to device: ${file?.name ?: "Success"} (${expenses.size} records)")
                } else {
                    val err = result.exceptionOrNull()?.localizedMessage ?: "Device storage backup failed"
                    onComplete(false, err)
                }
            } catch (e: Exception) {
                onComplete(false, e.localizedMessage ?: "Device backup failed")
            }
        }
    }

    /**
     * Restores expenses and budgets from a local JSON backup file selected on device on Dispatchers.IO.
     */
    fun restoreFromDeviceStorage(uri: Uri, onComplete: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    LocalDeviceStorageManager.parseBackupFile(getApplication(), uri)
                }
                if (result.isSuccess) {
                    val (expenses, budgets) = result.getOrNull() ?: Pair(emptyList(), emptyList())
                    if (expenses.isEmpty() && budgets.isEmpty()) {
                        onComplete(false, "No valid records found in backup file")
                    } else {
                        withContext(Dispatchers.IO) {
                            for (exp in expenses) {
                                repository.insertExpense(exp)
                            }
                            for (b in budgets) {
                                repository.insertOrUpdateBudget(b)
                            }
                        }
                        safeUpdateWidgets()
                        onComplete(true, "Successfully restored ${expenses.size} transactions and ${budgets.size} budgets from device storage")
                    }
                } else {
                    val err = result.exceptionOrNull()?.localizedMessage ?: "Failed to read backup file"
                    onComplete(false, err)
                }
            } catch (e: Exception) {
                onComplete(false, e.localizedMessage ?: "Restore failed")
            }
        }
    }
}

class ExpenseViewModelFactory(
    private val application: Application,
    private val repository: ExpenseRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ExpenseViewModel::class.java)) {
            return ExpenseViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
