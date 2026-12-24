package com.example

import com.example.data.local.SplidEntryEntity
import com.example.data.local.SplidEntryPayerEntity
import com.example.data.local.SplidEntryShareEntity
import com.example.data.local.SplidEntryWithSplits
import com.example.data.local.SplidGroupBundle
import com.example.data.local.SplidGroupEntity
import com.example.data.local.SplidMemberEntity
import com.example.util.QuickSplitBillInput
import com.example.util.QuickSplitParticipantInput
import com.example.util.SplidEngine
import com.example.util.SplidEntryType
import com.example.util.SplidSplitMode
import com.example.util.estimateExchangeRate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SplidEngineTest {

    private fun member(id: Long, name: String, isSelf: Boolean = false, upi: String = "") =
        SplidMemberEntity(id = id, groupId = 1, name = name, upiId = upi, isSelf = isSelf)

    @Test
    fun equalSplitDistributesExactPaiseWithoutDrift() {
        val shares = SplidEngine.computeEqualShares(100.0, listOf(1L, 2L, 3L))
        assertEquals(3, shares.size)
        assertEquals(100.0, SplidEngine.round2(shares.values.sum()), 0.0001)
        assertEquals(33.34, shares[1L]!!, 0.0001)
        assertEquals(33.33, shares[2L]!!, 0.0001)
        assertEquals(33.33, shares[3L]!!, 0.0001)
    }

    @Test
    fun shareWeightSplitHandlesUnequalWeightsAndZeroMembers() {
        // Hannah had 2 drinks, Alice & Bob had 1 each, Carol had 0
        val shares = SplidEngine.computeSharesByWeight(
            total = 400.0,
            weights = linkedMapOf(1L to 1.0, 2L to 2.0, 3L to 1.0, 4L to 0.0)
        )
        assertEquals(100.0, shares[1L]!!, 0.0001)
        assertEquals(200.0, shares[2L]!!, 0.0001)
        assertEquals(100.0, shares[3L]!!, 0.0001)
        assertEquals(0.0, shares[4L]!!, 0.0001)
        assertEquals(400.0, SplidEngine.round2(shares.values.sum()), 0.0001)
    }

    @Test
    fun multiplePayersExpenseCalculatesExactNetBalancesAndZeroSum() {
        val alice = member(1, "Alice", isSelf = true, upi = "alice@upi")
        val bob = member(2, "Bob")
        val carol = member(3, "Carol")

        val dinner = SplidEntryWithSplits(
            entry = SplidEntryEntity(
                id = 10,
                groupId = 1,
                title = "Supermarket",
                entryType = SplidEntryType.EXPENSE.code,
                amount = 900.0,
                splitMode = SplidSplitMode.EQUAL.code,
                paidBySummary = "2 payers"
            ),
            payers = listOf(
                SplidEntryPayerEntity(entryId = 10, memberId = 1, paidAmount = 600.0),
                SplidEntryPayerEntity(entryId = 10, memberId = 2, paidAmount = 300.0)
            ),
            shares = listOf(
                SplidEntryShareEntity(entryId = 10, memberId = 1, shareAmount = 300.0),
                SplidEntryShareEntity(entryId = 10, memberId = 2, shareAmount = 300.0),
                SplidEntryShareEntity(entryId = 10, memberId = 3, shareAmount = 300.0)
            )
        )

        val balances = SplidEngine.computeMemberBalances(listOf(alice, bob, carol), listOf(dinner))
        val byId = balances.associateBy { it.member.id }
        assertEquals(300.0, byId[1L]!!.netBalance, 0.001)
        assertEquals(0.0, byId[2L]!!.netBalance, 0.001)
        assertEquals(-300.0, byId[3L]!!.netBalance, 0.001)
        assertEquals(0.0, balances.sumOf { it.netBalance }, 0.001)

        val transfers = SplidEngine.computeMinimalTransfers(balances)
        assertEquals(1, transfers.size)
        assertEquals("Carol", transfers[0].fromName)
        assertEquals("Alice", transfers[0].toName)
        assertEquals(300.0, transfers[0].amount, 0.001)
        assertEquals("alice@upi", transfers[0].toUpiId)
    }

    @Test
    fun minimalPaymentsSimplifiesComplexGroupToAtMostNMinusOneAndZerosBalances() {
        val members = listOf(
            member(1, "Alice", isSelf = true),
            member(2, "Bob"),
            member(3, "Carol"),
            member(4, "Dave"),
            member(5, "Eve")
        )

        val e1 = SplidEntryWithSplits(
            entry = SplidEntryEntity(id = 1, groupId = 1, title = "Hotel", amount = 1000.0),
            payers = listOf(SplidEntryPayerEntity(entryId = 1, memberId = 1, paidAmount = 1000.0)),
            shares = members.map { SplidEntryShareEntity(entryId = 1, memberId = it.id, shareAmount = 200.0) }
        )
        val e2 = SplidEntryWithSplits(
            entry = SplidEntryEntity(id = 2, groupId = 1, title = "Cab", amount = 500.0),
            payers = listOf(SplidEntryPayerEntity(entryId = 2, memberId = 2, paidAmount = 500.0)),
            shares = members.map { SplidEntryShareEntity(entryId = 2, memberId = it.id, shareAmount = 100.0) }
        )
        val e3 = SplidEntryWithSplits(
            entry = SplidEntryEntity(id = 3, groupId = 1, title = "Dinner", amount = 750.0),
            payers = listOf(SplidEntryPayerEntity(entryId = 3, memberId = 3, paidAmount = 750.0)),
            shares = listOf(
                SplidEntryShareEntity(entryId = 3, memberId = 1, shareAmount = 150.0),
                SplidEntryShareEntity(entryId = 3, memberId = 2, shareAmount = 150.0),
                SplidEntryShareEntity(entryId = 3, memberId = 3, shareAmount = 150.0),
                SplidEntryShareEntity(entryId = 3, memberId = 4, shareAmount = 150.0),
                SplidEntryShareEntity(entryId = 3, memberId = 5, shareAmount = 150.0)
            )
        )

        val initialBalances = SplidEngine.computeMemberBalances(members, listOf(e1, e2, e3))
        val transfers = SplidEngine.computeMinimalTransfers(initialBalances)
        assertTrue("Minimal transfers must be <= N-1", transfers.size <= members.size - 1)

        // Apply every suggested transfer as a PAYMENT entry and verify all balances become zero!
        val settlements = transfers.mapIndexed { idx, t ->
            SplidEntryWithSplits(
                entry = SplidEntryEntity(
                    id = 100L + idx,
                    groupId = 1,
                    title = "${t.fromName} paid ${t.toName}",
                    entryType = SplidEntryType.PAYMENT.code,
                    amount = t.amount
                ),
                payers = listOf(SplidEntryPayerEntity(entryId = 100L + idx, memberId = t.fromMemberId, paidAmount = t.amount)),
                shares = listOf(SplidEntryShareEntity(entryId = 100L + idx, memberId = t.toMemberId, shareAmount = t.amount))
            )
        }

        val finalBalances = SplidEngine.computeMemberBalances(members, listOf(e1, e2, e3) + settlements)
        finalBalances.forEach { b ->
            assertTrue("Expected zero balance for ${b.member.name}, got ${b.netBalance}", abs(b.netBalance) <= 0.01)
        }
        assertTrue(SplidEngine.computeMinimalTransfers(finalBalances).isEmpty())
    }

    @Test
    fun incomeRefundReducesNetGroupCostAndAdjustsHolderBalance() {
        val alice = member(1, "Alice", isSelf = true)
        val bob = member(2, "Bob")

        val hotel = SplidEntryWithSplits(
            entry = SplidEntryEntity(id = 1, groupId = 1, title = "Hotel", amount = 1000.0),
            payers = listOf(SplidEntryPayerEntity(entryId = 1, memberId = 1, paidAmount = 1000.0)),
            shares = listOf(
                SplidEntryShareEntity(entryId = 1, memberId = 1, shareAmount = 500.0),
                SplidEntryShareEntity(entryId = 1, memberId = 2, shareAmount = 500.0)
            )
        )
        // Hotel refunds ₹200 directly to Alice
        val refund = SplidEntryWithSplits(
            entry = SplidEntryEntity(id = 2, groupId = 1, title = "Hotel Refund", entryType = SplidEntryType.INCOME.code, amount = 200.0),
            payers = listOf(SplidEntryPayerEntity(entryId = 2, memberId = 1, paidAmount = 200.0)),
            shares = listOf(
                SplidEntryShareEntity(entryId = 2, memberId = 1, shareAmount = 100.0),
                SplidEntryShareEntity(entryId = 2, memberId = 2, shareAmount = 100.0)
            )
        )

        val bundle = SplidGroupBundle(
            group = SplidGroupEntity(id = 1, name = "Goa Trip"),
            members = listOf(alice, bob),
            entries = listOf(hotel, refund)
        )
        val summary = SplidEngine.computeGroupSummary(bundle)
        assertEquals(800.0, summary.totalNetSpend, 0.001)
        assertEquals(400.0, summary.selfBalance, 0.001) // Bob now owes Alice ₹400 instead of ₹500!
        assertEquals(1, summary.suggestedTransfers.size)
        assertEquals(400.0, summary.suggestedTransfers.first().amount, 0.001)
    }

    @Test
    fun foreignCurrencyEntryConvertsToGroupBaseCurrency() {
        val rate = estimateExchangeRate("USD", "INR")
        assertTrue("USD->INR rate should be positive", rate > 50.0)

        val entry = SplidEntryEntity(
            id = 1,
            groupId = 1,
            title = "Airport Coffee",
            amount = 10.0,
            currencyCode = "USD",
            exchangeRate = 84.0
        )
        assertEquals(840.0, entry.convertedAmount, 0.001)
        assertEquals(1.0, estimateExchangeRate("INR", "INR"), 0.0001)
    }

    @Test
    fun shareSummaryIncludesBalancesAndMinimalPayments() {
        val alice = member(1, "Alice", isSelf = true, upi = "alice@okaxis")
        val bob = member(2, "Bob")
        val bundle = SplidGroupBundle(
            group = SplidGroupEntity(id = 1, name = "Dinner Night", iconEmoji = "🍕"),
            members = listOf(alice, bob),
            entries = listOf(
                SplidEntryWithSplits(
                    entry = SplidEntryEntity(id = 1, groupId = 1, title = "Pizza", amount = 600.0, paidBySummary = "Alice paid"),
                    payers = listOf(SplidEntryPayerEntity(entryId = 1, memberId = 1, paidAmount = 600.0)),
                    shares = listOf(
                        SplidEntryShareEntity(entryId = 1, memberId = 1, shareAmount = 300.0),
                        SplidEntryShareEntity(entryId = 1, memberId = 2, shareAmount = 300.0)
                    )
                )
            )
        )
        val summary = SplidEngine.computeGroupSummary(bundle)
        val text = SplidEngine.buildShareSummaryText(bundle, summary)
        assertTrue(text.contains("Dinner Night"))
        assertTrue(text.contains("Bob → Alice: ₹300"))
        assertTrue(text.contains("alice@okaxis"))
    }

    @Test
    fun quickSplitMovieTripCalculatesExactMinimalTransfers() {
        val participants = listOf(
            QuickSplitParticipantInput(
                tempId = 1L,
                name = "Rahul",
                isSelf = true,
                upiId = "rahul@upi",
                bills = listOf(QuickSplitBillInput(10L, "Movie", 900.0))
            ),
            QuickSplitParticipantInput(
                tempId = 2L,
                name = "Priya",
                upiId = "priya@upi",
                bills = listOf(QuickSplitBillInput(20L, "Food", 600.0))
            ),
            QuickSplitParticipantInput(
                tempId = 3L,
                name = "Aman",
                bills = emptyList()
            )
        )

        val preview = SplidEngine.computeQuickSplitPreview(participants, SplidSplitMode.EQUAL)
        assertTrue(preview.isBalanced)
        assertEquals(1500.0, preview.totalSpent, 0.001)
        assertEquals(500.0, preview.perPersonEqualShare, 0.001)

        val byId = preview.balances.associateBy { it.member.id }
        assertEquals(400.0, byId[1L]!!.netBalance, 0.001)
        assertEquals(100.0, byId[2L]!!.netBalance, 0.001)
        assertEquals(-500.0, byId[3L]!!.netBalance, 0.001)

        assertEquals(2, preview.suggestedTransfers.size)
        val first = preview.suggestedTransfers[0]
        val second = preview.suggestedTransfers[1]
        assertEquals("Aman", first.fromName)
        assertEquals("Rahul", first.toName)
        assertEquals(400.0, first.amount, 0.001)
        assertEquals("rahul@upi", first.toUpiId)
        assertEquals("Aman", second.fromName)
        assertEquals("Priya", second.toName)
        assertEquals(100.0, second.amount, 0.001)
        assertEquals("priya@upi", second.toUpiId)
    }

    @Test
    fun quickSplitSupportsMultipleLabeledBillsPerPerson() {
        val participants = listOf(
            QuickSplitParticipantInput(
                tempId = 1L,
                name = "Rahul",
                isSelf = true,
                bills = listOf(
                    QuickSplitBillInput(10L, "Movie", 900.0),
                    QuickSplitBillInput(11L, "Parking", 150.0)
                )
            ),
            QuickSplitParticipantInput(
                tempId = 2L,
                name = "Priya",
                bills = listOf(QuickSplitBillInput(20L, "Food", 600.0))
            ),
            QuickSplitParticipantInput(
                tempId = 3L,
                name = "Aman",
                bills = emptyList()
            )
        )

        val preview = SplidEngine.computeQuickSplitPreview(participants, SplidSplitMode.EQUAL)
        assertTrue(preview.isBalanced)
        assertEquals(1650.0, preview.totalSpent, 0.001)
        assertEquals(550.0, preview.perPersonEqualShare, 0.001)

        val byId = preview.balances.associateBy { it.member.id }
        assertEquals(1050.0, byId[1L]!!.totalPaid, 0.001)
        assertEquals(500.0, byId[1L]!!.netBalance, 0.001)
        assertEquals(50.0, byId[2L]!!.netBalance, 0.001)
        assertEquals(-550.0, byId[3L]!!.netBalance, 0.001)
        assertEquals(2, preview.suggestedTransfers.size)
        assertEquals(500.0, preview.suggestedTransfers[0].amount, 0.001)
        assertEquals(50.0, preview.suggestedTransfers[1].amount, 0.001)
    }

    @Test
    fun quickSplitCustomAmountReconcilesResidualAndDetectsMismatch() {
        val unbalanced = listOf(
            QuickSplitParticipantInput(1L, "Rahul", isSelf = true, bills = listOf(QuickSplitBillInput(1L, "Movie", 900.0)), customShareAmount = 500.0),
            QuickSplitParticipantInput(2L, "Priya", bills = listOf(QuickSplitBillInput(2L, "Food", 600.0)), customShareAmount = 400.0),
            QuickSplitParticipantInput(3L, "Aman", bills = emptyList(), customShareAmount = 400.0)
        )
        val badPreview = SplidEngine.computeQuickSplitPreview(unbalanced, SplidSplitMode.AMOUNT)
        assertFalse(badPreview.isBalanced)
        assertTrue(badPreview.suggestedTransfers.isEmpty())

        val balanced = listOf(
            QuickSplitParticipantInput(
                1L, "Rahul", isSelf = true,
                bills = listOf(QuickSplitBillInput(1L, "Movie", 500.0), QuickSplitBillInput(2L, "Snacks", 500.0)),
                customShareAmount = 333.33
            ),
            QuickSplitParticipantInput(
                2L, "Priya",
                bills = listOf(QuickSplitBillInput(3L, "Cab", 200.0)),
                customShareAmount = 500.00
            ),
            QuickSplitParticipantInput(
                3L, "Aman",
                bills = emptyList(),
                customShareAmount = 366.67
            )
        )
        val okPreview = SplidEngine.computeQuickSplitPreview(balanced, SplidSplitMode.AMOUNT)
        assertTrue(okPreview.isBalanced)

        val bills = listOf(1L to 500.0, 1L to 500.0, 2L to 200.0)
        val allocated = SplidEngine.allocateQuickSplitBillShares(
            bills = bills,
            participants = balanced,
            splitMode = SplidSplitMode.AMOUNT,
            targetSharesByTempId = okPreview.targetSharesByTempId
        )
        listOf(1L, 2L, 3L).forEach { id ->
            val sumForMember = SplidEngine.round2(allocated.sumOf { it[id] ?: 0.0 })
            assertEquals(okPreview.targetSharesByTempId[id]!!, sumForMember, 0.001)
        }
    }

    @Test
    fun quickSplitWeightedSharesMatchesPreviewAndPersistedGroupSummary() {
        val participants = listOf(
            QuickSplitParticipantInput(
                1L, "Rahul", isSelf = true, upiId = "rahul@upi",
                bills = listOf(QuickSplitBillInput(1L, "Movie", 900.0), QuickSplitBillInput(2L, "Popcorn", 300.0)),
                shareWeight = 1.0
            ),
            QuickSplitParticipantInput(
                2L, "Priya", upiId = "priya@upi",
                bills = listOf(QuickSplitBillInput(3L, "Food", 800.0)),
                shareWeight = 2.0
            ),
            QuickSplitParticipantInput(
                3L, "Aman",
                bills = emptyList(),
                shareWeight = 1.0
            )
        )

        val preview = SplidEngine.computeQuickSplitPreview(participants, SplidSplitMode.SHARES)
        assertTrue(preview.isBalanced)
        assertEquals(2000.0, preview.totalSpent, 0.001)
        assertEquals(500.0, preview.targetSharesByTempId[1L]!!, 0.001)
        assertEquals(1000.0, preview.targetSharesByTempId[2L]!!, 0.001)
        assertEquals(500.0, preview.targetSharesByTempId[3L]!!, 0.001)

        // Convert to full SplidGroupBundle via allocateQuickSplitBillShares and confirm identical transfers
        val billPairs = listOf(1L to 900.0, 1L to 300.0, 2L to 800.0)
        val allocated = SplidEngine.allocateQuickSplitBillShares(
            bills = billPairs,
            participants = participants,
            splitMode = SplidSplitMode.SHARES,
            targetSharesByTempId = preview.targetSharesByTempId
        )
        val members = participants.map { member(it.tempId, it.name, it.isSelf, it.upiId) }
        val entries = billPairs.mapIndexed { idx, (payerId, amt) ->
            SplidEntryWithSplits(
                entry = SplidEntryEntity(id = 10L + idx, groupId = 1, title = "Bill $idx", amount = amt, splitMode = SplidSplitMode.SHARES.code),
                payers = listOf(SplidEntryPayerEntity(entryId = 10L + idx, memberId = payerId, paidAmount = amt)),
                shares = allocated[idx].map { (mId, sAmt) ->
                    SplidEntryShareEntity(entryId = 10L + idx, memberId = mId, shareAmount = sAmt)
                }
            )
        }
        val bundle = SplidGroupBundle(
            group = SplidGroupEntity(id = 1, name = "Movie Night"),
            members = members,
            entries = entries
        )
        val summary = SplidEngine.computeGroupSummary(bundle)
        assertEquals(preview.suggestedTransfers.size, summary.suggestedTransfers.size)
        preview.suggestedTransfers.zip(summary.suggestedTransfers).forEach { (p, s) ->
            assertEquals(p.fromMemberId, s.fromMemberId)
            assertEquals(p.toMemberId, s.toMemberId)
            assertEquals(p.amount, s.amount, 0.001)
        }

        // Apply suggested transfers as PAYMENT entries and verify zeroed balances
        val settlements = summary.suggestedTransfers.mapIndexed { idx, t ->
            SplidEntryWithSplits(
                entry = SplidEntryEntity(id = 100L + idx, groupId = 1, title = "Settle", entryType = SplidEntryType.PAYMENT.code, amount = t.amount),
                payers = listOf(SplidEntryPayerEntity(entryId = 100L + idx, memberId = t.fromMemberId, paidAmount = t.amount)),
                shares = listOf(SplidEntryShareEntity(entryId = 100L + idx, memberId = t.toMemberId, shareAmount = t.amount))
            )
        }
        val finalBalances = SplidEngine.computeMemberBalances(members, entries + settlements)
        finalBalances.forEach { b ->
            assertTrue("Expected settled balance for ${b.member.name}, got ${b.netBalance}", abs(b.netBalance) <= 0.01)
        }
    }
}
