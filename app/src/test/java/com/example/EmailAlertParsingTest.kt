package com.example

import com.example.model.EmailAlertMode
import com.example.parser.PaymentNotificationParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmailAlertParsingTest {

    @Test
    fun testDefaultOffIgnoresAllEmailApps() {
        val packages = listOf(
            "com.google.android.gm",
            "com.microsoft.office.outlook",
            "com.samsung.android.email.provider",
            "com.yahoo.mobile.client.android.mail",
            "ch.protonmail.android",
            "com.zoho.mail"
        )
        for (pkg in packages) {
            val parsed = PaymentNotificationParser.parse(
                packageName = pkg,
                title = "HDFC Bank InstaAlerts",
                text = "Rs. 250.00 debited from A/c **1234 towards UPI/123456/Chai Point."
            )
            assertNull("Expected email from $pkg to be ignored when toggle is off", parsed)
        }
    }

    @Test
    fun testUpTo500DebitsModeBoundsAndCreditFilter() {
        val underLimit = PaymentNotificationParser.parse(
            packageName = "com.google.android.gm",
            title = "HDFC Bank InstaAlerts",
            text = "INR 120.00 debited from your A/c XX1234 towards UPI/987654/Tea Stall.",
            allowEmailAlerts = true,
            emailAlertMode = EmailAlertMode.UP_TO_500_DEBITS
        )
        assertNotNull(underLimit)
        assertEquals(120.0, underLimit!!.amount, 0.01)
        assertTrue(underLimit.isDebit)
        assertEquals("Tea Stall", underLimit.merchantOrPayee)

        val exact500 = PaymentNotificationParser.parse(
            packageName = "com.google.android.gm",
            title = "SBI Bank Alert",
            text = "Dear Customer, A/c *4321 debited by Rs 500.00 on 23-12-26 transfer to ZOMATO Ref No 112233.",
            allowEmailAlerts = true,
            emailAlertMode = EmailAlertMode.UP_TO_500_DEBITS
        )
        assertNotNull(exact500)
        assertEquals(500.0, exact500!!.amount, 0.01)
        assertTrue(exact500.isDebit)
        assertEquals("Zomato", exact500.merchantOrPayee)

        val overLimit = PaymentNotificationParser.parse(
            packageName = "com.google.android.gm",
            title = "HDFC Bank InstaAlerts",
            text = "INR 500.01 debited from your A/c XX1234 towards UPI/987654/Swiggy.",
            allowEmailAlerts = true,
            emailAlertMode = EmailAlertMode.UP_TO_500_DEBITS
        )
        assertNull("Debits above 500 must be skipped in UP_TO_500_DEBITS mode", overLimit)

        val creditAlert = PaymentNotificationParser.parse(
            packageName = "com.google.android.gm",
            title = "ICICI Bank Alert",
            text = "INR 200.00 credited to your A/c XX1234 from Rahul on 23-12-26.",
            allowEmailAlerts = true,
            emailAlertMode = EmailAlertMode.UP_TO_500_DEBITS
        )
        assertNull("Credits must be skipped in UP_TO_500_DEBITS mode", creditAlert)
    }

    @Test
    fun testAllAmountsModeCapturesHighDebitsAndCredits() {
        val smallDebit = PaymentNotificationParser.parse(
            packageName = "com.microsoft.office.outlook",
            title = "Axis Bank Alert",
            text = "INR 120.00 debited from A/c XX9988 towards UPI/123123/Blinkit.",
            allowEmailAlerts = true,
            emailAlertMode = EmailAlertMode.ALL_AMOUNTS
        )
        assertNotNull(smallDebit)
        assertEquals(120.0, smallDebit!!.amount, 0.01)
        assertTrue(smallDebit.isDebit)

        val largeDebit = PaymentNotificationParser.parse(
            packageName = "com.samsung.android.email.provider",
            title = "Kotak Bank Alert",
            text = "Rs. 2,500.00 has been debited from your Kotak Bank A/c XX5566. Transfer to Amazon.",
            allowEmailAlerts = true,
            emailAlertMode = EmailAlertMode.ALL_AMOUNTS
        )
        assertNotNull(largeDebit)
        assertEquals(2500.0, largeDebit!!.amount, 0.01)
        assertTrue(largeDebit.isDebit)

        val credit = PaymentNotificationParser.parse(
            packageName = "com.google.android.gm",
            title = "HDFC Bank Alert",
            text = "INR 1,500.00 credited to A/c XX1234 by transfer from Priya.",
            allowEmailAlerts = true,
            emailAlertMode = EmailAlertMode.ALL_AMOUNTS
        )
        assertNotNull(credit)
        assertEquals(1500.0, credit!!.amount, 0.01)
        assertFalse(credit.isDebit)
        assertEquals("Priya", credit.merchantOrPayee)
    }

    @Test
    fun testCustomDebitLimitModeAndInvalidCapFallback() {
        val withinCap = PaymentNotificationParser.parse(
            packageName = "com.yahoo.mobile.client.android.mail",
            title = "ICICI Bank",
            text = "Acct XX1234 debited with INR 1,000.00 on 23-Dec-26. Info: UPI-Uber.",
            allowEmailAlerts = true,
            emailAlertMode = EmailAlertMode.CUSTOM_DEBIT_LIMIT,
            emailMaxAmount = 1000.0
        )
        assertNotNull(withinCap)
        assertEquals(1000.0, withinCap!!.amount, 0.01)
        assertTrue(withinCap.isDebit)

        val aboveCap = PaymentNotificationParser.parse(
            packageName = "com.yahoo.mobile.client.android.mail",
            title = "ICICI Bank",
            text = "Acct XX1234 debited with INR 1,000.01 on 23-Dec-26. Info: UPI-Uber.",
            allowEmailAlerts = true,
            emailAlertMode = EmailAlertMode.CUSTOM_DEBIT_LIMIT,
            emailMaxAmount = 1000.0
        )
        assertNull("Debits above custom limit must be skipped", aboveCap)

        val creditRejected = PaymentNotificationParser.parse(
            packageName = "com.yahoo.mobile.client.android.mail",
            title = "ICICI Bank",
            text = "Acct XX1234 credited with INR 300.00 from Rahul.",
            allowEmailAlerts = true,
            emailAlertMode = EmailAlertMode.CUSTOM_DEBIT_LIMIT,
            emailMaxAmount = 1000.0
        )
        assertNull("Credits must be skipped in CUSTOM_DEBIT_LIMIT mode", creditRejected)

        // Invalid custom cap falls back safely to default 500
        val fallbackAllowed = PaymentNotificationParser.parse(
            packageName = "com.google.android.gm",
            title = "HDFC Bank",
            text = "Rs. 450.00 debited from A/c XX1234 towards UPI/1234/Swiggy.",
            allowEmailAlerts = true,
            emailAlertMode = EmailAlertMode.CUSTOM_DEBIT_LIMIT,
            emailMaxAmount = Double.NaN
        )
        assertNotNull(fallbackAllowed)

        val fallbackRejected = PaymentNotificationParser.parse(
            packageName = "com.google.android.gm",
            title = "HDFC Bank",
            text = "Rs. 550.00 debited from A/c XX1234 towards UPI/1234/Swiggy.",
            allowEmailAlerts = true,
            emailAlertMode = EmailAlertMode.CUSTOM_DEBIT_LIMIT,
            emailMaxAmount = -100.0
        )
        assertNull(fallbackRejected)
    }

    @Test
    fun testNonBankEmailsNewslettersOtpsAndFailedPaymentsRejected() {
        val cases = listOf(
            // Non-bank store receipt mentioning "account" and "paid"
            Pair("Your Swiggy account", "Paid ₹250 for your order!"),
            // Word "Bob" must not trigger Bank of Baroda acronym
            Pair("Bob's Bakery Receipt", "You paid Rs 180.00 at Bob's Bakery today."),
            // Promotional bank email
            Pair("HDFC Bank Exclusive Offer", "Get flat Rs 200 cashback on spending Rs 1,000. Use code SAVE200."),
            // OTP email
            Pair("ICICI Bank Alert", "Your OTP is 482910 for Rs 350.00 debit transaction. Do not share this OTP."),
            // Bill due reminder email
            Pair("Axis Bank Bill Due Alert", "Your credit card bill of Rs 450.00 is due on 30-Dec. Pay before due date."),
            // Failed payment email
            Pair("SBI Bank Alert", "Transaction of Rs 300.00 from your A/c XX1234 failed due to insufficient funds.")
        )

        for ((title, body) in cases) {
            for (mode in EmailAlertMode.entries) {
                val parsed = PaymentNotificationParser.parse(
                    packageName = "com.google.android.gm",
                    title = title,
                    text = body,
                    allowEmailAlerts = true,
                    emailAlertMode = mode,
                    emailMaxAmount = 5000.0
                )
                assertNull("Rejected expected for '$title' in mode $mode", parsed)
            }
        }
    }

    @Test
    fun testVerifiedBankEmailWorksWhenSmsAndBankOnlyEnabled() {
        val parsed = PaymentNotificationParser.parse(
            packageName = "com.google.android.gm",
            title = "HDFC Bank InstaAlerts",
            text = "Rs. 275.00 debited from A/c **1234 towards UPI/445566/Metro.",
            smsAndBankOnly = true,
            allowEmailAlerts = true,
            emailAlertMode = EmailAlertMode.UP_TO_500_DEBITS
        )
        assertNotNull("Verified bank email should still parse when smsAndBankOnly is enabled", parsed)
        assertEquals(275.0, parsed!!.amount, 0.01)
        assertTrue(parsed.isDebit)
    }

    @Test
    fun testAllSupportedAndGenericEmailPackagesDetected() {
        val emailApps = listOf(
            "com.google.android.gm",
            "com.microsoft.office.outlook",
            "com.samsung.android.email.provider",
            "com.yahoo.mobile.client.android.mail",
            "ch.protonmail.android",
            "com.fsck.k9",
            "net.thunderbird.android",
            "com.zoho.mail",
            "com.fastmail.app",
            "com.readdle.spark",
            "com.example.custom.mail"
        )
        for (pkg in emailApps) {
            assertTrue("Expected $pkg to be detected as email app", PaymentNotificationParser.isEmailApp(pkg))
            val parsed = PaymentNotificationParser.parse(
                packageName = pkg,
                title = "SBI Alert",
                text = "Rs. 90.00 debited from A/c XX1111 towards UPI/999888/Auto.",
                allowEmailAlerts = true,
                emailAlertMode = EmailAlertMode.UP_TO_500_DEBITS
            )
            assertNotNull("Expected bank alert from $pkg to parse", parsed)
            assertEquals(90.0, parsed!!.amount, 0.01)
        }
    }

    @Test
    fun testEmailAlertModeStorageKeysAndDeduplicateWindow() {
        assertEquals(EmailAlertMode.UP_TO_500_DEBITS, EmailAlertMode.fromStorageKey(null))
        assertEquals(EmailAlertMode.UP_TO_500_DEBITS, EmailAlertMode.fromStorageKey("UNKNOWN"))
        assertEquals(EmailAlertMode.ALL_AMOUNTS, EmailAlertMode.fromStorageKey("all_amounts"))
        assertEquals(EmailAlertMode.CUSTOM_DEBIT_LIMIT, EmailAlertMode.fromStorageKey("CUSTOM_DEBIT_LIMIT"))
        assertEquals(5 * 60 * 1000L, EmailAlertMode.EMAIL_DEDUPLICATE_WINDOW_MS)
    }
}
