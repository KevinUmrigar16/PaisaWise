package com.example.util

import com.example.data.local.ExpenseEntity
import com.example.model.AppRole
import com.example.model.CreditScope
import java.util.Calendar
import java.util.Locale
import kotlin.math.round

data class RoleBudgetSnapshot(
    val role: AppRole,
    val grossSpend: Double,
    val recoveredCredits: Double,
    val netSpend: Double,
    val surplusPayback: Double,
    val queuedNextMonthCredits: Double,
    val totalInflow: Double,
    val netCashflow: Double,
    val monthlyBudgetCap: Double,
    val availableBudget: Double,
    val linkedRecoveredByExpenseId: Map<Long, Double>
) {
    /**
     * The primary spend value used by budget progress bars and safe-to-spend calculations.
     * - Student: Net Spend (after friend paybacks restore budget).
     * - Employee / Business Owner: Gross Outflow for the current month.
     */
    val effectiveMonthlySpend: Double
        get() = when (role) {
            AppRole.STUDENT -> netSpend
            AppRole.EMPLOYEE, AppRole.BUSINESS_OWNER -> grossSpend
        }
}

object RoleBudgetEngine {

    private fun roundCurrency(value: Double): Double = round(value * 100.0) / 100.0

    fun currentCycleKey(timeMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timeMillis }
        return formatCycleKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun formatCycleKey(year: Int, monthOneIndexed: Int): String {
        return String.format(Locale.US, "%04d-%02d", year, monthOneIndexed)
    }

    fun isSameMonth(timestamp: Long, targetYear: Int, targetMonthZeroIndexed: Int): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        return cal.get(Calendar.YEAR) == targetYear &&
            cal.get(Calendar.MONTH) == targetMonthZeroIndexed
    }

    private fun isCreditType(type: String): Boolean {
        return type.equals("INCOME", ignoreCase = true) || type.equals("CREDIT", ignoreCase = true)
    }

    fun isEligibleStudentPayback(expense: ExpenseEntity): Boolean {
        if (!isCreditType(expense.type)) return false
        if (expense.creditScope == CreditScope.NEXT_MONTH_QUEUE) return false
        if (expense.isReimbursement || expense.creditScope == CreditScope.PAYBACK_OFFSET) return true
        if (expense.linkedExpenseId != null) return true
        val tagsLower = expense.tags.lowercase(Locale.ROOT)
        if (tagsLower.contains("payback") || tagsLower.contains("reimburs") || tagsLower.contains("split")) {
            return true
        }
        // In Student mode, general credits (unless explicitly marked NEXT_MONTH_QUEUE) restore budget.
        return expense.creditScope != CreditScope.NEXT_MONTH_QUEUE
    }

    fun isQueuedForNextMonth(
        expense: ExpenseEntity,
        role: AppRole,
        currentYear: Int,
        currentMonthZeroIndexed: Int
    ): Boolean {
        if (!isCreditType(expense.type)) return false
        if (!isSameMonth(expense.timestamp, currentYear, currentMonthZeroIndexed)) return false
        return when (role) {
            AppRole.EMPLOYEE -> expense.creditScope != CreditScope.PAYBACK_OFFSET
            AppRole.STUDENT, AppRole.BUSINESS_OWNER -> expense.creditScope == CreditScope.NEXT_MONTH_QUEUE
        }
    }

    fun computeSnapshot(
        role: AppRole,
        allExpenses: List<ExpenseEntity>,
        monthlyBudgetCap: Double,
        nowMillis: Long = System.currentTimeMillis()
    ): RoleBudgetSnapshot {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val year = cal.get(Calendar.YEAR)
        val monthZeroIndexed = cal.get(Calendar.MONTH)
        return computeSnapshot(
            role = role,
            allExpenses = allExpenses,
            monthlyBudgetCap = monthlyBudgetCap,
            currentYear = year,
            currentMonthZeroIndexed = monthZeroIndexed
        )
    }

    fun computeSnapshot(
        role: AppRole,
        allExpenses: List<ExpenseEntity>,
        monthlyBudgetCap: Double,
        currentYear: Int,
        currentMonthZeroIndexed: Int
    ): RoleBudgetSnapshot {
        val currentMonthItems = allExpenses.filter {
            isSameMonth(it.timestamp, currentYear, currentMonthZeroIndexed)
        }

        val grossSpend = roundCurrency(
            currentMonthItems
                .filter { it.type.equals("EXPENSE", ignoreCase = true) }
                .sumOf { it.amount }
        )

        val totalInflow = roundCurrency(
            currentMonthItems
                .filter { isCreditType(it.type) }
                .sumOf { it.amount }
        )

        // Track linked payback recovery across all history so linked expense badges stay accurate
        val linkedRecoveredMap = mutableMapOf<Long, Double>()
        allExpenses.forEach { item ->
            val linkedId = item.linkedExpenseId
            if (linkedId != null && isCreditType(item.type)) {
                linkedRecoveredMap[linkedId] = roundCurrency(
                    (linkedRecoveredMap[linkedId] ?: 0.0) + item.amount
                )
            }
        }

        val recoveredCredits = if (role == AppRole.STUDENT) {
            roundCurrency(
                currentMonthItems
                    .filter { isEligibleStudentPayback(it) }
                    .sumOf { it.amount }
            )
        } else {
            0.0
        }

        val netSpend = roundCurrency((grossSpend - recoveredCredits).coerceAtLeast(0.0))
        val surplusPayback = roundCurrency((recoveredCredits - grossSpend).coerceAtLeast(0.0))

        val queuedNextMonthCredits = roundCurrency(
            currentMonthItems
                .filter { isQueuedForNextMonth(it, role, currentYear, currentMonthZeroIndexed) }
                .sumOf { it.amount }
        )

        val netCashflow = roundCurrency(totalInflow - grossSpend)
        val safeCap = monthlyBudgetCap.coerceAtLeast(0.0)

        val availableBudget = when (role) {
            AppRole.STUDENT -> if (safeCap > 0.0) {
                roundCurrency((safeCap - netSpend).coerceAtLeast(0.0))
            } else {
                0.0
            }
            AppRole.EMPLOYEE -> if (safeCap > 0.0) {
                roundCurrency((safeCap - grossSpend).coerceAtLeast(0.0))
            } else {
                0.0
            }
            AppRole.BUSINESS_OWNER -> if (safeCap > 0.0) {
                roundCurrency((safeCap - grossSpend).coerceAtLeast(0.0))
            } else {
                netCashflow
            }
        }

        return RoleBudgetSnapshot(
            role = role,
            grossSpend = grossSpend,
            recoveredCredits = recoveredCredits,
            netSpend = netSpend,
            surplusPayback = surplusPayback,
            queuedNextMonthCredits = queuedNextMonthCredits,
            totalInflow = totalInflow,
            netCashflow = netCashflow,
            monthlyBudgetCap = roundCurrency(safeCap),
            availableBudget = availableBudget,
            linkedRecoveredByExpenseId = linkedRecoveredMap
        )
    }

    fun remainingUnrecoveredAmount(
        expense: ExpenseEntity,
        linkedRecoveredByExpenseId: Map<Long, Double>
    ): Double {
        if (!expense.type.equals("EXPENSE", ignoreCase = true)) return 0.0
        val recovered = linkedRecoveredByExpenseId[expense.id] ?: 0.0
        return roundCurrency((expense.amount - recovered).coerceAtLeast(0.0))
    }

    fun isTaxOrBillRule(ruleName: String, assignedTags: String, assignedCategory: String?): Boolean {
        val blob = "$ruleName $assignedTags ${assignedCategory.orEmpty()}".lowercase(Locale.ROOT)
        return blob.contains("tax") ||
            blob.contains("80c") ||
            blob.contains("gst") ||
            blob.contains("invoice") ||
            blob.contains("reimburs") ||
            blob.contains("bills & utilities")
    }
}
