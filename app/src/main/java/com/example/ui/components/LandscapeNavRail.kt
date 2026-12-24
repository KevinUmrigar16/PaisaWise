package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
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
import com.example.ui.theme.currentRolePalette

/**
 * Adaptive Navigation Rail designed for landscape orientation and wide displays.
 * Replaces the bottom dock to maximize vertical viewing space for cards, records, and charts.
 */
@Composable
fun LandscapeNavRail(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    onQuickActionClick: () -> Unit,
    onMoreClick: () -> Unit,
    appRole: com.example.model.AppRole = com.example.model.AppRole.EMPLOYEE,
    modifier: Modifier = Modifier
) {
    val showBills = appRole.capabilities.showBillsTab
    val rolePalette = currentRolePalette()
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

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .width(84.dp)
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                ambientColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            ),
        shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        tonalElevation = 6.dp,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Brand Logo Glyph at top
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(rolePalette.accentLight, MaterialTheme.colorScheme.tertiary)
                        )
                    )
                    .padding(2.dp)
                    .testTag("landscape_nav_logo"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "₹",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Navigation Items Column
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // 1. Home
                RailItem(
                    tab = AppTab.DASHBOARD,
                    label = "Home",
                    icon = Icons.Default.Home,
                    isSelected = currentTab == AppTab.DASHBOARD,
                    onClick = { onSelectTab(AppTab.DASHBOARD) }
                )

                // 2. Records
                RailItem(
                    tab = AppTab.TRANSACTIONS,
                    label = "Records",
                    icon = Icons.AutoMirrored.Filled.List,
                    isSelected = currentTab == AppTab.TRANSACTIONS,
                    onClick = { onSelectTab(AppTab.TRANSACTIONS) }
                )

                // 3. Insights
                RailItem(
                    tab = AppTab.ANALYTICS,
                    label = "Insights",
                    icon = Icons.Default.BarChart,
                    isSelected = currentTab == AppTab.ANALYTICS,
                    onClick = { onSelectTab(AppTab.ANALYTICS) }
                )

                // 4. Reports
                RailItem(
                    tab = AppTab.REPORTS,
                    label = "Reports",
                    icon = Icons.Default.Description,
                    isSelected = currentTab == AppTab.REPORTS,
                    onClick = { onSelectTab(AppTab.REPORTS) }
                )

                // 5. Role-aware slot: Bills (Employee/Business) vs Splits (Student)
                if (showBills) {
                    RailItem(
                        tab = AppTab.SUBSCRIPTIONS,
                        label = appRole.capabilities.billsTabLabel,
                        icon = Icons.Default.Repeat,
                        isSelected = currentTab == AppTab.SUBSCRIPTIONS,
                        onClick = { onSelectTab(AppTab.SUBSCRIPTIONS) }
                    )
                } else {
                    RailItem(
                        tab = AppTab.SPLITS,
                        label = "Splits",
                        icon = Icons.Default.Group,
                        isSelected = currentTab == AppTab.SPLITS,
                        onClick = { onSelectTab(AppTab.SPLITS) }
                    )
                }

                // 6. More Hub
                RailItem(
                    tab = null,
                    label = "More",
                    icon = Icons.Default.Widgets,
                    isSelected = isMoreActive,
                    onClick = onMoreClick,
                    tag = "tab_more"
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Action FAB at bottom of rail
            FloatingActionButton(
                onClick = onQuickActionClick,
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .size(46.dp)
                    .testTag("center_quick_action_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Quick Actions",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun RailItem(
    tab: AppTab?,
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    tag: String = tab?.tag ?: "tab_item"
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.06f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "railItemScale"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.76f),
        label = "railItemColor"
    )

    val pillBackground by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
        label = "railItemBg"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, radius = 24.dp),
                onClick = onClick
            )
            .padding(vertical = 4.dp, horizontal = 4.dp)
            .testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(pillBackground)
                .padding(horizontal = 12.dp, vertical = 6.dp),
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
            fontSize = 9.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1
        )
    }
}
