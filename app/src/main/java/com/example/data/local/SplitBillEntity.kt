package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "split_bills")
data class SplitBillEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val expenseId: Long? = null,
    val title: String,
    val totalAmount: Double,
    val splitType: String = "EQUAL", // "EQUAL", "EXACT"
    val payerName: String = "You",
    val upiId: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isFullySettled: Boolean = false,
    val note: String = ""
)
