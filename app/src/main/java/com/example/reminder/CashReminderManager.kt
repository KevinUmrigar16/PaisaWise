package com.example.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.receiver.CashReminderReceiver
import java.util.Calendar

object CashReminderManager {

    private const val PREFS_NAME = "paisawise_reminder_prefs"
    private const val KEY_ENABLED = "cash_reminder_enabled"
    private const val KEY_HOUR = "cash_reminder_hour"
    private const val KEY_MINUTE = "cash_reminder_minute"

    fun isReminderEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_ENABLED, true) // Default enabled
    }

    fun getReminderTime(context: Context): Pair<Int, Int> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hour = prefs.getInt(KEY_HOUR, 21) // Default 9:00 PM
        val minute = prefs.getInt(KEY_MINUTE, 0)
        return Pair(hour, minute)
    }

    fun saveReminderSettings(context: Context, enabled: Boolean, hour: Int, minute: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_ENABLED, enabled)
            .putInt(KEY_HOUR, hour)
            .putInt(KEY_MINUTE, minute)
            .apply()

        if (enabled) {
            scheduleNextDailyReminder(context, hour, minute)
        } else {
            cancelReminder(context)
        }
    }

    fun rescheduleSavedReminder(context: Context) {
        if (isReminderEnabled(context)) {
            val (hour, minute) = getReminderTime(context)
            scheduleNextDailyReminder(context, hour, minute)
        }
    }

    fun scheduleNextDailyReminder(
        context: Context,
        hour: Int = getReminderTime(context).first,
        minute: Int = getReminderTime(context).second
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val intent = Intent(context, CashReminderReceiver::class.java).apply {
            action = "com.example.ACTION_CASH_REMINDER"
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            3001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                // If today's time has already passed, schedule for tomorrow
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            // In case exact alarm permission is restricted on newer OS versions, fallback to inexact
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent
            )
        }
    }

    fun cancelReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, CashReminderReceiver::class.java).apply {
            action = "com.example.ACTION_CASH_REMINDER"
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            3001,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
        }
    }

    fun triggerTestReminder(context: Context) {
        val intent = Intent(context, CashReminderReceiver::class.java).apply {
            action = "com.example.ACTION_CASH_REMINDER"
            putExtra("EXTRA_FORCE", true)
        }
        context.sendBroadcast(intent)
    }

    // FIX: Support snoozing a cash expense reminder notification for a configurable delay (default 60 minutes)
    fun scheduleSnoozedReminder(context: Context, delayMinutes: Int = 60) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, CashReminderReceiver::class.java).apply {
            action = "com.example.ACTION_CASH_REMINDER"
            putExtra("EXTRA_FORCE", true)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            3002,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAtMillis = System.currentTimeMillis() + delayMinutes * 60_000L
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }
}
