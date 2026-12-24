package com.example.ui.components.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Money
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.currentRolePalette
import com.example.ui.theme.isAppInDarkTheme
import com.example.widget.QuickLogWidgetProvider

/**
 * Obsidian Dark Glass 1-Tap Quick Logger Modular Widget Card.
 * Gives users tactile micro-expense chips (Chai, Auto, Lunch) and instant action launchers.
 */
@Composable
fun QuickLoggerBarCard(
    currencySymbol: String,
    onQuickLogPreset: (amount: Double, note: String, category: String) -> Unit,
    onOpenCashSheet: () -> Unit,
    onOpenAddExpense: () -> Unit,
    onOpenCalculator: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = isAppInDarkTheme()

    val cardBg = if (isDark) {
        Brush.linearGradient(
            listOf(
                Color(0xFF070B12),
                Color(0xFF0F172A),
                Color(0xFF0B1422)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color(0xFFFFFFFF),
                Color(0xFFF1F5F9),
                Color(0xFFE2E8F0)
            )
        )
    }

    val borderColor = if (isDark) Color(0x3310B981) else Color(0x3310B981)
    val textColorPrimary = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val textColorMuted = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(cardBg)
            .border(1.2.dp, borderColor, RoundedCornerShape(24.dp))
            .padding(16.dp)
            .testTag("quick_logger_bar_widget")
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val rolePalette = currentRolePalette()
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(rolePalette.accentLight)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "1-TAP QUICK LOGGER",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = rolePalette.accentLight,
                    letterSpacing = 1.sp
                )
            }

            // Pin to Home Screen Action
            val rolePalettePin = currentRolePalette()
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isDark) rolePalettePin.cardBaseTint else Color(0xFFF1F5F9))
                    .border(
                        1.dp,
                        if (isDark) rolePalettePin.accent.copy(alpha = 0.25f) else Color(0x33CBD5E1),
                        RoundedCornerShape(10.dp)
                    )
                    .clickable {
                        pinQuickLogWidgetToHomeScreen(context)
                    }
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.PushPin,
                    contentDescription = "Pin Quick Bar to Launcher",
                    tint = rolePalettePin.accentLight,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Pin 4x1 Bar",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = rolePalettePin.accentLight
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Preset Chips Scrollable Row (Chai, Auto, Lunch, Grocery)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickLogChip(
                icon = "☕",
                title = "Chai",
                amountText = "${currencySymbol}20",
                onClick = {
                    onQuickLogPreset(20.0, "Chai / Tea", "Food & Dining")
                    Toast.makeText(context, "Logged Chai ($currencySymbol 20)", Toast.LENGTH_SHORT).show()
                },
                isDark = isDark
            )

            QuickLogChip(
                icon = "🛺",
                title = "Auto",
                amountText = "${currencySymbol}50",
                onClick = {
                    onQuickLogPreset(50.0, "Auto / Cab fare", "Transportation")
                    Toast.makeText(context, "Logged Auto fare ($currencySymbol 50)", Toast.LENGTH_SHORT).show()
                },
                isDark = isDark
            )

            QuickLogChip(
                icon = "🍱",
                title = "Lunch",
                amountText = "${currencySymbol}150",
                onClick = {
                    onQuickLogPreset(150.0, "Lunch / Snack", "Food & Dining")
                    Toast.makeText(context, "Logged Lunch ($currencySymbol 150)", Toast.LENGTH_SHORT).show()
                },
                isDark = isDark
            )

            QuickLogChip(
                icon = "🛒",
                title = "Groceries",
                amountText = "${currencySymbol}300",
                onClick = {
                    onQuickLogPreset(300.0, "Quick Groceries", "Groceries")
                    Toast.makeText(context, "Logged Groceries ($currencySymbol 300)", Toast.LENGTH_SHORT).show()
                },
                isDark = isDark
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Main 3-Button Action Dock (Cash, Expense, Calculator)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. +Cash
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isDark) Color(0xFF141E33) else Color(0xFFF1F5F9))
                    .border(
                        1.dp,
                        if (isDark) Color(0x33334155) else Color(0xFFCBD5E1),
                        RoundedCornerShape(14.dp)
                    )
                    .clickable { onOpenCashSheet() }
                    .padding(vertical = 11.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Money,
                    contentDescription = "Log Cash",
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "+ Cash",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColorPrimary
                )
            }

            // 2. +Expense
            Row(
                modifier = Modifier
                    .weight(1.3f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                currentRolePalette().accentDeep
                            )
                        )
                    )
                    .clickable { onOpenAddExpense() }
                    .padding(vertical = 11.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Expense",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "+ Expense",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }

            // 3. Calculator
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isDark) currentRolePalette().cardBaseTint else Color(0xFFF1F5F9))
                    .border(
                        1.dp,
                        if (isDark) currentRolePalette().cardBorderTint else Color(0xFFCBD5E1),
                        RoundedCornerShape(14.dp)
                    )
                    .clickable { onOpenCalculator() }
                    .padding(vertical = 11.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Calculate,
                    contentDescription = "Calculator",
                    tint = currentRolePalette().accentLight,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Calc",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColorPrimary
                )
            }
        }
    }
}

@Composable
private fun QuickLogChip(
    icon: String,
    title: String,
    amountText: String,
    onClick: () -> Unit,
    isDark: Boolean
) {
    val rolePalette = currentRolePalette()
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(if (isDark) rolePalette.cardBaseTint else Color(0xFFF8FAFC))
            .border(
                1.dp,
                if (isDark) rolePalette.accent.copy(alpha = 0.25f) else Color(0xFFE2E8F0),
                RoundedCornerShape(100.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = icon, fontSize = 12.sp)
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (isDark) Color(0xFFE2E8F0) else Color(0xFF334155)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = amountText,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = rolePalette.accentLight
        )
    }
}

private fun pinQuickLogWidgetToHomeScreen(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val appWidgetManager = context.getSystemService(AppWidgetManager::class.java)
        val provider = ComponentName(context, QuickLogWidgetProvider::class.java)
        if (appWidgetManager.isRequestPinAppWidgetSupported) {
            appWidgetManager.requestPinAppWidget(provider, null, null)
            Toast.makeText(context, "Adding 1-Tap Quick Logger to Home Screen", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Launcher pinning not supported. Add via launcher widget picker.", Toast.LENGTH_LONG).show()
        }
    } else {
        Toast.makeText(context, "Long press your home screen and choose PaisaWise widgets.", Toast.LENGTH_LONG).show()
    }
}
