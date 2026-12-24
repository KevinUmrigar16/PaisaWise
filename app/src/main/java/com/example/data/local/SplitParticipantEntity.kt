package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "split_participants",
    foreignKeys = [
        ForeignKey(
            entity = SplitBillEntity::class,
            parentColumns = ["id"],
            childColumns = ["splitBillId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("splitBillId")]
)
data class SplitParticipantEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val splitBillId: Long,
    val participantName: String,
    val shareAmount: Double,
    val isPaid: Boolean = false,
    val paidAt: Long? = null,
    val phoneOrUpi: String = "",
    val isSelf: Boolean = false
)
