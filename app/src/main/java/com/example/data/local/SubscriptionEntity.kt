package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val merchantTitle: String,
    val amount: Double,
    val category: String = "Bills & Utilities",
    val billingCycle: String = "MONTHLY", // "WEEKLY", "MONTHLY", "QUARTERLY", "YEARLY"
    val nextDueDate: Long = System.currentTimeMillis(),
    val reminderDaysBefore: Int = 3,
    val paymentMethod: String = "BANK_UPI",
    val isActive: Boolean = true,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    /**
     * Calculates the annualized cost of this subscription.
     */
    val annualCost: Double
        get() = when (billingCycle.uppercase()) {
            "WEEKLY" -> amount * 52.0
            "MONTHLY" -> amount * 12.0
            "QUARTERLY" -> amount * 4.0
            "YEARLY" -> amount
            else -> amount * 12.0
        }
}
