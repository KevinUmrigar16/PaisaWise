package com.example.util

import com.example.data.local.SplidEntryWithSplits
import com.example.data.local.SplidGroupBundle
import com.example.data.local.SplidMemberEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.round

enum class SplidEntryType(val code: String, val label: String) {
    EXPENSE("EXPENSE", "Expense"),
    INCOME("INCOME", "Income"),
    PAYMENT("PAYMENT", "Payment");

    companion object {
        fun fromCode(code: String): SplidEntryType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EXPENSE
    }
}

enum class SplidSplitMode(val code: String, val label: String) {
    EQUAL("EQUAL", "Equal"),
    AMOUNT("AMOUNT", "By Amount"),
    SHARES("SHARES", "By Shares");

    companion object {
        fun fromCode(code: String): SplidSplitMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EQUAL
    }
}

data class SplidCurrency(
    val code: String,
    val symbol: String,
    val name: String,
    val approxInrRate: Double // Offline reference rate: 1 unit of this currency in INR
)

val SPLID_CURRENCIES: List<SplidCurrency> = listOf(
    SplidCurrency("INR", "₹", "Indian Rupee", 1.0),
    SplidCurrency("USD", "$", "US Dollar", 84.0),
    SplidCurrency("EUR", "€", "Euro", 91.0),
    SplidCurrency("GBP", "£", "British Pound", 107.0),
    SplidCurrency("AED", "د.إ", "UAE Dirham", 22.9),
    SplidCurrency("THB", "฿", "Thai Baht", 2.45),
    SplidCurrency("SGD", "S$", "Singapore Dollar", 62.5),
    SplidCurrency("JPY", "¥", "Japanese Yen", 0.56),
    SplidCurrency("AUD", "A$", "Australian Dollar", 55.0),
    SplidCurrency("CAD", "C$", "Canadian Dollar", 60.5)
)

fun findSplidCurrency(code: String): SplidCurrency =
    SPLID_CURRENCIES.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SPLID_CURRENCIES.first()

/**
 * Estimates an offline exchange rate to convert 1 unit of [fromCode] into [toCode].
 * Users can always override the rate manually in the Add Entry screen.
 */
fun estimateExchangeRate(fromCode: String, toCode: String): Double {
    if (fromCode.equals(toCode, ignoreCase = true)) return 1.0
    val from = findSplidCurrency(fromCode)
    val to = findSplidCurrency(toCode)
    if (to.approxInrRate <= 0.0) return 1.0
    return round((from.approxInrRate / to.approxInrRate) * 10000.0) / 10000.0
}

data class MemberBalance(
    val member: SplidMemberEntity,
    val totalPaid: Double,
    val totalShare: Double,
    val netBalance: Double // + means owed money, - means owes money
)

data class SuggestedTransfer(
    val fromMemberId: Long,
    val fromName: String,
    val toMemberId: Long,
    val toName: String,
    val toUpiId: String,
    val amount: Double
)

data class SplidGroupSummary(
    val totalExpenseSpend: Double,
    val totalIncome: Double,
    val totalNetSpend: Double,
    val totalPayments: Double,
    val balances: List<MemberBalance>,
    val suggestedTransfers: List<SuggestedTransfer>,
    val selfBalance: Double,
    val selfShare: Double,
    val isAllSettled: Boolean
)

data class QuickSplitBillInput(
    val id: Long,
    val label: String,
    val amount: Double
)

data class QuickSplitParticipantInput(
    val tempId: Long,
    val name: String,
    val isSelf: Boolean = false,
    val upiId: String = "",
    val bills: List<QuickSplitBillInput> = emptyList(),
    val customShareAmount: Double = 0.0,
    val shareWeight: Double = 1.0
) {
    val totalPaid: Double
        get() = SplidEngine.round2(bills.sumOf { it.amount.coerceAtLeast(0.0) })
}

data class QuickSplitPreview(
    val totalSpent: Double,
    val perPersonEqualShare: Double,
    val targetSharesByTempId: Map<Long, Double>,
    val balances: List<MemberBalance>,
    val suggestedTransfers: List<SuggestedTransfer>,
    val isBalanced: Boolean
)

/**
 * Pure JVM math engine replicating Splid's exact balancing, weighted shares,
 * multi-payer entries, income/payment accounting, and minimum-payment simplification.
 */
object SplidEngine {

    /**
     * Computes live Quick Split ("Who Paid What?") balances and minimal transfers
     * using the exact same balance + debt simplification logic as full Splid groups.
     */
    fun computeQuickSplitPreview(
        participants: List<QuickSplitParticipantInput>,
        splitMode: SplidSplitMode
    ): QuickSplitPreview {
        if (participants.isEmpty()) {
            return QuickSplitPreview(
                totalSpent = 0.0,
                perPersonEqualShare = 0.0,
                targetSharesByTempId = emptyMap(),
                balances = emptyList(),
                suggestedTransfers = emptyList(),
                isBalanced = true
            )
        }

        val totalSpent = round2(participants.sumOf { it.totalPaid })
        val ids = participants.map { it.tempId }
        val equalShares = computeEqualShares(totalSpent, ids)
        val perPersonEqual = if (participants.isNotEmpty() && totalSpent > 0.0) {
            round2(totalSpent / participants.size)
        } else {
            0.0
        }

        val targetShares: Map<Long, Double>
        val balanced: Boolean
        when (splitMode) {
            SplidSplitMode.EQUAL -> {
                targetShares = equalShares
                balanced = true
            }
            SplidSplitMode.AMOUNT -> {
                targetShares = participants.associate { it.tempId to round2(it.customShareAmount.coerceAtLeast(0.0)) }
                val sumCustom = round2(targetShares.values.sum())
                balanced = totalSpent <= 0.0 || abs(totalSpent - sumCustom) <= 0.05
            }
            SplidSplitMode.SHARES -> {
                val weights = participants.associate { it.tempId to it.shareWeight.coerceAtLeast(0.0) }
                val totalWeight = weights.values.sum()
                if (totalWeight > 0.0) {
                    targetShares = computeSharesByWeight(totalSpent, weights)
                    balanced = true
                } else {
                    targetShares = participants.associate { it.tempId to 0.0 }
                    balanced = totalSpent <= 0.0
                }
            }
        }

        val memberBalances = participants.map { p ->
            val paid = round2(p.totalPaid)
            val share = round2(targetShares[p.tempId] ?: 0.0)
            MemberBalance(
                member = SplidMemberEntity(
                    id = p.tempId,
                    groupId = 0L,
                    name = p.name.trim().ifBlank { "Friend" },
                    upiId = p.upiId.trim(),
                    isSelf = p.isSelf
                ),
                totalPaid = paid,
                totalShare = share,
                netBalance = round2(paid - share)
            )
        }

        val transfers = if (totalSpent > 0.0 && balanced) {
            computeMinimalTransfers(memberBalances)
        } else {
            emptyList()
        }

        return QuickSplitPreview(
            totalSpent = totalSpent,
            perPersonEqualShare = perPersonEqual,
            targetSharesByTempId = targetShares,
            balances = memberBalances,
            suggestedTransfers = transfers,
            isBalanced = balanced
        )
    }

    /**
     * Splits each positive bill proportionally while guaranteeing every member's
     * cumulative share across all bills matches [targetSharesByTempId] exactly.
     */
    fun allocateQuickSplitBillShares(
        bills: List<Pair<Long, Double>>, // (payerTempId, amount)
        participants: List<QuickSplitParticipantInput>,
        splitMode: SplidSplitMode,
        targetSharesByTempId: Map<Long, Double>
    ): List<Map<Long, Double>> {
        if (bills.isEmpty()) return emptyList()
        val ids = participants.map { it.tempId }
        val cumulative = HashMap<Long, Double>().apply { ids.forEach { put(it, 0.0) } }

        return bills.mapIndexed { idx, (_, amount) ->
            val roundedAmount = round2(amount)
            val shareMap: Map<Long, Double> = if (idx == bills.lastIndex && splitMode == SplidSplitMode.AMOUNT) {
                // Exact residual reconciliation on final bill so cumulative totals match custom targets
                val exactLast = LinkedHashMap<Long, Double>()
                ids.forEach { id ->
                    val diff = round2((targetSharesByTempId[id] ?: 0.0) - (cumulative[id] ?: 0.0))
                    if (abs(diff) > 0.001) {
                        exactLast[id] = diff
                    }
                }
                exactLast
            } else {
                when (splitMode) {
                    SplidSplitMode.EQUAL -> computeEqualShares(roundedAmount, ids)
                    SplidSplitMode.SHARES -> computeSharesByWeight(
                        roundedAmount,
                        participants.associate { it.tempId to it.shareWeight.coerceAtLeast(0.0) }
                    )
                    SplidSplitMode.AMOUNT -> computeSharesByWeight(
                        roundedAmount,
                        participants.associate { it.tempId to (targetSharesByTempId[it.tempId] ?: 0.0).coerceAtLeast(0.0) }
                    )
                }
            }
            shareMap.forEach { (id, amt) ->
                cumulative[id] = round2((cumulative[id] ?: 0.0) + amt)
            }
            shareMap
        }
    }

    fun round2(value: Double): Double = round(value * 100.0) / 100.0

    /**
     * Distributes [total] equally across [memberIds] in exact cents/paise so
     * the sum of returned values strictly equals round2(total).
     */
    fun computeEqualShares(total: Double, memberIds: List<Long>): Map<Long, Double> {
        if (memberIds.isEmpty()) return emptyMap()
        val totalCents = round(total * 100.0).toLong()
        val count = memberIds.size.toLong()
        val baseCents = totalCents / count
        val remainder = (totalCents - baseCents * count).toInt()

        val result = LinkedHashMap<Long, Double>(memberIds.size)
        memberIds.forEachIndexed { idx, id ->
            val cents = baseCents + if (idx < abs(remainder)) {
                if (remainder >= 0) 1L else -1L
            } else {
                0L
            }
            result[id] = cents / 100.0
        }
        return result
    }

    /**
     * Distributes [total] proportionally by positive weights (Splid "by shares"),
     * using largest-remainder distribution so the sum strictly equals round2(total).
     */
    fun computeSharesByWeight(total: Double, weights: Map<Long, Double>): Map<Long, Double> {
        val positive = weights.filterValues { it > 0.0 }
        if (positive.isEmpty()) return emptyMap()
        val totalWeight = positive.values.sum()
        if (totalWeight <= 0.0) return emptyMap()

        val totalCents = round(total * 100.0).toLong()
        data class Alloc(val id: Long, val base: Long, val frac: Double)

        val allocs = positive.map { (id, w) ->
            val exact = (totalCents * w) / totalWeight
            val base = floor(exact).toLong()
            Alloc(id, base, exact - base)
        }
        var remaining = (totalCents - allocs.sumOf { it.base }).toInt()

        val sortedByFrac = allocs.sortedByDescending { it.frac }.map { it.id }
        val bonusIds = HashSet<Long>()
        var i = 0
        while (remaining > 0 && i < sortedByFrac.size) {
            bonusIds.add(sortedByFrac[i])
            remaining--
            i++
        }

        val result = LinkedHashMap<Long, Double>(weights.size)
        weights.keys.forEach { id ->
            val alloc = allocs.firstOrNull { it.id == id }
            result[id] = if (alloc == null) {
                0.0
            } else {
                val cents = alloc.base + if (bonusIds.contains(id)) 1L else 0L
                cents / 100.0
            }
        }
        return result
    }

    /**
     * Calculates net balance for every member in the group:
     * - EXPENSE: payers gain (+paidAmount), sharers owe (-shareAmount)
     * - INCOME: recipients hold money (-paidAmount), beneficiaries gain (+shareAmount)
     * - PAYMENT: sender pays (+paidAmount), receiver receives (-shareAmount)
     */
    fun computeMemberBalances(
        members: List<SplidMemberEntity>,
        entries: List<SplidEntryWithSplits>
    ): List<MemberBalance> {
        val paidMap = HashMap<Long, Double>()
        val shareMap = HashMap<Long, Double>()
        val netMap = HashMap<Long, Double>()
        members.forEach {
            paidMap[it.id] = 0.0
            shareMap[it.id] = 0.0
            netMap[it.id] = 0.0
        }

        entries.forEach { item ->
            when (SplidEntryType.fromCode(item.entry.entryType)) {
                SplidEntryType.EXPENSE -> {
                    item.payers.forEach { p ->
                        paidMap[p.memberId] = (paidMap[p.memberId] ?: 0.0) + p.paidAmount
                        netMap[p.memberId] = (netMap[p.memberId] ?: 0.0) + p.paidAmount
                    }
                    item.shares.forEach { s ->
                        shareMap[s.memberId] = (shareMap[s.memberId] ?: 0.0) + s.shareAmount
                        netMap[s.memberId] = (netMap[s.memberId] ?: 0.0) - s.shareAmount
                    }
                }
                SplidEntryType.INCOME -> {
                    // In Splid, income reduces group net cost: whoever received the refund/deposit
                    // now holds that money for the group (net decreases), while beneficiaries gain share.
                    item.payers.forEach { p ->
                        netMap[p.memberId] = (netMap[p.memberId] ?: 0.0) - p.paidAmount
                    }
                    item.shares.forEach { s ->
                        shareMap[s.memberId] = (shareMap[s.memberId] ?: 0.0) - s.shareAmount
                        netMap[s.memberId] = (netMap[s.memberId] ?: 0.0) + s.shareAmount
                    }
                }
                SplidEntryType.PAYMENT -> {
                    // Direct settlement: sender (payer) transfers money to receiver (share).
                    item.payers.forEach { p ->
                        netMap[p.memberId] = (netMap[p.memberId] ?: 0.0) + p.paidAmount
                    }
                    item.shares.forEach { s ->
                        netMap[s.memberId] = (netMap[s.memberId] ?: 0.0) - s.shareAmount
                    }
                }
            }
        }

        return members.map { m ->
            MemberBalance(
                member = m,
                totalPaid = round2(paidMap[m.id] ?: 0.0),
                totalShare = round2(shareMap[m.id] ?: 0.0),
                netBalance = round2(netMap[m.id] ?: 0.0)
            )
        }
    }

    /**
     * Splid's minimum-payments debt simplification algorithm:
     * Repeatedly pairs the largest net creditor with the largest net debtor,
     * settling all group debts in at most (N - 1) transfers.
     */
    fun computeMinimalTransfers(balances: List<MemberBalance>): List<SuggestedTransfer> {
        data class MutableNode(val member: SplidMemberEntity, var amountCents: Long)

        val creditors = balances
            .map { MutableNode(it.member, round(it.netBalance * 100.0).toLong()) }
            .filter { it.amountCents > 0L }
            .sortedByDescending { it.amountCents }
            .toMutableList()

        val debtors = balances
            .map { MutableNode(it.member, round(-it.netBalance * 100.0).toLong()) }
            .filter { it.amountCents > 0L }
            .sortedByDescending { it.amountCents }
            .toMutableList()

        val transfers = mutableListOf<SuggestedTransfer>()
        while (creditors.isNotEmpty() && debtors.isNotEmpty()) {
            creditors.sortByDescending { it.amountCents }
            debtors.sortByDescending { it.amountCents }

            val cred = creditors.first()
            val debt = debtors.first()
            val payCents = minOf(cred.amountCents, debt.amountCents)

            if (payCents > 0L) {
                transfers.add(
                    SuggestedTransfer(
                        fromMemberId = debt.member.id,
                        fromName = debt.member.name,
                        toMemberId = cred.member.id,
                        toName = cred.member.name,
                        toUpiId = cred.member.upiId,
                        amount = payCents / 100.0
                    )
                )
            }

            cred.amountCents -= payCents
            debt.amountCents -= payCents

            if (cred.amountCents <= 0L) creditors.removeAt(0)
            if (debt.amountCents <= 0L) debtors.removeAt(0)
        }

        return transfers
    }

    /**
     * Computes a member's net impact for a single entry (used on Overview row badges).
     */
    fun computeMemberImpactForEntry(memberId: Long, item: SplidEntryWithSplits): Double {
        val paid = item.payers.filter { it.memberId == memberId }.sumOf { it.paidAmount }
        val share = item.shares.filter { it.memberId == memberId }.sumOf { it.shareAmount }
        return when (SplidEntryType.fromCode(item.entry.entryType)) {
            SplidEntryType.EXPENSE -> round2(paid - share)
            SplidEntryType.INCOME -> round2(share - paid)
            SplidEntryType.PAYMENT -> round2(paid - share)
        }
    }

    fun computeGroupSummary(bundle: SplidGroupBundle): SplidGroupSummary {
        val expenseEntries = bundle.entries.filter {
            SplidEntryType.fromCode(it.entry.entryType) == SplidEntryType.EXPENSE
        }
        val incomeEntries = bundle.entries.filter {
            SplidEntryType.fromCode(it.entry.entryType) == SplidEntryType.INCOME
        }
        val paymentEntries = bundle.entries.filter {
            SplidEntryType.fromCode(it.entry.entryType) == SplidEntryType.PAYMENT
        }

        val totalExpense = round2(expenseEntries.sumOf { it.entry.convertedAmount })
        val totalIncome = round2(incomeEntries.sumOf { it.entry.convertedAmount })
        val totalPayments = round2(paymentEntries.sumOf { it.entry.convertedAmount })
        val balances = computeMemberBalances(bundle.members, bundle.entries)
        val transfers = computeMinimalTransfers(balances)
        val self = balances.firstOrNull { it.member.isSelf }

        return SplidGroupSummary(
            totalExpenseSpend = totalExpense,
            totalIncome = totalIncome,
            totalNetSpend = round2(totalExpense - totalIncome),
            totalPayments = totalPayments,
            balances = balances,
            suggestedTransfers = transfers,
            selfBalance = self?.netBalance ?: 0.0,
            selfShare = self?.totalShare ?: 0.0,
            isAllSettled = transfers.isEmpty()
        )
    }

    fun formatMoney(symbol: String, amount: Double): String {
        val absVal = abs(round2(amount))
        val formatted = if (absVal % 1.0 == 0.0) {
            String.format(Locale.US, "%,.0f", absVal)
        } else {
            String.format(Locale.US, "%,.2f", absVal)
        }
        return if (amount < -0.005) "-$symbol$formatted" else "$symbol$formatted"
    }

    fun buildShareSummaryText(bundle: SplidGroupBundle, summary: SplidGroupSummary): String {
        val sym = bundle.group.currencySymbol
        val df = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return buildString {
            appendLine("${bundle.group.iconEmoji} ${bundle.group.name} — Split Summary")
            appendLine("Generated ${df.format(Date())}")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("Total Spend: ${formatMoney(sym, summary.totalExpenseSpend)}")
            if (summary.totalIncome > 0.0) {
                appendLine("Refunds / Income: ${formatMoney(sym, summary.totalIncome)}")
                appendLine("Net Group Cost: ${formatMoney(sym, summary.totalNetSpend)}")
            }
            appendLine()
            appendLine("MEMBER BALANCES:")
            summary.balances.forEach { b ->
                val status = when {
                    b.netBalance > 0.01 -> "+${formatMoney(sym, b.netBalance)} (gets back)"
                    b.netBalance < -0.01 -> "${formatMoney(sym, b.netBalance)} (owes)"
                    else -> "Settled"
                }
                appendLine("• ${b.member.name}: $status")
            }
            appendLine()
            if (summary.suggestedTransfers.isEmpty()) {
                appendLine("✅ Everyone is all settled up!")
            } else {
                appendLine("HOW TO SETTLE (${summary.suggestedTransfers.size} minimal payment${if (summary.suggestedTransfers.size == 1) "" else "s"}):")
                summary.suggestedTransfers.forEach { t ->
                    appendLine("• ${t.fromName} → ${t.toName}: ${formatMoney(sym, t.amount)}")
                    if (t.toUpiId.isNotBlank()) {
                        appendLine("  UPI: ${t.toUpiId}")
                    }
                }
            }
            if (bundle.entries.isNotEmpty()) {
                appendLine()
                appendLine("RECENT ENTRIES (${bundle.entries.size}):")
                bundle.entries.sortedByDescending { it.entry.createdAt }.take(15).forEach { e ->
                    val typeTag = when (SplidEntryType.fromCode(e.entry.entryType)) {
                        SplidEntryType.EXPENSE -> "Expense"
                        SplidEntryType.INCOME -> "Income"
                        SplidEntryType.PAYMENT -> "Payment"
                    }
                    appendLine("• ${e.entry.title} ($typeTag): ${formatMoney(sym, e.entry.convertedAmount)} — ${e.entry.paidBySummary}")
                }
            }
        }
    }
}
