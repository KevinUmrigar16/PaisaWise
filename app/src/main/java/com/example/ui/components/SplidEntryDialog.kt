package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.SplidEntryEntity
import com.example.data.local.SplidEntryPayerEntity
import com.example.data.local.SplidEntryShareEntity
import com.example.data.local.SplidEntryWithSplits
import com.example.data.local.SplidGroupEntity
import com.example.data.local.SplidMemberEntity
import com.example.ui.theme.Emerald500
import com.example.ui.theme.RoseExpense
import com.example.util.SPLID_CURRENCIES
import com.example.util.SplidEngine
import com.example.util.SplidEntryType
import com.example.util.SplidSplitMode
import com.example.util.estimateExchangeRate
import com.example.util.findSplidCurrency
import java.util.Locale
import kotlin.math.abs

private fun sanitizeDecimal(raw: String, maxDec: Int = 2): String {
    val filtered = raw.filter { it.isDigit() || it == '.' }
    val parts = filtered.split('.')
    val intPart = parts.firstOrNull()?.take(8) ?: ""
    return if (parts.size > 1) {
        val decPart = parts.drop(1).joinToString("").take(maxDec)
        "$intPart.$decPart"
    } else {
        intPart
    }
}

private fun formatEditable(value: Double): String = when {
    value <= 0.0 -> ""
    value % 1.0 == 0.0 -> String.format(Locale.US, "%.0f", value)
    else -> String.format(Locale.US, "%.2f", value)
}

@Composable
fun SplidEntryDialog(
    group: SplidGroupEntity,
    members: List<SplidMemberEntity>,
    existingEntry: SplidEntryWithSplits? = null,
    initialTitle: String = "",
    initialAmount: Double? = null,
    linkedExpenseId: Long? = null,
    onDismiss: () -> Unit,
    onSave: (
        entry: SplidEntryEntity,
        payers: List<SplidEntryPayerEntity>,
        shares: List<SplidEntryShareEntity>
    ) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val e = existingEntry?.entry
    var entryType by remember {
        mutableStateOf(if (e != null) SplidEntryType.fromCode(e.entryType) else SplidEntryType.EXPENSE)
    }
    var title by remember { mutableStateOf(e?.title ?: initialTitle) }
    var amountText by remember {
        mutableStateOf(
            when {
                e != null -> formatEditable(e.amount)
                initialAmount != null && initialAmount > 0.0 -> formatEditable(initialAmount)
                else -> ""
            }
        )
    }
    var note by remember { mutableStateOf(e?.note ?: "") }
    var selectedCurrency by remember {
        mutableStateOf(findSplidCurrency(e?.currencyCode ?: group.currencyCode))
    }
    var exchangeRateText by remember {
        mutableStateOf(
            if (e != null && e.exchangeRate != 1.0) e.exchangeRate.toString()
            else estimateExchangeRate(e?.currencyCode ?: group.currencyCode, group.currencyCode).toString()
        )
    }

    val isForeignCurrency = !selectedCurrency.code.equals(group.currencyCode, ignoreCase = true)
    val rawAmount = amountText.toDoubleOrNull() ?: 0.0
    val exchangeRate = if (isForeignCurrency) (exchangeRateText.toDoubleOrNull() ?: 1.0) else 1.0
    val convertedTotal = SplidEngine.round2(rawAmount * exchangeRate)

    // Payers state
    val defaultSelfId = members.firstOrNull { it.isSelf }?.id ?: members.firstOrNull()?.id ?: 0L
    var singlePayerId by remember {
        mutableStateOf(
            existingEntry?.payers?.firstOrNull()?.memberId ?: defaultSelfId
        )
    }
    var isMultiPayer by remember {
        mutableStateOf((existingEntry?.payers?.size ?: 0) > 1)
    }
    val multiPayerTexts = remember {
        mutableStateMapOf<Long, String>().apply {
            existingEntry?.payers?.forEach { put(it.memberId, formatEditable(it.paidAmount)) }
        }
    }

    // Payment receiver (for PAYMENT type)
    var paymentToMemberId by remember {
        mutableStateOf(
            existingEntry?.shares?.firstOrNull()?.memberId
                ?: members.firstOrNull { it.id != singlePayerId }?.id
                ?: defaultSelfId
        )
    }

    // Split mode state (for EXPENSE & INCOME)
    var splitMode by remember {
        mutableStateOf(if (e != null) SplidSplitMode.fromCode(e.splitMode) else SplidSplitMode.EQUAL)
    }
    val equalIncluded = remember {
        mutableStateMapOf<Long, Boolean>().apply {
            val existingIds = existingEntry?.shares?.map { it.memberId }?.toSet()
            members.forEach { m ->
                put(m.id, if (existingIds != null && existingIds.isNotEmpty()) existingIds.contains(m.id) else true)
            }
        }
    }
    val amountShareTexts = remember {
        mutableStateMapOf<Long, String>().apply {
            existingEntry?.shares?.forEach { put(it.memberId, formatEditable(it.shareAmount)) }
        }
    }
    val weightValues = remember {
        mutableStateMapOf<Long, Int>().apply {
            members.forEach { m ->
                val w = existingEntry?.shares?.firstOrNull { it.memberId == m.id }?.weight
                put(m.id, w?.toInt()?.coerceAtLeast(0) ?: 1)
            }
        }
    }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val equalSelectedIds = members.filter { equalIncluded[it.id] == true }.map { it.id }
    val equalPreview = remember(convertedTotal, equalSelectedIds.toList()) {
        SplidEngine.computeEqualShares(convertedTotal, equalSelectedIds)
    }
    val weightPreview = remember(convertedTotal, weightValues.toMap()) {
        val map = members.associate { it.id to (weightValues[it.id] ?: 0).toDouble() }
        SplidEngine.computeSharesByWeight(convertedTotal, map)
    }
    val customAmountSum = SplidEngine.round2(members.sumOf { amountShareTexts[it.id]?.toDoubleOrNull() ?: 0.0 })
    val customAmountRem = SplidEngine.round2(convertedTotal - customAmountSum)
    val multiPayerSum = SplidEngine.round2(members.sumOf { multiPayerTexts[it.id]?.toDoubleOrNull() ?: 0.0 })
    val multiPayerRem = SplidEngine.round2(convertedTotal - multiPayerSum)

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
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .heightIn(max = 720.dp)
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
                    Text(
                        text = if (existingEntry != null) "Edit Entry" else "Add Entry",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Entry Type Tabs (Expense | Income | Payment)
                TabRow(
                    selectedTabIndex = entryType.ordinal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    SplidEntryType.entries.forEach { t ->
                        Tab(
                            selected = entryType == t,
                            onClick = {
                                entryType = t
                                errorMessage = null
                                if (t == SplidEntryType.PAYMENT && paymentToMemberId == singlePayerId) {
                                    paymentToMemberId = members.firstOrNull { it.id != singlePayerId }?.id ?: singlePayerId
                                }
                            },
                            text = { Text(t.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Scrollable Body (pure Column + verticalScroll)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (entryType != SplidEntryType.PAYMENT) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = {
                                title = it.take(80)
                                errorMessage = null
                            },
                            label = {
                                Text(if (entryType == SplidEntryType.INCOME) "Income / Refund Title" else "Title / What was it for?")
                            },
                            placeholder = {
                                Text(if (entryType == SplidEntryType.INCOME) "e.g. Hotel Refund" else "e.g. Dinner, Taxi, Groceries")
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("splid_entry_title_input")
                        )
                    }

                    // Amount + Currency Picker
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = {
                            amountText = sanitizeDecimal(it)
                            errorMessage = null
                        },
                        label = { Text("Amount (${selectedCurrency.symbol} ${selectedCurrency.code})") },
                        placeholder = { Text("0.00") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("splid_entry_amount_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SPLID_CURRENCIES.forEach { cur ->
                            val isSelected = cur.code == selectedCurrency.code
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .clickable {
                                        selectedCurrency = cur
                                        exchangeRateText = estimateExchangeRate(cur.code, group.currencyCode).toString()
                                    }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "${cur.symbol} ${cur.code}",
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    if (isForeignCurrency) {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = exchangeRateText,
                                    onValueChange = { exchangeRateText = sanitizeDecimal(it, maxDec = 4) },
                                    label = { Text("Rate: 1 ${selectedCurrency.code} = ? ${group.currencyCode}") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "Converted total: ${SplidEngine.formatMoney(group.currencySymbol, convertedTotal)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Payer(s) Section
                    if (entryType == SplidEntryType.PAYMENT) {
                        Text(
                            text = "Paid By (From)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        MemberChipRow(
                            members = members,
                            selectedId = singlePayerId,
                            onSelect = { id ->
                                singlePayerId = id
                                if (paymentToMemberId == id) {
                                    paymentToMemberId = members.firstOrNull { it.id != id }?.id ?: id
                                }
                            }
                        )
                        Text(
                            text = "Paid To",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        MemberChipRow(
                            members = members,
                            selectedId = paymentToMemberId,
                            onSelect = { id -> paymentToMemberId = id }
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (entryType == SplidEntryType.INCOME) "Received By" else "Paid By",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (members.size >= 2 && entryType == SplidEntryType.EXPENSE) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Multiple", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Switch(
                                        checked = isMultiPayer,
                                        onCheckedChange = { checked ->
                                            isMultiPayer = checked
                                            if (checked && multiPayerTexts.isEmpty() && convertedTotal > 0.0) {
                                                multiPayerTexts[singlePayerId] = formatEditable(convertedTotal)
                                            }
                                            errorMessage = null
                                        }
                                    )
                                }
                            }
                        }

                        if (!isMultiPayer) {
                            MemberChipRow(
                                members = members,
                                selectedId = singlePayerId,
                                onSelect = { singlePayerId = it }
                            )
                        } else {
                            if (convertedTotal > 0.0) {
                                val ok = abs(multiPayerRem) <= 0.05
                                Text(
                                    text = when {
                                        ok -> "Payers matched ✓"
                                        multiPayerRem > 0 -> "${SplidEngine.formatMoney(group.currencySymbol, multiPayerRem)} remaining"
                                        else -> "${SplidEngine.formatMoney(group.currencySymbol, abs(multiPayerRem))} over total"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (ok) Emerald500 else RoseExpense
                                )
                            }
                            members.forEach { m ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (m.isSelf) "${m.name} (You)" else m.name,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = multiPayerTexts[m.id] ?: "",
                                        onValueChange = {
                                            multiPayerTexts[m.id] = sanitizeDecimal(it)
                                            errorMessage = null
                                        },
                                        placeholder = { Text("0") },
                                        prefix = { Text(group.currencySymbol, fontSize = 12.sp) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.width(120.dp)
                                    )
                                }
                            }
                        }

                        // Split Between Section
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Split Between",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (splitMode == SplidSplitMode.AMOUNT && convertedTotal > 0.0) {
                                val ok = abs(customAmountRem) <= 0.05
                                Text(
                                    text = when {
                                        ok -> "Matched ✓"
                                        customAmountRem > 0 -> "${SplidEngine.formatMoney(group.currencySymbol, customAmountRem)} left"
                                        else -> "${SplidEngine.formatMoney(group.currencySymbol, abs(customAmountRem))} over"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (ok) Emerald500 else RoseExpense
                                )
                            }
                        }

                        TabRow(
                            selectedTabIndex = splitMode.ordinal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                        ) {
                            SplidSplitMode.entries.forEach { mode ->
                                Tab(
                                    selected = splitMode == mode,
                                    onClick = {
                                        if (mode == SplidSplitMode.AMOUNT && splitMode != SplidSplitMode.AMOUNT && convertedTotal > 0.0) {
                                            val even = SplidEngine.computeEqualShares(convertedTotal, members.map { it.id })
                                            even.forEach { (id, amt) -> amountShareTexts[id] = formatEditable(amt) }
                                        }
                                        splitMode = mode
                                        errorMessage = null
                                    },
                                    text = { Text(mode.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                                )
                            }
                        }

                        members.forEach { m ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    when (splitMode) {
                                        SplidSplitMode.EQUAL -> {
                                            val checked = equalIncluded[m.id] == true
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable { equalIncluded[m.id] = !checked }
                                            ) {
                                                Checkbox(
                                                    checked = checked,
                                                    onCheckedChange = { equalIncluded[m.id] = it }
                                                )
                                                Text(
                                                    text = if (m.isSelf) "${m.name} (You)" else m.name,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                            Text(
                                                text = if (checked) SplidEngine.formatMoney(group.currencySymbol, equalPreview[m.id] ?: 0.0) else "—",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (checked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        SplidSplitMode.AMOUNT -> {
                                            Text(
                                                text = if (m.isSelf) "${m.name} (You)" else m.name,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedTextField(
                                                value = amountShareTexts[m.id] ?: "",
                                                onValueChange = {
                                                    amountShareTexts[m.id] = sanitizeDecimal(it)
                                                    errorMessage = null
                                                },
                                                placeholder = { Text("0") },
                                                prefix = { Text(group.currencySymbol, fontSize = 12.sp) },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                singleLine = true,
                                                modifier = Modifier.width(120.dp)
                                            )
                                        }
                                        SplidSplitMode.SHARES -> {
                                            val w = weightValues[m.id] ?: 0
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (m.isSelf) "${m.name} (You)" else m.name,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    text = SplidEngine.formatMoney(group.currencySymbol, weightPreview[m.id] ?: 0.0),
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = { if (w > 0) weightValues[m.id] = w - 1 }
                                                ) {
                                                    Icon(Icons.Default.Remove, contentDescription = "Decrease share")
                                                }
                                                Text(
                                                    text = "${w}x",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    modifier = Modifier.padding(horizontal = 4.dp)
                                                )
                                                IconButton(
                                                    onClick = { if (w < 20) weightValues[m.id] = w + 1 }
                                                ) {
                                                    Icon(Icons.Default.Add, contentDescription = "Increase share")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(240) },
                        label = { Text("Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (existingEntry != null && onDelete != null) {
                        TextButton(
                            onClick = { onDelete(existingEntry.entry.id) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = RoseExpense, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete", color = RoseExpense)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            enabled = !isSaving,
                            onClick = {
                                if (isSaving) return@Button
                                if (rawAmount <= 0.0) {
                                    errorMessage = "Enter a valid amount greater than 0"
                                    return@Button
                                }
                                if (isForeignCurrency && exchangeRate <= 0.0) {
                                    errorMessage = "Enter a valid exchange rate"
                                    return@Button
                                }

                                val payers: List<SplidEntryPayerEntity>
                                val shares: List<SplidEntryShareEntity>
                                val paidSummary: String
                                val finalTitle: String

                                if (entryType == SplidEntryType.PAYMENT) {
                                    if (singlePayerId == paymentToMemberId) {
                                        errorMessage = "Choose two different members for a payment"
                                        return@Button
                                    }
                                    val fromName = members.firstOrNull { it.id == singlePayerId }?.name ?: "Member"
                                    val toName = members.firstOrNull { it.id == paymentToMemberId }?.name ?: "Member"
                                    finalTitle = "$fromName paid $toName"
                                    paidSummary = "$fromName → $toName"
                                    payers = listOf(
                                        SplidEntryPayerEntity(entryId = 0, memberId = singlePayerId, paidAmount = convertedTotal)
                                    )
                                    shares = listOf(
                                        SplidEntryShareEntity(entryId = 0, memberId = paymentToMemberId, weight = 1.0, shareAmount = convertedTotal)
                                    )
                                } else {
                                    finalTitle = title.trim()
                                    if (finalTitle.isBlank()) {
                                        errorMessage = "Enter a title for this entry"
                                        return@Button
                                    }

                                    if (isMultiPayer && entryType == SplidEntryType.EXPENSE) {
                                        if (abs(multiPayerRem) > 0.05) {
                                            errorMessage = "Payer amounts must add up to ${SplidEngine.formatMoney(group.currencySymbol, convertedTotal)}"
                                            return@Button
                                        }
                                        payers = members.mapNotNull { m ->
                                            val paid = SplidEngine.round2(multiPayerTexts[m.id]?.toDoubleOrNull() ?: 0.0)
                                            if (paid > 0.0) SplidEntryPayerEntity(entryId = 0, memberId = m.id, paidAmount = paid) else null
                                        }
                                        paidSummary = "${payers.size} payers"
                                    } else {
                                        val pName = members.firstOrNull { it.id == singlePayerId }?.name ?: "Member"
                                        payers = listOf(
                                            SplidEntryPayerEntity(entryId = 0, memberId = singlePayerId, paidAmount = convertedTotal)
                                        )
                                        paidSummary = if (entryType == SplidEntryType.INCOME) "Received by $pName" else "$pName paid"
                                    }

                                    when (splitMode) {
                                        SplidSplitMode.EQUAL -> {
                                            if (equalSelectedIds.isEmpty()) {
                                                errorMessage = "Select at least 1 person to split with"
                                                return@Button
                                            }
                                            shares = equalPreview.map { (id, amt) ->
                                                SplidEntryShareEntity(entryId = 0, memberId = id, weight = 1.0, shareAmount = amt)
                                            }
                                        }
                                        SplidSplitMode.AMOUNT -> {
                                            if (abs(customAmountRem) > 0.05) {
                                                errorMessage = "Custom amounts must equal ${SplidEngine.formatMoney(group.currencySymbol, convertedTotal)}"
                                                return@Button
                                            }
                                            shares = members.mapNotNull { m ->
                                                val amt = SplidEngine.round2(amountShareTexts[m.id]?.toDoubleOrNull() ?: 0.0)
                                                if (amt > 0.0) SplidEntryShareEntity(entryId = 0, memberId = m.id, weight = 1.0, shareAmount = amt) else null
                                            }
                                        }
                                        SplidSplitMode.SHARES -> {
                                            if (members.sumOf { weightValues[it.id] ?: 0 } <= 0) {
                                                errorMessage = "Assign at least 1 share to a member"
                                                return@Button
                                            }
                                            shares = members.mapNotNull { m ->
                                                val w = (weightValues[m.id] ?: 0).toDouble()
                                                val amt = weightPreview[m.id] ?: 0.0
                                                if (w > 0.0 && amt > 0.0) {
                                                    SplidEntryShareEntity(entryId = 0, memberId = m.id, weight = w, shareAmount = amt)
                                                } else null
                                            }
                                        }
                                    }
                                }

                                isSaving = true
                                val entry = SplidEntryEntity(
                                    id = e?.id ?: 0L,
                                    groupId = group.id,
                                    title = finalTitle,
                                    entryType = entryType.code,
                                    amount = SplidEngine.round2(rawAmount),
                                    currencyCode = selectedCurrency.code,
                                    exchangeRate = if (isForeignCurrency) exchangeRate else 1.0,
                                    splitMode = if (entryType == SplidEntryType.PAYMENT) SplidSplitMode.AMOUNT.code else splitMode.code,
                                    paidBySummary = paidSummary,
                                    note = note.trim(),
                                    createdAt = e?.createdAt ?: System.currentTimeMillis(),
                                    linkedExpenseId = e?.linkedExpenseId ?: linkedExpenseId
                                )
                                onSave(entry, payers, shares)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("splid_save_entry_button")
                        ) {
                            Text(if (existingEntry != null) "Update" else "Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberChipRow(
    members: List<SplidMemberEntity>,
    selectedId: Long,
    onSelect: (Long) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        members.forEach { member ->
            val isSelected = member.id == selectedId
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = if (!isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)) else null,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clickable { onSelect(member.id) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = member.name.take(1).uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (member.isSelf) "${member.name} (You)" else member.name,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
