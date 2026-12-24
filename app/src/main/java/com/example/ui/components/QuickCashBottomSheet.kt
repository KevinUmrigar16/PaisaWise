package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Money
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.model.DefaultCategories
import com.example.model.PaymentMethod
import com.example.ui.theme.AmberCash

data class QuickCashPreset(
    val title: String,
    val categoryName: String,
    val defaultAmount: Double? = null
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickCashBottomSheet(
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSaveCashExpense: (title: String, amount: Double, category: String, note: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var amountText by remember { mutableStateOf("") }
    var titleText by remember { mutableStateOf("Chai & Snacks") }
    var selectedCategory by remember { mutableStateOf(DefaultCategories.FOOD.name) }
    var noteText by remember { mutableStateOf("") }
    var showCalculator by remember { mutableStateOf(false) }
    // FIX: Prevent rapid double-tap on Record Cash Spend from logging duplicate cash entries
    var isSaving by remember { mutableStateOf(false) }

    val quickPresets = listOf(
        QuickCashPreset("Chai / Coffee", DefaultCategories.FOOD.name, 20.0),
        QuickCashPreset("Auto / Taxi", DefaultCategories.TRANSPORT.name, 80.0),
        QuickCashPreset("Street Food", DefaultCategories.FOOD.name, 100.0),
        QuickCashPreset("Veggies & Fruits", DefaultCategories.GROCERIES.name, 150.0),
        QuickCashPreset("Tips / Helper", DefaultCategories.OTHER.name, 50.0),
        QuickCashPreset("Medicine", DefaultCategories.HEALTH.name, 120.0)
    )

    val quickAmounts = listOf(20.0, 50.0, 100.0, 200.0, 500.0)

    if (showCalculator) {
        BuiltInCalculatorDialog(
            currencySymbol = currencySymbol,
            initialValue = amountText.toDoubleOrNull() ?: 0.0,
            onDismiss = { showCalculator = false },
            onApplyAmount = { calcAmount ->
                val safeCalc = calcAmount.coerceIn(0.0, 99_999_999.99)
                amountText = if (safeCalc % 1.0 == 0.0) safeCalc.toLong().toString() else String.format(java.util.Locale.US, "%.2f", safeCalc)
                showCalculator = false
            }
        )
    } else {
        ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(AmberCash.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Money,
                            contentDescription = null,
                            tint = AmberCash,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Log Cash Expense",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Quick 5-second entry for cash spent today",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Amount Field
            OutlinedTextField(
                value = amountText,
                // FIX: Sanitize cash amount input (single decimal point, max 2 decimal places, max 8 integer digits)
                onValueChange = { amountText = sanitizeExpenseAmountInput(it) },
                label = { Text("Amount Spent ($currencySymbol)") },
                placeholder = { Text("0.00") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                prefix = {
                    Text(
                        text = "$currencySymbol ",
                        fontWeight = FontWeight.Bold,
                        color = AmberCash
                    )
                },
                trailingIcon = {
                    IconButton(onClick = { showCalculator = true }) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = "Open Calculator",
                            tint = AmberCash
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cash_amount_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AmberCash,
                    focusedLabelColor = AmberCash
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Amount Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickAmounts.forEach { amt ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (amountText == amt.toInt().toString()) AmberCash.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (amountText == amt.toInt().toString()) AmberCash else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                amountText = amt.toInt().toString()
                            }
                    ) {
                        Text(
                            text = "+$currencySymbol${amt.toInt()}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .padding(vertical = 8.dp)
                                .align(Alignment.CenterVertically),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "What was it for?",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Quick Presets
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPresets.forEach { preset ->
                    val isSelected = titleText == preset.title
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) AmberCash.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) AmberCash else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier
                            .clickable {
                                titleText = preset.title
                                selectedCategory = preset.categoryName
                                if (amountText.isBlank() && preset.defaultAmount != null) {
                                    amountText = preset.defaultAmount.toInt().toString()
                                }
                            }
                            .testTag("preset_${preset.title}")
                    ) {
                        Text(
                            text = preset.title,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) AmberCash else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Custom note
            OutlinedTextField(
                value = noteText,
                // FIX: Cap note length at 500 characters
                onValueChange = { noteText = it.take(500) },
                label = { Text("Note (Optional)") },
                placeholder = { Text("e.g., Near metro station") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Save Cash Expense Button
            val parsedAmt = amountText.toDoubleOrNull()
            // FIX: Require valid positive amount <= 99,999,999.99 and guard against double-tap
            val isValid = !isSaving && parsedAmt != null && parsedAmt > 0.0 && parsedAmt <= 99_999_999.99

            Button(
                onClick = {
                    if (isSaving) return@Button
                    val amount = amountText.toDoubleOrNull() ?: return@Button
                    if (amount <= 0.0 || amount > 99_999_999.99) return@Button
                    isSaving = true
                    val roundedAmount = kotlin.math.round(amount * 100.0) / 100.0
                    onSaveCashExpense(
                        titleText.trim().take(100).ifBlank { "Cash Expense" },
                        roundedAmount,
                        selectedCategory,
                        noteText.trim()
                    )
                    onDismiss()
                },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(containerColor = AmberCash),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_cash_expense_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.surface
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Record Cash Spend",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.surface
                )
            }
        }
    }
    }
}
