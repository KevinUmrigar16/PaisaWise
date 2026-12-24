package com.example.data.local

import android.content.Context
import android.content.SharedPreferences

object UserSettingsManager {

    private const val PREFS_NAME = "paisawise_user_settings"
    private const val LEGACY_PREFS_NAME = "spendpulse_user_settings"

    private const val KEY_USER_NAME = "key_user_name"
    private const val KEY_USER_EMAIL = "key_user_email"
    private const val KEY_USER_PHONE = "key_user_phone"
    private const val KEY_USER_BIO = "key_user_bio"
    private const val KEY_USER_UPI_ID = "key_user_upi_id"
    private const val KEY_CURRENCY_SYMBOL = "key_currency_symbol"
    private const val KEY_MONTHLY_INCOME = "key_monthly_income"
    private const val KEY_PRIMARY_PAYMENT_METHOD = "key_primary_payment_method"
    private const val KEY_CLEARED_INITIAL_DUMMY_V2 = "key_cleared_initial_dummy_v2"
    private const val KEY_NOTIFICATION_POPUP = "key_notification_popup"
    private const val KEY_THEME_MODE = "key_theme_mode"
    private const val KEY_AUTO_DETECT_EXPENSE = "key_auto_detect_expense"
    private const val KEY_READ_ONLY_BANK_SMS = "key_read_only_bank_sms"
    private const val KEY_EMAIL_ALERTS_ENABLED = "key_email_alerts_enabled"
    private const val KEY_EMAIL_ALERT_MODE = "key_email_alert_mode"
    private const val KEY_EMAIL_ALERT_MAX_AMOUNT = "key_email_alert_max_amount"
    private const val KEY_USER_PERSONA = "key_user_persona"
    private const val KEY_SAVINGS_TARGET_PERCENT = "key_savings_target_percent"
    private const val KEY_DEFAULT_CATEGORY = "key_default_category"
    private const val KEY_WEEK_START_DAY = "key_week_start_day"
    private const val KEY_SHOW_DECIMALS = "key_show_decimals"
    private const val KEY_HAPTIC_FEEDBACK = "key_haptic_feedback"
    private const val KEY_HIGH_VALUE_ALERT_ENABLED = "key_high_value_alert_enabled"
    private const val KEY_HIGH_VALUE_THRESHOLD = "key_high_value_threshold"
    private const val KEY_BUDGET_80_PERCENT_ALERT = "key_budget_80_percent_alert"
    private const val KEY_CASH_IN_HAND_BALANCE = "key_cash_in_hand_balance"
    private const val KEY_RAW_CASH_IN_HAND_BALANCE = "key_raw_cash_in_hand_balance"
    private const val KEY_CASH_WALLET_CAPACITY = "key_cash_wallet_capacity"
    private const val KEY_LAST_ATM_WITHDRAWAL_AMOUNT = "key_last_atm_withdrawal_amount"
    private const val KEY_LAST_ATM_WITHDRAWAL_TIME = "key_last_atm_withdrawal_time"
    private const val KEY_SAFE_SPEND_MORNING_BRIEFING = "key_safe_spend_morning_briefing"
    private const val KEY_BIOMETRIC_LOCK_ENABLED = "key_biometric_lock_enabled"
    private const val KEY_APP_PIN = "key_app_pin"
    private const val KEY_APP_ROLE = "key_app_role"
    private const val KEY_HAS_COMPLETED_ROLE_ONBOARDING = "key_has_completed_role_onboarding"
    private const val KEY_LAST_BUDGET_CYCLE_MONTH = "key_last_budget_cycle_month"

    const val THEME_SYSTEM = "SYSTEM"
    const val THEME_LIGHT = "LIGHT"
    const val THEME_DARK = "DARK"

    private fun getPrefs(context: Context): SharedPreferences {
        val current = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        // Auto-migrate legacy preferences if existing
        val legacy = context.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)
        if (legacy.all.isNotEmpty() && current.all.isEmpty()) {
            val editor = current.edit()
            legacy.all.forEach { (key, value) ->
                when (value) {
                    is String -> editor.putString(key, value)
                    is Boolean -> editor.putBoolean(key, value)
                    is Float -> editor.putFloat(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                }
            }
            editor.apply()
        }
        return current
    }

    fun getUserName(context: Context): String {
        return getPrefs(context).getString(KEY_USER_NAME, "User") ?: "User"
    }

    fun setUserName(context: Context, name: String) {
        getPrefs(context).edit().putString(KEY_USER_NAME, name.trim()).apply()
    }

    fun getUserEmail(context: Context): String {
        return getPrefs(context).getString(KEY_USER_EMAIL, "") ?: ""
    }

    fun setUserEmail(context: Context, email: String) {
        getPrefs(context).edit().putString(KEY_USER_EMAIL, email.trim()).apply()
    }

    fun getUserPhone(context: Context): String {
        return getPrefs(context).getString(KEY_USER_PHONE, "") ?: ""
    }

    fun setUserPhone(context: Context, phone: String) {
        getPrefs(context).edit().putString(KEY_USER_PHONE, phone.trim()).apply()
    }

    fun getUserBio(context: Context): String {
        return getPrefs(context).getString(KEY_USER_BIO, "") ?: ""
    }

    fun setUserBio(context: Context, bio: String) {
        getPrefs(context).edit().putString(KEY_USER_BIO, bio.trim()).apply()
    }

    fun getUserUpiId(context: Context): String {
        return getPrefs(context).getString(KEY_USER_UPI_ID, "") ?: ""
    }

    fun setUserUpiId(context: Context, upiId: String) {
        getPrefs(context).edit().putString(KEY_USER_UPI_ID, upiId.trim()).apply()
    }

    fun getCurrencySymbol(context: Context): String {
        return getPrefs(context).getString(KEY_CURRENCY_SYMBOL, "₹") ?: "₹"
    }

    fun setCurrencySymbol(context: Context, symbol: String) {
        getPrefs(context).edit().putString(KEY_CURRENCY_SYMBOL, symbol).apply()
    }

    fun getMonthlyIncome(context: Context): Double {
        return getPrefs(context).getFloat(KEY_MONTHLY_INCOME, 0.0f).toDouble()
    }

    fun setMonthlyIncome(context: Context, income: Double) {
        getPrefs(context).edit().putFloat(KEY_MONTHLY_INCOME, income.toFloat()).apply()
    }

    fun getPrimaryPaymentMethod(context: Context): String {
        return getPrefs(context).getString(KEY_PRIMARY_PAYMENT_METHOD, "UPI") ?: "UPI"
    }

    fun setPrimaryPaymentMethod(context: Context, method: String) {
        getPrefs(context).edit().putString(KEY_PRIMARY_PAYMENT_METHOD, method).apply()
    }

    fun getUserPersona(context: Context): String {
        return getPrefs(context).getString(KEY_USER_PERSONA, "Salaried Professional") ?: "Salaried Professional"
    }

    fun setUserPersona(context: Context, persona: String) {
        val mappedRole = com.example.model.AppRole.fromPersona(persona)
        getPrefs(context).edit()
            .putString(KEY_USER_PERSONA, persona)
            .putString(KEY_APP_ROLE, mappedRole.storageKey)
            .apply()
    }

    fun getAppRole(context: Context): com.example.model.AppRole {
        val prefs = getPrefs(context)
        val stored = prefs.getString(KEY_APP_ROLE, null)
        return if (!stored.isNullOrBlank()) {
            com.example.model.AppRole.fromStorageKey(stored)
        } else {
            com.example.model.AppRole.fromPersona(getUserPersona(context))
        }
    }

    fun setAppRole(context: Context, role: com.example.model.AppRole) {
        getPrefs(context).edit()
            .putString(KEY_APP_ROLE, role.storageKey)
            .putString(KEY_USER_PERSONA, role.defaultPersonaLabel)
            .apply()
    }

    fun hasCompletedRoleOnboarding(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_HAS_COMPLETED_ROLE_ONBOARDING, false)
    }

    fun setCompletedRoleOnboarding(context: Context, completed: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_HAS_COMPLETED_ROLE_ONBOARDING, completed).apply()
    }

    fun getLastBudgetCycleMonth(context: Context): String {
        return getPrefs(context).getString(KEY_LAST_BUDGET_CYCLE_MONTH, "") ?: ""
    }

    fun setLastBudgetCycleMonth(context: Context, cycleKey: String) {
        getPrefs(context).edit().putString(KEY_LAST_BUDGET_CYCLE_MONTH, cycleKey).apply()
    }

    fun getSavingsTargetPercent(context: Context): Int {
        return getPrefs(context).getInt(KEY_SAVINGS_TARGET_PERCENT, 20)
    }

    fun setSavingsTargetPercent(context: Context, percent: Int) {
        getPrefs(context).edit().putInt(KEY_SAVINGS_TARGET_PERCENT, percent.coerceIn(5, 75)).apply()
    }

    fun getDefaultCategory(context: Context): String {
        return getPrefs(context).getString(KEY_DEFAULT_CATEGORY, "Food & Dining") ?: "Food & Dining"
    }

    fun setDefaultCategory(context: Context, category: String) {
        getPrefs(context).edit().putString(KEY_DEFAULT_CATEGORY, category).apply()
    }

    fun getWeekStartDay(context: Context): String {
        return getPrefs(context).getString(KEY_WEEK_START_DAY, "Monday") ?: "Monday"
    }

    fun setWeekStartDay(context: Context, day: String) {
        getPrefs(context).edit().putString(KEY_WEEK_START_DAY, day).apply()
    }

    fun isShowDecimalsEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_SHOW_DECIMALS, false)
    }

    fun setShowDecimalsEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_SHOW_DECIMALS, enabled).apply()
    }

    fun isHapticFeedbackEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_HAPTIC_FEEDBACK, true)
    }

    fun setHapticFeedbackEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_HAPTIC_FEEDBACK, enabled).apply()
    }

    fun isHighValueAlertEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_HIGH_VALUE_ALERT_ENABLED, true)
    }

    fun setHighValueAlertEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_HIGH_VALUE_ALERT_ENABLED, enabled).apply()
    }

    fun getHighValueAlertThreshold(context: Context): Double {
        return getPrefs(context).getFloat(KEY_HIGH_VALUE_THRESHOLD, 2000.0f).toDouble()
    }

    fun setHighValueAlertThreshold(context: Context, amount: Double) {
        getPrefs(context).edit().putFloat(KEY_HIGH_VALUE_THRESHOLD, amount.toFloat()).apply()
    }

    fun isBudget80PercentAlertEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_BUDGET_80_PERCENT_ALERT, true)
    }

    fun setBudget80PercentAlertEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_BUDGET_80_PERCENT_ALERT, enabled).apply()
    }

    fun isNotificationPopupEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_NOTIFICATION_POPUP, true)
    }

    fun setNotificationPopupEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_NOTIFICATION_POPUP, enabled).apply()
    }

    fun hasClearedInitialDummyData(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_CLEARED_INITIAL_DUMMY_V2, false)
    }

    fun setClearedInitialDummyData(context: Context, cleared: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_CLEARED_INITIAL_DUMMY_V2, cleared).apply()
    }

    fun getThemeMode(context: Context): String {
        return getPrefs(context).getString(KEY_THEME_MODE, THEME_SYSTEM) ?: THEME_SYSTEM
    }

    fun setThemeMode(context: Context, mode: String) {
        getPrefs(context).edit().putString(KEY_THEME_MODE, mode).apply()
    }

    fun isAutoExpenseDetectionEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_AUTO_DETECT_EXPENSE, true)
    }

    fun setAutoExpenseDetectionEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_AUTO_DETECT_EXPENSE, enabled).apply()
    }

    fun isReadOnlyBankSmsEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_READ_ONLY_BANK_SMS, true)
    }

    fun setReadOnlyBankSmsEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_READ_ONLY_BANK_SMS, enabled).apply()
    }

    fun isEmailAlertsEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_EMAIL_ALERTS_ENABLED, false)
    }

    fun setEmailAlertsEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_EMAIL_ALERTS_ENABLED, enabled).apply()
    }

    fun getEmailAlertMode(context: Context): com.example.model.EmailAlertMode {
        val stored = getPrefs(context).getString(KEY_EMAIL_ALERT_MODE, com.example.model.EmailAlertMode.UP_TO_500_DEBITS.storageKey)
        return com.example.model.EmailAlertMode.fromStorageKey(stored)
    }

    fun setEmailAlertMode(context: Context, mode: com.example.model.EmailAlertMode) {
        getPrefs(context).edit().putString(KEY_EMAIL_ALERT_MODE, mode.storageKey).apply()
    }

    fun getEmailAlertMaxAmount(context: Context): Double {
        val value = getPrefs(context).getFloat(
            KEY_EMAIL_ALERT_MAX_AMOUNT,
            com.example.model.EmailAlertMode.DEFAULT_EMAIL_THRESHOLD.toFloat()
        ).toDouble()
        return if (value.isFinite() && value > 0.0) value else com.example.model.EmailAlertMode.DEFAULT_EMAIL_THRESHOLD
    }

    fun setEmailAlertMaxAmount(context: Context, amount: Double) {
        val sanitized = if (amount.isFinite() && amount > 0.0) {
            amount.coerceIn(1.0, 99_999_999.0)
        } else {
            com.example.model.EmailAlertMode.DEFAULT_EMAIL_THRESHOLD
        }
        getPrefs(context).edit().putFloat(KEY_EMAIL_ALERT_MAX_AMOUNT, sanitized.toFloat()).apply()
    }

    // FIX: Track raw unclamped cash ledger balance alongside display balance & wallet capacity
    // so deleting or editing a cash expense always restores the exact pre-expense wallet amount
    fun getRawCashInHandBalance(context: Context): Double {
        val prefs = getPrefs(context)
        return if (prefs.contains(KEY_RAW_CASH_IN_HAND_BALANCE)) {
            kotlin.math.round(prefs.getFloat(KEY_RAW_CASH_IN_HAND_BALANCE, 2500f).toDouble() * 100.0) / 100.0
        } else {
            kotlin.math.round(prefs.getFloat(KEY_CASH_IN_HAND_BALANCE, 2500f).toDouble() * 100.0) / 100.0
        }
    }

    fun getCashInHandBalance(context: Context): Double {
        return getRawCashInHandBalance(context).coerceAtLeast(0.0)
    }

    fun getCashWalletCapacity(context: Context): Double {
        val prefs = getPrefs(context)
        val display = getCashInHandBalance(context)
        val storedCapacity = if (prefs.contains(KEY_CASH_WALLET_CAPACITY)) {
            kotlin.math.round(prefs.getFloat(KEY_CASH_WALLET_CAPACITY, 2500f).toDouble() * 100.0) / 100.0
        } else {
            display.coerceAtLeast(2500.0)
        }
        return kotlin.math.max(storedCapacity, display).coerceAtLeast(0.0)
    }

    fun setCashInHandBalance(context: Context, balance: Double) {
        val sanitized = kotlin.math.round(balance.coerceAtLeast(0.0) * 100.0) / 100.0
        getPrefs(context).edit()
            .putFloat(KEY_CASH_IN_HAND_BALANCE, sanitized.toFloat())
            .putFloat(KEY_RAW_CASH_IN_HAND_BALANCE, sanitized.toFloat())
            .putFloat(KEY_CASH_WALLET_CAPACITY, sanitized.toFloat())
            .apply()
    }

    data class CashWalletState(
        val rawBalance: Double,
        val displayBalance: Double,
        val capacity: Double
    )

    fun computeAdjustedCashState(
        currentRaw: Double,
        currentCapacity: Double,
        delta: Double,
        isTopUp: Boolean = false
    ): CashWalletState {
        val updatedRaw = kotlin.math.round((currentRaw + delta) * 100.0) / 100.0
        val updatedDisplay = updatedRaw.coerceAtLeast(0.0)
        val updatedCapacity = if (isTopUp && delta > 0) {
            kotlin.math.max(currentCapacity + delta, updatedDisplay)
        } else {
            kotlin.math.max(currentCapacity, updatedDisplay)
        }
        return CashWalletState(
            rawBalance = updatedRaw,
            displayBalance = updatedDisplay,
            capacity = kotlin.math.round(updatedCapacity * 100.0) / 100.0
        )
    }

    fun adjustCashInHandBalance(context: Context, delta: Double, isTopUp: Boolean = false): Double {
        val state = computeAdjustedCashState(
            currentRaw = getRawCashInHandBalance(context),
            currentCapacity = getCashWalletCapacity(context),
            delta = delta,
            isTopUp = isTopUp
        )
        getPrefs(context).edit()
            .putFloat(KEY_RAW_CASH_IN_HAND_BALANCE, state.rawBalance.toFloat())
            .putFloat(KEY_CASH_IN_HAND_BALANCE, state.displayBalance.toFloat())
            .putFloat(KEY_CASH_WALLET_CAPACITY, state.capacity.toFloat())
            .apply()
        return state.displayBalance
    }

    fun getLastAtmWithdrawalAmount(context: Context): Double {
        return getPrefs(context).getFloat(KEY_LAST_ATM_WITHDRAWAL_AMOUNT, 0f).toDouble()
    }

    fun setLastAtmWithdrawal(context: Context, amount: Double, timestamp: Long = System.currentTimeMillis()) {
        getPrefs(context).edit()
            .putFloat(KEY_LAST_ATM_WITHDRAWAL_AMOUNT, amount.toFloat())
            .putLong(KEY_LAST_ATM_WITHDRAWAL_TIME, timestamp)
            .apply()
    }

    fun isSafeSpendMorningBriefingEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_SAFE_SPEND_MORNING_BRIEFING, true)
    }

    fun setSafeSpendMorningBriefingEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_SAFE_SPEND_MORNING_BRIEFING, enabled).apply()
    }

    fun isBiometricLockEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_BIOMETRIC_LOCK_ENABLED, false)
    }

    fun setBiometricLockEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_BIOMETRIC_LOCK_ENABLED, enabled).apply()
    }

    fun getAppPin(context: Context): String {
        return getPrefs(context).getString(KEY_APP_PIN, "") ?: ""
    }

    fun setAppPin(context: Context, pin: String) {
        getPrefs(context).edit().putString(KEY_APP_PIN, pin).apply()
    }
}
