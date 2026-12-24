package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.ExpenseEntity
import java.io.File
import java.io.FileOutputStream
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

/**
 * Paisa Wise Financial Statement & Monthly Report Exporter.
 * Generates an executive-grade financial statement with balanced operational metrics,
 * category distribution donut chart, spending trend line chart, itemized ledger with debit/credit indicators,
 * and the center KU monogram developer credit.
 */
object ReportExporter {

    private fun rgbColor(r: Int, g: Int, b: Int): Int =
        (0xFF shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)

    // Paisa Wise Executive Palette
    private val COLOR_BRAND_PRIMARY = rgbColor(30, 96, 255)   // #1E60FF Electric Wise Blue
    private val COLOR_BRAND_SECONDARY = rgbColor(37, 99, 235) // #2563EB Royal Blue
    private val COLOR_DARK_NAVY = rgbColor(15, 23, 42)        // #0F172A Slate 900
    private val COLOR_TEXT_DARK = rgbColor(30, 41, 59)        // #1E293B Slate 800
    private val COLOR_TEXT_MUTED = rgbColor(100, 116, 139)    // #64748B Slate 500
    private val COLOR_TEXT_LIGHT = rgbColor(148, 163, 184)    // #94A3B8 Slate 400
    private val COLOR_WHITE = -0x1                            // Color.WHITE

    private val COLOR_BG_SLATE = rgbColor(248, 250, 252)      // #F8FAFC
    private val COLOR_BORDER_CARD = rgbColor(226, 232, 240)   // #E2E8F0
    private val COLOR_BORDER_LIGHT = rgbColor(241, 245, 249)  // #F1F5F9

    // Financial Semantic Accents
    private val COLOR_CORAL_DEBIT = rgbColor(225, 29, 72)     // #E11D48 Rose 600 (Debit -)
    private val COLOR_CORAL_BG = rgbColor(255, 241, 242)      // #FFF1F2 Rose 50
    private val COLOR_EMERALD_CREDIT = rgbColor(16, 185, 129) // #10B981 Emerald 500 (Credit +)
    private val COLOR_EMERALD_BG = rgbColor(240, 253, 244)    // #F0FDF4 Emerald 50
    private val COLOR_SKY_DIGITAL = rgbColor(2, 132, 199)     // #0284C7 Sky 600
    private val COLOR_SKY_BG = rgbColor(240, 249, 255)        // #F0F9FF Sky 50
    private val COLOR_PURPLE_TXN = rgbColor(139, 92, 246)     // #8B5CF6 Purple 500
    private val COLOR_PURPLE_BG = rgbColor(250, 245, 255)     // #FAF5FF Purple 50
    private val COLOR_AMBER_CASH = rgbColor(245, 158, 11)     // #F59E0B Amber 500
    private val COLOR_AMBER_BG = rgbColor(254, 243, 199)      // #FEF3C7 Amber 50
    private val COLOR_INSIGHTS_BG = rgbColor(240, 249, 255)   // #F0F9FF Slate/Sky 50

    private val COLOR_TABLE_HEADER_BG = rgbColor(241, 245, 249) // #F1F5F9
    private val COLOR_ZEBRA_ROW = rgbColor(248, 250, 252)       // #F8FAFC

    /**
     * Generates a clean, standard RFC-4180 tabular CSV string (with UTF-8 BOM for Excel)
     * containing all stored fields of ExpenseEntity so users can import or manage records externally
     * in Excel, Google Sheets, Numbers, or accounting software.
     */
    fun generateRawCsvContent(
        expenses: List<ExpenseEntity>,
        currencySymbol: String
    ): String {
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel and external spreadsheet apps recognize currency symbols (₹, €, £)
        sb.append("\uFEFF")
        sb.append("Transaction ID,Date,Time,Day of Week,Title / Payee,Type,Category,Amount,Signed Amount,Currency,Payment Method,Payment Channel,Tags,Status,Capture Mode,Notes,Timestamp (Epoch ms)\n")

        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
        val dayOfWeekFormat = SimpleDateFormat("EEEE", Locale.US)

        val sorted = expenses.sortedByDescending { it.timestamp }
        for (exp in sorted) {
            val dateObj = Date(exp.timestamp)
            val dateStr = dateFormat.format(dateObj)
            val timeStr = timeFormat.format(dateObj)
            val dayStr = dayOfWeekFormat.format(dateObj)
            val isCredit = exp.type.equals("INCOME", true) || exp.type.equals("CREDIT", true)
            val normalizedType = if (isCredit) "INCOME" else "EXPENSE"
            val sign = if (isCredit) "+" else "-"
            val plainAmount = formatDecimal(exp.amount)
            val signedAmount = "$sign$plainAmount"
            val channel = if (exp.isCash) "Cash" else "Digital"
            val captureMode = if (exp.isAutoDetected) "Auto Detected" else "Manual Entry"

            sb.append(exp.id).append(',')
                .append(dateStr).append(',')
                .append(timeStr).append(',')
                .append(escapeCsv(dayStr)).append(',')
                .append(escapeCsv(exp.title)).append(',')
                .append(normalizedType).append(',')
                .append(escapeCsv(exp.category)).append(',')
                .append(plainAmount).append(',')
                .append(signedAmount).append(',')
                .append(escapeCsv(currencySymbol)).append(',')
                .append(escapeCsv(exp.paymentMethod)).append(',')
                .append(channel).append(',')
                .append(escapeCsv(exp.tags)).append(',')
                .append(escapeCsv(exp.status)).append(',')
                .append(captureMode).append(',')
                .append(escapeCsv(exp.note)).append(',')
                .append(exp.timestamp)
                .append('\n')
        }
        return sb.toString()
    }

    /**
     * Exports all stored expense data into a standard, external-ready CSV file in the app cache directory.
     */
    fun exportAllExpensesRawCsv(
        context: Context,
        expenses: List<ExpenseEntity>,
        currencySymbol: String
    ): File {
        val dateStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "PaisaWise_All_Expenses_$dateStamp.csv"
        val file = File(context.cacheDir, fileName)
        FileOutputStream(file).use { fos ->
            fos.write(generateRawCsvContent(expenses, currencySymbol).toByteArray(Charsets.UTF_8))
        }
        return file
    }

    /**
     * Exports expenses for a given month as a structured CSV financial statement.
     */
    fun exportMonthlyReportCsv(
        context: Context,
        monthLabel: String,
        expenses: List<ExpenseEntity>,
        currencySymbol: String,
        userName: String
    ): File {
        val safeLabel = monthLabel.replace(Regex("[^A-Za-z0-9_-]"), "_").trim('_')
        val fileName = "PaisaWise_${safeLabel}_Statement.csv"
        val file = File(context.cacheDir, fileName)
        val writer = FileWriter(file)
        // Write UTF-8 BOM for Excel compatibility
        writer.append("\uFEFF")

        val debits = expenses.filter { !it.type.equals("INCOME", true) && !it.type.equals("CREDIT", true) }
        val credits = expenses.filter { it.type.equals("INCOME", true) || it.type.equals("CREDIT", true) }
        val totalSpend = debits.sumOf { it.amount }
        val totalIncome = credits.sumOf { it.amount }
        val totalCash = debits.filter { it.isCash }.sumOf { it.amount }
        val totalDigital = (totalSpend - totalCash).coerceAtLeast(0.0)
        val cashPct = if (totalSpend > 0) (totalCash / totalSpend * 100) else 0.0
        val digitalPct = if (totalSpend > 0) (totalDigital / totalSpend * 100) else 0.0
        val avgTxn = if (debits.isNotEmpty()) totalSpend / debits.size else 0.0

        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val dayOfWeekFormat = SimpleDateFormat("EEEE", Locale.getDefault())
        val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        val nowFormatted = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

        // 1. HEADER & METADATA SECTION
        writer.append("========================================================================================\n")
        writer.append("PAISA WISE PERSONAL FINANCIAL STATEMENT & EXPENSE AUDIT LEDGER\n")
        writer.append("========================================================================================\n")
        writer.append("Report Period,${escapeCsv(monthLabel)}\n")
        writer.append("Account Holder,${escapeCsv(userName)}\n")
        writer.append("Generation Date,${escapeCsv(nowFormatted)}\n")
        writer.append("Currency Unit,${escapeCsv(currencySymbol)}\n")
        writer.append("Total Transactions Recorded,${expenses.size}\n")
        writer.append("Total Debited Outflow,\"-$currencySymbol ${formatCurrency(totalSpend)}\"\n")
        writer.append("Total Credited Inflow,\"+$currencySymbol ${formatCurrency(totalIncome)}\"\n")
        writer.append("\n")

        // 2. EXECUTIVE FINANCIAL KPI SUMMARY
        writer.append("========================================================================================\n")
        writer.append("1. EXECUTIVE FINANCIAL SUMMARY\n")
        writer.append("========================================================================================\n")
        writer.append("Financial Metric,Total Amount ($currencySymbol),Portfolio Share (%),Notes / Status\n")
        writer.append("Gross Debited Outflow,-${formatDecimal(totalSpend)},100.0%,All recorded debits\n")
        writer.append("Gross Credited Inflow,+${formatDecimal(totalIncome)},-,Recorded deposits/refunds\n")
        writer.append("Cash Outflow,-${formatDecimal(totalCash)},${formatPercent(cashPct)},Physical cash payments\n")
        writer.append("Digital & Online Outflow,-${formatDecimal(totalDigital)},${formatPercent(digitalPct)},UPI / Card / Net Banking\n")
        writer.append("Average Ticket Size,${formatDecimal(avgTxn)},-,Per transaction mean\n")
        writer.append("\n")

        // 3. CATEGORY EXPENDITURE BREAKDOWN
        writer.append("========================================================================================\n")
        writer.append("2. CATEGORY EXPENDITURE BREAKDOWN\n")
        writer.append("========================================================================================\n")
        writer.append("Category,Transaction Count,Total Spent ($currencySymbol),Share of Total (%),Avg per Transaction ($currencySymbol)\n")

        val categoryGroups = debits.groupBy { it.category }
            .mapValues { entry ->
                val list = entry.value
                val catTotal = list.sumOf { it.amount }
                Triple(list.size, catTotal, if (list.isNotEmpty()) catTotal / list.size else 0.0)
            }
            .toList()
            .sortedByDescending { it.second.second }

        for ((cat, stats) in categoryGroups) {
            val (count, amount, catAvg) = stats
            val share = if (totalSpend > 0) (amount / totalSpend * 100) else 0.0
            writer.append("${escapeCsv(cat)},$count,${formatDecimal(amount)},${formatPercent(share)},${formatDecimal(catAvg)}\n")
        }
        writer.append("\n")

        // 4. ITEMIZED TRANSACTIONS AUDIT LEDGER
        writer.append("========================================================================================\n")
        writer.append("3. ITEMIZED TRANSACTION AUDIT LEDGER\n")
        writer.append("========================================================================================\n")
        writer.append("Transaction ID,Date,Day of Week,Time,Merchant / Title,Type,Category,Payment Channel,Payment Type,Amount ($currencySymbol),Tags,Status,Capture Mode,Notes / Remarks\n")

        for (exp in expenses) {
            val dateStr = dateFormat.format(Date(exp.timestamp))
            val dayStr = dayOfWeekFormat.format(Date(exp.timestamp))
            val timeStr = timeFormat.format(Date(exp.timestamp))
            val spendType = if (exp.isCash) "Cash" else "Digital"
            val captureMode = if (exp.isAutoDetected) "Auto Detected" else "Manual Entry"
            val isCredit = exp.type.equals("INCOME", true) || exp.type.equals("CREDIT", true)
            val normalizedType = if (isCredit) "INCOME" else "EXPENSE"
            val sign = if (isCredit) "+" else "-"
            val formattedAmt = "$sign${formatDecimal(exp.amount)}"

            writer.append("${exp.id},$dateStr,$dayStr,$timeStr,${escapeCsv(exp.title)},$normalizedType,${escapeCsv(exp.category)},${escapeCsv(exp.paymentMethod)},$spendType,$formattedAmt,${escapeCsv(exp.tags)},${escapeCsv(exp.status)},$captureMode,${escapeCsv(exp.note)}\n")
        }

        writer.flush()
        writer.close()
        return file
    }

    /**
     * Exports expenses for a given month as the Paisa Wise PDF Monthly Financial Statement.
     * Clean, highly organized executive design with balanced cards, donut chart, category table,
     * debited (-10) and credited (+10) transaction formatting, and the center KU monogram.
     */
    fun exportMonthlyReportPdf(
        context: Context,
        monthLabel: String,
        expenses: List<ExpenseEntity>,
        currencySymbol: String,
        userName: String,
        monthlyBudget: Double = 0.0,
        userBio: String = "Track Today For a Better Tomorrow"
    ): File {
        val fileName = "PaisaWise_${monthLabel.replace(" ", "_")}_Statement.pdf"
        val file = File(context.cacheDir, fileName)
        val outputStream = FileOutputStream(file)

        val document = PdfDocument()

        // Page setup: Standard A4 dimensions (595 x 842 points)
        val pageWidth = 595
        val pageHeight = 842
        val margin = 28f
        val contentWidth = pageWidth - margin * 2

        // Live Financial Data Computations
        val debits = expenses.filter { !it.type.equals("INCOME", true) && !it.type.equals("CREDIT", true) }
        val credits = expenses.filter { it.type.equals("INCOME", true) || it.type.equals("CREDIT", true) }

        val totalSpend = debits.sumOf { it.amount }
        val totalIncome = credits.sumOf { it.amount }
        val totalCash = debits.filter { it.isCash }.sumOf { it.amount }
        val totalDigital = (totalSpend - totalCash).coerceAtLeast(0.0)
        val effectiveBudget = if (monthlyBudget > 0) monthlyBudget else 25000.0

        val categoryBreakdown = debits.groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
            .toList()
            .sortedByDescending { it.second }

        val effectiveUserName = if (userName.isNotBlank() && userName != "User") userName else "Kevin"
        val effectiveBio = if (userBio.isNotBlank()) userBio else "“Track Today For a Better Tomorrow”"
        val reportDateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())

        // Capacity and pagination logic:
        // Page 1 displays Executive Summary, 4 Metric Overview Cards, Category Donut & Table,
        // up to 5 transactions of Itemized Ledger, Monthly Highlights, and Spending Trend.
        val firstPageTxnLimit = if (expenses.size <= 5) expenses.size else 5
        val remainingTxns = (expenses.size - firstPageTxnLimit).coerceAtLeast(0)
        val subsequentPageTxnCapacity = 25
        val additionalPages = if (remainingTxns > 0) {
            (remainingTxns + subsequentPageTxnCapacity - 1) / subsequentPageTxnCapacity
        } else 0
        val totalPages = 1 + additionalPages

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // ==========================================
        // PAGE 1: EXECUTIVE STATEMENT & SUMMARY
        // ==========================================
        val pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page1 = document.startPage(pageInfo1)
        val canvas1 = page1.canvas

        var currentY = margin

        // 1. Executive Brand Header & Period Metadata
        drawExecutiveHeader(
            canvas = canvas1,
            startX = margin,
            startY = currentY,
            contentWidth = contentWidth,
            monthLabel = monthLabel,
            paint = paint
        )
        currentY += 68f

        // 2. User & Statement Metadata Ribbon
        drawMetadataRibbon(
            canvas = canvas1,
            startX = margin,
            startY = currentY,
            contentWidth = contentWidth,
            userName = effectiveUserName,
            bioText = effectiveBio,
            reportDate = reportDateStr,
            monthLabel = monthLabel,
            paint = paint
        )
        currentY += 46f

        // 3. Section 1: Financial Overview (4 Clean Metric Cards)
        drawSectionTitle(
            canvas = canvas1,
            startX = margin,
            startY = currentY,
            contentWidth = contentWidth,
            sectionNum = "1",
            title = "Monthly Financial Overview",
            subtitle = "Executive summary of outflow, budget utilization, and channel distribution",
            paint = paint
        )
        currentY += 20f

        drawOverviewCards(
            canvas = canvas1,
            startX = margin,
            startY = currentY,
            contentWidth = contentWidth,
            totalSpend = totalSpend,
            totalIncome = totalIncome,
            totalTxnCount = expenses.size,
            monthlyBudget = effectiveBudget,
            totalCash = totalCash,
            totalDigital = totalDigital,
            currencySymbol = currencySymbol,
            expenses = expenses,
            paint = paint
        )
        currentY += 88f

        // 4. Section 2: Category Spending Breakdown
        drawSectionTitle(
            canvas = canvas1,
            startX = margin,
            startY = currentY,
            contentWidth = contentWidth,
            sectionNum = "2",
            title = "Category Expenditure Breakdown",
            subtitle = "Portfolio allocation across expense categories and behavioral insights",
            paint = paint
        )
        currentY += 20f

        drawCategoryBreakdown(
            canvas = canvas1,
            startX = margin,
            startY = currentY,
            contentWidth = contentWidth,
            categoryBreakdown = categoryBreakdown,
            totalSpend = totalSpend,
            expenses = expenses,
            currencySymbol = currencySymbol,
            paint = paint
        )
        currentY += 122f

        // 5. Section 3: Itemized Transactions Ledger
        drawSectionTitle(
            canvas = canvas1,
            startX = margin,
            startY = currentY,
            contentWidth = contentWidth,
            sectionNum = "3",
            title = "Itemized Transaction Audit Ledger",
            subtitle = "Verified transaction records with debited (-10) and credited (+10) indicators",
            paint = paint
        )
        currentY += 18f

        val page1Txns = expenses.take(firstPageTxnLimit)
        currentY = drawItemizedLedgerTable(
            canvas = canvas1,
            startX = margin,
            startY = currentY,
            contentWidth = contentWidth,
            transactions = page1Txns,
            startIndex = 0,
            currencySymbol = currencySymbol,
            paint = paint
        )
        currentY += 14f

        // 6. Section 4: Highlights & 30-Day Spending Trend
        drawHighlightsAndTrend(
            canvas = canvas1,
            startX = margin,
            startY = currentY,
            contentWidth = contentWidth,
            expenses = expenses,
            currencySymbol = currencySymbol,
            paint = paint
        )

        // 7. Footer: Includes center KU monogram and developer credit (NO corner watermark!)
        drawExecutiveFooter(
            canvas = canvas1,
            pageWidth = pageWidth,
            pageHeight = pageHeight,
            margin = margin,
            pageNum = 1,
            totalPages = totalPages,
            reportDate = reportDateStr,
            paint = paint
        )

        document.finishPage(page1)

        // ==========================================
        // SUBSEQUENT PAGES: Continuation Ledger
        // ==========================================
        var txnsRendered = firstPageTxnLimit
        var pageNum = 2

        while (txnsRendered < expenses.size) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            val subPage = document.startPage(pageInfo)
            val subCanvas = subPage.canvas

            // Running Statement Header
            drawContinuationHeader(
                canvas = subCanvas,
                startX = margin,
                startY = margin,
                contentWidth = contentWidth,
                monthLabel = monthLabel,
                pageNum = pageNum,
                totalPages = totalPages,
                paint = paint
            )

            val subY = margin + 44f
            val chunk = expenses.drop(txnsRendered).take(subsequentPageTxnCapacity)
            drawItemizedLedgerTable(
                canvas = subCanvas,
                startX = margin,
                startY = subY,
                contentWidth = contentWidth,
                transactions = chunk,
                startIndex = txnsRendered,
                currencySymbol = currencySymbol,
                paint = paint
            )
            txnsRendered += chunk.size

            // Footer with center KU monogram & developer credit (NO corner watermark!)
            drawExecutiveFooter(
                canvas = subCanvas,
                pageWidth = pageWidth,
                pageHeight = pageHeight,
                margin = margin,
                pageNum = pageNum,
                totalPages = totalPages,
                reportDate = reportDateStr,
                paint = paint
            )

            document.finishPage(subPage)
            pageNum++
        }

        document.writeTo(outputStream)
        document.close()
        outputStream.flush()
        outputStream.close()

        return file
    }

    // =========================================================================
    // EXECUTIVE PDF DRAWING COMPONENTS
    // =========================================================================

    /**
     * Draws an elegant, modern corporate executive header with crisp typography,
     * PaisaWise emblem, and a structured Statement Period metadata box.
     */
    private fun drawExecutiveHeader(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        contentWidth: Float,
        monthLabel: String,
        paint: Paint
    ) {
        val rightX = startX + contentWidth

        // 1. Sleek top brand accent line
        paint.color = COLOR_BRAND_PRIMARY
        canvas.drawRoundRect(RectF(startX, startY, startX + 120f, startY + 3f), 1.5f, 1.5f, paint)
        paint.color = COLOR_BORDER_CARD
        canvas.drawRoundRect(RectF(startX + 124f, startY, rightX, startY + 3f), 1.5f, 1.5f, paint)

        val headerContentY = startY + 14f

        // 2. PaisaWise Emblem Logo
        drawPaisaWiseEmblem(canvas, startX, headerContentY, 34f, paint)

        // 3. Brand Title: "Paisa" (Slate 900) + "Wise" (Wise Blue)
        paint.textSize = 22f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = COLOR_DARK_NAVY
        canvas.drawText("Paisa", startX + 46f, headerContentY + 22f, paint)
        val pW = paint.measureText("Paisa")

        paint.color = COLOR_BRAND_PRIMARY
        canvas.drawText("Wise", startX + 46f + pW, headerContentY + 22f, paint)

        // Subtitle & Tagline
        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 7.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("FINANCIAL STATEMENT & EXPENSE AUDIT", startX + 46f, headerContentY + 33f, paint)

        paint.color = COLOR_TEXT_LIGHT
        paint.textSize = 7.0f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Verified Personal Expense Management Ledger", startX + 46f, headerContentY + 43f, paint)

        // 4. Right: Professional Statement Period Box
        val boxWidth = 170f
        val boxHeight = 44f
        val boxX = rightX - boxWidth
        val boxY = headerContentY

        val boxRect = RectF(boxX, boxY, rightX, boxY + boxHeight)
        paint.color = COLOR_BG_SLATE
        canvas.drawRoundRect(boxRect, 8f, 8f, paint)

        paint.color = COLOR_BORDER_CARD
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.8f
        canvas.drawRoundRect(boxRect, 8f, 8f, paint)
        paint.style = Paint.Style.FILL

        // Left accent strip on box
        paint.color = COLOR_BRAND_PRIMARY
        canvas.drawRoundRect(RectF(boxX, boxY + 4f, boxX + 3.5f, boxY + boxHeight - 4f), 2f, 2f, paint)

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 6.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("STATEMENT PERIOD", boxX + 12f, boxY + 15f, paint)

        paint.color = COLOR_DARK_NAVY
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(monthLabel, boxX + 12f, boxY + 30f, paint)

        paint.color = COLOR_EMERALD_CREDIT
        paint.textSize = 6.2f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("● AUDITED & BALANCED", boxX + 12f, boxY + 39f, paint)
    }

    /**
     * Draws a clean horizontal metadata ribbon with 4 structured columns.
     */
    private fun drawMetadataRibbon(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        contentWidth: Float,
        userName: String,
        bioText: String,
        reportDate: String,
        monthLabel: String,
        paint: Paint
    ) {
        val ribbonHeight = 36f
        val ribbonRect = RectF(startX, startY, startX + contentWidth, startY + ribbonHeight)

        paint.color = COLOR_BG_SLATE
        canvas.drawRoundRect(ribbonRect, 6f, 6f, paint)

        paint.color = COLOR_BORDER_CARD
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.8f
        canvas.drawRoundRect(ribbonRect, 6f, 6f, paint)
        paint.style = Paint.Style.FILL

        val colW = contentWidth / 4f
        val midY = startY + ribbonHeight / 2f

        // Column 1: Account Holder
        val c1X = startX + 10f
        paint.color = COLOR_BRAND_PRIMARY
        canvas.drawCircle(c1X + 9f, midY, 9f, paint)
        paint.color = COLOR_WHITE
        canvas.drawCircle(c1X + 9f, midY - 2.5f, 3f, paint)
        canvas.drawArc(RectF(c1X + 4f, midY + 1f, c1X + 14f, midY + 9f), 180f, 180f, true, paint)

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 6.0f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("ACCOUNT HOLDER", c1X + 24f, startY + 14f, paint)

        paint.color = COLOR_DARK_NAVY
        paint.textSize = 9.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(truncateText(userName, 16), c1X + 24f, startY + 26f, paint)

        // Divider 1
        paint.color = COLOR_BORDER_CARD
        paint.strokeWidth = 0.8f
        canvas.drawLine(startX + colW, startY + 6f, startX + colW, startY + ribbonHeight - 6f, paint)

        // Column 2: Personal Financial Memo / Motto
        val c2X = startX + colW + 10f
        paint.color = COLOR_EMERALD_CREDIT
        canvas.drawCircle(c2X + 9f, midY, 9f, paint)
        paint.color = COLOR_WHITE
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.2f
        canvas.drawLine(c2X + 6f, midY + 3f, c2X + 12f, midY - 3f, paint)
        paint.style = Paint.Style.FILL

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 6.0f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("FINANCIAL MOTTO", c2X + 24f, startY + 14f, paint)

        paint.color = COLOR_TEXT_DARK
        paint.textSize = 8.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        val cleanBio = if (bioText.startsWith("\"") && bioText.endsWith("\"")) bioText else "“$bioText”"
        canvas.drawText(truncateText(cleanBio, 26), c2X + 24f, startY + 26f, paint)

        // Divider 2
        canvas.drawLine(startX + colW * 2f, startY + 6f, startX + colW * 2f, startY + ribbonHeight - 6f, paint)

        // Column 3: Issue Date
        val c3X = startX + colW * 2f + 10f
        paint.color = COLOR_SKY_DIGITAL
        canvas.drawCircle(c3X + 9f, midY, 9f, paint)
        paint.color = COLOR_WHITE
        canvas.drawRect(RectF(c3X + 6f, midY - 3.5f, c3X + 12f, midY + 3.5f), paint)

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 6.0f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("GENERATION DATE", c3X + 24f, startY + 14f, paint)

        paint.color = COLOR_DARK_NAVY
        paint.textSize = 9.0f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(reportDate, c3X + 24f, startY + 26f, paint)

        // Divider 3
        canvas.drawLine(startX + colW * 3f, startY + 6f, startX + colW * 3f, startY + ribbonHeight - 6f, paint)

        // Column 4: Statement ID & Security
        val c4X = startX + colW * 3f + 10f
        paint.color = COLOR_PURPLE_TXN
        canvas.drawCircle(c4X + 9f, midY, 9f, paint)
        paint.color = COLOR_WHITE
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas.drawRect(RectF(c4X + 6f, midY - 3f, c4X + 12f, midY + 3f), paint)
        paint.style = Paint.Style.FILL

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 6.0f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("STATEMENT ID", c4X + 24f, startY + 14f, paint)

        val refId = "PW-${monthLabel.replace(" ", "").take(3).uppercase(Locale.US)}-${System.currentTimeMillis() % 10000}"
        paint.color = COLOR_DARK_NAVY
        paint.textSize = 8.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(refId, c4X + 24f, startY + 26f, paint)
    }

    private fun drawSectionTitle(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        contentWidth: Float,
        sectionNum: String,
        title: String,
        subtitle: String,
        paint: Paint
    ) {
        // Section Badge
        paint.color = COLOR_BRAND_PRIMARY
        canvas.drawRoundRect(RectF(startX, startY, startX + 18f, startY + 14f), 3f, 3f, paint)

        paint.color = COLOR_WHITE
        paint.textSize = 8.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val numW = paint.measureText(sectionNum)
        canvas.drawText(sectionNum, startX + (18f - numW) / 2f, startY + 10.5f, paint)

        // Section Title
        paint.color = COLOR_DARK_NAVY
        paint.textSize = 11.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(title, startX + 24f, startY + 11.5f, paint)
        val titleWidth = paint.measureText(title)

        // Subtitle
        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 7f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val subW = paint.measureText(subtitle)
        val subX = startX + contentWidth - subW
        canvas.drawText(subtitle, subX, startY + 11.5f, paint)

        // Center line
        val lineStartX = startX + 24f + titleWidth + 10f
        val lineEndX = subX - 10f
        if (lineEndX > lineStartX) {
            paint.color = COLOR_BORDER_CARD
            paint.strokeWidth = 0.6f
            canvas.drawLine(lineStartX, startY + 8f, lineEndX, startY + 8f, paint)
        }
    }

    /**
     * Draws 4 clean, proportional executive overview cards.
     */
    private fun drawOverviewCards(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        contentWidth: Float,
        totalSpend: Double,
        totalIncome: Double,
        totalTxnCount: Int,
        monthlyBudget: Double,
        totalCash: Double,
        totalDigital: Double,
        currencySymbol: String,
        expenses: List<ExpenseEntity>,
        paint: Paint
    ) {
        val gap = 10f
        val cardWidth = (contentWidth - gap * 3) / 4f
        val cardHeight = 82f

        // -------------------------------------------------------------
        // CARD 1: Total Outflow (Debited Spend)
        // -------------------------------------------------------------
        val c1X = startX
        val c1Rect = RectF(c1X, startY, c1X + cardWidth, startY + cardHeight)
        drawCardBase(canvas, c1Rect, COLOR_WHITE, COLOR_BORDER_CARD, paint)

        // Top accent line
        paint.color = COLOR_CORAL_DEBIT
        canvas.drawRoundRect(RectF(c1X + 8f, startY, c1X + cardWidth - 8f, startY + 2.5f), 1f, 1f, paint)

        drawIconBadge(canvas, c1X + 10f, startY + 10f, 16f, COLOR_CORAL_BG, paint) { c, cx, cy ->
            paint.color = COLOR_CORAL_DEBIT
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.2f
            c.drawRoundRect(RectF(cx - 5f, cy - 4f, cx + 5f, cy + 4f), 1.5f, 1.5f, paint)
            paint.style = Paint.Style.FILL
            c.drawCircle(cx + 2.5f, cy, 1f, paint)
        }

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 7.0f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("TOTAL OUTFLOW", c1X + 32f, startY + 21f, paint)

        // Large debited amount with negative sign
        paint.color = COLOR_DARK_NAVY
        paint.textSize = 14f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val spendStr = "-$currencySymbol${formatCurrency(totalSpend)}"
        canvas.drawText(spendStr, c1X + 10f, startY + 44f, paint)

        // Subtitle badge
        paint.color = COLOR_CORAL_DEBIT
        paint.textSize = 7.0f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val debitCount = expenses.count { !it.type.equals("INCOME", true) && !it.type.equals("CREDIT", true) }
        canvas.drawText("$debitCount recorded debits", c1X + 10f, startY + 58f, paint)

        // Mini status line
        paint.color = COLOR_TEXT_LIGHT
        paint.textSize = 6.2f
        canvas.drawText("Net debits during period", c1X + 10f, startY + 71f, paint)

        // -------------------------------------------------------------
        // CARD 2: Monthly Budget
        // -------------------------------------------------------------
        val c2X = c1X + cardWidth + gap
        val c2Rect = RectF(c2X, startY, c2X + cardWidth, startY + cardHeight)
        drawCardBase(canvas, c2Rect, COLOR_WHITE, COLOR_BORDER_CARD, paint)

        paint.color = COLOR_EMERALD_CREDIT
        canvas.drawRoundRect(RectF(c2X + 8f, startY, c2X + cardWidth - 8f, startY + 2.5f), 1f, 1f, paint)

        drawIconBadge(canvas, c2X + 10f, startY + 10f, 16f, COLOR_EMERALD_BG, paint) { c, cx, cy ->
            paint.color = COLOR_EMERALD_CREDIT
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.2f
            c.drawCircle(cx, cy, 5f, paint)
            c.drawCircle(cx, cy, 2.5f, paint)
            paint.style = Paint.Style.FILL
            c.drawCircle(cx, cy, 1f, paint)
        }

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 7.0f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("MONTHLY BUDGET", c2X + 32f, startY + 21f, paint)

        paint.color = COLOR_DARK_NAVY
        paint.textSize = 14f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("$currencySymbol${formatCurrency(monthlyBudget)}", c2X + 10f, startY + 44f, paint)

        val remainingBudget = monthlyBudget - totalSpend
        paint.color = if (remainingBudget >= 0) COLOR_EMERALD_CREDIT else COLOR_CORAL_DEBIT
        paint.textSize = 7.0f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val remainStr = if (remainingBudget >= 0) "Remaining: $currencySymbol${formatCurrency(remainingBudget)}" else "Over: $currencySymbol${formatCurrency(-remainingBudget)}"
        canvas.drawText(remainStr, c2X + 10f, startY + 58f, paint)

        // Progress bar
        val pctUsed = if (monthlyBudget > 0) ((totalSpend / monthlyBudget) * 100).coerceIn(0.0, 100.0) else 0.0
        val barMaxW = cardWidth - 20f
        val barFillW = (barMaxW * (pctUsed / 100.0).toFloat()).coerceAtLeast(3f)

        paint.color = COLOR_BORDER_CARD
        canvas.drawRoundRect(RectF(c2X + 10f, startY + 65f, c2X + 10f + barMaxW, startY + 69f), 2f, 2f, paint)

        paint.color = if (pctUsed > 90) COLOR_CORAL_DEBIT else COLOR_EMERALD_CREDIT
        canvas.drawRoundRect(RectF(c2X + 10f, startY + 65f, c2X + 10f + barFillW, startY + 69f), 2f, 2f, paint)

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 6.0f
        canvas.drawText("${pctUsed.toInt()}% consumed", c2X + 10f, startY + 77f, paint)

        // -------------------------------------------------------------
        // CARD 3: Payment Split (Digital vs Cash)
        // -------------------------------------------------------------
        val c3X = c2X + cardWidth + gap
        val c3Rect = RectF(c3X, startY, c3X + cardWidth, startY + cardHeight)
        drawCardBase(canvas, c3Rect, COLOR_WHITE, COLOR_BORDER_CARD, paint)

        paint.color = COLOR_SKY_DIGITAL
        canvas.drawRoundRect(RectF(c3X + 8f, startY, c3X + cardWidth - 8f, startY + 2.5f), 1f, 1f, paint)

        drawIconBadge(canvas, c3X + 10f, startY + 10f, 16f, COLOR_SKY_BG, paint) { c, cx, cy ->
            paint.color = COLOR_SKY_DIGITAL
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.2f
            c.drawRoundRect(RectF(cx - 5.5f, cy - 4f, cx + 5.5f, cy + 4f), 1.5f, 1.5f, paint)
            c.drawLine(cx - 5.5f, cy - 1f, cx + 5.5f, cy - 1f, paint)
            paint.style = Paint.Style.FILL
        }

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 7.0f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("PAYMENT CHANNELS", c3X + 32f, startY + 21f, paint)

        val digitalPct = if (totalSpend > 0) ((totalDigital / totalSpend) * 100).toInt() else 100
        val cashPct = 100 - digitalPct

        paint.color = COLOR_DARK_NAVY
        paint.textSize = 12.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("$digitalPct% Digital", c3X + 10f, startY + 44f, paint)

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 7.0f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("$cashPct% Physical Cash", c3X + 10f, startY + 56f, paint)

        // Segmented bar
        val segW = cardWidth - 20f
        val digW = (segW * (digitalPct / 100f)).coerceIn(4f, segW - 4f)

        paint.color = COLOR_SKY_DIGITAL
        canvas.drawRoundRect(RectF(c3X + 10f, startY + 65f, c3X + 10f + digW, startY + 69f), 2f, 2f, paint)
        paint.color = COLOR_AMBER_CASH
        canvas.drawRoundRect(RectF(c3X + 10f + digW + 2f, startY + 65f, c3X + 10f + segW, startY + 69f), 2f, 2f, paint)

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 6.0f
        canvas.drawText("Dig: $currencySymbol${formatCurrency(totalDigital)}  Cash: $currencySymbol${formatCurrency(totalCash)}", c3X + 10f, startY + 77f, paint)

        // -------------------------------------------------------------
        // CARD 4: Transaction Velocity
        // -------------------------------------------------------------
        val c4X = c3X + cardWidth + gap
        val c4Rect = RectF(c4X, startY, c4X + cardWidth, startY + cardHeight)
        drawCardBase(canvas, c4Rect, COLOR_WHITE, COLOR_BORDER_CARD, paint)

        paint.color = COLOR_PURPLE_TXN
        canvas.drawRoundRect(RectF(c4X + 8f, startY, c4X + cardWidth - 8f, startY + 2.5f), 1f, 1f, paint)

        drawIconBadge(canvas, c4X + 10f, startY + 10f, 16f, COLOR_PURPLE_BG, paint) { c, cx, cy ->
            paint.color = COLOR_PURPLE_TXN
            c.drawRect(RectF(cx - 5f, cy + 1f, cx - 2.5f, cy + 5f), paint)
            c.drawRect(RectF(cx - 1.5f, cy - 2f, cx + 1f, cy + 5f), paint)
            c.drawRect(RectF(cx + 2f, cy - 5f, cx + 4.5f, cy + 5f), paint)
        }

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 7.0f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("TRANSACTIONS", c4X + 32f, startY + 21f, paint)

        paint.color = COLOR_DARK_NAVY
        paint.textSize = 14f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("$totalTxnCount records", c4X + 10f, startY + 44f, paint)

        val debitExpenses = expenses.filter { !it.type.equals("INCOME", true) && !it.type.equals("CREDIT", true) }
        val avgTxn = if (debitExpenses.isNotEmpty()) totalSpend / debitExpenses.size else 0.0
        val maxTxn = if (debitExpenses.isNotEmpty()) debitExpenses.maxOf { it.amount } else 0.0

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 7.0f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Avg: $currencySymbol${formatCurrency(avgTxn)}", c4X + 10f, startY + 58f, paint)

        paint.color = COLOR_TEXT_LIGHT
        paint.textSize = 6.2f
        canvas.drawText("Peak single: $currencySymbol${formatCurrency(maxTxn)}", c4X + 10f, startY + 71f, paint)
    }

    /**
     * Draws Category Spending Breakdown with clean Donut chart, legend, and structured ledger table.
     */
    private fun drawCategoryBreakdown(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        contentWidth: Float,
        categoryBreakdown: List<Pair<String, Double>>,
        totalSpend: Double,
        expenses: List<ExpenseEntity>,
        currencySymbol: String,
        paint: Paint
    ) {
        val totalAreaHeight = 114f

        // Left Pane: Donut Chart & Category distribution
        val donutPaneWidth = 180f
        val donutRect = RectF(startX, startY, startX + donutPaneWidth, startY + totalAreaHeight)
        drawCardBase(canvas, donutRect, COLOR_WHITE, COLOR_BORDER_CARD, paint)

        val donutCx = startX + 54f
        val donutCy = startY + 54f
        val outerRadius = 34f
        val innerRadius = 20f

        val donutColors = listOf(
            COLOR_CORAL_DEBIT,
            COLOR_BRAND_PRIMARY,
            COLOR_AMBER_CASH,
            COLOR_EMERALD_CREDIT,
            COLOR_PURPLE_TXN,
            COLOR_SKY_DIGITAL
        )

        var curAngle = -90f
        if (totalSpend > 0) {
            for ((index, pair) in categoryBreakdown.withIndex()) {
                val sweep = ((pair.second / totalSpend) * 360f).toFloat()
                paint.color = donutColors[index % donutColors.size]
                canvas.drawArc(
                    RectF(donutCx - outerRadius, donutCy - outerRadius, donutCx + outerRadius, donutCy + outerRadius),
                    curAngle, sweep, true, paint
                )
                curAngle += sweep
            }
        } else {
            paint.color = COLOR_BORDER_CARD
            canvas.drawCircle(donutCx, donutCy, outerRadius, paint)
        }

        // Inner white cutout
        paint.color = COLOR_WHITE
        canvas.drawCircle(donutCx, donutCy, innerRadius, paint)

        // Center Text
        paint.color = COLOR_DARK_NAVY
        paint.textSize = 8.0f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val totalStr = "$currencySymbol${formatCurrency(totalSpend)}"
        canvas.drawText(totalStr, donutCx - paint.measureText(totalStr) / 2f, donutCy + 1f, paint)

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 5.2f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val subStr = "Total Outflow"
        canvas.drawText(subStr, donutCx - paint.measureText(subStr) / 2f, donutCy + 8f, paint)

        // Legend next to donut
        val legStartX = startX + 102f
        var legY = startY + 24f
        val topThree = categoryBreakdown.take(3)

        for ((idx, pair) in topThree.withIndex()) {
            val (catName, amount) = pair
            val pct = if (totalSpend > 0) (amount / totalSpend * 100) else 0.0

            paint.color = donutColors[idx % donutColors.size]
            canvas.drawCircle(legStartX + 3f, legY, 3f, paint)

            paint.color = COLOR_DARK_NAVY
            paint.textSize = 7.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(truncateText(catName, 11), legStartX + 10f, legY + 2.5f, paint)

            paint.color = COLOR_TEXT_MUTED
            paint.textSize = 6.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText(String.format(Locale.US, "%.0f%%", pct), legStartX + 58f, legY + 2.5f, paint)

            legY += 22f
        }

        // Right Pane: Category Table
        val tableLeft = startX + donutPaneWidth + 10f
        val tableWidth = contentWidth - donutPaneWidth - 10f
        val tableRect = RectF(tableLeft, startY, tableLeft + tableWidth, startY + totalAreaHeight)
        drawCardBase(canvas, tableRect, COLOR_WHITE, COLOR_BORDER_CARD, paint)

        // Table Header
        paint.color = COLOR_TABLE_HEADER_BG
        canvas.drawRoundRect(RectF(tableLeft, startY, tableLeft + tableWidth, startY + 18f), 6f, 6f, paint)

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 7.0f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

        val colRank = tableLeft + 8f
        val colCat = tableLeft + 30f
        val colCount = tableLeft + 145f
        val colAmt = tableLeft + 220f
        val colShare = tableLeft + tableWidth - 10f

        canvas.drawText("#", colRank, startY + 12f, paint)
        canvas.drawText("CATEGORY", colCat, startY + 12f, paint)
        canvas.drawText("ITEMS", colCount, startY + 12f, paint)
        canvas.drawText("SPENT", colAmt, startY + 12f, paint)
        val shareHdr = "SHARE"
        canvas.drawText(shareHdr, colShare - paint.measureText(shareHdr), startY + 12f, paint)

        var curRowY = startY + 20f
        val rowH = 18f
        val topCategories = categoryBreakdown.take(4)

        for ((idx, pair) in topCategories.withIndex()) {
            val (category, amount) = pair
            val count = expenses.count { it.category == category }
            val pct = if (totalSpend > 0) (amount / totalSpend * 100) else 0.0

            if (idx % 2 == 1) {
                paint.color = COLOR_ZEBRA_ROW
                canvas.drawRect(RectF(tableLeft, curRowY, tableLeft + tableWidth, curRowY + rowH), paint)
            }

            paint.color = COLOR_TEXT_MUTED
            paint.textSize = 7.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText("${idx + 1}", colRank, curRowY + 12f, paint)

            // Category Icon Glyph & Name
            drawCategoryGlyph(canvas, colCat + 4f, curRowY + 8f, category, paint)

            paint.color = COLOR_DARK_NAVY
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(truncateText(category, 18), colCat + 14f, curRowY + 12f, paint)

            paint.color = COLOR_TEXT_MUTED
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText("$count", colCount, curRowY + 12f, paint)

            paint.color = COLOR_DARK_NAVY
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            val catAmt = "$currencySymbol${formatCurrency(amount)}"
            canvas.drawText(catAmt, colAmt, curRowY + 12f, paint)

            // Percentage & bar
            val barW = 34f
            val fillW = (barW * (pct / 100f).toFloat()).coerceIn(2f, barW)
            paint.color = COLOR_BORDER_CARD
            canvas.drawRoundRect(RectF(colShare - barW - 30f, curRowY + 6f, colShare - 30f, curRowY + 11f), 2f, 2f, paint)
            paint.color = donutColors[idx % donutColors.size]
            canvas.drawRoundRect(RectF(colShare - barW - 30f, curRowY + 6f, colShare - barW - 30f + fillW, curRowY + 11f), 2f, 2f, paint)

            paint.color = COLOR_DARK_NAVY
            paint.textSize = 7.0f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            val pctStr = String.format(Locale.US, "%.1f%%", pct)
            canvas.drawText(pctStr, colShare - paint.measureText(pctStr), curRowY + 12f, paint)

            curRowY += rowH
        }

        // Analytical summary callout at bottom of right card
        val calloutY = startY + totalAreaHeight - 18f
        paint.color = COLOR_INSIGHTS_BG
        canvas.drawRoundRect(RectF(tableLeft + 6f, calloutY, tableLeft + tableWidth - 6f, calloutY + 14f), 3f, 3f, paint)

        val topCategoryName = categoryBreakdown.firstOrNull()?.first ?: "General Expenses"
        val topCatShare = if (totalSpend > 0) ((categoryBreakdown.firstOrNull()?.second ?: 0.0) / totalSpend * 100).toInt() else 0

        paint.color = COLOR_BRAND_PRIMARY
        paint.textSize = 6.2f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("INSIGHT:", tableLeft + 12f, calloutY + 10f, paint)

        paint.color = COLOR_TEXT_DARK
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val insightText = "$topCategoryName is your primary spend driver ($topCatShare% of total outflow)."
        canvas.drawText(truncateText(insightText, 60), tableLeft + 52f, calloutY + 10f, paint)
    }

    /**
     * Draws the Itemized Transactions Ledger Table.
     * Accurately formats debited transactions as -10 and credited transactions as +10.
     */
    private fun drawItemizedLedgerTable(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        contentWidth: Float,
        transactions: List<ExpenseEntity>,
        startIndex: Int,
        currencySymbol: String,
        paint: Paint
    ): Float {
        val rowHeight = 19f

        // Table Header
        paint.color = COLOR_TABLE_HEADER_BG
        canvas.drawRoundRect(RectF(startX, startY, startX + contentWidth, startY + rowHeight), 5f, 5f, paint)

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 7.0f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

        val colRank = startX + 8f
        val colDate = startX + 32f
        val colTitle = startX + 90f
        val colCat = startX + 260f
        val colMethod = startX + 365f
        val colType = startX + 435f
        val colAmt = startX + contentWidth - 10f

        canvas.drawText("#", colRank, startY + 12.5f, paint)
        canvas.drawText("DATE", colDate, startY + 12.5f, paint)
        canvas.drawText("DESCRIPTION / MERCHANT", colTitle, startY + 12.5f, paint)
        canvas.drawText("CATEGORY", colCat, startY + 12.5f, paint)
        canvas.drawText("CHANNEL", colMethod, startY + 12.5f, paint)
        canvas.drawText("TYPE", colType, startY + 12.5f, paint)
        val amtHdr = "AMOUNT"
        canvas.drawText(amtHdr, colAmt - paint.measureText(amtHdr), startY + 12.5f, paint)

        var curRowY = startY + rowHeight + 2f
        val dateFormat = SimpleDateFormat("dd MMM", Locale.getDefault())

        if (transactions.isEmpty()) {
            paint.color = COLOR_TEXT_MUTED
            paint.textSize = 8.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
            canvas.drawText("No transaction records found for this period.", startX + 16f, curRowY + 14f, paint)
            return curRowY + 24f
        }

        for ((idx, exp) in transactions.withIndex()) {
            val globalIdx = startIndex + idx + 1

            if (idx % 2 == 1) {
                paint.color = COLOR_ZEBRA_ROW
                canvas.drawRect(RectF(startX, curRowY - 1f, startX + contentWidth, curRowY + rowHeight - 1f), paint)
            }

            // Index
            paint.color = COLOR_TEXT_MUTED
            paint.textSize = 7.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText("$globalIdx", colRank, curRowY + 11.5f, paint)

            // Date
            val dateLabel = dateFormat.format(Date(exp.timestamp))
            canvas.drawText(dateLabel, colDate, curRowY + 11.5f, paint)

            // Merchant / Title
            paint.color = COLOR_DARK_NAVY
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(truncateText(exp.title, 28), colTitle, curRowY + 11.5f, paint)

            // Category Badge
            val catText = truncateText(exp.category, 14)
            paint.textSize = 6.5f
            val catBadgeW = paint.measureText(catText) + 18f
            paint.color = COLOR_BG_SLATE
            canvas.drawRoundRect(RectF(colCat, curRowY + 2f, colCat + catBadgeW, curRowY + 14.5f), 3f, 3f, paint)
            paint.color = COLOR_BORDER_CARD
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 0.5f
            canvas.drawRoundRect(RectF(colCat, curRowY + 2f, colCat + catBadgeW, curRowY + 14.5f), 3f, 3f, paint)
            paint.style = Paint.Style.FILL

            drawCategoryGlyph(canvas, colCat + 6f, curRowY + 8f, exp.category, paint)

            paint.color = COLOR_TEXT_DARK
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(catText, colCat + 13f, curRowY + 10.5f, paint)

            // Payment Channel Badge
            val rawMethod = if (exp.isCash) "CASH" else exp.paymentMethod.uppercase(Locale.getDefault())
            val methodText = truncateText(rawMethod, 10)
            paint.textSize = 6.5f
            val methodBadgeW = paint.measureText(methodText) + 16f
            paint.color = if (exp.isCash) COLOR_AMBER_BG else COLOR_SKY_BG
            canvas.drawRoundRect(RectF(colMethod, curRowY + 2f, colMethod + methodBadgeW, curRowY + 14.5f), 3f, 3f, paint)

            drawMethodGlyph(canvas, colMethod + 5f, curRowY + 8f, rawMethod, paint)

            paint.color = if (exp.isCash) COLOR_AMBER_CASH else COLOR_SKY_DIGITAL
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(methodText, colMethod + 11f, curRowY + 10.5f, paint)

            // Transaction Type (DEBIT vs CREDIT)
            val isCredit = exp.type.equals("INCOME", true) || exp.type.equals("CREDIT", true)
            val typeText = if (isCredit) "CREDIT" else "DEBIT"
            paint.color = if (isCredit) COLOR_EMERALD_BG else COLOR_CORAL_BG
            canvas.drawRoundRect(RectF(colType, curRowY + 2f, colType + 32f, curRowY + 14.5f), 3f, 3f, paint)

            paint.color = if (isCredit) COLOR_EMERALD_CREDIT else COLOR_CORAL_DEBIT
            paint.textSize = 6.0f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(typeText, colType + 4f, curRowY + 10.5f, paint)

            // Amount Column: debited as -10 and credited as +10
            val sign = if (isCredit) "+" else "-"
            val formattedAmt = if (exp.amount % 1.0 == 0.0) {
                String.format(Locale.US, "%,d", exp.amount.toLong())
            } else {
                String.format(Locale.US, "%,.2f", exp.amount)
            }
            val displayAmt = "$sign$currencySymbol$formattedAmt"

            paint.color = if (isCredit) COLOR_EMERALD_CREDIT else COLOR_CORAL_DEBIT
            paint.textSize = 8.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(displayAmt, colAmt - paint.measureText(displayAmt), curRowY + 11.5f, paint)

            curRowY += rowHeight
        }

        // Table bottom rule
        paint.color = COLOR_BORDER_CARD
        paint.strokeWidth = 0.6f
        canvas.drawLine(startX, curRowY, startX + contentWidth, curRowY, paint)

        return curRowY
    }

    /**
     * Draws Monthly Highlights and Daily Spending Trend Cards.
     */
    private fun drawHighlightsAndTrend(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        contentWidth: Float,
        expenses: List<ExpenseEntity>,
        currencySymbol: String,
        paint: Paint
    ) {
        val gap = 10f
        val cardW = (contentWidth - gap) / 2f
        val cardH = 74f

        // Card A: Highlights
        val cardARect = RectF(startX, startY, startX + cardW, startY + cardH)
        drawCardBase(canvas, cardARect, COLOR_WHITE, COLOR_BORDER_CARD, paint)

        drawIconBadge(canvas, startX + 10f, startY + 8f, 15f, COLOR_SKY_BG, paint) { c, cx, cy ->
            paint.color = COLOR_BRAND_PRIMARY
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.2f
            c.drawArc(RectF(cx - 4.5f, cy - 4.5f, cx + 4.5f, cy + 2f), 0f, 180f, true, paint)
            c.drawLine(cx, cy + 2f, cx, cy + 4.5f, paint)
            c.drawLine(cx - 3f, cy + 4.5f, cx + 3f, cy + 4.5f, paint)
            paint.style = Paint.Style.FILL
        }

        paint.color = COLOR_DARK_NAVY
        paint.textSize = 8.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Monthly Financial Highlights", startX + 30f, startY + 19f, paint)

        val minTxn = if (expenses.isNotEmpty()) expenses.minOf { it.amount } else 0.0
        val maxTxn = if (expenses.isNotEmpty()) expenses.maxOf { it.amount } else 0.0
        val totalVolume = expenses.sumOf { it.amount }
        val avgTxn = if (expenses.isNotEmpty()) totalVolume / expenses.size else 0.0

        val col1X = startX + 12f
        val col2X = startX + cardW * 0.36f
        val col3X = startX + cardW * 0.70f

        paint.color = COLOR_DARK_NAVY
        paint.textSize = 11.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("$currencySymbol${formatCurrency(minTxn)}", col1X, startY + 44f, paint)
        canvas.drawText("$currencySymbol${formatCurrency(maxTxn)}", col2X, startY + 44f, paint)
        canvas.drawText("$currencySymbol${formatCurrency(avgTxn)}", col3X, startY + 44f, paint)

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 6.2f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Smallest Debit", col1X, startY + 56f, paint)
        canvas.drawText("Peak Single Expense", col2X, startY + 56f, paint)
        canvas.drawText("Mean Ticket Size", col3X, startY + 56f, paint)

        // Dividers
        paint.color = COLOR_BORDER_CARD
        paint.strokeWidth = 0.6f
        canvas.drawLine(col2X - 8f, startY + 34f, col2X - 8f, startY + 60f, paint)
        canvas.drawLine(col3X - 8f, startY + 34f, col3X - 8f, startY + 60f, paint)

        // Card B: 30-Day Spending Trend
        val cardBX = startX + cardW + gap
        val cardBRect = RectF(cardBX, startY, cardBX + cardW, startY + cardH)
        drawCardBase(canvas, cardBRect, COLOR_WHITE, COLOR_BORDER_CARD, paint)

        drawIconBadge(canvas, cardBX + 10f, startY + 8f, 15f, COLOR_CORAL_BG, paint) { c, cx, cy ->
            paint.color = COLOR_CORAL_DEBIT
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.2f
            val p = Path().apply {
                moveTo(cx - 4f, cy + 3f)
                lineTo(cx - 1f, cy - 1f)
                lineTo(cx + 2f, cy + 2f)
                lineTo(cx + 5f, cy - 3f)
            }
            c.drawPath(p, paint)
            paint.style = Paint.Style.FILL
        }

        paint.color = COLOR_DARK_NAVY
        paint.textSize = 8.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("30-Day Spending Trajectory", cardBX + 30f, startY + 19f, paint)

        val chartLeft = cardBX + 32f
        val chartRight = cardBX + cardW - 12f
        val chartTop = startY + 32f
        val chartBottom = startY + 58f

        val cal = Calendar.getInstance()
        val dailyMap = mutableMapOf<Int, Double>()
        for (exp in expenses) {
            cal.timeInMillis = exp.timestamp
            val day = cal.get(Calendar.DAY_OF_MONTH)
            dailyMap[day] = (dailyMap[day] ?: 0.0) + exp.amount
        }

        val checkPoints = listOf(1, 8, 15, 22, 30)
        val checkpointSpends = checkPoints.map { cpDay ->
            when (cpDay) {
                1 -> (1..4).sumOf { dailyMap[it] ?: 0.0 }
                8 -> (5..11).sumOf { dailyMap[it] ?: 0.0 }
                15 -> (12..18).sumOf { dailyMap[it] ?: 0.0 }
                22 -> (19..25).sumOf { dailyMap[it] ?: 0.0 }
                else -> (26..31).sumOf { dailyMap[it] ?: 0.0 }
            }
        }

        val maxSpend = checkpointSpends.maxOrNull() ?: 0.0
        val peakScale = if (maxSpend > 0) ceil(maxSpend / 10.0) * 10.0 else 20.0

        // Y-axis labels
        paint.color = COLOR_TEXT_LIGHT
        paint.textSize = 5.2f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("$currencySymbol${peakScale.toInt()}", cardBX + 6f, chartTop + 2f, paint)
        canvas.drawText("$currencySymbol 0", cardBX + 6f, chartBottom + 2f, paint)

        // Grid lines
        paint.color = COLOR_BORDER_LIGHT
        paint.strokeWidth = 0.5f
        canvas.drawLine(chartLeft, chartTop, chartRight, chartTop, paint)
        canvas.drawLine(chartLeft, (chartTop + chartBottom) / 2f, chartRight, (chartTop + chartBottom) / 2f, paint)
        canvas.drawLine(chartLeft, chartBottom, chartRight, chartBottom, paint)

        // Plot trajectory
        val stepW = (chartRight - chartLeft) / 4f
        val pts = mutableListOf<Pair<Float, Float>>()
        for (si in 0..4) {
            val sx = chartLeft + si * stepW
            val sp = checkpointSpends[si]
            val normH = (sp / peakScale).toFloat().coerceIn(0f, 1f)
            val sy = chartBottom - normH * (chartBottom - chartTop)
            pts.add(Pair(sx, sy))
        }

        // Area under curve fill
        val areaPath = Path().apply {
            moveTo(pts[0].first, chartBottom)
            for (pt in pts) lineTo(pt.first, pt.second)
            lineTo(pts.last().first, chartBottom)
            close()
        }
        paint.color = Color.argb(30, 225, 29, 72)
        canvas.drawPath(areaPath, paint)

        // Polyline
        paint.color = COLOR_CORAL_DEBIT
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.3f
        val linePath = Path().apply {
            moveTo(pts[0].first, pts[0].second)
            for (i in 1..4) lineTo(pts[i].first, pts[i].second)
        }
        canvas.drawPath(linePath, paint)
        paint.style = Paint.Style.FILL

        for (pt in pts) {
            paint.color = COLOR_WHITE
            canvas.drawCircle(pt.first, pt.second, 3f, paint)
            paint.color = COLOR_CORAL_DEBIT
            canvas.drawCircle(pt.first, pt.second, 2f, paint)
        }
    }

    /**
     * Draws the Executive Footer.
     * Keeps the center KU monogram and developer credit ("Developed by:- Kevin Umrigar").
     * The corner watermark is completely removed!
     */
    private fun drawExecutiveFooter(
        canvas: Canvas,
        pageWidth: Int,
        pageHeight: Int,
        margin: Float,
        pageNum: Int,
        totalPages: Int,
        reportDate: String,
        paint: Paint
    ) {
        val footerY = pageHeight - margin - 12f

        // Top thin rule
        paint.color = COLOR_BORDER_CARD
        paint.strokeWidth = 0.6f
        canvas.drawLine(margin, footerY - 18f, pageWidth - margin, footerY - 18f, paint)

        // Left: PaisaWise Brand
        drawPaisaWiseEmblem(canvas, margin, footerY - 14f, 22f, paint)

        paint.color = COLOR_DARK_NAVY
        paint.textSize = 8.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Paisa", margin + 26f, footerY - 4f, paint)
        val pW = paint.measureText("Paisa")

        paint.color = COLOR_BRAND_PRIMARY
        canvas.drawText("Wise", margin + 26f + pW, footerY - 4f, paint)

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 6.0f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Smart Expense Ledger", margin + 26f, footerY + 5f, paint)

        // Center: KU Monogram & Developer Branding (strictly preserved as requested!)
        val midX = pageWidth / 2f
        val centerLine1 = "Thank you for tracking your expenses with Paisa Wise."
        val centerLine2 = "Stay consistent. Spend smarter."

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 6.2f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val cW1 = paint.measureText(centerLine1)
        val cW2 = paint.measureText(centerLine2)
        canvas.drawText(centerLine1, (pageWidth - cW1) / 2f, footerY - 8f, paint)
        canvas.drawText(centerLine2, (pageWidth - cW2) / 2f, footerY - 0.5f, paint)

        // Center Serif KU monogram rule: ── KU ──
        paint.color = COLOR_BORDER_CARD
        paint.strokeWidth = 0.6f
        canvas.drawLine(midX - 34f, footerY + 7f, midX - 10f, footerY + 7f, paint)
        canvas.drawLine(midX + 10f, footerY + 7f, midX + 34f, footerY + 7f, paint)

        paint.color = COLOR_TEXT_DARK
        paint.textSize = 7f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        val kuStr = "KU"
        canvas.drawText(kuStr, midX - paint.measureText(kuStr) / 2f, footerY + 9f, paint)

        // Developer Credit: "Developed by:- Kevin Umrigar"
        paint.color = COLOR_TEXT_DARK
        paint.textSize = 6.8f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val devText = "Developed by:- Kevin Umrigar"
        val devW = paint.measureText(devText)
        canvas.drawText(devText, (pageWidth - devW) / 2f, footerY + 18f, paint)

        // Right: Date & Page Indicator
        val rightText1 = "Statement: $reportDate"
        val rightText2 = "Page $pageNum of $totalPages"

        val divRightX = pageWidth - margin - 85f
        paint.color = COLOR_BORDER_CARD
        paint.strokeWidth = 0.8f
        canvas.drawLine(divRightX, footerY - 14f, divRightX, footerY + 14f, paint)

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 6.2f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(rightText1, divRightX + 10f, footerY - 3f, paint)

        paint.color = COLOR_DARK_NAVY
        paint.textSize = 8.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(rightText2, divRightX + 10f, footerY + 8f, paint)
    }

    private fun drawContinuationHeader(
        canvas: Canvas,
        startX: Float,
        startY: Float,
        contentWidth: Float,
        monthLabel: String,
        pageNum: Int,
        totalPages: Int,
        paint: Paint
    ) {
        val headerHeight = 32f
        val headerRect = RectF(startX, startY, startX + contentWidth, startY + headerHeight)

        paint.color = COLOR_BG_SLATE
        canvas.drawRoundRect(headerRect, 6f, 6f, paint)

        paint.color = COLOR_BORDER_CARD
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.8f
        canvas.drawRoundRect(headerRect, 6f, 6f, paint)
        paint.style = Paint.Style.FILL

        drawPaisaWiseEmblem(canvas, startX + 10f, startY + 5f, 22f, paint)

        paint.color = COLOR_DARK_NAVY
        paint.textSize = 9.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Paisa Wise • Financial Statement Continuation ($monthLabel)", startX + 38f, startY + 20f, paint)

        val pageLabel = "Page $pageNum of $totalPages"
        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 8.0f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val pWidth = paint.measureText(pageLabel)
        canvas.drawText(pageLabel, startX + contentWidth - 12f - pWidth, startY + 20f, paint)
    }

    // =========================================================================
    // EMBLEM & GLYPH VECTOR GRAPHICS
    // =========================================================================

    private fun drawPaisaWiseEmblem(
        canvas: Canvas,
        x: Float,
        y: Float,
        size: Float,
        paint: Paint
    ) {
        val s = size / 32f
        // Bar 1 (Left, Short)
        paint.color = Color.rgb(56, 189, 248) // Light Cyan
        canvas.drawRoundRect(RectF(x + 2f * s, y + 20f * s, x + 8f * s, y + 30f * s), 2f * s, 2f * s, paint)

        // Bar 2 (Middle, Medium)
        paint.color = Color.rgb(37, 99, 235) // Royal Blue
        canvas.drawRoundRect(RectF(x + 10f * s, y + 13f * s, x + 16f * s, y + 30f * s), 2f * s, 2f * s, paint)

        // Bar 3 (Right, Tall)
        paint.color = Color.rgb(29, 78, 216) // Deep Blue
        canvas.drawRoundRect(RectF(x + 18f * s, y + 6f * s, x + 24f * s, y + 30f * s), 2f * s, 2f * s, paint)

        // Growth Arrow
        paint.color = COLOR_BRAND_PRIMARY
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.2f * s
        paint.strokeCap = Paint.Cap.ROUND
        val arrowShaft = Path().apply {
            moveTo(x + 3f * s, y + 24f * s)
            lineTo(x + 27f * s, y + 4f * s)
        }
        canvas.drawPath(arrowShaft, paint)

        // Arrowhead
        paint.style = Paint.Style.FILL
        val headPath = Path().apply {
            moveTo(x + 28f * s, y + 3f * s)
            lineTo(x + 19f * s, y + 5f * s)
            lineTo(x + 26f * s, y + 12f * s)
            close()
        }
        canvas.drawPath(headPath, paint)
    }

    private fun drawCategoryGlyph(canvas: Canvas, cx: Float, cy: Float, category: String, paint: Paint) {
        val lower = category.lowercase(Locale.getDefault())
        when {
            lower.contains("food") || lower.contains("dining") || lower.contains("restaurant") -> {
                paint.color = COLOR_CORAL_DEBIT
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 0.9f
                canvas.drawLine(cx - 2.5f, cy - 3.5f, cx - 2.5f, cy + 3.5f, paint)
                canvas.drawLine(cx - 4f, cy - 3.5f, cx - 4f, cy - 1f, paint)
                canvas.drawLine(cx - 1f, cy - 3.5f, cx - 1f, cy - 1f, paint)
                canvas.drawLine(cx + 2.5f, cy - 3.5f, cx + 2.5f, cy + 3.5f, paint)
                paint.style = Paint.Style.FILL
            }
            lower.contains("shop") || lower.contains("cloth") || lower.contains("grocer") -> {
                paint.color = COLOR_PURPLE_TXN
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 0.9f
                canvas.drawRect(RectF(cx - 3.5f, cy - 1.5f, cx + 3.5f, cy + 3.5f), paint)
                canvas.drawArc(RectF(cx - 2f, cy - 3.5f, cx + 2f, cy - 0.5f), 180f, 180f, false, paint)
                paint.style = Paint.Style.FILL
            }
            lower.contains("trans") || lower.contains("fuel") || lower.contains("auto") -> {
                paint.color = COLOR_SKY_DIGITAL
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 0.9f
                canvas.drawRoundRect(RectF(cx - 3.5f, cy - 2.5f, cx + 3.5f, cy + 2.5f), 1f, 1f, paint)
                paint.style = Paint.Style.FILL
                canvas.drawCircle(cx - 2f, cy + 3f, 1f, paint)
                canvas.drawCircle(cx + 2f, cy + 3f, 1f, paint)
            }
            else -> {
                paint.color = COLOR_BRAND_PRIMARY
                canvas.drawCircle(cx, cy, 2.5f, paint)
            }
        }
    }

    private fun drawMethodGlyph(canvas: Canvas, cx: Float, cy: Float, method: String, paint: Paint) {
        val lower = method.lowercase(Locale.getDefault())
        if (lower.contains("gpay") || lower.contains("google")) {
            paint.color = Color.rgb(66, 133, 244)
            canvas.drawCircle(cx - 1.5f, cy, 1.8f, paint)
            paint.color = Color.rgb(234, 67, 53)
            canvas.drawCircle(cx + 1.5f, cy, 1.8f, paint)
        } else if (lower.contains("cash")) {
            paint.color = COLOR_AMBER_CASH
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 0.8f
            canvas.drawRect(RectF(cx - 3.5f, cy - 2.5f, cx + 3.5f, cy + 2.5f), paint)
            paint.style = Paint.Style.FILL
            canvas.drawCircle(cx, cy, 1f, paint)
        } else {
            paint.color = COLOR_BRAND_PRIMARY
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 0.8f
            canvas.drawRect(RectF(cx - 3.5f, cy - 2.5f, cx + 3.5f, cy + 2.5f), paint)
            paint.style = Paint.Style.FILL
        }
    }

    private fun drawCardBase(
        canvas: Canvas,
        rect: RectF,
        bgColor: Int,
        borderColor: Int,
        paint: Paint
    ) {
        paint.color = bgColor
        canvas.drawRoundRect(rect, 6f, 6f, paint)

        paint.color = borderColor
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.7f
        canvas.drawRoundRect(rect, 6f, 6f, paint)
        paint.style = Paint.Style.FILL
    }

    private inline fun drawIconBadge(
        canvas: Canvas,
        x: Float,
        y: Float,
        size: Float,
        bgColor: Int,
        paint: Paint,
        drawGlyph: (Canvas, Float, Float) -> Unit
    ) {
        val badgeRect = RectF(x, y, x + size, y + size)
        paint.color = bgColor
        canvas.drawRoundRect(badgeRect, 4f, 4f, paint)
        drawGlyph(canvas, badgeRect.centerX(), badgeRect.centerY())
    }

    fun shareReportFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(chooser)
        } catch (e: Exception) {
            android.util.Log.e("ReportExporter", "Unable to launch share chooser: ${e.message}")
        }
    }

    /**
     * Writes all stored expenses in standard RFC-4180 CSV format directly to a user-selected document Uri
     * (e.g. Downloads / Google Drive via ActivityResultContracts.CreateDocument).
     */
    fun exportRawCsvToUri(
        context: Context,
        uri: android.net.Uri,
        expenses: List<ExpenseEntity>,
        currencySymbol: String
    ): Result<Int> {
        return try {
            val csvContent = generateRawCsvContent(expenses, currencySymbol)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(csvContent.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return Result.failure(IllegalStateException("Unable to open output stream for selected file"))
            Result.success(expenses.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openReportFile(context: Context, file: File, mimeType: String = "text/csv") {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val openIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(openIntent, "Open with Spreadsheet / Excel"))
        } catch (e: Exception) {
            shareReportFile(context, file, mimeType, "Open / Share Spreadsheet")
        }
    }

    private fun formatCurrency(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            String.format(Locale.US, "%,d", amount.toLong())
        } else {
            String.format(Locale.US, "%,.2f", amount)
        }
    }

    private fun formatDecimal(amount: Double): String {
        return String.format(Locale.US, "%.2f", amount)
    }

    private fun formatPercent(pct: Double): String {
        return String.format(Locale.US, "%.1f%%", pct)
    }

    private fun truncateText(text: String, maxChars: Int): String {
        return if (text.length > maxChars) text.take(maxChars - 2) + ".." else text
    }

    private fun escapeCsv(value: String): String {
        val neutralized = if (value.isNotEmpty() && value[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$value"
        } else {
            value
        }
        val clean = neutralized.replace("\"", "\"\"")
        return if (clean.contains(",") || clean.contains("\n") || clean.contains("\r") || clean.contains("\"")) {
            "\"$clean\""
        } else {
            clean
        }
    }
}
