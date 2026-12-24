package com.example.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.repository.ExpenseRepository
import com.example.reminder.CashReminderManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CashReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // FIX: Reschedule daily reminder on device boot, manual clock change, or timezone change
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            CashReminderManager.rescheduleSavedReminder(context)
            return
        }

        val db = AppDatabase.getInstance(context)
        val repository = ExpenseRepository.getInstance(db)

        CoroutineScope(Dispatchers.IO).launch {
            // Check if user has already entered a cash expense today
            val hasCashExpense = repository.hasCashExpenseToday()

            // If not logged, or if forced (like test trigger), show the reminder notification
            val isForced = intent.getBooleanExtra("EXTRA_FORCE", false)
            if (!hasCashExpense || isForced) {
                showCashReminderNotification(context)
            }

            // Reschedule for next day if it was a normal alarm
            if (!isForced) {
                CashReminderManager.scheduleNextDailyReminder(context)
            }
        }
    }

    private fun showCashReminderNotification(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "paisawise_cash_reminders"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Cash Expense Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminds you to record cash expenses"
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Tap opens app with Quick Cash trigger
        val openIntent = Intent(context, MainActivity::class.java).apply {
            action = "com.example.ACTION_QUICK_CASH"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            2001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // FIX: Add Snooze (1 hour) and Dismiss action buttons to the cash reminder notification
        val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = "com.example.ACTION_SNOOZE_REMINDER"
            putExtra("EXTRA_NOTIFICATION_ID", 2001)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            2002,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = "com.example.ACTION_DISMISS_PAYMENT"
            putExtra("EXTRA_NOTIFICATION_ID", 2001)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            2003,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("💵 Spent any cash today?")
            .setContentText("Did you pay for coffee, taxi, or groceries in cash? Log it in 5 seconds!")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Cash spending has no digital trail. Tap below to log today's cash expenses before you forget!")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(
                R.mipmap.ic_launcher,
                "⚡ Quick Cash Log",
                contentPendingIntent
            )
            .addAction(
                R.mipmap.ic_launcher,
                "⏰ Snooze 1h",
                snoozePendingIntent
            )
            .addAction(
                R.mipmap.ic_launcher,
                "Dismiss",
                dismissPendingIntent
            )
            .build()

        notificationManager.notify(2001, notification)
    }
}
