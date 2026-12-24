package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.ExpenseEntity
import com.example.data.local.SplitParticipantEntity
import com.example.ui.theme.Emerald500
import com.example.ui.theme.RoseExpense
import com.example.util.QrCodeGenerator
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

data class ParticipantInput(
    val name: String,
    val shareAmount: Double = 0.0,
    val shareText: String = "",
    val isSelf: Boolean = false
)

private fun sanitizeSplitAmountInput(raw: String): String {
    val filtered = raw.filter { it.isDigit() || it == '.' }
    val parts = filtered.split('.')
    val intPart = parts.firstOrNull()?.take(8) ?: ""
    return if (parts.size > 1) {
        val decPart = parts.drop(1).joinToString("").take(2)
        "$intPart.$decPart"
    } else {
        intPart
    }
}

private fun roundCurrency(value: Double): Double = round(value * 100.0) / 100.0

@Composable
fun CreateSplitBillDialog(
    initialExpense: ExpenseEntity? = null,
    defaultUpiId: String = "",
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        totalAmount: Double,
        splitType: String,
        payerName: String,
        upiId: String,
        note: String,
        participants: List<SplitParticipantEntity>,
        expenseId: Long?
    ) -> Unit
) {
    var title by remember { mutableStateOf(initialExpense?.title ?: "") }
    var totalAmountText by remember {
        mutableStateOf(
            if (initialExpense != null && initialExpense.amount > 0.0) {
                val amt = initialExpense.amount
                if (amt % 1.0 == 0.0) String.format(Locale.US, "%.0f", amt)
                else String.format(Locale.US, "%.2f", amt)
            } else {
                ""
            }
        )
    }
    var upiId by remember { mutableStateOf(defaultUpiId) }
    var note by remember { mutableStateOf(initialExpense?.note ?: "") }
    var splitType by remember { mutableStateOf("EQUAL") } // "EQUAL" or "EXACT"
    var isSaving by remember { mutableStateOf(false) }

    // Default participants list
    val participants = remember {
        mutableStateListOf(
            ParticipantInput(name = "You", isSelf = true),
            ParticipantInput(name = "Friend 1", isSelf = false)
        )
    }

    var newFriendName by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val totalAmount = totalAmountText.toDoubleOrNull() ?: 0.0
    val perPersonEqualShare = if (participants.isNotEmpty() && totalAmount > 0.0) {
        roundCurrency(totalAmount / participants.size)
    } else {
        0.0
    }
    val customSharesTotal = roundCurrency(participants.sumOf { it.shareAmount })
    val customRemaining = roundCurrency(totalAmount - customSharesTotal)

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
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Pinned Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (initialExpense != null) "Split Expense" else "New Split Bill",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Divide expenses & track who owes you",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Scrollable Form Body (no nested LazyColumn inside verticalScroll!)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it.take(100)
                            errorMessage = null
                        },
                        label = { Text("Bill Description / Event") },
                        placeholder = { Text("e.g. Dinner at Social, Goa Trip") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("split_bill_title_input"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = totalAmountText,
                        onValueChange = { raw ->
                            totalAmountText = sanitizeSplitAmountInput(raw)
                            errorMessage = null
                        },
                        label = { Text("Total Bill (₹)") },
                        placeholder = { Text("0") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("split_bill_amount_input"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it.trim().take(100) },
                        label = { Text("Your UPI ID (to receive)") },
                        placeholder = { Text("user@upi") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("split_bill_upi_input"),
                        singleLine = true
                    )

                    // Split Mode Selector
                    TabRow(
                        selectedTabIndex = if (splitType == "EQUAL") 0 else 1,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        Tab(
                            selected = splitType == "EQUAL",
                            onClick = {
                                splitType = "EQUAL"
                                errorMessage = null
                            },
                            text = { Text("Split Equally") }
                        )
                        Tab(
                            selected = splitType == "EXACT",
                            onClick = {
                                if (splitType != "EXACT") {
                                    // Pre-fill custom shares evenly so users only tweak differences
                                    if (totalAmount > 0.0 && participants.isNotEmpty()) {
                                        val evenShare = roundCurrency(totalAmount / participants.size)
                                        var running = 0.0
                                        participants.indices.forEach { idx ->
                                            val share = if (idx == participants.lastIndex) {
                                                roundCurrency(totalAmount - running)
                                            } else {
                                                evenShare
                                            }
                                            running += share
                                            val text = if (share % 1.0 == 0.0) {
                                                String.format(Locale.US, "%.0f", share)
                                            } else {
                                                String.format(Locale.US, "%.2f", share)
                                            }
                                            participants[idx] = participants[idx].copy(
                                                shareAmount = share,
                                                shareText = text
                                            )
                                        }
                                    }
                                    splitType = "EXACT"
                                    errorMessage = null
                                }
                            },
                            text = { Text("Custom Shares") }
                        )
                    }

                    // Participants Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Participants (${participants.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (splitType == "EXACT" && totalAmount > 0.0) {
                            val isBalanced = abs(customRemaining) <= 0.05
                            Text(
                                text = when {
                                    isBalanced -> "Matched ✓"
                                    customRemaining > 0 -> "₹${String.format(Locale.US, "%.2f", customRemaining)} left"
                                    else -> "₹${String.format(Locale.US, "%.2f", abs(customRemaining))} over"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isBalanced) Emerald500 else RoseExpense
                            )
                        }
                    }

                    // Participants List
                    participants.forEachIndexed { index, item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = if (item.isSelf) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                }
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(if (item.isSelf) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = item.name.take(1).uppercase(),
                                            color = if (item.isSelf) MaterialTheme.colorScheme.onPrimary else Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = if (item.isSelf) "${item.name} (Paid by You)" else item.name,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp
                                        )
                                        if (splitType == "EQUAL") {
                                            Text(
                                                text = "Share: ₹${String.format(Locale.US, "%.2f", perPersonEqualShare)}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                if (splitType == "EXACT") {
                                    OutlinedTextField(
                                        value = item.shareText,
                                        onValueChange = { raw ->
                                            val sanitized = sanitizeSplitAmountInput(raw)
                                            val parsed = sanitized.toDoubleOrNull() ?: 0.0
                                            participants[index] = item.copy(
                                                shareText = sanitized,
                                                shareAmount = parsed
                                            )
                                            errorMessage = null
                                        },
                                        placeholder = { Text("0") },
                                        prefix = { Text("₹", fontSize = 12.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.width(108.dp)
                                    )
                                }

                                if (!item.isSelf && participants.size > 2) {
                                    IconButton(
                                        onClick = {
                                            participants.removeAt(index)
                                            errorMessage = null
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Remove ${item.name}",
                                            tint = RoseExpense,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Add new friend input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newFriendName,
                            onValueChange = { newFriendName = it.take(40) },
                            placeholder = { Text("Friend's Name (e.g. Rahul)") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("split_bill_friend_input"),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val trimmed = newFriendName.trim()
                                if (trimmed.isNotBlank()) {
                                    participants.add(ParticipantInput(name = trimmed))
                                    newFriendName = ""
                                    errorMessage = null
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("add_split_friend_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add friend")
                        }
                    }
                }

                // Pinned Validation Error
                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = errorMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(12.dp))

                // Pinned Footer Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = !isSaving,
                        onClick = {
                            if (isSaving) return@Button
                            val cleanTitle = title.trim()
                            if (cleanTitle.isBlank()) {
                                errorMessage = "Please enter a bill description"
                                return@Button
                            }
                            if (totalAmount <= 0.0) {
                                errorMessage = "Please enter a valid bill amount"
                                return@Button
                            }
                            if (participants.size < 2) {
                                errorMessage = "Please add at least 1 friend to split with"
                                return@Button
                            }
                            if (splitType == "EXACT" && abs(customRemaining) > 0.05) {
                                errorMessage = "Custom shares (₹${String.format(Locale.US, "%.2f", customSharesTotal)}) must equal ₹${String.format(Locale.US, "%.2f", totalAmount)}"
                                return@Button
                            }

                            isSaving = true
                            val equalBase = roundCurrency(totalAmount / participants.size)
                            var runningEqual = 0.0
                            val entityParticipants = participants.mapIndexed { idx, p ->
                                val share = if (splitType == "EQUAL") {
                                    if (idx == participants.lastIndex) {
                                        roundCurrency(totalAmount - runningEqual)
                                    } else {
                                        runningEqual += equalBase
                                        equalBase
                                    }
                                } else {
                                    roundCurrency(p.shareAmount)
                                }
                                SplitParticipantEntity(
                                    splitBillId = 0,
                                    participantName = p.name,
                                    shareAmount = share,
                                    isPaid = p.isSelf,
                                    paidAt = if (p.isSelf) System.currentTimeMillis() else null,
                                    isSelf = p.isSelf
                                )
                            }

                            onSave(
                                cleanTitle,
                                roundCurrency(totalAmount),
                                splitType,
                                "You",
                                upiId.trim(),
                                note.trim(),
                                entityParticipants,
                                initialExpense?.id
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("confirm_create_split_button")
                    ) {
                        Text("Create Split", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun SplitDetailsDialog(
    billWithParticipants: com.example.data.local.SplitBillWithParticipants,
    userUpiId: String,
    onDismiss: () -> Unit,
    onToggleParticipantPaid: (participantId: Long, isPaid: Boolean) -> Unit,
    onDeleteBill: (billId: Long) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var showQrDialogForParticipant by remember { mutableStateOf<SplitParticipantEntity?>(null) }

    val bill = billWithParticipants.bill
    val participants = billWithParticipants.participants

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
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 640.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bill.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Total: ₹${String.format(Locale.US, "%.2f", bill.totalAmount)}  •  Pending: ₹${String.format(Locale.US, "%.2f", billWithParticipants.totalPendingOwedToYou)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (billWithParticipants.isAllSettled) Emerald500 else RoseExpense,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(participants) { participant ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = if (participant.isPaid) {
                                    Emerald500.copy(alpha = 0.08f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                }
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(if (participant.isPaid) Emerald500 else Color.Gray),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = participant.participantName.take(1).uppercase(),
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = if (participant.isSelf) "${participant.participantName} (Payer)" else participant.participantName,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "Owes: ₹${String.format(Locale.US, "%.2f", participant.shareAmount)}",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    if (!participant.isSelf) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(
                                                checked = participant.isPaid,
                                                onCheckedChange = { isChecked ->
                                                    onToggleParticipantPaid(participant.id, isChecked)
                                                },
                                                colors = CheckboxDefaults.colors(checkedColor = Emerald500)
                                            )
                                            Text(
                                                text = if (participant.isPaid) "Settled" else "Pending",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (participant.isPaid) Emerald500 else RoseExpense
                                            )
                                        }
                                    }
                                }

                                if (!participant.isSelf && !participant.isPaid) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // UPI QR Code Button
                                        Button(
                                            onClick = { showQrDialogForParticipant = participant },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                                        ) {
                                            Icon(
                                                Icons.Default.QrCode2,
                                                contentDescription = "QR",
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Show QR",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }

                                        // WhatsApp / Message Share Button
                                        Button(
                                            onClick = {
                                                val targetUpi = if (bill.upiId.isNotBlank()) bill.upiId else userUpiId
                                                val upiUri = QrCodeGenerator.buildUpiUri(
                                                    upiId = targetUpi,
                                                    payeeName = bill.payerName,
                                                    amount = participant.shareAmount,
                                                    note = "${bill.title} split"
                                                )
                                                val shareText = "Hey ${participant.participantName}! Your share for '${bill.title}' is ₹${String.format(Locale.US, "%.2f", participant.shareAmount)}.\n\nPay via UPI: $upiUri"
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                                }
                                                context.startActivity(Intent.createChooser(sendIntent, "Share split link via..."))
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                        ) {
                                            Icon(
                                                Icons.Default.Share,
                                                contentDescription = "Share",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("WhatsApp", fontSize = 11.sp, color = MaterialTheme.colorScheme.onPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Delete bill option
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            onDeleteBill(bill.id)
                            onDismiss()
                        }
                    ) {
                        Text("Delete Split Bill", color = RoseExpense, fontSize = 12.sp)
                    }

                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }

    // QR Code Dialog Sub-modal
    showQrDialogForParticipant?.let { p ->
        val targetUpi = if (bill.upiId.isNotBlank()) bill.upiId else userUpiId
        val upiUri = QrCodeGenerator.buildUpiUri(
            upiId = targetUpi,
            payeeName = bill.payerName,
            amount = p.shareAmount,
            note = "${bill.title} split"
        )
        val qrBitmap = remember(upiUri) {
            QrCodeGenerator.generateQrBitmap(upiUri, sizePx = 480)
        }

        Dialog(onDismissRequest = { showQrDialogForParticipant = null }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Pay via UPI QR Code",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${p.participantName}'s share: ₹${String.format(Locale.US, "%.2f", p.shareAmount)}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "UPI QR Code",
                            modifier = Modifier
                                .size(200.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .padding(8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Scan with GPay, PhonePe, Paytm, BHIM, or any UPI App",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(upiUri))
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Copy Link", fontSize = 12.sp)
                        }

                        Button(
                            onClick = { showQrDialogForParticipant = null },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Text("Close", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
