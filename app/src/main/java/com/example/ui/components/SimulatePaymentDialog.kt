package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Message
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.model.PaymentMethod
import com.example.ui.theme.Emerald500
import com.example.ui.theme.RoseExpense

private data class PresetScenario(
    val method: PaymentMethod,
    val title: String,
    val payee: String,
    val amount: Double,
    val isDebit: Boolean,
    val sampleSms: String
)

@Composable
fun SimulatePaymentDialog(
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSimulate: (method: PaymentMethod, amount: Double, merchant: String, isDebit: Boolean, customSms: String?) -> Unit
) {
    val paymentApps = listOf(
        PaymentMethod.BANK_UPI,
        PaymentMethod.GPAY,
        PaymentMethod.PHONEPE,
        PaymentMethod.PAYTM,
        PaymentMethod.CRED
    )

    var isDebit by remember { mutableStateOf(true) }
    var selectedApp by remember { mutableStateOf(PaymentMethod.BANK_UPI) }
    var amountText by remember { mutableStateOf("450.00") }
    var merchantText by remember { mutableStateOf("Swiggy") }
    var activeSampleSms by remember { mutableStateOf<String?>(null) }

    val debitPresets = listOf(
        PresetScenario(
            PaymentMethod.BANK_UPI,
            "HDFC Bank SMS (Swiggy UPI)",
            "Swiggy",
            450.0,
            true,
            "INR 450.00 debited from A/c XX1234 on 24-Sep-26 towards UPI/426819283719/Swiggy. Bal: INR 12,000"
        ),
        PresetScenario(
            PaymentMethod.BANK_UPI,
            "SBI Bank SMS (Zomato)",
            "Zomato",
            250.0,
            true,
            "Dear SBI User, your A/c ending 1234 debited by Rs 250.00 on 25Sep26 transfer to ZOMATO Ref No 526819283719."
        ),
        PresetScenario(
            PaymentMethod.BANK_UPI,
            "ICICI SMS (Blinkit UPI)",
            "Blinkit",
            180.0,
            true,
            "Acct XX123 debited with INR 180.00 on 25-Sep-26. Info: UPI-BLINKIT-blinkit@icici-UPI. Total Avail.bal INR 25,400.00"
        ),
        PresetScenario(
            PaymentMethod.BANK_UPI,
            "Axis Card (Reliance Digital)",
            "Reliance Digital",
            1200.0,
            true,
            "Txn of INR 1,200.00 done on Axis Bank Card XX1234 at RELIANCE DIGITAL on 25-09-26."
        ),
        PresetScenario(
            PaymentMethod.GPAY,
            "Google Pay (Chai Point)",
            "Chai Point",
            350.0,
            true,
            "Paid ₹350 to Chai Point using HDFC Bank"
        ),
        PresetScenario(
            PaymentMethod.BANK_UPI,
            "ATM Cash Withdrawal (Syncs Wallet)",
            "ATM Cash Withdrawal",
            2000.0,
            true,
            "INR 2,000.00 debited from A/c XX1234 on 26-Sep-26 at ATM W/D KORAMANGALA. Bal: INR 14,000"
        ),
        PresetScenario(
            PaymentMethod.BANK_UPI,
            "Netflix Subscription Renewal",
            "Netflix",
            649.0,
            true,
            "INR 649.00 debited from A/c XX1234 on 26-Sep-26 towards Netflix Entertainment auto-debit."
        )
    )

    val creditPresets = listOf(
        PresetScenario(
            PaymentMethod.BANK_UPI,
            "Salary Credit SMS",
            "Employer Inc.",
            65000.0,
            false,
            "HDFC Bank: INR 65,000.00 credited to A/c **1234 on 24-Sep-26 by Salary/Employer Inc. Bal: INR 77,000"
        ),
        PresetScenario(
            PaymentMethod.BANK_UPI,
            "SBI Inward Credit",
            "Rahul",
            2500.0,
            false,
            "Dear Customer, A/c *1234 credited by Rs 2,500.00 on 24-09-26 by transfer from Rahul. Avail Bal: Rs 17,900"
        ),
        PresetScenario(
            PaymentMethod.GPAY,
            "Refund / Cashback Received",
            "Swiggy Refund",
            450.0,
            false,
            "Google Pay: Received ₹450 refund from Swiggy"
        )
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isDebit) RoseExpense.copy(alpha = 0.2f) else Emerald500.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isDebit) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                            contentDescription = null,
                            tint = if (isDebit) RoseExpense else Emerald500,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Simulate Bank / UPI Alert",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(androidx.compose.foundation.rememberScrollState())
            ) {
                Text(
                    text = "Test automatic reading of Bank SMS & alerts for both debits and credits:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Debit vs Credit Selector Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        onClick = {
                            isDebit = true
                            amountText = "450.00"
                            merchantText = "Starbucks Coffee"
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDebit) RoseExpense else Color.Transparent,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = null,
                                tint = if (isDebit) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "DEBIT (Spent)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (isDebit) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            isDebit = false
                            amountText = "2500.00"
                            merchantText = "Salary / Employer"
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (!isDebit) Emerald500 else Color.Transparent,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = null,
                                tint = if (!isDebit) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "CREDIT (Income)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (!isDebit) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Quick Presets:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val presetsToDisplay = if (isDebit) debitPresets else creditPresets
                    presetsToDisplay.forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedApp = preset.method
                                    merchantText = preset.payee
                                    amountText = preset.amount.toInt().toString()
                                    isDebit = preset.isDebit
                                    activeSampleSms = preset.sampleSms
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (preset.method == PaymentMethod.BANK_UPI) Icons.Default.Message else preset.method.icon,
                                        contentDescription = null,
                                        tint = if (preset.isDebit) RoseExpense else Emerald500,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = preset.title,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "${if (preset.isDebit) "-" else "+"}$currencySymbol${preset.amount.toInt()}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (preset.isDebit) RoseExpense else Emerald500
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Source:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    paymentApps.forEach { app ->
                        val isSelected = selectedApp == app
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) app.brandColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) app.brandColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedApp = app }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = if (app == PaymentMethod.BANK_UPI) Icons.Default.Message else app.icon,
                                    contentDescription = app.displayName,
                                    tint = app.brandColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (app == PaymentMethod.BANK_UPI) "Bank SMS" else app.displayName.split(" ").first(),
                                    fontSize = 9.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Amount ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("simulate_amount_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = merchantText,
                    onValueChange = { merchantText = it },
                    label = { Text(if (isDebit) "Merchant / Payee" else "Sender / Source") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("simulate_merchant_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: 100.0
                    val merchant = merchantText.ifBlank { if (isDebit) "Merchant Store" else "Bank Deposit" }
                    val customSms = activeSampleSms ?: if (isDebit) {
                        "INR $amount debited from A/c XX1234 on 24-Sep-26 towards UPI/$merchant. Bal: INR 15,000"
                    } else {
                        "INR $amount credited to A/c XX1234 on 24-Sep-26 by transfer from $merchant. Bal: INR 45,000"
                    }
                    onSimulate(selectedApp, amount, merchant, isDebit, customSms)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDebit) MaterialTheme.colorScheme.primary else Emerald500
                ),
                modifier = Modifier.testTag("simulate_trigger_button")
            ) {
                Icon(Icons.Default.ElectricBolt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isDebit) "Trigger Debit Alert" else "Trigger Credit Alert",
                    fontWeight = FontWeight.Bold
                )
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
