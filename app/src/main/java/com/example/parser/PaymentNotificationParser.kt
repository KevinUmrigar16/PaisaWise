package com.example.parser

import com.example.model.DetectedPayment
import com.example.model.EmailAlertMode
import com.example.model.PaymentMethod
import java.util.Locale
import java.util.regex.Pattern

object PaymentNotificationParser {

    // Regex for amounts with currency symbol or code (e.g. ₹450, Rs. 1,200.50, INR 350, Rs450, $45.00, €30.00, £15, 450 INR)
    private val AMOUNT_PATTERNS = listOf(
        // Prefix currency: ₹450.00, Rs. 450, INR 450, Rs450, $45.00, EUR 30, INR 1,500.00
        Pattern.compile(
            "(?:[₹$€£]|(?:Rs\\.?|INR|USD|EUR|GBP))\\s*([0-9]{1,3}(?:,[0-9]{3})+(?:\\.[0-9]{1,2})?|[0-9]+(?:\\.[0-9]{1,2})?)",
            Pattern.CASE_INSENSITIVE
        ),
        // Suffix currency: 450.00 INR, 450 Rs, 450.00 Rs., 450 ₹, 1,500.00 INR
        Pattern.compile(
            "([0-9]{1,3}(?:,[0-9]{3})+(?:\\.[0-9]{1,2})?|[0-9]+(?:\\.[0-9]{1,2})?)\\s*(?:[₹$€£]|(?:Rs\\.?|INR|USD|EUR|GBP))",
            Pattern.CASE_INSENSITIVE
        ),
        // Contextual amount: "debited by 450.00", "credited with 450", "spent 450", "paid 450", "received 450"
        Pattern.compile(
            "(?:debited\\s+(?:by|for|with)|credited\\s+(?:by|for|with|to)|spent|paid|received|deposited|transferred|sent|amount\\s+of)\\s+(?:(?:[₹$€£]|Rs\\.?|INR|USD|EUR|GBP)\\s*)?([0-9]{1,3}(?:,[0-9]{3})+(?:\\.[0-9]{1,2})?|[0-9]+(?:\\.[0-9]{1,2})?)",
            Pattern.CASE_INSENSITIVE
        )
    )

    // Non-financial false-positive keywords that never represent monetary transactions
    private val NON_FINANCIAL_KEYWORDS = listOf(
        "battery", "charged to", "charging", "download", "upload", "storage space",
        "wifi connected", "update available", "alarm set", "missed call", "screenshot captured",
        "weather update", "calendar invite", "meeting in", "otp is", "verification code",
        "do not share this otp", "security code", "password reset"
    )

    // Unconditional promotional CTAs, loan offers, credit card pitches, and bill due reminders that MUST NEVER count as expenses
    private val PROMOTIONAL_AND_OFFER_KEYWORDS = listOf(
        "apply now", "click here", "visit http", "pre-approved loan", "pre approved loan",
        "instant personal loan", "instant loan", "personal loan offer", "loan is approved", "loan approved",
        "credit card limit increased", "credit limit enhanced", "upgrade your card", "upgrade your debit card",
        "apply for card", "apply for credit card", "lifetime free", "free credit card",
        "recharge now to get", "recharge your mobile to get", "recharge now", "recharge with",
        "spin the wheel", "spin & win", "spin and win", "lucky draw", "scratch card", "lucky winner",
        "refer your friend", "refer and earn", "invite friends to earn", "invite friends",
        "hurry! offer expires", "hurry offer ends", "offer ends", "limited period offer",
        "use promo code", "use coupon", "coupon code", "promo code", "use code", "voucher worth", "gift voucher",
        "invest now", "mutual fund", "gold cashback", "buy 24k digital gold", "start sip", "start a sip",
        "bill is due", "bill due on", "bill generated", "pay before due date", "due date is", "bill due alert",
        "minimum amount due", "total amount due", "due on", "congratulations! you won", "congratulations! you are eligible",
        "disney+", "hotstar", "prime video", "free subscription", "win up to", "chance to win",
        "maintain minimum balance", "low balance alert"
    )

    // Strict regex patterns for promotional messages and offers
    private val PROMOTIONAL_REGEX_PATTERNS = listOf(
        // Cashback / discount / reward offers: "Get flat Rs 100 cashback", "Flat 50% off", "Win up to Rs 500"
        Pattern.compile("\\b(?:flat|get|earn|win|avail|save)\\s+(?:up\\s+to\\s+)?(?:[₹$€£]|Rs\\.?|INR)?\\s*[0-9]+(?:\\s*(?:%|cashback|off|discount|voucher|reward))", Pattern.CASE_INSENSITIVE),
        // Promo/Coupon codes
        Pattern.compile("\\b(?:use\\s+code|coupon\\s+code|promo\\s+code|use\\s+coupon|voucher\\s+worth)\\b", Pattern.CASE_INSENSITIVE),
        // Loan / Credit card approvals & pitches
        Pattern.compile("\\b(?:pre-approved|pre\\s+approved|instant\\s+(?:personal\\s+)?loan|loan\\s+.*?approved|apply\\s+now|apply\\s+for\\s+(?:a\\s+)?loan|apply\\s+for\\s+(?:a\\s+)?(?:credit\\s+)?card)\\b", Pattern.CASE_INSENSITIVE),
        // Scratch card, games & contests
        Pattern.compile("\\b(?:scratch\\s+card|lucky\\s+draw|spin\\s+(?:&|and)\\s+win|congratulations!?(?:\\s+you)?\\s+(?:won|are\\s+eligible))\\b", Pattern.CASE_INSENSITIVE),
        // Marketing offers & expiry
        Pattern.compile("\\b(?:exclusive\\s+offer|special\\s+offer|limited\\s+period\\s+offer|hurry!?\\s+offer|offer\\s+valid|offer\\s+ends)\\b", Pattern.CASE_INSENSITIVE),
        // Recharges & packs with rewards
        Pattern.compile("\\b(?:recharge\\s+(?:now|your|with)|data\\s+pack|free\\s+subscription|talktime\\s+offer)\\b", Pattern.CASE_INSENSITIVE),
        // Bill reminders (must not count as expenses until actually debited/paid)
        Pattern.compile("\\b(?:bill\\s+(?:of\\s+.*?)?is\\s+due|bill\\s+due(?:\\s+alert|\\s+on|\\s+date)?|pay\\s+before\\s+due\\s+date|minimum\\s+amount\\s+due|total\\s+amount\\s+due)\\b", Pattern.CASE_INSENSITIVE),
        // Win / Chance / Claim CTAs
        Pattern.compile("\\b(?:win\\s+up\\s+to|stand\\s+a\\s+chance|chance\\s+to\\s+win|claim\\s+(?:now|your|cashback|reward))\\b", Pattern.CASE_INSENSITIVE),
        // Investments & Account opening
        Pattern.compile("\\b(?:start\\s+(?:a\\s+)?sip|invest\\s+(?:in|now)|open\\s+(?:a\\s+)?(?:demat|trading|savings)\\s+account|digital\\s+gold)\\b", Pattern.CASE_INSENSITIVE),
        // Credit card limit announcements
        Pattern.compile("\\b(?:credit\\s+card\\s+limit\\s+increased|credit\\s+limit\\s+enhanced|upgrade\\s+your\\s+card|card\\s+offer)\\b", Pattern.CASE_INSENSITIVE),
        // Conditional spend incentive: "Spend Rs 5000 and get Rs 500", "Shop for Rs 999 to get"
        Pattern.compile("\\b(?:spend|shop)\\s+(?:[₹$€£]|Rs\\.?|INR)?\\s*[0-9,.]+\\s+(?:and|to)\\s+get\\b", Pattern.CASE_INSENSITIVE)
    )

    // Ignore core non-payment system apps (skip system UI, YouTube, Play Store, etc.)
    private val SYSTEM_IGNORED_PACKAGES = listOf(
        "android",
        "com.android.systemui",
        "com.android.vending",
        "com.google.android.googlequicksearchbox",
        "com.google.android.youtube",
        "com.facebook.katana",
        "com.instagram.android",
        "com.twitter.android",
        "com.snapchat.android"
    )

    // Email packages (ignored by default unless user enables Email Alerts in Settings)
    private val EMAIL_PACKAGES = listOf(
        "com.google.android.gm",                  // Gmail
        "com.microsoft.office.outlook",           // Outlook
        "com.samsung.android.email.provider",     // Samsung Mail
        "com.yahoo.mobile.client.android.mail",   // Yahoo Mail
        "ch.protonmail.android",                  // ProtonMail
        "com.my.mail",                            // myMail
        "com.trtf.blue",                          // BlueMail
        "com.easilydo.mail",                      // Edison Mail
        "com.fsck.k9",                            // K-9 Mail
        "net.thunderbird.android",                // Thunderbird
        "com.zoho.mail",                          // Zoho Mail
        "com.fastmail.app",                       // Fastmail
        "com.readdle.spark"                       // Spark Mail
    )

    // Strict banking / UPI indicators required before accepting any email notification
    private val EMAIL_BANK_INDICATORS = listOf(
        "hdfc", "icici", "axis", "kotak", "bank of baroda", "canara",
        "indusind", "yes bank", "yesbank", "hsbc", "union bank", "federal bank",
        "idfc", "au bank", "aubank", "paytm payments bank", "airtel payments bank",
        "instaalerts", "instaalert", "bank alert", "bankalert", "netbanking",
        "a/c", "acct", "upi ref", "upi txn", "vpa", "neft", "imps"
    )

    private val EMAIL_BANK_ACRONYM_REGEX = Regex("\\b(?:sbi|pnb|rbl|citi|iob|boi|ubi)\\b", RegexOption.IGNORE_CASE)
    private val EMAIL_UPPERCASE_BANK_ACRONYM_REGEX = Regex("\\b(?:BOB)\\b")
    private val EMAIL_MASKED_ACCOUNT_REGEX = Regex("\\baccount\\s*(?:ending|no\\.?|number|xx|\\*)", RegexOption.IGNORE_CASE)

    fun isEmailApp(packageName: String): Boolean {
        val lower = packageName.lowercase(Locale.ROOT)
        return EMAIL_PACKAGES.any { lower.startsWith(it.lowercase(Locale.ROOT)) } ||
            lower.endsWith(".email") ||
            lower.endsWith(".mail") ||
            lower.contains(".email.") ||
            lower.contains(".mail.")
    }

    fun isVerifiedBankEmail(title: String?, text: String?): Boolean {
        val rawCombined = listOfNotNull(title, text).joinToString(" ").trim()
        val combined = rawCombined.lowercase(Locale.ROOT)
        if (combined.isEmpty()) return false
        val hasBankIndicator = EMAIL_BANK_INDICATORS.any { combined.contains(it) } ||
            combined.contains("bank") ||
            EMAIL_BANK_ACRONYM_REGEX.containsMatchIn(combined) ||
            EMAIL_UPPERCASE_BANK_ACRONYM_REGEX.containsMatchIn(rawCombined) ||
            EMAIL_MASKED_ACCOUNT_REGEX.containsMatchIn(combined)
        val hasTransactionContext = combined.contains("debited") ||
            combined.contains("credited") ||
            combined.contains("paid") ||
            combined.contains("received") ||
            combined.contains("withdrawn") ||
            combined.contains("spent") ||
            combined.contains("upi") ||
            combined.contains("a/c") ||
            combined.contains("acct")
        return hasBankIndicator && hasTransactionContext
    }

    // SMS Package signatures
    private val SMS_PACKAGE_INDICATORS = listOf(
        "messaging", "mms", "sms", "conversation"
    )

    // Known Bank sender prefix keywords / identifiers
    private val BANK_SENDER_PATTERNS = listOf(
        "hdfc", "sbi", "icici", "axis", "kotak", "pnb", "bob", "canara", "indusind",
        "yesbnk", "yes bank", "rbl", "citi", "hsbc", "unionb", "fedbnk", "idfc",
        "aubank", "paytm bank", "airtel bank", "bank", "alert", "cpay", "scis"
    )

    // Supported UPI / Payment apps
    private val SUPPORTED_UPI_PACKAGES = listOf(
        "com.google.android.apps.nbu.paisa.user", // Google Pay
        "com.phonepe.app",                        // PhonePe
        "net.one97.paytm",                        // Paytm
        "club.cred.android",                      // CRED
        "in.org.npci.upiapp",                     // BHIM
        "in.amazon.mShop.android.shopping",       // Amazon
        "com.naviapp",                            // Navi
        "money.super",                            // Super.money
        "com.mobikwik_new",                       // Mobikwik
        "com.freecharge.android"                  // Freecharge
    )

    fun isUpiPaymentApp(packageName: String): Boolean {
        val lower = packageName.lowercase()
        return SUPPORTED_UPI_PACKAGES.any { lower.contains(it) } ||
                lower.contains("paisa") ||
                lower.contains("phonepe") ||
                lower.contains("paytm") ||
                lower.contains("cred") ||
                lower.contains("amazon") ||
                lower.contains("bhim") ||
                lower.contains("super.money") ||
                lower.contains("navi")
    }

    fun isBankSenderOrHeader(title: String?): Boolean {
        if (title.isNullOrBlank()) return false
        val lower = title.lowercase().trim()
        return BANK_SENDER_PATTERNS.any { lower.contains(it) } ||
                lower.contains("bank") ||
                lower.contains("alert") ||
                lower.contains("sms") ||
                lower.contains("message") ||
                lower.matches(Regex("^[a-z]{2}-[a-z0-9]+$")) || // e.g. VK-HDFCBK, AD-SBIINB
                lower.endsWith("bk") ||
                lower.endsWith("bnk") ||
                lower.endsWith("inb") ||
                lower.endsWith("txn")
    }

    fun isGenericNonMerchant(str: String): Boolean {
        val lower = str.lowercase().trim()
        val genericWords = listOf(
            "your", "the", "a/c", "account", "acct", "using", "rs", "inr", "card",
            "debit", "credit", "debited", "credited", "payment", "txn", "transaction",
            "info", "ref", "balance", "bal", "avl", "avail", "ending", "upi",
            "customer", "user", "vpa", "amount", "cash", "bank", "purchase", "spent"
        )
        return genericWords.contains(lower) || isBankSenderOrHeader(lower) || lower.matches(Regex("^[0-9.,\\s-]+$"))
    }

    // Verified Credit Patterns - money added / credited / received / deposited
    private val CREDIT_PATTERNS = listOf(
        Pattern.compile("(?:has\\s+been\\s+|is\\s+|was\\s+)?credited\\s+(?:to|with|by|for|in)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?:a/c|acct|account)\\s*.*credited", Pattern.CASE_INSENSITIVE),
        Pattern.compile("credited\\s+(?:to\\s+your|in\\s+your|into)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("amount\\s+credited", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?:money\\s+|amount\\s+)?received\\s+(?:from|in|into|[₹$€£]|Rs\\.?|INR)?", Pattern.CASE_INSENSITIVE),
        Pattern.compile("received\\s+[0-9,.]+\\s*(?:[₹$€£]|Rs\\.?|INR)?\\s*from", Pattern.CASE_INSENSITIVE),
        Pattern.compile("you\\s+received\\s+(?:[₹$€£]|Rs\\.?|INR)?\\s*[0-9,.]*", Pattern.CASE_INSENSITIVE),
        Pattern.compile("salary\\s+(?:of\\s+.*)?credited", Pattern.CASE_INSENSITIVE),
        Pattern.compile("refund\\s+(?:of\\s+.*)?(?:credited|processed|received|completed)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("deposited\\s+(?:to|in|into|with)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("added\\s+(?:to|into)\\s+(?:your\\s+)?(?:wallet|account|a/c)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("cashback\\s+(?:of\\s+.*)?(?:credited|received|added)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("inward\\s+(?:remittance|transfer|upi)", Pattern.CASE_INSENSITIVE)
    )

    // Verified Debit Payment Patterns - money spent / debited / paid / withdrawn
    private val DEBIT_PATTERNS = listOf(
        Pattern.compile("(?:you\\s+)?paid\\s+(?:to|at|for|[₹$€£]|Rs\\.?|INR)?\\s*[0-9]*", Pattern.CASE_INSENSITIVE),
        Pattern.compile("[0-9,.]+\\s*(?:[₹$€£]|Rs\\.?|INR)?\\s*paid\\s+(?:to|at|for|towards)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("paid\\s+successfully", Pattern.CASE_INSENSITIVE),
        Pattern.compile("paid\\s+using", Pattern.CASE_INSENSITIVE),
        Pattern.compile("paid\\s+via", Pattern.CASE_INSENSITIVE),
        Pattern.compile("payment\\s+(?:of\\s+.*)?(?:to|at|for|towards)?\\s*.*(?:successful|completed|done)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("txn\\s+(?:of\\s+)?.*(?:successful|completed|done)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("transaction\\s+(?:of\\s+)?.*(?:successful|completed|done)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?:money\\s+)?sent\\s+(?:[₹$€£]|Rs\\.?|INR)?\\s*[0-9,.]*", Pattern.CASE_INSENSITIVE),
        Pattern.compile("transferred\\s+(?:[₹$€£]|Rs\\.?|INR)?\\s*[0-9,.]*", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?:you\\s+have\\s+)?spent\\s+(?:[₹$€£]|Rs\\.?|INR)?\\s*[0-9,.]*", Pattern.CASE_INSENSITIVE),
        Pattern.compile("spent\\s+(?:at|on|for|towards)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("debited\\s+(?:for|by|with|from|towards|in)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?:a/c|acct|account)\\s*.*debited", Pattern.CASE_INSENSITIVE),
        Pattern.compile("has\\s+been\\s+debited", Pattern.CASE_INSENSITIVE),
        Pattern.compile("is\\s+debited", Pattern.CASE_INSENSITIVE),
        Pattern.compile("was\\s+debited", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(?:card|credit\\s+card|debit\\s+card).*used\\s+at", Pattern.CASE_INSENSITIVE),
        Pattern.compile("using\\s+(?:your\\s+)?card.*(?:at|for)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("purchase\\s+of\\s+.*(?:at|from)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("transaction\\s+alert.*(?:at|on|for)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("txn\\s+of\\s+.*(?:done|at)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("withdrawn\\s+(?:at|from)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("atm\\s+w/d", Pattern.CASE_INSENSITIVE)
    )

    // Merchant Extraction Patterns (Debit) - from UPI apps and Bank SMS
    private val DEBIT_MERCHANT_PATTERNS = listOf(
        // 1. Bank SMS UPI info slash format with zero or more path segments:
        // "Info: UPI/526819283719/Swiggy.", "towards UPI/426819283719/Starbucks Coffee", "towards UPI/P2M/526819283719/Blinkit", "UPI/Swiggy"
        Pattern.compile("(?:info:\\s*|towards\\s+)?UPI/(?:[0-9]{4,16}/|[a-zA-Z0-9]+/)*(?:Refund/)?([A-Za-z0-9&.\\s'-]{2,35}?)(?:/[A-Za-z0-9._-]+@[a-zA-Z0-9]+|/[A-Za-z0-9@]+|/|\\.|\\n|,|;|\\s+bal|\\s+avl|\\s+ref|\\s+on|\\s+via|\\s+using|$)", Pattern.CASE_INSENSITIVE),
        // 2. ICICI SMS hyphenated format: "Info: UPI-SWIGGY-swiggy@icici-UPI", "Info: UPI-Starbucks."
        Pattern.compile("info:\\s*UPI-([A-Za-z0-9&.\\s'-]{2,30}?)(?:-[a-zA-Z0-9._-]+@[a-zA-Z0-9]+|-[A-Za-z0-9]+|\\.|\\n|,|;|\\s+bal|\\s+total|$)", Pattern.CASE_INSENSITIVE),
        // 3. Netbanking & Billdesk format: "Info: BIL*Swiggy*123", "Info: VPS*Starbucks*456", "Info: INF*Merchant", "Info: POS*McDonalds*Mumbai"
        Pattern.compile("info:\\s*(?:BIL|VPS|INF|MOB|POS|NEFT|IMPS)\\*([A-Za-z0-9&.\\s'-]{2,30}?)(?:\\*|\\.|\\n|,|;|\\s+bal|$)", Pattern.CASE_INSENSITIVE),
        // 4. General Info: "Info: Starbucks. Bal: Rs. 500"
        Pattern.compile("info:\\s*([A-Za-z0-9&.\\s'-]{2,30}?)(?:\\.|\\n|,|;|\\s+bal|\\s+avl|\\s+ref|$)", Pattern.CASE_INSENSITIVE),
        // 5. 'transfer to <Merchant>' or 'trf to <Merchant>' or 'transferred to <Merchant>' (SBI, Kotak, Axis, HDFC)
        // e.g. "transfer to ZOMATO Ref No 526819283719", "Transfer to Uber. Avl Bal: Rs. 14,000", "for transfer to McDonald's via UPI"
        Pattern.compile("(?:transfer(?:red)?\\s+to|trf\\s+to|for\\s+transfer\\s+to)\\s+([A-Za-z0-9&.\\s'-]{2,35}?)(?:\\s+ref|\\s+upi|\\s+avl|\\s+bal|\\s+on|\\s+from|\\.|\\n|,|;|$)", Pattern.CASE_INSENSITIVE),
        // 6. 'by UPI txn ref <number> to <Merchant>' or 'ref <number> to <Merchant>' or 'by UPI to <Merchant>'
        Pattern.compile("(?:(?:by\\s+)?(?:UPI\\s+)?(?:txn\\s+)?ref\\s*(?:no\\.?)?\\s*[0-9A-Za-z]+\\s+to|(?:by\\s+UPI\\s+to|UPI\\s+txn\\s+to))\\s+([A-Za-z0-9&.\\s'-]{2,35}?)(?:\\s+avl|\\s+bal|\\s+on|\\s+from|\\.|\\n|,|;|$)", Pattern.CASE_INSENSITIVE),
        // 7. 'Sent Rs. X from Bank A/C XX1234 to <Merchant> on <Date>' or 'Sent ... to <Merchant>'
        Pattern.compile("(?:sent|paid)\\s+.*?\\s+to\\s+([A-Za-z0-9&.\\s'-]{2,35}?)(?:\\s+from|\\s+on|\\s+using|\\s+via|\\s+ref|\\s+upi|\\.|\\n|,|;|$)", Pattern.CASE_INSENSITIVE),
        // 8. 'to <Merchant> from <Bank/Account>'
        // e.g. "Sent Rs. 300 to Chai Point from Kotak A/c ...1234"
        Pattern.compile("to\\s+([A-Za-z0-9&.\\s'-]{2,35}?)\\s+from\\s+(?:your\\s+)?(?:[a-zA-Z]+\\s+)?(?:kotak|hdfc|sbi|icici|axis|pnb|bob|bank|a/c|acct|account)", Pattern.CASE_INSENSITIVE),
        // 9. Card and POS Spends & debited at: 'done on Card XX1234 at <Merchant>', 'spent Rs. X at <Merchant>', 'debited at <Merchant>', 'purchase at <Merchant>'
        // e.g. "Txn of INR 1,200.00 done on Axis Bank Card XX1234 at RELIANCE DIGITAL on 25-09-26"
        Pattern.compile("(?:done\\s+on\\s+.*?card.*?\\s+at|spent\\s+.*?\\s+at|used\\s+.*?\\s+at|purchase\\s+(?:of\\s+.*?)?at|debited\\s+.*?\\s+at|made\\s+.*?\\s+at|txn\\s+(?:of\\s+.*?)?at)\\s+([A-Za-z0-9&.\\s'-]{2,35}?)(?:\\s+on|\\s+using|\\s+via|\\s+with|\\s+from|\\s+ref|\\s+avl|\\s+bal|\\.|\\n|,|;|$)", Pattern.CASE_INSENSITIVE),
        // 10. VPA address: 'to VPA name@bank', 'linked to VPA name@bank', 'towards VPA name@bank', 'UPI ID: name@bank'
        // e.g. "by A/c linked to VPA amazonpay@apl (UPI Ref no 426819283719)", "towards chaiwala@okaxis via UPI", "to VPA zomato.order@hdfcbank"
        Pattern.compile("(?:linked\\s+to\\s+VPA|to\\s+VPA|towards\\s+VPA|VPA\\s*:?\\s*|UPI\\s+ID\\s*:?\\s*|to\\s+upi\\s+id\\s*:?\\s*|towards|to)\\s*([a-zA-Z0-9._-]+)@[a-zA-Z0-9]+", Pattern.CASE_INSENSITIVE),
        // 11. 'towards <Merchant> on' or 'towards <Merchant> via' or 'towards <Merchant> Ref' (not followed by UPI/ or VPA)
        Pattern.compile("towards\\s+(?!UPI/)(?!VPA)([A-Za-z0-9&.\\s'-]{2,35}?)(?:\\s+on|\\s+via|\\s+using|\\s+ref|\\s+avl|\\s+bal|\\.|\\n|,|;|$)", Pattern.CASE_INSENSITIVE),
        // 12. Google Pay: "Paid ₹450 to Starbucks Coffee using HDFC Bank", "Paid to Starbucks Coffee"
        Pattern.compile("Paid\\s+(?:[₹$€£RsINR0-9,.]+\\s+)?(?:to|at|towards)\\s+([A-Za-z0-9&.\\s'-]{2,35}?)(?:\\s+using|\\s+via|\\s+from|\\s+on|\\s+was|\\s+ref|\\s+upi|\\.|\\n|,|\\(|\\)|$)", Pattern.CASE_INSENSITIVE),
        // 13. PhonePe / Paytm / BHIM: "Payment of Rs. 350 to Uber completed successfully", "Payment of ₹150.00 to Swiggy was successful"
        Pattern.compile("Payment\\s+(?:of\\s+.*?)?\\s*(?:to|at|towards)\\s+([A-Za-z0-9&.\\s'-]{2,35}?)(?:\\s+was|\\s+is|\\s+successful|\\s+completed|\\s+using|\\s+via|\\.|\\n|,|$)", Pattern.CASE_INSENSITIVE),
        // 14. Paytm: "Your payment of ₹250.00 to Freshmart is complete", "Money transferred: ₹500 to Priya"
        Pattern.compile("(?:Your\\s+)?payment\\s+of\\s+[₹$€£RsINR0-9,.]+\\s+to\\s+([A-Za-z0-9&.\\s'-]{2,35}?)(?:\\s+is|\\s+was|\\s+complete|\\s+done|\\.|\\n|,|$)", Pattern.CASE_INSENSITIVE),
        // 15. CRED: "₹1,890 paid towards Zara using CRED Pay", "Paid ₹650 at Blue Tokai"
        Pattern.compile("[₹$€£RsINR0-9,.]+\\s+paid\\s+(?:towards|to|at)\\s+([A-Za-z0-9&.\\s'-]{2,35}?)(?:\\s+using|\\s+via|\\s+on|\\s+was|\\.|\\n|,|$)", Pattern.CASE_INSENSITIVE),
        // 16. Sent / Transferred
        Pattern.compile("(?:Sent|Transferred)\\s+(?:[₹$€£RsINR0-9,.]+\\s+)?to\\s+([A-Za-z0-9&.\\s'-]{2,35}?)(?:\\s+via|\\s+using|\\s+successful|\\s+completed|\\s+ref|\\.|\\n|,|$)", Pattern.CASE_INSENSITIVE),
        // 17. ATM withdrawal
        Pattern.compile("(?:withdrawn\\s+at|atm\\s+w/d\\s+(?:at)?)\\s+([A-Za-z0-9&.\\s'-]{2,35}?)(?:\\s+on|\\s+using|\\.|\\n|,|$)", Pattern.CASE_INSENSITIVE)
    )

    // Sender / Source Extraction Patterns (Credit)
    private val CREDIT_SOURCE_PATTERNS = listOf(
        // Bank SMS UPI Info / NEFT / IMPS source: "Info: NEFT*123*Employer Corp", "Info: UPI/Refund/Swiggy", "towards UPI/4268/Priya"
        Pattern.compile("(?:info:\\s*|towards\\s+)?(?:NEFT|IMPS|UPI)/(?:[0-9]{4,16}/|[a-zA-Z0-9]+/)?(?:Refund/)?([A-Za-z0-9&.\\s'-]{2,35}?)(?:/[A-Za-z0-9]+|/|\\.|\\n|,|;|\\s+bal|\\s+avl|\\s+ref|\\s+on|\\s+via|$)", Pattern.CASE_INSENSITIVE),
        // "transfer from Rahul", "salary from Employer Inc", "received from Rahul", "refund from Swiggy"
        Pattern.compile("(?:transfer\\s+from|salary\\s+from|received\\s+(?:.*\\s+)?from|refund\\s+(?:of\\s+.*?)?from)\\s+([A-Za-z0-9&.\\s'-]{2,35}?)(?:\\s+on|\\s+via|\\s+ref|\\s+avail|\\.|\\n|,|$)", Pattern.CASE_INSENSITIVE),
        // "credited by Priya", "by transfer Priya", "by Salary/Employer Inc"
        Pattern.compile("(?:credited\\s+by|by\\s+(?:transfer|salary)?/?)\\s*([A-Za-z0-9&.\\s'-]{2,35}?)(?:\\s+on|\\s+via|\\s+ref|\\.|\\n|,|$)", Pattern.CASE_INSENSITIVE),
        // "from UPI txn from Priya" or general "from ..."
        Pattern.compile("from\\s+([A-Za-z0-9&.\\s'-]{2,35}?)(?:\\s+on|\\s+via|\\s+ref|\\s+avail|\\.|\\n|,|$)", Pattern.CASE_INSENSITIVE)
    )

    /**
     * Checks if a notification originates from an SMS app, Bank SMS sender, or official financial/UPI app.
     */
    fun isBankOrSmsOrPaymentApp(packageName: String, title: String?, text: String?): Boolean {
        val lowerPkg = packageName.lowercase()
        val lowerTitle = (title ?: "").lowercase()
        val lowerText = (text ?: "").lowercase()

        // 1. Check if it's an SMS/MMS application
        if (SMS_PACKAGE_INDICATORS.any { lowerPkg.contains(it) }) {
            return true
        }

        // 2. Check if sender title indicates a known Bank or Financial SMS header
        if (BANK_SENDER_PATTERNS.any { lowerTitle.contains(it) || lowerTitle.endsWith("bk") || lowerTitle.endsWith("inb") }) {
            return true
        }

        // 3. Check if body mentions explicit Bank Account structures (e.g. A/c, Account XX1234, Bank)
        if ((lowerText.contains("a/c") || lowerText.contains("acct") || lowerText.contains("account")) &&
            (lowerText.contains("debited") || lowerText.contains("credited") || lowerText.contains("bank"))
        ) {
            return true
        }

        // 4. Accept supported UPI / payment apps
        return SUPPORTED_UPI_PACKAGES.any { lowerPkg.contains(it) } ||
                lowerPkg.contains("paisa") ||
                lowerPkg.contains("phonepe") ||
                lowerPkg.contains("paytm") ||
                lowerPkg.contains("cred") ||
                lowerPkg.contains("amazon") ||
                lowerPkg.contains("bhim")
    }

    /**
     * Parses notification content into a structured DetectedPayment object.
     * Accurately determines if amount is CREDITED or DEBITED and extracts financial attributes.
     */
    fun parse(
        packageName: String,
        title: String?,
        text: String?,
        smsAndBankOnly: Boolean = false,
        allowEmailAlerts: Boolean = false,
        emailAlertMode: EmailAlertMode = EmailAlertMode.UP_TO_500_DEBITS,
        emailMaxAmount: Double = EmailAlertMode.DEFAULT_EMAIL_THRESHOLD
    ): DetectedPayment? {
        val isEmailSource = isEmailApp(packageName)

        // 1. Ignore email clients unless the user explicitly enabled Email Alerts in Settings
        if (isEmailSource && !allowEmailAlerts) {
            return null
        }

        // 2. Ignore non-financial system apps
        if (SYSTEM_IGNORED_PACKAGES.any { packageName.startsWith(it, ignoreCase = true) }) {
            return null
        }

        val combined = listOfNotNull(title, text).joinToString(" ").trim()
        if (combined.isEmpty()) return null

        val lower = combined.lowercase()

        // 3. Verify sender source (emails must strictly look like verified bank/UPI alerts)
        if (isEmailSource) {
            if (!isVerifiedBankEmail(title, text)) {
                return null
            }
        } else {
            if (!isBankOrSmsOrPaymentApp(packageName, title, combined)) {
                return null
            }
            // If user set strict bank-SMS-only mode, only allow SMS and direct bank apps
            if (smsAndBankOnly && !SMS_PACKAGE_INDICATORS.any { packageName.contains(it, ignoreCase = true) } &&
                !BANK_SENDER_PATTERNS.any { (title ?: "").contains(it, ignoreCase = true) }
            ) {
                return null
            }
        }

        // 4. Reject non-financial false positives (battery, wifi, storage, OTPs)
        if (NON_FINANCIAL_KEYWORDS.any { lower.contains(it) }) {
            return null
        }

        // FIX: Reject failed, declined, cancelled, reversed, or unsuccessful payment notifications so they are never logged as expenses
        val isFailedOrCancelledPayment = lower.contains("payment failed") ||
                lower.contains("transaction failed") ||
                lower.contains("txn failed") ||
                lower.contains("transfer failed") ||
                lower.contains("was declined") ||
                lower.contains("is declined") ||
                lower.contains("payment declined") ||
                lower.contains("transaction declined") ||
                lower.contains("txn declined") ||
                lower.contains("unsuccessful") ||
                lower.contains("could not be processed") ||
                lower.contains("could not be completed") ||
                lower.contains("not completed") ||
                lower.contains("payment cancelled") ||
                lower.contains("payment canceled") ||
                lower.contains("transaction cancelled") ||
                lower.contains("transaction canceled") ||
                lower.contains("txn cancelled") ||
                lower.contains("timed out") ||
                lower.contains("insufficient funds") ||
                lower.contains("insufficient balance") ||
                lower.contains("wrong upi pin") ||
                lower.contains("invalid upi pin") ||
                (lower.contains("failed") && !lower.contains("debited") && !lower.contains("credited")) ||
                (lower.contains("declined") && !lower.contains("debited") && !lower.contains("credited")) ||
                (lower.contains("reversed") && !lower.contains("credited"))

        if (isFailedOrCancelledPayment) {
            return null
        }

        // 5. Unconditionally reject promotional CTAs, loan offers, credit limit increases, recharge offers, and bill reminders
        val hasActualDebitCompletion = lower.contains("debited") ||
                lower.contains("paid ") ||
                lower.contains("spent ") ||
                lower.contains("sent ") ||
                lower.contains("txn of") ||
                lower.contains("transaction of") ||
                lower.contains("credited")

        val hasDefiniteMarketingCta = lower.contains("apply now") ||
                lower.contains("click here to apply") ||
                lower.contains("use code ") ||
                lower.contains("use coupon") ||
                lower.contains("coupon code") ||
                lower.contains("promo code") ||
                lower.contains("pre-approved") ||
                lower.contains("pre approved") ||
                lower.contains("credit card limit increased") ||
                lower.contains("credit limit enhanced") ||
                lower.contains("credit limit on your credit card") ||
                lower.contains("upgrade your card") ||
                lower.contains("upgrade your debit card") ||
                lower.contains("recharge now") ||
                lower.contains("win up to") ||
                lower.contains("spin & win") ||
                lower.contains("spin and win") ||
                lower.contains("lucky draw") ||
                (!hasActualDebitCompletion && lower.contains("scratch card")) ||
                lower.contains("start a sip") ||
                lower.contains("start sip") ||
                lower.contains("open demat") ||
                lower.contains("bill due alert") ||
                lower.contains("bill due on") ||
                lower.contains("pay before due date") ||
                lower.contains("due date is") ||
                (lower.contains("bill of") && lower.contains("due")) ||
                (lower.contains("minimum amount due") || lower.contains("total amount due")) ||
                (lower.contains("recharge with") && (lower.contains("get") || lower.contains("free") || lower.contains("cashback"))) ||
                (lower.contains("recharge of") && (lower.contains("get") || lower.contains("cashback"))) ||
                (!hasActualDebitCompletion && lower.contains("spend") && (lower.contains("and get") || lower.contains("to get") || lower.contains("voucher"))) ||
                (!hasActualDebitCompletion && lower.contains("shop") && (lower.contains("and get") || lower.contains("to get"))) ||
                (lower.contains("loan") && lower.contains("approved") && !lower.contains("credited to"))

        if (hasDefiniteMarketingCta) {
            return null
        }

        val hasPromotionalKeyword = PROMOTIONAL_AND_OFFER_KEYWORDS.any { lower.contains(it) } ||
                PROMOTIONAL_REGEX_PATTERNS.any { it.matcher(combined).find() }

        // 6. Extract Amount (skip matches immediately preceded by balance/limit labels)
        var amount: Double? = null
        val balancePrefixRegex = Regex("(?:avl\\.?|avail\\.?|available|updated|remaining|total|closing|current)?\\s*(?:bal(?:ance)?|limit)\\s*(?:is|:|=)?\\s*(?:inr|rs\\.?|usd|eur|gbp|[₹$€£])?\\s*$", RegexOption.IGNORE_CASE)
        for (pattern in AMOUNT_PATTERNS) {
            val matcher = pattern.matcher(combined)
            while (matcher.find()) {
                val matchStart = matcher.start()
                val preceding = combined.substring((matchStart - 28).coerceAtLeast(0), matchStart)
                if (balancePrefixRegex.containsMatchIn(preceding)) {
                    continue
                }
                val group = matcher.group(1)?.replace(",", "")?.trim()
                val parsed = group?.toDoubleOrNull()
                if (parsed != null && parsed > 0.0) {
                    amount = parsed
                    break
                }
            }
            if (amount != null) break
        }

        // FIX: Validate amount bounds (must be positive and within realistic transaction limit <= 99,999,999.99)
        if (amount == null || amount <= 0.0 || amount > 99_999_999.99 || amount.isNaN() || amount.isInfinite()) {
            return null
        }

        // 7. Determine whether transaction is CREDIT or DEBIT
        val isCreditPatternFound = CREDIT_PATTERNS.any { it.matcher(combined).find() }
        val isDebitPatternFound = DEBIT_PATTERNS.any { it.matcher(combined).find() }

        if (!isCreditPatternFound && !isDebitPatternFound) {
            return null
        }

        // For a valid debit transaction: must have unambiguous past-tense debit confirmation
        val hasConcreteDebitAction = lower.contains("debited") ||
                lower.contains("paid to") ||
                lower.contains("you paid") ||
                lower.contains("paid ₹") || lower.contains("paid rs") || lower.contains("paid inr") ||
                lower.contains("sent rs") || lower.contains("sent inr") || lower.contains("sent ₹") ||
                (lower.contains("sent") && (lower.contains("from") || lower.contains("to"))) ||
                (lower.contains("payment of") && (lower.contains("successful") || lower.contains("completed") || lower.contains("done") || lower.contains("complete") || lower.contains("was"))) ||
                (lower.contains("spent") && (lower.contains("at ") || lower.contains("on your") || lower.contains("done on"))) ||
                (lower.contains("txn of") && (lower.contains("done") || lower.contains("at ") || lower.contains("successful"))) ||
                lower.contains("withdrawn at") || lower.contains("atm w/d")

        // For a valid credit transaction:
        val hasConcreteCreditAction = lower.contains("credited") ||
                lower.contains("salary") ||
                lower.contains("refund") ||
                lower.contains("received from") ||
                lower.contains("money received") ||
                lower.contains("inward remittance")

        // If it has any promotional keywords and lacks explicit completed debit or credit confirmation, reject it
        if (hasPromotionalKeyword && (!hasConcreteDebitAction && !hasConcreteCreditAction)) {
            return null
        }

        // Determine credit vs debit:
        val hasExplicitCreditPhrase = lower.contains("credited") ||
            lower.contains("salary") ||
            lower.contains("refund") ||
            lower.contains("money received") ||
            lower.contains("received from")
        val hasExplicitDebitPhrase = lower.contains("debited") ||
            lower.contains("paid to") ||
            lower.contains("you paid") ||
            lower.contains("spent at") ||
            (lower.contains("payment of") && !lower.contains("received"))
        val isDebit: Boolean = when {
            hasExplicitDebitPhrase -> true
            hasExplicitCreditPhrase -> false
            isDebitPatternFound && !isCreditPatternFound -> true
            isCreditPatternFound && !isDebitPatternFound -> false
            else -> true // Fallback to debit if mixed
        }

        // 7b. Enforce selected Email Alert capture mode (e.g. debits up to ₹500, all amounts, or custom debit limit)
        if (isEmailSource) {
            val allowedByMode = when (emailAlertMode) {
                EmailAlertMode.UP_TO_500_DEBITS -> isDebit && amount <= EmailAlertMode.DEFAULT_EMAIL_THRESHOLD
                EmailAlertMode.CUSTOM_DEBIT_LIMIT -> {
                    val cap = if (emailMaxAmount.isFinite() && emailMaxAmount > 0.0) {
                        emailMaxAmount
                    } else {
                        EmailAlertMode.DEFAULT_EMAIL_THRESHOLD
                    }
                    isDebit && amount <= cap
                }
                EmailAlertMode.ALL_AMOUNTS -> true
            }
            if (!allowedByMode) {
                return null
            }
        }

        // 8. Determine Payment Method
        val paymentMethod = PaymentMethod.fromPackage(packageName)

        // 9. Extract Merchant / Payee / Source
        var merchantOrSource = ""
        val patternsToUse = if (isDebit) DEBIT_MERCHANT_PATTERNS else CREDIT_SOURCE_PATTERNS

        for (pattern in patternsToUse) {
            val m = pattern.matcher(combined)
            if (m.find()) {
                val candidate = m.group(1)?.trim()
                if (!candidate.isNullOrBlank() && candidate.length > 1) {
                    if (!isGenericNonMerchant(candidate)) {
                        merchantOrSource = candidate
                        break
                    }
                }
            }
        }

        // If merchant not found by regex, extract smartly from title only if title is NOT a bank name
        if (merchantOrSource.isBlank()) {
            if (title != null && !isBankSenderOrHeader(title) &&
                !isGenericNonMerchant(title) &&
                !title.contains("Paid", ignoreCase = true) &&
                !title.contains("Payment", ignoreCase = true) &&
                !title.contains("Alert", ignoreCase = true) &&
                !title.contains("Debit", ignoreCase = true) &&
                !title.contains("Credit", ignoreCase = true) &&
                !title.contains("Google Pay", ignoreCase = true) &&
                !title.contains("PhonePe", ignoreCase = true) &&
                !title.contains("Paytm", ignoreCase = true) &&
                !title.contains("CRED", ignoreCase = true) &&
                !title.contains("BHIM", ignoreCase = true) &&
                title.length in 2..30
            ) {
                merchantOrSource = title.trim()
            }
        }

        // Clean up merchant name
        merchantOrSource = merchantOrSource
            .replace(Regex("(?i)\\s+(via|using|from|on\\s+your|on|was|is|successful|completed|ref\\b|ref\\s+no|upi|card|a/c|ending|avl|bal|avail).*"), "")
            .replace(Regex("(?i)^(UPI[-/:]\\s*(?:[0-9]+/|[a-zA-Z0-9]+/)*(?:Refund/)?|VPS\\*\\s*|BIL\\*\\s*|INF\\*\\s*|MOB\\*\\s*|POS\\*\\s*)"), "")
            .replace(Regex("[.,:;]+$"), "")
            .trim()

        if (merchantOrSource.contains("@")) {
            merchantOrSource = merchantOrSource.substringBefore("@").trim()
        }

        // Clean out common UPI payment gateway / technical suffixes
        merchantOrSource = merchantOrSource
            .replace(Regex("(?i)\\.(order|orders|gw|india|retail|pay|upi|bbps|app|service|services|merchant)$"), "")
            .replace(Regex("(?i)-(paytm|upi|phonepe|gpay|icici|hdfc|sbi|axis)$"), "")

        // Clean trailing digits if name has at least 3 letters (e.g. swiggy123 -> swiggy)
        if (merchantOrSource.matches(Regex("(?i)^[a-z]{3,}[0-9]+$"))) {
            merchantOrSource = merchantOrSource.replace(Regex("[0-9]+$"), "").trim()
        }

        if (merchantOrSource.contains("_") || merchantOrSource.contains(".")) {
            merchantOrSource = merchantOrSource.replace("_", " ").replace(".", " ").trim()
        }

        // Canonical names for common UPI handles
        val lowerMerchant = merchantOrSource.lowercase()
        merchantOrSource = when {
            lowerMerchant == "amazonpay" || lowerMerchant == "amazon pay" -> "Amazon Pay"
            lowerMerchant == "googlepay" || lowerMerchant == "gpay" -> "Google Pay"
            lowerMerchant == "phonepe" -> "PhonePe"
            lowerMerchant == "paytm" -> "Paytm"
            lowerMerchant == "bharatpe" -> "BharatPe"
            lowerMerchant == "cred" -> "CRED"
            lowerMerchant == "swiggy" -> "Swiggy"
            lowerMerchant == "zomato" -> "Zomato"
            lowerMerchant == "starbucks" -> "Starbucks"
            lowerMerchant == "netflix" -> "Netflix"
            lowerMerchant == "spotify" -> "Spotify"
            lowerMerchant == "blinkit" -> "Blinkit"
            lowerMerchant == "zepto" -> "Zepto"
            lowerMerchant == "uber" -> "Uber"
            lowerMerchant == "ola" -> "Ola"
            else -> {
                merchantOrSource.split(" ")
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { word ->
                        if (word.all { it.isUpperCase() } && word.length > 3) {
                            word.lowercase().replaceFirstChar { it.titlecase(Locale.getDefault()) }
                        } else {
                            word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
                        }
                    }
            }
        }

        if (merchantOrSource.length > 30) {
            merchantOrSource = merchantOrSource.substring(0, 30).trim()
        }

        if (merchantOrSource.isBlank() || isBankSenderOrHeader(merchantOrSource) || isGenericNonMerchant(merchantOrSource)) {
            merchantOrSource = if (isDebit) {
                if (paymentMethod == PaymentMethod.BANK_UPI) "UPI Payment" else "${paymentMethod.displayName} Payee"
            } else {
                "Bank Credit / Deposit"
            }
        }

        val isAtm = (lower.contains("atm") || lower.contains("cash wdl") || lower.contains("cash withdrawal")) &&
                (lower.contains("withdrawn") || lower.contains("w/d") || lower.contains("dispensed") || lower.contains("debited"))

        if (isAtm) {
            merchantOrSource = "ATM Cash Withdrawal"
        }

        return DetectedPayment(
            amount = amount,
            merchantOrPayee = merchantOrSource,
            // FIX: ATM withdrawals are digital bank debits that replenish physical cash (via confirmAtmWithdrawal),
            // so do NOT mark them as PaymentMethod.CASH (isCash = true) or they get double-counted as cash spent
            paymentMethod = if (isAtm && paymentMethod.isCash) PaymentMethod.BANK_UPI else paymentMethod,
            rawText = combined,
            isDebit = isDebit,
            isAtmWithdrawal = isAtm
        )
    }
}
