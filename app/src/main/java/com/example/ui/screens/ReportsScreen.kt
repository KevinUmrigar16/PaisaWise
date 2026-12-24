package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ExpenseEntity
import com.example.ui.components.motionPressScale
import com.example.ui.components.motionStaggerReveal
import com.example.ui.theme.Emerald500
import com.example.util.PdfReportGenerator
import com.example.viewmodel.ExpenseViewModel
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.testTag
import com.example.util.ReportExporter

@Composable
fun ReportsScreen(
    viewModel: ExpenseViewModel,
    onNavigateBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val allExpenses by viewModel.allExpenses.collectAsStateWithLifecycle()
    val currencySymbol by viewModel.currencySymbol.collectAsStateWithLifecycle()
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val userEmail by viewModel.userEmail.collectAsStateWithLifecycle()
    val appRole by viewModel.appRole.collectAsStateWithLifecycle()
    val roleBudgetSnapshot by viewModel.roleBudgetSnapshot.collectAsStateWithLifecycle()
    val capabilities = appRole.capabilities

    var selectedPeriod by remember { mutableStateOf("THIS_MONTH") } // THIS_MONTH, LAST_MONTH, FINANCIAL_YEAR, CUSTOM_RANGE, ALL
    var selectedTag by remember { mutableStateOf<String?>(null) }

    // Ensure hidden Financial Year or tax tags are cleared if role switches to Student
    androidx.compose.runtime.LaunchedEffect(appRole) {
        if (!capabilities.showFinancialYearFilter && selectedPeriod == "FINANCIAL_YEAR") {
            selectedPeriod = "THIS_MONTH"
        }
        val validTagKeys = capabilities.reportFilterTags.map { it.first }.toSet()
        if (selectedTag !in validTagKeys) {
            selectedTag = null
        }
    }

    // Custom date range bounds
    var customStartDate by remember {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        mutableStateOf(cal.timeInMillis)
    }
    var customEndDate by remember {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        mutableStateOf(cal.timeInMillis)
    }

    var reportTitle by remember(appRole) { mutableStateOf(capabilities.reportDefaultTitle) }
    var lastGeneratedFile by remember { mutableStateOf<File?>(null) }
    var lastGeneratedExcelFile by remember { mutableStateOf<File?>(null) }
    var isGenerating by remember { mutableStateOf(false) }
    var isGeneratingExcel by remember { mutableStateOf(false) }

    val numberFormat = remember {
        NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 2
        }
    }
    val dateFormat = remember { SimpleDateFormat("dd MMM, yyyy", Locale.getDefault()) }

    fun showDatePicker(initialMillis: Long, onDateSelected: (Long) -> Unit) {
        val cal = Calendar.getInstance().apply { timeInMillis = initialMillis }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val selected = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                onDateSelected(selected.timeInMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun showEndDatePicker(initialMillis: Long, onDateSelected: (Long) -> Unit) {
        val cal = Calendar.getInstance().apply { timeInMillis = initialMillis }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val selected = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                    set(Calendar.MILLISECOND, 999)
                }
                onDateSelected(selected.timeInMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun setPresetRange(daysBack: Int) {
        val end = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        val start = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -daysBack)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        customStartDate = start.timeInMillis
        customEndDate = end.timeInMillis
    }

    // Filter calculations
    val (filteredExpenses, periodLabel) = remember(allExpenses, selectedPeriod, selectedTag, customStartDate, customEndDate) {
        val (startTime, endTime, label) = when (selectedPeriod) {
            "THIS_MONTH" -> {
                val start = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                Triple(start.timeInMillis, Long.MAX_VALUE, SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date()))
            }
            "LAST_MONTH" -> {
                val start = Calendar.getInstance().apply {
                    add(Calendar.MONTH, -1)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val end = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                Triple(start.timeInMillis, end.timeInMillis - 1, SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date(start.timeInMillis)))
            }
            "FINANCIAL_YEAR" -> {
                val start = Calendar.getInstance().apply {
                    val currentMonth = get(Calendar.MONTH)
                    val fyYear = if (currentMonth >= Calendar.APRIL) get(Calendar.YEAR) else get(Calendar.YEAR) - 1
                    set(Calendar.YEAR, fyYear)
                    set(Calendar.MONTH, Calendar.APRIL)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                Triple(start.timeInMillis, Long.MAX_VALUE, "Financial Year ${start.get(Calendar.YEAR)}-${start.get(Calendar.YEAR) + 1}")
            }
            "CUSTOM_RANGE" -> {
                val startStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(customStartDate))
                val endStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(customEndDate))
                Triple(customStartDate, customEndDate, "$startStr to $endStr")
            }
            else -> Triple(0L, Long.MAX_VALUE, "All Recorded Transactions")
        }

        val list = allExpenses.filter { exp ->
            val matchesTime = exp.timestamp in startTime..endTime
            val matchesTag = selectedTag == null || exp.tags.split(",").any { it.trim().equals(selectedTag, ignoreCase = true) }
            matchesTime && matchesTag
        }

        Pair(list, label)
    }

    val totalClaimAmount = filteredExpenses.filter { it.type == "EXPENSE" }.sumOf { it.amount }
    val totalIncomeFiltered = filteredExpenses.filter { it.type == "INCOME" }.sumOf { it.amount }
    val netStudentSpend = (totalClaimAmount - totalIncomeFiltered).coerceAtLeast(0.0)
    val netBusinessCashflow = totalIncomeFiltered - totalClaimAmount
    val taxDeductibleTotal = filteredExpenses.filter {
        it.type == "EXPENSE" && (it.tags.contains("Tax", ignoreCase = true) || it.tags.contains("80C", ignoreCase = true))
    }.sumOf { it.amount }
    val reimbursableTotal = filteredExpenses.filter {
        it.type == "EXPENSE" && it.tags.contains("Reimbursable", ignoreCase = true)
    }.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = capabilities.reportScreenTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (appRole == com.example.model.AppRole.STUDENT) {
                            "Export clean spending & friend payback summaries as PDF or CSV"
                        } else {
                            "Generate custom date-range Excel spreadsheets or professional PDF statements"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Period Filters
        item {
            Column {
                Text(
                    text = "SELECT TIMEFRAME",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val periods = buildList {
                        add("THIS_MONTH" to "This Month")
                        add("LAST_MONTH" to "Last Month")
                        add("CUSTOM_RANGE" to "Custom Range")
                        if (capabilities.showFinancialYearFilter) {
                            add("FINANCIAL_YEAR" to "Financial Year")
                        }
                        add("ALL" to "All Time")
                    }
                    items(periods) { (key, label) ->
                        FilterChip(
                            selected = selectedPeriod == key,
                            onClick = { selectedPeriod = key },
                            label = { Text(label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                        )
                    }
                }
            }
        }

        // Custom Date Range Picker Card (visible when CUSTOM_RANGE is selected)
        if (selectedPeriod == "CUSTOM_RANGE") {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_date_range_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "SELECT CUSTOM DATE RANGE",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "${filteredExpenses.size} records found",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // From Date & To Date Selection Boxes
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // From Date Box
                            Surface(
                                onClick = { showDatePicker(customStartDate) { customStartDate = it } },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("from_date_picker_btn"),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "FROM DATE",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                            tint = Emerald500,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = dateFormat.format(Date(customStartDate)),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "Tap to change",
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // To Date Box
                            Surface(
                                onClick = { showEndDatePicker(customEndDate) { customEndDate = it } },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("to_date_picker_btn"),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "TO DATE",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                            tint = Emerald500,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = dateFormat.format(Date(customEndDate)),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "Tap to change",
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Quick Presets
                        Text(
                            text = "Quick Presets:",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "Last 7 Days" to 7,
                                "Last 30 Days" to 30,
                                "Last 90 Days" to 90,
                                "Last 180 Days" to 180
                            ).forEach { (label, days) ->
                                Surface(
                                    onClick = { setPresetRange(days) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tag Filters
        item {
            Column {
                Text(
                    text = "FILTER BY PURPOSE / TAG",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tags = capabilities.reportFilterTags
                    items(tags) { (key, label) ->
                        FilterChip(
                            selected = selectedTag == key,
                            onClick = { selectedTag = key },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }
            }
        }

        // Summary Metric Cards with Motion Primitives BorderBeam & SlidingNumberTicker
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .motionStaggerReveal(index = 1)
                    .motionPressScale(0.985f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "REPORT SUMMARY: $periodLabel",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = when (appRole) {
                                    com.example.model.AppRole.STUDENT -> "Net Spend"
                                    com.example.model.AppRole.BUSINESS_OWNER -> "Net Cashflow"
                                    com.example.model.AppRole.EMPLOYEE -> "Total Claim"
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val primaryValue = when (appRole) {
                                com.example.model.AppRole.STUDENT -> netStudentSpend
                                com.example.model.AppRole.BUSINESS_OWNER -> netBusinessCashflow
                                com.example.model.AppRole.EMPLOYEE -> totalClaimAmount
                            }
                            com.example.ui.components.SlidingNumberTicker(
                                formattedText = "$currencySymbol${numberFormat.format(primaryValue)}",
                                numericValue = primaryValue,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Emerald500
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Records",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            com.example.ui.components.SlidingNumberTicker(
                                formattedText = "${filteredExpenses.size} items",
                                numericValue = filteredExpenses.size.toDouble(),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        when (appRole) {
                            com.example.model.AppRole.STUDENT -> {
                                Text(
                                    text = "Gross Spend: $currencySymbol${numberFormat.format(totalClaimAmount)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Recovered: $currencySymbol${numberFormat.format(totalIncomeFiltered)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Emerald500
                                )
                            }
                            com.example.model.AppRole.EMPLOYEE -> {
                                Text(
                                    text = "Reimbursable: $currencySymbol${numberFormat.format(reimbursableTotal)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Tax Deductible: $currencySymbol${numberFormat.format(taxDeductibleTotal)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            com.example.model.AppRole.BUSINESS_OWNER -> {
                                Text(
                                    text = "Inflow: $currencySymbol${numberFormat.format(totalIncomeFiltered)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Emerald500
                                )
                                Text(
                                    text = "Tax Deductible: $currencySymbol${numberFormat.format(taxDeductibleTotal)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    if (appRole == com.example.model.AppRole.EMPLOYEE && roleBudgetSnapshot.queuedNextMonthCredits > 0.0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Queued for next month: $currencySymbol${numberFormat.format(roleBudgetSnapshot.queuedNextMonthCredits)}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Custom Title Field
        item {
            OutlinedTextField(
                value = reportTitle,
                onValueChange = { reportTitle = it },
                label = {
                    Text(
                        if (appRole == com.example.model.AppRole.STUDENT) "Statement Title" else "Report / Claim Document Title"
                    )
                },
                placeholder = {
                    Text(
                        if (appRole == com.example.model.AppRole.STUDENT) {
                            "e.g. Goa Trip & Hostel Expenses"
                        } else {
                            "e.g. Travel & Food Claim September 2026"
                        }
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        // Generation & Export Action Buttons
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // 1. EXCEL SPREADSHEET EXPORT (.CSV) - Featured first per user request
                Button(
                    onClick = {
                        if (filteredExpenses.isEmpty()) {
                            Toast.makeText(context, "No transactions found for $periodLabel", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        isGeneratingExcel = true
                        viewModel.exportFilteredToCsv(
                            context = context,
                            label = periodLabel,
                            expenses = filteredExpenses,
                            onSuccess = { file ->
                                isGeneratingExcel = false
                                lastGeneratedExcelFile = file
                                ReportExporter.shareReportFile(
                                    context = context,
                                    file = file,
                                    mimeType = "text/csv",
                                    chooserTitle = "Share Excel Sheet ($periodLabel)"
                                )
                            },
                            onError = { err ->
                                isGeneratingExcel = false
                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_excel_sheet_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGeneratingExcel) "Generating Excel Sheet..." else "📊 Export Excel Sheet (.csv)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }

                // If Excel Sheet was generated, show Quick Open & Share actions
                val generatedExcel = lastGeneratedExcelFile
                if (generatedExcel != null && generatedExcel.exists()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                ReportExporter.openReportFile(context, generatedExcel, "text/csv")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_excel_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open in Excel", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = {
                                ReportExporter.shareReportFile(
                                    context = context,
                                    file = generatedExcel,
                                    mimeType = "text/csv",
                                    chooserTitle = "Share Excel Sheet"
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_excel_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share Sheet", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // 2. PDF STATEMENT GENERATOR
                Button(
                    onClick = {
                        if (filteredExpenses.isEmpty()) {
                            Toast.makeText(context, "No transactions found for selected period", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        isGenerating = true
                        viewModel.generateAndSharePdfReport(
                            reportTitle = reportTitle.ifBlank { "Expense Statement ($periodLabel)" },
                            periodLabel = periodLabel,
                            filteredList = filteredExpenses,
                            onSuccess = { file ->
                                isGenerating = false
                                lastGeneratedFile = file
                                PdfReportGenerator.sharePdfReport(context, file, reportTitle)
                            },
                            onError = { err ->
                                isGenerating = false
                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generate_pdf_report_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGenerating) "Generating PDF Statement..." else "📄 Generate & Share PDF Report",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                // If PDF was generated, show Quick View & Share actions
                val generatedPdf = lastGeneratedFile
                if (generatedPdf != null && generatedPdf.exists()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                PdfReportGenerator.openPdfReport(context, generatedPdf)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("view_pdf_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("View PDF", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = {
                                PdfReportGenerator.sharePdfReport(context, generatedPdf, reportTitle)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_pdf_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share PDF", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Preview Table Header
        item {
            Text(
                text = "TRANSACTIONS INCLUDED IN REPORT (${filteredExpenses.size})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        items(filteredExpenses.take(15)) { expense ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = expense.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "${dateFormat.format(Date(expense.timestamp))}  •  ${expense.category} ${if (expense.tags.isNotBlank()) "• #${expense.tags}" else ""}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "$currencySymbol${numberFormat.format(expense.amount)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (expense.type == "INCOME") Emerald500 else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (filteredExpenses.size > 15) {
            item {
                Text(
                    text = "+ ${filteredExpenses.size - 15} more records will be automatically included in the multi-page PDF statement",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}
