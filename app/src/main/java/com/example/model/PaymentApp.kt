package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Money
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class PaymentMethod(
    val code: String,
    val displayName: String,
    val packageName: String?,
    val isCash: Boolean,
    val brandColor: Color,
    val icon: ImageVector
) {
    CASH(
        code = "CASH",
        displayName = "Cash",
        packageName = null,
        isCash = true,
        brandColor = Color(0xFFF59E0B), // Warm Amber
        icon = Icons.Default.Money
    ),
    GPAY(
        code = "GPAY",
        displayName = "Google Pay",
        packageName = "com.google.android.apps.nbu.paisa.user",
        isCash = false,
        brandColor = Color(0xFF4285F4), // Google Blue
        icon = Icons.Default.Payments
    ),
    PHONEPE(
        code = "PHONEPE",
        displayName = "PhonePe",
        packageName = "com.phonepe.app",
        isCash = false,
        brandColor = Color(0xFF5F259F), // PhonePe Purple
        icon = Icons.Default.PhoneAndroid
    ),
    PAYTM(
        code = "PAYTM",
        displayName = "Paytm",
        packageName = "net.one97.paytm",
        isCash = false,
        brandColor = Color(0xFF00BAF2), // Paytm Cyan
        icon = Icons.Default.QrCode
    ),
    AMAZON_PAY(
        code = "AMAZON_PAY",
        displayName = "Amazon Pay",
        packageName = "in.amazon.mShop.android.shopping",
        isCash = false,
        brandColor = Color(0xFFFF9900), // Amazon Orange
        icon = Icons.Default.ShoppingBag
    ),
    CRED(
        code = "CRED",
        displayName = "CRED",
        packageName = "club.cred.android",
        isCash = false,
        brandColor = Color(0xFF1E293B), // CRED Dark
        icon = Icons.Default.CreditCard
    ),
    BANK_UPI(
        code = "BANK_UPI",
        displayName = "Bank / UPI",
        packageName = null,
        isCash = false,
        brandColor = Color(0xFF10B981), // Emerald
        icon = Icons.Default.AccountBalance
    ),
    OTHER_DIGITAL(
        code = "OTHER_DIGITAL",
        displayName = "Other Digital",
        packageName = null,
        isCash = false,
        brandColor = Color(0xFF06B6D4), // Cyan
        icon = Icons.Default.CreditCard
    );

    companion object {
        fun fromCode(code: String): PaymentMethod {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: OTHER_DIGITAL
        }

        fun fromPackage(pkg: String): PaymentMethod {
            return when {
                pkg.contains("messaging", ignoreCase = true) || pkg.contains("mms", ignoreCase = true) || pkg.contains("sms", ignoreCase = true) -> BANK_UPI
                pkg.contains("paisa", ignoreCase = true) || (pkg.contains("google", ignoreCase = true) && pkg.contains("pay", ignoreCase = true)) || pkg == "com.google.android.apps.nbu.paisa.user" -> GPAY
                pkg.contains("phonepe", ignoreCase = true) -> PHONEPE
                pkg.contains("paytm", ignoreCase = true) -> PAYTM
                pkg.contains("amazon", ignoreCase = true) -> AMAZON_PAY
                pkg.contains("cred", ignoreCase = true) -> CRED
                pkg.contains("bhim", ignoreCase = true) || pkg.contains("npci", ignoreCase = true) -> BANK_UPI
                else -> BANK_UPI
            }
        }
    }
}
