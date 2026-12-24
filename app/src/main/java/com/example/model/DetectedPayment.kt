package com.example.model

data class DetectedPayment(
    val amount: Double,
    val merchantOrPayee: String,
    val paymentMethod: PaymentMethod,
    val rawText: String,
    val isDebit: Boolean = true,
    val timestamp: Long = System.currentTimeMillis(),
    val isAtmWithdrawal: Boolean = false
)
