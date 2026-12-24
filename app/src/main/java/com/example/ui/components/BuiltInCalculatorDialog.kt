package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Money
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AmberCash
import com.example.ui.theme.Emerald500
import com.example.ui.theme.RoseExpense
import java.util.Locale

/**
 * Built-in Financial & Expense Calculator.
 * Enables users to split bills, sum multiple receipts, apply taxes,
 * and directly export or log calculated sums as new expenses or cash logs.
 */
@Composable
fun BuiltInCalculatorDialog(
    currencySymbol: String,
    initialValue: Double = 0.0,
    appRole: com.example.model.AppRole = com.example.model.AppRole.EMPLOYEE,
    onDismiss: () -> Unit,
    onApplyAmount: ((Double) -> Unit)? = null,
    onLogAsExpense: ((Double) -> Unit)? = null,
    onLogAsCash: ((Double) -> Unit)? = null
) {
    val context = LocalContext.current

    var rawExpression by remember {
        mutableStateOf(if (initialValue > 0.0) formatAmount(initialValue) else "")
    }
    var hasEvaluated by remember { mutableStateOf(false) }

    // Live evaluated result as the user types
    val liveResult by remember {
        derivedStateOf {
            if (rawExpression.isBlank()) null
            else CalculatorEvaluator.evaluate(rawExpression)
        }
    }

    val currentLiveResult = liveResult
    val displayResult = when {
        hasEvaluated -> rawExpression
        currentLiveResult != null -> formatAmount(currentLiveResult)
        rawExpression.isNotBlank() -> rawExpression.trim()
        else -> "0"
    }

    fun onNumber(num: String) {
        if (hasEvaluated) {
            rawExpression = num
            hasEvaluated = false
        } else {
            if (rawExpression == "0") {
                rawExpression = num
            } else {
                rawExpression += num
            }
        }
    }

    fun onDoubleZero() {
        if (hasEvaluated) {
            rawExpression = "0"
            hasEvaluated = false
        } else {
            val parts = rawExpression.split(" ", "+", "-", "×", "÷")
            val lastPart = parts.lastOrNull() ?: ""
            if (lastPart.isNotEmpty() && lastPart != "0") {
                rawExpression += "00"
            }
        }
    }

    fun onDecimal() {
        if (hasEvaluated) {
            rawExpression = "0."
            hasEvaluated = false
        } else {
            val parts = rawExpression.split(" ", "+", "-", "×", "÷")
            val lastPart = parts.lastOrNull() ?: ""
            if (!lastPart.contains('.')) {
                if (rawExpression.isEmpty() || rawExpression.endsWith(" ")) {
                    rawExpression += "0."
                } else {
                    rawExpression += "."
                }
            }
        }
    }

    fun onOperator(op: String) {
        val currentEval = liveResult ?: rawExpression.toDoubleOrNull()
        if (hasEvaluated && currentEval != null) {
            rawExpression = "${formatAmount(currentEval)} $op "
            hasEvaluated = false
            return
        }

        if (rawExpression.isBlank()) {
            rawExpression = "0 $op "
            return
        }

        val trimmed = rawExpression.trimEnd()
        if (trimmed.endsWith("+") || trimmed.endsWith("-") || trimmed.endsWith("×") || trimmed.endsWith("÷") || trimmed.endsWith("%")) {
            rawExpression = trimmed.dropLast(1).trimEnd() + " $op "
        } else {
            rawExpression = "$trimmed $op "
        }
        hasEvaluated = false
    }

    fun onClear() {
        rawExpression = ""
        hasEvaluated = false
    }

    fun onBackspace() {
        if (hasEvaluated) {
            rawExpression = ""
            hasEvaluated = false
        } else if (rawExpression.isNotEmpty()) {
            rawExpression = if (rawExpression.endsWith(" ")) {
                rawExpression.trimEnd().dropLast(1).trimEnd()
            } else {
                rawExpression.dropLast(1)
            }
        }
    }

    fun onEquals() {
        val result = CalculatorEvaluator.evaluate(rawExpression)
        if (result != null) {
            rawExpression = formatAmount(result)
            hasEvaluated = true
        }
    }

    fun onQuickSplit(divisor: Int) {
        val currentVal = liveResult ?: rawExpression.toDoubleOrNull() ?: 0.0
        if (currentVal > 0.0) {
            val res = currentVal / divisor
            rawExpression = formatAmount(res)
            hasEvaluated = true
            Toast.makeText(context, "Split by $divisor: $currencySymbol$rawExpression", Toast.LENGTH_SHORT).show()
        }
    }

    fun onQuickPercent(percent: Double) {
        val currentVal = liveResult ?: rawExpression.toDoubleOrNull() ?: 0.0
        if (currentVal > 0.0) {
            val res = currentVal * (1.0 + percent / 100.0)
            rawExpression = formatAmount(res)
            hasEvaluated = true
            Toast.makeText(context, "+$percent%: $currencySymbol$rawExpression", Toast.LENGTH_SHORT).show()
        }
    }

    fun getFinalAmount(): Double {
        return liveResult ?: rawExpression.toDoubleOrNull() ?: 0.0
    }

    fun copyToClipboard() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = ClipData.newPlainText("Calculator Result", displayResult)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "Copied $currencySymbol$displayResult to clipboard", Toast.LENGTH_SHORT).show()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 420.dp)
                .testTag("built_in_calculator_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header Row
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
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Calculate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Expense Calculator",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = appRole.capabilities.calculatorSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Display Screen Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        // Formula Expression Line
                        Text(
                            text = if (rawExpression.isBlank()) "0" else rawExpression,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Large Result Display Line
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "$currencySymbol ",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = displayResult,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Presets Row (Bill split, taxes, clipboard)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PresetPill(text = "÷ 2") { onQuickSplit(2) }
                    PresetPill(text = "÷ 3") { onQuickSplit(3) }
                    PresetPill(text = "÷ 4") { onQuickSplit(4) }
                    if (appRole.capabilities.calculatorShowsTax) {
                        PresetPill(text = "+ 5% tax") { onQuickPercent(5.0) }
                        PresetPill(text = "+ 18% GST") { onQuickPercent(18.0) }
                    }
                    PresetPill(text = "Copy", icon = Icons.Default.ContentCopy) { copyToClipboard() }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Keypad Matrix
                val buttonSpacing = 8.dp

                // Row 1: C, ⌫, %, ÷
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(buttonSpacing)
                ) {
                    CalcKey(text = "C", modifier = Modifier.weight(1f), color = RoseExpense) { onClear() }
                    CalcKey(text = "⌫", modifier = Modifier.weight(1f), isIcon = true) { onBackspace() }
                    CalcKey(text = "%", modifier = Modifier.weight(1f), isOperator = true) { onOperator("%") }
                    CalcKey(text = "÷", modifier = Modifier.weight(1f), isOperator = true) { onOperator("÷") }
                }

                Spacer(modifier = Modifier.height(buttonSpacing))

                // Row 2: 7, 8, 9, ×
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(buttonSpacing)
                ) {
                    CalcKey(text = "7", modifier = Modifier.weight(1f)) { onNumber("7") }
                    CalcKey(text = "8", modifier = Modifier.weight(1f)) { onNumber("8") }
                    CalcKey(text = "9", modifier = Modifier.weight(1f)) { onNumber("9") }
                    CalcKey(text = "×", modifier = Modifier.weight(1f), isOperator = true) { onOperator("×") }
                }

                Spacer(modifier = Modifier.height(buttonSpacing))

                // Row 3: 4, 5, 6, -
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(buttonSpacing)
                ) {
                    CalcKey(text = "4", modifier = Modifier.weight(1f)) { onNumber("4") }
                    CalcKey(text = "5", modifier = Modifier.weight(1f)) { onNumber("5") }
                    CalcKey(text = "6", modifier = Modifier.weight(1f)) { onNumber("6") }
                    CalcKey(text = "-", modifier = Modifier.weight(1f), isOperator = true) { onOperator("-") }
                }

                Spacer(modifier = Modifier.height(buttonSpacing))

                // Row 4: 1, 2, 3, +
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(buttonSpacing)
                ) {
                    CalcKey(text = "1", modifier = Modifier.weight(1f)) { onNumber("1") }
                    CalcKey(text = "2", modifier = Modifier.weight(1f)) { onNumber("2") }
                    CalcKey(text = "3", modifier = Modifier.weight(1f)) { onNumber("3") }
                    CalcKey(text = "+", modifier = Modifier.weight(1f), isOperator = true) { onOperator("+") }
                }

                Spacer(modifier = Modifier.height(buttonSpacing))

                // Row 5: 0, 00, ., =
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(buttonSpacing)
                ) {
                    CalcKey(text = "0", modifier = Modifier.weight(1f)) { onNumber("0") }
                    CalcKey(text = "00", modifier = Modifier.weight(1f)) { onDoubleZero() }
                    CalcKey(text = ".", modifier = Modifier.weight(1f)) { onDecimal() }
                    CalcKey(text = "=", modifier = Modifier.weight(1f), isEquals = true) { onEquals() }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Action Confirm Buttons
                if (onApplyAmount != null) {
                    Button(
                        onClick = {
                            val amt = getFinalAmount()
                            onApplyAmount(amt)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("calc_apply_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "Apply Amount ($currencySymbol$displayResult)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                if (onLogAsExpense != null || onLogAsCash != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (onLogAsExpense != null) {
                            Button(
                                onClick = {
                                    val amt = getFinalAmount()
                                    onLogAsExpense(amt)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("calc_log_expense_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Log Expense", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (onLogAsCash != null) {
                            OutlinedButton(
                                onClick = {
                                    val amt = getFinalAmount()
                                    onLogAsCash(amt)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("calc_log_cash_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Money,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = AmberCash
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Log Cash", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetPill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.testTag("preset_$text")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = text,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CalcKey(
    text: String,
    modifier: Modifier = Modifier,
    isOperator: Boolean = false,
    isEquals: Boolean = false,
    isIcon: Boolean = false,
    color: Color? = null,
    onClick: () -> Unit
) {
    val bgColor = when {
        isEquals -> MaterialTheme.colorScheme.primary
        isOperator -> MaterialTheme.colorScheme.primaryContainer
        color != null -> color.copy(alpha = 0.15f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    }

    val contentColor = when {
        isEquals -> MaterialTheme.colorScheme.onPrimary
        isOperator -> MaterialTheme.colorScheme.onPrimaryContainer
        color != null -> color
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        modifier = modifier
            .height(50.dp)
            .testTag("calc_key_$text")
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isIcon && text == "⌫") {
                Icon(
                    imageVector = Icons.Default.Backspace,
                    contentDescription = "Backspace",
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Text(
                    text = text,
                    fontSize = if (isOperator || isEquals) 20.sp else 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
            }
        }
    }
}

private fun formatAmount(value: Double): String {
    if (!value.isFinite()) return "0"
    return if (value % 1.0 == 0.0 && value >= Long.MIN_VALUE.toDouble() && value <= Long.MAX_VALUE.toDouble()) {
        value.toLong().toString()
    } else {
        String.format(Locale.US, "%.2f", value)
    }
}

/**
 * Robust mathematical expression evaluator.
 * Handles +, -, ×, ÷, postfix %, and negative numbers with standard operator precedence.
 */
object CalculatorEvaluator {
    fun evaluate(expr: String): Double? {
        try {
            val clean = expr.trim()
            if (clean.isEmpty()) return null

            // Tokenize: numbers and operators (+, -, ×, *, ÷, /, %)
            val tokens = mutableListOf<String>()
            var i = 0
            while (i < clean.length) {
                val ch = clean[i]
                if (ch.isWhitespace()) {
                    i++
                    continue
                }
                if (ch in "+-×*÷/%") {
                    // Check if unary minus (negative number at start or right after another binary operator)
                    val isUnaryMinus = ch == '-' && (tokens.isEmpty() || tokens.last() in listOf("+", "-", "×", "*", "÷", "/"))
                    if (isUnaryMinus) {
                        val sb = StringBuilder("-")
                        i++
                        while (i < clean.length && (clean[i].isDigit() || clean[i] == '.')) {
                            sb.append(clean[i])
                            i++
                        }
                        if (sb.length > 1) {
                            tokens.add(sb.toString())
                        }
                        continue
                    } else {
                        val normalizedOp = when (ch) {
                            '*' -> "×"
                            '/' -> "÷"
                            else -> ch.toString()
                        }
                        tokens.add(normalizedOp)
                        i++
                    }
                } else if (ch.isDigit() || ch == '.') {
                    val sb = StringBuilder()
                    while (i < clean.length && (clean[i].isDigit() || clean[i] == '.')) {
                        sb.append(clean[i])
                        i++
                    }
                    tokens.add(sb.toString())
                } else {
                    i++
                }
            }

            if (tokens.isEmpty()) return null

            // Drop trailing binary operators during live typing (keep postfix '%'!)
            val evalTokens = if (tokens.last() in listOf("+", "-", "×", "÷")) {
                tokens.dropLast(1).toMutableList()
            } else {
                tokens.toMutableList()
            }

            if (evalTokens.isEmpty()) return null

            // Step 0: Resolve postfix '%' first so expressions like "50%" -> 0.5 and "50 ÷ 20%" -> 250
            val percentResolved = mutableListOf<String>()
            for (token in evalTokens) {
                if (token == "%") {
                    val prev = percentResolved.removeLastOrNull()?.toDoubleOrNull()
                    if (prev != null && prev.isFinite()) {
                        percentResolved.add((prev / 100.0).toString())
                    }
                } else {
                    percentResolved.add(token)
                }
            }

            if (percentResolved.isEmpty()) return null

            // Step 1: Handle high-precedence binary operators: ×, ÷
            val step1 = mutableListOf<String>()
            var idx = 0
            while (idx < percentResolved.size) {
                val token = percentResolved[idx]
                if (token == "×" || token == "÷") {
                    val prev = step1.removeLastOrNull()?.toDoubleOrNull() ?: 0.0
                    val next = percentResolved.getOrNull(idx + 1)?.toDoubleOrNull() ?: 1.0
                    val res = if (token == "×") {
                        prev * next
                    } else if (next != 0.0) {
                        prev / next
                    } else {
                        return null
                    }
                    if (!res.isFinite()) return null
                    step1.add(res.toString())
                    idx += 2
                } else {
                    step1.add(token)
                    idx++
                }
            }

            // Step 2: Handle + and -
            if (step1.isEmpty()) return null
            var result = step1[0].toDoubleOrNull() ?: return null
            var j = 1
            while (j < step1.size) {
                val op = step1[j]
                val next = step1.getOrNull(j + 1)?.toDoubleOrNull() ?: 0.0
                if (op == "+") {
                    result += next
                } else if (op == "-") {
                    result -= next
                }
                if (!result.isFinite()) return null
                j += 2
            }

            return if (result.isFinite()) result else null
        } catch (_: Exception) {
            return null
        }
    }
}
