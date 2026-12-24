package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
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
import kotlin.math.max

/**
 * Obsidian Dark Glass Safe-to-Spend Widget.
 * Computes live daily safe spending allocation, pace beacon, and today's expenditure.
 */
class SafeSpendWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgetsInternal(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_UPDATE_SAFE_SPEND || intent.action == PaisaWiseWidgetProvider.ACTION_UPDATE_WIDGET) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val ids = appWidgetManager.getAppWidgetIds(
                ComponentName(context, SafeSpendWidgetProvider::class.java)
            )
            updateWidgetsInternal(context, appWidgetManager, ids)
        }
    }

    companion object {
        const val ACTION_UPDATE_SAFE_SPEND = "com.example.widget.ACTION_UPDATE_SAFE_SPEND_WIDGET"

        fun updateWidgets(context: Context) {
            val intent = Intent(context, SafeSpendWidgetProvider::class.java).apply {
                action = ACTION_UPDATE_SAFE_SPEND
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

                    // Start of Today
                    val todayCal = (now.clone() as Calendar).apply {
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val todayExpenses = db.expenseDao().getExpensesSince(todayCal.timeInMillis)
                    val todayTotal = todayExpenses.filter { it.type == "EXPENSE" }.sumOf { it.amount }

                    // Start of Month
                    val monthCal = (now.clone() as Calendar).apply {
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

                    val daysInMonth = now.getActualMaximum(Calendar.DAY_OF_MONTH)
                    val currentDay = now.get(Calendar.DAY_OF_MONTH)
                    val daysRemaining = max(1, daysInMonth - currentDay + 1)

                    val remainingBudget = max(0.0, overallBudget - monthTotal)
                    val dailySafeSpend = if (daysRemaining > 0) remainingBudget / daysRemaining else 0.0

                    val safeSpendFormatted = "$currency${formatter.format(dailySafeSpend)}"
                    val todaySpendFormatted = "$currency${formatter.format(todayTotal)}"

                    // Determine Spending Pace
                    val (paceText, paceColor) = when {
                        todayTotal > dailySafeSpend && dailySafeSpend > 0 -> {
                            "● Limit Exceeded" to Color.parseColor("#F87171") // Red
                        }
                        todayTotal > (dailySafeSpend * 0.7) -> {
                            "● Moderate Pace" to Color.parseColor("#FBBF24") // Amber
                        }
                        else -> {
                            "● Comfortable" to Color.parseColor("#34D399") // Emerald
                        }
                    }

                    val progressPercent = if (dailySafeSpend > 0) {
                        ((todayTotal / dailySafeSpend) * 100).toInt().coerceIn(0, 100)
                    } else 0

                    val subText = "Spent: $todaySpendFormatted · $daysRemaining days left"

                    for (widgetId in appWidgetIds) {
                        val views = RemoteViews(context.packageName, R.layout.widget_safe_spend)
                        views.setTextViewText(R.id.widget_safe_amount, safeSpendFormatted)
                        views.setTextViewText(R.id.widget_safe_subtext, subText)
                        views.setTextViewText(R.id.widget_safe_pace_badge, paceText)
                        views.setTextColor(R.id.widget_safe_pace_badge, paceColor)
                        views.setProgressBar(R.id.widget_safe_progress, 100, progressPercent, false)

                        // Intents
                        val openAppIntent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        val openAppPendingIntent = PendingIntent.getActivity(
                            context,
                            widgetId * 10 + 1,
                            openAppIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.widget_safe_spend_root, openAppPendingIntent)

                        // 1-Tap Cash
                        val cashIntent = Intent(context, MainActivity::class.java).apply {
                            action = "com.example.ACTION_QUICK_CASH"
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        val cashPendingIntent = PendingIntent.getActivity(
                            context,
                            widgetId * 10 + 2,
                            cashIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.widget_btn_safe_cash, cashPendingIntent)

                        // 1-Tap Add Expense
                        val addIntent = Intent(context, MainActivity::class.java).apply {
                            action = "com.example.ACTION_ADD_EXPENSE"
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        }
                        val addPendingIntent = PendingIntent.getActivity(
                            context,
                            widgetId * 10 + 3,
                            addIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.widget_btn_safe_add, addPendingIntent)

                        appWidgetManager.updateAppWidget(widgetId, views)
                    }
                } catch (e: Exception) {
                    android.util.Log.e("SafeSpendWidget", "Error updating widget", e)
                }
            }
        }
    }
}
