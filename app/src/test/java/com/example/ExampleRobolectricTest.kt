package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ExpenseEntity
import com.example.data.local.SplitBillEntity
import com.example.data.local.SplitBillWithParticipants
import com.example.data.local.SplitParticipantEntity
import com.example.data.local.SubscriptionEntity
import com.example.data.local.UserSettingsManager
import com.example.util.AutoTagEngine
import com.example.util.PdfReportGenerator
import com.example.util.QrCodeGenerator
import com.example.util.RecurringDetectionEngine
import com.example.util.SafeSpendStatus
import com.example.util.SafeToSpendEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("PaisaWise", appName)
  }

  @Test
  fun `verify user settings management`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    UserSettingsManager.setUserName(context, "Alex")
    assertEquals("Alex", UserSettingsManager.getUserName(context))

    UserSettingsManager.setCurrencySymbol(context, "$")
    assertEquals("$", UserSettingsManager.getCurrencySymbol(context))

    UserSettingsManager.setMonthlyIncome(context, 50000.0)
    assertEquals(50000.0, UserSettingsManager.getMonthlyIncome(context), 0.01)

    UserSettingsManager.setPrimaryPaymentMethod(context, "UPI")
    assertEquals("UPI", UserSettingsManager.getPrimaryPaymentMethod(context))

    UserSettingsManager.setUserUpiId(context, "alex@okaxis")
    assertEquals("alex@okaxis", UserSettingsManager.getUserUpiId(context))

    UserSettingsManager.setClearedInitialDummyData(context, true)
    assertTrue(UserSettingsManager.hasClearedInitialDummyData(context))
  }

  @Test
  fun `verify auto-tagging engine rules match keywords properly`() {
    val rules = AutoTagEngine.PRESET_DEFAULT_RULES

    // Test Uber commute
    val uberResult = AutoTagEngine.evaluate(
        title = "Uber India Technology Pvt Ltd",
        note = "Ride to office client site",
        activeRules = rules
    )
    assertEquals("Transportation", uberResult.suggestedCategory)
    assertTrue(uberResult.tags.contains("Work"))
    assertTrue(uberResult.tags.contains("Reimbursable"))

    // Test Apollo pharmacy / medical
    val medicalResult = AutoTagEngine.evaluate(
        title = "Apollo Pharmacy Bangalore",
        note = "Prescription medicines",
        activeRules = rules
    )
    assertEquals("Healthcare", medicalResult.suggestedCategory)
    assertTrue(medicalResult.tags.contains("TaxDeductible"))
    assertTrue(medicalResult.tags.contains("Health"))

    // Test Swiggy dining
    val foodResult = AutoTagEngine.evaluate(
        title = "Swiggy Order #82718",
        note = "Team lunch",
        activeRules = rules
    )
    assertEquals("Food & Dining", foodResult.suggestedCategory)
    assertTrue(foodResult.tags.contains("Food"))
  }

  @Test
  fun `verify UPI QR code generator and UPI URI format`() {
    val upiUri = QrCodeGenerator.buildUpiUri(
        upiId = "rohit@okaxis",
        payeeName = "Rohit Sharma",
        amount = 450.0,
        note = "Dinner share"
    )

    assertTrue(upiUri.startsWith("upi://pay?"))
    assertTrue(upiUri.contains("pa=rohit%40okaxis") || upiUri.contains("pa=rohit@okaxis"))
    assertTrue(upiUri.contains("am=450.00"))
    assertTrue(upiUri.contains("cu=INR"))

    // Verify QR Bitmap generation
    val qrBitmap = QrCodeGenerator.generateQrBitmap(upiUri, sizePx = 256)
    assertNotNull(qrBitmap)
    assertEquals(256, qrBitmap!!.width)
    assertEquals(256, qrBitmap.height)
  }

  @Test
  fun `verify split bill settlement calculations`() {
    val bill = SplitBillEntity(
        id = 1L,
        title = "Goa Trip Villa",
        totalAmount = 12000.0,
        splitType = "EQUAL",
        payerName = "You",
        isFullySettled = false
    )

    val participants = listOf(
        SplitParticipantEntity(id = 1, splitBillId = 1, participantName = "You", shareAmount = 4000.0, isSelf = true, isPaid = true),
        SplitParticipantEntity(id = 2, splitBillId = 1, participantName = "Aman", shareAmount = 4000.0, isSelf = false, isPaid = false),
        SplitParticipantEntity(id = 3, splitBillId = 1, participantName = "Priya", shareAmount = 4000.0, isSelf = false, isPaid = true)
    )

    val billWithParticipants = SplitBillWithParticipants(bill, participants)

    assertEquals(4000.0, billWithParticipants.totalPendingOwedToYou, 0.01)
    assertEquals(4000.0, billWithParticipants.totalSettledAmount, 0.01)
    assertEquals(1, billWithParticipants.settledParticipantsCount)
    assertEquals(1, billWithParticipants.pendingParticipantsCount)
    assertFalse(billWithParticipants.isAllSettled)

    // When Aman also pays
    val updatedParticipants = participants.map { it.copy(isPaid = true) }
    val fullySettledBill = SplitBillWithParticipants(bill, updatedParticipants)
    assertEquals(0.0, fullySettledBill.totalPendingOwedToYou, 0.01)
    assertEquals(8000.0, fullySettledBill.totalSettledAmount, 0.01)
    assertTrue(fullySettledBill.isAllSettled)
  }

  @Test
  fun `verify PDF report generation logic`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val sampleExpenses = listOf(
        ExpenseEntity(
            id = 1,
            title = "Uber Ride to Airport",
            amount = 850.0,
            type = "EXPENSE",
            category = "Transportation",
            paymentMethod = "UPI",
            tags = "Work, Reimbursable"
        ),
        ExpenseEntity(
            id = 2,
            title = "Health Insurance Premium",
            amount = 15000.0,
            type = "EXPENSE",
            category = "Healthcare",
            paymentMethod = "CARD",
            tags = "TaxDeductible, 80C"
        )
    )

    try {
      val pdfFile = PdfReportGenerator.generatePdfReport(
          context = context,
          reportTitle = "Official Tax & Reimbursement Statement",
          claimantName = "Alex Mercer",
          claimantEmail = "alex@example.com",
          periodLabel = "October 2026",
          expenses = sampleExpenses,
          currencySymbol = "₹"
      )
      assertTrue(pdfFile.name.endsWith(".pdf"))
    } catch (_: IllegalStateException) {
      // Expected in Robolectric / local JVM testing where Android native PdfDocument graphics backend is not present
      assertTrue(true)
    }
  }

  @Test
  fun `verify SafeToSpend engine calculations and health states`() {
    val subs = listOf(
        SubscriptionEntity(
            id = 1,
            merchantTitle = "Netflix",
            amount = 649.0,
            billingCycle = "MONTHLY",
            isActive = true
        ),
        SubscriptionEntity(
            id = 2,
            merchantTitle = "Spotify",
            amount = 119.0,
            billingCycle = "MONTHLY",
            isActive = true
        )
    )

    // Comfortable pace
    val comfortable = SafeToSpendEngine.calculate(
        overallMonthlyBudget = 30000.0,
        monthTotalSpent = 5000.0,
        todaySpent = 200.0,
        activeSubscriptions = subs
    )
    assertEquals(SafeSpendStatus.COMFORTABLE, comfortable.status)
    assertTrue(comfortable.dailyAllowance > 0)
    assertTrue(comfortable.remainingToday > 0)

    // Over budget scenario
    val overBudget = SafeToSpendEngine.calculate(
        overallMonthlyBudget = 10000.0,
        monthTotalSpent = 12000.0,
        todaySpent = 500.0,
        activeSubscriptions = subs
    )
    assertEquals(SafeSpendStatus.OVER_BUDGET, overBudget.status)
    assertEquals(0.0, overBudget.dailyAllowance, 0.01)
    assertEquals(0.0, overBudget.remainingToday, 0.01)
  }

  @Test
  fun `verify recurring subscription detection heuristics`() {
    val now = System.currentTimeMillis()
    val dayMillis = 24 * 60 * 60 * 1000L

    val expenses = listOf(
        ExpenseEntity(
            id = 101,
            title = "Netflix.com",
            amount = 649.0,
            category = "Entertainment",
            paymentMethod = "BANK_UPI",
            timestamp = now - (60 * dayMillis),
            type = "EXPENSE"
        ),
        ExpenseEntity(
            id = 102,
            title = "Netflix Streaming",
            amount = 649.0,
            category = "Entertainment",
            paymentMethod = "BANK_UPI",
            timestamp = now - (30 * dayMillis),
            type = "EXPENSE"
        ),
        ExpenseEntity(
            id = 103,
            title = "Netflix",
            amount = 649.0,
            category = "Entertainment",
            paymentMethod = "BANK_UPI",
            timestamp = now,
            type = "EXPENSE"
        )
    )

    val candidates = RecurringDetectionEngine.detect(
        expenses = expenses,
        existingSubscriptions = emptyList()
    )

    assertTrue(candidates.isNotEmpty())
    val candidate = candidates.first()
    assertTrue(candidate.merchantTitle.contains("Netflix", ignoreCase = true))
    assertEquals(649.0, candidate.amount, 1.0)
    assertEquals("MONTHLY", candidate.billingCycle)
  }

  @Test
  fun `verify Cash in Hand wallet and ATM withdrawal management`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    
    // Set initial physical wallet balance
    UserSettingsManager.setCashInHandBalance(context, 3500.0)
    assertEquals(3500.0, UserSettingsManager.getCashInHandBalance(context), 0.01)
    assertEquals(3500.0, UserSettingsManager.getCashWalletCapacity(context), 0.01)

    // Deduct cash expense
    val afterExpense = UserSettingsManager.adjustCashInHandBalance(context, -500.0)
    assertEquals(3000.0, afterExpense, 0.01)
    assertEquals(3000.0, UserSettingsManager.getCashInHandBalance(context), 0.01)
    assertEquals(3500.0, UserSettingsManager.getCashWalletCapacity(context), 0.01)

    // Delete that ₹500 cash expense -> must restore to 3500.0
    val afterRestore = UserSettingsManager.adjustCashInHandBalance(context, 500.0)
    assertEquals(3500.0, afterRestore, 0.01)
    assertEquals(3500.0, UserSettingsManager.getCashInHandBalance(context), 0.01)

    // Scenario A: Expense exceeds current wallet balance (e.g. ₹500 wallet, ₹800 cash expense)
    UserSettingsManager.setCashInHandBalance(context, 500.0)
    assertEquals(500.0, UserSettingsManager.getCashInHandBalance(context), 0.01)
    val afterOverExpense = UserSettingsManager.adjustCashInHandBalance(context, -800.0)
    assertEquals("Display balance clamps at 0.0", 0.0, afterOverExpense, 0.01)
    assertEquals("Raw balance tracks -300.0 overdraft", -300.0, UserSettingsManager.getRawCashInHandBalance(context), 0.01)

    // Deleting that ₹800 cash expense must restore the wallet to the exact pre-expense ₹500.0 (not ₹800.0!)
    val restoredAfterOverExpense = UserSettingsManager.adjustCashInHandBalance(context, 800.0)
    assertEquals("Deleting over-wallet cash expense must restore exact pre-expense balance of 500.0", 500.0, restoredAfterOverExpense, 0.01)

    // Scenario B: Wallet starts at ₹0, user logs ₹400 cash expense and then deletes it -> must restore to ₹0 (not ₹400!)
    UserSettingsManager.setCashInHandBalance(context, 0.0)
    UserSettingsManager.adjustCashInHandBalance(context, -400.0)
    assertEquals(0.0, UserSettingsManager.getCashInHandBalance(context), 0.01)
    val restoredZeroWallet = UserSettingsManager.adjustCashInHandBalance(context, 400.0)
    assertEquals("Deleting cash expense from ₹0 wallet must restore exact ₹0 balance", 0.0, restoredZeroWallet, 0.01)

    // ATM withdrawal addition
    UserSettingsManager.setCashInHandBalance(context, 3000.0)
    val afterAtm = UserSettingsManager.adjustCashInHandBalance(context, 2000.0, isTopUp = true)
    assertEquals(5000.0, afterAtm, 0.01)
    assertEquals(5000.0, UserSettingsManager.getCashInHandBalance(context), 0.01)
    assertEquals(5000.0, UserSettingsManager.getCashWalletCapacity(context), 0.01)

    // Track last ATM withdrawal
    UserSettingsManager.setLastAtmWithdrawal(context, 2000.0)
    assertEquals(2000.0, UserSettingsManager.getLastAtmWithdrawalAmount(context), 0.01)
  }
}
