package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "budgets")
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val category: String, // "OVERALL", or category name like "Food & Drinks"
    val monthlyLimit: Double,
    val monthYear: String = "" // e.g. "2026-09" or empty for recurring monthly
)
