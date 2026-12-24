package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.UserSettingsManager
import com.example.data.repository.ExpenseRepository
import com.example.model.DefaultCategories
import com.example.model.DetectedPayment
import com.example.model.EmailAlertMode
import com.example.model.PaymentMethod
import com.example.parser.PaymentNotificationParser
import com.example.receiver.NotificationActionReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PaymentNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val packageName = sbn.packageName ?: return

        // Skip PaisaWise's own notifications to avoid recursion loops
        if (packageName == applicationContext.packageName) return

        // Skip ongoing notifications (e.g., persistent background processes)
        if ((sbn.notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val extras = sbn.notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: extras?.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()
            ?: sbn.notification.tickerText?.toString()

        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
        val infoText = extras?.getCharSequence(Notification.EXTRA_INFO_TEXT)?.toString()
        val textLines = extras?.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.joinToString(" ")

        val fullBody = listOfNotNull(bigText, text, textLines, subText, infoText).joinToString(" ").trim()

        // Only process notifications if the user enabled auto-expense detection
        if (!UserSettingsManager.isAutoExpenseDetectionEnabled(applicationContext)) {
            return
        }

        val smsAndBankOnly = UserSettingsManager.isReadOnlyBankSmsEnabled(applicationContext)
        val allowEmailAlerts = UserSettingsManager.isEmailAlertsEnabled(applicationContext)
        val emailAlertMode = UserSettingsManager.getEmailAlertMode(applicationContext)
        val emailMaxAmount = UserSettingsManager.getEmailAlertMaxAmount(applicationContext)
        val isEmailSource = PaymentNotificationParser.isEmailApp(packageName)

        val detectedPayment = PaymentNotificationParser.parse(
            packageName = packageName,
            title = title,
            text = fullBody,
            smsAndBankOnly = smsAndBankOnly,
            allowEmailAlerts = allowEmailAlerts,
            emailAlertMode = emailAlertMode,
            emailMaxAmount = emailMaxAmount
        )

        if (detectedPayment != null && detectedPayment.amount > 0) {
            var finalPayment = detectedPayment

            // If transaction came from Bank SMS or has a generic title / bank name,
            // check active notifications in the notification bar to extract the exact payee from UPI apps
            val isGenericMerchant = finalPayment.merchantOrPayee.isBlank() ||
                    finalPayment.merchantOrPayee.equals("UPI Payment", ignoreCase = true) ||
                    finalPayment.merchantOrPayee.contains("Payee", ignoreCase = true) ||
                    finalPayment.merchantOrPayee.contains("Bank", ignoreCase = true) ||
                    PaymentNotificationParser.isBankSenderOrHeader(finalPayment.merchantOrPayee)

            if (isGenericMerchant && finalPayment.isDebit) {
                val activeUpi = findActiveUpiPaymentForAmount(finalPayment.amount)
                if (activeUpi != null && activeUpi.merchantOrPayee.isNotBlank() &&
                    !activeUpi.merchantOrPayee.contains("Bank", ignoreCase = true)
                ) {
                    finalPayment = finalPayment.copy(
                        merchantOrPayee = activeUpi.merchantOrPayee,
                        paymentMethod = activeUpi.paymentMethod
                    )
                }
            }

            handleDetectedPayment(
                detected = finalPayment,
                deduplicateWindowMs = if (isEmailSource) {
                    EmailAlertMode.EMAIL_DEDUPLICATE_WINDOW_MS
                } else {
                    15 * 60 * 1000L
                }
            )
        }
    }

    /**
     * Inspects active notifications on the status bar to extract the recipient from UPI apps
     * (Google Pay, PhonePe, Paytm, CRED, BHIM, etc.) for the given amount.
     */
    private fun findActiveUpiPaymentForAmount(targetAmount: Double): DetectedPayment? {
        return try {
            val activeNotifs = activeNotifications ?: return null
            for (sbn in activeNotifs) {
                val pkg = sbn.packageName ?: continue
                if (pkg == applicationContext.packageName) continue
                if (PaymentNotificationParser.isUpiPaymentApp(pkg)) {
                    val extras = sbn.notification?.extras
                    val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                        ?: extras?.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()
                        ?: sbn.notification?.tickerText?.toString()
                    val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                    val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
                    val textLines = extras?.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.joinToString(" ")
                    val fullBody = listOfNotNull(bigText, text, textLines).joinToString(" ").trim()

                    val parsed = PaymentNotificationParser.parse(
                        packageName = pkg,
                        title = title,
                        text = fullBody,
                        smsAndBankOnly = false
                    )

                    if (parsed != null && Math.abs(parsed.amount - targetAmount) < 0.01) {
                        return parsed
                    }
                }
            }
            null
        } catch (e: Exception) {
            null
        }
    }

    private fun handleDetectedPayment(
        detected: DetectedPayment,
        deduplicateWindowMs: Long = 15 * 60 * 1000L
    ) {
        val context = applicationContext
        val db = AppDatabase.getInstance(context)
        val repository = ExpenseRepository.getInstance(db)

        serviceScope.launch {
            // Log to database as PENDING_REVIEW with smart cross-channel deduplication
            val result = repository.logDetectedPayment(
                detected = detected,
                deduplicateWindowMs = deduplicateWindowMs
            )

            // If it is an exact duplicate (e.g., Bank Email after SMS) and not updated, do not double-notify
            if (!result.isNew && !result.isUpdated) {
                return@launch
            }

            // Post interactive system notification
            showPaymentDetectedNotification(
                context = context,
                expenseId = result.expenseId,
                detected = detected.copy(merchantOrPayee = result.entity.title)
            )

            // Broadcast in-app event for immediate UI banner if open
            val broadcastIntent = Intent("com.example.ACTION_PAYMENT_DETECTED").apply {
                setPackage(context.packageName)
                putExtra("EXTRA_EXPENSE_ID", result.expenseId)
                putExtra("EXTRA_AMOUNT", result.entity.amount)
                putExtra("EXTRA_MERCHANT", result.entity.title)
                putExtra("EXTRA_APP_NAME", detected.paymentMethod.displayName)
                putExtra("EXTRA_IS_DEBIT", result.entity.type.equals("EXPENSE", ignoreCase = true))
                putExtra("EXTRA_TYPE", result.entity.type)
            }
            context.sendBroadcast(broadcastIntent)
        }
    }

    companion object {
        fun showPaymentDetectedNotification(
            context: Context,
            expenseId: Long,
            detected: DetectedPayment
        ) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channelId = "paisawise_detected_payments"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    channelId,
                    "Bank SMS & Payment Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Interactive notifications for bank debit and credit transactions"
                    enableVibration(true)
                }
                notificationManager.createNotificationChannel(channel)
            }

            val notificationId = (3000 + (expenseId % 1000)).toInt()

            // Main tap opens app directly on Tag dialog
            val openIntent = Intent(context, MainActivity::class.java).apply {
                action = "com.example.ACTION_TAG_EXPENSE"
                putExtra("EXTRA_EXPENSE_ID", expenseId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val formattedAmount = String.format("₹%.2f", detected.amount)

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setAutoCancel(true)
                .setContentIntent(openPendingIntent)

            if (detected.isDebit) {
                // DEBIT NOTIFICATION
                builder.setContentTitle("⚡ $formattedAmount debited via ${detected.paymentMethod.displayName}")
                    .setContentText("Paid to ${detected.merchantOrPayee}. Tap a category to tag:")
                    .setStyle(
                        NotificationCompat.BigTextStyle()
                            .bigText("Detected debit of $formattedAmount to ${detected.merchantOrPayee} via ${detected.paymentMethod.displayName}.\nQuick tag this expense with one tap:")
                    )

                // Action: Food
                val foodIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                    action = "com.example.ACTION_QUICK_CATEGORIZE"
                    putExtra("EXTRA_EXPENSE_ID", expenseId)
                    putExtra("EXTRA_CATEGORY", DefaultCategories.FOOD.name)
                    putExtra("EXTRA_NOTIFICATION_ID", notificationId)
                }
                builder.addAction(
                    R.mipmap.ic_launcher,
                    "🍔 Food",
                    PendingIntent.getBroadcast(context, notificationId + 101, foodIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                )

                // Action: Transport
                val transportIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                    action = "com.example.ACTION_QUICK_CATEGORIZE"
                    putExtra("EXTRA_EXPENSE_ID", expenseId)
                    putExtra("EXTRA_CATEGORY", DefaultCategories.TRANSPORT.name)
                    putExtra("EXTRA_NOTIFICATION_ID", notificationId)
                }
                builder.addAction(
                    R.mipmap.ic_launcher,
                    "🚗 Ride/Fuel",
                    PendingIntent.getBroadcast(context, notificationId + 102, transportIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                )

                // Action: Groceries
                val groceryIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                    action = "com.example.ACTION_QUICK_CATEGORIZE"
                    putExtra("EXTRA_EXPENSE_ID", expenseId)
                    putExtra("EXTRA_CATEGORY", DefaultCategories.GROCERIES.name)
                    putExtra("EXTRA_NOTIFICATION_ID", notificationId)
                }
                builder.addAction(
                    R.mipmap.ic_launcher,
                    "🛒 Grocery",
                    PendingIntent.getBroadcast(context, notificationId + 103, groceryIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                )
            } else {
                // CREDIT NOTIFICATION
                builder.setContentTitle("💰 $formattedAmount credited via ${detected.paymentMethod.displayName}")
                    .setContentText("Received from ${detected.merchantOrPayee}. Tap to categorize income:")
                    .setStyle(
                        NotificationCompat.BigTextStyle()
                            .bigText("Detected credit of $formattedAmount from ${detected.merchantOrPayee} via ${detected.paymentMethod.displayName}.\nCategorize this income:")
                    )

                // Action: Salary
                val salaryIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                    action = "com.example.ACTION_QUICK_CATEGORIZE"
                    putExtra("EXTRA_EXPENSE_ID", expenseId)
                    putExtra("EXTRA_CATEGORY", "Income & Salary")
                    putExtra("EXTRA_NOTIFICATION_ID", notificationId)
                }
                builder.addAction(
                    R.mipmap.ic_launcher,
                    "💼 Salary",
                    PendingIntent.getBroadcast(context, notificationId + 201, salaryIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                )

                // Action: Refund
                val refundIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                    action = "com.example.ACTION_QUICK_CATEGORIZE"
                    putExtra("EXTRA_EXPENSE_ID", expenseId)
                    putExtra("EXTRA_CATEGORY", "Refund")
                    putExtra("EXTRA_NOTIFICATION_ID", notificationId)
                }
                builder.addAction(
                    R.mipmap.ic_launcher,
                    "🔄 Refund",
                    PendingIntent.getBroadcast(context, notificationId + 202, refundIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                )

                // Action: Other Income
                val incomeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
                    action = "com.example.ACTION_QUICK_CATEGORIZE"
                    putExtra("EXTRA_EXPENSE_ID", expenseId)
                    putExtra("EXTRA_CATEGORY", "Income")
                    putExtra("EXTRA_NOTIFICATION_ID", notificationId)
                }
                builder.addAction(
                    R.mipmap.ic_launcher,
                    "💵 Income",
                    PendingIntent.getBroadcast(context, notificationId + 203, incomeIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                )
            }

            notificationManager.notify(notificationId, builder.build())
        }
    }
}
