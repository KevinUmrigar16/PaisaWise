package com.example

import com.example.data.local.AutoTagRuleEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.SubscriptionEntity
import com.example.model.AppRole
import com.example.model.CreditScope
import com.example.parser.PaymentNotificationParser
import com.example.ui.components.CalculatorEvaluator
import com.example.util.AutoTagEngine
import com.example.util.RecurringDetectionEngine
import com.example.util.ReportExporter
import com.example.util.RoleBudgetEngine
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

/**
 * Exhaustive pre-launch JVM simulation suite covering all engines, role transitions,
 * adversarial SMS/UPI messages, calculator edge cases, auto-tagging, and CSV safety.
 */
class FullAppSimulationTest {

    private fun dateMillis(year: Int, monthOneIndexed: Int, day: Int, hour: Int = 12, minute: Int = 0, second: Int = 0, ms: Int = 0): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthOneIndexed - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, second)
            set(Calendar.MILLISECOND, ms)
        }.timeInMillis
    }

    // =========================================================================
    // 1. SAFE-TO-SPEND ENGINE BOUNDARY & EXTREME SIMULATION
    // =========================================================================

    @Test
    fun safeToSpend_leapYearLastDayAndLastMillisecondBill() {
        val leapFeb28 = dateMillis(2024, 2, 28, 10, 0)
        val lastMsOfLeapFeb = dateMillis(2024, 2, 29, 23, 59, 59, 999)
        val bills = listOf(
            SubscriptionEntity(merchantTitle = "Rent", amount = 2000.0, nextDueDate = lastMsOfLeapFeb, isActive = true)
        )
        val leapCalc = SafeToSpendEngine.calculate(
            overallMonthlyBudget = 10000.0,
            monthTotalSpent = 4000.0,
            todaySpent = 500.0,
            activeSubscriptions = bills,
            currentTimeMillis = leapFeb28
        )
        assertEquals(29, leapCalc.totalDaysInMonth)
        assertEquals(2, leapCalc.daysRemainingInMonth)
        assertEquals(2000.0, leapCalc.upcomingBillsThisMonth, 0.01)
        // Remaining 6000 - 2000 bills = 4000 / 2 days = 2000/day
        assertEquals(2000.0, leapCalc.dailyAllowance, 0.01)
        assertEquals(SafeSpendStatus.COMFORTABLE, leapCalc.status)

        val nonLeapFeb28 = dateMillis(2025, 2, 28, 22, 0)
        val lastDayCalc = SafeToSpendEngine.calculate(
            overallMonthlyBudget = 10000.0,
            monthTotalSpent = 7000.0,
            todaySpent = 2500.0,
            activeSubscriptions = emptyList(),
            currentTimeMillis = nonLeapFeb28
        )
        assertEquals(28, lastDayCalc.totalDaysInMonth)
        assertEquals(1, lastDayCalc.daysRemainingInMonth)
        assertEquals(3000.0, lastDayCalc.dailyAllowance, 0.01)
        assertEquals(SafeSpendStatus.CAREFUL, lastDayCalc.status)
    }

    @Test
    fun safeToSpend_handlesNaNInfiniteNegativeAndBillsExceedingPool() {
        val now = dateMillis(2026, 6, 15, 10, 0)
        val weird = SafeToSpendEngine.calculate(
            overallMonthlyBudget = Double.NaN,
            monthTotalSpent = Double.NEGATIVE_INFINITY,
            todaySpent = -50.0,
            activeSubscriptions = listOf(
                SubscriptionEntity(merchantTitle = "Corrupt", amount = Double.NaN, nextDueDate = now + 1000L, isActive = true)
            ),
            currentTimeMillis = now
        )
        assertEquals(0.0, weird.dailyAllowance, 0.01)
        assertEquals(0.0, weird.upcomingBillsThisMonth, 0.01)
        assertEquals(SafeSpendStatus.OVER_BUDGET, weird.status)

        // Bills larger than remaining budget still fall back safely to positive remaining / days
        val heavyBills = SafeToSpendEngine.calculate(
            overallMonthlyBudget = 10000.0,
            monthTotalSpent = 8000.0,
            todaySpent = 0.0,
            activeSubscriptions = listOf(
                SubscriptionEntity(merchantTitle = "Insurance", amount = 5000.0, nextDueDate = now + 1000L, isActive = true)
            ),
            currentTimeMillis = now
        )
        assertTrue(heavyBills.dailyAllowance.isFinite() && heavyBills.dailyAllowance > 0.0)
        assertEquals(5000.0, heavyBills.upcomingBillsThisMonth, 0.01)
    }

    // =========================================================================
    // 2. SPENDING HEALTH ENGINE (50/30/20 SUM == 100%, CURRENCY, FUTURE BOUNDS)
    // =========================================================================

    @Test
    fun spendingHealth_percentagesAlwaysSumTo100AcrossAllExtremes() {
        val now = dateMillis(2026, 6, 15, 12, 0)
        val scenarios = listOf(
            // Empty month
            Triple(30000.0, 0.0, emptyList<ExpenseEntity>()),
            // All Needs
            Triple(
                30000.0,
                30000.0,
                listOf(ExpenseEntity(title = "Rent", amount = 30000.0, type = "EXPENSE", category = "Rent", paymentMethod = "BANK_UPI", timestamp = now))
            ),
            // All Wants with severe overspend
            Triple(
                10000.0,
                25000.0,
                listOf(ExpenseEntity(title = "Shopping", amount = 25000.0, type = "EXPENSE", category = "Shopping", paymentMethod = "CRED", timestamp = now))
            ),
            // Heavy Needs + Wants + Savings mix
            Triple(
                50000.0,
                40000.0,
                listOf(
                    ExpenseEntity(title = "Groceries", amount = 20000.0, type = "EXPENSE", category = "Groceries", paymentMethod = "GPAY", timestamp = now),
                    ExpenseEntity(title = "Dining", amount = 15000.0, type = "EXPENSE", category = "Dining", paymentMethod = "GPAY", timestamp = now),
                    ExpenseEntity(title = "SIP", amount = 5000.0, type = "EXPENSE", category = "Investment", paymentMethod = "BANK_UPI", timestamp = now)
                )
            )
        )

        for ((budget, spent, items) in scenarios) {
            val score = SpendingHealthEngine.calculate(
                overallMonthlyBudget = budget,
                monthTotalSpent = spent,
                todaySpent = 500.0,
                monthlyIncome = budget,
                savingsTargetPercent = 20,
                allExpenses = items,
                activeSubscriptions = emptyList(),
                currencySymbol = "$",
                currentTimeMillis = now
            )
            assertEquals(
                "needs + wants + savings must always equal 100%, got ${score.needsPct}+${score.wantsPct}+${score.savingsPct}",
                100,
                score.needsPct + score.wantsPct + score.savingsPct
            )
            assertTrue(score.score in 15..99)
        }
    }

    @Test
    fun spendingHealth_excludesFutureDatedExpensesAndInactiveSubsAndUsesCurrencySymbol() {
        val now = dateMillis(2026, 6, 15, 12, 0)
        val nextMonth = dateMillis(2026, 7, 10, 12, 0)
        val expenses = listOf(
            ExpenseEntity(title = "Groceries", amount = 1000.0, type = "EXPENSE", category = "Groceries", paymentMethod = "GPAY", timestamp = now),
            ExpenseEntity(title = "Future Vacation", amount = 90000.0, type = "EXPENSE", category = "Travel", paymentMethod = "CRED", timestamp = nextMonth)
        )
        val inactiveHeavySub = listOf(
            SubscriptionEntity(merchantTitle = "Cancelled Suite", amount = 50000.0, billingCycle = "MONTHLY", isActive = false)
        )

        val score = SpendingHealthEngine.calculate(
            overallMonthlyBudget = 20000.0,
            monthTotalSpent = 1000.0,
            todaySpent = 200.0,
            monthlyIncome = 30000.0,
            savingsTargetPercent = 20,
            allExpenses = expenses,
            activeSubscriptions = inactiveHeavySub,
            currencySymbol = "€",
            currentTimeMillis = now
        )

        assertEquals("Future-dated expense must be excluded from top category", "Groceries", score.topSpendingCategory)
        assertEquals("Inactive subscription must not penalize subscriptionRatioScore", 95, score.subscriptionRatioScore)
        assertEquals(SpendingHealthTier.EXCELLENT, score.tier)
        assertFalse("Pace subtitle must be dynamic, not hardcoded 18%", score.summarySubtitle.contains("18%"))
        assertTrue("Pace subtitle should reflect actual ~90% below pace", score.summarySubtitle.contains("90%"))

        // Trigger safe-daily-burn tip and verify dynamic currency symbol (no hardcoded ₹)
        val moderateScore = SpendingHealthEngine.calculate(
            overallMonthlyBudget = 20000.0,
            monthTotalSpent = 12000.0,
            todaySpent = 100.0,
            monthlyIncome = 20000.0,
            savingsTargetPercent = 20,
            allExpenses = listOf(
                ExpenseEntity(title = "Rent", amount = 12000.0, type = "EXPENSE", category = "Rent", paymentMethod = "BANK_UPI", timestamp = now)
            ),
            activeSubscriptions = emptyList(),
            currencySymbol = "$",
            currentTimeMillis = now
        )
        assertFalse("Actionable tip must never hardcode ₹ when currency is $", moderateScore.actionableTip.contains("₹"))
        assertTrue("Actionable tip should contain selected currency symbol $", moderateScore.actionableTip.contains("$"))
    }

    // =========================================================================
    // 3. RECURRING DETECTION ENGINE (O(1) ANCIENT DATES, CYCLES, BAD DATA)
    // =========================================================================

    @Test
    fun recurringDetection_ancientTimestampsCompleteInstantlyAndSkipBadAmounts() {
        val now = dateMillis(2026, 12, 19, 12, 0)
        val dayMs = 24L * 3600L * 1000L
        val year2000 = dateMillis(2000, 1, 1, 12, 0)

        val expenses = listOf(
            // Weekly charges from year 2000 (would loop ~1,400 times in old while loop)
            ExpenseEntity(title = "Old Club", amount = 100.0, type = "EXPENSE", category = "Entertainment", paymentMethod = "GPAY", timestamp = year2000),
            ExpenseEntity(title = "Old Club", amount = 100.0, type = "EXPENSE", category = "Entertainment", paymentMethod = "GPAY", timestamp = year2000 + 7 * dayMs),
            // Quarterly valid charges
            ExpenseEntity(title = "Cloud Backup", amount = 900.0, type = "EXPENSE", category = "Bills", paymentMethod = "CRED", timestamp = now - 100 * dayMs),
            ExpenseEntity(title = "Cloud Backup", amount = 900.0, type = "EXPENSE", category = "Bills", paymentMethod = "CRED", timestamp = now - 9 * dayMs),
            // Yearly valid charges
            ExpenseEntity(title = "Domain Name", amount = 1200.0, type = "EXPENSE", category = "Bills", paymentMethod = "CRED", timestamp = now - 370 * dayMs),
            ExpenseEntity(title = "Domain Name", amount = 1200.0, type = "EXPENSE", category = "Bills", paymentMethod = "CRED", timestamp = now - 5 * dayMs),
            // Invalid NaN / zero amounts
            ExpenseEntity(title = "Ghost Merchant", amount = 0.0, type = "EXPENSE", category = "Other", paymentMethod = "CASH", timestamp = now - 60 * dayMs),
            ExpenseEntity(title = "Ghost Merchant", amount = Double.NaN, type = "EXPENSE", category = "Other", paymentMethod = "CASH", timestamp = now - 30 * dayMs)
        )

        val startMs = System.currentTimeMillis()
        val detected = RecurringDetectionEngine.detect(expenses, emptyList(), currentTimeMillis = now)
        val elapsedMs = System.currentTimeMillis() - startMs

        assertTrue("O(1) detection should finish almost instantaneously (<500ms)", elapsedMs < 500L)
        assertEquals(3, detected.size)
        assertTrue(detected.all { it.predictedNextDueDate >= now })
        assertTrue(detected.any { it.billingCycle == "WEEKLY" && it.merchantTitle == "Old Club" })
        assertTrue(detected.any { it.billingCycle == "QUARTERLY" && it.merchantTitle == "Cloud Backup" })
        assertTrue(detected.any { it.billingCycle == "YEARLY" && it.merchantTitle == "Domain Name" })
        assertTrue(detected.none { it.merchantTitle == "Ghost Merchant" })
    }

    // =========================================================================
    // 4. ROLE BUDGET ENGINE (LEGACY CREDIT TYPE & CROSS-ROLE SWITCHING)
    // =========================================================================

    @Test
    fun roleBudgetEngine_handlesLegacyCreditTypeAndCrossRoleSwitching() {
        val ts = dateMillis(2026, 12, 10)
        val sharedDataset = listOf(
            ExpenseEntity(id = 1L, title = "Group Trip", amount = 2000.0, type = "EXPENSE", category = "Travel", paymentMethod = "GPAY", timestamp = ts),
            ExpenseEntity(id = 2L, title = "Friend Transfer", amount = 1500.0, type = "CREDIT", category = "Income & Salary", paymentMethod = "GPAY", timestamp = ts, linkedExpenseId = 1L, creditScope = CreditScope.PAYBACK_OFFSET),
            ExpenseEntity(id = 3L, title = "Side Bonus", amount = 500.0, type = "CREDIT", category = "Income & Salary", paymentMethod = "BANK_UPI", timestamp = ts, creditScope = CreditScope.NEXT_MONTH_QUEUE)
        )

        val studentSnap = RoleBudgetEngine.computeSnapshot(AppRole.STUDENT, sharedDataset, 5000.0, 2026, 11)
        assertEquals(2000.0, studentSnap.grossSpend, 0.01)
        assertEquals(1500.0, studentSnap.recoveredCredits, 0.01)
        assertEquals(500.0, studentSnap.netSpend, 0.01)
        assertEquals(4500.0, studentSnap.availableBudget, 0.01)
        assertEquals(500.0, studentSnap.queuedNextMonthCredits, 0.01)
        assertEquals(500.0, RoleBudgetEngine.remainingUnrecoveredAmount(sharedDataset[0], studentSnap.linkedRecoveredByExpenseId), 0.01)

        val employeeSnap = RoleBudgetEngine.computeSnapshot(AppRole.EMPLOYEE, sharedDataset, 5000.0, 2026, 11)
        assertEquals(2000.0, employeeSnap.effectiveMonthlySpend, 0.01)
        assertEquals(3000.0, employeeSnap.availableBudget, 0.01)
        assertEquals(500.0, employeeSnap.queuedNextMonthCredits, 0.01)

        val businessSnap = RoleBudgetEngine.computeSnapshot(AppRole.BUSINESS_OWNER, sharedDataset, 0.0, 2026, 11)
        assertEquals(2000.0, businessSnap.totalInflow, 0.01)
        assertEquals(0.0, businessSnap.netCashflow, 0.01)
        assertEquals(0.0, businessSnap.availableBudget, 0.01)
    }

    // =========================================================================
    // 5. PAYMENT NOTIFICATION PARSER ADVERSARIAL CASES
    // =========================================================================

    @Test
    fun paymentParser_skipsBalancePrefixAndHandlesMixedPaymentReceivedAsCredit() {
        val balanceFirst = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "AD-HDFCBK",
            text = "Avail Bal: Rs 12,000.00. A/c XX1234 debited by Rs 450.00 on 19-Dec-26 towards UPI/123456/Swiggy."
        )
        assertNotNull(balanceFirst)
        assertEquals("Should extract debited amount 450.00, not balance 12000.00", 450.0, balanceFirst!!.amount, 0.01)
        assertTrue(balanceFirst.isDebit)

        val mixedCredit = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "VK-HDFCBK",
            text = "Payment of Rs 500 received from Rahul and credited to your A/c XX1234."
        )
        assertNotNull(mixedCredit)
        assertEquals(500.0, mixedCredit!!.amount, 0.01)
        assertFalse("Payment received + credited must be classified as CREDIT", mixedCredit.isDebit)

        val nullInputs = PaymentNotificationParser.parse("com.phonepe.app", null, null)
        assertNull(nullInputs)

        val hugeAmount = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "HDFCBK",
            text = "Rs 999999999.00 debited from A/c XX1234"
        )
        assertNull("Unrealistic overflow amount must be rejected", hugeAmount)

        val otpMsg = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "AD-HDFCBK",
            text = "Your OTP is 482910 for payment of Rs 500. Do not share this OTP."
        )
        assertNull(otpMsg)
    }

    // =========================================================================
    // 6. CALCULATOR EVALUATOR (PRECEDENCE, POSTFIX %, DIV-BY-ZERO, MALFORMED)
    // =========================================================================

    @Test
    fun calculatorEvaluator_handlesPrecedencePercentDivZeroAndMalformedInputs() {
        assertEquals(14.0, CalculatorEvaluator.evaluate("2 + 3 × 4")!!, 0.0001)
        assertEquals(7.0, CalculatorEvaluator.evaluate("10 - 6 ÷ 2")!!, 0.0001)
        assertEquals(0.5, CalculatorEvaluator.evaluate("50%")!!, 0.0001)
        assertEquals(20.0, CalculatorEvaluator.evaluate("200 × 10%")!!, 0.0001)
        assertEquals(250.0, CalculatorEvaluator.evaluate("50 ÷ 20%")!!, 0.0001)
        assertEquals(12.0, CalculatorEvaluator.evaluate("12 +")!!, 0.0001)
        assertEquals(-2.0, CalculatorEvaluator.evaluate("-5 + 3")!!, 0.0001)
        assertEquals(-20.0, CalculatorEvaluator.evaluate("10 × -2")!!, 0.0001)

        assertNull("Division by zero must return null instead of Infinity or silent 0", CalculatorEvaluator.evaluate("10 ÷ 0"))
        assertNull(CalculatorEvaluator.evaluate(""))
        assertNull(CalculatorEvaluator.evaluate("   "))
        assertNull(CalculatorEvaluator.evaluate("."))
        assertNull(CalculatorEvaluator.evaluate("1.2.3"))
        assertNull(CalculatorEvaluator.evaluate("+"))
    }

    // =========================================================================
    // 7. AUTO-TAG ENGINE & CSV FORMULA INJECTION SAFETY
    // =========================================================================

    @Test
    fun autoTagEngine_mergesMultipleMatchingRulesWithoutDuplicates() {
        val rules = listOf(
            AutoTagRuleEntity(ruleName = "Ride", keyword = "uber", matchField = "TITLE", assignedCategory = "Transportation", assignedTags = "Travel, Friends", isEnabled = true),
            AutoTagRuleEntity(ruleName = "Trip Note", keyword = "goa", matchField = "BOTH", assignedCategory = "Travel", assignedTags = "Friends, Trip", isEnabled = true),
            AutoTagRuleEntity(ruleName = "Disabled", keyword = "uber", matchField = "TITLE", assignedCategory = "Other", assignedTags = "Ignored", isEnabled = false)
        )
        val res = AutoTagEngine.evaluate("UBER to Airport", "Goa weekend", rules)
        assertEquals("Ride", res.matchedRuleName)
        assertEquals("Transportation", res.suggestedCategory)
        assertEquals(listOf("Travel", "Friends", "Trip"), res.tags)
    }

    @Test
    fun csvExport_neutralizesSpreadsheetFormulaInjectionWhilePreservingNumericSigns() {
        val dangerous = ExpenseEntity(
            id = 99L,
            title = "=CMD|' /C calc'!A0",
            amount = 120.50,
            type = "EXPENSE",
            category = "Food & Dining",
            paymentMethod = "GPAY",
            timestamp = 1727100000000L,
            note = "@SUM(1+1)",
            tags = "+bonus"
        )
        val csv = ReportExporter.generateRawCsvContent(listOf(dangerous), "₹")
        assertTrue("Leading = in title must be neutralized", csv.contains("'=CMD|' /C calc'!A0"))
        assertTrue("Leading @ in note must be neutralized", csv.contains("'@SUM(1+1)"))
        assertTrue("Leading + in tags must be neutralized", csv.contains("'+bonus"))
        assertTrue("Numeric signed amount must stay unquoted numeric", csv.contains(",120.50,-120.50,"))
    }
}
