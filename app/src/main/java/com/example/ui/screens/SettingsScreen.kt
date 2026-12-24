package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Fingerprint
import com.example.util.BiometricAuthManager
import com.example.util.BiometricAuthResult
import com.example.util.BiometricAvailability
import com.example.ui.components.UserProfileSectionSheet
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.LocalDeviceStorageManager
import com.example.data.local.UserSettingsManager
import com.example.model.DefaultCategories
import com.example.model.EmailAlertMode
import com.example.model.PaymentMethod
import com.example.ui.components.BuiltInCalculatorDialog
import com.example.ui.components.ExportReportDialog
import com.example.ui.theme.AmberCash
import com.example.ui.theme.Emerald500
import com.example.ui.theme.RoseExpense
import com.example.viewmodel.ExpenseViewModel
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: ExpenseViewModel,
    onOpenSimulateDialog: () -> Unit,
    onOpenAutoTagRules: () -> Unit = {},
    onOpenReports: () -> Unit = {},
    onOpenAboutUs: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val userName by viewModel.userName.collectAsStateWithLifecycle()
    val userPersona by viewModel.userPersona.collectAsStateWithLifecycle()
    val appRole by viewModel.appRole.collectAsStateWithLifecycle()
    val capabilities = appRole.capabilities
    val monthlyIncome by viewModel.monthlyIncome.collectAsStateWithLifecycle()
    val savingsTargetPercent by viewModel.savingsTargetPercent.collectAsStateWithLifecycle()
    val primaryPaymentMethod by viewModel.primaryPaymentMethod.collectAsStateWithLifecycle()
    val defaultCategory by viewModel.defaultCategory.collectAsStateWithLifecycle()
    val overallBudget by viewModel.overallBudget.collectAsStateWithLifecycle()
    val currency by viewModel.currencySymbol.collectAsStateWithLifecycle()
    val weekStartDay by viewModel.weekStartDay.collectAsStateWithLifecycle()
    val showDecimals by viewModel.showDecimals.collectAsStateWithLifecycle()
    val hapticFeedback by viewModel.hapticFeedback.collectAsStateWithLifecycle()
    val highValueAlertEnabled by viewModel.highValueAlertEnabled.collectAsStateWithLifecycle()
    val highValueAlertThreshold by viewModel.highValueAlertThreshold.collectAsStateWithLifecycle()
    val budget80PercentAlert by viewModel.budget80PercentAlert.collectAsStateWithLifecycle()
    val isReminderEnabled by viewModel.isReminderEnabled.collectAsStateWithLifecycle()
    val reminderTime by viewModel.reminderTime.collectAsStateWithLifecycle()
    val allExpenses by viewModel.allExpenses.collectAsStateWithLifecycle()
    val currentThemeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val userBio by viewModel.userBio.collectAsStateWithLifecycle()
    val userUpiId by viewModel.userUpiId.collectAsStateWithLifecycle()
    val isBiometricLockEnabled by viewModel.isBiometricLockEnabled.collectAsStateWithLifecycle()

    var showProfileDialog by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showDefaultCategoryDialog by remember { mutableStateOf(false) }
    var showWeekStartDialog by remember { mutableStateOf(false) }
    var showHighValueThresholdDialog by remember { mutableStateOf(false) }
    var showCalculatorDialog by remember { mutableStateOf(false) }
    var showExportReportDialog by remember { mutableStateOf(false) }
    var showUpiIdDialog by remember { mutableStateOf(false) }
    var showTimePickerDialog by remember { mutableStateOf(false) }
    var showClearDataConfirmDialog by remember { mutableStateOf(false) }
    var showLoadSampleDataConfirmDialog by remember { mutableStateOf(false) }
    var showResetBudgetsConfirmDialog by remember { mutableStateOf(false) }
    var showStorageDetailsDialog by remember { mutableStateOf(false) }
    var testReminderSentMessage by remember { mutableStateOf<String?>(null) }
    var actionFeedbackMessage by remember { mutableStateOf<String?>(null) }
    var isLocalStorageProcessing by remember { mutableStateOf(false) }

    // File picker for restoring device JSON backup
    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isLocalStorageProcessing = true
            viewModel.restoreFromDeviceStorage(uri) { success, msg ->
                isLocalStorageProcessing = false
                actionFeedbackMessage = msg
            }
        }
    }

    // File saver for exporting all expenses directly to a device CSV file
    val saveCsvDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            isLocalStorageProcessing = true
            viewModel.saveAllExpensesCsvToUri(uri) { _, msg ->
                isLocalStorageProcessing = false
                actionFeedbackMessage = msg
            }
        }
    }

    // Check if Notification Listener permission is granted
    val enabledListeners = remember(context) { NotificationManagerCompat.getEnabledListenerPackages(context) }
    val isNotificationAccessGranted = enabledListeners.contains(context.packageName)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "User Settings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Profile, currencies, alerts, data & financial controls",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Section 0: Active Role & Budget Behavior Switcher
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_role_switcher_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, roleAccentColor(appRole).copy(alpha = 0.45f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = roleIcon(appRole),
                            contentDescription = appRole.displayTitle,
                            tint = roleAccentColor(appRole),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Role & Budget Behavior",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = appRole.creditSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        com.example.model.AppRole.entries.forEach { role ->
                            val selected = role == appRole
                            val accent = roleAccentColor(role)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        viewModel.setAppRole(role)
                                        actionFeedbackMessage = "Switched to ${role.displayTitle} Mode"
                                    }
                                    .testTag("settings_role_${role.storageKey.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = roleIcon(role),
                                        contentDescription = role.displayTitle,
                                        tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = role.shortBadge,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 1: User Profile & Financial Goals
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("user_profile_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f, fill = false),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = userName.take(1).uppercase(Locale.getDefault()),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = userName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${appRole.displayTitle} Mode • $primaryPaymentMethod",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = roleAccentColor(appRole),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        FilledTonalButton(
                            onClick = { showProfileDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Profile",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Monthly Income & Savings Target Badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showProfileDialog = true }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Monthly Income",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (monthlyIncome > 0) "$currency${String.format(Locale.getDefault(), "%,.0f", monthlyIncome)}" else "Not Set",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (monthlyIncome > 0) Emerald500 else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showProfileDialog = true }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Savings Target ($savingsTargetPercent%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val targetSavingsAmount = if (monthlyIncome > 0) monthlyIncome * (savingsTargetPercent / 100.0) else 0.0
                                Text(
                                    text = if (targetSavingsAmount > 0) "$currency${String.format(Locale.getDefault(), "%,.0f", targetSavingsAmount)}" else "$savingsTargetPercent% of Income",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Monthly budget summary row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .clickable { showBudgetDialog = true }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Monthly Spending Limit Target",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$currency${String.format(Locale.getDefault(), "%,.0f", overallBudget)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Section 2: Currency & Formatting Preferences
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Preferences & Regional",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Currency Selector Row
                    SettingsOptionRow(
                        icon = Icons.Default.CurrencyExchange,
                        title = "Default Currency",
                        subtitle = "Applied to records, budgets & charts",
                        trailingContent = {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = currency,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    maxLines = 1
                                )
                            }
                        },
                        onClick = { showCurrencyDialog = true }
                    )

                    SettingsDivider()

                    // Default Category on Add Expense
                    SettingsOptionRow(
                        icon = Icons.Default.Category,
                        title = "Default Expense Category",
                        subtitle = "Pre-selected category on add modal ($defaultCategory)",
                        trailingContent = {
                            Text(
                                text = defaultCategory.split(" ").first(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = { showDefaultCategoryDialog = true }
                    )

                    SettingsDivider()

                    // Week Start Day
                    SettingsOptionRow(
                        icon = Icons.Default.CalendarMonth,
                        title = "First Day of Week",
                        subtitle = "Used for weekly breakdown & charts ($weekStartDay)",
                        trailingContent = {
                            Text(
                                text = weekStartDay,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        onClick = { showWeekStartDialog = true }
                    )

                    SettingsDivider()

                    // Show Decimal Places Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Show Decimal Places",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (showDecimals) "Showing exact fractions (e.g. $currency 145.50)" else "Rounding to whole numbers (e.g. $currency 146)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showDecimals,
                            onCheckedChange = { viewModel.setShowDecimals(it) }
                        )
                    }

                    SettingsDivider()

                    // Haptic Feedback Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Haptic Vibration Feedback",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tactile confirmation on logging expenses & button clicks",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = hapticFeedback,
                            onCheckedChange = { viewModel.setHapticFeedback(it) }
                        )
                    }

                    SettingsDivider()

                    // App Theme Option Section
                    Text(
                        text = "App Theme",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Switch between light, dark, or phone default mode",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeOptionCard(
                            title = "Default",
                            subtitle = "Phone",
                            icon = Icons.Default.Smartphone,
                            isSelected = currentThemeMode == UserSettingsManager.THEME_SYSTEM,
                            modifier = Modifier.weight(1f)
                        ) {
                            viewModel.updateThemeMode(UserSettingsManager.THEME_SYSTEM)
                            actionFeedbackMessage = "Theme set to System Default"
                        }

                        ThemeOptionCard(
                            title = "Light",
                            subtitle = "Bright",
                            icon = Icons.Default.LightMode,
                            isSelected = currentThemeMode == UserSettingsManager.THEME_LIGHT,
                            modifier = Modifier.weight(1f)
                        ) {
                            viewModel.updateThemeMode(UserSettingsManager.THEME_LIGHT)
                            actionFeedbackMessage = "Light theme enabled"
                        }

                        ThemeOptionCard(
                            title = "Dark",
                            subtitle = "Obsidian",
                            icon = Icons.Default.DarkMode,
                            isSelected = currentThemeMode == UserSettingsManager.THEME_DARK,
                            modifier = Modifier.weight(1f)
                        ) {
                            viewModel.updateThemeMode(UserSettingsManager.THEME_DARK)
                            actionFeedbackMessage = "Dark theme enabled"
                        }
                    }
                }
            }
        }

        // Section 3: Smart Alerts & Financial Safeguards
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(AmberCash.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = AmberCash,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Smart Alerts & Safeguards",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Nudges for high spends, budget caps & daily cash",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // High-Value Transaction Alert Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showHighValueThresholdDialog = true }
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = "High-Value Transaction Warning",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (highValueAlertEnabled) "Alerts when single expense exceeds $currency${highValueAlertThreshold.toInt()}" else "Disabled",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = highValueAlertEnabled,
                            onCheckedChange = { viewModel.setHighValueAlert(it) }
                        )
                    }

                    SettingsDivider()

                    // 80% Budget Overrun Warning Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "80% Category Budget Limit Warning",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Highlights categories and badges when spending nears quota",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = budget80PercentAlert,
                            onCheckedChange = { viewModel.setBudget80PercentAlert(it) }
                        )
                    }

                    SettingsDivider()

                    // Daily Cash Reminder
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Daily Cash Spend Reminder",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Daily evening reminder to log physical pocket expenses",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isReminderEnabled,
                            onCheckedChange = { enabled ->
                                viewModel.updateReminderSettings(
                                    enabled = enabled,
                                    hour = reminderTime.first,
                                    minute = reminderTime.second
                                )
                            }
                        )
                    }

                    if (isReminderEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))

                        val formattedTime = String.format(
                            Locale.getDefault(),
                            "%02d:%02d %s",
                            if (reminderTime.first % 12 == 0) 12 else reminderTime.first % 12,
                            reminderTime.second,
                            if (reminderTime.first >= 12) "PM" else "AM"
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showTimePickerDialog = true }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Reminder Time: $formattedTime",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            onClick = {
                                viewModel.triggerTestCashReminder()
                                testReminderSentMessage = "Test reminder notification dispatched!"
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = AmberCash
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Send Test Cash Reminder Now", fontSize = 12.sp)
                        }

                        if (testReminderSentMessage != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = testReminderSentMessage ?: "",
                                fontSize = 11.sp,
                                color = Emerald500,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                        }
                    }
                }
            }
        }

        // Section 4: Payment App Auto-Detection
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ElectricBolt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Payment App Detection",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Automated tracking for UPI & payment notifications",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Notification Access Status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Notification Listener Access",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isNotificationAccessGranted) "Active • Auto-reading UPI & Bank SMS alerts" else "Required to auto-detect UPI & Bank SMS notifications",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isNotificationAccessGranted) Emerald500 else AmberCash
                            )
                        }

                        Button(
                            onClick = {
                                try {
                                    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    try {
                                        context.startActivity(Intent(Settings.ACTION_SETTINGS))
                                    } catch (_: Exception) {}
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isNotificationAccessGranted) "Configured" else "Grant Access",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Auto-Log Switch
                    var autoDetectionEnabled by remember {
                        mutableStateOf(UserSettingsManager.isAutoExpenseDetectionEnabled(context))
                    }
                    var readOnlyBankSms by remember {
                        mutableStateOf(UserSettingsManager.isReadOnlyBankSmsEnabled(context))
                    }
                    var emailAlertsEnabled by remember {
                        mutableStateOf(UserSettingsManager.isEmailAlertsEnabled(context))
                    }
                    var emailAlertMode by remember {
                        mutableStateOf(UserSettingsManager.getEmailAlertMode(context))
                    }
                    var emailAlertMaxAmount by remember {
                        mutableStateOf(UserSettingsManager.getEmailAlertMaxAmount(context))
                    }
                    var emailAlertMaxText by remember {
                        mutableStateOf(
                            if (emailAlertMaxAmount % 1.0 == 0.0) {
                                emailAlertMaxAmount.toLong().toString()
                            } else {
                                String.format(Locale.US, "%.2f", emailAlertMaxAmount)
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Auto-Detect Bank SMS & Payments",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Detects debits (expenses) and credits (income) from UPI apps and bank SMS with anti-duplicate protection.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoDetectionEnabled,
                            onCheckedChange = { isChecked ->
                                autoDetectionEnabled = isChecked
                                UserSettingsManager.setAutoExpenseDetectionEnabled(context, isChecked)
                            },
                            modifier = Modifier.testTag("auto_detection_toggle")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val formattedCustomCap = if (emailAlertMaxAmount % 1.0 == 0.0) {
                        emailAlertMaxAmount.toLong().toString()
                    } else {
                        String.format(Locale.US, "%.2f", emailAlertMaxAmount)
                    }
                    val activeEmailModeLabel = when (emailAlertMode) {
                        EmailAlertMode.UP_TO_500_DEBITS -> "debits up to ${currency}500"
                        EmailAlertMode.ALL_AMOUNTS -> "all debits & credits"
                        EmailAlertMode.CUSTOM_DEBIT_LIMIT -> "debits up to ${currency}${formattedCustomCap}"
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = if (emailAlertsEnabled) {
                                    "Anti-Duplicate: Email alerts ON ($activeEmailModeLabel). 5-min cross-channel deduplication skips matching SMS, UPI & email alerts."
                                } else {
                                    "Anti-Duplicate: Ignores bank emails and merges simultaneous SMS + UPI notifications so expenses are never counted twice."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Spam/Promo Filter: Automatically skips cashback banners, recharge deals, OTPs, and loan ads.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Read Only SMS Given by Bank",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Strict mode: Only processes alerts from SMS/MMS and verified banking institutions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = readOnlyBankSms,
                            onCheckedChange = { isChecked ->
                                readOnlyBankSms = isChecked
                                UserSettingsManager.setReadOnlyBankSmsEnabled(context, isChecked)
                            },
                            modifier = Modifier.testTag("read_only_bank_sms_toggle")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Spacer(modifier = Modifier.height(12.dp))

                    // UPI Email Alerts Toggle (for banks sending email instead of SMS <= 500)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = "Email alerts",
                                    tint = if (emailAlertsEnabled) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Fetch UPI Alerts from Email",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Captures bank debit alerts from email notifications (great for UPI payments up to ${currency}500 without SMS). Uses existing Notification Access — no email login needed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = emailAlertsEnabled,
                            onCheckedChange = { isChecked ->
                                emailAlertsEnabled = isChecked
                                UserSettingsManager.setEmailAlertsEnabled(context, isChecked)
                            },
                            modifier = Modifier.testTag("email_alerts_toggle")
                        )
                    }

                    AnimatedVisibility(visible = emailAlertsEnabled) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        ) {
                            if (!autoDetectionEnabled) {
                                Text(
                                    text = "Turn on Auto-Detect Bank SMS & Payments above to start capturing email alerts.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }

                            Text(
                                text = "Capture Mode",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EmailAlertMode.entries.forEach { mode ->
                                    val isSelected = emailAlertMode == mode
                                    val chipLabel = when (mode) {
                                        EmailAlertMode.UP_TO_500_DEBITS -> "Up to ${currency}500"
                                        EmailAlertMode.ALL_AMOUNTS -> "All Amounts"
                                        EmailAlertMode.CUSTOM_DEBIT_LIMIT -> "Custom Limit"
                                    }
                                    Surface(
                                        onClick = {
                                            emailAlertMode = mode
                                            UserSettingsManager.setEmailAlertMode(context, mode)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("email_mode_${mode.storageKey.lowercase(Locale.ROOT)}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = chipLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(visible = emailAlertMode == EmailAlertMode.CUSTOM_DEBIT_LIMIT) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                ) {
                                    Text(
                                        text = "Maximum Debit Amount ($currency)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val presets = listOf(200, 500, 1000, 2000)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        presets.forEach { preset ->
                                            val isPresetSelected = kotlin.math.abs(emailAlertMaxAmount - preset.toDouble()) < 0.01
                                            Surface(
                                                onClick = {
                                                    val value = preset.toDouble()
                                                    emailAlertMaxAmount = value
                                                    emailAlertMaxText = preset.toString()
                                                    UserSettingsManager.setEmailAlertMaxAmount(context, value)
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isPresetSelected) {
                                                    MaterialTheme.colorScheme.secondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                                },
                                                border = BorderStroke(
                                                    width = 1.dp,
                                                    color = if (isPresetSelected) {
                                                        MaterialTheme.colorScheme.secondary
                                                    } else {
                                                        MaterialTheme.colorScheme.outlineVariant
                                                    }
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .testTag("email_limit_preset_$preset")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "$currency$preset",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (isPresetSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isPresetSelected) {
                                                            MaterialTheme.colorScheme.onSecondaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = emailAlertMaxText,
                                        onValueChange = { raw ->
                                            val sanitized = buildString {
                                                var seenDot = false
                                                var decimals = 0
                                                for (ch in raw) {
                                                    when {
                                                        ch.isDigit() -> {
                                                            if (!seenDot || decimals < 2) {
                                                                append(ch)
                                                                if (seenDot) decimals++
                                                            }
                                                        }
                                                        ch == '.' && !seenDot -> {
                                                            seenDot = true
                                                            append(ch)
                                                        }
                                                    }
                                                }
                                            }.take(10)
                                            emailAlertMaxText = sanitized
                                            val parsed = sanitized.toDoubleOrNull()
                                            if (parsed != null && parsed >= 1.0 && parsed.isFinite()) {
                                                val coerced = parsed.coerceIn(1.0, 99_999_999.0)
                                                emailAlertMaxAmount = coerced
                                                UserSettingsManager.setEmailAlertMaxAmount(context, coerced)
                                            }
                                        },
                                        label = { Text("Custom debit cap") },
                                        prefix = { Text(currency) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        supportingText = {
                                            val parsed = emailAlertMaxText.toDoubleOrNull()
                                            if (parsed == null || parsed < 1.0) {
                                                Text("Enter an amount of at least ${currency}1")
                                            } else {
                                                Text("Captures verified bank email debits up to $currency$formattedCustomCap")
                                            }
                                        },
                                        isError = (emailAlertMaxText.toDoubleOrNull() ?: 0.0) < 1.0,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("email_custom_limit_input")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Tip: Keep notification previews enabled in your email app (Gmail, Outlook, Samsung Mail, etc.) so PaisaWise can read the debited amount. Non-bank emails, OTPs, and promos are always ignored.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (com.example.BuildConfig.DEBUG) {
                        Spacer(modifier = Modifier.height(14.dp))

                        // Simulation Button (Debug builds only)
                        FilledTonalButton(
                            onClick = onOpenSimulateDialog,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.ElectricBolt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Test / Simulate Payment Notification",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Section 5: Productivity Power Tools (Split UPI, Auto-Tagging, Widgets, PDF Reports)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PRODUCTIVITY POWER TOOLS",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "v2.5 Pro",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 1. Smart Auto-Tagging & Rule Engine
                    SettingsOptionRow(
                        icon = Icons.Default.Tune,
                        title = "Smart Auto-Tagging & Rules",
                        subtitle = capabilities.autoTagSubtitle,
                        trailingContent = {
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        onClick = onOpenAutoTagRules
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 2. Personal UPI ID for Split Repayments
                    SettingsOptionRow(
                        icon = Icons.Default.CurrencyExchange,
                        title = "Your UPI ID for Split Repayments",
                        subtitle = if (userUpiId.isNotBlank()) userUpiId else "Tap to set (e.g. name@upi) for instant QR codes",
                        trailingContent = {
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        onClick = { showUpiIdDialog = true }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3. Android Home Screen Widget & Quick Tile Sync
                    SettingsOptionRow(
                        icon = Icons.Default.Smartphone,
                        title = "Home Screen Widget & Quick Tile",
                        subtitle = "Sync widget data & 1-tap quick settings tile",
                        trailingContent = {
                            Button(
                                onClick = {
                                    com.example.widget.PaisaWiseWidgetProvider.updateAllWidgets(context)
                                    actionFeedbackMessage = "Home Screen Widget refreshed with latest expenses"
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Sync Now", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        },
                        onClick = {
                            com.example.widget.PaisaWiseWidgetProvider.updateAllWidgets(context)
                            actionFeedbackMessage = "Home Screen Widget synced"
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 4. Role-Aware PDF Statements
                    SettingsOptionRow(
                        icon = Icons.Default.PictureAsPdf,
                        title = capabilities.reportsSettingsTitle,
                        subtitle = capabilities.reportsSettingsSubtitle,
                        trailingContent = {
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        onClick = onOpenReports
                    )
                }
            }
        }

        // Section 6: Built-In Calculator Tile
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    SettingsOptionRow(
                        icon = Icons.Default.Calculate,
                        title = "Built-In Expense & Split Calculator",
                        subtitle = capabilities.calculatorSubtitle,
                        trailingContent = {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        onClick = { showCalculatorDialog = true }
                    )
                }
            }
        }

        // Section 6: On-Device Storage & Backups
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f, fill = false),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Storage,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = "Device Storage & Backups",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Native Room SQLite • Instant Local JSON Snapshots",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "Encrypted Local",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val storageInfo = remember(allExpenses.size, actionFeedbackMessage) {
                        LocalDeviceStorageManager.getStorageDiagnostics(context, allExpenses.size)
                    }

                    Text(
                        text = "Database: paisawise.db (${LocalDeviceStorageManager.formatBytes(storageInfo.databaseSizeBytes)}) • Last Backup: ${storageInfo.lastBackupTimeFormatted}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                isLocalStorageProcessing = true
                                viewModel.backupToDeviceStorage { success, msg ->
                                    isLocalStorageProcessing = false
                                    actionFeedbackMessage = msg
                                }
                            },
                            modifier = Modifier.weight(1f),
                            enabled = !isLocalStorageProcessing,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isLocalStorageProcessing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Backup,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text("Backup to Storage", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                restoreBackupLauncher.launch(arrayOf("application/json", "*/*"))
                            },
                            modifier = Modifier.weight(1f),
                            enabled = !isLocalStorageProcessing,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore Backup", fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showStorageDetailsDialog = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "View Sandbox Diagnostics & Files",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    if (actionFeedbackMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = actionFeedbackMessage ?: "",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Section 7: Data Tools & Demo Data
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Data Management & Reports",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Current records: ${allExpenses.size} transactions",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Export Monthly Reports (PDF / CSV)
                    SettingsOptionRow(
                        icon = Icons.Default.PictureAsPdf,
                        title = "Export Monthly Statement (PDF & CSV)",
                        subtitle = "Detailed formatted report, pie metrics & receipt tables",
                        trailingContent = {
                            Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        onClick = { showExportReportDialog = true }
                    )

                    SettingsDivider()

                    // Save All Expenses to Device CSV File
                    SettingsOptionRow(
                        icon = Icons.Default.Folder,
                        title = "Save All Expenses to CSV File",
                        subtitle = "Save standard UTF-8 CSV directly to Downloads or Drive",
                        trailingContent = {
                            Text("Save .CSV", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        },
                        onClick = {
                            val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(java.util.Date())
                            saveCsvDocumentLauncher.launch("PaisaWise_All_Expenses_$stamp.csv")
                        }
                    )

                    SettingsDivider()

                    // Quick CSV Share
                    SettingsOptionRow(
                        icon = Icons.Default.Share,
                        title = "Quick Export & Share All Data (CSV)",
                        subtitle = "Share complete raw history to Excel, Sheets, or Email",
                        trailingContent = {
                            Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        onClick = {
                            viewModel.exportToCsv(context) { _, msg ->
                                actionFeedbackMessage = msg
                            }
                        }
                    )

                    SettingsDivider()

                    // Load Realistic Demo Sample Data
                    SettingsOptionRow(
                        icon = Icons.Default.Science,
                        title = "Load Realistic Demo Transactions",
                        subtitle = "Adds 8 diverse sample spends (groceries, coffee, fuel, dinner)",
                        trailingContent = {
                            Text("Populate", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        },
                        onClick = { showLoadSampleDataConfirmDialog = true }
                    )

                    SettingsDivider()

                    // Reset Category Budgets
                    SettingsOptionRow(
                        icon = Icons.Default.Refresh,
                        title = "Reset Category Budgets to Default",
                        subtitle = "Rebalances 50/30/20 standard percentages based on your target",
                        trailingContent = {
                            Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        onClick = { showResetBudgetsConfirmDialog = true }
                    )

                    SettingsDivider()

                    // Fresh Start / Clear All Data
                    SettingsOptionRow(
                        icon = Icons.Default.DeleteSweep,
                        title = "Clear All Transactions (Fresh Start)",
                        subtitle = "Permanently wipe all logged transactions to 0",
                        trailingContent = {
                            Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = RoseExpense)
                        },
                        onClick = { showClearDataConfirmDialog = true },
                        titleColor = RoseExpense
                    )

                    SettingsDivider()

                    // About Us & Developer Info
                    SettingsOptionRow(
                        icon = Icons.Default.Info,
                        title = "About PaisaWise & Developer",
                        subtitle = "Meet creator Kevin Umrigar, architecture & app specs",
                        trailingContent = {
                            Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                        onClick = onOpenAboutUs
                    )
                }
            }
        }

        // Section: Biometric & Touch-to-Unlock Security
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("biometric_security_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = "Biometric Security",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Biometric & App Lock",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Fingerprint, Face Unlock & Device PIN lock",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Biometric Lock Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Require Biometric to Open App",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Locks the app whenever you switch away or reopen it to protect financial statements.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isBiometricLockEnabled,
                            onCheckedChange = { isChecked ->
                                if (isChecked) {
                                    val activity = context as? FragmentActivity
                                    if (activity != null) {
                                        BiometricAuthManager.authenticate(
                                            activity = activity,
                                            title = "Enable Biometric App Lock",
                                            subtitle = "Confirm your fingerprint or screen lock to enable"
                                        ) { result ->
                                            when (result) {
                                                is BiometricAuthResult.Success -> {
                                                    viewModel.setBiometricLockEnabled(true)
                                                    actionFeedbackMessage = "Biometric lock activated successfully"
                                                }
                                                is BiometricAuthResult.Error -> {
                                                    actionFeedbackMessage = "Biometric verification failed: ${result.errString}"
                                                }
                                                is BiometricAuthResult.Failed -> {
                                                    actionFeedbackMessage = "Biometric authentication not recognized"
                                                }
                                                is BiometricAuthResult.Cancelled -> {
                                                    actionFeedbackMessage = "Biometric setup cancelled"
                                                }
                                            }
                                        }
                                    } else {
                                        viewModel.setBiometricLockEnabled(true)
                                    }
                                } else {
                                    viewModel.setBiometricLockEnabled(false)
                                    actionFeedbackMessage = "Biometric lock disabled"
                                }
                            },
                            modifier = Modifier.testTag("biometric_lock_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Hardware capability and test button
                    val availability = remember { BiometricAuthManager.checkAvailability(context) }
                    val availabilityText = when (availability) {
                        BiometricAvailability.AVAILABLE -> "Hardware Sensor Ready & Enrolled"
                        BiometricAvailability.NOT_ENROLLED -> "No Biometrics Enrolled on Device"
                        BiometricAvailability.NO_HARDWARE -> "No Biometric Hardware Detected"
                        BiometricAvailability.UNAVAILABLE -> "Sensor Currently Unavailable"
                    }
                    val isSensorReady = availability == BiometricAvailability.AVAILABLE

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Device Sensor Status",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = availabilityText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSensorReady) Emerald500 else AmberCash
                                )
                            }

                            FilledTonalButton(
                                onClick = {
                                    val activity = context as? FragmentActivity
                                    if (activity != null) {
                                        BiometricAuthManager.authenticate(
                                            activity = activity,
                                            title = "Test Biometric Sensor",
                                            subtitle = "Touch sensor to test instant unlock response"
                                        ) { result ->
                                            when (result) {
                                                is BiometricAuthResult.Success -> {
                                                    actionFeedbackMessage = "Touch sensor verified: Authentication successful!"
                                                }
                                                is BiometricAuthResult.Error -> {
                                                    actionFeedbackMessage = "Sensor test: ${result.errString}"
                                                }
                                                is BiometricAuthResult.Failed -> {
                                                    actionFeedbackMessage = "Biometric not recognized. Please try again."
                                                }
                                                is BiometricAuthResult.Cancelled -> {
                                                    actionFeedbackMessage = "Sensor test dismissed"
                                                }
                                            }
                                        }
                                    } else {
                                        actionFeedbackMessage = "Activity context not available for prompt"
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("test_biometric_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Test Touch", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Section 8: Privacy & Security Badge
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "100% On-Device & Private",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Your transactions, budgets, and payment notifications are stored exclusively in your device's internal SQLite database with zero cloud telemetry.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(60.dp))
        }
    }

    // UPI ID Configuration Dialog for Split Bills
    if (showUpiIdDialog) {
        var upiInput by remember { mutableStateOf(userUpiId) }
        AlertDialog(
            onDismissRequest = { showUpiIdDialog = false },
            title = {
                Text("Your UPI ID for Split Payments", fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(
                        text = "Enter your personal Virtual Payment Address (VPA) so friends can pay you directly via QR code or UPI link.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = upiInput,
                        onValueChange = { upiInput = it },
                        label = { Text("UPI ID (e.g. name@okhdfcbank)") },
                        placeholder = { Text("username@upi") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setUserUpiId(upiInput)
                        showUpiIdDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpiIdDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Edit Profile & Financial Goals Bottom Sheet
    if (showProfileDialog) {
        val userEmail by viewModel.userEmail.collectAsStateWithLifecycle()
        val userPhone by viewModel.userPhone.collectAsStateWithLifecycle()
        val userBio by viewModel.userBio.collectAsStateWithLifecycle()
        val roleBudgetSnapshot by viewModel.roleBudgetSnapshot.collectAsStateWithLifecycle()
        val monthlySpend = roleBudgetSnapshot.effectiveMonthlySpend

        UserProfileSectionSheet(
            userName = userName,
            userEmail = userEmail,
            userPhone = userPhone,
            userBio = userBio,
            userPersona = userPersona,
            monthlyIncome = monthlyIncome,
            savingsTargetPercent = savingsTargetPercent,
            primaryPaymentMethod = primaryPaymentMethod,
            defaultCategory = defaultCategory,
            currencySymbol = currency,
            totalExpensesCount = allExpenses.size,
            monthlySpend = monthlySpend,
            onSaveProfile = { name, email, phone, persona, income, savingsPercent, paymentMethod, category, bio ->
                viewModel.updateUserProfile(
                    name = name,
                    email = email,
                    phone = phone,
                    persona = persona,
                    monthlyIncome = income,
                    savingsTargetPercent = savingsPercent,
                    primaryPaymentMethod = paymentMethod,
                    defaultCategory = category,
                    bio = bio
                )
            },
            onDismiss = { showProfileDialog = false }
        )
    }

    // Default Category Selector Dialog
    if (showDefaultCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showDefaultCategoryDialog = false },
            title = { Text("Default Expense Category", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    DefaultCategories.list.forEach { cat ->
                        val isSelected = defaultCategory == cat.name
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setDefaultCategory(cat.name)
                                    showDefaultCategoryDialog = false
                                }
                                .padding(vertical = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = cat.icon,
                                        contentDescription = null,
                                        tint = cat.color,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                OutlinedButton(onClick = { showDefaultCategoryDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // First Day of Week Dialog
    if (showWeekStartDialog) {
        val days = listOf("Monday", "Sunday", "Saturday")
        AlertDialog(
            onDismissRequest = { showWeekStartDialog = false },
            title = { Text("Select First Day of Week", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    days.forEach { day ->
                        val isSelected = weekStartDay == day
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setWeekStartDay(day)
                                    showWeekStartDialog = false
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = day,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                OutlinedButton(onClick = { showWeekStartDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // High Value Alert Threshold Dialog
    if (showHighValueThresholdDialog) {
        var tempThreshold by remember { mutableStateOf(highValueAlertThreshold.toInt().toString()) }
        AlertDialog(
            onDismissRequest = { showHighValueThresholdDialog = false },
            title = { Text("High-Value Expense Threshold", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = "You will be alerted whenever any logged expense exceeds this threshold.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = tempThreshold,
                        onValueChange = { tempThreshold = it.filter { char -> char.isDigit() } },
                        label = { Text("Alert Amount ($currency)") },
                        prefix = { Text(currency) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1000, 2000, 5000, 10000).forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (tempThreshold == preset.toString()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { tempThreshold = preset.toString() }
                            ) {
                                Text(
                                    text = "$currency$preset",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (tempThreshold == preset.toString()) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = tempThreshold.toDoubleOrNull() ?: 2000.0
                        viewModel.setHighValueAlert(true, parsed)
                        showHighValueThresholdDialog = false
                    }
                ) {
                    Text("Save Threshold")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showHighValueThresholdDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Edit Overall Budget Dialog
    if (showBudgetDialog) {
        var tempBudget by remember(showBudgetDialog) {
            mutableStateOf(if (overallBudget > 0) overallBudget.toInt().toString() else "25000")
        }

        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = {
                Text(
                    text = "Monthly Spending Target",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column {
                    Text(
                        text = "Set your total overall spending limit for the month across all categories.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = tempBudget,
                        onValueChange = { tempBudget = it.filter { char -> char.isDigit() } },
                        label = { Text("Monthly Budget Limit ($currency)", fontWeight = FontWeight.Bold) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(15000, 25000, 50000, 75000).forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (tempBudget == preset.toString())
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { tempBudget = preset.toString() }
                            ) {
                                Text(
                                    text = "$currency${preset / 1000}k",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (tempBudget == preset.toString())
                                        MaterialTheme.colorScheme.onPrimary
                                    else
                                        MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = tempBudget.toDoubleOrNull()
                        if (parsed != null && parsed > 0) {
                            viewModel.setOverallBudget(parsed)
                        }
                        showBudgetDialog = false
                    }
                ) {
                    Text("Update Target", fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showBudgetDialog = false }) {
                    Text("Cancel", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Currency Selector Dialog
    if (showCurrencyDialog) {
        val currencies = listOf(
            Pair("₹", "INR - Indian Rupee (₹)"),
            Pair("$", "USD - US Dollar ($)"),
            Pair("€", "EUR - Euro (€)"),
            Pair("£", "GBP - British Pound (£)"),
            Pair("¥", "JPY / CNY - Yen / Yuan (¥)"),
            Pair("C$", "CAD - Canadian Dollar (C$)"),
            Pair("A$", "AUD - Australian Dollar (A$)"),
            Pair("د.إ", "AED - UAE Dirham (د.إ)"),
            Pair("﷼", "SAR - Saudi Riyal (﷼)")
        )

        AlertDialog(
            onDismissRequest = { showCurrencyDialog = false },
            title = { Text("Select Currency", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    currencies.forEach { (sym, name) ->
                        val isSelected = currency == sym
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setCurrency(sym)
                                    showCurrencyDialog = false
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (isSelected) {
                                    Text(
                                        text = "Selected",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                OutlinedButton(onClick = { showCurrencyDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // Reminder Time Picker Dialog
    if (showTimePickerDialog) {
        val timeOptions = listOf(
            Pair(18, 0) to "6:00 PM (Early Evening)",
            Pair(20, 0) to "8:00 PM (Dinner time)",
            Pair(21, 0) to "9:00 PM (Recommended)",
            Pair(22, 0) to "10:00 PM (Night)",
            Pair(23, 0) to "11:00 PM (Before Bed)"
        )

        AlertDialog(
            onDismissRequest = { showTimePickerDialog = false },
            title = { Text("Set Cash Reminder Time", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    timeOptions.forEach { (time, label) ->
                        val isSelected = reminderTime.first == time.first && reminderTime.second == time.second
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) AmberCash.copy(alpha = 0.2f) else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateReminderSettings(
                                        enabled = true,
                                        hour = time.first,
                                        minute = time.second
                                    )
                                    showTimePickerDialog = false
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                OutlinedButton(onClick = { showTimePickerDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Load Sample Data Confirmation Dialog
    if (showLoadSampleDataConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showLoadSampleDataConfirmDialog = false },
            title = {
                Text(
                    text = "Load Realistic Demo Transactions?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This will add 8 realistic demo transactions (Coffee, Groceries, Fuel, Broadband, Dinner, Pharmacy, etc.) so you can test all charts, category breakdowns, and export reports.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.loadSampleData()
                        showLoadSampleDataConfirmDialog = false
                        actionFeedbackMessage = "Added 8 demo transactions successfully!"
                    }
                ) {
                    Text("Load Demo Spends")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showLoadSampleDataConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Clear All Data Confirmation Dialog (Fresh Start)
    if (showClearDataConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataConfirmDialog = false },
            title = {
                Text(
                    text = "Start Fresh with 0 Expenses?",
                    fontWeight = FontWeight.Bold,
                    color = RoseExpense
                )
            },
            text = {
                Text(
                    text = "This will permanently delete all current expense records from your device so you have a completely clean, fresh start. Your budgets and settings will be preserved.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllTransactions()
                        showClearDataConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseExpense)
                ) {
                    Text("Wipe All & Fresh Start")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showClearDataConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Reset Budgets Confirmation Dialog
    if (showResetBudgetsConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetBudgetsConfirmDialog = false },
            title = {
                Text(
                    text = "Reset Category Budgets?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This will restore standard category budget allocations (Food 32%, Groceries 20%, Transport 16%, Shopping 16%, Utilities 16%) based on your monthly target.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetBudgetsToDefault()
                        showResetBudgetsConfirmDialog = false
                    }
                ) {
                    Text("Reset Budgets")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showResetBudgetsConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Built-In Calculator Dialog
    if (showCalculatorDialog) {
        BuiltInCalculatorDialog(
            currencySymbol = currency,
            appRole = appRole,
            onDismiss = { showCalculatorDialog = false }
        )
    }

    if (showExportReportDialog) {
        ExportReportDialog(
            allExpenses = allExpenses,
            currencySymbol = currency,
            userName = userName,
            monthlyBudget = overallBudget,
            userBio = userBio,
            onDismiss = { showExportReportDialog = false }
        )
    }

    // Storage Diagnostics Dialog
    if (showStorageDetailsDialog) {
        val diagnostics = remember(allExpenses.size) {
            LocalDeviceStorageManager.getStorageDiagnostics(context, allExpenses.size)
        }
        AlertDialog(
            onDismissRequest = { showStorageDetailsDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Storage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Device Storage Backend", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Database Architecture", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            Text("Type: SQLite with Android Room Engine", style = MaterialTheme.typography.bodySmall)
                            Text("Database Name: paisawise.db", style = MaterialTheme.typography.bodySmall)
                            Text("Active Transactions: ${diagnostics.expenseCount}", style = MaterialTheme.typography.bodySmall)
                            Text("Database File Size: ${LocalDeviceStorageManager.formatBytes(diagnostics.databaseSizeBytes)}", style = MaterialTheme.typography.bodySmall)
                            Text("Storage Location: Internal App Sandbox (Zero Network Exposure)", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Local Backups On Device", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            if (diagnostics.availableBackups.isEmpty()) {
                                Text("No local backup files created yet. Tap 'Backup to Storage' anytime to save a JSON snapshot.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Text("Found ${diagnostics.availableBackups.size} backup snapshot(s):", style = MaterialTheme.typography.bodySmall)
                                diagnostics.availableBackups.take(3).forEach { backup ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(backup.fileName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, maxLines = 1)
                                        Text(LocalDeviceStorageManager.formatBytes(backup.sizeBytes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showStorageDetailsDialog = false }) {
                    Text("Done")
                }
            }
        )
    }
}

@Composable
private fun SettingsOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingContent: @Composable () -> Unit,
    onClick: () -> Unit,
    titleColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (titleColor != MaterialTheme.colorScheme.onSurface) titleColor else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        trailingContent()
    }
}

@Composable
private fun SettingsDivider() {
    Spacer(modifier = Modifier.height(6.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    )
    Spacer(modifier = Modifier.height(6.dp))
}

@Composable
private fun ThemeOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
