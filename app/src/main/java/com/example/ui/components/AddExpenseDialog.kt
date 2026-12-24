package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ExpenseEntity
import com.example.model.DefaultCategories
import com.example.model.PaymentMethod
import com.example.ui.theme.AmberCash
import com.example.ui.theme.Emerald500
import com.example.util.AutoTagEngine

// FIX: Sanitize amount input to allow only a single decimal point, max 2 decimal places, and max 8 integer digits (<= 99,999,999.99)
fun sanitizeExpenseAmountInput(raw: String): String {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddExpenseDialog(
    currencySymbol: String,
    expenseToEdit: ExpenseEntity? = null,
    appRole: com.example.model.AppRole = com.example.model.AppRole.EMPLOYEE,
    linkableExpenses: List<ExpenseEntity> = emptyList(),
    linkedRecoveredByExpenseId: Map<Long, Double> = emptyMap(),
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        amount: Double,
        category: String,
        paymentMethod: PaymentMethod,
        isCash: Boolean,
        note: String,
        tags: String
    ) -> Unit,
    onSaveWithRole: ((
        title: String,
        amount: Double,
        category: String,
        paymentMethod: PaymentMethod,
        isCash: Boolean,
        note: String,
        tags: String,
        isReimbursement: Boolean,
        linkedExpenseId: Long?,
        creditScope: String,
        typeOverride: String?
    ) -> Unit)? = null
) {
    val capabilities = appRole.capabilities
    var title by remember { mutableStateOf(expenseToEdit?.title ?: "") }
    var amountText by remember { mutableStateOf(expenseToEdit?.amount?.toString() ?: "") }
    var selectedCategory by remember { mutableStateOf(expenseToEdit?.category ?: DefaultCategories.FOOD.name) }
    var hasUserManuallySelectedCategory by remember { mutableStateOf(expenseToEdit != null) }
    var isCash by remember { mutableStateOf(expenseToEdit?.isCash ?: false) }
    var tags by remember { mutableStateOf(expenseToEdit?.tags ?: "") }
    var isFriendPayback by remember {
        mutableStateOf(
            expenseToEdit?.isReimbursement == true ||
                expenseToEdit?.linkedExpenseId != null ||
                (expenseToEdit?.type.equals("INCOME", ignoreCase = true) && appRole == com.example.model.AppRole.STUDENT)
        )
    }
    var selectedLinkedExpenseId by remember { mutableStateOf(expenseToEdit?.linkedExpenseId) }
    var selectedMethod by remember {
        mutableStateOf(
            if (expenseToEdit != null) PaymentMethod.fromCode(expenseToEdit.paymentMethod)
            else PaymentMethod.GPAY
        )
    }
    var note by remember { mutableStateOf(expenseToEdit?.note ?: "") }
    var showCalculator by remember { mutableStateOf(false) }
    // FIX: Guard against rapid double-tap on Save creating duplicate expense entries
    var isSaving by remember { mutableStateOf(false) }

    val isIncomeEntry = selectedCategory.equals(DefaultCategories.INCOME.name, ignoreCase = true) ||
        isFriendPayback ||
        expenseToEdit?.type.equals("INCOME", ignoreCase = true)

    if (showCalculator) {
        BuiltInCalculatorDialog(
            currencySymbol = currencySymbol,
            initialValue = amountText.toDoubleOrNull() ?: 0.0,
            appRole = appRole,
            onDismiss = { showCalculator = false },
            onApplyAmount = { calcAmount ->
                // FIX: Clamp calculator output to valid positive range and 2 decimal places
                val safeCalc = calcAmount.coerceIn(0.0, 99_999_999.99)
                amountText = if (safeCalc % 1.0 == 0.0) safeCalc.toLong().toString() else String.format(java.util.Locale.US, "%.2f", safeCalc)
                showCalculator = false
            }
        )
    } else {
        AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (expenseToEdit == null) "Add Expense" else "Edit Expense",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                }
            }
        },
        text = {
            val parsedAmount = amountText.toDoubleOrNull()
            val isAmountInvalid = amountText.isNotEmpty() && (parsedAmount == null || parsedAmount <= 0.0 || parsedAmount > 99_999_999.99)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = amountText,
                    // FIX: Enforce single decimal point, max 2 decimals, and realistic upper bound
                    onValueChange = { amountText = sanitizeExpenseAmountInput(it) },
                    label = { Text("Amount ($currencySymbol)") },
                    placeholder = { Text("0.00") },
                    isError = isAmountInvalid,
                    supportingText = if (isAmountInvalid) {
                        { Text("Enter a valid amount between 0.01 and 9,99,99,999.99") }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    prefix = { Text("$currencySymbol ", fontWeight = FontWeight.Bold) },
                    trailingIcon = {
                        IconButton(onClick = { showCalculator = true }) {
                            Icon(
                                imageVector = Icons.Default.Calculate,
                                contentDescription = "Open Calculator",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_expense_amount_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { newTitle ->
                        // FIX: Cap title length at 100 characters to prevent UI overflow and DB bloat
                        val sanitizedTitle = newTitle.take(100)
                        title = sanitizedTitle
                        if (expenseToEdit == null && !hasUserManuallySelectedCategory) {
                            val eval = AutoTagEngine.evaluate(sanitizedTitle, note, AutoTagEngine.PRESET_DEFAULT_RULES)
                            if (!eval.suggestedCategory.isNullOrBlank()) {
                                selectedCategory = eval.suggestedCategory
                            }
                            if (tags.isBlank() && eval.tags.isNotEmpty()) {
                                tags = eval.tags.joinToString(", ")
                            }
                        }
                    },
                    label = { Text("Title / Payee") },
                    placeholder = { Text("e.g. Starbucks, Grocery Store") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_expense_title_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Cash Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Cash Transaction",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isCash) "Paid with physical cash" else "Paid digitally via app/bank",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isCash,
                        onCheckedChange = { checked ->
                            isCash = checked
                            if (checked) selectedMethod = PaymentMethod.CASH
                        }
                    )
                }

                if (!isCash) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Payment Method:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaymentMethod.entries.filter { !it.isCash }.forEach { method ->
                            val isSelected = selectedMethod == method
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) method.brandColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) method.brandColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                ),
                                modifier = Modifier.clickable { selectedMethod = method }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = method.icon,
                                        contentDescription = null,
                                        tint = method.brandColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = method.displayName,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Category:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DefaultCategories.list.forEach { cat ->
                        val isSelected = selectedCategory == cat.name
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) cat.color.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) cat.color else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier.clickable {
                                selectedCategory = cat.name
                                hasUserManuallySelectedCategory = true
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = cat.icon,
                                    contentDescription = null,
                                    tint = cat.color,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = cat.name,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Role-Specific Payback / Credit Behavior Section
                if (capabilities.canLinkPaybackExpense) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isFriendPayback) Emerald500.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isFriendPayback) Emerald500 else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                isFriendPayback = !isFriendPayback
                                if (isFriendPayback) {
                                    selectedCategory = DefaultCategories.INCOME.name
                                } else {
                                    selectedLinkedExpenseId = null
                                }
                            }
                            .testTag("toggle_friend_payback")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Friend Payback / Split Return",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isFriendPayback) Emerald500 else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Offsets your spend & adds back into available budget",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                androidx.compose.material3.Switch(
                                    checked = isFriendPayback,
                                    onCheckedChange = { checked ->
                                        isFriendPayback = checked
                                        if (checked) {
                                            selectedCategory = DefaultCategories.INCOME.name
                                        } else {
                                            selectedLinkedExpenseId = null
                                        }
                                    }
                                )
                            }

                            if (isFriendPayback && linkableExpenses.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Link to group expense (optional)",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    linkableExpenses
                                        .filter { it.id != expenseToEdit?.id }
                                        .take(6)
                                        .forEach { target ->
                                            val remaining = com.example.util.RoleBudgetEngine.remainingUnrecoveredAmount(
                                                target,
                                                linkedRecoveredByExpenseId
                                            )
                                            val picked = selectedLinkedExpenseId == target.id
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (picked) Emerald500.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                                                border = androidx.compose.foundation.BorderStroke(
                                                    1.dp,
                                                    if (picked) Emerald500 else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                                ),
                                                modifier = Modifier
                                                    .clickable {
                                                        selectedLinkedExpenseId = if (picked) null else target.id
                                                    }
                                                    .testTag("link_expense_${target.id}")
                                            ) {
                                                Text(
                                                    text = "${target.title.take(14)} • $currencySymbol${remaining.toInt()} left",
                                                    fontSize = 10.sp,
                                                    fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (picked) Emerald500 else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                }
                            }
                        }
                    }
                } else if (isIncomeEntry) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (appRole == com.example.model.AppRole.EMPLOYEE) {
                                "This credit will be queued for next month so your active salary budget stays locked."
                            } else {
                                "This payment counts immediately toward your live Net Cashflow."
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Tags Quick Selector (Role-Gated: Student has zero tax/work/invoice tags)
                Text(
                    text = "Tags / Purpose",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))

                val presetTags = capabilities.presetTags
                val activeTagsList = tags.split(",").map { it.trim() }.filter { it.isNotBlank() }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    presetTags.forEach { tag ->
                        val isSelected = activeTagsList.any { it.equals(tag, ignoreCase = true) }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.clickable {
                                tags = if (isSelected) {
                                    activeTagsList.filter { !it.equals(tag, ignoreCase = true) }.joinToString(", ")
                                } else {
                                    (activeTagsList + tag).joinToString(", ")
                                }
                            }
                        ) {
                            Text(
                                text = "#$tag",
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = tags,
                    // FIX: Limit custom tags input to 200 characters
                    onValueChange = { tags = it.take(200) },
                    label = { Text("Custom Tags (comma-separated)") },
                    placeholder = { Text(capabilities.customTagsPlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = note,
                    // FIX: Limit note length to 500 characters to handle very long notes safely
                    onValueChange = { note = it.take(500) },
                    label = { Text("Note (Optional, max 500 chars)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val parsedAmt = amountText.toDoubleOrNull()
            // FIX: Validate amount is strictly > 0, <= 99,999,999.99, and not currently saving
            val isValid = !isSaving && parsedAmt != null && parsedAmt > 0.0 && parsedAmt <= 99_999_999.99
            Button(
                onClick = {
                    if (isSaving) return@Button
                    val amount = amountText.toDoubleOrNull() ?: return@Button
                    if (amount <= 0.0 || amount > 99_999_999.99) return@Button
                    isSaving = true
                    val roundedAmount = kotlin.math.round(amount * 100.0) / 100.0
                    val finalMethod = if (isCash) PaymentMethod.CASH else selectedMethod
                    val resolvedTitle = title.trim().ifBlank {
                        when {
                            isFriendPayback -> "Friend Payback"
                            isCash -> "Cash Expense"
                            else -> "${finalMethod.displayName} Expense"
                        }
                    }
                    val finalTags = if (isFriendPayback && !tags.contains("Payback", ignoreCase = true)) {
                        listOf(tags.trim(), "Payback").filter { it.isNotBlank() }.joinToString(", ")
                    } else {
                        tags.trim()
                    }
                    if (onSaveWithRole != null) {
                        val scope = when {
                            isFriendPayback || selectedLinkedExpenseId != null -> com.example.model.CreditScope.PAYBACK_OFFSET
                            isIncomeEntry -> capabilities.defaultCreditScope
                            else -> com.example.model.CreditScope.LIVE_CASHFLOW
                        }
                        onSaveWithRole(
                            resolvedTitle,
                            roundedAmount,
                            if (isFriendPayback) DefaultCategories.INCOME.name else selectedCategory,
                            finalMethod,
                            isCash,
                            note.trim(),
                            finalTags,
                            isFriendPayback || selectedLinkedExpenseId != null,
                            if (isFriendPayback) selectedLinkedExpenseId else null,
                            scope,
                            if (isIncomeEntry) "INCOME" else "EXPENSE"
                        )
                    } else {
                        onSave(
                            resolvedTitle,
                            roundedAmount,
                            selectedCategory,
                            finalMethod,
                            isCash,
                            note.trim(),
                            finalTags
                        )
                    }
                    onDismiss()
                },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCash) AmberCash else MaterialTheme.colorScheme.primary,
                    contentColor = if (isCash) Color(0xFF2B1400) else MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("save_expense_button")
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors()
            ) {
                Text("Cancel")
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp)
    )
    }
}
