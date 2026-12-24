package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.SplidGroupBundle
import java.io.File
import java.io.FileOutputStream
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SplidExporter {

    private fun safeFileName(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "group" }

    fun shareSummaryText(context: Context, bundle: SplidGroupBundle, summary: SplidGroupSummary) {
        val text = SplidEngine.buildShareSummaryText(bundle, summary)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${bundle.group.name} - Split Summary")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share Split Summary"))
    }

    fun exportAndShareCsv(context: Context, bundle: SplidGroupBundle, summary: SplidGroupSummary) {
        val file = File(context.cacheDir, "splid_${safeFileName(bundle.group.name)}.csv")
        val sym = bundle.group.currencyCode
        val df = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

        FileWriter(file).use { w ->
            w.appendLine("Group,${escapeCsv(bundle.group.name)},Currency,$sym")
            w.appendLine("Total Spend,${SplidEngine.round2(summary.totalExpenseSpend)},Total Income,${SplidEngine.round2(summary.totalIncome)},Net Cost,${SplidEngine.round2(summary.totalNetSpend)}")
            w.appendLine()
            w.appendLine("MEMBER BALANCES")
            w.appendLine("Member,Paid,Share,Net Balance")
            summary.balances.forEach { b ->
                w.appendLine("${escapeCsv(b.member.name)},${b.totalPaid},${b.totalShare},${b.netBalance}")
            }
            w.appendLine()
            w.appendLine("MINIMAL SETTLEMENTS")
            w.appendLine("From,To,Amount,To UPI")
            summary.suggestedTransfers.forEach { t ->
                w.appendLine("${escapeCsv(t.fromName)},${escapeCsv(t.toName)},${t.amount},${escapeCsv(t.toUpiId)}")
            }
            w.appendLine()
            w.appendLine("ENTRIES")
            w.appendLine("Date,Type,Title,Original Amount,Currency,Exchange Rate,Converted Amount ($sym),Split Mode,Paid By,Note")
            bundle.entries.sortedByDescending { it.entry.createdAt }.forEach { item ->
                val e = item.entry
                w.appendLine(
                    listOf(
                        df.format(Date(e.createdAt)),
                        e.entryType,
                        escapeCsv(e.title),
                        e.amount.toString(),
                        e.currencyCode,
                        e.exchangeRate.toString(),
                        e.convertedAmount.toString(),
                        e.splitMode,
                        escapeCsv(e.paidBySummary),
                        escapeCsv(e.note)
                    ).joinToString(",")
                )
            }
        }

        shareFile(context, file, "text/csv", "Share CSV Summary")
    }

    fun exportAndSharePdf(context: Context, bundle: SplidGroupBundle, summary: SplidGroupSummary) {
        val file = File(context.cacheDir, "splid_${safeFileName(bundle.group.name)}.pdf")
        val sym = bundle.group.currencySymbol
        val df = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas: Canvas = page.canvas
        var y = 52f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 20f
            isFakeBoldText = true
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#059669")
            textSize = 13f
            isFakeBoldText = true
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 11f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 10f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 1f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 40f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 48f
            }
        }

        canvas.drawText("${bundle.group.name} — Split Summary", 40f, y, titlePaint)
        y += 18f
        canvas.drawText(
            "Generated ${df.format(Date())}  •  ${bundle.members.size} members  •  ${bundle.entries.size} entries  •  Currency: ${bundle.group.currencyCode}",
            40f,
            y,
            mutedPaint
        )
        y += 14f
        canvas.drawLine(40f, y, pageWidth - 40f, y, linePaint)
        y += 22f

        // Totals
        canvas.drawText("TOTAL SPEND", 40f, y, mutedPaint)
        canvas.drawText("REFUNDS / INCOME", 220f, y, mutedPaint)
        canvas.drawText("NET GROUP COST", 400f, y, mutedPaint)
        y += 16f
        val statPaint = Paint(bodyPaint).apply { textSize = 14f; isFakeBoldText = true }
        canvas.drawText(SplidEngine.formatMoney(sym, summary.totalExpenseSpend), 40f, y, statPaint)
        canvas.drawText(SplidEngine.formatMoney(sym, summary.totalIncome), 220f, y, statPaint)
        canvas.drawText(SplidEngine.formatMoney(sym, summary.totalNetSpend), 400f, y, statPaint)
        y += 28f

        // Balances
        canvas.drawText("MEMBER BALANCES", 40f, y, headingPaint)
        y += 18f
        summary.balances.forEach { b ->
            ensureSpace(18f)
            canvas.drawText(b.member.name, 40f, y, bodyPaint)
            val balPaint = Paint(bodyPaint).apply {
                isFakeBoldText = true
                color = when {
                    b.netBalance > 0.01 -> Color.parseColor("#059669")
                    b.netBalance < -0.01 -> Color.parseColor("#E11D48")
                    else -> Color.parseColor("#64748B")
                }
            }
            val label = when {
                b.netBalance > 0.01 -> "+${SplidEngine.formatMoney(sym, b.netBalance)}"
                b.netBalance < -0.01 -> SplidEngine.formatMoney(sym, b.netBalance)
                else -> "Settled"
            }
            canvas.drawText(label, 420f, y, balPaint)
            y += 17f
        }

        y += 12f
        canvas.drawLine(40f, y, pageWidth - 40f, y, linePaint)
        y += 22f

        // Minimal Payments
        canvas.drawText("HOW TO SETTLE (${summary.suggestedTransfers.size} minimal payment${if (summary.suggestedTransfers.size == 1) "" else "s"})", 40f, y, headingPaint)
        y += 18f
        if (summary.suggestedTransfers.isEmpty()) {
            canvas.drawText("Everyone is all settled up.", 40f, y, bodyPaint)
            y += 18f
        } else {
            summary.suggestedTransfers.forEach { t ->
                ensureSpace(18f)
                canvas.drawText("${t.fromName}  →  ${t.toName}", 40f, y, bodyPaint)
                canvas.drawText(SplidEngine.formatMoney(sym, t.amount), 420f, y, statPaint.apply { textSize = 11f })
                y += 17f
            }
        }

        y += 12f
        canvas.drawLine(40f, y, pageWidth - 40f, y, linePaint)
        y += 22f

        // Entries
        canvas.drawText("ENTRIES", 40f, y, headingPaint)
        y += 18f
        bundle.entries.sortedByDescending { it.entry.createdAt }.forEach { item ->
            ensureSpace(30f)
            val e = item.entry
            val typeLabel = SplidEntryType.fromCode(e.entryType).label
            canvas.drawText("${e.title}  ($typeLabel)", 40f, y, bodyPaint)
            canvas.drawText(SplidEngine.formatMoney(sym, e.convertedAmount), 420f, y, bodyPaint)
            y += 13f
            canvas.drawText(
                "${df.format(Date(e.createdAt))}  •  ${e.paidBySummary}  •  ${SplidSplitMode.fromCode(e.splitMode).label}",
                40f,
                y,
                mutedPaint
            )
            y += 17f
        }

        doc.finishPage(page)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()

        shareFile(context, file, "application/pdf", "Share PDF Summary")
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun escapeCsv(raw: String): String {
        val cleaned = raw.replace("\"", "\"\"")
        return if (cleaned.contains(",") || cleaned.contains("\"") || cleaned.contains("\n")) {
            "\"$cleaned\""
        } else {
            cleaned
        }
    }
}
