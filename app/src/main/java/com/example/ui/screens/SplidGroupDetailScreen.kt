package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SplidEntryWithSplits
import com.example.data.local.SplidGroupBundle
import com.example.ui.components.ManageGroupMembersDialog
import com.example.ui.components.SplidEntryDialog
import com.example.ui.components.SplidExportSummaryDialog
import com.example.ui.components.SplidQrDialog
import com.example.ui.theme.Emerald500
import com.example.ui.theme.RoseExpense
import com.example.util.MemberBalance
import com.example.util.QrCodeGenerator
import com.example.util.SplidEngine
import com.example.util.SplidEntryType
import com.example.util.SplidSplitMode
import com.example.util.SuggestedTransfer
import com.example.util.findSplidCurrency
import com.example.viewmodel.ExpenseViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun SplidGroupDetailScreen(
    bundle: SplidGroupBundle,
    viewModel: ExpenseViewModel,
    fallbackUpiId: String,
    initialTab: Int = 0,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val summary = remember(bundle) { SplidEngine.computeGroupSummary(bundle) }
    val sym = bundle.group.currencySymbol
    val selfId = remember(bundle.members) { bundle.members.firstOrNull { it.isSelf }?.id ?: -1L }
    val dateFormat = remember { SimpleDateFormat("dd MMM, yyyy", Locale.getDefault()) }

    var activeTab by remember(bundle.group.id, initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) } // 0 = Overview, 1 = Balances
    var showAddEntryDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<SplidEntryWithSplits?>(null) }
    var showMembersDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var qrTransfer by remember { mutableStateOf<SuggestedTransfer?>(null) }

    val sortedEntries = remember(bundle.entries) {
        bundle.entries.sortedByDescending { it.entry.createdAt }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingEntry = null
                    showAddEntryDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("splid_add_entry_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Entry")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Entry", fontWeight = FontWeight.Bold)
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
            Spacer(modifier = Modifier.height(8.dp))

            // Top App Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Groups")
                    }
                    Text(bundle.group.iconEmoji, fontSize = 24.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bundle.group.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${bundle.members.size} members  •  ${bundle.group.currencyCode}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row {
                    IconButton(onClick = { showMembersDialog = true }) {
                        Icon(Icons.Default.Group, contentDescription = "Manage members")
                    }
                    IconButton(onClick = { showExportDialog = true }) {
                        Icon(Icons.Default.Share, contentDescription = "Export summary")
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete group", tint = RoseExpense)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Splid's signature 2-tab bar: Overview | Balances
            TabRow(
                selectedTabIndex = activeTab,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("Overview (${bundle.entries.size})", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("splid_overview_tab")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = {
                        val badge = if (summary.suggestedTransfers.isNotEmpty()) " (${summary.suggestedTransfers.size})" else ""
                        Text("Balances$badge", fontWeight = FontWeight.Bold)
                    },
                    modifier = Modifier.testTag("splid_balances_tab")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (activeTab == 0) {
                // OVERVIEW TAB
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 90.dp)
                ) {
                    // Summary KPI Card
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("TOTAL SPEND", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = SplidEngine.formatMoney(sym, summary.totalNetSpend),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("YOUR SHARE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = SplidEngine.formatMoney(sym, summary.selfShare),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = when {
                                            summary.selfBalance > 0.01 -> "OWED TO YOU"
                                            summary.selfBalance < -0.01 -> "YOU OWE"
                                            else -> "YOUR STATUS"
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            summary.selfBalance > 0.01 -> Emerald500
                                            summary.selfBalance < -0.01 -> RoseExpense
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (abs(summary.selfBalance) <= 0.01) "Settled" else SplidEngine.formatMoney(sym, abs(summary.selfBalance)),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = when {
                                            summary.selfBalance > 0.01 -> Emerald500
                                            summary.selfBalance < -0.01 -> RoseExpense
                                            else -> Emerald500
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (sortedEntries.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        Icons.Default.Receipt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("No entries yet", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "Tap + Add Entry to log expenses, refunds, or direct payments.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(sortedEntries, key = { it.entry.id }) { item ->
                            val e = item.entry
                            val type = SplidEntryType.fromCode(e.entryType)
                            val mode = SplidSplitMode.fromCode(e.splitMode)
                            val selfImpact = if (selfId != -1L) SplidEngine.computeMemberImpactForEntry(selfId, item) else 0.0
                            val entryCur = findSplidCurrency(e.currencyCode)
                            val isForeign = !e.currencyCode.equals(bundle.group.currencyCode, ignoreCase = true)

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        editingEntry = item
                                        showAddEntryDialog = true
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = when (type) {
                                            SplidEntryType.EXPENSE -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                            SplidEntryType.INCOME -> Emerald500.copy(alpha = 0.15f)
                                            SplidEntryType.PAYMENT -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                                        },
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = when (type) {
                                                    SplidEntryType.EXPENSE -> Icons.Default.Receipt
                                                    SplidEntryType.INCOME -> Icons.Default.Savings
                                                    SplidEntryType.PAYMENT -> Icons.Default.Payments
                                                },
                                                contentDescription = type.label,
                                                tint = when (type) {
                                                    SplidEntryType.EXPENSE -> MaterialTheme.colorScheme.primary
                                                    SplidEntryType.INCOME -> Emerald500
                                                    SplidEntryType.PAYMENT -> MaterialTheme.colorScheme.tertiary
                                                },
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = e.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${e.paidBySummary}  •  ${dateFormat.format(Date(e.createdAt))}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (type != SplidEntryType.PAYMENT) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.surface
                                                ) {
                                                    Text(
                                                        text = mode.label,
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            if (isForeign) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                                ) {
                                                    Text(
                                                        text = "${SplidEngine.formatMoney(entryCur.symbol, e.amount)} ${e.currencyCode}",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = SplidEngine.formatMoney(sym, e.convertedAmount),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.sp
                                        )
                                        if (type != SplidEntryType.PAYMENT && abs(selfImpact) > 0.01) {
                                            Text(
                                                text = if (selfImpact > 0) "+${SplidEngine.formatMoney(sym, selfImpact)}"
                                                else SplidEngine.formatMoney(sym, selfImpact),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (selfImpact > 0) Emerald500 else RoseExpense
                                            )
                                        } else if (type == SplidEntryType.PAYMENT) {
                                            Text(
                                                text = "Transfer",
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // BALANCES TAB (Splid diverging bars + Minimal Payments)
                val maxAbsBalance = remember(summary.balances) {
                    summary.balances.maxOfOrNull { abs(it.netBalance) }?.coerceAtLeast(1.0) ?: 1.0
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 90.dp)
                ) {
                    item {
                        Text(
                            text = "Member Balances",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                summary.balances.forEach { bal ->
                                    BalanceBarRow(
                                        balance = bal,
                                        maxAbs = maxAbsBalance,
                                        currencySymbol = sym
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "How to Settle",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (summary.suggestedTransfers.isEmpty()) "0 payments"
                                else "${summary.suggestedTransfers.size} minimal payment${if (summary.suggestedTransfers.size == 1) "" else "s"}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (summary.suggestedTransfers.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = Emerald500.copy(alpha = 0.12f)),
                                border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = "Settled",
                                        tint = Emerald500,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text("All Settled Up!", fontWeight = FontWeight.Bold, color = Emerald500)
                                        Text(
                                            "Every member's balance is zero. No payments needed.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(summary.suggestedTransfers) { transfer ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Text(transfer.fromName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = "pays",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(transfer.toName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        }
                                        Text(
                                            text = SplidEngine.formatMoney(sym, transfer.amount),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                viewModel.recordSplidSettlement(
                                                    groupId = bundle.group.id,
                                                    currencyCode = bundle.group.currencyCode,
                                                    transfer = transfer
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Emerald500,
                                                contentColor = Color(0xFF003822)
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1.2f)
                                                .heightIn(min = 44.dp)
                                        ) {
                                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Mark Paid", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }

                                        OutlinedButton(
                                            onClick = { qrTransfer = transfer },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(0.9f)
                                                .heightIn(min = 44.dp)
                                        ) {
                                            Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("QR", fontSize = 12.sp)
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                val upi = transfer.toUpiId.ifBlank { fallbackUpiId }
                                                val upiLink = if (upi.isNotBlank()) {
                                                    "\nPay via UPI: ${QrCodeGenerator.buildUpiUri(upi, transfer.toName, transfer.amount, "${bundle.group.name} split")}"
                                                } else ""
                                                val text = "Hey ${transfer.fromName}! Your settlement for '${bundle.group.name}' is ${SplidEngine.formatMoney(sym, transfer.amount)} to ${transfer.toName}.$upiLink"
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, text)
                                                }
                                                context.startActivity(Intent.createChooser(intent, "Remind via..."))
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 44.dp)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Remind", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEntryDialog) {
        SplidEntryDialog(
            group = bundle.group,
            members = bundle.members,
            existingEntry = editingEntry,
            onDismiss = {
                showAddEntryDialog = false
                editingEntry = null
            },
            onSave = { entry, payers, shares ->
                viewModel.saveSplidEntry(entry, payers, shares)
                showAddEntryDialog = false
                editingEntry = null
            },
            onDelete = { entryId ->
                viewModel.deleteSplidEntry(entryId)
                showAddEntryDialog = false
                editingEntry = null
            }
        )
    }

    if (showMembersDialog) {
        ManageGroupMembersDialog(
            members = bundle.members,
            onDismiss = { showMembersDialog = false },
            onAddMember = { name, upi ->
                viewModel.addSplidMember(bundle.group.id, name, upi)
            },
            onUpdateMember = { updated ->
                viewModel.updateSplidMember(updated)
            },
            onDeleteMember = { memberId, onResult ->
                viewModel.deleteSplidMemberIfUnused(memberId, onResult)
            }
        )
    }

    if (showExportDialog) {
        SplidExportSummaryDialog(
            bundle = bundle,
            summary = summary,
            onDismiss = { showExportDialog = false }
        )
    }

    qrTransfer?.let { transfer ->
        SplidQrDialog(
            transfer = transfer,
            currencySymbol = sym,
            groupName = bundle.group.name,
            fallbackUpiId = fallbackUpiId,
            onDismiss = { qrTransfer = null }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete '${bundle.group.name}'?") },
            text = { Text("This removes the group, its members, and all entries from your device.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSplidGroup(bundle.group.id)
                        showDeleteConfirm = false
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseExpense, contentColor = Color.White)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BalanceBarRow(
    balance: MemberBalance,
    maxAbs: Double,
    currencySymbol: String
) {
    val fraction = (abs(balance.netBalance) / maxAbs).toFloat().coerceIn(0f, 1f)
    val isPositive = balance.netBalance > 0.01
    val isNegative = balance.netBalance < -0.01

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (balance.member.isSelf) "${balance.member.name} (You)" else balance.member.name,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            Text(
                text = when {
                    isPositive -> "+${SplidEngine.formatMoney(currencySymbol, balance.netBalance)}"
                    isNegative -> SplidEngine.formatMoney(currencySymbol, balance.netBalance)
                    else -> "Settled"
                },
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = when {
                    isPositive -> Emerald500
                    isNegative -> RoseExpense
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        // Center-zero diverging bar (classic Splid visual)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        ) {
            // Left half (negative / owes)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (isNegative) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp))
                            .background(RoseExpense)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            )
            // Right half (positive / owed)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                contentAlignment = Alignment.CenterStart
            ) {
                if (isPositive) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                            .background(Emerald500)
                    )
                }
            }
        }
    }
}
