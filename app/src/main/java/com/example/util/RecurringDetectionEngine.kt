package com.example.util

import com.example.data.local.ExpenseEntity
import com.example.data.local.SubscriptionEntity
import kotlin.math.abs

data class DetectedRecurringCandidate(
    val merchantTitle: String,
    val amount: Double,
    val category: String,
    val billingCycle: String, // "MONTHLY", "WEEKLY", "QUARTERLY"
    val predictedNextDueDate: Long,
    val occurrencesCount: Int,
    val confidence: Float,
    val lastChargedDate: Long
)

object RecurringDetectionEngine {

    fun normalizeMerchant(title: String): String {
        return title.trim()
            .replace(Regex("(?i)\\.(com|in|org|net|co|io)\\b"), "")
            .replace(Regex("(?i)\\b(pvt|ltd|limited|inc|corp|pay|upi|store|india|online|services|streaming|app|bill|subscription)\\b"), "")
            .replace(Regex("[^a-zA-Z0-9 ]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { title.trim() }
    }

    fun detect(
        expenses: List<ExpenseEntity>,
        existingSubscriptions: List<SubscriptionEntity>,
        currentTimeMillis: Long = System.currentTimeMillis()
    ): List<DetectedRecurringCandidate> {
        val existingNormalized = existingSubscriptions.map { normalizeMerchant(it.merchantTitle).lowercase() }.toSet()

        // Filter valid expense debits with finite positive amounts and valid timestamps
        val validExpenses = expenses.filter {
            it.type.equals("EXPENSE", ignoreCase = true) &&
                it.amount.isFinite() && it.amount > 0.0 &&
                it.timestamp > 0L
        }

        // Group by normalized merchant name
        val groupedByMerchant = validExpenses.groupBy { normalizeMerchant(it.title).lowercase() }

        val candidates = mutableListOf<DetectedRecurringCandidate>()

        for ((normName, list) in groupedByMerchant) {
            if (normName.length < 3 || normName in existingNormalized) continue
            if (list.size < 2) continue

            // Sort chronological
            val sorted = list.sortedBy { it.timestamp }

            // Check if amounts are within 8% tolerance
            val amounts = sorted.map { it.amount }
            val avgAmount = amounts.average()
            if (!avgAmount.isFinite() || avgAmount <= 0.0) continue
            val isSimilarAmount = amounts.all { abs(it - avgAmount) / avgAmount <= 0.08 }
            if (!isSimilarAmount) continue

            // Check intervals between consecutive transactions (in days)
            val intervalsInDays = mutableListOf<Long>()
            for (i in 0 until sorted.size - 1) {
                val diffDays = (sorted[i + 1].timestamp - sorted[i].timestamp) / (1000 * 60 * 60 * 24L)
                intervalsInDays.add(diffDays)
            }

            val avgInterval = intervalsInDays.average()

            val cycle = when {
                avgInterval in 25.0..35.0 -> "MONTHLY"
                avgInterval in 5.0..9.0 -> "WEEKLY"
                avgInterval in 80.0..100.0 -> "QUARTERLY"
                avgInterval in 350.0..380.0 -> "YEARLY"
                else -> null
            } ?: continue

            val lastTransaction = sorted.last()
            val cycleIntervalMillis = when (cycle) {
                "WEEKLY" -> 7L * 24L * 3600L * 1000L
                "MONTHLY" -> 30L * 24L * 3600L * 1000L
                "QUARTERLY" -> 91L * 24L * 3600L * 1000L
                "YEARLY" -> 365L * 24L * 3600L * 1000L
                else -> 30L * 24L * 3600L * 1000L
            }

            val firstNextDue = lastTransaction.timestamp + cycleIntervalMillis
            val nextDue = if (firstNextDue >= currentTimeMillis) {
                firstNextDue
            } else {
                val elapsed = currentTimeMillis - firstNextDue
                val steps = (elapsed / cycleIntervalMillis) + 1L
                val projected = firstNextDue + (steps * cycleIntervalMillis)
                if (projected >= currentTimeMillis) projected else currentTimeMillis + cycleIntervalMillis
            }

            val confidence = when {
                sorted.size >= 4 -> 0.95f
                sorted.size == 3 -> 0.88f
                else -> 0.75f
            }

            candidates.add(
                DetectedRecurringCandidate(
                    merchantTitle = lastTransaction.title,
                    amount = avgAmount,
                    category = lastTransaction.category,
                    billingCycle = cycle,
                    predictedNextDueDate = nextDue,
                    occurrencesCount = sorted.size,
                    confidence = confidence,
                    lastChargedDate = lastTransaction.timestamp
                )
            )
        }

        return candidates.sortedByDescending { it.confidence }
    }
}
