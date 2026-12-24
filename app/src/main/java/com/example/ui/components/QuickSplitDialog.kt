package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.Emerald500
import com.example.ui.theme.RoseExpense
import com.example.util.QuickSplitBillInput
import com.example.util.QuickSplitParticipantInput
import com.example.util.SPLID_CURRENCIES
import com.example.util.SplidEngine
import com.example.util.SplidSplitMode
import com.example.util.findSplidCurrency
import java.util.Locale
import kotlin.math.abs

private data class QuickBillDraft(
    val id: Long,
    val label: String,
    val amountText: String
)

private data class QuickParticipantDraft(
    val tempId: Long,
    val name: String,
    val isSelf: Boolean,
    val bills: List<QuickBillDraft>,
    val customShareText: String = "",
    val weight: Int = 1
)

private fun sanitizeQuickAmount(raw: String): String {
    val filtered = raw.filter { it.isDigit() || it == '.' }
    val parts = filtered.split('.')
    val intPart = parts.firstOrNull()?.take(8) ?: ""
    return if (parts.size > 1) {
        "$intPart.${parts.drop(1).joinToString("").take(2)}"
    } else {
        intPart
    }
}

private val QUICK_EMOJIS = listOf("🎬", "🧳", "🍕", "🚗", "🎉", "🏠", "☕")

@Composable
fun QuickSplitDialog(
    defaultCurrencyCode: String = "INR",
    defaultUpiId: String = "",
    selfName: String = "You",
    onDismiss: () -> Unit,
    onSaveAndSettle: (
        groupName: String,
        currencyCode: String,
        currencySymbol: String,
        defaultUpiId: String,
        iconEmoji: String,
        participants: List<QuickSplitParticipantInput>,
        splitMode: SplidSplitMode
    ) -> Unit
) {
    val cleanSelfName = remember(selfName) { selfName.trim().ifBlank { "You" } }
    var nextId by remember { mutableLongStateOf(100L) }
    var eventName by remember { mutableStateOf("") }
    var selectedEmoji by remember { mutableStateOf("🎬") }
    var selectedCurrency by remember { mutableStateOf(findSplidCurrency(defaultCurrencyCode)) }
    var splitMode by remember { mutableStateOf(SplidSplitMode.EQUAL) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val drafts = remember {
        mutableStateListOf(
            QuickParticipantDraft(
                tempId = 1L,
                name = cleanSelfName,
                isSelf = true,
                bills = listOf(QuickBillDraft(id = 11L, label = "", amountText = ""))
            ),
            QuickParticipantDraft(
                tempId = 2L,
                name = "Friend 1",
                isSelf = false,
                bills = listOf(QuickBillDraft(id = 12L, label = "", amountText = ""))
            )
        )
    }

    // Inline "+ Add Person" row: asks BOTH name and amount paid!
    var newPersonName by remember { mutableStateOf("") }
    var newPersonPaid by remember { mutableStateOf("") }
    var newPersonBillLabel by remember { mutableStateOf("") }

    val modelParticipants = remember(drafts.toList(), defaultUpiId) {
        drafts.map { p ->
            QuickSplitParticipantInput(
                tempId = p.tempId,
                name = p.name.trim().ifBlank { if (p.isSelf) cleanSelfName else "Friend" },
                isSelf = p.isSelf,
                upiId = if (p.isSelf) defaultUpiId.trim() else "",
                bills = p.bills.map { b ->
                    QuickSplitBillInput(
                        id = b.id,
                        label = b.label.trim(),
                        amount = b.amountText.toDoubleOrNull() ?: 0.0
                    )
                },
                customShareAmount = p.customShareText.toDoubleOrNull() ?: 0.0,
                shareWeight = p.weight.toDouble()
            )
        }
    }

    val preview = remember(modelParticipants, splitMode) {
        SplidEngine.computeQuickSplitPreview(modelParticipants, splitMode)
    }
    val sym = selectedCurrency.symbol

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 18.dp)
                .heightIn(max = 760.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                // Pinned Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Quick Split — Who Paid What?",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Enter each person's bills to see minimal settlements",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Scrollable Body (pure Column + verticalScroll, zero nested LazyColumn!)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Event Name + Emoji
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = eventName,
                            onValueChange = { eventName = it.take(50) },
                            label = { Text("Trip / Event Name") },
                            placeholder = { Text("e.g. Movie Trip, Goa Weekend") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_split_event_input")
                        )
                    }

                    // Emoji & Currency chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QUICK_EMOJIS.forEach { emoji ->
                            val selected = emoji == selectedEmoji
                            Surface(
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("quick_split_emoji_$emoji")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    TextButton(
                                        onClick = { selectedEmoji = emoji },
                                        contentPadding = PaddingValues(0.dp)
                                    ) {
                                        Text(emoji, fontSize = 16.sp)
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        SPLID_CURRENCIES.take(5).forEach { cur ->
                            val selected = cur.code == selectedCurrency.code
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.heightIn(min = 36.dp)
                            ) {
                                TextButton(
                                    onClick = { selectedCurrency = cur },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "${cur.symbol} ${cur.code}",
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Participant Cards (Multiple Labeled Bills per Person)
                    Text(
                        text = "Participants & Bills Paid (${drafts.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    drafts.forEachIndexed { pIdx, p ->
                        val totalPaidByPerson = SplidEngine.round2(
                            p.bills.sumOf { it.amountText.toDoubleOrNull() ?: 0.0 }
                        )
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (p.isSelf) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
                                }
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (p.isSelf) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (p.isSelf) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.secondary
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = p.name.trim().ifBlank { "?" }.take(1).uppercase(),
                                            color = if (p.isSelf) MaterialTheme.colorScheme.onPrimary else Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }

                                    OutlinedTextField(
                                        value = p.name,
                                        onValueChange = { updatedName ->
                                            drafts[pIdx] = p.copy(name = updatedName.take(32))
                                            errorMessage = null
                                        },
                                        label = { Text(if (p.isSelf) "You" else "Name") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (totalPaidByPerson > 0.0) Emerald500.copy(alpha = 0.16f)
                                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                                    ) {
                                        Text(
                                            text = "Paid ${SplidEngine.formatMoney(sym, totalPaidByPerson)}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (totalPaidByPerson > 0.0) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }

                                    if (!p.isSelf && drafts.size > 2) {
                                        IconButton(
                                            onClick = {
                                                drafts.removeAt(pIdx)
                                                errorMessage = null
                                            }
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Remove ${p.name}",
                                                tint = RoseExpense,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                // Bills paid by this participant
                                p.bills.forEachIndexed { bIdx, bill ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = bill.label,
                                            onValueChange = { lbl ->
                                                val updatedBills = p.bills.toMutableList()
                                                updatedBills[bIdx] = bill.copy(label = lbl.take(40))
                                                drafts[pIdx] = p.copy(bills = updatedBills)
                                            },
                                            placeholder = { Text(if (bIdx == 0) "Bill (e.g. Movie)" else "Bill label", fontSize = 12.sp) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1.2f)
                                        )
                                        OutlinedTextField(
                                            value = bill.amountText,
                                            onValueChange = { raw ->
                                                val updatedBills = p.bills.toMutableList()
                                                updatedBills[bIdx] = bill.copy(amountText = sanitizeQuickAmount(raw))
                                                drafts[pIdx] = p.copy(bills = updatedBills)
                                                errorMessage = null
                                            },
                                            placeholder = { Text("0", fontSize = 12.sp) },
                                            prefix = { Text(sym, fontSize = 12.sp) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.weight(0.9f)
                                        )
                                        if (p.bills.size > 1) {
                                            IconButton(
                                                onClick = {
                                                    val updatedBills = p.bills.toMutableList()
                                                    updatedBills.removeAt(bIdx)
                                                    drafts[pIdx] = p.copy(bills = updatedBills)
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "Remove bill",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                TextButton(
                                    onClick = {
                                        val newBillId = nextId++
                                        drafts[pIdx] = p.copy(
                                            bills = p.bills + QuickBillDraft(id = newBillId, label = "", amountText = "")
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.heightIn(min = 40.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add another bill", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    // Inline "+ Add Person" card asking BOTH Name and Amount Paid!
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Add Another Participant",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newPersonName,
                                    onValueChange = {
                                        newPersonName = it.take(32)
                                        errorMessage = null
                                    },
                                    placeholder = { Text("Name (e.g. Aman)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .testTag("quick_split_add_name_input")
                                )
                                OutlinedTextField(
                                    value = newPersonPaid,
                                    onValueChange = { newPersonPaid = sanitizeQuickAmount(it) },
                                    placeholder = { Text("Paid (0)") },
                                    prefix = { Text(sym, fontSize = 12.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(0.9f)
                                        .testTag("quick_split_add_paid_input")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newPersonBillLabel,
                                    onValueChange = { newPersonBillLabel = it.take(40) },
                                    placeholder = { Text("Bill label (optional, e.g. Food)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        val cleanName = newPersonName.trim()
                                        if (cleanName.isBlank()) {
                                            errorMessage = "Enter a name to add a participant"
                                            return@Button
                                        }
                                        val dup = drafts.any { it.name.trim().equals(cleanName, ignoreCase = true) }
                                        if (dup) {
                                            errorMessage = "$cleanName is already in this split"
                                            return@Button
                                        }
                                        val pId = nextId++
                                        val bId = nextId++
                                        drafts.add(
                                            QuickParticipantDraft(
                                                tempId = pId,
                                                name = cleanName,
                                                isSelf = false,
                                                bills = listOf(
                                                    QuickBillDraft(
                                                        id = bId,
                                                        label = newPersonBillLabel.trim(),
                                                        amountText = newPersonPaid
                                                    )
                                                )
                                            )
                                        )
                                        newPersonName = ""
                                        newPersonPaid = ""
                                        newPersonBillLabel = ""
                                        errorMessage = null
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("quick_split_add_person_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Add person")
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Split Mode Selector (Equal default, optional Custom Shares)
                    Text(
                        text = "How to Split Total",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    TabRow(
                        selectedTabIndex = splitMode.ordinal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        SplidSplitMode.entries.forEach { mode ->
                            Tab(
                                selected = splitMode == mode,
                                onClick = {
                                    if (mode == SplidSplitMode.AMOUNT && splitMode != SplidSplitMode.AMOUNT && preview.totalSpent > 0.0) {
                                        val even = SplidEngine.computeEqualShares(preview.totalSpent, drafts.map { it.tempId })
                                        drafts.indices.forEach { idx ->
                                            val amt = even[drafts[idx].tempId] ?: 0.0
                                            val txt = if (amt % 1.0 == 0.0) String.format(Locale.US, "%.0f", amt)
                                            else String.format(Locale.US, "%.2f", amt)
                                            drafts[idx] = drafts[idx].copy(customShareText = txt)
                                        }
                                    }
                                    splitMode = mode
                                    errorMessage = null
                                },
                                text = { Text(mode.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                            )
                        }
                    }

                    if (splitMode == SplidSplitMode.AMOUNT) {
                        val sumCustom = SplidEngine.round2(drafts.sumOf { it.customShareText.toDoubleOrNull() ?: 0.0 })
                        val rem = SplidEngine.round2(preview.totalSpent - sumCustom)
                        if (preview.totalSpent > 0.0) {
                            val ok = abs(rem) <= 0.05
                            Text(
                                text = when {
                                    ok -> "Custom shares matched ✓"
                                    rem > 0 -> "${SplidEngine.formatMoney(sym, rem)} remaining to assign"
                                    else -> "${SplidEngine.formatMoney(sym, abs(rem))} over total"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (ok) Emerald500 else RoseExpense
                            )
                        }
                        drafts.forEachIndexed { idx, p ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(p.name.ifBlank { "Friend" }, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                OutlinedTextField(
                                    value = p.customShareText,
                                    onValueChange = {
                                        drafts[idx] = p.copy(customShareText = sanitizeQuickAmount(it))
                                        errorMessage = null
                                    },
                                    placeholder = { Text("0") },
                                    prefix = { Text(sym, fontSize = 12.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.width(120.dp)
                                )
                            }
                        }
                    } else if (splitMode == SplidSplitMode.SHARES) {
                        drafts.forEachIndexed { idx, p ->
                            val target = preview.targetSharesByTempId[p.tempId] ?: 0.0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name.ifBlank { "Friend" }, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = "Fair share: ${SplidEngine.formatMoney(sym, target)}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { if (p.weight > 0) drafts[idx] = p.copy(weight = p.weight - 1) }) {
                                        Icon(Icons.Default.Remove, contentDescription = "Decrease share")
                                    }
                                    Text("${p.weight}x", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    IconButton(onClick = { if (p.weight < 20) drafts[idx] = p.copy(weight = p.weight + 1) }) {
                                        Icon(Icons.Default.Add, contentDescription = "Increase share")
                                    }
                                }
                            }
                        }
                    }

                    // LIVE SETTLEMENT PREVIEW (Updates instantaneously as you type!)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_split_live_preview_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Live Settlement Preview",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Total ${SplidEngine.formatMoney(sym, preview.totalSpent)}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            }

                            if (splitMode == SplidSplitMode.EQUAL && preview.totalSpent > 0.0) {
                                Text(
                                    text = "Fair share per person: ${SplidEngine.formatMoney(sym, preview.perPersonEqualShare)}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (preview.totalSpent <= 0.0) {
                                Text(
                                    text = "Enter how much each person paid above to see who owes whom.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (!preview.isBalanced) {
                                Text(
                                    text = "Adjust custom shares to match total before settling.",
                                    fontSize = 12.sp,
                                    color = RoseExpense
                                )
                            } else if (preview.suggestedTransfers.isEmpty()) {
                                Text(
                                    text = "✓ Everyone already paid their exact share!",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Emerald500
                                )
                            } else {
                                // Per-person summary chips
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    preview.balances.forEach { b ->
                                        val isPos = b.netBalance > 0.01
                                        val isNeg = b.netBalance < -0.01
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = when {
                                                isPos -> Emerald500.copy(alpha = 0.16f)
                                                isNeg -> RoseExpense.copy(alpha = 0.14f)
                                                else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                                            }
                                        ) {
                                            Text(
                                                text = "${b.member.name}: ${
                                                    when {
                                                        isPos -> "+${SplidEngine.formatMoney(sym, b.netBalance)}"
                                                        isNeg -> SplidEngine.formatMoney(sym, b.netBalance)
                                                        else -> "Settled"
                                                    }
                                                }",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = when {
                                                    isPos -> Emerald500
                                                    isNeg -> RoseExpense
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                                preview.suggestedTransfers.forEach { t ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(t.fromName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = "pays",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(t.toName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }
                                        Text(
                                            text = SplidEngine.formatMoney(sym, t.amount),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp,
                                            color = Emerald500
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = !isSaving,
                        onClick = {
                            if (isSaving) return@Button
                            // Auto-include inline "+ Add Person" draft if user typed a name and hit Save
                            val finalList = modelParticipants.toMutableList()
                            val pendingName = newPersonName.trim()
                            if (pendingName.isNotBlank() && finalList.none { it.name.equals(pendingName, ignoreCase = true) }) {
                                finalList.add(
                                    QuickSplitParticipantInput(
                                        tempId = nextId++,
                                        name = pendingName,
                                        isSelf = false,
                                        bills = listOf(
                                            QuickSplitBillInput(
                                                id = nextId++,
                                                label = newPersonBillLabel.trim(),
                                                amount = newPersonPaid.toDoubleOrNull() ?: 0.0
                                            )
                                        )
                                    )
                                )
                            }
                            if (finalList.size < 2) {
                                errorMessage = "Add at least 2 participants to split bills"
                                return@Button
                            }
                            if (finalList.any { it.name.isBlank() }) {
                                errorMessage = "Every participant needs a name"
                                return@Button
                            }
                            val finalPreview = SplidEngine.computeQuickSplitPreview(finalList, splitMode)
                            if (finalPreview.totalSpent <= 0.0) {
                                errorMessage = "Enter at least one bill amount paid"
                                return@Button
                            }
                            if (!finalPreview.isBalanced) {
                                errorMessage = "Custom shares must add up to ${SplidEngine.formatMoney(sym, finalPreview.totalSpent)}"
                                return@Button
                            }
                            isSaving = true
                            onSaveAndSettle(
                                eventName.trim().ifBlank { "Quick Split" },
                                selectedCurrency.code,
                                selectedCurrency.symbol,
                                defaultUpiId.trim(),
                                selectedEmoji,
                                finalList,
                                splitMode
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("quick_split_save_and_settle_button")
                    ) {
                        Text("Save & Settle", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
