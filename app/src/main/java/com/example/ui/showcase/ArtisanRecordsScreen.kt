package com.example.ui.showcase

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ArtisanRecordsScreen(
    currencySymbol: String = "₹",
    showGrain: Boolean = true
) {
    val isDark = isSystemInDarkTheme()
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }

    val allTransactions = listOf(
        MockTransaction("REC#081", "Blue Tokai Craft Coffee", "Dining & Cafe", 280.0, true, "UPI • HDFC", "10:45 AM", Icons.Default.LocalCafe, HardwareAcidLime),
        MockTransaction("REC#082", "Nature's Basket Organic", "Groceries", 1450.0, true, "Card • ICICI", "09:15 AM", Icons.Default.ShoppingCart, HardwareBlueprintCyan),
        MockTransaction("REC#083", "IndiGo Flight BOM-DEL", "Travel & Transit", 5600.0, true, "NetBanking", "Yesterday", Icons.Default.Flight, HardwareSafetyOrange),
        MockTransaction("REC#084", "Consulting Retainer Q4", "Income", 45000.0, false, "Wire Credit", "Oct 15", Icons.Default.TrendingUp, HardwareSignalGreen),
        MockTransaction("REC#085", "Airtel Fiber Gigabit", "Utilities", 1199.0, true, "AutoDebit", "Oct 14", Icons.Default.ElectricBolt, HardwareBlueprintCyan),
        MockTransaction("REC#086", "Swiggy Gourmet Dinner", "Food Delivery", 620.0, true, "UPI • PhonePe", "Oct 13", Icons.Default.Restaurant, HardwareAcidLime),
        MockTransaction("REC#087", "Apple Developer Services", "Digital Sub", 219.0, true, "Apple Pay", "Oct 12", Icons.Default.Receipt, HardwareAcidLime)
    )

    val filtered = allTransactions.filter { tx ->
        val queryMatches = searchQuery.isBlank() || tx.title.contains(searchQuery, ignoreCase = true) || tx.category.contains(searchQuery, ignoreCase = true)
        val filterMatches = when (selectedFilter) {
            "EXPENSES" -> tx.isExpense
            "INCOME" -> !tx.isExpense
            "UPI" -> tx.paymentMethod.contains("UPI", ignoreCase = true)
            "CARD" -> tx.paymentMethod.contains("Card", ignoreCase = true) || tx.paymentMethod.contains("Pay", ignoreCase = true)
            else -> true
        }
        queryMatches && filterMatches
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Technical Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(HardwareAcidLime)
                        )
                        Text(
                            text = "IMMUTABLE AUDIT // CASH REGISTER ROLL",
                            fontFamily = SilkscreenFont,
                            fontSize = 10.sp,
                            color = HardwareAcidLime
                        )
                    }
                    Text(
                        text = "Thermal Slip Journal",
                        fontFamily = UnboundedFont,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // Search Field
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Query journal ledger by merchant or tag...",
                        fontFamily = SpaceGroteskFont,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = HardwareAcidLime,
                        modifier = Modifier.size(18.dp)
                    )
                },
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = if (isDark) ChassisGunmetalDark else ChassisPaperCard,
                    unfocusedContainerColor = if (isDark) ChassisGunmetalDark else ChassisPaperCard,
                    focusedBorderColor = HardwareAcidLime,
                    unfocusedBorderColor = if (isDark) ChassisBorderMachined else ChassisBorderLight
                ),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Daily Summary Hardware Slip
        item {
            ArtisanTactileCard(
                modifier = Modifier.fillMaxWidth(),
                showScrews = false,
                showGrain = showGrain,
                accentGlow = HardwareAcidLime,
                elevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(HardwareAcidLime.copy(alpha = 0.15f))
                                .border(1.dp, HardwareAcidLime.copy(alpha = 0.4f), RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = HardwareAcidLime,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "DAILY AUDITED NET DEBIT",
                                fontFamily = SilkscreenFont,
                                fontSize = 8.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$currencySymbol 1,730 (2 debits logged)",
                                fontFamily = SilkscreenFont,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = HardwareAcidLime.copy(alpha = 0.2f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, HardwareAcidLime)
                    ) {
                        Text(
                            text = "STATUS: SAFE",
                            fontFamily = SilkscreenFont,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = HardwareAcidLime,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // Horizontal Hardware Filter Buttons
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "ALL" to "All Slips",
                    "EXPENSES" to "Debits",
                    "INCOME" to "Credits",
                    "UPI" to "UPI Rail",
                    "CARD" to "Card Bus"
                ).forEach { (code, label) ->
                    val isSelected = selectedFilter == code
                    Surface(
                        onClick = { selectedFilter = code },
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSelected) HardwareAcidLime.copy(alpha = 0.25f) else if (isDark) ChassisGunmetalDark else ChassisPaperCard,
                        border = androidx.compose.foundation.BorderStroke(
                            1.2.dp,
                            if (isSelected) HardwareAcidLime else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        )
                    ) {
                        Text(
                            text = label,
                            fontFamily = SilkscreenFont,
                            fontSize = 9.sp,
                            color = if (isSelected) HardwareAcidLime else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Thermal Receipt Slips with Serrated Edges
        items(filtered.size) { idx ->
            val tx = filtered[idx]
            val slipBackground = if (isDark) ChassisGunmetalDark else ChassisPaperCard
            val serratedColor = if (isDark) ChassisCarbonBlack else ChassisRawAluminum

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(slipBackground)
                    .border(1.dp, if (isDark) ChassisBorderMachined else ChassisBorderLight, RoundedCornerShape(8.dp))
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(tx.iconColor.copy(alpha = 0.15f))
                                    .border(1.dp, tx.iconColor.copy(alpha = 0.4f), RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tx.icon,
                                    contentDescription = null,
                                    tint = tx.iconColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = tx.code,
                                        fontFamily = SilkscreenFont,
                                        fontSize = 8.sp,
                                        color = tx.iconColor
                                    )
                                    Text(
                                        text = tx.timeLabel,
                                        fontFamily = SilkscreenFont,
                                        fontSize = 8.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = tx.title,
                                    fontFamily = SpaceGroteskFont,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${tx.category} • ${tx.paymentMethod}",
                                    fontFamily = MonoFont,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = (if (tx.isExpense) "-" else "+") + "$currencySymbol${tx.amount.toInt()}",
                                fontFamily = UnboundedFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (tx.isExpense) HardwareSafetyOrange else HardwareSignalGreen
                            )
                            Text(
                                text = "AUTH 200",
                                fontFamily = SilkscreenFont,
                                fontSize = 8.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Authentic serrated thermal cut edge
                    Canvas(modifier = Modifier.fillMaxWidth().height(4.dp)) {
                        drawSerratedReceiptEdge(
                            y = 0f,
                            toothWidth = 12f,
                            toothHeight = size.height,
                            color = serratedColor
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}
