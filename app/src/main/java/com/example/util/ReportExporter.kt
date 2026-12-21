package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.model.BudgetAccount
import com.example.data.model.BudgetCategory
import com.example.data.model.BudgetTag
import com.example.data.model.BudgetTransaction
import com.example.data.model.TransactionType
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.max

data class AnnualMonthStats(
    val month: Int, // 1..12
    val incomeXof: Long,
    val expenseXof: Long
) {
    val netXof: Long get() = incomeXof - expenseXof
}

data class AnnualReportSnapshot(
    val year: Int,
    val totalIncomeXof: Long,
    val totalExpenseXof: Long,
    val netSavingsXof: Long,
    val savingsRatePercent: Float,
    val monthlyStats: List<AnnualMonthStats>,
    val bestMonth: AnnualMonthStats?,
    val highestExpenseMonth: AnnualMonthStats?,
    val expenseByCategory: List<Pair<BudgetCategory?, Long>>,
    val expenseByTag: List<Pair<BudgetTag, Long>>,
    val yearTransactions: List<BudgetTransaction>
)

object ReportExporter {

    private const val PDF_WIDTH = 595
    private const val PDF_HEIGHT = 842
    private const val MARGIN = 36f

    private val COLOR_BLACK = Color.parseColor("#0A0A0A")
    private val COLOR_ORANGE = Color.parseColor("#D94E0F")
    private val COLOR_WHITE = Color.parseColor("#FFFFFF")
    private val COLOR_CANVAS = Color.parseColor("#F5F5F7")
    private val COLOR_BORDER = Color.parseColor("#DDDDE2")
    private val COLOR_MUTED = Color.parseColor("#5A5A63")
    private val COLOR_EMERALD = Color.parseColor("#0E7C5B")
    private val COLOR_RED = Color.parseColor("#C81E1E")

    fun exportAnnualPdf(
        context: Context,
        report: AnnualReportSnapshot,
        userDisplayName: String = "Korosili"
    ): Result<Unit> = runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "korosili_rapport_${report.year}.pdf")

        val hasBreakdownPage = report.expenseByCategory.isNotEmpty() || report.expenseByTag.isNotEmpty()
        val totalPages = if (hasBreakdownPage) 2 else 1
        val generatedDate = KoraDate.today().formatShortFr()

        val pdf = PdfDocument()
        try {
            // ---------------- PAGE 1: SYNTHÈSE, GRAPHIQUE 12 MOIS & TABLEAU ----------------
            val page1Info = PdfDocument.PageInfo.Builder(PDF_WIDTH, PDF_HEIGHT, 1).create()
            val page1 = pdf.startPage(page1Info)
            val c1 = page1.canvas

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

            // Solid Pitch Black Top Header Banner (ZERO Gradients)
            fillPaint.color = COLOR_BLACK
            c1.drawRect(0f, 0f, PDF_WIDTH.toFloat(), 88f, fillPaint)

            // Orange brand accent strip at left of header
            fillPaint.color = COLOR_ORANGE
            c1.drawRect(0f, 0f, 8f, 88f, fillPaint)

            // Brand + Title
            textPaint.color = COLOR_ORANGE
            textPaint.textSize = 10f
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            c1.drawText("KOROSILI • DISCIPLINE FINANCIÈRE", MARGIN, 30f, textPaint)

            textPaint.color = COLOR_WHITE
            textPaint.textSize = 22f
            c1.drawText("Rapport Annuel ${report.year}", MARGIN, 58f, textPaint)

            textPaint.color = Color.parseColor("#A3A3AD")
            textPaint.textSize = 9.5f
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            c1.drawText("Titulaire : $userDisplayName  •  Généré le $generatedDate", MARGIN, 75f, textPaint)

            // XOF Pill Badge (top right)
            val badgeRect = RectF(PDF_WIDTH - MARGIN - 94f, 28f, PDF_WIDTH - MARGIN, 54f)
            fillPaint.color = COLOR_ORANGE
            c1.drawRoundRect(badgeRect, 6f, 6f, fillPaint)
            textPaint.color = COLOR_WHITE
            textPaint.textSize = 10f
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textAlign = Paint.Align.CENTER
            c1.drawText("XOF / FCFA", badgeRect.centerX(), badgeRect.centerY() + 3.5f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT

            // KPI Cards Row (4 Institutional Cards)
            var y = 106f
            val contentW = PDF_WIDTH - MARGIN * 2f
            val kpiGap = 10f
            val kpiW = (contentW - kpiGap * 3f) / 4f
            val kpiH = 62f

            val kpis = listOf(
                Triple("REVENUS ANNUELS", XofFormatter.format(report.totalIncomeXof), COLOR_BLACK),
                Triple("DÉPENSES ANNUELLES", XofFormatter.format(report.totalExpenseXof), COLOR_ORANGE),
                Triple(
                    "ÉPARGNE NETTE",
                    XofFormatter.format(report.netSavingsXof, showSign = true),
                    if (report.netSavingsXof >= 0L) COLOR_EMERALD else COLOR_RED
                ),
                Triple(
                    "TAUX D'ÉPARGNE",
                    String.format(Locale.FRANCE, "%.1f %%", report.savingsRatePercent),
                    if (report.savingsRatePercent >= 0f) COLOR_EMERALD else COLOR_RED
                )
            )

            kpis.forEachIndexed { idx, (label, value, color) ->
                val left = MARGIN + idx * (kpiW + kpiGap)
                val rect = RectF(left, y, left + kpiW, y + kpiH)
                fillPaint.color = COLOR_CANVAS
                c1.drawRoundRect(rect, 8f, 8f, fillPaint)
                strokePaint.color = COLOR_BORDER
                c1.drawRoundRect(rect, 8f, 8f, strokePaint)

                textPaint.color = COLOR_MUTED
                textPaint.textSize = 7.5f
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                c1.drawText(label, left + 10f, y + 20f, textPaint)

                textPaint.color = color
                textPaint.textSize = 11.5f
                textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                c1.drawText(truncateText(value, textPaint, kpiW - 18f), left + 10f, y + 44f, textPaint)
            }

            y += kpiH + 14f

            // Highlights Bar (Best Month & Highest Expense Month)
            val hlRect = RectF(MARGIN, y, PDF_WIDTH - MARGIN, y + 32f)
            fillPaint.color = COLOR_WHITE
            c1.drawRoundRect(hlRect, 6f, 6f, fillPaint)
            strokePaint.color = COLOR_BORDER
            c1.drawRoundRect(hlRect, 6f, 6f, strokePaint)

            val bestText = report.bestMonth?.let {
                "Meilleur mois : ${KoraDate.MONTH_FULL_FR[it.month - 1]} (${XofFormatter.format(it.netXof, showSign = true)})"
            } ?: "Meilleur mois : —"
            val highText = report.highestExpenseMonth?.let {
                "Pic de dépenses : ${KoraDate.MONTH_FULL_FR[it.month - 1]} (${XofFormatter.format(it.expenseXof)})"
            } ?: "Pic de dépenses : —"

            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textPaint.textSize = 9f
            textPaint.color = COLOR_BLACK
            c1.drawText(bestText, MARGIN + 12f, y + 20f, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            c1.drawText(highText, PDF_WIDTH - MARGIN - 12f, y + 20f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT

            y += 48f

            // Section: 12-Month Comparative Bar Chart
            textPaint.color = COLOR_BLACK
            textPaint.textSize = 12f
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            c1.drawText("Évolution Mensuelle (Revenus vs Dépenses)", MARGIN, y, textPaint)

            // Chart Legend
            fillPaint.color = COLOR_BLACK
            c1.drawRect(PDF_WIDTH - MARGIN - 126f, y - 8f, PDF_WIDTH - MARGIN - 118f, y, fillPaint)
            textPaint.textSize = 8.5f
            textPaint.color = COLOR_MUTED
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            c1.drawText("Revenus", PDF_WIDTH - MARGIN - 114f, y, textPaint)

            fillPaint.color = COLOR_ORANGE
            c1.drawRect(PDF_WIDTH - MARGIN - 58f, y - 8f, PDF_WIDTH - MARGIN - 50f, y, fillPaint)
            c1.drawText("Dépenses", PDF_WIDTH - MARGIN - 46f, y, textPaint)

            y += 10f
            val chartH = 148f
            val chartRect = RectF(MARGIN, y, PDF_WIDTH - MARGIN, y + chartH)
            fillPaint.color = COLOR_CANVAS
            c1.drawRoundRect(chartRect, 8f, 8f, fillPaint)
            strokePaint.color = COLOR_BORDER
            c1.drawRoundRect(chartRect, 8f, 8f, strokePaint)

            val chartInnerTop = y + 18f
            val chartInnerBottom = y + chartH - 26f
            val chartInnerH = chartInnerBottom - chartInnerTop
            val maxVal = report.monthlyStats
                .flatMap { listOf(it.incomeXof, it.expenseXof) }
                .maxOrNull()
                ?.coerceAtLeast(1L) ?: 1L

            // Subtle horizontal guide lines
            strokePaint.color = COLOR_BORDER
            for (i in 0..3) {
                val gy = chartInnerTop + (chartInnerH / 3f) * i
                c1.drawLine(MARGIN + 12f, gy, PDF_WIDTH - MARGIN - 12f, gy, strokePaint)
            }

            val slotW = (contentW - 24f) / 12f
            val barW = (slotW * 0.32f).coerceAtMost(12f)
            textPaint.textSize = 8f
            textPaint.textAlign = Paint.Align.CENTER

            report.monthlyStats.forEachIndexed { idx, ms ->
                val cx = MARGIN + 12f + slotW * idx + slotW / 2f
                val incH = (ms.incomeXof.toFloat() / maxVal.toFloat()) * chartInnerH
                val expH = (ms.expenseXof.toFloat() / maxVal.toFloat()) * chartInnerH

                if (ms.incomeXof > 0L) {
                    fillPaint.color = COLOR_BLACK
                    c1.drawRoundRect(
                        RectF(cx - barW - 1.5f, chartInnerBottom - max(incH, 2f), cx - 1.5f, chartInnerBottom),
                        2f, 2f, fillPaint
                    )
                }
                if (ms.expenseXof > 0L) {
                    fillPaint.color = COLOR_ORANGE
                    c1.drawRoundRect(
                        RectF(cx + 1.5f, chartInnerBottom - max(expH, 2f), cx + barW + 1.5f, chartInnerBottom),
                        2f, 2f, fillPaint
                    )
                }

                textPaint.color = COLOR_MUTED
                c1.drawText(KoraDate.MONTH_SHORT_FR[idx], cx, y + chartH - 10f, textPaint)
            }
            textPaint.textAlign = Paint.Align.LEFT

            y += chartH + 22f

            // Section: Full 12-Month Breakdown Table
            textPaint.color = COLOR_BLACK
            textPaint.textSize = 12f
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            c1.drawText("Tableau Récapitulatif Mensuel", MARGIN, y, textPaint)
            y += 10f

            val colMonthX = MARGIN + 10f
            val colIncX = MARGIN + contentW * 0.48f
            val colExpX = MARGIN + contentW * 0.74f
            val colNetX = PDF_WIDTH - MARGIN - 10f
            val rowH = 22f

            // Table Header
            fillPaint.color = COLOR_BLACK
            c1.drawRoundRect(RectF(MARGIN, y, PDF_WIDTH - MARGIN, y + rowH + 2f), 6f, 6f, fillPaint)
            textPaint.color = COLOR_WHITE
            textPaint.textSize = 8.5f
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            c1.drawText("MOIS", colMonthX, y + 15f, textPaint)
            textPaint.textAlign = Paint.Align.RIGHT
            c1.drawText("REVENUS", colIncX, y + 15f, textPaint)
            c1.drawText("DÉPENSES", colExpX, y + 15f, textPaint)
            c1.drawText("FLUX NET", colNetX, y + 15f, textPaint)
            textPaint.textAlign = Paint.Align.LEFT

            y += rowH + 3f

            report.monthlyStats.forEachIndexed { idx, ms ->
                if (idx % 2 == 1) {
                    fillPaint.color = COLOR_CANVAS
                    c1.drawRect(MARGIN, y, PDF_WIDTH - MARGIN, y + rowH, fillPaint)
                }
                val baseline = y + 14.5f
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                textPaint.textSize = 9f
                textPaint.color = COLOR_BLACK
                c1.drawText(KoraDate.MONTH_FULL_FR[ms.month - 1], colMonthX, baseline, textPaint)

                textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                textPaint.textSize = 8.5f
                textPaint.textAlign = Paint.Align.RIGHT
                textPaint.color = COLOR_BLACK
                c1.drawText(XofFormatter.format(ms.incomeXof, includeCurrency = false), colIncX, baseline, textPaint)
                textPaint.color = COLOR_ORANGE
                c1.drawText(XofFormatter.format(ms.expenseXof, includeCurrency = false), colExpX, baseline, textPaint)
                textPaint.color = if (ms.netXof >= 0L) COLOR_EMERALD else COLOR_RED
                c1.drawText(XofFormatter.format(ms.netXof, showSign = true, includeCurrency = false), colNetX, baseline, textPaint)
                textPaint.textAlign = Paint.Align.LEFT

                y += rowH
            }

            // Table Total Row
            fillPaint.color = COLOR_BLACK
            c1.drawRoundRect(RectF(MARGIN, y + 2f, PDF_WIDTH - MARGIN, y + rowH + 4f), 6f, 6f, fillPaint)
            val totalBase = y + 16.5f
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textPaint.textSize = 9f
            textPaint.color = COLOR_WHITE
            c1.drawText("TOTAL ${report.year} (FCFA)", colMonthX, totalBase, textPaint)
            textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textPaint.textAlign = Paint.Align.RIGHT
            c1.drawText(XofFormatter.format(report.totalIncomeXof, includeCurrency = false), colIncX, totalBase, textPaint)
            textPaint.color = COLOR_ORANGE
            c1.drawText(XofFormatter.format(report.totalExpenseXof, includeCurrency = false), colExpX, totalBase, textPaint)
            textPaint.color = COLOR_WHITE
            c1.drawText(XofFormatter.format(report.netSavingsXof, showSign = true, includeCurrency = false), colNetX, totalBase, textPaint)
            textPaint.textAlign = Paint.Align.LEFT

            drawPdfFooter(c1, pageNumber = 1, totalPages = totalPages, generatedDate = generatedDate)
            pdf.finishPage(page1)

            // ---------------- PAGE 2: VENTILATIONS CATÉGORIES & TAGS ----------------
            if (hasBreakdownPage) {
                val page2Info = PdfDocument.PageInfo.Builder(PDF_WIDTH, PDF_HEIGHT, 2).create()
                val page2 = pdf.startPage(page2Info)
                val c2 = page2.canvas

                // Compact Pitch Black Header
                fillPaint.color = COLOR_BLACK
                c2.drawRect(0f, 0f, PDF_WIDTH.toFloat(), 60f, fillPaint)
                fillPaint.color = COLOR_ORANGE
                c2.drawRect(0f, 0f, 8f, 60f, fillPaint)

                textPaint.color = COLOR_ORANGE
                textPaint.textSize = 9f
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                c2.drawText("KOROSILI • RAPPORT ANNUEL ${report.year}", MARGIN, 24f, textPaint)

                textPaint.color = COLOR_WHITE
                textPaint.textSize = 16f
                c2.drawText("Ventilations par Catégorie et par Tag", MARGIN, 46f, textPaint)

                var y2 = 88f

                // Category Breakdown
                if (report.expenseByCategory.isNotEmpty()) {
                    textPaint.color = COLOR_BLACK
                    textPaint.textSize = 13f
                    textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    c2.drawText("Dépenses Annuelles par Catégorie", MARGIN, y2, textPaint)
                    y2 += 16f

                    val totalExp = report.totalExpenseXof.coerceAtLeast(1L)
                    report.expenseByCategory.take(12).forEach { (cat, amount) ->
                        val ratio = (amount.toFloat() / totalExp.toFloat()).coerceIn(0f, 1f)
                        val pctText = String.format(Locale.FRANCE, "%.1f %%", ratio * 100f)

                        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                        textPaint.textSize = 10f
                        textPaint.color = COLOR_BLACK
                        c2.drawText(cat?.name ?: "Sans catégorie", MARGIN, y2, textPaint)

                        textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                        textPaint.textSize = 9.5f
                        textPaint.textAlign = Paint.Align.RIGHT
                        textPaint.color = COLOR_MUTED
                        c2.drawText("$pctText  •  ${XofFormatter.format(amount)}", PDF_WIDTH - MARGIN, y2, textPaint)
                        textPaint.textAlign = Paint.Align.LEFT

                        y2 += 7f
                        fillPaint.color = COLOR_CANVAS
                        c2.drawRoundRect(RectF(MARGIN, y2, PDF_WIDTH - MARGIN, y2 + 7f), 3.5f, 3.5f, fillPaint)
                        fillPaint.color = COLOR_ORANGE
                        val barWidth = (contentW * ratio).coerceAtLeast(6f)
                        c2.drawRoundRect(RectF(MARGIN, y2, MARGIN + barWidth, y2 + 7f), 3.5f, 3.5f, fillPaint)
                        y2 += 24f
                    }
                }

                // Tag Breakdown
                if (report.expenseByTag.isNotEmpty() && y2 < PDF_HEIGHT - 140f) {
                    y2 += 12f
                    textPaint.color = COLOR_BLACK
                    textPaint.textSize = 13f
                    textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    c2.drawText("Dépenses Annuelles par Tag", MARGIN, y2, textPaint)
                    y2 += 16f

                    val maxTag = report.expenseByTag.maxOf { it.second }.coerceAtLeast(1L)
                    report.expenseByTag.take(10).forEach { (tag, amount) ->
                        if (y2 > PDF_HEIGHT - 64f) return@forEach
                        val ratio = (amount.toFloat() / maxTag.toFloat()).coerceIn(0f, 1f)

                        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                        textPaint.textSize = 10f
                        textPaint.color = COLOR_BLACK
                        c2.drawText("#${tag.name}", MARGIN, y2, textPaint)

                        textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                        textPaint.textSize = 9.5f
                        textPaint.textAlign = Paint.Align.RIGHT
                        textPaint.color = COLOR_MUTED
                        c2.drawText(XofFormatter.format(amount), PDF_WIDTH - MARGIN, y2, textPaint)
                        textPaint.textAlign = Paint.Align.LEFT

                        y2 += 7f
                        fillPaint.color = COLOR_CANVAS
                        c2.drawRoundRect(RectF(MARGIN, y2, PDF_WIDTH - MARGIN, y2 + 7f), 3.5f, 3.5f, fillPaint)
                        fillPaint.color = COLOR_BLACK
                        val barWidth = (contentW * ratio).coerceAtLeast(6f)
                        c2.drawRoundRect(RectF(MARGIN, y2, MARGIN + barWidth, y2 + 7f), 3.5f, 3.5f, fillPaint)
                        y2 += 24f
                    }
                }

                drawPdfFooter(c2, pageNumber = 2, totalPages = totalPages, generatedDate = generatedDate)
                pdf.finishPage(page2)
            }

            FileOutputStream(file).use { out ->
                pdf.writeTo(out)
            }
        } finally {
            pdf.close()
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Korosili — Rapport Annuel ${report.year} (PDF)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Exporter le rapport PDF ${report.year}")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    private fun drawPdfFooter(
        canvas: android.graphics.Canvas,
        pageNumber: Int,
        totalPages: Int,
        generatedDate: String
    ) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BORDER
            strokeWidth = 1f
        }
        val yLine = PDF_HEIGHT - 38f
        canvas.drawLine(MARGIN, yLine, PDF_WIDTH - MARGIN, yLine, linePaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText("Korosili • Discipline financière XOF • $generatedDate", MARGIN, PDF_HEIGHT - 22f, textPaint)
        textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Page $pageNumber / $totalPages", PDF_WIDTH - MARGIN, PDF_HEIGHT - 22f, textPaint)
    }

    private fun truncateText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }

    fun exportAnnualCsv(
        context: Context,
        report: AnnualReportSnapshot,
        accountsById: Map<String, BudgetAccount>,
        categoriesById: Map<String, BudgetCategory>,
        tagsById: Map<String, BudgetTag>
    ): Result<Unit> = runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "korosili_rapport_${report.year}.csv")

        val sb = StringBuilder()
        // UTF-8 BOM for seamless French Excel character display
        sb.append('\uFEFF')
        sb.appendLine("Date;Type;Titre;Montant (XOF);Compte;Compte Destination;Catégorie;Tags;Note")

        report.yearTransactions
            .sortedByDescending { it.dateEpochDay }
            .forEach { tx ->
                val dateStr = KoraDate.fromEpochDay(tx.dateEpochDay).formatIso()
                val typeStr = tx.transactionType.labelFr
                val accountName = accountsById[tx.accountId]?.name ?: ""
                val toAccountName = tx.toAccountId?.let { accountsById[it]?.name } ?: ""
                val categoryName = tx.categoryId?.let { categoriesById[it]?.name } ?: ""
                val tagNames = tx.tagIds.mapNotNull { tagsById[it]?.name }.joinToString(", ")
                val signedAmount = when (tx.transactionType) {
                    TransactionType.EXPENSE -> -tx.amountXof
                    TransactionType.INCOME -> tx.amountXof
                    TransactionType.TRANSFER -> tx.amountXof
                }
                sb.appendLine(
                    listOf(
                        dateStr,
                        typeStr,
                        tx.title,
                        signedAmount.toString(),
                        accountName,
                        toAccountName,
                        categoryName,
                        tagNames,
                        tx.note.orEmpty()
                    ).joinToString(";") { escapeCsv(it) }
                )
            }

        sb.appendLine()
        sb.appendLine("SYNTHÈSE ANNUELLE ${report.year};Montant (XOF)")
        sb.appendLine("Total Revenus;${report.totalIncomeXof}")
        sb.appendLine("Total Dépenses;${report.totalExpenseXof}")
        sb.appendLine("Épargne Nette;${report.netSavingsXof}")
        sb.appendLine("Taux d'épargne;${String.format(Locale.FRANCE, "%.1f%%", report.savingsRatePercent)}")

        file.writeText(sb.toString(), Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Korosili — Rapport Annuel ${report.year} (XOF)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Exporter le rapport annuel ${report.year}")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun shareExecutiveSummary(
        context: Context,
        report: AnnualReportSnapshot
    ): Result<Unit> = runCatching {
        val text = buildString {
            appendLine("KOROSILI — RAPPORT ANNUEL ${report.year} (XOF)")
            appendLine("============================================")
            appendLine("Revenus totaux   : ${XofFormatter.format(report.totalIncomeXof)}")
            appendLine("Dépenses totales : ${XofFormatter.format(report.totalExpenseXof)}")
            appendLine("Épargne nette    : ${XofFormatter.format(report.netSavingsXof, showSign = true)}")
            appendLine("Taux d'épargne   : ${String.format(Locale.FRANCE, "%.1f %%", report.savingsRatePercent)}")
            report.bestMonth?.let {
                appendLine("Meilleur mois    : ${KoraDate.MONTH_FULL_FR[it.month - 1]} (${XofFormatter.format(it.netXof, showSign = true)})")
            }
            report.highestExpenseMonth?.let {
                appendLine("Mois le + coûteux: ${KoraDate.MONTH_FULL_FR[it.month - 1]} (${XofFormatter.format(it.expenseXof)})")
            }
            if (report.expenseByCategory.isNotEmpty()) {
                appendLine()
                appendLine("Top Catégories de Dépenses :")
                report.expenseByCategory.take(6).forEach { (cat, total) ->
                    appendLine("• ${cat?.name ?: "Sans catégorie"} : ${XofFormatter.format(total)}")
                }
            }
            if (report.expenseByTag.isNotEmpty()) {
                appendLine()
                appendLine("Top Tags :")
                report.expenseByTag.take(5).forEach { (tag, total) ->
                    appendLine("• #${tag.name} : ${XofFormatter.format(total)}")
                }
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Rapport Annuel Korosili ${report.year}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, "Partager le bilan annuel ${report.year}")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    private fun escapeCsv(raw: String): String {
        val cleaned = raw.replace("\r", " ").replace("\n", " ")
        return if (cleaned.contains(';') || cleaned.contains('"') || cleaned.contains(',')) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }
}
