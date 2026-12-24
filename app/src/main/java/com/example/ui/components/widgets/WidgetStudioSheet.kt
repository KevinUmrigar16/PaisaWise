package com.example.ui.components.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.widget.PaisaWiseWidgetProvider
import com.example.widget.QuickLogWidgetProvider
import com.example.widget.SafeSpendWidgetProvider

/**
 * Obsidian Dark Glass Widget Studio Sheet.
 * Showcase and 1-tap launcher installer for PaisaWise Android Home Screen widgets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetStudioSheet(
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val isDark = isAppInDarkTheme()

    val sheetBg = if (isDark) Color(0xFF070B12) else Color(0xFFF8FAFC)
    val textColorPrimary = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val textColorMuted = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        dragHandle = null,
        modifier = Modifier.testTag("widget_studio_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .verticalScroll(rememberScrollState())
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
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(rolePalette.accent.copy(alpha = 0.16f))
                            .border(1.dp, rolePalette.accentLight.copy(alpha = 0.32f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Widgets,
                            contentDescription = "Widgets Studio",
                            tint = rolePalette.accentLight,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Widget Studio",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColorPrimary
                        )
                        Text(
                            text = "Obsidian Dark Glass launcher widgets",
                            fontSize = 12.sp,
                            color = textColorMuted
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = textColorMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Widget 1: Safe-to-Spend Gauge
            WidgetShowcaseItem(
                title = "Safe-to-Spend Radial Gauge",
                dimensions = "2x2 / 3x2 Widget",
                description = "Daily safe spend allocation, pace beacon (Comfortable/Moderate/Exceeded), and today's burn rate.",
                features = listOf("Ambient pace indicator", "Real-time daily budget", "1-tap quick entry"),
                onPinClick = {
                    pinWidget(context, SafeSpendWidgetProvider::class.java, "Safe-to-Spend Gauge")
                },
                isDark = isDark
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Widget 2: 1-Tap Quick Logger Bar
            WidgetShowcaseItem(
                title = "1-Tap Quick Logger Bar",
                dimensions = "4x1 Horizontal Capsule",
                description = "Super-compact bar with today's live total and 1-tap launchers for Cash, Expense, and Calc.",
                features = listOf("Minimal 1-row height", "Chai/auto quick log", "Built-in split calculator"),
                onPinClick = {
                    pinWidget(context, QuickLogWidgetProvider::class.java, "1-Tap Quick Logger")
                },
                isDark = isDark
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Widget 3: Complete Budget Cockpit
            WidgetShowcaseItem(
                title = "Budget Overview Cockpit",
                dimensions = "4x2 Expanded Widget",
                description = "Full monthly spending breakdown, remaining cap progress bar, and comprehensive action tray.",
                features = listOf("Monthly progress meter", "Cash + digital totals", "Quick action dock"),
                onPinClick = {
                    pinWidget(context, PaisaWiseWidgetProvider::class.java, "Budget Overview Cockpit")
                },
                isDark = isDark
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Instruction Note
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isDark) Color(0xFF0F172A) else Color(0xFFF1F5F9))
                    .padding(14.dp)
            ) {
                Text(
                    text = "💡 Tip: You can also long-press any empty area on your phone's home screen, tap 'Widgets', and drag PaisaWise widgets onto your screen.",
                    fontSize = 12.sp,
                    color = textColorMuted,
                    lineHeight = 17.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun WidgetShowcaseItem(
    title: String,
    dimensions: String,
    description: String,
    features: List<String>,
    onPinClick: () -> Unit,
    isDark: Boolean
) {
    val rolePalette = currentRolePalette()
    val cardBg = if (isDark) {
        Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.background,
                rolePalette.cardBaseTint
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color(0xFFFFFFFF),
                MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(
                1.dp,
                if (isDark) rolePalette.accent.copy(alpha = 0.25f) else Color(0xFFE2E8F0),
                RoundedCornerShape(18.dp)
            )
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = dimensions,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = rolePalette.accentLight
                )
            }

            // Pin button
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                rolePalette.accentDeep
                            )
                        )
                    )
                    .clickable { onPinClick() }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.PushPin,
                    contentDescription = "Pin Widget",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Add Widget",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = description,
            fontSize = 12.sp,
            color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
            lineHeight = 17.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Feature bullet tags
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            features.forEach { feature ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100.dp))
                        .background(if (isDark) Color(0xFF141E33) else Color(0xFFF1F5F9))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "✓ $feature",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)
                    )
                }
            }
        }
    }
}

private fun pinWidget(context: Context, providerClass: Class<*>, widgetName: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val appWidgetManager = context.getSystemService(AppWidgetManager::class.java)
        val provider = ComponentName(context, providerClass)
        if (appWidgetManager.isRequestPinAppWidgetSupported) {
            appWidgetManager.requestPinAppWidget(provider, null, null)
            Toast.makeText(context, "Adding $widgetName to Home Screen", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Launcher pinning not supported on this launcher. Add from widget picker.", Toast.LENGTH_LONG).show()
        }
    } else {
        Toast.makeText(context, "Long-press home screen to add $widgetName.", Toast.LENGTH_LONG).show()
    }
}
