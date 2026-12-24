package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "auto_tag_rules")
data class AutoTagRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val ruleName: String,
    val keyword: String,
    val matchField: String = "ANY", // "TITLE", "NOTE", "ANY"
    val assignedCategory: String? = null,
    val assignedTags: String = "", // comma-separated, e.g. "Work, Reimbursable"
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
