package com.example.data.local

import androidx.room.Embedded
import androidx.room.Relation

data class SplitBillWithParticipants(
    @Embedded val bill: SplitBillEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "splitBillId"
    )
    val participants: List<SplitParticipantEntity>
) {
    val totalPendingOwedToYou: Double
        get() = participants.filter { !it.isSelf && !it.isPaid }.sumOf { it.shareAmount }

    val totalSettledAmount: Double
        get() = participants.filter { !it.isSelf && it.isPaid }.sumOf { it.shareAmount }

    val settledParticipantsCount: Int
        get() = participants.filter { !it.isSelf && it.isPaid }.size

    val pendingParticipantsCount: Int
        get() = participants.filter { !it.isSelf && !it.isPaid }.size

    val isAllSettled: Boolean
        get() = participants.filter { !it.isSelf }.all { it.isPaid }
}
