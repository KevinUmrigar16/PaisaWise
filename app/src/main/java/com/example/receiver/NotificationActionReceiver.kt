package com.example.receiver

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppDatabase
import com.example.data.repository.ExpenseRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val expenseId = intent.getLongExtra("EXTRA_EXPENSE_ID", -1L)
        val notificationId = intent.getIntExtra("EXTRA_NOTIFICATION_ID", 1001)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(notificationId)

        when (action) {
            "com.example.ACTION_QUICK_CATEGORIZE" -> {
                if (expenseId != -1L) {
                    val category = intent.getStringExtra("EXTRA_CATEGORY") ?: "Other"
                    val db = AppDatabase.getInstance(context)
                    val repo = ExpenseRepository.getInstance(db)

                    CoroutineScope(Dispatchers.IO).launch {
                        repo.tagExpense(expenseId, category)
                    }
                }
            }
            // FIX: Implement ACTION_DISMISS_PAYMENT to mark pending expense as TAGGED so it no longer prompts for review
            "com.example.ACTION_DISMISS_PAYMENT" -> {
                if (expenseId != -1L) {
                    val db = AppDatabase.getInstance(context)
                    val repo = ExpenseRepository.getInstance(db)
                    CoroutineScope(Dispatchers.IO).launch {
                        val existing = repo.getExpenseById(expenseId)
                        if (existing != null) {
                            repo.updateExpense(existing.copy(status = "TAGGED"))
                        }
                    }
                }
            }
            // FIX: Implement ACTION_SNOOZE_REMINDER to snooze the cash reminder notification by 60 minutes
            "com.example.ACTION_SNOOZE_REMINDER" -> {
                com.example.reminder.CashReminderManager.scheduleSnoozedReminder(context, delayMinutes = 60)
            }
        }
    }
}
