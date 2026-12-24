package com.example.util

import com.example.data.local.ExpenseEntity
import com.example.data.local.SubscriptionEntity
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

enum class SpendingHealthTier(val label: String, val levelTag: String) {
    EXCELLENT("Excellent", "Top 5% Financial Discipline"),
    HEALTHY("Healthy", "Balanced & On Track"),
    FAIR("Fair", "Moderate Overspending Risk"),
    ATTENTION("Needs Attention", "Budget Under Pressure")
}

data class SpendingHealthScore(
    val score: Int,
    val tier: SpendingHealthTier,
    val summaryTitle: String,
    val summarySubtitle: String,
    val budgetDisciplineScore: Int,
    val burnStabilityScore: Int,
    val savingsBufferScore: Int,
    val subscriptionRatioScore: Int,
    val needsPct: Int,
    val wantsPct: Int,
    val savingsPct: Int,
    val dailyBurnAmount: Double,
    val safeDailyAllowance: Double,
    val topSpendingCategory: String,
    val actionableTip: String
)

object SpendingHealthEngine {

    private val NEEDS_CATEGORIES = setOf(
        "Groceries", "Food", "Utilities", "Rent", "Health", "Medical",
        "Fuel", "Transport", "Bills", "EMI", "Education", "Insurance"
    )

    private val WANTS_CATEGORIES = setOf(
        "Dining", "Entertainment", "Shopping", "Travel", "Leisure",
        "Gadgets", "Cafe", "Electronics", "Personal Care", "Hobbies"
    )

    fun calculate(
        overallMonthlyBudget: Double,
        monthTotalSpent: Double,
        todaySpent: Double,
        monthlyIncome: Double,
        savingsTargetPercent: Int,
        allExpenses: List<ExpenseEntity>,
        activeSubscriptions: List<SubscriptionEntity>,
        currencySymbol: String = "₹",
        currentTimeMillis: Long = System.currentTimeMillis()
    ): SpendingHealthScore {
        val calendar = Calendar.getInstance().apply { timeInMillis = currentTimeMillis }
        val currentDay = calendar.get(Calendar.DAY_OF_MONTH)
        val maxDays = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        val daysRemaining = (maxDays - currentDay + 1).coerceAtLeast(1)
        val monthFractionElapsed = (currentDay.toDouble() / maxDays).coerceIn(0.01, 1.0)

        val safeMonthSpent = if (monthTotalSpent.isFinite()) monthTotalSpent.coerceAtLeast(0.0) else 0.0
        val safeTodaySpent = if (todaySpent.isFinite()) todaySpent.coerceAtLeast(0.0) else 0.0
        val safeIncome = if (monthlyIncome.isFinite()) monthlyIncome.coerceAtLeast(0.0) else 0.0
        val budget = if (overallMonthlyBudget.isFinite() && overallMonthlyBudget > 0.0) overallMonthlyBudget else 30000.0
        val currency = currencySymbol.ifBlank { "₹" }

        // 1. Budget Discipline (0 - 100)
        // Compare spent fraction to time elapsed fraction
        val spentFraction = (safeMonthSpent / budget).coerceAtLeast(0.0)
        val budgetDisciplineScore = when {
            spentFraction <= monthFractionElapsed * 0.85 -> 96
            spentFraction <= monthFractionElapsed -> 88
            spentFraction <= monthFractionElapsed * 1.15 -> 72
            spentFraction <= monthFractionElapsed * 1.35 -> 54
            spentFraction <= 1.0 -> 40
            else -> 20
        }

        // 2. Daily Burn Stability (0 - 100)
        val remainingBudget = (budget - safeMonthSpent).coerceAtLeast(0.0)
        val safeDailyAllowance = remainingBudget / daysRemaining
        val burnStabilityScore = when {
            safeTodaySpent == 0.0 -> 92
            safeTodaySpent <= safeDailyAllowance * 0.9 -> 95
            safeTodaySpent <= safeDailyAllowance -> 85
            safeTodaySpent <= safeDailyAllowance * 1.3 -> 68
            safeTodaySpent <= safeDailyAllowance * 1.8 -> 48
            else -> 25
        }

        // 3. Subscription & Recurring Commitments Burden (0 - 100) - count active subscriptions only
        val totalMonthlySubs = activeSubscriptions
            .filter { it.isActive && it.amount.isFinite() && it.amount > 0.0 }
            .sumOf { sub ->
                when (sub.billingCycle.uppercase()) {
                    "YEARLY" -> sub.amount / 12.0
                    "QUARTERLY" -> sub.amount / 3.0
                    "WEEKLY" -> sub.amount * 4.33
                    else -> sub.amount
                }
            }
        val subRatio = if (budget > 0.0) totalMonthlySubs / budget else 0.0
        val subscriptionRatioScore = when {
            subRatio <= 0.15 -> 95
            subRatio <= 0.25 -> 82
            subRatio <= 0.40 -> 65
            else -> 40
        }

        // 4. 50/30/20 Rule Breakdown (Needs, Wants, Savings) bounded strictly to the current calendar month
        val monthStartMillis = (calendar.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val monthEndMillis = (calendar.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, maxDays)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

        val currentMonthExpenses = allExpenses.filter {
            it.timestamp in monthStartMillis..monthEndMillis &&
                it.type.equals("EXPENSE", ignoreCase = true) &&
                it.amount.isFinite() && it.amount > 0.0
        }

        var needsTotal = 0.0
        var wantsTotal = 0.0
        var savingsTotal = 0.0

        val categoryGroups = mutableMapOf<String, Double>()

        for (exp in currentMonthExpenses) {
            val cat = exp.category.trim()
            categoryGroups[cat] = (categoryGroups[cat] ?: 0.0) + exp.amount

            when {
                cat.equals("Savings", ignoreCase = true) || cat.equals("Investment", ignoreCase = true) -> {
                    savingsTotal += exp.amount
                }
                NEEDS_CATEGORIES.any { it.equals(cat, ignoreCase = true) } -> {
                    needsTotal += exp.amount
                }
                WANTS_CATEGORIES.any { it.equals(cat, ignoreCase = true) } -> {
                    wantsTotal += exp.amount
                }
                else -> {
                    needsTotal += exp.amount * 0.6
                    wantsTotal += exp.amount * 0.4
                }
            }
        }

        val topCategory = categoryGroups.maxByOrNull { it.value }?.key ?: "General"

        val effectiveIncome = if (safeIncome > 0.0) safeIncome else (budget * 1.25)
        val effectiveSavings = (effectiveIncome - safeMonthSpent).coerceAtLeast(savingsTotal).coerceAtLeast(0.0)

        // Normalize Needs / Wants / Savings strictly so their sum always equals exactly 100%
        val totalRuleBase = (needsTotal + wantsTotal + effectiveSavings).coerceAtLeast(1.0)
        val needsPctRaw = ((needsTotal / totalRuleBase) * 100.0).roundToInt().coerceIn(0, 100)
        val wantsPctRaw = ((wantsTotal / totalRuleBase) * 100.0).roundToInt().coerceIn(0, 100)
        val needsPct: Int
        val wantsPct: Int
        val savingsPct: Int
        if (needsPctRaw + wantsPctRaw > 100) {
            val scale = 100.0 / (needsPctRaw + wantsPctRaw).toDouble()
            needsPct = (needsPctRaw * scale).roundToInt().coerceIn(0, 100)
            wantsPct = (100 - needsPct).coerceIn(0, 100)
            savingsPct = 0
        } else {
            needsPct = needsPctRaw
            wantsPct = wantsPctRaw
            savingsPct = (100 - needsPct - wantsPct).coerceIn(0, 100)
        }

        // Savings buffer score based on target
        val targetSavings = if (savingsTargetPercent > 0) savingsTargetPercent else 20
        val savingsBufferScore = when {
            savingsPct >= targetSavings -> 94
            savingsPct >= targetSavings * 0.75 -> 80
            savingsPct >= targetSavings * 0.5 -> 62
            else -> 40
        }

        // Weighted composite score (0..100)
        val rawScore = (
            budgetDisciplineScore * 0.38 +
                burnStabilityScore * 0.28 +
                savingsBufferScore * 0.22 +
                subscriptionRatioScore * 0.12
            ).toInt().coerceIn(15, 99)

        val tier = when {
            rawScore >= 82 -> SpendingHealthTier.EXCELLENT
            rawScore >= 70 -> SpendingHealthTier.HEALTHY
            rawScore >= 52 -> SpendingHealthTier.FAIR
            else -> SpendingHealthTier.ATTENTION
        }

        val summaryTitle = when (tier) {
            SpendingHealthTier.EXCELLENT -> "Peak Financial Health"
            SpendingHealthTier.HEALTHY -> "Strong Financial Pace"
            SpendingHealthTier.FAIR -> "Moderate Spend Pace"
            SpendingHealthTier.ATTENTION -> "High Burn Alert"
        }

        val paceDeltaPct = (((monthFractionElapsed - spentFraction) / monthFractionElapsed) * 100.0)
            .roundToInt()
            .coerceIn(-99, 100)

        val summarySubtitle = when (tier) {
            SpendingHealthTier.EXCELLENT -> when {
                safeMonthSpent <= 0.0 -> "No spend logged yet — full monthly budget intact."
                paceDeltaPct > 0 -> "Spending is $paceDeltaPct% below planned pacing this month."
                else -> "Spending is right on track with your monthly pace."
            }
            SpendingHealthTier.HEALTHY -> when {
                paceDeltaPct < 0 -> "Spending is ${abs(paceDeltaPct)}% above pace, still well balanced."
                else -> "Budget and daily burn rates are well balanced."
            }
            SpendingHealthTier.FAIR -> "Wants category is consuming a higher share of your budget."
            SpendingHealthTier.ATTENTION -> "Approaching monthly limit with $daysRemaining days left."
        }

        val actionableTip = when {
            rawScore >= 82 -> "You are on track to save $savingsPct% this month. Consider sweeping surplus into savings."
            wantsPct > 35 -> "Discretionary 'Wants' are at $wantsPct% (target: 30%). Trimming $topCategory can restore balance."
            safeTodaySpent > safeDailyAllowance * 1.2 -> "Today's spend exceeded safe allowance by $currency${(safeTodaySpent - safeDailyAllowance).roundToInt()}. Pacing down tomorrow keeps you green."
            else -> "Safe daily burn is currently $currency${safeDailyAllowance.roundToInt()}/day for the remaining $daysRemaining days."
        }

        return SpendingHealthScore(
            score = rawScore,
            tier = tier,
            summaryTitle = summaryTitle,
            summarySubtitle = summarySubtitle,
            budgetDisciplineScore = budgetDisciplineScore,
            burnStabilityScore = burnStabilityScore,
            savingsBufferScore = savingsBufferScore,
            subscriptionRatioScore = subscriptionRatioScore,
            needsPct = needsPct,
            wantsPct = wantsPct,
            savingsPct = savingsPct,
            dailyBurnAmount = safeTodaySpent,
            safeDailyAllowance = safeDailyAllowance,
            topSpendingCategory = topCategory,
            actionableTip = actionableTip
        )
    }
}
