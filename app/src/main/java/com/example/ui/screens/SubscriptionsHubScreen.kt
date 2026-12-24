package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.SubscriptionEntity
import com.example.ui.components.AddEditSubscriptionDialog
import com.example.ui.components.AutoDetectedRecurringBanner
import com.example.ui.theme.Emerald500
import com.example.ui.theme.PurpleCard
import com.example.ui.theme.RoseExpense
import com.example.util.DetectedRecurringCandidate
import com.example.viewmodel.ExpenseViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SubscriptionsHubScreen(
    viewModel: ExpenseViewModel,
    modifier: Modifier = Modifier
) {
    val allSubscriptions by viewModel.allSubscriptions.collectAsStateWithLifecycle()
    val detectedCandidates by viewModel.detectedRecurringCandidates.collectAsStateWithLifecycle()
    val currency by viewModel.currencySymbol.collectAsStateWithLifecycle()

    var selectedFilter by remember { mutableStateOf("ALL") } // "ALL", "ACTIVE", "PAUSED"
    var showAddDialog by remember { mutableStateOf(false) }
    var subscriptionToEdit by remember { mutableStateOf<SubscriptionEntity?>(null) }
    var subscriptionToDelete by remember { mutableStateOf<SubscriptionEntity?>(null) }
    var dismissedCandidates by remember { mutableStateOf(setOf<String>()) }

    val activeSubs = allSubscriptions.filter { it.isActive }
    val pausedSubs = allSubscriptions.filter { !it.isActive }

    val filteredSubscriptions = when (selectedFilter) {
        "ACTIVE" -> activeSubs
        "PAUSED" -> pausedSubs
        else -> allSubscriptions
    }

    // Monthly commitments calculation
    val totalMonthlyCommitment = activeSubs.sumOf { sub ->
        when (sub.billingCycle.uppercase()) {
            "WEEKLY" -> sub.amount * (52.0 / 12.0)
            "MONTHLY" -> sub.amount
            "QUARTERLY" -> sub.amount / 3.0
            "YEARLY" -> sub.amount / 12.0
            else -> sub.amount
        }
    }
    val totalAnnualImpact = activeSubs.sumOf { it.annualCost }

    val formatter = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 0
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    subscriptionToEdit = null
                    showAddDialog = true
                },
                containerColor = PurpleCard,
                contentColor = Color.White,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.testTag("add_subscription_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Add")
                    Text(text = "Add Bill / Sub", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 88.dp)
        ) {
            // Screen Title & Description
            item {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(PurpleCard.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Repeat,
                                contentDescription = null,
                                tint = PurpleCard,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Subscriptions & EMIs",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Track recurring charges, due dates & annual costs",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Summary FinTech Hero Card (Monthly Commitment & Annual Cost)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subscriptions_summary_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = PurpleCard.copy(alpha = 0.1f)
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, PurpleCard.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "Total Committed Recurring",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "$currency${formatter.format(totalMonthlyCommitment)}",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PurpleCard
                            )
                            Text(
                                text = "/ month",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Annual Impact Pill
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Annual Cost Impact",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "$currency${formatter.format(totalAnnualImpact)} / yr",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            // Active count Pill
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Active Services",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "${activeSubs.size} Active (${pausedSubs.size} paused)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Emerald500
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Auto-detected Recurring Candidates Banner (PRD v2.0 Section 6.3)
            val visibleCandidates = detectedCandidates.filter { it.merchantTitle !in dismissedCandidates }
            if (visibleCandidates.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        visibleCandidates.forEach { candidate ->
                            AutoDetectedRecurringBanner(
                                candidate = candidate,
                                currencySymbol = currency,
                                onAddSubscription = { cand ->
                                    viewModel.addSubscription(
                                        merchantTitle = cand.merchantTitle,
                                        amount = cand.amount,
                                        category = cand.category,
                                        billingCycle = cand.billingCycle,
                                        nextDueDate = cand.predictedNextDueDate
                                    )
                                    dismissedCandidates = dismissedCandidates + cand.merchantTitle
                                },
                                onDismiss = { cand ->
                                    dismissedCandidates = dismissedCandidates + cand.merchantTitle
                                }
                            )
                        }
                    }
                }
            }

            // Filter Chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filters = listOf(
                        "ALL" to "All (${allSubscriptions.size})",
                        "ACTIVE" to "Active (${activeSubs.size})",
                        "PAUSED" to "Paused (${pausedSubs.size})"
                    )

                    filters.forEach { (key, label) ->
                        val isSelected = selectedFilter == key
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) PurpleCard else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { selectedFilter = key }
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Subscription Cards or Empty State
            if (filteredSubscriptions.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(PurpleCard.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Repeat,
                                    contentDescription = null,
                                    tint = PurpleCard,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            Text(
                                text = if (selectedFilter == "ALL") "No subscriptions added yet" else "No $selectedFilter subscriptions",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = "Add Netflix, Spotify, broadband, gym or EMIs to get reminders and see annual costs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp),
                                lineHeight = 18.sp
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Button(
                                onClick = {
                                    subscriptionToEdit = null
                                    showAddDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PurpleCard),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = "Add First Subscription", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(filteredSubscriptions, key = { it.id }) { subscription ->
                    SubscriptionCardItem(
                        subscription = subscription,
                        currencySymbol = currency,
                        onToggleActive = { viewModel.toggleSubscriptionActive(subscription) },
                        onEdit = {
                            subscriptionToEdit = subscription
                            showAddDialog = true
                        },
                        onDelete = { subscriptionToDelete = subscription }
                    )
                }
            }
        }
    }

    // Add / Edit Dialog
    if (showAddDialog) {
        AddEditSubscriptionDialog(
            subscriptionToEdit = subscriptionToEdit,
            currencySymbol = currency,
            onSave = { title, amount, category, cycle, nextDate, remDays, method, note ->
                val editingSub = subscriptionToEdit
                if (editingSub == null) {
                    viewModel.addSubscription(
                        merchantTitle = title,
                        amount = amount,
                        category = category,
                        billingCycle = cycle,
                        nextDueDate = nextDate,
                        reminderDaysBefore = remDays,
                        paymentMethod = method,
                        note = note
                    )
                } else {
                    viewModel.updateSubscription(
                        editingSub.copy(
                            merchantTitle = title,
                            amount = amount,
                            category = category,
                            billingCycle = cycle,
                            nextDueDate = nextDate,
                            reminderDaysBefore = remDays,
                            paymentMethod = method,
                            note = note
                        )
                    )
                }
                showAddDialog = false
                subscriptionToEdit = null
            },
            onDismiss = {
                showAddDialog = false
                subscriptionToEdit = null
            }
        )
    }

    // Delete Confirmation Dialog
    subscriptionToDelete?.let { subToDelete ->
        AlertDialog(
            onDismissRequest = { subscriptionToDelete = null },
            title = { Text(text = "Delete Subscription?") },
            text = { Text(text = "Are you sure you want to delete ${subToDelete.merchantTitle}? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSubscription(subToDelete)
                        subscriptionToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseExpense)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { subscriptionToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun SubscriptionCardItem(
    subscription: SubscriptionEntity,
    currencySymbol: String,
    onToggleActive: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val formatter = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 0
    }
    val formattedAmount = "$currencySymbol${formatter.format(subscription.amount)}"
    val formattedAnnual = "$currencySymbol${formatter.format(subscription.annualCost)}"

    val dateFormat = SimpleDateFormat("dd MMM", Locale.getDefault())
    val dueDateStr = dateFormat.format(Date(subscription.nextDueDate))

    val daysUntilDue = ((subscription.nextDueDate - System.currentTimeMillis()) / (1000 * 60 * 60 * 24L)).toInt()
    val dueBadgeColor = when {
        !subscription.isActive -> MaterialTheme.colorScheme.outline
        daysUntilDue in 0..3 -> RoseExpense
        daysUntilDue in 4..7 -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("subscription_item_${subscription.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (subscription.isActive) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (subscription.isActive) MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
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
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (subscription.isActive) PurpleCard.copy(alpha = 0.15f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = null,
                            tint = if (subscription.isActive) PurpleCard else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = subscription.merchantTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = subscription.category,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "•",
                                color = MaterialTheme.colorScheme.outline,
                                fontSize = 11.sp
                            )
                            Text(
                                text = subscription.billingCycle.lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = PurpleCard,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                // Active toggle switch
                Switch(
                    checked = subscription.isActive,
                    onCheckedChange = { onToggleActive() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = PurpleCard
                    ),
                    modifier = Modifier.testTag("sub_toggle_${subscription.id}")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Pricing & Annual impact row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "$formattedAmount / ${subscription.billingCycle.lowercase().take(2)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Costs $formattedAnnual / year",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }

                // Due date countdown badge
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = dueBadgeColor.copy(alpha = 0.12f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, dueBadgeColor.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = dueBadgeColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (!subscription.isActive) "Paused"
                            else if (daysUntilDue in 0..1) "Due Soon ($dueDateStr)"
                            else "Due $dueDateStr",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = dueBadgeColor
                        )
                    }
                }
            }

            if (subscription.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = subscription.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action row: Edit & Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = RoseExpense,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
