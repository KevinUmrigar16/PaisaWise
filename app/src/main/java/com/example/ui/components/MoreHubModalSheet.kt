package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.AppTab
import com.example.ui.theme.AmberCash
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500

/**
 * Modern M3 bottom sheet displaying secondary modules, planning tools,
 * and instant utility shortcuts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreHubModalSheet(
    currentTab: AppTab,
    onDismiss: () -> Unit,
    onSelectTab: (AppTab) -> Unit,
    onOpenQuickCash: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenAutoTagRules: () -> Unit,
    appRole: com.example.model.AppRole = com.example.model.AppRole.EMPLOYEE
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.tertiary
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Widgets,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "PaisaWise Hub",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Planning, commitments & system tools",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Section: Financial Planning & Commitments
                item {
                    Text(
                        text = "FINANCIAL PLANNING & BILLS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                    )
                }

                item {
                    HubDestinationCard(
                        tab = AppTab.BUDGETS,
                        title = "Budgets & Limits",
                        subtitle = "Category envelopes & pace overflow warnings",
                        icon = Icons.Default.AccountBalanceWallet,
                        iconTint = MaterialTheme.colorScheme.primary,
                        isActive = currentTab == AppTab.BUDGETS,
                        onClick = {
                            onSelectTab(AppTab.BUDGETS)
                            onDismiss()
                        }
                    )
                }

                if (appRole.capabilities.showBillsTab) {
                    item {
                        HubDestinationCard(
                            tab = AppTab.SUBSCRIPTIONS,
                            title = if (appRole == com.example.model.AppRole.BUSINESS_OWNER) {
                                "Bills & Invoices"
                            } else {
                                "Bills & Subscriptions"
                            },
                            subtitle = if (appRole == com.example.model.AppRole.BUSINESS_OWNER) {
                                "Vendor obligations, recurring bills & renewals"
                            } else {
                                "Recurring commitments, renewals & auto-detect"
                            },
                            icon = Icons.Default.Repeat,
                            iconTint = CyanAccent,
                            isActive = currentTab == AppTab.SUBSCRIPTIONS,
                            onClick = {
                                onSelectTab(AppTab.SUBSCRIPTIONS)
                                onDismiss()
                            }
                        )
                    }
                }

                item {
                    HubDestinationCard(
                        tab = AppTab.SPLITS,
                        title = "Split Bills & Settle",
                        subtitle = "Shared group expenses & UPI payment QR codes",
                        icon = Icons.Default.Group,
                        iconTint = AmberCash,
                        isActive = currentTab == AppTab.SPLITS,
                        onClick = {
                            onSelectTab(AppTab.SPLITS)
                            onDismiss()
                        }
                    )
                }

                // Section: App & Preferences
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "PREFERENCES & SYSTEM",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                    )
                }

                item {
                    HubDestinationCard(
                        tab = AppTab.SETTINGS,
                        title = "Settings & Detection",
                        subtitle = "Currency, dark mode, parser & permissions",
                        icon = Icons.Default.Settings,
                        iconTint = MaterialTheme.colorScheme.primary,
                        isActive = currentTab == AppTab.SETTINGS,
                        onClick = {
                            onSelectTab(AppTab.SETTINGS)
                            onDismiss()
                        }
                    )
                }

                item {
                    HubDestinationCard(
                        tab = AppTab.ABOUT,
                        title = "About Us & Export",
                        subtitle = "CSV & JSON data backup, app info & privacy",
                        icon = Icons.Default.Info,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        isActive = currentTab == AppTab.ABOUT,
                        onClick = {
                            onSelectTab(AppTab.ABOUT)
                            onDismiss()
                        }
                    )
                }

                // Section: Instant Shortcuts
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "QUICK SHORTCUTS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickShortcutCard(
                            label = "Physical Cash",
                            icon = Icons.Default.Payments,
                            iconTint = AmberCash,
                            onClick = {
                                onDismiss()
                                onOpenQuickCash()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        QuickShortcutCard(
                            label = "Calculator",
                            icon = Icons.Default.Calculate,
                            iconTint = MaterialTheme.colorScheme.primary,
                            onClick = {
                                onDismiss()
                                onOpenCalculator()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickShortcutCard(
                            label = "Auto-Tag Rules",
                            icon = Icons.Default.Label,
                            iconTint = CyanAccent,
                            onClick = {
                                onDismiss()
                                onOpenAutoTagRules()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        QuickShortcutCard(
                            label = "PDF Reports",
                            icon = Icons.Default.Description,
                            iconTint = MaterialTheme.colorScheme.tertiary,
                            onClick = {
                                onSelectTab(AppTab.REPORTS)
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun HubDestinationCard(
    tab: AppTab,
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(tab.tag),
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                    if (isActive) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Current",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Icon(
                imageVector = if (isActive) Icons.Default.CheckCircle else Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(if (isActive) 18.dp else 14.dp)
            )
        }
    }
}

@Composable
private fun QuickShortcutCard(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
