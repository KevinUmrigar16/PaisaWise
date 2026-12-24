package com.example.data.local

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import com.example.model.PaymentMethod
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Manages local device storage operations:
 * - JSON Backup creation and restoration to device files
 * - SQLite Database file diagnostics (file size, location, table count)
 * - Safe restore and verification
 */
object LocalDeviceStorageManager {

    private const val TAG = "LocalStorageManager"
    private const val PREFS_NAME = "paisawise_local_storage_prefs"
    private const val KEY_LAST_LOCAL_BACKUP = "last_local_backup_timestamp"
    private const val BACKUP_DIR_NAME = "paisawise_backups"

    data class StorageDiagnostics(
        val databasePath: String,
        val databaseSizeBytes: Long,
        val expenseCount: Int,
        val backupDirectoryPath: String,
        val availableBackups: List<BackupFileInfo>,
        val lastBackupTimeFormatted: String
    )

    data class BackupFileInfo(
        val fileName: String,
        val filePath: String,
        val sizeBytes: Long,
        val timestamp: Long,
        val formattedDate: String
    )

    /**
     * Returns diagnostics about local on-device SQLite database and backup files.
     */
    fun getStorageDiagnostics(context: Context, expenseCount: Int): StorageDiagnostics {
        val dbFile = context.getDatabasePath("paisawise.db")
        val dbSize = if (dbFile.exists()) dbFile.length() else 0L

        val backupDir = File(context.filesDir, BACKUP_DIR_NAME)
        if (!backupDir.exists()) {
            backupDir.mkdirs()
        }

        val df = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        val backups = (backupDir.listFiles { file -> file.extension.lowercase() == "json" } ?: emptyArray())
            .sortedByDescending { it.lastModified() }
            .map { file ->
                BackupFileInfo(
                    fileName = file.name,
                    filePath = file.absolutePath,
                    sizeBytes = file.length(),
                    timestamp = file.lastModified(),
                    formattedDate = df.format(Date(file.lastModified()))
                )
            }

        val lastBackupTs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_LOCAL_BACKUP, 0L)
        val lastFormatted = if (lastBackupTs > 0) df.format(Date(lastBackupTs)) else "Never backed up"

        return StorageDiagnostics(
            databasePath = dbFile.absolutePath,
            databaseSizeBytes = dbSize,
            expenseCount = expenseCount,
            backupDirectoryPath = backupDir.absolutePath,
            availableBackups = backups,
            lastBackupTimeFormatted = lastFormatted
        )
    }

    /**
     * Creates a full JSON snapshot of all expenses and budgets directly into local internal device storage.
     */
    fun createLocalDeviceBackup(
        context: Context,
        expenses: List<ExpenseEntity>,
        budgets: List<BudgetEntity>
    ): Result<File> {
        return try {
            val backupDir = File(context.filesDir, BACKUP_DIR_NAME)
            if (!backupDir.exists()) backupDir.mkdirs()

            val timestamp = System.currentTimeMillis()
            val timeString = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestamp))
            val backupFile = File(backupDir, "PaisaWise_Backup_$timeString.json")

            val rootJson = JSONObject()
            rootJson.put("version", 1)
            rootJson.put("app", "PaisaWise")
            rootJson.put("createdAt", timestamp)
            rootJson.put("deviceDatabase", "paisawise.db")

            // Expenses array
            val expensesArray = JSONArray()
            for (exp in expenses) {
                val item = JSONObject().apply {
                    put("id", exp.id)
                    put("title", exp.title)
                    put("amount", exp.amount)
                    put("type", exp.type)
                    put("category", exp.category)
                    put("paymentMethod", exp.paymentMethod)
                    put("isCash", exp.isCash)
                    put("timestamp", exp.timestamp)
                    put("note", exp.note)
                    put("isAutoDetected", exp.isAutoDetected)
                    put("status", exp.status)
                    put("tags", exp.tags)
                    put("isReimbursement", exp.isReimbursement)
                    if (exp.linkedExpenseId != null) {
                        put("linkedExpenseId", exp.linkedExpenseId)
                    }
                    put("creditScope", exp.creditScope)
                }
                expensesArray.put(item)
            }
            rootJson.put("expenses", expensesArray)

            // Budgets array
            val budgetsArray = JSONArray()
            for (b in budgets) {
                val bItem = JSONObject().apply {
                    put("category", b.category)
                    put("monthlyLimit", b.monthlyLimit)
                    put("monthYear", b.monthYear)
                }
                budgetsArray.put(bItem)
            }
            rootJson.put("budgets", budgetsArray)

            FileOutputStream(backupFile).use { fos ->
                fos.write(rootJson.toString(2).toByteArray(Charsets.UTF_8))
            }

            // Record timestamp in shared prefs
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_LAST_LOCAL_BACKUP, timestamp)
                .apply()

            Result.success(backupFile)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create local device backup: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Reads a local backup file or Uri and returns the parsed ExpenseEntities and BudgetEntities.
     */
    fun parseBackupFile(
        context: Context,
        uri: Uri
    ): Result<Pair<List<ExpenseEntity>, List<BudgetEntity>>> {
        return try {
            val stringBuilder = StringBuilder()
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
                    var line = reader.readLine()
                    while (line != null) {
                        stringBuilder.append(line)
                        line = reader.readLine()
                    }
                }
            } ?: return Result.failure(Exception("Unable to open input stream for backup file"))

            val jsonString = stringBuilder.toString()
            val root = JSONObject(jsonString)

            val expensesList = mutableListOf<ExpenseEntity>()
            if (root.has("expenses")) {
                val array = root.getJSONArray("expenses")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    expensesList.add(
                        ExpenseEntity(
                            id = if (obj.has("id")) obj.getLong("id") else 0L,
                            title = obj.optString("title", "Expense"),
                            amount = obj.optDouble("amount", 0.0),
                            type = obj.optString("type", "EXPENSE"),
                            category = obj.optString("category", "Other"),
                            paymentMethod = obj.optString("paymentMethod", PaymentMethod.OTHER_DIGITAL.name),
                            isCash = obj.optBoolean("isCash", false),
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                            note = obj.optString("note", ""),
                            isAutoDetected = obj.optBoolean("isAutoDetected", false),
                            status = obj.optString("status", "TAGGED"),
                            tags = obj.optString("tags", ""),
                            isReimbursement = obj.optBoolean("isReimbursement", false),
                            linkedExpenseId = if (obj.has("linkedExpenseId") && !obj.isNull("linkedExpenseId")) obj.getLong("linkedExpenseId") else null,
                            creditScope = obj.optString("creditScope", com.example.model.CreditScope.LIVE_CASHFLOW)
                        )
                    )
                }
            }

            val budgetsList = mutableListOf<BudgetEntity>()
            if (root.has("budgets")) {
                val array = root.getJSONArray("budgets")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    budgetsList.add(
                        BudgetEntity(
                            category = obj.optString("category", "Other"),
                            monthlyLimit = if (obj.has("monthlyLimit")) obj.getDouble("monthlyLimit") else obj.optDouble("allocatedAmount", 5000.0),
                            monthYear = obj.optString("monthYear", "")
                        )
                    )
                }
            }

            Result.success(Pair(expensesList, budgetsList))
        } catch (e: Exception) {
            Log.e(TAG, "Failed to restore backup: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Generates a sharable Uri for exporting the backup file to device downloads or external drives.
     */
    fun getShareableUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun formatBytes(bytes: Long): String {
        return when {
            bytes >= 1024 * 1024 -> String.format(Locale.US, "%.2f MB", bytes.toDouble() / (1024 * 1024))
            bytes >= 1024 -> String.format(Locale.US, "%.1f KB", bytes.toDouble() / 1024)
            else -> "$bytes bytes"
        }
    }
}
