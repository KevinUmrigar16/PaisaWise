package com.example

import com.example.model.PaymentMethod
import com.example.parser.PaymentNotificationParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentNotificationParserTest {

    @Test
    fun testGooglePayPaymentDebitWithMerchant() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.nbu.paisa.user",
            title = "Google Pay",
            text = "Paid ₹450 to Starbucks Coffee using HDFC Bank"
        )
        assertNotNull(parsed)
        assertEquals(450.0, parsed!!.amount, 0.01)
        assertEquals(PaymentMethod.GPAY, parsed.paymentMethod)
        assertEquals("Starbucks Coffee", parsed.merchantOrPayee)
        assertTrue(parsed.isDebit)
    }

    @Test
    fun testPhonePePaymentDebitWithMerchant() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.phonepe.app",
            title = "Payment Successful",
            text = "Payment of ₹150.00 to Swiggy was successful."
        )
        assertNotNull(parsed)
        assertEquals(150.0, parsed!!.amount, 0.01)
        assertEquals(PaymentMethod.PHONEPE, parsed.paymentMethod)
        assertTrue(parsed.isDebit)
        assertEquals("Swiggy", parsed.merchantOrPayee)
    }

    @Test
    fun testPaytmPaymentDebitWithMerchant() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "net.one97.paytm",
            title = "Paid ₹250 to Freshmart",
            text = "Your payment of ₹250.00 to Freshmart is complete."
        )
        assertNotNull(parsed)
        assertEquals(250.0, parsed!!.amount, 0.01)
        assertEquals(PaymentMethod.PAYTM, parsed.paymentMethod)
        assertEquals("Freshmart", parsed.merchantOrPayee)
        assertTrue(parsed.isDebit)
    }

    @Test
    fun testCredPaymentDebitWithMerchant() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "club.cred.android",
            title = "CRED",
            text = "₹1,890 paid towards Zara using CRED Pay"
        )
        assertNotNull(parsed)
        assertEquals(1890.0, parsed!!.amount, 0.01)
        assertEquals(PaymentMethod.CRED, parsed.paymentMethod)
        assertEquals("Zara", parsed.merchantOrPayee)
        assertTrue(parsed.isDebit)
    }

    @Test
    fun testBhimPaymentDebitWithMerchant() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "in.org.npci.upiapp",
            title = "BHIM",
            text = "Payment of Rs. 350 to Uber completed successfully."
        )
        assertNotNull(parsed)
        assertEquals(350.0, parsed!!.amount, 0.01)
        assertEquals("Uber", parsed.merchantOrPayee)
        assertTrue(parsed.isDebit)
    }

    @Test
    fun testEmailNotificationsIgnoredToPreventDoubleCounting() {
        // Gmail notification of bank debit should be ignored because SMS/UPI is already captured
        val parsedGmail = PaymentNotificationParser.parse(
            packageName = "com.google.android.gm",
            title = "HDFC Bank Alert: Debit Transaction",
            text = "INR 450.00 debited from your A/c XX1234 towards Starbucks Coffee"
        )
        assertNull("Gmail alerts must be ignored to prevent duplicate debits", parsedGmail)

        // Outlook notification
        val parsedOutlook = PaymentNotificationParser.parse(
            packageName = "com.microsoft.office.outlook",
            title = "Debit Alert - SBI",
            text = "Rs 250 spent on card 1234"
        )
        assertNull("Outlook alerts must be ignored to prevent duplicate debits", parsedOutlook)
    }

    @Test
    fun testHdfcBankSmsDebitWithMerchant() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "HDFC Bank",
            text = "INR 450.00 debited from A/c XX1234 on 24-Sep-26 towards UPI/12345/Swiggy. Bal: INR 12,000"
        )
        assertNotNull(parsed)
        assertEquals(450.0, parsed!!.amount, 0.01)
        assertEquals(PaymentMethod.BANK_UPI, parsed.paymentMethod)
        assertTrue(parsed.isDebit)
        assertEquals("Swiggy", parsed.merchantOrPayee)
    }

    @Test
    fun testSbiBankSmsDebitWithMerchant() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "SBI",
            text = "Dear Customer, A/c *1234 debited by Rs 250.00 on 24-09-26. Info: UPI-Starbucks."
        )
        assertNotNull(parsed)
        assertEquals(250.0, parsed!!.amount, 0.01)
        assertTrue(parsed.isDebit)
        assertEquals("Starbucks", parsed.merchantOrPayee)
    }

    @Test
    fun testCreditCardSpendDebit() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "Card Alert",
            text = "You have spent Rs. 850 at Zomato on your Credit Card ending 9876."
        )
        assertNotNull(parsed)
        assertEquals(850.0, parsed!!.amount, 0.01)
        assertEquals("Zomato", parsed.merchantOrPayee)
        assertTrue(parsed.isDebit)
    }

    @Test
    fun testHdfcSalaryCreditSms() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "HDFC Bank",
            text = "INR 65,000.00 credited to A/c **1234 on 24-Sep-26 by Salary/Employer Inc. Bal: INR 77,000"
        )
        assertNotNull(parsed)
        assertEquals(65000.0, parsed!!.amount, 0.01)
        assertFalse("Should be detected as CREDIT (isDebit = false)", parsed.isDebit)
        assertEquals(PaymentMethod.BANK_UPI, parsed.paymentMethod)
    }

    @Test
    fun testSbiInwardCreditSms() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "AD-SBIINB",
            text = "Dear Customer, A/c *1234 credited by Rs 2,500.00 on 24-09-26 by transfer from Rahul. Avail Bal: Rs 17,900"
        )
        assertNotNull(parsed)
        assertEquals(2500.0, parsed!!.amount, 0.01)
        assertFalse(parsed.isDebit)
        assertEquals("Rahul", parsed.merchantOrPayee)
    }

    @Test
    fun testRefundCreditSms() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "ICICI Bank",
            text = "INR 450.00 credited to your Account XX4567 on 24-Sep-26. Info: UPI/Refund/Swiggy"
        )
        assertNotNull(parsed)
        assertEquals(450.0, parsed!!.amount, 0.01)
        assertFalse(parsed.isDebit)
        assertEquals("Swiggy", parsed.merchantOrPayee)
    }

    @Test
    fun testPaymentWithScratchCardPromoPreserved() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.nbu.paisa.user",
            title = "Google Pay",
            text = "Paid ₹380 to Chai Point. You earned a reward scratch card! Tap to view offer."
        )
        assertNotNull(parsed)
        assertEquals(380.0, parsed!!.amount, 0.01)
        assertEquals("Chai Point", parsed.merchantOrPayee)
        assertTrue(parsed.isDebit)
    }

    @Test
    fun testPureSpamMarketingRejected() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.phonepe.app",
            title = "Special Offer!",
            text = "Get flat ₹50 cashback on your mobile recharge. Recharge now!"
        )
        assertNull(parsed)
    }

    @Test
    fun testPreApprovedLoanRejected() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "net.one97.paytm",
            title = "Instant Loan",
            text = "Get pre-approved personal loan of ₹5,00,000 with 0 processing fee. Apply now!"
        )
        assertNull(parsed)
    }

    @Test
    fun testBillDueReminderRejected() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.phonepe.app",
            title = "Bill Reminder",
            text = "Your electricity bill of ₹1,450 is due on 28-Sep. Pay before due date."
        )
        assertNull(parsed)
    }

    @Test
    fun testBankNameNeverUsedAsDebitMerchant() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "HDFC Bank",
            text = "INR 50.00 debited from A/c XX1234 on 24-Sep-26. Avail Bal: INR 10,000"
        )
        assertNotNull(parsed)
        assertEquals(50.0, parsed!!.amount, 0.01)
        assertTrue(parsed.isDebit)
        // Bank name must NEVER be used as the merchant
        assertFalse(parsed.merchantOrPayee.contains("HDFC", ignoreCase = true))
        assertFalse(parsed.merchantOrPayee.contains("Bank", ignoreCase = true))
    }

    @Test
    fun testBankSmsVpaPayeeExtraction() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "AD-HDFCBK",
            text = "Rs 50.00 debited from A/c **1234 on 24-09-26 to VPA chaiwala@okaxis via UPI."
        )
        assertNotNull(parsed)
        assertEquals(50.0, parsed!!.amount, 0.01)
        assertEquals("Chaiwala", parsed.merchantOrPayee)
    }

    @Test
    fun testBankSmsLongUpiRefPayeeExtraction() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "VK-HDFCBK",
            text = "INR 50.00 debited from A/c **1234 on 24-09-26 towards UPI/426819283719/Starbucks Coffee. Bal: INR 5,200.00"
        )
        assertNotNull(parsed)
        assertEquals(50.0, parsed!!.amount, 0.01)
        assertEquals("Starbucks Coffee", parsed.merchantOrPayee)
    }

    @Test
    fun testSbiTransferToMerchantSms() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "AD-SBIINB",
            text = "Dear SBI User, your A/c ending 1234 debited by Rs 250.00 on 25Sep26 transfer to ZOMATO Ref No 526819283719. If not done by you..."
        )
        assertNotNull(parsed)
        assertEquals(250.0, parsed!!.amount, 0.01)
        assertEquals("Zomato", parsed.merchantOrPayee)
        assertTrue(parsed.isDebit)
    }

    @Test
    fun testSbiVpaLinkedMerchantSms() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "AD-SBIINB",
            text = "Your A/C ending 1234 is debited by Rs 1500.00 on 25-09-26 by A/c linked to VPA amazonpay@apl (UPI Ref no 426819283719)."
        )
        assertNotNull(parsed)
        assertEquals(1500.0, parsed!!.amount, 0.01)
        assertEquals("Amazon Pay", parsed.merchantOrPayee)
        assertTrue(parsed.isDebit)
    }

    @Test
    fun testHdfcSentToPayeeSms() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "VK-HDFCBK",
            text = "Sent Rs. 500.00 from HDFC Bank A/C **1234 to Ramesh Kumar on 25-09-26. UPI Ref 426812345678."
        )
        assertNotNull(parsed)
        assertEquals(500.0, parsed!!.amount, 0.01)
        assertEquals("Ramesh Kumar", parsed.merchantOrPayee)
        assertTrue(parsed.isDebit)
    }

    @Test
    fun testIciciBilldeskAndUpiHyphenatedSms() {
        val parsedBil = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "JM-ICICIB",
            text = "Dear Customer, Acct XX123 is debited with INR 850.00 on 25-Sep-26. Info: BIL*Swiggy*123. Available Balance is INR 25,400.00."
        )
        assertNotNull(parsedBil)
        assertEquals(850.0, parsedBil!!.amount, 0.01)
        assertEquals("Swiggy", parsedBil.merchantOrPayee)

        val parsedHyphen = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "JM-ICICIB",
            text = "Acct XX123 debited with INR 420.00 on 25-Sep-26. Info: UPI-SWIGGY-swiggy@icici-UPI. Total Avail.bal INR..."
        )
        assertNotNull(parsedHyphen)
        assertEquals(420.0, parsedHyphen!!.amount, 0.01)
        assertEquals("Swiggy", parsedHyphen.merchantOrPayee)
    }

    @Test
    fun testAxisCardSpendAndKotakTransferSms() {
        val parsedAxis = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "AXISBK",
            text = "Txn of INR 1,200.00 done on Axis Bank Card XX1234 at RELIANCE DIGITAL on 25-09-26."
        )
        assertNotNull(parsedAxis)
        assertEquals(1200.0, parsedAxis!!.amount, 0.01)
        assertEquals("Reliance Digital", parsedAxis.merchantOrPayee)

        val parsedKotak = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "VM-KOTAKB",
            text = "Rs. 450.00 has been debited from your Kotak Bank A/c XX1234 on 25-Sep-26. Transfer to Uber. Avl Bal: Rs. 14,000."
        )
        assertNotNull(parsedKotak)
        assertEquals(450.0, parsedKotak!!.amount, 0.01)
        assertEquals("Uber", parsedKotak.merchantOrPayee)
    }

    @Test
    fun testPromotionalRechargeOfferRejected() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "AD-HDFCBK",
            text = "Get flat Rs 100 cashback on your next recharge of Rs 199. Use code CASH100. Hurry offer ends today!"
        )
        assertNull("Cashback promotional message must be rejected", parsed)
    }

    @Test
    fun testPromotionalCreditCardOfferRejected() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "JM-ICICIB",
            text = "Exclusive Offer: Spend Rs 5000 on your Credit Card this weekend and get Rs 500 gift voucher."
        )
        assertNull("Credit card offer message must be rejected", parsed)
    }

    @Test
    fun testPromotionalBillDueReminderRejected() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "AXISBK",
            text = "Bill due alert: Your Airtel bill of Rs 599 is due on 28-Sep. Pay now to avoid late fee."
        )
        assertNull("Bill due reminder must be rejected", parsed)
    }

    @Test
    fun testLoanApprovalPromotionRejected() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "HDFCBK",
            text = "Congratulations! Your loan of Rs 2,50,000 is approved. Click to disburse."
        )
        assertNull("Loan offer promotion must be rejected", parsed)
    }

    @Test
    fun testPnbTransferToMerchantDebitSms() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "BP-PNBSMS",
            text = "Dear customer, Rs 400.00 debited from A/c ...1234 on 25-Sep-26 for transfer to McDonald's via UPI."
        )
        assertNotNull(parsed)
        assertEquals(400.0, parsed!!.amount, 0.01)
        assertEquals("McDonald's", parsed.merchantOrPayee)
        assertTrue(parsed.isDebit)
    }

    @Test
    fun testBlinkitMultiPathUpiSms() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "VM-HDFCBK",
            text = "INR 180.00 debited from your A/c XX5678 on 25-09-26 towards UPI/P2M/526819283719/Blinkit. Avail Bal: Rs 1500"
        )
        assertNotNull(parsed)
        assertEquals(180.0, parsed!!.amount, 0.01)
        assertEquals("Blinkit", parsed.merchantOrPayee)
        assertTrue(parsed.isDebit)
    }

    @Test
    fun testDirectTowardsMerchantSms() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "KOTAKB",
            text = "debited by Rs 199 towards NETFLIX on 25-Sep-26. Avl Bal: Rs 8,000"
        )
        assertNotNull(parsed)
        assertEquals(199.0, parsed!!.amount, 0.01)
        assertEquals("Netflix", parsed.merchantOrPayee)
        assertTrue(parsed.isDebit)
    }

    @Test
    fun testDebitedAtMerchantSms() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "AD-SBIINB",
            text = "A/c *1234 debited by Rs 250.00 on 25-09-26 at STARBUCKS. Bal: Rs 4,500"
        )
        assertNotNull(parsed)
        assertEquals(250.0, parsed!!.amount, 0.01)
        assertEquals("Starbucks", parsed.merchantOrPayee)
        assertTrue(parsed.isDebit)
    }

    @Test
    fun testVpaWithOrderSuffixCleanedSms() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "JM-ICICIB",
            text = "debited by Rs 350.00 on 25-09-26 to VPA zomato.order@hdfcbank UPI Ref 987654321"
        )
        assertNotNull(parsed)
        assertEquals(350.0, parsed!!.amount, 0.01)
        assertEquals("Zomato", parsed.merchantOrPayee)
        assertTrue(parsed.isDebit)
    }

    @Test
    fun testPromotionalSpinAndWinRejected() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "PAYTMB",
            text = "Spin & win up to Rs 500 cashback! Tap to play today."
        )
        assertNull("Contest / Game promo must be rejected", parsed)
    }

    @Test
    fun testPromotionalCreditLimitIncreasedRejected() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "AXISBK",
            text = "Dear Customer, credit limit on your Credit Card XX1234 has been increased to Rs 2,50,000. Send LIMIT to 56767."
        )
        assertNull("Credit limit change notification must not count as expense", parsed)
    }

    @Test
    fun testPromotionalSipInvestmentRejected() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "HDFCBK",
            text = "Start a SIP of just Rs 500/month in top mutual funds. Apply now!"
        )
        assertNull("Investment pitch must be rejected", parsed)
    }

    @Test
    fun testPromotionalSpendAndGetIncentiveRejected() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "VM-KOTAKB",
            text = "Spend Rs 2000 on your card ending 1234 and get Amazon voucher worth Rs 200. Offer ends Sunday!"
        )
        assertNull("Spend & get offer must be rejected", parsed)
    }

    @Test
    fun testFailedAndDeclinedPaymentsRejected() {
        val failedPhonePe = PaymentNotificationParser.parse(
            packageName = "com.phonepe.app",
            title = "Payment Failed",
            text = "Payment of ₹500.00 to Swiggy failed due to bank server issue."
        )
        assertNull("Failed PhonePe payment must not be logged as an expense", failedPhonePe)

        val declinedCard = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "HDFC Bank",
            text = "Transaction of Rs 1,200 at Amazon on your HDFC Card ending 1234 was declined due to insufficient funds."
        )
        assertNull("Declined card transaction must not be logged as an expense", declinedCard)

        val cancelledUpi = PaymentNotificationParser.parse(
            packageName = "net.one97.paytm",
            title = "Paytm",
            text = "Your payment of ₹250 to Uber was cancelled."
        )
        assertNull("Cancelled UPI payment must not be logged as an expense", cancelledUpi)
    }

    @Test
    fun testAmountInputSanitizationAndCategoryAliases() {
        assertEquals("10.55", com.example.ui.components.sanitizeExpenseAmountInput("10.555"))
        assertEquals("10.55", com.example.ui.components.sanitizeExpenseAmountInput("10.5.5"))
        assertEquals("99999999", com.example.ui.components.sanitizeExpenseAmountInput("99999999999"))
        assertEquals("250.50", com.example.ui.components.sanitizeExpenseAmountInput("abc₹250.50!@#"))
        assertEquals("50", com.example.ui.components.sanitizeExpenseAmountInput("-50"))

        assertEquals(com.example.model.DefaultCategories.TRANSPORT, com.example.model.DefaultCategories.findByName("Transportation"))
        assertEquals(com.example.model.DefaultCategories.HEALTH, com.example.model.DefaultCategories.findByName("Healthcare"))
        assertEquals(com.example.model.DefaultCategories.INVESTMENT, com.example.model.DefaultCategories.findByName("Investment"))
    }

    @Test
    fun testGenerateRawCsvContentExportsAllFields() {
        val sampleExpenses = listOf(
            com.example.data.local.ExpenseEntity(
                id = 101L,
                title = "Starbucks, Bandra",
                amount = 450.50,
                type = "EXPENSE",
                category = "Food & Dining",
                paymentMethod = "GPAY",
                isCash = false,
                timestamp = 1727164800000L,
                note = "Coffee & \"Croissant\"",
                isAutoDetected = true,
                status = "TAGGED",
                tags = "Work, Reimbursable"
            ),
            com.example.data.local.ExpenseEntity(
                id = 102L,
                title = "Monthly Salary",
                amount = 65000.0,
                type = "INCOME",
                category = "Income & Salary",
                paymentMethod = "BANK_UPI",
                isCash = false,
                timestamp = 1727251200000L,
                note = "September Payroll",
                isAutoDetected = true,
                status = "TAGGED",
                tags = ""
            )
        )

        val csv = com.example.util.ReportExporter.generateRawCsvContent(sampleExpenses, "₹")
        assertTrue("CSV must start with UTF-8 BOM", csv.startsWith("\uFEFF"))
        assertTrue("CSV must include header row", csv.contains("Transaction ID,Date,Time,Day of Week,Title / Payee,Type,Category,Amount,Signed Amount,Currency,Payment Method,Payment Channel,Tags,Status,Capture Mode,Notes,Timestamp (Epoch ms)"))
        assertTrue("CSV must properly escape commas and quotes in title/notes", csv.contains("\"Starbucks, Bandra\""))
        assertTrue("CSV must properly escape quotes in notes", csv.contains("\"Coffee & \"\"Croissant\"\"\""))
        assertTrue("CSV must include signed expense amount", csv.contains("-450.50"))
        assertTrue("CSV must include signed income amount", csv.contains("+65000.00"))
        assertTrue("CSV must include tags", csv.contains("\"Work, Reimbursable\""))
    }

    @Test
    fun testAtmWithdrawalParsedAsDigitalBankDebitNotCashSpent() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            title = "HDFC Bank",
            text = "Rs. 2,000.00 withdrawn from ATM at Bandra on 24-Sep-26 from A/c XX1234. Avail Bal: Rs. 15,000"
        )
        assertNotNull(parsed)
        assertEquals(2000.0, parsed!!.amount, 0.01)
        assertTrue("Should be flagged as ATM withdrawal", parsed.isAtmWithdrawal)
        assertEquals("ATM Cash Withdrawal", parsed.merchantOrPayee)
        assertFalse("ATM withdrawal must not be marked as cash spent (isCash = false)", parsed.paymentMethod.isCash)
    }

    @Test
    fun testCashInHandExactPreExpenseRestorationOnDelete() {
        // 1. Normal deduction & delete restoration: ₹2,500 -> spend ₹600 -> ₹1,900 -> delete ₹600 -> ₹2,500
        val afterSpend = com.example.data.local.UserSettingsManager.computeAdjustedCashState(
            currentRaw = 2500.0,
            currentCapacity = 2500.0,
            delta = -600.0
        )
        assertEquals(1900.0, afterSpend.displayBalance, 0.01)
        assertEquals(1900.0, afterSpend.rawBalance, 0.01)
        assertEquals(2500.0, afterSpend.capacity, 0.01)

        val afterDelete = com.example.data.local.UserSettingsManager.computeAdjustedCashState(
            currentRaw = afterSpend.rawBalance,
            currentCapacity = afterSpend.capacity,
            delta = 600.0
        )
        assertEquals(2500.0, afterDelete.displayBalance, 0.01)
        assertEquals(2500.0, afterDelete.rawBalance, 0.01)

        // 2. Over-wallet deduction & delete restoration: ₹500 in wallet -> spend ₹800 -> displays ₹0 (raw -₹300) -> delete ₹800 -> restores exact ₹500
        val overSpend = com.example.data.local.UserSettingsManager.computeAdjustedCashState(
            currentRaw = 500.0,
            currentCapacity = 500.0,
            delta = -800.0
        )
        assertEquals("Display balance clamps at 0.0", 0.0, overSpend.displayBalance, 0.01)
        assertEquals("Raw ledger preserves -300.0", -300.0, overSpend.rawBalance, 0.01)

        val restoredFromOverSpend = com.example.data.local.UserSettingsManager.computeAdjustedCashState(
            currentRaw = overSpend.rawBalance,
            currentCapacity = overSpend.capacity,
            delta = 800.0
        )
        assertEquals("Deleting over-wallet expense restores exact pre-expense ₹500", 500.0, restoredFromOverSpend.displayBalance, 0.01)

        // 3. Zero-wallet deduction & delete restoration: ₹0 in wallet -> spend ₹400 -> displays ₹0 (raw -₹400) -> delete ₹400 -> restores exact ₹0
        val zeroWalletSpend = com.example.data.local.UserSettingsManager.computeAdjustedCashState(
            currentRaw = 0.0,
            currentCapacity = 0.0,
            delta = -400.0
        )
        assertEquals(0.0, zeroWalletSpend.displayBalance, 0.01)
        assertEquals(-400.0, zeroWalletSpend.rawBalance, 0.01)

        val restoredZeroWallet = com.example.data.local.UserSettingsManager.computeAdjustedCashState(
            currentRaw = zeroWalletSpend.rawBalance,
            currentCapacity = zeroWalletSpend.capacity,
            delta = 400.0
        )
        assertEquals("Deleting expense from ₹0 wallet restores exact ₹0", 0.0, restoredZeroWallet.displayBalance, 0.01)
    }
}
