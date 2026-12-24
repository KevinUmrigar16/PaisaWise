package com.example.ui.components.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Emerald400
import com.example.ui.theme.currentRolePalette
import com.example.ui.theme.isAppInDarkTheme
import com.example.widget.SafeSpendWidgetProvider
import java.text.NumberFormat
import java.util.Locale

/**
 * Obsidian Dark Glass Safe-to-Spend Modular Widget Card.
 * Features a 240-degree sweep circular radial gauge with animated progress arc,
 * dynamic pace beacon, and 1-tap launcher widget pinning.
 */
@Composable
fun SafeSpendRadialGaugeCard(
    dailySafeSpend: Double,
    todaySpend: Double,
    currencySymbol: String,
    daysRemainingInMonth: Int,
    onFormulaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = isAppInDarkTheme()

    val formatter = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 0
    }

    // Ratio of spent vs daily safe allocation
    val spendRatio = if (dailySafeSpend > 0) {
        (todaySpend / dailySafeSpend).toFloat().coerceIn(0f, 1f)
    } else 0f

    val animatedProgress by animateFloatAsState(
        targetValue = spendRatio,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "radial_progress"
    )

    // Pace State
    val (paceText, paceColor, paceBg) = when {
        todaySpend > dailySafeSpend && dailySafeSpend > 0 -> {
            Triple(
                "● Limit Exceeded",
                Color(0xFFF87171),
                Color(0x26EF4444)
            )
        }
        todaySpend > (dailySafeSpend * 0.7) -> {
            Triple(
                "● Moderate Pace",
                Color(0xFFFBBF24),
                Color(0x26F59E0B)
            )
        }
        else -> {
            Triple(
                "● Comfortable Pace",
                Emerald400,
                Color(0x2010B981)
            )
        }
    }

    val rolePalette = currentRolePalette()
    val cardBg = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.background,
                MaterialTheme.colorScheme.surface,
                rolePalette.cardBaseTint
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFFFFFFF),
                MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
            )
        )
    }

    val borderColor = rolePalette.accent.copy(alpha = 0.25f)
    val textColorPrimary = MaterialTheme.colorScheme.onSurface
    val textColorMuted = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(cardBg)
            .border(1.2.dp, borderColor, RoundedCornerShape(24.dp))
            .padding(18.dp)
            .testTag("safe_spend_radial_widget")
    ) {
        // Top Header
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
                        .background(rolePalette.accentLight)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "SAFE TO SPEND TODAY",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = rolePalette.accentLight,
                    letterSpacing = 1.sp
                )
            }

            // Pace Pill Badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(paceBg)
                    .border(1.dp, paceColor.copy(alpha = 0.4f), RoundedCornerShape(100.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = paceText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = paceColor
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Center Gauge Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
            contentAlignment = Alignment.Center
        ) {
            // Radial Arc Canvas (240 degree sweep from 150 to 390)
            Canvas(
                modifier = Modifier
                    .size(170.dp)
                    .padding(10.dp)
            ) {
                val strokeWidth = 14.dp.toPx()
                val diameter = size.minDimension - strokeWidth
                val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)
                val arcSize = Size(diameter, diameter)

                val startAngle = 150f
                val totalSweep = 240f

                // Track background
                drawArc(
                    color = if (isDark) rolePalette.cardBorderTint.copy(alpha = 0.6f) else Color(0xFFCBD5E1),
                    startAngle = startAngle,
                    sweepAngle = totalSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Active Progress Arc
                val activeSweep = totalSweep * animatedProgress
                if (activeSweep > 0f) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(
                                rolePalette.accent,
                                rolePalette.accentLight,
                                rolePalette.accent
                            )
                        ),
                        startAngle = startAngle,
                        sweepAngle = activeSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }

            // Inside Center Readout
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "$currencySymbol${formatter.format(dailySafeSpend)}",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                    color = textColorPrimary,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "Remaining today",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = rolePalette.accentLight
                )
                Text(
                    text = "Spend: $currencySymbol${formatter.format(todaySpend)} (${(spendRatio * 100).toInt()}%)",
                    fontSize = 11.sp,
                    color = textColorMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Bottom Telemetry & Launcher Pin Action
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Formula Button
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onFormulaClick() }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Safe Spend Formula",
                    tint = textColorMuted,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Formula",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColorMuted
                )
            }

            // Pin to Home Screen Action
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isDark) rolePalette.cardBaseTint else Color(0xFFF1F5F9))
                    .border(
                        1.dp,
                        if (isDark) rolePalette.accent.copy(alpha = 0.25f) else Color(0x33CBD5E1),
                        RoundedCornerShape(10.dp)
                    )
                    .clickable {
                        pinWidgetToHomeScreen(context)
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.PushPin,
                    contentDescription = "Pin to Home Screen",
                    tint = rolePalette.accentLight,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Pin Widget",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = rolePalette.accentLight
                )
            }
        }
    }
}

private fun pinWidgetToHomeScreen(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val appWidgetManager = context.getSystemService(AppWidgetManager::class.java)
        val provider = ComponentName(context, SafeSpendWidgetProvider::class.java)
        if (appWidgetManager.isRequestPinAppWidgetSupported) {
            appWidgetManager.requestPinAppWidget(provider, null, null)
            Toast.makeText(context, "Adding Safe-to-Spend Widget to Home Screen", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Launcher pinning not supported. Add via launcher widget picker.", Toast.LENGTH_LONG).show()
        }
    } else {
        Toast.makeText(context, "Long press your home screen and choose PaisaWise widgets.", Toast.LENGTH_LONG).show()
    }
}
