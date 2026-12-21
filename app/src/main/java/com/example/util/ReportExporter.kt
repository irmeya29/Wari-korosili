package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.model.BudgetAccount
import com.example.data.model.BudgetCategory
import com.example.data.model.BudgetTag
import com.example.data.model.BudgetTransaction
import com.example.data.model.TransactionType
import java.io.File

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
        sb.appendLine("Taux d'épargne;${String.format(java.util.Locale.FRANCE, "%.1f%%", report.savingsRatePercent)}")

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
            appendLine("Taux d'épargne   : ${String.format(java.util.Locale.FRANCE, "%.1f %%", report.savingsRatePercent)}")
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
