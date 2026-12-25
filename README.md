<div align="center">

<img src="app/src/main/res/drawable/app_logo.png" alt="PaisaWise Logo" width="112" height="112" />

# PaisaWise

**Offline-first smart expense tracker, budget planner & payment alert parser for Android.**

*Automatically capture bank SMS, UPI, and email payment alerts on-device — no internet permission, no cloud sync, no login required.*

<p>
  <img src="https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024%2B)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Platform: Android 7.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.2.10" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose Material 3" />
  <img src="https://img.shields.io/badge/Room%20DB-2.7.0-0F172A?style=flat-square&logo=sqlite&logoColor=white" alt="Room Database 2.7.0" />
  <img src="https://img.shields.io/badge/Internet%20Permission-None-10B981?style=flat-square" alt="No Internet Permission" />
</p>

[Features](#-features) • [Role Modes](#-role-adaptive-experience) • [Privacy](#-privacy--permissions) • [Architecture](#-architecture--tech-stack) • [Getting Started](#-getting-started) • [Testing](#-testing)

</div>

---

## Why PaisaWise?

Most expense trackers ask for your email credentials, bank logins, or cloud account — and upload your financial life to remote servers. **PaisaWise takes the opposite approach:**

- **Zero Internet Permission** — `android.permission.INTERNET` is not declared in `AndroidManifest.xml`. All parsing, analytics, PDF generation, QR codes, and backups happen strictly on your device.
- **No Account Required** — Works immediately with local Room SQLite storage (`paisawise.db`) and plain local JSON backup/restore.
- **Built for Everyday Spending** — Combines automatic payment notification capture with 1-tap quick logging, daily cash reminders, and manual entry for cash or banks that don't send alerts.
- **Adapts to How You Manage Money** — Dedicated **Student**, **Employee**, and **Business Owner** modes change budgeting rules, theme accents, tags, calculators, and reports.

---

## ✨ Features

### 🔔 Smart On-Device Auto-Detection
- Reads incoming notifications via Android's `NotificationListenerService` — **no `READ_SMS` permission and no email login needed**.
- Captures both **debits and credits** from:
  - **UPI & Payment Apps**: Google Pay, PhonePe, Paytm, Amazon Pay, CRED, BHIM / NPCI
  - **Bank SMS Alerts**: Automatically enriches generic bank alerts by checking active UPI notifications for the merchant/payee name
  - **Bank Email Alerts**: Gmail, Outlook, Samsung Mail, Yahoo Mail, ProtonMail, Thunderbird, K-9 Mail, Zoho Mail, Fastmail, and more
- **Configurable Email Alert Modes**: `Up to 500`, `All Amounts`, or `Custom Limit` (ideal for banks that only email small UPI debits).
- **Cross-Channel Deduplication**: `15-minute` window for SMS/UPI alerts and `5-minute` window for email alerts so the same transaction isn't logged twice.
- **Smart Noise Filtering**: Filters out OTPs, loan/card promos, cashback offers, bill-due reminders, and non-financial notifications.
- **1-Tap Notification Actions**: Categorize straight from the notification shade — debits (`Food`, `Ride/Fuel`, `Grocery`) and credits (`Salary`, `Refund`, `Income`).
- **ATM Withdrawal Prompt**: Detects ATM withdrawals and prompts you to update your Cash-in-Hand wallet.

### 🏠 Home Command Center & Safe-to-Spend
- **Safe-to-Spend Hero Card** with live pacing badge (`Comfortable`, `Careful`, `Over Budget`) and a tap-to-open **Daily Allowance Breakdown** sheet.
- **Fintech Hero Card** with a privacy mask toggle (`₹•••`).
- **1-Tap Quick Logger** with instant chips (`Chai ₹20`, `Auto ₹50`, `Lunch ₹150`, `Groceries ₹300`).
- **Floating Bottom Dock** with 4 core tabs, a quick-action launcher, and a More Hub (plus a responsive landscape navigation rail).

### 💵 Cash Wallet, Daily Reminders & Manual Entry
- **Cash-in-Hand Wallet Card** tracking live balance, capacity bar, remaining percentage, and overdraw status.
- **Quick Cash Bottom Sheet** for 5-second cash logging.
- **Daily Cash Reminder** (defaults to `9:00 PM`, customizable) with `Quick Cash Log`, `Snooze 1h`, and `Dismiss` actions — automatically rescheduled across device reboot, clock changes, and timezone changes.
- **Full Manual Entry** in Records for cash spends or banks that don't send SMS/email alerts for debits or credits.

### 🧾 Records, Budgets & Auto-Tag Rules
- **Records**: Instant search, category/type filters, custom tags (`#Friends`, `#Work`, `#TaxDeductible`, etc.), delete with **Undo**, and UTF-8 CSV export.
- **Budgets**: Inline overall & per-category cap editing with role-aware presets.
- **Auto-Tag Rules**: Keyword-to-tag & category automation (`AutoTagEngine`) with built-in presets (Commute, Medical, Dining, Broadband/Utilities, Tax-Saving Investments) and a live rule tester.

### 🔄 Subscriptions & Auto-Recurring Detection
- Tracks active subscriptions with monthly burn calculation (`Weekly`, `Monthly`, `Quarterly`, `Yearly`).
- **Automatic Recurring Detection** (`RecurringDetectionEngine`) normalizes merchant names and spots repeated debits within an `8%` amount tolerance, surfacing them in an action banner for one-tap tracking.

### 🤝 Split Bills & On-Device UPI QR Codes
- Split expenses across group members with per-person settlement toggles and WhatsApp sharing.
- Generates scannable `upi://pay` QR codes completely offline using **ZXing**.

### 📊 Analytics & Spending Health Score
- **0–100 Spending Health Score** (`Excellent`, `Healthy`, `Fair`, `Needs Attention`) calculated from budget discipline, daily burn stability, and subscription burden.
- **50 / 30 / 20 Breakdown Meter** (Needs / Wants / Savings) scoped to the current calendar month.
- Interactive **Donut Chart**, **Category Bar Chart**, and **Weekly Bar Chart**.

### 🧮 Calculator & Statement Exports
- **Built-in Calculator** for quick bill-split math and role-gated Tax/GST calculations.
- **A4 PDF & CSV Reports** (`PdfReportGenerator` & `ReportExporter`) with category breakdowns, cash vs. digital split, itemized ledger, custom date ranges, and Financial Year filtering (Employee & Business Owner).

### 📱 Widgets, Quick Settings Tile & Security
- **3 Home Screen AppWidgets**:
  - `PaisaWise Budget Overview`
  - `PaisaWise Safe-to-Spend Gauge`
  - `PaisaWise 1-Tap Quick Logger`
- **Quick Settings Tile**: `Add Expense` (`QuickAddTileService`) right from your Android notification panel.
- **Biometric App Lock**: Native Android `BiometricPrompt` lock screen (`USE_BIOMETRIC`).

### 🎨 Themes, Currencies & Backups
- **Theme Modes**: Dark, Light, or System — plus role-adaptive color palettes powered by the **Outfit** typeface.
- **9 Currencies**: `₹` (INR), `$` (USD), `€` (EUR), `£` (GBP), `¥` (JPY/CNY), `C$` (CAD), `A$` (AUD), `د.إ` (AED), `﷼` (SAR).
- **Local Backup & Restore**: Plain JSON backup files and SQLite storage diagnostics via `LocalDeviceStorageManager`.

---

## 🎭 Role-Adaptive Experience

Choose a role during onboarding (or switch anytime) to tailor the entire app to your workflow:

| Feature | 🎓 Student | 💼 Employee | 🏢 Business Owner |
| :--- | :--- | :--- | :--- |
| **Accent Palette** | Emerald (`#10B981`) | Cyan (`#06B6D4`) | Amber (`#F59E0B`) |
| **Credit Handling** | Friend paybacks **offset expenses & restore budget** (`PAYBACK_OFFSET`) | Mid-month credits stay **queued until next month** (`NEXT_MONTH_QUEUE`) | Incoming payments count toward **live net cashflow** (`LIVE_CASHFLOW`) |
| **Dock Focus** | Splits in dock (no taxes/bills) | Bills & Claims | Bills, Invoices & Tax |
| **Preset Tags** | `#Friends`, `#Trip`, `#Food`, `#Hostel`, `#College`, `#Payback` | `#Work`, `#Reimbursable`, `#TaxDeductible`, `#Health`, `#Trip` | `#Invoice`, `#Client`, `#TaxDeductible`, `#Reimbursable`, `#Vendor` |
| **Calculator** | Instant bill splitting | Split bills + Tax/GST | Invoices, GST & bill splits |
| **Reports** | Spending & Paybacks (no FY filter) | Reports & Claims (with FY filter) | Cashflow & Tax Reports (with FY filter) |

---

## 🧮 How Safe-to-Spend Works

`SafeToSpendEngine` dynamically calculates your daily budget from the remaining month budget minus upcoming recurring bills:

```text
Remaining Monthly Budget = max(0, Monthly Budget − Month Total Spent)
Discretionary Pool       = max(0, Remaining Monthly Budget − Upcoming Active Subscriptions This Month)
Daily Allowance          = Discretionary Pool ÷ Days Remaining in Month  (falls back to Remaining Budget ÷ Days Remaining)
```

| Status | Condition |
| :--- | :--- |
| **Comfortable** | Today's spend is `< 75%` of daily allowance |
| **Careful** | Today's spend is `75% – 100%` of daily allowance |
| **Over Budget** | Today's spend exceeds daily allowance or monthly budget is exhausted |

---

## 🔒 Privacy & Permissions

**Explicitly NOT requested:** `INTERNET`, `ACCESS_NETWORK_STATE`, `READ_SMS`, `RECEIVE_SMS`, `READ_CONTACTS`, `CAMERA`, or `ACCESS_FINE_LOCATION`.

| Permission | Why It's Used |
| :--- | :--- |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Optional access to parse payment alerts (bank SMS, UPI, email notifications) locally on-device |
| `POST_NOTIFICATIONS` | Categorization prompts for detected payments and daily cash reminders |
| `SCHEDULE_EXACT_ALARM` | Fires the daily cash reminder at your chosen time |
| `RECEIVE_BOOT_COMPLETED` | Reschedules your daily cash reminder after device restart |
| `VIBRATE` | Subtle feedback for notifications and interactions |
| `USE_BIOMETRIC` | Optional fingerprint/face lock via native Android `BiometricPrompt` |
| `BIND_QUICK_SETTINGS_TILE` | Enables the `Add Expense` Quick Settings tile |

> **Storage Note:** Data is stored locally in a standard Room SQLite database (`paisawise.db`), and local backups are exported as plain JSON files under app storage (`paisawise_backups`). Backups are not encrypted at rest — store exported files carefully.

---

## 🏗️ Architecture & Tech Stack

```mermaid
flowchart LR
    A["Bank SMS / UPI / Email Notifications"] --> B["PaymentNotificationListenerService"]
    B --> C["PaymentNotificationParser (Filter & Enrich)"]
    C --> D["ExpenseRepository (Deduplicate)"]
    E["Manual / Quick Cash / Widgets / Tile"] --> D
    D --> F["Room SQLite (paisawise.db)"]
    F --> G["Engines (SafeToSpend · SpendingHealth · Recurring · AutoTag)"]
    F --> H["ExpenseViewModel (StateFlow)"]
    G --> H
    H --> I["Jetpack Compose UI (Material 3)"]
    H --> J["PDF / CSV Reports & Local JSON Backup"]
```

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin `2.2.10` (Java `11` bytecode target) |
| **UI Framework** | Jetpack Compose (BOM `2024.09.00`), Material 3, Navigation Compose `2.8.9` |
| **Architecture** | MVVM (`ExpenseViewModel` + `StateFlow` + `ExpenseRepository`) |
| **Local Database** | Room `2.7.0` with KSP `2.3.6` (Schema v4 with `1→2`, `2→3`, `1→3`, `3→4` migrations) |
| **Async** | Kotlin Coroutines `1.10.2` |
| **QR Codes** | ZXing Core `3.5.3` |
| **Biometrics** | AndroidX Biometric `1.2.0-alpha05` |
| **Build System** | Gradle `9.3.1`, AGP `9.1.1`, `compileSdk 36`, `targetSdk 36`, `minSdk 24` |
| **Testing** | JUnit 4, Coroutines Test, Robolectric `4.16.1`, Roborazzi `1.59.0`, Compose UI Test |

---

## 📁 Project Structure

```text
.
├── app/
│   ├── build.gradle.kts              # App config, SDK levels, dependencies & signing
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml   # Permissions, services, widgets, receivers & activities
│       │   ├── java/com/example/
│       │   │   ├── data/
│       │   │   │   ├── local/        # Room entities, DAOs, AppDatabase, UserSettings & LocalDeviceStorageManager
│       │   │   │   └── repository/   # ExpenseRepository (deduplication, cash & role logic)
│       │   │   ├── model/            # AppRole, Category, DetectedPayment, EmailAlertMode, PaymentApp
│       │   │   ├── parser/           # PaymentNotificationParser
│       │   │   ├── receiver/         # CashReminderReceiver, NotificationActionReceiver
│       │   │   ├── reminder/         # CashReminderManager
│       │   │   ├── service/          # PaymentNotificationListenerService, QuickAddTileService
│       │   │   ├── ui/
│       │   │   │   ├── components/   # Cards, charts, dialogs, sheets, dock & lock screen
│       │   │   │   ├── screens/      # Dashboard, Transactions, Budgets, Splits, Subscriptions, Analytics, Reports, Settings, About, Onboarding
│       │   │   │   └── theme/        # RoleTheme, Color, Glassmorphism, Type (Outfit)
│       │   │   ├── util/             # SafeToSpend, SpendingHealth, RecurringDetection, AutoTag, RoleBudget, PDF, CSV, QR, Biometric
│       │   │   ├── viewmodel/        # ExpenseViewModel
│       │   │   └── widget/           # 3 Home Screen AppWidgetProviders
│       │   └── res/                  # Drawables, Outfit font, widget layouts & XML configs
│       ├── test/                     # Unit, parser, simulation, E2E & Roborazzi screenshot tests
│       └── androidTest/              # Instrumented tests
├── gradle/libs.versions.toml         # Version catalog
├── ad/                               # Companion Remotion launch-ad video project (optional)
├── FEATURES.md                       # Verified feature inventory
├── build.gradle.kts
└── settings.gradle.kts
```

---

## 🚀 Getting Started

### Prerequisites

- **Android Studio** (recent version supporting AGP `9.1.1` & API `36`)
- **JDK 11+** (or Android Studio's bundled JBR)
- **Android SDK 36** (minimum device/emulator API `24` / Android 7.0)

### Build & Run (Debug)

1. **Clone the repository**
   ```bash
   git clone https://github.com/<your-username>/<your-repo-name>.git
   cd <your-repo-name>
   ```

2. **Open in Android Studio**
   - Open the root directory as a Gradle project and let Gradle sync.
   - Select your device or emulator (API 24+) and click **Run**.

3. **Or build from the command line**
   ```bash
   ./gradlew assembleDebug
   ```
   The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

   > **Note:** On Windows, run from Android Studio or use Git Bash / WSL if invoking `./gradlew` directly, as only the Unix `gradlew` wrapper script is included.

4. **Enable Auto-Detection on your device**
   - Open **PaisaWise → Settings → Notification Access** (or Android **Settings → Apps → Special app access → Notification access**).
   - Toggle **PaisaWise Payment Detector** **ON**.
   - Grant **Notifications** permission so 1-tap categorization prompts and daily cash reminders can appear.

### Optional: Release Signing

Release builds in `app/build.gradle.kts` read signing credentials from environment variables:

```bash
export KEYSTORE_PATH=/path/to/my-upload-key.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password
./gradlew assembleRelease
```

### Optional: Companion Promo Ad Project (`ad/`)

The `ad/` folder contains a standalone **Remotion** project used to render PaisaWise launch videos:

```bash
cd ad
npm install
npm run studio      # Preview in Remotion Studio
npm run render:all  # Render 9:16, 16:9 & 30s highlight MP4s
```

---

## 🧪 Testing

Run the unit test suite (including Robolectric & parser tests):

```bash
./gradlew testDebugUnitTest
```

Included test suites under `app/src/test/java/com/example/`:

- `PaymentNotificationParserTest` — UPI & bank SMS parsing, promo/OTP rejection
- `EmailAlertParsingTest` — bank email detection & alert mode thresholds
- `RoleBudgetEngineTest` — role-specific credit handling & budget calculations
- `RoleThemePaletteTest` — dark/light role palette verification
- `PreLaunchEndToEndTest` & `FullAppSimulationTest` — end-to-end app workflows
- `GreetingScreenshotTest` — Roborazzi screenshot regression test

---

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feat/your-feature`)
3. Commit your changes (`git commit -m "Add your feature"`)
4. Run `./gradlew testDebugUnitTest` to make sure tests pass
5. Open a Pull Request

---

## 📄 License

Copyright © 2026 Kevin Umrigar. **All Rights Reserved — Personal Use Only.**

Anyone may download and use the official **PaisaWise** app for free for personal, non-commercial use. You may **not** modify, rebrand, redistribute, sell, republish, or claim authorship of this app or its code without written permission. See [LICENSE](LICENSE) for full terms.

---

<div align="center">

Built with ❤️ using **Kotlin** and **Jetpack Compose**

</div>
