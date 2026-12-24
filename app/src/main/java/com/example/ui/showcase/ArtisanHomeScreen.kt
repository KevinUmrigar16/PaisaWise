package com.example.ui.showcase

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Money
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class MockTransaction(
    val code: String,
    val title: String,
    val category: String,
    val amount: Double,
    val isExpense: Boolean,
    val paymentMethod: String,
    val timeLabel: String,
    val icon: ImageVector,
    val iconColor: Color
)

@Composable
fun ArtisanHomeScreen(
    currencySymbol: String = "₹",
    showGrain: Boolean = true,
    onOpenAddExpense: () -> Unit = {},
    onOpenCalculator: () -> Unit = {},
    onOpenQuickCash: () -> Unit = {}
) {
    val isDark = isSystemInDarkTheme()

    val sampleTransactions = listOf(
        MockTransaction("REC#081", "Blue Tokai Craft Coffee", "Dining & Cafe", 280.0, true, "UPI • HDFC", "10:45 AM", Icons.Default.Restaurant, HardwareAcidLime),
        MockTransaction("REC#082", "Nature's Basket Organic", "Groceries", 1450.0, true, "Card • ICICI", "09:15 AM", Icons.Default.ShoppingCart, HardwareBlueprintCyan),
        MockTransaction("REC#083", "Consulting Retainer Q4", "Income", 45000.0, false, "Bank Wire", "Yesterday", Icons.Default.TrendingUp, HardwareSignalGreen),
        MockTransaction("REC#084", "Cloud Cluster Hosting", "Utilities & Tech", 2150.0, true, "Virtual Card", "Oct 14", Icons.Default.ElectricBolt, HardwareSafetyOrange),
        MockTransaction("REC#085", "Swiggy Gourmet Dinner", "Food Delivery", 620.0, true, "UPI • PhonePe", "Oct 13", Icons.Default.Receipt, HardwareAcidLime)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Machined Hardware Chassis Header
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
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(HardwareSignalGreen)
                        )
                        Text(
                            text = "OP-WISE // HARDWARE UNIT 01",
                            fontFamily = SilkscreenFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = HardwareAcidLime
                        )
                    }
                    Text(
                        text = "CAPITAL CONSOLE",
                        fontFamily = UnboundedFont,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                // Machined Knurled Rotary Dial Button
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDark) ChassisGunmetalDark else ChassisPaperCard,
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, HardwareAcidLime.copy(alpha = 0.5f)),
                    modifier = Modifier.clickable { onOpenCalculator() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = null,
                            tint = HardwareAcidLime,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "CALC",
                            fontFamily = SilkscreenFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = HardwareAcidLime
                        )
                    }
                }
            }
        }

        // Hero: Hardware VFD Cash Register Window with Torx Fasteners
        item {
            ArtisanTactileCard(
                modifier = Modifier.fillMaxWidth(),
                showScrews = true,
                showGrain = showGrain,
                accentGlow = HardwareAcidLime,
                elevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "VFD.CASH_METER // REGISTER",
                            fontFamily = SilkscreenFont,
                            fontSize = 9.sp,
                            color = if (isDark) ChassisTextSecondary else ChassisTextSecondaryLight
                        )

                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = HardwareAcidLime.copy(alpha = 0.2f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, HardwareAcidLime)
                        ) {
                            Text(
                                text = "ACTIVE • 100%",
                                fontFamily = SilkscreenFont,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = HardwareAcidLime,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Deep Inset LED Display Window
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDark) Color(0xFF06080B) else Color(0xFF0F141C))
                            .border(1.dp, if (isDark) Color(0xFF1E2636) else Color(0xFF28344A), RoundedCornerShape(8.dp))
                            .padding(14.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = "$currencySymbol 18,450",
                                    fontFamily = UnboundedFont,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = HardwareAcidLime
                                )
                                Text(
                                    text = "DISBURSED",
                                    fontFamily = SilkscreenFont,
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.7f)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "CEILING $currencySymbol 45,000 • 59% RESERVE SURPLUS",
                                fontFamily = SilkscreenFont,
                                fontSize = 9.sp,
                                color = Color.White.copy(alpha = 0.5f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Calibrated Mechanical Segmented Bar
                    LinearProgressIndicator(
                        progress = { 0.41f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = HardwareAcidLime,
                        trackColor = if (isDark) ChassisBorderMachined else Color(0xFFD2CDBC)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3-Module Hardware Telemetry Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HardwareMetricModule(
                            label = "SAFE/DAY",
                            value = "$currencySymbol 850",
                            color = HardwareAcidLime,
                            modifier = Modifier.weight(1f)
                        )
                        HardwareMetricModule(
                            label = "VAULT CASH",
                            value = "$currencySymbol 3,400",
                            color = HardwareSafetyOrange,
                            modifier = Modifier.weight(1f)
                        )
                        HardwareMetricModule(
                            label = "RUNWAY",
                            value = "16 DAYS",
                            color = HardwareBlueprintCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Tactile Rocker Switch Buttons (Mechanical Hardware Actions)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HardwareRockerButton(
                    title = "+ EXPENSE",
                    icon = Icons.Default.Add,
                    accentColor = HardwareAcidLime,
                    onClick = onOpenAddExpense,
                    modifier = Modifier.weight(1f)
                )
                HardwareRockerButton(
                    title = "CASH IN",
                    icon = Icons.Default.Money,
                    accentColor = HardwareSafetyOrange,
                    onClick = onOpenQuickCash,
                    modifier = Modifier.weight(1f)
                )
                HardwareRockerButton(
                    title = "SPLIT BILL",
                    icon = Icons.Default.Group,
                    accentColor = HardwareBlueprintCyan,
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
                HardwareRockerButton(
                    title = "CALC",
                    icon = Icons.Default.Calculate,
                    accentColor = Color(0xFFE2E8F0),
                    onClick = onOpenCalculator,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Section: Thermal Receipt Cashier Roll Ledger
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RECEIPT ROLL // THERMAL SLIP",
                    fontFamily = SilkscreenFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "AUDITED: 5 ENTRIES",
                    fontFamily = SilkscreenFont,
                    fontSize = 9.sp,
                    color = HardwareAcidLime
                )
            }
        }

        items(sampleTransactions.size) { index ->
            val tx = sampleTransactions[index]
            ThermalReceiptSlipItem(tx = tx, currencySymbol = currencySymbol, showGrain = showGrain)
        }

        // Ledger Barcode Terminal Footer
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(modifier = Modifier.size(width = 180.dp, height = 30.dp)) {
                        drawBarcode(
                            topLeft = Offset.Zero,
                            width = size.width,
                            height = size.height,
                            color = if (isDark) HardwareAcidLime.copy(alpha = 0.6f) else Color.Black.copy(alpha = 0.7f)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "* PW-TERMINAL-AUTH-2026-X *",
                        fontFamily = SilkscreenFont,
                        fontSize = 8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

@Composable
private fun HardwareMetricModule(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isDark) ChassisCarbonBlack else Color(0xFFDDD7C8))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontFamily = SilkscreenFont,
            fontSize = 8.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = SpaceGroteskFont,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun HardwareRockerButton(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (isDark) ChassisGunmetalDark else ChassisPaperCard,
        border = androidx.compose.foundation.BorderStroke(1.25.dp, accentColor.copy(alpha = 0.5f)),
        shadowElevation = 2.dp,
        modifier = modifier.height(64.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                fontFamily = SilkscreenFont,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ThermalReceiptSlipItem(
    tx: MockTransaction,
    currencySymbol: String,
    showGrain: Boolean
) {
    val isDark = isSystemInDarkTheme()
    val slipBackground = if (isDark) ChassisGunmetalDark else ChassisPaperCard
    val serratedEdgeColor = if (isDark) ChassisCarbonBlack else ChassisRawAluminum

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

            // Authentic Serrated Thermal Paper Edge at bottom
            Canvas(modifier = Modifier.fillMaxWidth().height(4.dp)) {
                drawSerratedReceiptEdge(
                    y = 0f,
                    toothWidth = 12f,
                    toothHeight = size.height,
                    color = serratedEdgeColor
                )
            }
        }
    }
}
