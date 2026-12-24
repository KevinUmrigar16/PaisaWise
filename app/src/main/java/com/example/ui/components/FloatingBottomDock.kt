package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppTab

/**
 * A floating glassmorphism bottom dock featuring:
 * - 4 core pinned navigation tabs (Home, Records, Insights, Reports)
 * - Inset glowing quick-action launcher for instant logging & utilities
 * - Dynamic "More Hub" launcher for secondary destinations (Budgets, Bills, Splits, Settings, About)
 */
@Composable
fun FloatingBottomDock(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    onQuickActionClick: () -> Unit,
    onMoreClick: () -> Unit,
    appRole: com.example.model.AppRole = com.example.model.AppRole.EMPLOYEE,
    modifier: Modifier = Modifier
) {
    val showBills = appRole.capabilities.showBillsTab
    val isMoreActive = if (showBills) {
        currentTab in listOf(
            AppTab.BUDGETS,
            AppTab.SPLITS,
            AppTab.SETTINGS,
            AppTab.ABOUT
        )
    } else {
        currentTab in listOf(
            AppTab.BUDGETS,
            AppTab.SETTINGS,
            AppTab.ABOUT
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("bottom_nav_bar"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                ),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            tonalElevation = 6.dp,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // LEFT SIDE (3 items)
                // 1. Home
                DockItem(
                    tab = AppTab.DASHBOARD,
                    label = "Home",
                    icon = Icons.Default.Home,
                    isSelected = currentTab == AppTab.DASHBOARD,
                    onClick = { onSelectTab(AppTab.DASHBOARD) },
                    modifier = Modifier.weight(1f)
                )

                // 2. Records
                DockItem(
                    tab = AppTab.TRANSACTIONS,
                    label = "Records",
                    icon = Icons.AutoMirrored.Filled.List,
                    isSelected = currentTab == AppTab.TRANSACTIONS,
                    onClick = { onSelectTab(AppTab.TRANSACTIONS) },
                    modifier = Modifier.weight(1f)
                )

                // 3. Insights (beside Records)
                DockItem(
                    tab = AppTab.ANALYTICS,
                    label = "Insights",
                    icon = Icons.Default.BarChart,
                    isSelected = currentTab == AppTab.ANALYTICS,
                    onClick = { onSelectTab(AppTab.ANALYTICS) },
                    modifier = Modifier.weight(1f)
                )

                // CENTER: Inset Quick-Action Button
                CenterQuickActionButton(
                    onClick = onQuickActionClick,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )

                // RIGHT SIDE (3 items)
                // 4. Reports
                DockItem(
                    tab = AppTab.REPORTS,
                    label = "Reports",
                    icon = Icons.Default.Description,
                    isSelected = currentTab == AppTab.REPORTS,
                    onClick = { onSelectTab(AppTab.REPORTS) },
                    modifier = Modifier.weight(1f)
                )

                // 5. Role-aware slot: Bills (Employee/Business) vs Splits (Student)
                if (showBills) {
                    DockItem(
                        tab = AppTab.SUBSCRIPTIONS,
                        label = appRole.capabilities.billsTabLabel,
                        icon = Icons.Default.Repeat,
                        isSelected = currentTab == AppTab.SUBSCRIPTIONS,
                        onClick = { onSelectTab(AppTab.SUBSCRIPTIONS) },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    DockItem(
                        tab = AppTab.SPLITS,
                        label = "Splits",
                        icon = Icons.Default.Group,
                        isSelected = currentTab == AppTab.SPLITS,
                        onClick = { onSelectTab(AppTab.SPLITS) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // 6. More Hub (plan secondary menu)
                MoreDockItem(
                    isMoreActive = isMoreActive,
                    activeTabName = if (isMoreActive) currentTab.title else null,
                    activeIcon = if (isMoreActive) currentTab.icon else Icons.Default.Widgets,
                    onClick = onMoreClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DockItem(
    tab: AppTab,
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.07f else 1.0f,
        animationSpec = spring(
            dampingRatio = MotionPhysics.SNAPPY_DAMPING,
            stiffness = MotionPhysics.SNAPPY_STIFFNESS
        ),
        label = "dockItemScale"
    )

    val pillWidthFraction by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.65f,
        animationSpec = spring(
            dampingRatio = MotionPhysics.SNAPPY_DAMPING,
            stiffness = MotionPhysics.SNAPPY_STIFFNESS
        ),
        label = "dockPillWidth"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
        label = "dockItemColor"
    )

    val pillBackground by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
        label = "dockItemBg"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .motionPressScale(0.92f)
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, radius = 28.dp),
                onClick = onClick
            )
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag(tab.tag)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(pillBackground)
                .padding(horizontal = (8f * pillWidthFraction).dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun MoreDockItem(
    isMoreActive: Boolean,
    activeTabName: String?,
    activeIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isMoreActive) 1.07f else 1.0f,
        animationSpec = spring(
            dampingRatio = MotionPhysics.SNAPPY_DAMPING,
            stiffness = MotionPhysics.SNAPPY_STIFFNESS
        ),
        label = "moreItemScale"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isMoreActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
        label = "moreItemColor"
    )

    val pillBackground by animateColorAsState(
        targetValue = if (isMoreActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
        label = "moreItemBg"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .motionPressScale(0.92f)
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, radius = 28.dp),
                onClick = onClick
            )
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag("tab_more")
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(pillBackground)
                .padding(horizontal = 8.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = activeIcon,
                contentDescription = activeTabName ?: "More Hub",
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            // Tiny indicator dot when secondary tab is active
            if (isMoreActive) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .align(Alignment.TopEnd)
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = activeTabName ?: "More",
            fontSize = 9.5.sp,
            fontWeight = if (isMoreActive) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun CenterQuickActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.tertiary
        )
    )

    Box(
        modifier = modifier
            .motionPressScale(0.90f)
            .size(44.dp)
            .shadow(
                elevation = 6.dp,
                shape = CircleShape,
                ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                spotColor = MaterialTheme.colorScheme.primary
            )
            .clip(CircleShape)
            .background(gradient)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, radius = 24.dp),
                onClick = onClick
            )
            .testTag("dock_quick_action"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Quick Actions",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(22.dp)
        )
    }
}
