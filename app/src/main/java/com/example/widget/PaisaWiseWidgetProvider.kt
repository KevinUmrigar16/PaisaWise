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

class PaisaWiseWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgetsInternal(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_UPDATE_WIDGET) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val ids = appWidgetManager.getAppWidgetIds(
                ComponentName(context, PaisaWiseWidgetProvider::class.java)
            )
            updateWidgetsInternal(context, appWidgetManager, ids)
        }
    }

    companion object {
        const val ACTION_UPDATE_WIDGET = "com.example.widget.ACTION_UPDATE_PAISAWISE_WIDGET"

        fun updateAllWidgets(context: Context) {
            val mainIntent = Intent(context, PaisaWiseWidgetProvider::class.java).apply {
                action = ACTION_UPDATE_WIDGET
            }
            context.sendBroadcast(mainIntent)

            SafeSpendWidgetProvider.updateWidgets(context)
            QuickLogWidgetProvider.updateWidgets(context)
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

                    // Calculate Today Spend
                    val todayCal = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val todayExpenses = db.expenseDao().getExpensesSince(todayCal.timeInMillis)
                    val todayTotal = todayExpenses.filter { it.type == "EXPENSE" }.sumOf { it.amount }

                    // Calculate Month Spend & Budget
                    val monthCal = Calendar.getInstance().apply {
                        set(Calendar.DAY_OF_MONTH, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val monthExpenses = db.expenseDao().getExpensesSince(monthCal.timeInMillis)
                    val monthTotal = monthExpenses.filter { it.type == "EXPENSE" }.sumOf { it.amount }

                    val budgets = db.budgetDao().getAllBudgetsSync()
                    val overallBudget = budgets.firstOrNull { it.category.equals("OVERALL", ignoreCase = true) }?.monthlyLimit ?: 25000.0
                    val remainingBudget = (overallBudget - monthTotal).coerceAtLeast(0.0)
                    val progressPercent = if (overallBudget > 0) {
                        ((monthTotal / overallBudget) * 100).toInt().coerceIn(0, 100)
                    } else 0

                    val todayFormatted = "$currency${formatter.format(todayTotal)}"
                    val budgetText = if (remainingBudget > 0) {
                        "Remaining: $currency${formatter.format(remainingBudget)} / $currency${formatter.format(overallBudget)}"
                    } else {
                        "⚠️ Budget Exceeded ($currency${formatter.format(monthTotal)})"
                    }

                    for (widgetId in appWidgetIds) {
                        val views = RemoteViews(context.packageName, R.layout.widget_paisawise)
                        views.setTextViewText(R.id.widget_today_spend, todayFormatted)
                        views.setTextViewText(R.id.widget_budget_status, budgetText)
                        views.setProgressBar(R.id.widget_budget_progress, 100, progressPercent, false)

                        // Set up Intent for Root / Card Click
                        val mainIntent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        val mainPending = PendingIntent.getActivity(
                            context,
                            0,
                            mainIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.widget_root, mainPending)

                        // Button 1: Quick Cash (+ Cash)
                        val cashIntent = Intent(context, MainActivity::class.java).apply {
                            action = "com.example.ACTION_QUICK_CASH"
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        val cashPending = PendingIntent.getActivity(
                            context,
                            101,
                            cashIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.widget_btn_cash, cashPending)

                        // Button 2: + Add Expense
                        val addIntent = Intent(context, MainActivity::class.java).apply {
                            action = "com.example.ACTION_ADD_EXPENSE"
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        val addPending = PendingIntent.getActivity(
                            context,
                            102,
                            addIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.widget_btn_add, addPending)

                        // Button 3: Calculator
                        val calcIntent = Intent(context, MainActivity::class.java).apply {
                            action = "com.example.ACTION_OPEN_CALCULATOR"
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        val calcPending = PendingIntent.getActivity(
                            context,
                            103,
                            calcIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.widget_btn_calc, calcPending)

                        appWidgetManager.updateAppWidget(widgetId, views)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}
