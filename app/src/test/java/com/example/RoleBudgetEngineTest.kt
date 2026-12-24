package com.example

import com.example.data.local.ExpenseEntity
import com.example.model.AppRole
import com.example.model.CreditScope
import com.example.util.RoleBudgetEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class RoleBudgetEngineTest {

    private fun timestampFor(year: Int, monthOneIndexed: Int, day: Int = 10): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthOneIndexed - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun studentCapabilitiesStrictlyHideTaxBillsAndInvoices() {
        val caps = AppRole.STUDENT.capabilities
        assertFalse(caps.showBillsTab)
        assertFalse(caps.showBillsQuickTile)
        assertFalse(caps.showTaxOptions)
        assertFalse(caps.showInvoiceTags)
        assertFalse(caps.calculatorShowsTax)
        assertFalse(caps.showFinancialYearFilter)
        assertTrue(caps.canLinkPaybackExpense)
        assertEquals(CreditScope.PAYBACK_OFFSET, caps.defaultCreditScope)

        val joinedTags = caps.presetTags.joinToString(" ").lowercase()
        assertFalse(joinedTags.contains("tax"))
        assertFalse(joinedTags.contains("invoice"))
        assertFalse(joinedTags.contains("reimburs"))
        assertFalse(joinedTags.contains("work"))

        val joinedReportTags = caps.reportFilterTags.joinToString(" ") { it.second }.lowercase()
        assertFalse(joinedReportTags.contains("tax"))
        assertFalse(joinedReportTags.contains("invoice"))
        assertFalse(joinedReportTags.contains("reimburs"))
    }

    @Test
    fun employeeAndBusinessCapabilitiesExposeAppropriateTools() {
        val emp = AppRole.EMPLOYEE.capabilities
        assertTrue(emp.showBillsTab)
        assertTrue(emp.showBillsQuickTile)
        assertTrue(emp.showTaxOptions)
        assertTrue(emp.calculatorShowsTax)
        assertTrue(emp.showFinancialYearFilter)
        assertFalse(emp.showInvoiceTags)
        assertEquals(CreditScope.NEXT_MONTH_QUEUE, emp.defaultCreditScope)

        val biz = AppRole.BUSINESS_OWNER.capabilities
        assertTrue(biz.showBillsTab)
        assertTrue(biz.showBillsQuickTile)
        assertTrue(biz.showTaxOptions)
        assertTrue(biz.showInvoiceTags)
        assertTrue(biz.calculatorShowsTax)
        assertTrue(biz.showFinancialYearFilter)
        assertEquals(CreditScope.LIVE_CASHFLOW, biz.defaultCreditScope)
    }

    @Test
    fun studentPaybackOffsetsExpenseAndRestoresBudget() {
        val ts = timestampFor(2026, 12, 12)
        val expenses = listOf(
            ExpenseEntity(
                id = 1L,
                title = "Group Dinner",
                amount = 1200.0,
                type = "EXPENSE",
                category = "Food & Dining",
                paymentMethod = "GPAY",
                timestamp = ts
            ),
            ExpenseEntity(
                id = 2L,
                title = "Rohan Payback",
                amount = 900.0,
                type = "INCOME",
                category = "Income & Salary",
                paymentMethod = "GPAY",
                timestamp = ts + 1000L,
                isReimbursement = true,
                linkedExpenseId = 1L,
                creditScope = CreditScope.PAYBACK_OFFSET,
                tags = "Payback"
            )
        )

        val snapshot = RoleBudgetEngine.computeSnapshot(
            role = AppRole.STUDENT,
            allExpenses = expenses,
            monthlyBudgetCap = 10000.0,
            currentYear = 2026,
            currentMonthZeroIndexed = 11
        )

        assertEquals(1200.0, snapshot.grossSpend, 0.01)
        assertEquals(900.0, snapshot.recoveredCredits, 0.01)
        assertEquals(300.0, snapshot.netSpend, 0.01)
        assertEquals(0.0, snapshot.surplusPayback, 0.01)
        assertEquals(9700.0, snapshot.availableBudget, 0.01)
        assertEquals(300.0, snapshot.effectiveMonthlySpend, 0.01)
        assertEquals(300.0, RoleBudgetEngine.remainingUnrecoveredAmount(expenses[0], snapshot.linkedRecoveredByExpenseId), 0.01)
    }

    @Test
    fun studentOverReimbursementClampsNetSpendToZero() {
        val ts = timestampFor(2026, 12, 15)
        val expenses = listOf(
            ExpenseEntity(
                id = 1L,
                title = "Cab Share",
                amount = 500.0,
                type = "EXPENSE",
                category = "Transportation",
                paymentMethod = "GPAY",
                timestamp = ts
            ),
            ExpenseEntity(
                id = 2L,
                title = "Friends Return",
                amount = 800.0,
                type = "INCOME",
                category = "Income & Salary",
                paymentMethod = "GPAY",
                timestamp = ts,
                isReimbursement = true,
                linkedExpenseId = 1L,
                creditScope = CreditScope.PAYBACK_OFFSET
            )
        )

        val snapshot = RoleBudgetEngine.computeSnapshot(
            role = AppRole.STUDENT,
            allExpenses = expenses,
            monthlyBudgetCap = 5000.0,
            currentYear = 2026,
            currentMonthZeroIndexed = 11
        )

        assertEquals(0.0, snapshot.netSpend, 0.01)
        assertEquals(300.0, snapshot.surplusPayback, 0.01)
        assertEquals(5000.0, snapshot.availableBudget, 0.01)
        assertEquals(0.0, RoleBudgetEngine.remainingUnrecoveredAmount(expenses[0], snapshot.linkedRecoveredByExpenseId), 0.01)
    }

    @Test
    fun employeeMidMonthCreditIsQueuedAndNeverInflatesActiveBudget() {
        val decTs = timestampFor(2026, 12, 10)
        val novTs = timestampFor(2026, 11, 20)
        val expenses = listOf(
            ExpenseEntity(
                id = 1L,
                title = "Rent",
                amount = 15000.0,
                type = "EXPENSE",
                category = "Bills & Utilities",
                paymentMethod = "BANK_UPI",
                timestamp = decTs
            ),
            ExpenseEntity(
                id = 2L,
                title = "Mid-Month Bonus",
                amount = 5000.0,
                type = "INCOME",
                category = "Income & Salary",
                paymentMethod = "BANK_UPI",
                timestamp = decTs,
                creditScope = CreditScope.NEXT_MONTH_QUEUE
            ),
            ExpenseEntity(
                id = 3L,
                title = "Previous Month Refund",
                amount = 2000.0,
                type = "INCOME",
                category = "Income & Salary",
                paymentMethod = "BANK_UPI",
                timestamp = novTs,
                creditScope = CreditScope.NEXT_MONTH_QUEUE
            )
        )

        val snapshot = RoleBudgetEngine.computeSnapshot(
            role = AppRole.EMPLOYEE,
            allExpenses = expenses,
            monthlyBudgetCap = 40000.0,
            currentYear = 2026,
            currentMonthZeroIndexed = 11
        )

        assertEquals(15000.0, snapshot.grossSpend, 0.01)
        assertEquals(0.0, snapshot.recoveredCredits, 0.01)
        assertEquals(5000.0, snapshot.queuedNextMonthCredits, 0.01)
        assertEquals(25000.0, snapshot.availableBudget, 0.01)
        assertEquals(15000.0, snapshot.effectiveMonthlySpend, 0.01)
    }

    @Test
    fun businessOwnerComputesLiveNetCashflow() {
        val ts = timestampFor(2026, 12, 5)
        val expenses = listOf(
            ExpenseEntity(
                id = 1L,
                title = "Client Invoice #104",
                amount = 75000.0,
                type = "INCOME",
                category = "Income & Salary",
                paymentMethod = "BANK_UPI",
                timestamp = ts,
                creditScope = CreditScope.LIVE_CASHFLOW,
                tags = "Invoice, Client"
            ),
            ExpenseEntity(
                id = 2L,
                title = "Cloud Hosting",
                amount = 18000.0,
                type = "EXPENSE",
                category = "Bills & Utilities",
                paymentMethod = "CRED",
                timestamp = ts,
                tags = "TaxDeductible, Vendor"
            )
        )

        val snapshot = RoleBudgetEngine.computeSnapshot(
            role = AppRole.BUSINESS_OWNER,
            allExpenses = expenses,
            monthlyBudgetCap = 50000.0,
            currentYear = 2026,
            currentMonthZeroIndexed = 11
        )

        assertEquals(75000.0, snapshot.totalInflow, 0.01)
        assertEquals(18000.0, snapshot.grossSpend, 0.01)
        assertEquals(57000.0, snapshot.netCashflow, 0.01)
        assertEquals(0.0, snapshot.queuedNextMonthCredits, 0.01)
        assertEquals(32000.0, snapshot.availableBudget, 0.01)
    }

    @Test
    fun legacyPersonaMappingAndTaxRuleFiltering() {
        assertEquals(AppRole.STUDENT, AppRole.fromPersona("Student"))
        assertEquals(AppRole.STUDENT, AppRole.fromPersona("College Undergrad"))
        assertEquals(AppRole.EMPLOYEE, AppRole.fromPersona("Salaried Professional"))
        assertEquals(AppRole.EMPLOYEE, AppRole.fromPersona("Homemaker"))
        assertEquals(AppRole.BUSINESS_OWNER, AppRole.fromPersona("Business Owner"))
        assertEquals(AppRole.BUSINESS_OWNER, AppRole.fromPersona("Freelancer & Consultant"))

        assertTrue(RoleBudgetEngine.isTaxOrBillRule("Tax Saving 80C", "TaxDeductible, 80C", "Investments"))
        assertTrue(RoleBudgetEngine.isTaxOrBillRule("Office Cab", "Work, Reimbursable", "Transportation"))
        assertTrue(RoleBudgetEngine.isTaxOrBillRule("Electricity", "Utility", "Bills & Utilities"))
        assertFalse(RoleBudgetEngine.isTaxOrBillRule("Campus Cafe", "Food, Friends", "Food & Dining"))
    }
}
