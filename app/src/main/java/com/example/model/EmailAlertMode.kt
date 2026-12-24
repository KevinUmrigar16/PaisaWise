package com.example.model

enum class EmailAlertMode(
    val storageKey: String,
    val shortLabel: String
) {
    UP_TO_500_DEBITS(
        storageKey = "UP_TO_500_DEBITS",
        shortLabel = "Up to 500"
    ),
    ALL_AMOUNTS(
        storageKey = "ALL_AMOUNTS",
        shortLabel = "All Amounts"
    ),
    CUSTOM_DEBIT_LIMIT(
        storageKey = "CUSTOM_DEBIT_LIMIT",
        shortLabel = "Custom Limit"
    );

    companion object {
        const val DEFAULT_EMAIL_THRESHOLD = 500.0
        const val EMAIL_DEDUPLICATE_WINDOW_MS = 5 * 60 * 1000L // 5 minutes

        fun fromStorageKey(key: String?): EmailAlertMode {
            return entries.firstOrNull { it.storageKey.equals(key?.trim(), ignoreCase = true) }
                ?: UP_TO_500_DEBITS
        }
    }
}
