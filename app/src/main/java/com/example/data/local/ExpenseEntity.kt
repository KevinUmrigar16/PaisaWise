package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val amount: Double,
    val type: String = "EXPENSE", // "EXPENSE" or "INCOME"
    val category: String, // "Food & Drinks", "Shopping", "Transport", "Groceries", "Bills & Utilities", "Entertainment", "Health", "Other"
    val paymentMethod: String, // "CASH", "GPAY", "PHONEPE", "PAYTM", "AMAZON_PAY", "CRED", "BANK_UPI", "OTHER_DIGITAL"
    val isCash: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
    val note: String = "",
    val isAutoDetected: Boolean = false,
    val detectedPackage: String? = null,
    val status: String = "TAGGED", // "TAGGED", "PENDING_REVIEW"
    val tags: String = "", // comma-separated e.g. "Work, Reimbursable, TaxDeductible"
    val isReimbursement: Boolean = false,
    val linkedExpenseId: Long? = null,
    val creditScope: String = com.example.model.CreditScope.LIVE_CASHFLOW
)
