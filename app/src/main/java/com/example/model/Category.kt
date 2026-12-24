package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class ExpenseCategory(
    val name: String,
    val color: Color,
    val icon: ImageVector,
    val defaultKeywords: List<String> = emptyList()
)

object DefaultCategories {
    val FOOD = ExpenseCategory(
        name = "Food & Dining",
        color = Color(0xFFF97316), // Vibrant Orange
        icon = Icons.Default.Restaurant,
        defaultKeywords = listOf("swiggy", "zomato", "restaurant", "cafe", "starbucks", "mcdonalds", "burger", "pizza", "dining", "chai", "coffee", "baker")
    )
    val GROCERIES = ExpenseCategory(
        name = "Groceries",
        color = Color(0xFF10B981), // Emerald Green
        icon = Icons.Default.ShoppingCart,
        defaultKeywords = listOf("blinkit", "zepto", "instamart", "bigbasket", "supermarket", "grocery", "vegetable", "milk", "mart", "store")
    )
    val SHOPPING = ExpenseCategory(
        name = "Shopping",
        color = Color(0xFFEC4899), // Pink
        icon = Icons.Default.ShoppingBag,
        defaultKeywords = listOf("amazon", "flipkart", "myntra", "ajio", "zara", "h&m", "retail", "clothing", "electronics", "mall")
    )
    val TRANSPORT = ExpenseCategory(
        name = "Transport & Fuel",
        color = Color(0xFF3B82F6), // Blue
        icon = Icons.Default.DirectionsCar,
        defaultKeywords = listOf("uber", "ola", "rapido", "metro", "fuel", "petrol", "diesel", "parking", "toll", "auto", "taxi", "bus", "train")
    )
    val BILLS = ExpenseCategory(
        name = "Bills & Utilities",
        color = Color(0xFF8B5CF6), // Purple
        icon = Icons.Default.Lightbulb,
        defaultKeywords = listOf("electricity", "recharge", "airtel", "jio", "vi", "broadband", "wifi", "water", "gas", "rent", "maintenance", "dth")
    )
    val ENTERTAINMENT = ExpenseCategory(
        name = "Entertainment",
        color = Color(0xFFE11D48), // Rose
        icon = Icons.Default.Movie,
        defaultKeywords = listOf("netflix", "spotify", "prime", "hotstar", "cinema", "movie", "bookmyshow", "games", "gaming")
    )
    val HEALTH = ExpenseCategory(
        name = "Health & Medical",
        color = Color(0xFF14B8A6), // Teal
        icon = Icons.Default.Favorite,
        defaultKeywords = listOf("pharmacy", "apollo", "medplus", "doctor", "hospital", "clinic", "lab", "medicine", "health")
    )
    val EDUCATION = ExpenseCategory(
        name = "Education",
        color = Color(0xFF6366F1), // Indigo
        icon = Icons.Default.School,
        defaultKeywords = listOf("course", "books", "tuition", "school", "college", "udemy", "coursera")
    )
    val INVESTMENT = ExpenseCategory(
        name = "Investment",
        color = Color(0xFFF59E0B), // Gold / Amber
        icon = Icons.Default.TrendingUp,
        defaultKeywords = listOf("groww", "zerodha", "upstox", "angel one", "mutual fund", "sip", "stocks", "gold", "fd", "ppf", "nps", "elss", "investment", "shares", "etf", "crypto")
    )
    val INCOME = ExpenseCategory(
        name = "Income & Salary",
        color = Color(0xFF10B981), // Emerald Green
        icon = Icons.Default.AccountBalance,
        defaultKeywords = listOf("salary", "refund", "cashback", "credited", "deposit", "dividend", "interest", "income")
    )
    val OTHER = ExpenseCategory(
        name = "Other",
        color = Color(0xFF64748B), // Slate
        icon = Icons.Default.Category,
        defaultKeywords = emptyList()
    )

    val list: List<ExpenseCategory> = listOf(
        FOOD,
        GROCERIES,
        SHOPPING,
        TRANSPORT,
        BILLS,
        ENTERTAINMENT,
        HEALTH,
        EDUCATION,
        INVESTMENT,
        INCOME,
        OTHER
    )

    fun findByName(name: String): ExpenseCategory {
        // FIX: Normalize legacy or auto-tag category aliases to canonical categories so icons and colors always match
        val normalized = name.trim()
        return when {
            normalized.equals("Transportation", ignoreCase = true) ||
                normalized.equals("Transport", ignoreCase = true) -> TRANSPORT
            normalized.equals("Healthcare", ignoreCase = true) ||
                normalized.equals("Health & Fitness", ignoreCase = true) ||
                normalized.equals("Medical", ignoreCase = true) -> HEALTH
            normalized.equals("Investments", ignoreCase = true) ||
                normalized.equals("Mutual Funds", ignoreCase = true) -> INVESTMENT
            normalized.equals("Salary", ignoreCase = true) ||
                normalized.equals("Income", ignoreCase = true) -> INCOME
            else -> list.firstOrNull { it.name.equals(normalized, ignoreCase = true) } ?: OTHER
        }
    }

    fun guessCategory(merchantOrTitle: String): ExpenseCategory {
        val lower = merchantOrTitle.lowercase()
        for (cat in list) {
            if (cat.defaultKeywords.any { lower.contains(it) }) {
                return cat
            }
        }
        return OTHER
    }
}
