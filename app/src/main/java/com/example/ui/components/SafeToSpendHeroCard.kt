package com.example.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.ui.theme.OutfitFamily
import com.example.ui.theme.RoseExpense
import com.example.ui.theme.TealAccent
import com.example.util.SafeSpendStatus
import com.example.util.SafeToSpendCalculation
import java.text.NumberFormat
import java.util.Locale

@Composable
fun SafeToSpendHeroCard(
    calculation: SafeToSpendCalculation,
    currencySymbol: String,
    onInspectBreakdown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val numberFormat = remember {
        NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 0
            minimumFractionDigits = 0
        }
    }

    val statusColor by animateColorAsState(
        targetValue = when (calculation.status) {
            SafeSpendStatus.COMFORTABLE -> Emerald500
            SafeSpendStatus.CAREFUL -> AmberCash
            SafeSpendStatus.OVER_BUDGET -> RoseExpense
        },
        animationSpec = tween(400),
        label = "status_color"
    )

    val statusBadgeLabel = when (calculation.status) {
        SafeSpendStatus.COMFORTABLE -> "🟢 Comfortable Pace"
        SafeSpendStatus.CAREFUL -> "🟡 Careful"
        SafeSpendStatus.OVER_BUDGET -> "🔴 Over Budget"
    }

    val dailyProgress = if (calculation.dailyAllowance > 0) {
        (calculation.todaySpent / calculation.dailyAllowance).toFloat().coerceIn(0f, 1f)
    } else 1f

    val animatedProgress by animateFloatAsState(
        targetValue = dailyProgress,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = MotionPhysics.SNAPPY_DAMPING,
            stiffness = MotionPhysics.GLIDE_STIFFNESS
        ),
        label = "daily_spend_progress"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .motionPressScale(0.985f)
            .clickable { onInspectBreakdown() }
            .testTag("safe_to_spend_hero_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.2.dp,
            statusColor.copy(alpha = 0.35f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .motionSpotlightGlow(
                    glowColor = statusColor,
                    cornerRadius = 22.dp,
                    borderWidth = 1.2.dp,
                    baseGlowAlpha = 0.11f
                )
                .padding(18.dp)
        ) {
            // Header Row with Status Badge & Inspect icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "SAFE TO SPEND TODAY",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = 0.6.sp
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(0.6.dp, statusColor.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = statusBadgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Big Daily Allowance Amount + Explanation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    SlidingNumberTicker(
                        formattedText = "$currencySymbol${numberFormat.format(calculation.dailyAllowance)}",
                        numericValue = calculation.dailyAllowance,
                        fontSize = 32.sp,
                        fontFamily = OutfitFamily,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Remaining today: " + if (calculation.remainingToday >= 0) {
                            "$currencySymbol${numberFormat.format(calculation.remainingToday)}"
                        } else {
                            "-$currencySymbol${numberFormat.format(-calculation.remainingToday)} (Exceeded)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (calculation.remainingToday >= 0) statusColor else RoseExpense
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.clickable { onInspectBreakdown() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "View Math",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Formula",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Daily Progress Bar (Today's Spend vs Allowance)
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Today's spend: $currencySymbol${numberFormat.format(calculation.todaySpent)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.5.sp
                    )
                    Text(
                        text = "${(dailyProgress * 100).toInt()}% used",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        fontSize = 10.5.sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = statusColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}
