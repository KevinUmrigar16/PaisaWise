package com.example.util

import com.example.data.local.AutoTagRuleEntity

data class RuleEvaluationResult(
    val matchedRuleName: String? = null,
    val suggestedCategory: String? = null,
    val tags: List<String> = emptyList()
)

object AutoTagEngine {

    val PRESET_DEFAULT_RULES = listOf(
        AutoTagRuleEntity(
            ruleName = "Cabs & Commute",
            keyword = "uber, ola, rapido, metro, yulu, quickride, fastag",
            matchField = "TITLE",
            assignedCategory = "Transportation",
            assignedTags = "Work, Reimbursable"
        ),
        AutoTagRuleEntity(
            ruleName = "Medical & Pharmacy",
            keyword = "apollo, pharmeasy, 1mg, netmeds, medplus, clinic, hospital, diagnostic",
            matchField = "TITLE",
            assignedCategory = "Healthcare",
            assignedTags = "TaxDeductible, Health"
        ),
        AutoTagRuleEntity(
            ruleName = "Dining & Delivery",
            keyword = "swiggy, zomato, starbucks, mcdonalds, dominos, burger king, chai point, cafe",
            matchField = "TITLE",
            assignedCategory = "Food & Dining",
            assignedTags = "Food"
        ),
        AutoTagRuleEntity(
            ruleName = "Broadband & Utilities",
            keyword = "airtel, jio, vi, bescom, electricity, tata play, broadband, wifi",
            matchField = "TITLE",
            assignedCategory = "Bills & Utilities",
            assignedTags = "Reimbursable, Utility"
        ),
        AutoTagRuleEntity(
            ruleName = "Tax Saving Investments & Insurance",
            keyword = "lic, hdfc life, max life, icici pru, elss, mutual fund, groww, zerodha, nps",
            matchField = "TITLE",
            assignedCategory = "Investment",
            assignedTags = "TaxDeductible, 80C"
        )
    )

    fun evaluate(
        title: String,
        note: String,
        activeRules: List<AutoTagRuleEntity>
    ): RuleEvaluationResult {
        val lowerTitle = title.lowercase()
        val lowerNote = note.lowercase()
        val collectedTags = mutableSetOf<String>()
        var assignedCategory: String? = null
        var matchedRuleName: String? = null

        for (rule in activeRules) {
            if (!rule.isEnabled) continue
            val keywords = rule.keyword.split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() }
            val matched = keywords.any { kw ->
                when (rule.matchField.uppercase()) {
                    "TITLE" -> lowerTitle.contains(kw)
                    "NOTE" -> lowerNote.contains(kw)
                    else -> lowerTitle.contains(kw) || lowerNote.contains(kw)
                }
            }
            if (matched) {
                if (matchedRuleName == null) {
                    matchedRuleName = rule.ruleName
                }
                if (assignedCategory == null && !rule.assignedCategory.isNullOrBlank()) {
                    assignedCategory = rule.assignedCategory
                }
                rule.assignedTags.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach {
                    collectedTags.add(it)
                }
            }
        }

        return RuleEvaluationResult(
            matchedRuleName = matchedRuleName,
            suggestedCategory = assignedCategory,
            tags = collectedTags.toList()
        )
    }
}
