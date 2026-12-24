package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.data.local.AppDatabase
import com.example.data.local.UserSettingsManager
import com.example.data.repository.ExpenseRepository
import com.example.parser.PaymentNotificationParser
import com.example.service.PaymentNotificationListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        if (!UserSettingsManager.isAutoExpenseDetectionEnabled(context)) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val sender = messages.firstOrNull()?.originatingAddress ?: return
        val fullBody = messages.joinToString("") { it.messageBody ?: "" }.trim()
        if (fullBody.isBlank()) return

        val smsAndBankOnly = UserSettingsManager.isReadOnlyBankSmsEnabled(context)

        val detected = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = sender,
            text = fullBody,
            smsAndBankOnly = smsAndBankOnly
        ) ?: return

        if (detected.amount <= 0.0) return

        val pendingResult = goAsync()
        val scope = CoroutineScope(Dispatchers.IO)
        scope.launch {
            try {
                val db = AppDatabase.getInstance(context)
                val repository = ExpenseRepository.getInstance(db)
                val result = repository.logDetectedPayment(detected)

                if (result.isNew || result.isUpdated) {
                    PaymentNotificationListenerService.showPaymentDetectedNotification(
                        context = context,
                        expenseId = result.expenseId,
                        detected = detected.copy(merchantOrPayee = result.entity.title)
                    )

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
            } catch (e: Exception) {
                // Ignore transient errors
            } finally {
                pendingResult.finish()
            }
        }
    }
}
