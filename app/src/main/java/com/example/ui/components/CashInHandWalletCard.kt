package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalAtm
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.Emerald500
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun CashInHandWalletCard(
    cashBalance: Double,
    currencySymbol: String,
    onOpenAdjustDialog: () -> Unit,
    onLogCashExpense: () -> Unit,
    modifier: Modifier = Modifier,
    walletCapacity: Double = max(cashBalance, 2500.0),
    rawCashBalance: Double = cashBalance
) {
    val hasDecimals = (cashBalance % 1.0 != 0.0) || (walletCapacity % 1.0 != 0.0)
    val formatter = remember(hasDecimals) {
        NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = if (hasDecimals) 2 else 0
            minimumFractionDigits = 0
        }
    }
    val formattedBalance = "$currencySymbol${formatter.format(cashBalance)}"
    val effectiveCapacity = max(walletCapacity, cashBalance).coerceAtLeast(0.0)
    val formattedCapacity = "$currencySymbol${formatter.format(effectiveCapacity)}"

    val rawRatio = if (effectiveCapacity > 0.0) {
        (cashBalance / effectiveCapacity).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedFill by animateFloatAsState(
        targetValue = rawRatio,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = MotionPhysics.SNAPPY_DAMPING,
            stiffness = MotionPhysics.GLIDE_STIFFNESS
        ),
        label = "wallet_meter_fill"
    )
    val percentRemaining = (rawRatio * 100f).roundToInt().coerceIn(0, 100)
    val isOverdrawn = rawCashBalance < -0.005
    val overdrawnAmount = if (isOverdrawn) abs(rawCashBalance) else 0.0
    val formattedOverdraft = "$currencySymbol${formatter.format(overdrawnAmount)}"

    val meterBrush = remember(isOverdrawn, percentRemaining) {
        when {
            isOverdrawn || percentRemaining < 15 -> Brush.horizontalGradient(
                colors = listOf(RoseExpense, RoseExpense.copy(alpha = 0.85f))
            )
            percentRemaining < 40 -> Brush.horizontalGradient(
                colors = listOf(AmberCash, AmberCash.copy(alpha = 0.85f))
            )
            else -> Brush.horizontalGradient(
                colors = listOf(Emerald500, AmberCash)
            )
        }
    }

    val statusColor = when {
        isOverdrawn || percentRemaining < 15 -> RoseExpense
        percentRemaining < 40 -> AmberCash
        else -> Emerald500
    }

    val statusLabel = when {
        isOverdrawn -> "Exceeded wallet by $formattedOverdraft"
        effectiveCapacity <= 0.0 -> "Tap Set Balance to initialize wallet"
        percentRemaining == 0 -> "Wallet empty (0% left)"
        percentRemaining < 20 -> "Low cash ($percentRemaining% left)"
        else -> "$percentRemaining% of $formattedCapacity left"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .motionPressScale(0.985f)
            .testTag("cash_in_hand_wallet_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = AmberCash.copy(alpha = 0.08f)
        ),
        border = androidx.compose.foundation.BorderStroke(1.2.dp, AmberCash.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .motionSpotlightGlow(
                    glowColor = AmberCash,
                    cornerRadius = 22.dp,
                    borderWidth = 1.2.dp,
                    baseGlowAlpha = 0.12f
                )
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(AmberCash.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Wallet,
                            contentDescription = "Wallet",
                            tint = AmberCash,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "Cash in Hand",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Physical Wallet Meter",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = AmberCash
                        )
                    }
                }

                // Edit/Count Cash Button
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AmberCash.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .motionPressScale(0.95f)
                        .clickable { onOpenAdjustDialog() }
                        .testTag("edit_cash_wallet_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit balance",
                            tint = AmberCash,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Set Balance",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AmberCash
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Current Available Cash",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    SlidingNumberTicker(
                        formattedText = formattedBalance,
                        numericValue = cashBalance,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("cash_in_hand_balance_text")
                    )
                }

                Button(
                    onClick = onLogCashExpense,
                    colors = ButtonDefaults.buttonColors(containerColor = AmberCash),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("wallet_log_cash_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Log Cash",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // FIX: Visual Physical Wallet Meter Progress Bar & Capacity Breakdown
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("physical_wallet_meter_bar_section")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                    if (effectiveCapacity > 0.0) {
                        val cashUsed = (effectiveCapacity - cashBalance).coerceAtLeast(0.0)
                        Text(
                            text = "Spent: $currencySymbol${formatter.format(cashUsed)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = animatedFill)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(meterBrush)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalAtm,
                        contentDescription = null,
                        tint = AmberCash,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Auto-deducts when cash is spent and restores automatically if deleted.",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
