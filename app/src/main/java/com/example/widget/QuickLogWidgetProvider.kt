package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.UserSettingsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

/**
 * Obsidian Dark Glass 1-Tap Quick Logger Widget (4x1 Bar).
 * Instant launcher shortcuts for logging cash, adding expenses, or opening the calculator.
 */
class QuickLogWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgetsInternal(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_UPDATE_QUICK_LOG || intent.action == PaisaWiseWidgetProvider.ACTION_UPDATE_WIDGET) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val ids = appWidgetManager.getAppWidgetIds(
                ComponentName(context, QuickLogWidgetProvider::class.java)
            )
            updateWidgetsInternal(context, appWidgetManager, ids)
        }
    }

    companion object {
        const val ACTION_UPDATE_QUICK_LOG = "com.example.widget.ACTION_UPDATE_QUICK_LOG_WIDGET"

        fun updateWidgets(context: Context) {
            val intent = Intent(context, QuickLogWidgetProvider::class.java).apply {
                action = ACTION_UPDATE_QUICK_LOG
            }
            context.sendBroadcast(intent)
        }

        private fun updateWidgetsInternal(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            if (appWidgetIds.isEmpty()) return

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = AppDatabase.getInstance(context)
                    val currency = UserSettingsManager.getCurrencySymbol(context)
                    val formatter = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
                        maximumFractionDigits = 0
                    }

                    val now = Calendar.getInstance()
                    val todayCal = (now.clone() as Calendar).apply {
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val todayExpenses = db.expenseDao().getExpensesSince(todayCal.timeInMillis)
                    val todayTotal = todayExpenses.filter { it.type == "EXPENSE" }.sumOf { it.amount }
                    val todayFormatted = "$currency${formatter.format(todayTotal)}"

                    for (widgetId in appWidgetIds) {
                        val views = RemoteViews(context.packageName, R.layout.widget_quick_log)
                        views.setTextViewText(R.id.widget_quick_today_spend, todayFormatted)

                        // 1. Open App from Summary Area
                        val openAppIntent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        val openPending = PendingIntent.getActivity(
                            context,
                            widgetId * 10 + 1,
                            openAppIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.widget_quick_summary_area, openPending)

                        // 2. 1-Tap Cash
                        val cashIntent = Intent(context, MainActivity::class.java).apply {
                            action = "com.example.ACTION_QUICK_CASH"
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        val cashPending = PendingIntent.getActivity(
                            context,
                            widgetId * 10 + 2,
                            cashIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.widget_quick_btn_cash, cashPending)

                        // 3. 1-Tap Expense
                        val expenseIntent = Intent(context, MainActivity::class.java).apply {
                            action = "com.example.ACTION_ADD_EXPENSE"
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        val expensePending = PendingIntent.getActivity(
                            context,
                            widgetId * 10 + 3,
                            expenseIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.widget_quick_btn_expense, expensePending)

                        // 4. 1-Tap Calculator
                        val calcIntent = Intent(context, MainActivity::class.java).apply {
                            action = "com.example.ACTION_OPEN_CALCULATOR"
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        val calcPending = PendingIntent.getActivity(
                            context,
                            widgetId * 10 + 4,
                            calcIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.widget_quick_btn_calc, calcPending)

                        appWidgetManager.updateAppWidget(widgetId, views)
                    }
                } catch (e: Exception) {
                    android.util.Log.e("QuickLogWidget", "Error updating widget", e)
                }
            }
        }
    }
}
