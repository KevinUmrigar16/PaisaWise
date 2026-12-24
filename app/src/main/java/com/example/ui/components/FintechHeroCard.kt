package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberCash
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.Emerald900
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.TealAccent
import java.util.Calendar
import java.util.Locale

import com.example.ui.theme.currentRolePalette
import com.example.ui.theme.isAppInDarkTheme

@Composable
fun FintechHeroCard(
    monthlySpend: Double,
    overallBudget: Double,
    currencySymbol: String,
    isMasked: Boolean,
    onToggleMask: () -> Unit,
    onNavigateToBudgets: () -> Unit,
    roleSnapshot: com.example.util.RoleBudgetSnapshot? = null,
    modifier: Modifier = Modifier
) {
    val isDark = isAppInDarkTheme()
    val rolePalette = currentRolePalette()
    val role = roleSnapshot?.role ?: com.example.model.AppRole.EMPLOYEE
    val effectiveSpend = roleSnapshot?.effectiveMonthlySpend ?: monthlySpend
    val budgetProgress = if (overallBudget > 0) (effectiveSpend / overallBudget).toFloat().coerceIn(0f, 1f) else 0f
    val budgetPercent = if (overallBudget > 0) (effectiveSpend / overallBudget * 100).toInt() else 0
    val remainingBudget = (overallBudget - effectiveSpend).coerceAtLeast(0.0)

    // Calculate safe daily spending recommendation
    val cal = Calendar.getInstance()
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val currentDay = cal.get(Calendar.DAY_OF_MONTH)
    val remainingDays = (daysInMonth - currentDay + 1).coerceAtLeast(1)
    val safeToSpendDaily = if (remainingBudget > 0) remainingBudget / remainingDays else 0.0

    val animatedProgress by animateFloatAsState(
        targetValue = budgetProgress,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = MotionPhysics.SNAPPY_DAMPING,
            stiffness = MotionPhysics.GLIDE_STIFFNESS
        ),
        label = "budget_progress"
    )

    val cardGradientColors = rolePalette.heroGradient
    val softHeroLabelColor = if (isDark) {
        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
    } else {
        Color.White.copy(alpha = 0.90f)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .motionPressScale(0.985f)
            .testTag("hero_financial_card"),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 6.dp else 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush = Brush.linearGradient(colors = cardGradientColors))
                .border(
                    width = 1.2.dp,
                    color = if (isDark) rolePalette.accentLight.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(26.dp)
                )
                .motionSpotlightGlow(
                    glowColor = rolePalette.accentLight,
                    cornerRadius = 26.dp,
                    borderWidth = 1.3.dp,
                    baseGlowAlpha = 0.14f
                )
                .padding(22.dp)
        ) {
            // Ambient neon glow circles
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .align(Alignment.TopEnd)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                rolePalette.secondaryPop.copy(alpha = 0.22f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                // Top Row: Tag, Chip Art & Eye Privacy Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = rolePalette.accent.copy(alpha = 0.22f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, rolePalette.accentLight.copy(alpha = 0.38f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Wallet,
                                    contentDescription = null,
                                    tint = if (isDark) rolePalette.accentLight else Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when (role) {
                                        com.example.model.AppRole.STUDENT -> "Net Spend (Student)"
                                        com.example.model.AppRole.BUSINESS_OWNER -> "Net Cashflow"
                                        com.example.model.AppRole.EMPLOYEE -> "Monthly Spending"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isDark) MaterialTheme.colorScheme.onPrimaryContainer else Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Eye toggle button
                        IconButton(
                            onClick = onToggleMask,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (isMasked) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (isMasked) "Show balance" else "Hide balance",
                                tint = softHeroLabelColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Budget Status Pill
                    val statusColor = when {
                        budgetPercent > 100 -> RoseExpense
                        budgetPercent > 80 -> AmberCash
                        else -> Emerald400
                    }
                    val statusText = when {
                        budgetPercent > 100 -> "Over Budget ($budgetPercent%)"
                        budgetPercent > 80 -> "Warning ($budgetPercent%)"
                        else -> "$budgetPercent% of Limit"
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = statusColor.copy(alpha = 0.22f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
                        modifier = Modifier.clickable { onNavigateToBudgets() }
                    ) {
                        Text(
                            text = statusText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Primary Metric with Smooth Number Counter (unchanged animation!)
                val primaryDisplayAmount = if (role == com.example.model.AppRole.BUSINESS_OWNER && roleSnapshot != null) {
                    kotlin.math.abs(roleSnapshot.netCashflow)
                } else {
                    effectiveSpend
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (role == com.example.model.AppRole.BUSINESS_OWNER && roleSnapshot != null && !isMasked) {
                        Text(
                            text = if (roleSnapshot.netCashflow >= 0) "+" else "-",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (roleSnapshot.netCashflow >= 0) Emerald400 else RoseExpense
                        )
                    }
                    AnimatedAmountText(
                        amount = primaryDisplayAmount,
                        currencySymbol = currencySymbol,
                        isMasked = isMasked,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Limit subtitle with clickable link to Budgets
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable { onNavigateToBudgets() }
                ) {
                    Text(
                        text = when (role) {
                            com.example.model.AppRole.STUDENT -> "Allowance Budget: "
                            com.example.model.AppRole.BUSINESS_OWNER -> "Operating Target: "
                            com.example.model.AppRole.EMPLOYEE -> "Monthly Spending Cap: "
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = softHeroLabelColor
                    )
                    AnimatedAmountText(
                        amount = overallBudget,
                        currencySymbol = currencySymbol,
                        isMasked = isMasked,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        showDecimals = false
                    )
                }

                // Role-Specific Secondary Breakdown Strip
                if (roleSnapshot != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    when (role) {
                        com.example.model.AppRole.STUDENT -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(alpha = 0.22f))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Gross", fontSize = 10.sp, color = softHeroLabelColor.copy(alpha = 0.8f))
                                    AnimatedAmountText(
                                        amount = roleSnapshot.grossSpend,
                                        currencySymbol = currencySymbol,
                                        isMasked = isMasked,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        showDecimals = false
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Recovered", fontSize = 10.sp, color = Emerald400)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (!isMasked && roleSnapshot.recoveredCredits > 0) {
                                            Text("+", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Emerald400)
                                        }
                                        AnimatedAmountText(
                                            amount = roleSnapshot.recoveredCredits,
                                            currencySymbol = currencySymbol,
                                            isMasked = isMasked,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Emerald400,
                                            showDecimals = false
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Available", fontSize = 10.sp, color = softHeroLabelColor.copy(alpha = 0.8f))
                                    AnimatedAmountText(
                                        amount = roleSnapshot.availableBudget,
                                        currencySymbol = currencySymbol,
                                        isMasked = isMasked,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        showDecimals = false
                                    )
                                }
                            }
                        }
                        com.example.model.AppRole.EMPLOYEE -> {
                            if (roleSnapshot.queuedNextMonthCredits > 0.0) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.Black.copy(alpha = 0.24f),
                                    border = androidx.compose.foundation.BorderStroke(0.8.dp, Color.White.copy(alpha = 0.16f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Queued for next month:",
                                            fontSize = 11.sp,
                                            color = softHeroLabelColor,
                                            fontWeight = FontWeight.Medium
                                        )
                                        AnimatedAmountText(
                                            amount = roleSnapshot.queuedNextMonthCredits,
                                            currencySymbol = currencySymbol,
                                            isMasked = isMasked,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            showDecimals = false
                                        )
                                    }
                                }
                            }
                        }
                        com.example.model.AppRole.BUSINESS_OWNER -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(alpha = 0.22f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Inflow", fontSize = 10.sp, color = Emerald400)
                                    AnimatedAmountText(
                                        amount = roleSnapshot.totalInflow,
                                        currencySymbol = currencySymbol,
                                        isMasked = isMasked,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Emerald400,
                                        showDecimals = false
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Outflow", fontSize = 10.sp, color = RoseExpense)
                                    AnimatedAmountText(
                                        amount = roleSnapshot.grossSpend,
                                        currencySymbol = currencySymbol,
                                        isMasked = isMasked,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RoseExpense,
                                        showDecimals = false
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Progress Bar with rounded track
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = when {
                        budgetPercent > 100 -> RoseExpense
                        budgetPercent > 80 -> AmberCash
                        else -> if (isDark) rolePalette.accentLight else Color.White
                    },
                    trackColor = Color.White.copy(alpha = 0.15f)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom Sub-Row: Safe to Spend Today & Days Remaining
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.28f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (safeToSpendDaily > 0) Emerald400 else RoseExpense)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Daily Safe Spend: ",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = softHeroLabelColor
                        )
                        AnimatedAmountText(
                            amount = safeToSpendDaily,
                            currencySymbol = currencySymbol,
                            isMasked = isMasked,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (safeToSpendDaily > 0) Color.White else RoseExpense,
                            showDecimals = false
                        )
                    }

                    Text(
                        text = "$remainingDays days left",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = softHeroLabelColor
                    )
                }
            }
        }
    }
}
