package com.example.util

import com.example.data.local.SubscriptionEntity
import java.util.Calendar

enum class SafeSpendStatus {
    COMFORTABLE, // Spend is well within daily allowance (< 75%)
    CAREFUL,     // Spend is approaching daily allowance (75% - 100%)
    OVER_BUDGET  // Spend > daily allowance or monthly budget exceeded
}

data class SafeToSpendCalculation(
    val dailyAllowance: Double,
    val todaySpent: Double,
    val remainingToday: Double,
    val remainingMonthlyBudget: Double,
    val upcomingBillsThisMonth: Double,
    val daysRemainingInMonth: Int,
    val totalDaysInMonth: Int,
    val currentDayOfMonth: Int,
    val status: SafeSpendStatus,
    val statusExplanation: String,
    val recommendedDailyBudget: Double
)

object SafeToSpendEngine {

    fun calculate(
        overallMonthlyBudget: Double,
        monthTotalSpent: Double,
        todaySpent: Double,
        activeSubscriptions: List<SubscriptionEntity>,
        currentTimeMillis: Long = System.currentTimeMillis()
    ): SafeToSpendCalculation {
        val cal = Calendar.getInstance().apply { timeInMillis = currentTimeMillis }
        val currentDay = cal.get(Calendar.DAY_OF_MONTH)
        val totalDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val daysRemaining = (totalDays - currentDay + 1).coerceAtLeast(1)

        val safeBudget = if (overallMonthlyBudget.isFinite()) overallMonthlyBudget.coerceAtLeast(0.0) else 0.0
        val safeMonthSpent = if (monthTotalSpent.isFinite()) monthTotalSpent.coerceAtLeast(0.0) else 0.0
        val safeTodaySpent = if (todaySpent.isFinite()) todaySpent.coerceAtLeast(0.0) else 0.0

        val endOfMonthCal = (cal.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, totalDays)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        val endOfMonthMillis = endOfMonthCal.timeInMillis

        // Upcoming recurring bills due between now and end of current month
        val upcomingBills = activeSubscriptions
            .filter {
                it.isActive &&
                    it.amount.isFinite() && it.amount > 0.0 &&
                    it.nextDueDate in currentTimeMillis..endOfMonthMillis
            }
            .sumOf { it.amount }

        val remainingBudget = (safeBudget - safeMonthSpent).coerceAtLeast(0.0)
        val discretionaryPool = (remainingBudget - upcomingBills).coerceAtLeast(0.0)

        val dailyAllowance = if (daysRemaining > 0 && discretionaryPool > 0.0) {
            discretionaryPool / daysRemaining
        } else if (remainingBudget > 0.0) {
            remainingBudget / daysRemaining
        } else {
            0.0
        }

        val remainingToday = (dailyAllowance - safeTodaySpent).coerceAtLeast(0.0)

        val status = when {
            safeBudget > 0.0 && safeMonthSpent >= safeBudget -> SafeSpendStatus.OVER_BUDGET
            dailyAllowance <= 0.0 -> SafeSpendStatus.OVER_BUDGET
            safeTodaySpent > dailyAllowance -> SafeSpendStatus.OVER_BUDGET
            safeTodaySpent >= (dailyAllowance * 0.75) -> SafeSpendStatus.CAREFUL
            else -> SafeSpendStatus.COMFORTABLE
        }

        val explanation = when (status) {
            SafeSpendStatus.COMFORTABLE -> "Pacing is safe. You have room for daily essentials without stretching your month-end goal."
            SafeSpendStatus.CAREFUL -> "You've used over 75% of today's allowance. Keep remaining expenses light today."
            SafeSpendStatus.OVER_BUDGET -> if (monthTotalSpent >= overallMonthlyBudget && overallMonthlyBudget > 0) {
                "Monthly budget is exceeded. Any extra spending directly cuts into your savings target."
            } else {
                "Today's spend passed your daily allowance. Future days will auto-adjust to protect your month-end target."
            }
        }

        return SafeToSpendCalculation(
            dailyAllowance = dailyAllowance,
            todaySpent = todaySpent,
            remainingToday = remainingToday,
            remainingMonthlyBudget = remainingBudget,
            upcomingBillsThisMonth = upcomingBills,
            daysRemainingInMonth = daysRemaining,
            totalDaysInMonth = totalDays,
            currentDayOfMonth = currentDay,
            status = status,
            statusExplanation = explanation,
            recommendedDailyBudget = dailyAllowance
        )
    }
}
