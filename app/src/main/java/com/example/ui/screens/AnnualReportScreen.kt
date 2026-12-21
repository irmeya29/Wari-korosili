package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AnnualComparisonBarChart
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExecutiveCard
import com.example.ui.theme.ChampagneAmber
import com.example.ui.theme.CoralError
import com.example.ui.theme.DarkOrangePrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoAmountLarge
import com.example.ui.theme.MonoAmountMedium
import com.example.ui.theme.MonoAmountSmall
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.parseHexColor
import com.example.util.KoraDate
import com.example.util.XofFormatter
import com.example.viewmodel.BudgetUiState

@Composable
fun AnnualReportScreen(
    state: BudgetUiState.Ready,
    onBack: () -> Unit,
    onShiftYear: (Int) -> Unit,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
    onShareSummary: () -> Unit
) {
    BackHandler(onBack = onBack)

    val report = state.annualReport
    var selectedMonth by remember(report.year) {
        mutableStateOf(
            if (report.year == KoraDate.today().year) KoraDate.today().month else 1
        )
    }
    val selectedMonthStats = report.monthlyStats.firstOrNull { it.month == selectedMonth }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header + Year Picker
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "BILAN FINANCIER",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Rapport Annuel",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onShiftYear(-1) },
                                modifier = Modifier.testTag("report_prev_year")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = stringResource(R.string.cd_previous_period)
                                )
                            }
                            Text(
                                text = report.year.toString(),
                                style = MonoAmountMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = { onShiftYear(1) },
                                modifier = Modifier.testTag("report_next_year")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = stringResource(R.string.cd_next_period)
                                )
                            }
                        }
                    }
                }
            }

            // Export PDF (Primary) + CSV & Share Action Buttons
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onExportPdf,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkOrangePrimary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("export_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Exporter le Rapport PDF (${report.year})")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportCsv,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_csv_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_export_csv))
                        }

                        OutlinedButton(
                            onClick = onShareSummary,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_summary_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_share_summary))
                        }
                    }
                }
            }

            // Annual KPI Summary Card
            item {
                val hide = state.hideBalances
                ExecutiveCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "ÉPARGNE NETTE ${report.year}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = XofFormatter.formatOrMask(report.netSavingsXof, hide, showSign = true),
                                    style = MonoAmountLarge,
                                    color = if (report.netSavingsXof >= 0L) EmeraldPrimary else CoralError
                                )
                            }
                            Surface(
                                color = if (report.savingsRatePercent >= 0f) {
                                    EmeraldPrimary.copy(alpha = 0.14f)
                                } else {
                                    CoralError.copy(alpha = 0.14f)
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "Taux : ${String.format(java.util.Locale.FRANCE, "%.1f", report.savingsRatePercent)}%",
                                    style = MonoAmountSmall,
                                    color = if (report.savingsRatePercent >= 0f) EmeraldPrimary else CoralError,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AnnualKpiBox(
                                label = "Revenus annuels",
                                value = XofFormatter.formatOrMask(report.totalIncomeXof, hide),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            AnnualKpiBox(
                                label = "Dépenses annuelles",
                                value = XofFormatter.formatOrMask(report.totalExpenseXof, hide),
                                color = DarkOrangePrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AnnualKpiBox(
                                label = "Meilleur mois",
                                value = report.bestMonth?.let {
                                    "${KoraDate.MONTH_SHORT_FR[it.month - 1]} (${XofFormatter.formatCompactOrMask(it.netXof, hide)})"
                                } ?: "—",
                                color = EmeraldPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            AnnualKpiBox(
                                label = "Mois + coûteux",
                                value = report.highestExpenseMonth?.let {
                                    "${KoraDate.MONTH_SHORT_FR[it.month - 1]} (${XofFormatter.formatCompactOrMask(it.expenseXof, hide)})"
                                } ?: "—",
                                color = ChampagneAmber,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 12-Month Comparative Bar Chart
            item {
                ExecutiveCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Évolution sur 12 Mois",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Touchez un mois pour inspecter",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                LegendDot("Rev.", MaterialTheme.colorScheme.onSurface)
                                LegendDot("Dép.", DarkOrangePrimary)
                                LegendDot("Net", EmeraldPrimary)
                            }
                        }

                        AnnualComparisonBarChart(
                            monthlyStats = report.monthlyStats,
                            selectedMonth = selectedMonth,
                            onSelectMonth = { selectedMonth = it }
                        )

                        selectedMonthStats?.let { ms ->
                            val hide = state.hideBalances
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${KoraDate.MONTH_FULL_FR[ms.month - 1]} ${report.year}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Net : ${XofFormatter.formatOrMask(ms.netXof, hide, showSign = true)}",
                                            style = MonoAmountSmall,
                                            color = if (ms.netXof >= 0L) EmeraldPrimary else CoralError
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = if (hide) "•••••• FCFA" else "+${XofFormatter.format(ms.incomeXof)}",
                                            style = MonoAmountSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (hide) "•••••• FCFA" else "-${XofFormatter.format(ms.expenseXof)}",
                                            style = MonoAmountSmall,
                                            color = DarkOrangePrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Annual Breakdown by Category
            item {
                ExecutiveCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Dépenses Annuelles par Catégorie",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (report.expenseByCategory.isEmpty()) {
                            EmptyStateCard(
                                icon = Icons.Rounded.Assessment,
                                title = "Aucune dépense enregistrée en ${report.year}",
                                subtitle = "Vos ventilations annuelles par catégorie apparaîtront ici automatiquement."
                            )
                        } else {
                            val totalExp = report.totalExpenseXof.coerceAtLeast(1L)
                            report.expenseByCategory.forEach { (category, amount) ->
                                val ratio = (amount.toFloat() / totalExp.toFloat()).coerceIn(0f, 1f)
                                val color = parseHexColor(category?.colorHex ?: "#D94E0F")
                                BreakdownBarRow(
                                    label = category?.name ?: "Sans catégorie",
                                    amountXof = amount,
                                    ratio = ratio,
                                    barColor = color,
                                    hideBalances = state.hideBalances
                                )
                            }
                        }
                    }
                }
            }

            // Annual Breakdown by Tag
            if (report.expenseByTag.isNotEmpty()) {
                item {
                    ExecutiveCard {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Dépenses Annuelles par Tag",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val maxTag = report.expenseByTag.maxOf { it.second }.coerceAtLeast(1L)
                            report.expenseByTag.forEach { (tag, amount) ->
                                BreakdownBarRow(
                                    label = "#${tag.name}",
                                    amountXof = amount,
                                    ratio = (amount.toFloat() / maxTag.toFloat()).coerceIn(0f, 1f),
                                    barColor = parseHexColor(tag.colorHex),
                                    hideBalances = state.hideBalances
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnualKpiBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MonoAmountMedium,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BreakdownBarRow(
    label: String,
    amountXof: Long,
    ratio: Float,
    barColor: Color,
    hideBalances: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = XofFormatter.formatOrMask(amountXof, hideBalances),
                style = MonoAmountSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio.coerceAtLeast(0.03f))
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
    }
}
