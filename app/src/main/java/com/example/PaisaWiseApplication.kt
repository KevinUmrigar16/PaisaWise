package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.data.local.AppDatabase
import com.example.data.local.UserSettingsManager
import com.example.data.repository.ExpenseRepository
import com.example.reminder.CashReminderManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PaisaWiseApplication : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var repository: ExpenseRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        repository = ExpenseRepository.getInstance(database)

        createNotificationChannels()

        // Initialize default budgets, auto-tag rules, and cash reminder schedule off the main thread
        CoroutineScope(Dispatchers.IO).launch {
            try {
                repository.initDefaultBudgetsIfEmpty()
                repository.initDefaultRulesIfEmpty()
                if (CashReminderManager.isReminderEnabled(this@PaisaWiseApplication)) {
                    CashReminderManager.rescheduleSavedReminder(this@PaisaWiseApplication)
                }
            } catch (e: Exception) {
                android.util.Log.e("PaisaWiseApplication", "Startup background init error: ${e.message}")
            }
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(NotificationManager::class.java)

            // Detected Payments Channel
            val paymentChannel = NotificationChannel(
                "paisawise_detected_payments",
                "Payment App Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Instant notifications to tag expenses when payment apps are used"
                enableVibration(true)
            }

            // Cash Reminder Channel
            val reminderChannel = NotificationChannel(
                "paisawise_cash_reminders",
                "Cash Expense Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminders to log cash expenses"
                enableVibration(true)
            }

            notificationManager?.createNotificationChannel(paymentChannel)
            notificationManager?.createNotificationChannel(reminderChannel)
        }
    }
}
