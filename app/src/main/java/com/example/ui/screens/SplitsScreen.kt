package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.SplitBillWithParticipants
import com.example.ui.components.CreateSplidGroupDialog
import com.example.ui.components.QuickSplitDialog
import com.example.ui.components.SplitDetailsDialog
import com.example.ui.theme.Emerald500
import com.example.ui.theme.RoseExpense
import com.example.util.SplidEngine
import com.example.viewmodel.ExpenseViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun SplitsScreen(
    viewModel: ExpenseViewModel,
    onNavigateBack: () -> Unit = {}
) {
    val splidGroups by viewModel.allSplidGroups.collectAsStateWithLifecycle()
    val selectedGroupId by viewModel.selectedSplidGroupId.collectAsStateWithLifecycle()
    val initialGroupTab by viewModel.initialSplidGroupTab.collectAsStateWithLifecycle()
    val legacySplitBills by viewModel.allSplitBills.collectAsStateWithLifecycle()
    val userUpiId by viewModel.userUpiId.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val currencySymbol by viewModel.currencySymbol.collectAsStateWithLifecycle()

    var showQuickSplitDialog by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var selectedLegacyBill by remember { mutableStateOf<SplitBillWithParticipants?>(null) }

    val selectedGroup = remember(splidGroups, selectedGroupId) {
        selectedGroupId?.let { id -> splidGroups.firstOrNull { it.group.id == id } }
    }

    // If a group is opened, render the Splid-style Group Detail view (Overview | Balances)
    if (selectedGroup != null) {
        SplidGroupDetailScreen(
            bundle = selectedGroup,
            viewModel = viewModel,
            fallbackUpiId = userUpiId,
            initialTab = initialGroupTab,
            onBack = { viewModel.selectSplidGroup(null) }
        )
        return
    }

    val groupSummaries = remember(splidGroups) {
        splidGroups.map { bundle -> bundle to SplidEngine.computeGroupSummary(bundle) }
    }

    val defaultCurrencyCode = remember(currencySymbol) {
        when (currencySymbol) {
            "$" -> "USD"
            "€" -> "EUR"
            "£" -> "GBP"
            else -> "INR"
        }
    }

    val totalOwedToYou = SplidEngine.round2(
        groupSummaries.sumOf { (_, s) -> if (s.selfBalance > 0.01) s.selfBalance else 0.0 } +
            legacySplitBills.sumOf { it.totalPendingOwedToYou }
    )
    val totalYouOwe = SplidEngine.round2(
        groupSummaries.sumOf { (_, s) -> if (s.selfBalance < -0.01) abs(s.selfBalance) else 0.0 }
    )
    val dateFormat = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateGroupDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("splid_new_group_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Add, contentDescription = "New Group")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Group", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Title Bar
            Text(
                text = "Split Bills & Groups",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Track group tabs, flexible shares & minimal settlements",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // KPI Summary Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1.1f),
                    colors = CardDefaults.cardColors(
                        containerColor = if (totalOwedToYou > 0.01) Emerald500.copy(alpha = 0.12f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "OWED TO YOU",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (totalOwedToYou > 0.01) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = SplidEngine.formatMoney(currencySymbol, totalOwedToYou),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (totalOwedToYou > 0.01) Emerald500 else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(
                        containerColor = if (totalYouOwe > 0.01) RoseExpense.copy(alpha = 0.12f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "YOU OWE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (totalYouOwe > 0.01) RoseExpense else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = SplidEngine.formatMoney(currencySymbol, totalYouOwe),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (totalYouOwe > 0.01) RoseExpense else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(0.75f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "GROUPS",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${splidGroups.size}",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Prominent Quick Split ("Who Paid What?") Entry Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { showQuickSplitDialog = true }
                    .testTag("open_quick_split_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = "Quick Split",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Quick Split — Who Paid What?",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Movie ${currencySymbol}900 + Food ${currencySymbol}600 → instant minimal payouts",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open Quick Split",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (groupSummaries.isEmpty() && legacySplitBills.isEmpty()) {
                // Empty state
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.size(74.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Group,
                                    contentDescription = "Split Groups",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No Split Groups Yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Use Quick Split above to enter what each person paid right now, or start a group for ongoing trips, flatmates, and dinners.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = { showCreateGroupDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("splid_create_first_group_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Create First Group", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 90.dp)
                ) {
                    if (groupSummaries.isNotEmpty()) {
                        items(groupSummaries, key = { "group_${it.first.group.id}" }) { (bundle, summary) ->
                            val sym = bundle.group.currencySymbol
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.selectSplidGroup(bundle.group.id) }
                                    .testTag("splid_group_card_${bundle.group.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(bundle.group.iconEmoji, fontSize = 24.sp)
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = bundle.group.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${bundle.members.size} people  •  ${bundle.entries.size} entries  •  Spent ${SplidEngine.formatMoney(sym, summary.totalNetSpend)}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (summary.isAllSettled) "✓ All settled"
                                            else "${summary.suggestedTransfers.size} transfer${if (summary.suggestedTransfers.size == 1) "" else "s"} to settle",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (summary.isAllSettled) Emerald500 else MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Column(horizontalAlignment = Alignment.End) {
                                        when {
                                            summary.selfBalance > 0.01 -> {
                                                Text("you get", fontSize = 10.sp, color = Emerald500)
                                                Text(
                                                    text = "+${SplidEngine.formatMoney(sym, summary.selfBalance)}",
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 15.sp,
                                                    color = Emerald500
                                                )
                                            }
                                            summary.selfBalance < -0.01 -> {
                                                Text("you owe", fontSize = 10.sp, color = RoseExpense)
                                                Text(
                                                    text = SplidEngine.formatMoney(sym, abs(summary.selfBalance)),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 15.sp,
                                                    color = RoseExpense
                                                )
                                            }
                                            else -> {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = Emerald500.copy(alpha = 0.14f)
                                                ) {
                                                    Text(
                                                        text = "Settled",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Emerald500,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Legacy single-bill splits preserved cleanly so earlier data is never lost
                    if (legacySplitBills.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Quick Splits (Single Bills)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        items(legacySplitBills, key = { "legacy_${it.bill.id}" }) { item ->
                            val bill = item.bill
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedLegacyBill = item },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(bill.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(
                                            text = "${dateFormat.format(Date(bill.createdAt))}  •  ${item.participants.size} people",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(SplidEngine.formatMoney(currencySymbol, bill.totalAmount), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            Text(
                                                text = if (item.isAllSettled) "✓ Settled" else "Owed ${SplidEngine.formatMoney(currencySymbol, item.totalPendingOwedToYou)}",
                                                fontSize = 11.sp,
                                                color = if (item.isAllSettled) Emerald500 else RoseExpense
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Icon(Icons.Default.QrCode, contentDescription = "Manage", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuickSplitDialog) {
        QuickSplitDialog(
            defaultCurrencyCode = defaultCurrencyCode,
            defaultUpiId = userUpiId,
            selfName = userName.ifBlank { "You" },
            onDismiss = { showQuickSplitDialog = false },
            onSaveAndSettle = { groupName, curCode, curSym, upi, emoji, participants, mode ->
                viewModel.createQuickSplitGroupAndOpen(
                    groupName = groupName,
                    currencyCode = curCode,
                    currencySymbol = curSym,
                    defaultUpiId = upi,
                    iconEmoji = emoji,
                    participants = participants,
                    splitMode = mode
                )
                showQuickSplitDialog = false
            }
        )
    }

    if (showCreateGroupDialog) {
        CreateSplidGroupDialog(
            defaultCurrencyCode = defaultCurrencyCode,
            defaultUpiId = userUpiId,
            selfName = userName.ifBlank { "You" },
            onDismiss = { showCreateGroupDialog = false },
            onCreate = { name, curCode, curSym, upi, emoji, members ->
                viewModel.createSplidGroup(
                    name = name,
                    currencyCode = curCode,
                    currencySymbol = curSym,
                    defaultUpiId = upi,
                    iconEmoji = emoji,
                    memberNames = members,
                    selfUpiId = upi,
                    openAfterCreate = true
                )
                showCreateGroupDialog = false
            }
        )
    }

    selectedLegacyBill?.let { billWithParticipants ->
        val fresh = legacySplitBills.firstOrNull { it.bill.id == billWithParticipants.bill.id } ?: billWithParticipants
        SplitDetailsDialog(
            billWithParticipants = fresh,
            userUpiId = userUpiId,
            onDismiss = { selectedLegacyBill = null },
            onToggleParticipantPaid = { participantId, isPaid ->
                viewModel.setSplitParticipantPaid(fresh.bill.id, participantId, isPaid)
            },
            onDeleteBill = { billId ->
                viewModel.deleteSplitBill(billId)
                selectedLegacyBill = null
            }
        )
    }
}
