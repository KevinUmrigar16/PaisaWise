package com.example.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SubscriptionEntity
import com.example.ui.theme.PurpleCard
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditSubscriptionDialog(
    subscriptionToEdit: SubscriptionEntity? = null,
    currencySymbol: String,
    onSave: (
        title: String,
        amount: Double,
        category: String,
        billingCycle: String,
        nextDueDate: Long,
        reminderDaysBefore: Int,
        paymentMethod: String,
        note: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(subscriptionToEdit?.merchantTitle ?: "") }
    var amountText by remember { mutableStateOf(subscriptionToEdit?.let { if (it.amount > 0) it.amount.toInt().toString() else "" } ?: "") }
    var category by remember { mutableStateOf(subscriptionToEdit?.category ?: "Bills & Utilities") }
    var billingCycle by remember { mutableStateOf(subscriptionToEdit?.billingCycle ?: "MONTHLY") }
    var paymentMethod by remember { mutableStateOf(subscriptionToEdit?.paymentMethod ?: "BANK_UPI") }
    var reminderDaysBefore by remember { mutableStateOf(subscriptionToEdit?.reminderDaysBefore ?: 3) }
    var note by remember { mutableStateOf(subscriptionToEdit?.note ?: "") }
    var dueDayOfMonth by remember {
        val cal = Calendar.getInstance()
        subscriptionToEdit?.let { cal.timeInMillis = it.nextDueDate }
        mutableStateOf(cal.get(Calendar.DAY_OF_MONTH).toString())
    }

    var isTitleError by remember { mutableStateOf(false) }
    var isAmountError by remember { mutableStateOf(false) }

    val popularPresets = listOf(
        "Netflix" to "Entertainment",
        "Spotify" to "Entertainment",
        "Amazon Prime" to "Entertainment",
        "Gym / Fitness" to "Fitness",
        "Home Broadband" to "Bills & Utilities",
        "Mobile Postpaid" to "Bills & Utilities",
        "Home Rent" to "Housing",
        "Car EMI" to "EMIs & Loans"
    )

    val billingCycles = listOf("MONTHLY", "YEARLY", "QUARTERLY", "WEEKLY")
    val categories = listOf(
        "Bills & Utilities",
        "Entertainment",
        "Housing",
        "Fitness",
        "EMIs & Loans",
        "Work & Software",
        "Insurance",
        "Other"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("add_edit_subscription_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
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
                        text = if (subscriptionToEdit == null) "New Subscription / EMI" else "Edit Subscription",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Recurring Payment Tracker",
                        style = MaterialTheme.typography.bodySmall,
                        color = PurpleCard,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Preset quick chips if creating new
                if (subscriptionToEdit == null) {
                    Text(
                        text = "Quick Presets",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        popularPresets.forEach { (presetName, presetCat) ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                modifier = Modifier.clickable {
                                    title = presetName
                                    category = presetCat
                                }
                            ) {
                                Text(
                                    text = presetName,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Title Field
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        isTitleError = false
                    },
                    label = { Text("Service or Merchant Name *") },
                    singleLine = true,
                    isError = isTitleError,
                    supportingText = if (isTitleError) {
                        { Text("Merchant name is required", color = MaterialTheme.colorScheme.error) }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sub_name_input")
                )

                // Amount Field
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it.filter { char -> char.isDigit() || char == '.' }
                        isAmountError = false
                    },
                    label = { Text("Amount ($currencySymbol) *") },
                    leadingIcon = {
                        Text(
                            text = currencySymbol,
                            fontWeight = FontWeight.ExtraBold,
                            color = PurpleCard,
                            fontSize = 18.sp
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = isAmountError,
                    supportingText = if (isAmountError) {
                        { Text("Valid amount is required", color = MaterialTheme.colorScheme.error) }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sub_amount_input")
                )

                // Billing Cycle Chips
                Text(
                    text = "Billing Frequency",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    billingCycles.forEach { cycle ->
                        val isSelected = billingCycle == cycle
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) PurpleCard else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { billingCycle = cycle }
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cycle.lowercase().replaceFirstChar { it.uppercase() },
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Due Day of Month
                OutlinedTextField(
                    value = dueDayOfMonth,
                    onValueChange = {
                        val num = it.filter { c -> c.isDigit() }
                        if (num.isEmpty() || (num.toIntOrNull() ?: 0) in 1..31) {
                            dueDayOfMonth = num
                        }
                    },
                    label = { Text("Billing Day of Month (1 - 31)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Category Selection
                var catExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = it }
                ) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = catExpanded,
                        onDismissRequest = { catExpanded = false }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    category = cat
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }

                // Notes Field
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Notes (e.g. Account ID, shared with)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amountVal = amountText.toDoubleOrNull()
                    if (title.isBlank()) {
                        isTitleError = true
                        return@Button
                    }
                    if (amountVal == null || amountVal <= 0) {
                        isAmountError = true
                        return@Button
                    }

                    val cal = Calendar.getInstance()
                    val targetDay = dueDayOfMonth.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
                    cal.set(Calendar.DAY_OF_MONTH, targetDay.coerceIn(1, 28))
                    if (cal.timeInMillis < System.currentTimeMillis()) {
                        cal.add(Calendar.MONTH, 1)
                    }

                    onSave(
                        title.trim(),
                        amountVal,
                        category,
                        billingCycle,
                        cal.timeInMillis,
                        reminderDaysBefore,
                        paymentMethod,
                        note.trim()
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PurpleCard),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("save_subscription_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (subscriptionToEdit == null) "Create Subscription" else "Save Changes",
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("cancel_subscription_btn")
            ) {
                Text(
                    text = "Cancel",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}
