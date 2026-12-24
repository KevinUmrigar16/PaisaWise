package com.example.model

object CreditScope {
    const val PAYBACK_OFFSET = "PAYBACK_OFFSET"
    const val NEXT_MONTH_QUEUE = "NEXT_MONTH_QUEUE"
    const val LIVE_CASHFLOW = "LIVE_CASHFLOW"
}

enum class AppRole(
    val storageKey: String,
    val displayTitle: String,
    val shortBadge: String,
    val subtitle: String,
    val defaultPersonaLabel: String,
    val creditSummary: String,
    val budgetFieldLabel: String,
    val budgetHelperText: String,
    val onboardingHighlights: List<String>
) {
    STUDENT(
        storageKey = "STUDENT",
        displayTitle = "Student",
        shortBadge = "Student",
        subtitle = "Track allowance, split with friends & recover paybacks.",
        defaultPersonaLabel = "Student",
        creditSummary = "Friend paybacks offset expenses & restore your budget.",
        budgetFieldLabel = "Monthly Allowance / Budget",
        budgetHelperText = "Friends paying you back automatically adds back into this budget.",
        onboardingHighlights = listOf(
            "Paybacks restore budget",
            "Splits in dock",
            "No taxes or bills"
        )
    ),
    EMPLOYEE(
        storageKey = "EMPLOYEE",
        displayTitle = "Employee",
        shortBadge = "Employee",
        subtitle = "Stick to your fixed monthly salary budget & bills.",
        defaultPersonaLabel = "Salaried Professional",
        creditSummary = "Mid-month credits stay queued until next month begins.",
        budgetFieldLabel = "Monthly Salary / Spending Budget",
        budgetHelperText = "Mid-month credits won't inflate this month's spending limit.",
        onboardingHighlights = listOf(
            "Fixed monthly lock",
            "Mid-month credit queue",
            "Bills & claims"
        )
    ),
    BUSINESS_OWNER(
        storageKey = "BUSINESS_OWNER",
        displayTitle = "Business Owner",
        shortBadge = "Business",
        subtitle = "Live cashflow, vendor bills, invoices & tax tags.",
        defaultPersonaLabel = "Business Owner",
        creditSummary = "Incoming payments count immediately toward live cashflow.",
        budgetFieldLabel = "Monthly Operating Target",
        budgetHelperText = "Inflow and outflow stay live so you always see Net Cashflow.",
        onboardingHighlights = listOf(
            "Live net cashflow",
            "Invoices & tax tags",
            "Bills & reports"
        )
    );

    val capabilities: RoleCapabilities
        get() = when (this) {
            STUDENT -> RoleCapabilities(
                showBillsTab = false,
                showBillsQuickTile = false,
                showTaxOptions = false,
                showInvoiceTags = false,
                calculatorShowsTax = false,
                showFinancialYearFilter = false,
                presetTags = listOf("Friends", "Trip", "Food", "Hostel", "College", "Personal", "Payback"),
                reportFilterTags = listOf(
                    null to "All Records",
                    "Payback" to "Paybacks",
                    "Friends" to "Friends",
                    "Trip" to "Trip",
                    "Food" to "Food"
                ),
                reportScreenTitle = "Spending & Paybacks",
                reportDefaultTitle = "Monthly Spending Summary",
                billsTabLabel = "Splits",
                autoTagSubtitle = "Auto-apply tags (#Friends, #Trip, #Food) to alerts",
                calculatorSubtitle = "Split expenses with friends instantly",
                reportsSettingsTitle = "Spending & Payback Statements",
                reportsSettingsSubtitle = "Export clean PDF summaries of spend & recovered paybacks",
                defaultCreditScope = CreditScope.PAYBACK_OFFSET,
                customTagsPlaceholder = "e.g. Trip, Hostel, Friends",
                canLinkPaybackExpense = true
            )
            EMPLOYEE -> RoleCapabilities(
                showBillsTab = true,
                showBillsQuickTile = true,
                showTaxOptions = true,
                showInvoiceTags = false,
                calculatorShowsTax = true,
                showFinancialYearFilter = true,
                presetTags = listOf("Work", "Reimbursable", "TaxDeductible", "Health", "Personal", "Trip"),
                reportFilterTags = listOf(
                    null to "All Records",
                    "Reimbursable" to "#Reimbursable",
                    "TaxDeductible" to "#TaxDeductible",
                    "Work" to "#Work",
                    "Health" to "#Health"
                ),
                reportScreenTitle = "Reports & Claims",
                reportDefaultTitle = "Expense & Claim Statement",
                billsTabLabel = "Bills",
                autoTagSubtitle = "Auto-apply tags (#Work, #Tax, #Reimbursable) to alerts",
                calculatorSubtitle = "Split bills, add receipts & taxes",
                reportsSettingsTitle = "Tax & Reimbursement PDF Claims",
                reportsSettingsSubtitle = "Generate formatted A4 statements with company header",
                defaultCreditScope = CreditScope.NEXT_MONTH_QUEUE,
                customTagsPlaceholder = "e.g. Work, 80C, Reimbursement",
                canLinkPaybackExpense = false
            )
            BUSINESS_OWNER -> RoleCapabilities(
                showBillsTab = true,
                showBillsQuickTile = true,
                showTaxOptions = true,
                showInvoiceTags = true,
                calculatorShowsTax = true,
                showFinancialYearFilter = true,
                presetTags = listOf("Invoice", "Client", "TaxDeductible", "Reimbursable", "Work", "Vendor"),
                reportFilterTags = listOf(
                    null to "All Records",
                    "Invoice" to "#Invoice",
                    "Client" to "#Client",
                    "TaxDeductible" to "#TaxDeductible",
                    "Reimbursable" to "#Reimbursable"
                ),
                reportScreenTitle = "Cashflow & Tax Reports",
                reportDefaultTitle = "Cashflow & Invoice Statement",
                billsTabLabel = "Bills",
                autoTagSubtitle = "Auto-apply tags (#Invoice, #Client, #Tax) to alerts",
                calculatorSubtitle = "Calculate invoices, GST & bill splits",
                reportsSettingsTitle = "Cashflow, Invoice & Tax PDF Reports",
                reportsSettingsSubtitle = "Export A4 cashflow, invoice & tax-deductible statements",
                defaultCreditScope = CreditScope.LIVE_CASHFLOW,
                customTagsPlaceholder = "e.g. Invoice, GST, ClientName",
                canLinkPaybackExpense = false
            )
        }

    companion object {
        fun fromStorageKey(key: String?): AppRole {
            return entries.firstOrNull { it.storageKey.equals(key?.trim(), ignoreCase = true) }
                ?: EMPLOYEE
        }

        fun fromPersona(persona: String?): AppRole {
            val normalized = persona?.trim()?.lowercase().orEmpty()
            return when {
                normalized.contains("student") || normalized.contains("college") -> STUDENT
                normalized.contains("business") ||
                    normalized.contains("owner") ||
                    normalized.contains("freelanc") ||
                    normalized.contains("consult") ||
                    normalized.contains("tech") ||
                    normalized.contains("crypto") -> BUSINESS_OWNER
                else -> EMPLOYEE
            }
        }
    }
}

data class RoleCapabilities(
    val showBillsTab: Boolean,
    val showBillsQuickTile: Boolean,
    val showTaxOptions: Boolean,
    val showInvoiceTags: Boolean,
    val calculatorShowsTax: Boolean,
    val showFinancialYearFilter: Boolean,
    val presetTags: List<String>,
    val reportFilterTags: List<Pair<String?, String>>,
    val reportScreenTitle: String,
    val reportDefaultTitle: String,
    val billsTabLabel: String,
    val autoTagSubtitle: String,
    val calculatorSubtitle: String,
    val reportsSettingsTitle: String,
    val reportsSettingsSubtitle: String,
    val defaultCreditScope: String,
    val customTagsPlaceholder: String,
    val canLinkPaybackExpense: Boolean
)
