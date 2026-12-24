package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ExpenseEntity
import com.example.model.DefaultCategories
import com.example.model.PaymentMethod
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.Emerald500
import com.example.ui.theme.RoseExpense
import java.util.Locale

private data class QuickIncomeOption(val name: String, val icon: ImageVector, val color: Color)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PendingPaymentBanner(
    expense: ExpenseEntity,
    currencySymbol: String,
    onTagCategory: (categoryName: String) -> Unit,
    onDismiss: () -> Unit,
    appRole: com.example.model.AppRole = com.example.model.AppRole.EMPLOYEE,
    onApproveRoleCredit: ((categoryName: String, extraTag: String?) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isCredit = expense.type.equals("INCOME", ignoreCase = true)
    val paymentMethod = PaymentMethod.fromCode(expense.paymentMethod)

    val gradientColors = if (isCredit) {
        listOf(Emerald500, Color(0xFF10B981), Color(0xFF34D399))
    } else {
        listOf(Color(0xFF3B82F6), CyanAccent, Emerald500)
    }

    val badgeColor = if (isCredit) Emerald500 else CyanAccent

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pending_payment_banner")
            .border(
                width = 1.5.dp,
                brush = Brush.horizontalGradient(colors = gradientColors),
                shape = RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Pulse badge
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(badgeColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCredit) Icons.Default.ArrowDownward else Icons.Default.ElectricBolt,
                        contentDescription = if (isCredit) "Money Credited" else "Payment Debited",
                        tint = badgeColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    val creditHeader = when (appRole) {
                        com.example.model.AppRole.STUDENT -> "Payback from friends? (${paymentMethod.displayName})"
                        com.example.model.AppRole.EMPLOYEE -> "Mid-month credit (${paymentMethod.displayName})"
                        com.example.model.AppRole.BUSINESS_OWNER -> "Payment received (${paymentMethod.displayName})"
                    }
                    Text(
                        text = if (isCredit) creditHeader else "⚡ Debited via ${paymentMethod.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isCredit) Emerald500 else MaterialTheme.colorScheme.primary
                    )
                    val formattedAmount = if (expense.amount % 1.0 == 0.0) {
                        String.format(Locale.US, "%,d", expense.amount.toLong())
                    } else {
                        String.format(Locale.US, "%,.2f", expense.amount)
                    }
                    Text(
                        text = "${expense.title} • ${if (isCredit) "+" else "-"}$currencySymbol$formattedAmount",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            val creditPromptText = when (appRole) {
                com.example.model.AppRole.STUDENT -> "Offset expenses & restore your available budget:"
                com.example.model.AppRole.EMPLOYEE -> "Queued for next month so this month's budget stays locked:"
                com.example.model.AppRole.BUSINESS_OWNER -> "Tag payment to add immediately to live cashflow:"
            }
            Text(
                text = if (isCredit) creditPromptText else "Tap a category below to tag this transaction:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Category Chips
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isCredit) {
                    val incomeCategories = when (appRole) {
                        com.example.model.AppRole.STUDENT -> listOf(
                            QuickIncomeOption("Payback", Icons.Default.Redo, Emerald500),
                            QuickIncomeOption("Split Return", Icons.Default.AttachMoney, Color(0xFF06B6D4)),
                            QuickIncomeOption("Cashback", Icons.Default.CardGiftcard, Color(0xFFF59E0B)),
                            QuickIncomeOption("Allowance", Icons.Default.ArrowDownward, Color(0xFF6366F1))
                        )
                        com.example.model.AppRole.EMPLOYEE -> listOf(
                            QuickIncomeOption("Next Month", Icons.Default.Redo, Emerald500),
                            QuickIncomeOption("Refund", Icons.Default.AttachMoney, Color(0xFF06B6D4)),
                            QuickIncomeOption("Salary", Icons.Default.Work, Color(0xFF10B981)),
                            QuickIncomeOption("Cashback", Icons.Default.CardGiftcard, Color(0xFFF59E0B))
                        )
                        com.example.model.AppRole.BUSINESS_OWNER -> listOf(
                            QuickIncomeOption("Invoice", Icons.Default.Work, Emerald500),
                            QuickIncomeOption("Client", Icons.Default.AttachMoney, Color(0xFF06B6D4)),
                            QuickIncomeOption("Refund", Icons.Default.Redo, Color(0xFFF59E0B)),
                            QuickIncomeOption("Income", Icons.Default.ArrowDownward, Color(0xFF10B981))
                        )
                    }

                    incomeCategories.forEach { cat ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cat.color.copy(alpha = 0.15f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, cat.color.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .clickable {
                                    if (onApproveRoleCredit != null) {
                                        onApproveRoleCredit(
                                            DefaultCategories.INCOME.name,
                                            cat.name.replace(" ", "")
                                        )
                                    } else {
                                        onTagCategory(cat.name)
                                    }
                                }
                                .testTag("tag_chip_${cat.name}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = cat.icon,
                                    contentDescription = null,
                                    tint = cat.color,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = cat.name,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cat.color
                                )
                            }
                        }
                    }
                } else {
                    DefaultCategories.list.take(5).forEach { cat ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = cat.color.copy(alpha = 0.15f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, cat.color.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .clickable { onTagCategory(cat.name) }
                                .testTag("tag_chip_${cat.name}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = cat.icon,
                                    contentDescription = null,
                                    tint = cat.color,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = cat.name,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cat.color
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
