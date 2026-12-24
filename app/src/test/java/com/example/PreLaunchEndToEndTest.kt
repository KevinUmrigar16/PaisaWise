package com.example

import com.example.data.local.AutoTagRuleEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.SubscriptionEntity
import com.example.data.local.UserSettingsManager
import com.example.model.DefaultCategories
import com.example.model.PaymentMethod
import com.example.ui.components.sanitizeExpenseAmountInput
import com.example.util.AutoTagEngine
import com.example.util.RecurringDetectionEngine
import com.example.util.ReportExporter
import com.example.util.SafeSpendStatus
import com.example.util.SafeToSpendEngine
import com.example.util.SpendingHealthEngine
import com.example.util.SpendingHealthTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import kotlin.math.round

/**
 * Comprehensive Pre-Launch End-to-End Automated Test Suite for PaisaWise.
 * Validates financial engines, wallet ledger math, auto-tag rules, recurring detection,
 * input sanitization, category normalization, and RFC-4180 CSV export under edge cases.
 */
class PreLaunchEndToEndTest {

    // =========================================================================
    // 1. SAFE-TO-SPEND ENGINE (Daily Allowance, Subscriptions & Edge Cases)
    // =========================================================================

    @Test
    fun safeToSpend_comfortableCarefulAndOverBudgetTransitions() {
        // Fixed date: 15th of a 30-day month (April 15 -> 16 days remaining including today)
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.APRIL, 15, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val fixedNow = cal.timeInMillis

        // Budget ₹32,000, spent ₹16,000 -> ₹16,000 left across 16 days = ₹1,000/day
        val comfortable = SafeToSpendEngine.calculate(
            overallMonthlyBudget = 32000.0,
            monthTotalSpent = 16000.0,
            todaySpent = 500.0, // 50% of ₹1,000 -> COMFORTABLE
            activeSubscriptions = emptyList(),
            currentTimeMillis = fixedNow
        )
        assertEquals(16, comfortable.daysRemainingInMonth)
        assertEquals(1000.0, comfortable.dailyAllowance, 0.01)
        assertEquals(500.0, comfortable.remainingToday, 0.01)
        assertEquals(SafeSpendStatus.COMFORTABLE, comfortable.status)

        val careful = SafeToSpendEngine.calculate(
            overallMonthlyBudget = 32000.0,
            monthTotalSpent = 16000.0,
            todaySpent = 800.0, // 80% of ₹1,000 -> CAREFUL
            activeSubscriptions = emptyList(),
            currentTimeMillis = fixedNow
        )
        assertEquals(SafeSpendStatus.CAREFUL, careful.status)
        assertEquals(200.0, careful.remainingToday, 0.01)

        val overDaily = SafeToSpendEngine.calculate(
            overallMonthlyBudget = 32000.0,
            monthTotalSpent = 16000.0,
            todaySpent = 1250.0, // > ₹1,000 -> OVER_BUDGET
            activeSubscriptions = emptyList(),
            currentTimeMillis = fixedNow
        )
        assertEquals(SafeSpendStatus.OVER_BUDGET, overDaily.status)
        assertEquals(0.0, overDaily.remainingToday, 0.01)
    }

    @Test
    fun safeToSpend_deductsUpcomingActiveSubscriptionsInCurrentMonthOnly() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.APRIL, 21, 9, 0, 0) // 10 days remaining (21..30)
            set(Calendar.MILLISECOND, 0)
        }
        val fixedNow = cal.timeInMillis
        val dueIn3Days = fixedNow + 3L * 24 * 3600 * 1000L
        val dueNextMonth = fixedNow + 20L * 24 * 3600 * 1000L

        val subs = listOf(
            SubscriptionEntity(
                merchantTitle = "Netflix",
                amount = 1000.0,
                nextDueDate = dueIn3Days,
                isActive = true
            ),
            SubscriptionEntity(
                merchantTitle = "Paused Gym",
                amount = 2000.0,
                nextDueDate = dueIn3Days,
                isActive = false
            ),
            SubscriptionEntity(
                merchantTitle = "Next Month Broadband",
                amount = 1500.0,
                nextDueDate = dueNextMonth,
                isActive = true
            )
        )

        // Remaining budget ₹11,000 - ₹1,000 active bill this month = ₹10,000 / 10 days = ₹1,000/day
        val calc = SafeToSpendEngine.calculate(
            overallMonthlyBudget = 20000.0,
            monthTotalSpent = 9000.0,
            todaySpent = 0.0,
            activeSubscriptions = subs,
            currentTimeMillis = fixedNow
        )
        assertEquals(1000.0, calc.upcomingBillsThisMonth, 0.01)
        assertEquals(1000.0, calc.dailyAllowance, 0.01)
        assertEquals(SafeSpendStatus.COMFORTABLE, calc.status)
    }

    @Test
    fun safeToSpend_zeroOrExceededBudgetNeverProducesNaNOrNegative() {
        val zeroBudget = SafeToSpendEngine.calculate(
            overallMonthlyBudget = 0.0,
            monthTotalSpent = 0.0,
            todaySpent = 0.0,
            activeSubscriptions = emptyList()
        )
        assertFalse(zeroBudget.dailyAllowance.isNaN())
        assertEquals(0.0, zeroBudget.dailyAllowance, 0.01)
        assertEquals(SafeSpendStatus.OVER_BUDGET, zeroBudget.status)

        val exceededMonthly = SafeToSpendEngine.calculate(
            overallMonthlyBudget = 10000.0,
            monthTotalSpent = 14500.0,
            todaySpent = 200.0,
            activeSubscriptions = emptyList()
        )
        assertEquals(0.0, exceededMonthly.remainingMonthlyBudget, 0.01)
        assertEquals(0.0, exceededMonthly.dailyAllowance, 0.01)
        assertEquals(SafeSpendStatus.OVER_BUDGET, exceededMonthly.status)
    }

    // =========================================================================
    // 2. SPENDING HEALTH SCORE ENGINE (Clamping, 50/30/20 & Boundary Safety)
    // =========================================================================

    @Test
    fun spendingHealth_emptyLedgerProducesSafeHealthyScore() {
        val score = SpendingHealthEngine.calculate(
            overallMonthlyBudget = 30000.0,
            monthTotalSpent = 0.0,
            todaySpent = 0.0,
            monthlyIncome = 60000.0,
            savingsTargetPercent = 20,
            allExpenses = emptyList(),
            activeSubscriptions = emptyList()
        )
        assertTrue("Score must be within 15..99", score.score in 15..99)
        assertEquals(SpendingHealthTier.EXCELLENT, score.tier)
        assertEquals("General", score.topSpendingCategory)
        assertTrue(score.needsPct >= 0 && score.wantsPct >= 0 && score.savingsPct >= 0)
    }

    @Test
    fun spendingHealth_extremeOverspendAndHeavySubscriptionsStayClamped() {
        val now = System.currentTimeMillis()
        val expenses = listOf(
            ExpenseEntity(title = "Luxury Mall", amount = 45000.0, type = "EXPENSE", category = "Shopping", paymentMethod = "GPAY", timestamp = now),
            ExpenseEntity(title = "Concert", amount = 15000.0, type = "EXPENSE", category = "Entertainment", paymentMethod = "GPAY", timestamp = now)
        )
        val subs = listOf(
            SubscriptionEntity(merchantTitle = "Annual Suite", amount = 120000.0, billingCycle = "YEARLY", isActive = true),
            SubscriptionEntity(merchantTitle = "Weekly Club", amount = 2000.0, billingCycle = "WEEKLY", isActive = true),
            SubscriptionEntity(merchantTitle = "Quarterly Box", amount = 9000.0, billingCycle = "QUARTERLY", isActive = true)
        )
        val score = SpendingHealthEngine.calculate(
            overallMonthlyBudget = 20000.0,
            monthTotalSpent = 60000.0,
            todaySpent = 25000.0,
            monthlyIncome = 0.0,
            savingsTargetPercent = 30,
            allExpenses = expenses,
            activeSubscriptions = subs
        )
        assertTrue("Score must never go below 15 or above 99", score.score in 15..99)
        assertEquals("Shopping", score.topSpendingCategory)
        assertEquals(SpendingHealthTier.ATTENTION, score.tier)
    }

    // =========================================================================
    // 3. AUTO-TAG RULES ENGINE
    // =========================================================================

    @Test
    fun autoTagEngine_matchesPresetRulesAndRespectsMatchFieldAndEnabledFlag() {
        val presetEval = AutoTagEngine.evaluate(
            title = "Uber Premier Ride to Airport",
            note = "",
            activeRules = AutoTagEngine.PRESET_DEFAULT_RULES
        )
        assertEquals("Cabs & Commute", presetEval.matchedRuleName)
        assertEquals("Transportation", presetEval.suggestedCategory)
        assertTrue(presetEval.tags.contains("Work"))
        assertTrue(presetEval.tags.contains("Reimbursable"))

        // Verify NOTE-only and disabled rules
        val customRules = listOf(
            AutoTagRuleEntity(
                ruleName = "Disabled Rule",
                keyword = "coffee",
                matchField = "TITLE",
                assignedCategory = "Food & Dining",
                assignedTags = "ShouldNotMatch",
                isEnabled = false
            ),
            AutoTagRuleEntity(
                ruleName = "Client Dinner Note Rule",
                keyword = "client offsite",
                matchField = "NOTE",
                assignedCategory = "Food & Dining",
                assignedTags = "Reimbursable, TaxDeductible",
                isEnabled = true
            )
        )

        val noteMatch = AutoTagEngine.evaluate(
            title = "Coffee House",
            note = "Team lunch for Client Offsite",
            activeRules = customRules
        )
        assertEquals("Client Dinner Note Rule", noteMatch.matchedRuleName)
        assertFalse("Disabled rule tags must not be added", noteMatch.tags.contains("ShouldNotMatch"))
        assertTrue(noteMatch.tags.contains("Reimbursable"))
        assertTrue(noteMatch.tags.contains("TaxDeductible"))

        val noMatch = AutoTagEngine.evaluate(
            title = "Local Kirana",
            note = "Milk & bread",
            activeRules = customRules
        )
        assertNull(noMatch.matchedRuleName)
        assertTrue(noMatch.tags.isEmpty())
    }

    // =========================================================================
    // 4. RECURRING SUBSCRIPTION DETECTION ENGINE
    // =========================================================================

    @Test
    fun recurringDetection_detectsMonthlyAndWeeklyAndSkipsExistingSubscriptions() {
        val dayMs = 24L * 3600L * 1000L
        val now = 1775000000000L

        val expenses = listOf(
            // Netflix monthly (3 occurrences, 30 days apart)
            ExpenseEntity(title = "Netflix.com", amount = 649.0, type = "EXPENSE", category = "Entertainment", paymentMethod = "GPAY", timestamp = now - 65 * dayMs),
            ExpenseEntity(title = "Netflix India", amount = 649.0, type = "EXPENSE", category = "Entertainment", paymentMethod = "GPAY", timestamp = now - 35 * dayMs),
            ExpenseEntity(title = "Netflix Streaming", amount = 649.0, type = "EXPENSE", category = "Entertainment", paymentMethod = "GPAY", timestamp = now - 5 * dayMs),

            // Already tracked Spotify -> must be skipped
            ExpenseEntity(title = "Spotify India", amount = 119.0, type = "EXPENSE", category = "Entertainment", paymentMethod = "GPAY", timestamp = now - 62 * dayMs),
            ExpenseEntity(title = "Spotify.com", amount = 119.0, type = "EXPENSE", category = "Entertainment", paymentMethod = "GPAY", timestamp = now - 32 * dayMs),

            // Weekly Milk delivery (2 occurrences, 7 days apart)
            ExpenseEntity(title = "Country Delight", amount = 350.0, type = "EXPENSE", category = "Groceries", paymentMethod = "GPAY", timestamp = now - 10 * dayMs),
            ExpenseEntity(title = "Country Delight", amount = 355.0, type = "EXPENSE", category = "Groceries", paymentMethod = "GPAY", timestamp = now - 3 * dayMs),

            // Income should never be flagged as recurring expense
            ExpenseEntity(title = "Acme Corp Payroll", amount = 75000.0, type = "INCOME", category = "Income & Salary", paymentMethod = "BANK_UPI", timestamp = now - 60 * dayMs),
            ExpenseEntity(title = "Acme Corp Payroll", amount = 75000.0, type = "INCOME", category = "Income & Salary", paymentMethod = "BANK_UPI", timestamp = now - 30 * dayMs),

            // Erratic amounts (> 8% variance) should not be flagged
            ExpenseEntity(title = "Swiggy", amount = 250.0, type = "EXPENSE", category = "Food & Dining", paymentMethod = "GPAY", timestamp = now - 35 * dayMs),
            ExpenseEntity(title = "Swiggy", amount = 950.0, type = "EXPENSE", category = "Food & Dining", paymentMethod = "GPAY", timestamp = now - 5 * dayMs)
        )

        val existingSubs = listOf(
            SubscriptionEntity(merchantTitle = "Spotify", amount = 119.0, billingCycle = "MONTHLY", isActive = true)
        )

        val detected = RecurringDetectionEngine.detect(
            expenses = expenses,
            existingSubscriptions = existingSubs,
            currentTimeMillis = now
        )

        assertEquals(2, detected.size)

        val netflix = detected.firstOrNull { it.merchantTitle.contains("Netflix", ignoreCase = true) }
        assertNotNull("Netflix should be detected as MONTHLY", netflix)
        assertEquals("MONTHLY", netflix!!.billingCycle)
        assertEquals(3, netflix.occurrencesCount)
        assertEquals(0.88f, netflix.confidence, 0.001f)
        assertTrue("Predicted next due date must be in the future", netflix.predictedNextDueDate >= now)

        val countryDelight = detected.firstOrNull { it.merchantTitle.contains("Country Delight", ignoreCase = true) }
        assertNotNull("Country Delight should be detected as WEEKLY", countryDelight)
        assertEquals("WEEKLY", countryDelight!!.billingCycle)
        assertEquals(2, countryDelight.occurrencesCount)
        assertTrue(countryDelight.predictedNextDueDate >= now)

        assertTrue("Already-tracked Spotify must not be duplicated", detected.none { it.merchantTitle.contains("Spotify", ignoreCase = true) })
    }

    // =========================================================================
    // 5. CASH-IN-HAND WALLET LEDGER & IEEE-754 PRECISION
    // =========================================================================

    @Test
    fun cashWalletLedger_multiStepSpendEditAtmTopUpAndDecimalRounding() {
        // Start with ₹1,000.00 wallet
        var state = UserSettingsManager.CashWalletState(rawBalance = 1000.0, displayBalance = 1000.0, capacity = 1000.0)

        // Spend ₹0.10 then ₹0.20 (tests IEEE-754 precision)
        state = UserSettingsManager.computeAdjustedCashState(state.rawBalance, state.capacity, delta = -0.10)
        state = UserSettingsManager.computeAdjustedCashState(state.rawBalance, state.capacity, delta = -0.20)
        assertEquals(999.70, state.rawBalance, 0.0001)
        assertEquals(999.70, state.displayBalance, 0.0001)

        // Edit expense upward by ₹1,200.00 -> goes negative in raw ledger (-200.30), display clamped to 0.00
        state = UserSettingsManager.computeAdjustedCashState(state.rawBalance, state.capacity, delta = -1200.0)
        assertEquals(-200.30, state.rawBalance, 0.0001)
        assertEquals(0.0, state.displayBalance, 0.0001)
        assertEquals(1000.0, state.capacity, 0.0001)

        // Delete the ₹1,200.00 expense -> exact restoration to ₹999.70
        state = UserSettingsManager.computeAdjustedCashState(state.rawBalance, state.capacity, delta = 1200.0)
        assertEquals(999.70, state.rawBalance, 0.0001)
        assertEquals(999.70, state.displayBalance, 0.0001)

        // ATM withdrawal top-up of ₹2,000.00 -> expands both balance and capacity
        state = UserSettingsManager.computeAdjustedCashState(state.rawBalance, state.capacity, delta = 2000.0, isTopUp = true)
        assertEquals(2999.70, state.rawBalance, 0.0001)
        assertEquals(2999.70, state.displayBalance, 0.0001)
        assertEquals(3000.0, state.capacity, 0.0001)
    }

    @Test
    fun ieee754RoundingAndCategoryPercentNormalization() {
        val amounts = listOf(0.1, 0.2, 19.99, 0.01)
        val roundedTotal = round(amounts.sum() * 100.0) / 100.0
        assertEquals(20.30, roundedTotal, 0.0001)

        // Category percentage normalization across 3 equal thirds must sum to exactly 1.0f
        val thirds = listOf(100.0, 100.0, 100.0)
        val total = thirds.sum()
        val rawPcts = thirds.map { (it / total).toFloat() }
        val diff = 1.0f - rawPcts.sumOf { it.toDouble() }.toFloat()
        val normalized = rawPcts.mapIndexed { i, p -> if (i == 0) (p + diff).coerceIn(0f, 1f) else p }
        assertEquals(1.0f, normalized.sum(), 0.0001f)
    }

    // =========================================================================
    // 6. INPUT SANITIZATION & CATEGORY ALIAS / MERCHANT GUESSING
    // =========================================================================

    @Test
    fun inputSanitizationAndCategoryResolution_edgeCases() {
        assertEquals("", sanitizeExpenseAmountInput(""))
        assertEquals("", sanitizeExpenseAmountInput("abc---₹₹₹"))
        assertEquals(".", sanitizeExpenseAmountInput("..."))
        assertEquals("0.50", sanitizeExpenseAmountInput("0.50999"))
        assertEquals("12345678.90", sanitizeExpenseAmountInput("1234567899.901"))

        assertEquals(DefaultCategories.FOOD, DefaultCategories.guessCategory("Swiggy Instamart Cafe"))
        assertEquals(DefaultCategories.GROCERIES, DefaultCategories.guessCategory("Blinkit Express"))
        assertEquals(DefaultCategories.TRANSPORT, DefaultCategories.guessCategory("Uber Auto"))
        assertEquals(DefaultCategories.INVESTMENT, DefaultCategories.guessCategory("Zerodha Coin SIP"))
        assertEquals(DefaultCategories.INCOME, DefaultCategories.findByName("Salary"))
        assertEquals(DefaultCategories.OTHER, DefaultCategories.findByName("Unknown Legacy Tag"))
        assertEquals(PaymentMethod.GPAY, PaymentMethod.fromCode("GPAY"))
        assertEquals(PaymentMethod.CASH, PaymentMethod.fromCode("CASH"))
    }

    // =========================================================================
    // 7. RFC-4180 CSV EXPORT EDGE CASES
    // =========================================================================

    @Test
    fun csvExport_handlesEmptyListMultilineNotesCommasQuotesAndSorting() {
        // Empty export must still have BOM + valid header
        val emptyCsv = ReportExporter.generateRawCsvContent(emptyList(), "₹")
        assertTrue(emptyCsv.startsWith("\uFEFF"))
        val emptyLines = emptyCsv.trim().lines()
        assertEquals(1, emptyLines.size)

        // Complex special characters & chronological descending sort
        val older = ExpenseEntity(
            id = 1L,
            title = "Cafe \"Brew\", Bandra",
            amount = 299.50,
            type = "EXPENSE",
            category = "Food & Dining",
            paymentMethod = "CASH",
            isCash = true,
            timestamp = 1727000000000L,
            note = "Line 1\nLine 2\r\nDone ☕",
            tags = "Work, Coffee"
        )
        val newer = ExpenseEntity(
            id = 2L,
            title = "Client Refund",
            amount = 1500.0,
            type = "CREDIT",
            category = "Income & Salary",
            paymentMethod = "BANK_UPI",
            isCash = false,
            timestamp = 1727100000000L,
            note = "Settled",
            tags = ""
        )

        val csv = ReportExporter.generateRawCsvContent(listOf(older, newer), "₹")
        assertTrue(csv.startsWith("\uFEFF"))
        // Newer transaction (id=2) must appear before older (id=1)
        val idxNewer = csv.indexOf("\n2,")
        val idxOlder = csv.indexOf("\n1,")
        assertTrue("CSV rows should be sorted newest-first", idxNewer in 1 until idxOlder)
        assertTrue("Quotes and commas in title must be RFC-4180 escaped", csv.contains("\"Cafe \"\"Brew\"\", Bandra\""))
        assertTrue("Multiline note must be quoted", csv.contains("\"Line 1\nLine 2\r\nDone ☕\""))
        assertTrue("Credit type normalized to INCOME with + sign", csv.contains(",INCOME,") && csv.contains(",+1500.00,"))
        assertTrue("Expense has - sign", csv.contains(",-299.50,"))
    }
}
