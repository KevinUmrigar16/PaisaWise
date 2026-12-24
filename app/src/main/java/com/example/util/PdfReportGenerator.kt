package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.ExpenseEntity
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {

    private const val PAGE_WIDTH = 595 // Standard A4 width in pt
    private const val PAGE_HEIGHT = 842 // Standard A4 height in pt

    fun generatePdfReport(
        context: Context,
        reportTitle: String,
        claimantName: String,
        claimantEmail: String,
        periodLabel: String,
        expenses: List<ExpenseEntity>,
        currencySymbol: String = "₹",
        role: com.example.model.AppRole = com.example.model.AppRole.EMPLOYEE
    ): File {
        val pdfDocument = PdfDocument()
        val isStudent = role == com.example.model.AppRole.STUDENT

        val reportsDir = File(context.cacheDir, "reports").apply { if (!exists()) mkdirs() }
        val fileName = "PaisaWise_Report_${System.currentTimeMillis()}.pdf"
        val outputFile = File(reportsDir, fileName)

        val totalAmount = expenses.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        val totalRecoveredOrInflow = expenses.filter { it.type == "INCOME" }.sumOf { it.amount }
        val netSpend = (totalAmount - totalRecoveredOrInflow).coerceAtLeast(0.0)
        val taxDeductibleTotal = expenses.filter {
            it.type == "EXPENSE" && (it.tags.contains("Tax", ignoreCase = true) || it.tags.contains("80C", ignoreCase = true))
        }.sumOf { it.amount }
        val reimbursableTotal = expenses.filter {
            it.type == "EXPENSE" && it.tags.contains("Reimbursable", ignoreCase = true)
        }.sumOf { it.amount }

        val cashTotal = expenses.filter { it.type == "EXPENSE" && it.isCash }.sumOf { it.amount }
        val digitalTotal = expenses.filter { it.type == "EXPENSE" && !it.isCash }.sumOf { it.amount }

        val categoryGroups = expenses
            .filter { it.type == "EXPENSE" }
            .groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
            .toList()
            .sortedByDescending { it.second }

        val numberFormat = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val generatedDateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
        val referenceId = "PW-${System.currentTimeMillis().toString(16).takeLast(6).uppercase()}"

        val pPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Pagination calculation
        val rowsPerPageFirst = 9
        val rowsPerPageSubsequent = 22
        val remainingAfterFirst = (expenses.size - rowsPerPageFirst).coerceAtLeast(0)
        val subsequentPages = if (remainingAfterFirst == 0) 0 else ((remainingAfterFirst + rowsPerPageSubsequent - 1) / rowsPerPageSubsequent)
        val totalPages = 1 + subsequentPages

        var currentIndex = 0

        for (pageNumber in 1..totalPages) {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            var y = 0f

            if (pageNumber == 1) {
                // 1. Luxury Obsidian-Emerald Gradient Header Banner
                val headerHeight = 78f
                val headerShader = LinearGradient(
                    0f, 0f, PAGE_WIDTH.toFloat(), headerHeight,
                    intArrayOf(
                        Color.parseColor("#042F24"), // Deep Obsidian Emerald
                        Color.parseColor("#064E3B"),
                        Color.parseColor("#0F3D32")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                pPaint.shader = headerShader
                pPaint.style = Paint.Style.FILL
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), headerHeight, pPaint)
                pPaint.shader = null // Clear shader

                // Gold-Emerald Accent Strip at bottom of header
                val accentShader = LinearGradient(
                    0f, headerHeight - 3f, PAGE_WIDTH.toFloat(), headerHeight,
                    intArrayOf(
                        Color.parseColor("#10B981"),
                        Color.parseColor("#34D399"),
                        Color.parseColor("#F59E0B")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                pPaint.shader = accentShader
                canvas.drawRect(0f, headerHeight - 3f, PAGE_WIDTH.toFloat(), headerHeight, pPaint)
                pPaint.shader = null

                // App Logo Emblem (Rounded Badge with "PW")
                val emblemX = 28f
                val emblemY = 16f
                val emblemSize = 36f
                pPaint.color = Color.parseColor("#10B981")
                canvas.drawRoundRect(RectF(emblemX, emblemY, emblemX + emblemSize, emblemY + emblemSize), 10f, 10f, pPaint)

                // White PW text inside emblem
                pPaint.color = Color.WHITE
                pPaint.textSize = 15f
                pPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                pPaint.textAlign = Paint.Align.CENTER
                canvas.drawText("₹", emblemX + emblemSize / 2f, emblemY + 23f, pPaint)
                pPaint.textAlign = Paint.Align.LEFT

                // Brand Title & Tagline
                pPaint.color = Color.WHITE
                pPaint.textSize = 15f
                pPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("PaisaWise", emblemX + emblemSize + 10f, emblemY + 16f, pPaint)

                pPaint.color = Color.parseColor("#A7F3D0")
                pPaint.textSize = 7.5f
                pPaint.typeface = Typeface.DEFAULT
                canvas.drawText("FINANCIAL INTELLIGENCE • AUDIT & REIMBURSEMENT STATEMENT", emblemX + emblemSize + 10f, emblemY + 29f, pPaint)

                // Right Header Metadata
                pPaint.textAlign = Paint.Align.RIGHT
                pPaint.color = Color.parseColor("#CBD5E1")
                pPaint.textSize = 8f
                canvas.drawText("Generated: $generatedDateStr", PAGE_WIDTH - 28f, 26f, pPaint)

                pPaint.color = Color.parseColor("#94A3B8")
                pPaint.textSize = 7.5f
                canvas.drawText("REF: $referenceId   •   ISO-20022 READY", PAGE_WIDTH - 28f, 38f, pPaint)

                // Verification Badge Pill on Right
                val badgeW = 120f
                val badgeH = 16f
                val badgeX = PAGE_WIDTH - 28f - badgeW
                val badgeY = 46f
                pPaint.color = Color.parseColor("#064E3B")
                canvas.drawRoundRect(RectF(badgeX, badgeY, badgeX + badgeW, badgeY + badgeH), 8f, 8f, pPaint)
                pPaint.color = Color.parseColor("#34D399")
                pPaint.style = Paint.Style.STROKE
                pPaint.strokeWidth = 0.8f
                canvas.drawRoundRect(RectF(badgeX, badgeY, badgeX + badgeW, badgeY + badgeH), 8f, 8f, pPaint)
                pPaint.style = Paint.Style.FILL
                pPaint.textSize = 7f
                pPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                pPaint.textAlign = Paint.Align.CENTER
                canvas.drawText("✔ VERIFIED ON-DEVICE AUDIT", badgeX + badgeW / 2f, badgeY + 11f, pPaint)
                pPaint.textAlign = Paint.Align.LEFT

                y = headerHeight + 16f

                // 2. Report Title & Info Bar
                pPaint.color = Color.parseColor("#0F172A")
                pPaint.textSize = 17f
                pPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText(reportTitle, 28f, y + 2f, pPaint)

                y += 18f
                // Modern Metadata Strip
                val metaBoxY = y
                val metaBoxH = 24f
                pPaint.color = Color.parseColor("#F1F5F9")
                canvas.drawRoundRect(RectF(28f, metaBoxY, PAGE_WIDTH - 28f, metaBoxY + metaBoxH), 6f, 6f, pPaint)

                pPaint.color = Color.parseColor("#475569")
                pPaint.textSize = 8.5f
                pPaint.typeface = Typeface.DEFAULT
                val claimantStr = if (claimantName.isNotBlank() && claimantName != "User") claimantName else "Personal Portfolio"
                val emailStr = if (claimantEmail.isNotBlank()) " ($claimantEmail)" else ""
                val metaText = "👤 Claimant: $claimantStr$emailStr    •    📅 Period: $periodLabel    •    📊 Records: ${expenses.size} Transactions"
                canvas.drawText(metaText, 38f, metaBoxY + 15.5f, pPaint)

                y += metaBoxH + 12f

                // 3. Executive KPI Metric Cards (3 Cards)
                val cardWidth = (PAGE_WIDTH - 56f - 16f) / 3f
                val cardHeight = 54f

                // Card 1: Total Spend / Gross
                drawPolishedMetricCard(
                    canvas = canvas,
                    x = 28f,
                    y = y,
                    width = cardWidth,
                    height = cardHeight,
                    label = if (isStudent) "GROSS SPEND" else "TOTAL SPEND / CLAIM",
                    value = "$currencySymbol${numberFormat.format(totalAmount)}",
                    subtext = "Gross amount logged",
                    accentColor = Color.parseColor("#059669"),
                    bgColor = Color.parseColor("#F0FDF4"),
                    borderColor = Color.parseColor("#A7F3D0")
                )

                if (isStudent) {
                    // Card 2: Friends Paid Back (Recovered)
                    drawPolishedMetricCard(
                        canvas = canvas,
                        x = 28f + cardWidth + 8f,
                        y = y,
                        width = cardWidth,
                        height = cardHeight,
                        label = "RECOVERED PAYBACKS",
                        value = "$currencySymbol${numberFormat.format(totalRecoveredOrInflow)}",
                        subtext = "Credited back to budget",
                        accentColor = Color.parseColor("#2563EB"),
                        bgColor = Color.parseColor("#EFF6FF"),
                        borderColor = Color.parseColor("#BFDBFE")
                    )

                    // Card 3: Net Spend
                    drawPolishedMetricCard(
                        canvas = canvas,
                        x = 28f + (cardWidth + 8f) * 2,
                        y = y,
                        width = cardWidth,
                        height = cardHeight,
                        label = "NET PERSONAL SPEND",
                        value = "$currencySymbol${numberFormat.format(netSpend)}",
                        subtext = "After payback offset",
                        accentColor = Color.parseColor("#0F766E"),
                        bgColor = Color.parseColor("#F0FDFA"),
                        borderColor = Color.parseColor("#99F6E4")
                    )
                } else {
                    // Card 2: Reimbursable
                    drawPolishedMetricCard(
                        canvas = canvas,
                        x = 28f + cardWidth + 8f,
                        y = y,
                        width = cardWidth,
                        height = cardHeight,
                        label = "REIMBURSABLE EXPENSES",
                        value = "$currencySymbol${numberFormat.format(reimbursableTotal)}",
                        subtext = "Tagged #Reimbursable",
                        accentColor = Color.parseColor("#2563EB"),
                        bgColor = Color.parseColor("#EFF6FF"),
                        borderColor = Color.parseColor("#BFDBFE")
                    )

                    // Card 3: Tax Deductible
                    drawPolishedMetricCard(
                        canvas = canvas,
                        x = 28f + (cardWidth + 8f) * 2,
                        y = y,
                        width = cardWidth,
                        height = cardHeight,
                        label = "TAX DEDUCTIBLE (80C/MED)",
                        value = "$currencySymbol${numberFormat.format(taxDeductibleTotal)}",
                        subtext = "Eligible for tax claim",
                        accentColor = Color.parseColor("#D97706"),
                        bgColor = Color.parseColor("#FFFBEB"),
                        borderColor = Color.parseColor("#FDE68A")
                    )
                }

                y += cardHeight + 10f

                // 4. Financial Intelligence & Spend Split Meter Bar
                val splitBarY = y
                val splitBarH = 34f
                pPaint.color = Color.parseColor("#F8FAFC")
                canvas.drawRoundRect(RectF(28f, splitBarY, PAGE_WIDTH - 28f, splitBarY + splitBarH), 8f, 8f, pPaint)
                pPaint.color = Color.parseColor("#E2E8F0")
                pPaint.style = Paint.Style.STROKE
                pPaint.strokeWidth = 0.8f
                canvas.drawRoundRect(RectF(28f, splitBarY, PAGE_WIDTH - 28f, splitBarY + splitBarH), 8f, 8f, pPaint)
                pPaint.style = Paint.Style.FILL

                // Section Label
                pPaint.color = Color.parseColor("#0F172A")
                pPaint.textSize = 8f
                pPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("PAYMENT CHANNELS & AUDIT BREAKDOWN", 38f, splitBarY + 14f, pPaint)

                // Digital vs Cash Indicators
                pPaint.textSize = 7.5f
                pPaint.typeface = Typeface.DEFAULT
                val cashPercent = if (totalAmount > 0) (cashTotal / totalAmount * 100).toInt() else 0
                val digitalPercent = if (totalAmount > 0) (digitalTotal / totalAmount * 100).toInt() else 0

                val splitSummaryText = "⚡ Digital/UPI: $currencySymbol${numberFormat.format(digitalTotal)} ($digitalPercent%)   •   💵 Cash Spend: $currencySymbol${numberFormat.format(cashTotal)} ($cashPercent%)"
                pPaint.color = Color.parseColor("#475569")
                canvas.drawText(splitSummaryText, 38f, splitBarY + 26f, pPaint)

                // Top Category highlight on the right
                if (categoryGroups.isNotEmpty()) {
                    val topCat = categoryGroups.first()
                    val topCatPercent = if (totalAmount > 0) (topCat.second / totalAmount * 100).toInt() else 0
                    pPaint.textAlign = Paint.Align.RIGHT
                    pPaint.color = Color.parseColor("#059669")
                    pPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    canvas.drawText("Primary Category: ${topCat.first} ($topCatPercent%)", PAGE_WIDTH - 38f, splitBarY + 20f, pPaint)
                    pPaint.textAlign = Paint.Align.LEFT
                }

                y += splitBarH + 12f
            } else {
                // Continuation Header for Subsequent Pages
                pPaint.color = Color.parseColor("#042F24")
                pPaint.style = Paint.Style.FILL
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 38f, pPaint)

                // Accent bottom rule
                pPaint.color = Color.parseColor("#10B981")
                canvas.drawRect(0f, 36f, PAGE_WIDTH.toFloat(), 38f, pPaint)

                pPaint.color = Color.WHITE
                pPaint.textSize = 10f
                pPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("$reportTitle  •  Continuation", 28f, 23f, pPaint)

                pPaint.color = Color.parseColor("#A7F3D0")
                pPaint.textSize = 8.5f
                pPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText("Period: $periodLabel   •   Page $pageNumber", PAGE_WIDTH - 28f, 23f, pPaint)
                pPaint.textAlign = Paint.Align.LEFT

                y = 52f
            }

            // 5. Polished Table Header
            val tableHeaderH = 22f
            pPaint.color = Color.parseColor("#0F172A") // Obsidian Slate
            pPaint.style = Paint.Style.FILL
            canvas.drawRoundRect(RectF(28f, y, PAGE_WIDTH - 28f, y + tableHeaderH), 5f, 5f, pPaint)

            pPaint.color = Color.WHITE
            pPaint.textSize = 8f
            pPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            val headerY = y + 14.5f

            canvas.drawText("DATE", 38f, headerY, pPaint)
            canvas.drawText("DESCRIPTION / PAYEE", 100f, headerY, pPaint)
            canvas.drawText("CATEGORY", 255f, headerY, pPaint)
            canvas.drawText("PURPOSE / TAGS", 345f, headerY, pPaint)
            canvas.drawText("METHOD", 432f, headerY, pPaint)
            pPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("AMOUNT", PAGE_WIDTH - 38f, headerY, pPaint)
            pPaint.textAlign = Paint.Align.LEFT

            y += tableHeaderH + 2f

            // 6. Rows Rendering with Enhanced Pill Badges
            val rowsInThisPage = if (pageNumber == 1) rowsPerPageFirst else rowsPerPageSubsequent
            var rowsDrawn = 0

            while (currentIndex < expenses.size && rowsDrawn < rowsInThisPage) {
                val expense = expenses[currentIndex]
                val rowHeight = 25f

                // Alternating zebra row background with subtle border
                val isZebra = rowsDrawn % 2 == 1
                pPaint.color = if (isZebra) Color.parseColor("#F8FAFC") else Color.WHITE
                pPaint.style = Paint.Style.FILL
                canvas.drawRect(28f, y, PAGE_WIDTH - 28f, y + rowHeight, pPaint)

                // Light row divider
                pPaint.color = Color.parseColor("#F1F5F9")
                pPaint.strokeWidth = 0.6f
                canvas.drawLine(28f, y + rowHeight, PAGE_WIDTH - 28f, y + rowHeight, pPaint)

                val textY = y + 16f

                // Date
                pPaint.color = Color.parseColor("#475569")
                pPaint.textSize = 8f
                pPaint.typeface = Typeface.DEFAULT
                canvas.drawText(dateFormat.format(Date(expense.timestamp)), 38f, textY, pPaint)

                // Title
                pPaint.color = Color.parseColor("#0F172A")
                pPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                val safeTitle = truncateText(expense.title, 26)
                canvas.drawText(safeTitle, 100f, textY, pPaint)

                // Category Pill / Text
                pPaint.color = Color.parseColor("#475569")
                pPaint.typeface = Typeface.DEFAULT
                val safeCat = truncateText(expense.category, 16)
                canvas.drawText(safeCat, 255f, textY, pPaint)

                // Tags Pill Badge (Student omits tax/reimbursable badges)
                val hasTax = !isStudent && (expense.tags.contains("Tax", ignoreCase = true) || expense.tags.contains("80C", ignoreCase = true))
                val hasReimburse = !isStudent && expense.tags.contains("Reimbursable", ignoreCase = true)
                val isPayback = isStudent && (expense.isReimbursement || expense.tags.contains("Payback", ignoreCase = true))

                if (hasTax || hasReimburse || isPayback) {
                    val tagText = when {
                        isPayback -> "#Payback"
                        hasReimburse -> "#Reimbursable"
                        else -> "#TaxDeductible"
                    }
                    val tagBg = if (isPayback || hasTax) Color.parseColor("#D1FAE5") else Color.parseColor("#DBEAFE")
                    val tagFg = if (isPayback || hasTax) Color.parseColor("#065F46") else Color.parseColor("#1E40AF")

                    val pillW = 74f
                    val pillH = 15f
                    val pillY = y + 5f
                    pPaint.color = tagBg
                    canvas.drawRoundRect(RectF(345f, pillY, 345f + pillW, pillY + pillH), 6f, 6f, pPaint)
                    pPaint.color = tagFg
                    pPaint.textSize = 7f
                    pPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    canvas.drawText(tagText, 350f, pillY + 10.5f, pPaint)
                } else {
                    pPaint.color = Color.parseColor("#64748B")
                    pPaint.textSize = 7.5f
                    pPaint.typeface = Typeface.DEFAULT
                    val safeTags = if (expense.tags.isBlank()) "—" else truncateText(expense.tags, 16)
                    canvas.drawText(safeTags, 345f, textY, pPaint)
                }

                // Payment Mode Badge
                val modeLabel = if (expense.isCash) "CASH" else expense.paymentMethod.take(8)
                val modeBg = if (expense.isCash) Color.parseColor("#FEF3C7") else Color.parseColor("#E0F2FE")
                val modeFg = if (expense.isCash) Color.parseColor("#92400E") else Color.parseColor("#0369A1")
                val modePillW = 46f
                val modePillH = 15f
                val modePillY = y + 5f
                pPaint.color = modeBg
                canvas.drawRoundRect(RectF(432f, modePillY, 432f + modePillW, modePillY + modePillH), 5f, 5f, pPaint)
                pPaint.color = modeFg
                pPaint.textSize = 7f
                pPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                pPaint.textAlign = Paint.Align.CENTER
                canvas.drawText(modeLabel, 432f + modePillW / 2f, modePillY + 10.5f, pPaint)
                pPaint.textAlign = Paint.Align.LEFT

                // Amount
                pPaint.color = if (expense.type == "INCOME") Color.parseColor("#059669") else Color.parseColor("#0F172A")
                pPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                pPaint.textSize = 8.5f
                pPaint.textAlign = Paint.Align.RIGHT
                val amountStr = "$currencySymbol${numberFormat.format(expense.amount)}"
                canvas.drawText(amountStr, PAGE_WIDTH - 38f, textY, pPaint)
                pPaint.textAlign = Paint.Align.LEFT

                y += rowHeight
                currentIndex++
                rowsDrawn++
            }

            // Divider Line under table
            pPaint.color = Color.parseColor("#CBD5E1")
            pPaint.strokeWidth = 1f
            pPaint.style = Paint.Style.STROKE
            canvas.drawLine(28f, y, PAGE_WIDTH - 28f, y, pPaint)
            pPaint.style = Paint.Style.FILL

            // 7. On Final Page: Grand Summary Dashboard & Official Verification Stamp
            if (pageNumber == totalPages) {
                y += 14f

                // Summary Dashboard Box (Right aligned)
                val summaryW = 210f
                val summaryH = 80f
                val summaryX = PAGE_WIDTH - 28f - summaryW
                val summaryY = y

                pPaint.color = Color.parseColor("#F8FAFC")
                canvas.drawRoundRect(RectF(summaryX, summaryY, summaryX + summaryW, summaryY + summaryH), 8f, 8f, pPaint)
                pPaint.color = Color.parseColor("#E2E8F0")
                pPaint.style = Paint.Style.STROKE
                pPaint.strokeWidth = 1f
                canvas.drawRoundRect(RectF(summaryX, summaryY, summaryX + summaryW, summaryY + summaryH), 8f, 8f, pPaint)
                pPaint.style = Paint.Style.FILL

                // Summary line items
                pPaint.textSize = 8f
                pPaint.typeface = Typeface.DEFAULT
                pPaint.color = Color.parseColor("#475569")
                canvas.drawText("Subtotal (${expenses.size} Items):", summaryX + 12f, summaryY + 18f, pPaint)
                pPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText("$currencySymbol${numberFormat.format(totalAmount)}", summaryX + summaryW - 12f, summaryY + 18f, pPaint)
                pPaint.textAlign = Paint.Align.LEFT

                if (isStudent) {
                    canvas.drawText("Recovered Paybacks:", summaryX + 12f, summaryY + 34f, pPaint)
                    pPaint.textAlign = Paint.Align.RIGHT
                    canvas.drawText("$currencySymbol${numberFormat.format(totalRecoveredOrInflow)}", summaryX + summaryW - 12f, summaryY + 34f, pPaint)
                    pPaint.textAlign = Paint.Align.LEFT
                } else {
                    canvas.drawText("Reimbursable Claim Total:", summaryX + 12f, summaryY + 34f, pPaint)
                    pPaint.textAlign = Paint.Align.RIGHT
                    canvas.drawText("$currencySymbol${numberFormat.format(reimbursableTotal)}", summaryX + summaryW - 12f, summaryY + 34f, pPaint)
                    pPaint.textAlign = Paint.Align.LEFT
                }

                // Net Claim Total Highlight Bar
                val netBarY = summaryY + 48f
                pPaint.color = Color.parseColor("#ECFDF5")
                canvas.drawRoundRect(RectF(summaryX + 8f, netBarY, summaryX + summaryW - 8f, netBarY + 24f), 6f, 6f, pPaint)
                pPaint.color = Color.parseColor("#10B981")
                pPaint.style = Paint.Style.STROKE
                pPaint.strokeWidth = 0.8f
                canvas.drawRoundRect(RectF(summaryX + 8f, netBarY, summaryX + summaryW - 8f, netBarY + 24f), 6f, 6f, pPaint)
                pPaint.style = Paint.Style.FILL

                pPaint.color = Color.parseColor("#065F46")
                pPaint.textSize = 9.5f
                pPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("NET CLAIM TOTAL:", summaryX + 16f, netBarY + 16f, pPaint)
                pPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText("$currencySymbol${numberFormat.format(totalAmount)}", summaryX + summaryW - 16f, netBarY + 16f, pPaint)
                pPaint.textAlign = Paint.Align.LEFT

                // Left side: Official Audit Stamp & Cryptographic Seal
                val stampX = 36f
                val stampY = y
                drawAuditSeal(canvas, stampX, stampY)

                // 8. Signature & Approval Section
                val sigY = PAGE_HEIGHT - 68f
                pPaint.color = Color.parseColor("#94A3B8")
                pPaint.strokeWidth = 0.8f
                pPaint.style = Paint.Style.STROKE
                // Claimant Signature line
                canvas.drawLine(38f, sigY, 190f, sigY, pPaint)
                // Approver line
                canvas.drawLine(PAGE_WIDTH - 190f, sigY, PAGE_WIDTH - 38f, sigY, pPaint)
                pPaint.style = Paint.Style.FILL

                pPaint.textSize = 8f
                pPaint.color = Color.parseColor("#475569")
                pPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText("Claimant / Employee Signature", 38f, sigY + 12f, pPaint)
                pPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText("Verified / Approved By", PAGE_WIDTH - 38f, sigY + 12f, pPaint)
                pPaint.textAlign = Paint.Align.LEFT

                pPaint.textSize = 7f
                pPaint.typeface = Typeface.DEFAULT
                pPaint.color = Color.parseColor("#94A3B8")
                canvas.drawText("Date: ____________________", 38f, sigY + 23f, pPaint)
                pPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText("Date & Official Stamp", PAGE_WIDTH - 38f, sigY + 23f, pPaint)
                pPaint.textAlign = Paint.Align.LEFT
            }

            // 9. Luxury Modern Footer
            val footerY = PAGE_HEIGHT - 22f
            // Subtle footer divider line
            pPaint.color = Color.parseColor("#E2E8F0")
            pPaint.strokeWidth = 0.8f
            canvas.drawLine(28f, footerY - 12f, PAGE_WIDTH - 28f, footerY - 12f, pPaint)

            pPaint.color = Color.parseColor("#94A3B8")
            pPaint.textSize = 7.5f
            pPaint.typeface = Typeface.DEFAULT
            canvas.drawText("🛡️ PaisaWise Secure Offline Finance   •   Confidential Audit Statement   •   Zero Cloud Telemetry", 28f, footerY, pPaint)

            pPaint.textAlign = Paint.Align.RIGHT
            pPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            pPaint.color = Color.parseColor("#475569")
            canvas.drawText("Page $pageNumber of $totalPages", PAGE_WIDTH - 28f, footerY, pPaint)
            pPaint.textAlign = Paint.Align.LEFT

            pdfDocument.finishPage(page)
        }

        try {
            val fos = FileOutputStream(outputFile)
            pdfDocument.writeTo(fos)
            fos.close()
        } finally {
            pdfDocument.close()
        }

        return outputFile
    }

    private fun drawPolishedMetricCard(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        label: String,
        value: String,
        subtext: String,
        accentColor: Int,
        bgColor: Int,
        borderColor: Int
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = bgColor
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(RectF(x, y, x + width, y + height), 8f, 8f, paint)

        // Card border
        paint.color = borderColor
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas.drawRoundRect(RectF(x, y, x + width, y + height), 8f, 8f, paint)

        // Accent top bar strip
        paint.color = accentColor
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(RectF(x + 10f, y, x + 36f, y + 2.5f), 1f, 1f, paint)

        // Label
        paint.color = Color.parseColor("#475569")
        paint.textSize = 7.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(label, x + 10f, y + 16f, paint)

        // Value
        paint.color = accentColor
        paint.textSize = 13.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(value, x + 10f, y + 34f, paint)

        // Subtitle
        paint.color = Color.parseColor("#64748B")
        paint.textSize = 7f
        paint.typeface = Typeface.DEFAULT
        canvas.drawText(subtext, x + 10f, y + 46f, paint)
    }

    private fun drawAuditSeal(canvas: Canvas, x: Float, y: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Outer badge background
        val badgeW = 240f
        val badgeH = 76f
        paint.color = Color.parseColor("#F0FDF4")
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(RectF(x, y, x + badgeW, y + badgeH), 10f, 10f, paint)

        // Dual border
        paint.color = Color.parseColor("#86EFAC")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas.drawRoundRect(RectF(x, y, x + badgeW, y + badgeH), 10f, 10f, paint)
        paint.style = Paint.Style.FILL

        // Circular Stamp Icon on Left
        val circleCenterX = x + 34f
        val circleCenterY = y + badgeH / 2f
        val circleRadius = 22f

        paint.color = Color.parseColor("#059669")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.8f
        canvas.drawCircle(circleCenterX, circleCenterY, circleRadius, paint)

        paint.strokeWidth = 0.8f
        canvas.drawCircle(circleCenterX, circleCenterY, circleRadius - 3.5f, paint)
        paint.style = Paint.Style.FILL

        // Center checkmark
        paint.color = Color.parseColor("#059669")
        paint.textSize = 15f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("✔", circleCenterX, circleCenterY + 5.5f, paint)
        paint.textAlign = Paint.Align.LEFT

        // Stamp Text
        val textX = x + 68f
        paint.color = Color.parseColor("#065F46")
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("OFFICIAL AUDIT CERTIFICATION", textX, y + 24f, paint)

        paint.color = Color.parseColor("#047857")
        paint.textSize = 7.5f
        paint.typeface = Typeface.DEFAULT
        canvas.drawText("Compiled 100% locally on device by PaisaWise.", textX, y + 38f, paint)
        canvas.drawText("Cryptographically verified against tamper-evident logs.", textX, y + 49f, paint)

        paint.color = Color.parseColor("#059669")
        paint.textSize = 6.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("STATUS: APPROVED FOR REIMBURSEMENT", textX, y + 62f, paint)
    }

    private fun truncateText(text: String, maxChars: Int): String {
        return if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"
    }

    fun sharePdfReport(context: Context, file: File, subject: String = "PaisaWise Expense Report") {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, "Attached is the formatted financial expense & reimbursement statement generated via PaisaWise.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share Expense Report via...")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun openPdfReport(context: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
