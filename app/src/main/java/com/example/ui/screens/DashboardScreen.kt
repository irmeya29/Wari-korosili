package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BudgetTransaction
import com.example.data.model.RecurringRule
import com.example.data.model.TransactionType
import com.example.ui.components.BudgetProgressBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.InteractiveCategoryDonutChart
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.ChampagneAmber
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CoralError
import com.example.ui.theme.DarkOrangePrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoAmountHero
import com.example.ui.theme.MonoAmountLarge
import com.example.ui.theme.MonoAmountMedium
import com.example.ui.theme.MonoAmountSmall
import com.example.ui.theme.OnDarkMuted
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.parseHexColor
import com.example.util.KoraDate
import com.example.util.XofFormatter
import com.example.viewmodel.AccountWithBalance
import com.example.viewmodel.BudgetUiState
import com.example.viewmodel.CategoryBudgetProgress
import com.example.viewmodel.DashboardPeriodMode

@Composable
fun DashboardScreen(
    state: BudgetUiState.Ready,
    onSetPeriodMode: (DashboardPeriodMode) -> Unit,
    onShiftPeriod: (Int) -> Unit,
    onToggleAccount: (String, Set<String>) -> Unit,
    onSelectAllAccounts: () -> Unit,
    onToggleHideBalances: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddTransaction: () -> Unit,
    onEditTransaction: (BudgetTransaction) -> Unit,
    onExecuteRecurring: (RecurringRule) -> Unit,
    onOpenTransactionsForCategory: (String?) -> Unit
) {
    val dash = state.dashboard
    val hide = state.hideBalances
    val allActiveIds = remember(dash.accountsWithBalance) {
        dash.accountsWithBalance.map { it.account.id }.toSet()
    }
    var selectedSliceIdx by remember(dash.periodMode, dash.periodDate, dash.activeAccountIds, dash.expenseSlices.size) {
        mutableStateOf<Int?>(null)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Sleek Top Header: Korosili Piggy Logo + Eye Toggle + Pro Settings Gear
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_korosili_piggy_fg_1797851059823),
                            contentDescription = "Logo Korosili",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Korosili",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = dash.activeScopeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleHideBalances,
                            modifier = Modifier.testTag("toggle_hide_balances_button")
                        ) {
                            Icon(
                                imageVector = if (hide) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_balances),
                                tint = if (hide) DarkOrangePrimary else MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("open_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Paramètres",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // 2. Interactive Account Switch / Toggle Pills (Shows ONLY active toggled accounts!)
            if (dash.accountsWithBalance.isNotEmpty()) {
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dashboard_account_toggles")
                    ) {
                        item(key = "toggle_all_accounts") {
                            AccountTogglePill(
                                name = "Tous",
                                balanceText = null,
                                isActive = dash.allAccountsActive,
                                activeColor = PitchBlack,
                                onClick = onSelectAllAccounts,
                                testTag = "account_toggle_all"
                            )
                        }
                        items(dash.accountsWithBalance, key = { it.account.id }) { item ->
                            val isActive = item.account.id in dash.activeAccountIds
                            AccountTogglePill(
                                name = item.account.name,
                                balanceText = XofFormatter.formatCompactOrMask(
                                    amount = item.currentBalanceXof,
                                    hideBalances = hide,
                                    suffix = " F"
                                ),
                                isActive = isActive,
                                activeColor = DarkOrangePrimary,
                                onClick = { onToggleAccount(item.account.id, allActiveIds) },
                                testTag = "account_toggle_${item.account.id}"
                            )
                        }
                    }
                }
            }

            // 3. Signature Pitch-Black Hero Card (STRICTLY FLAT SOLID — ZERO GRADIENTS)
            item {
                Surface(
                    color = PitchBlack,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        // Top Row: Month | Year Switch + Period Arrows
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Flat Month / Year Switcher
                            Surface(
                                color = CharcoalSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CharcoalBorder)
                            ) {
                                Row(modifier = Modifier.padding(3.dp)) {
                                    DashboardPeriodMode.entries.forEach { mode ->
                                        val selected = dash.periodMode == mode
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (selected) DarkOrangePrimary else Color.Transparent)
                                                .clickable { onSetPeriodMode(mode) }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                                .testTag("dashboard_mode_${mode.name.lowercase()}")
                                        ) {
                                            Text(
                                                text = mode.labelFr,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) PureWhiteSurface else OnDarkMuted
                                            )
                                        }
                                    }
                                }
                            }

                            // Period Navigator (< Déc 2026 > or < 2026 >)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onShiftPeriod(-1) },
                                    modifier = Modifier.testTag("dashboard_prev_period")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = stringResource(R.string.cd_previous_period),
                                        tint = PureWhiteSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = dash.periodShortLabel,
                                    style = MonoAmountSmall,
                                    color = PureWhiteSurface
                                )
                                IconButton(
                                    onClick = { onShiftPeriod(1) },
                                    modifier = Modifier.testTag("dashboard_next_period")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = stringResource(R.string.cd_next_period),
                                        tint = PureWhiteSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SOLDE • ${dash.activeScopeLabel.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnDarkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = DarkOrangePrimary,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "XOF",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhiteSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = XofFormatter.formatOrMask(dash.displayedBalanceXof, hide),
                            style = MonoAmountHero,
                            color = PureWhiteSurface,
                            modifier = Modifier.testTag("dashboard_displayed_balance")
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = CharcoalBorder, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(14.dp))

                        // Bottom 3-Column Cash Flow Strip (Income / Expense / Savings Rate)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            HeroMetricCol(
                                label = "Revenus",
                                value = XofFormatter.formatCompactOrMask(dash.periodIncomeXof, hide, " F"),
                                valueColor = PureWhiteSurface,
                                modifier = Modifier.weight(1f)
                            )
                            HeroMetricCol(
                                label = "Dépenses",
                                value = XofFormatter.formatCompactOrMask(dash.periodExpenseXof, hide, " F"),
                                valueColor = DarkOrangePrimary,
                                modifier = Modifier.weight(1f)
                            )
                            HeroMetricCol(
                                label = "Épargne",
                                value = "${String.format(java.util.Locale.FRANCE, "%.0f", dash.savingsRatePercent)} %",
                                valueColor = if (dash.savingsRatePercent >= 0f) Color(0xFF34D399) else CoralError,
                                alignEnd = true,
                                modifier = Modifier.weight(0.8f)
                            )
                        }
                    }
                }
            }

            // 4. Compact 2-Metric Financial Pulse Row (Clean & Light!)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactKpiCard(
                        label = if (dash.periodMode == DashboardPeriodMode.YEAR) "Flux net annuel" else "Flux net mensuel",
                        value = XofFormatter.formatCompactOrMask(dash.periodNetFlowXof, hide, " F"),
                        accentColor = if (dash.periodNetFlowXof >= 0L) EmeraldPrimary else CoralError,
                        modifier = Modifier.weight(1f)
                    )
                    CompactKpiCard(
                        label = dash.averageExpenseLabel,
                        value = XofFormatter.formatCompactOrMask(dash.averageExpenseXof, hide, " F"),
                        accentColor = PitchBlack,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Conditional Due Recurring Banner (only shown when action is needed)
            if (dash.dueRecurringRules.isNotEmpty()) {
                item {
                    ExecutiveCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        borderColor = DarkOrangePrimary
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.EventRepeat,
                                    contentDescription = null,
                                    tint = DarkOrangePrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${dash.dueRecurringRules.size} échéance(s) à valider",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            dash.dueRecurringRules.take(2).forEach { rule ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rule.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = PitchBlack
                                        )
                                        Text(
                                            text = "${KoraDate.fromEpochDay(rule.nextDueEpochDay).formatShortFr()} • ${XofFormatter.formatOrMask(rule.amountXof, hide)}",
                                            style = MonoAmountSmall,
                                            color = DarkOrangePrimary
                                        )
                                    }
                                    Button(
                                        onClick = { onExecuteRecurring(rule) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = PitchBlack,
                                            contentColor = PureWhiteSurface
                                        ),
                                        modifier = Modifier.testTag("execute_recurring_${rule.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Valider")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Interactive Expense Breakdown by Category (Clean Top 4)
            item {
                ExecutiveCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (dash.periodMode == DashboardPeriodMode.YEAR) {
                                        "Répartition Annuelle (${dash.periodShortLabel})"
                                    } else {
                                        "Répartition (${dash.periodShortLabel})"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Touchez un secteur pour filtrer",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            selectedSliceIdx?.let { idx ->
                                dash.expenseSlices.getOrNull(idx)?.category?.let { cat ->
                                    TextButton(onClick = { onOpenTransactionsForCategory(cat.id) }) {
                                        Text("Filtrer")
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (dash.expenseSlices.isEmpty()) {
                            EmptyStateCard(
                                icon = Icons.Rounded.AutoGraph,
                                title = "Aucune dépense sur cette période",
                                subtitle = "Ajoutez une opération ou activez d'autres comptes ci-dessus.",
                                actionLabel = "Nouvelle opération",
                                onAction = onAddTransaction
                            )
                        } else {
                            InteractiveCategoryDonutChart(
                                slices = dash.expenseSlices,
                                selectedIndex = selectedSliceIdx,
                                onSelectSlice = { selectedSliceIdx = it },
                                hideBalances = hide
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                dash.expenseSlices.take(4).forEachIndexed { idx, slice ->
                                    val sliceColor = parseHexColor(slice.category?.colorHex ?: "#0A0A0A")
                                    val isSelected = selectedSliceIdx == idx
                                    Surface(
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedSliceIdx = if (isSelected) null else idx
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(sliceColor)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = slice.category?.name ?: "Sans catégorie",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${String.format(java.util.Locale.FRANCE, "%.0f", slice.sharePercent)}%",
                                                style = MonoAmountSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text(
                                                text = XofFormatter.formatOrMask(slice.totalXof, hide),
                                                style = MonoAmountSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Conditional Budget Alerts (only rendered when user configured limits!)
            if (dash.budgetAlerts.isNotEmpty()) {
                item {
                    ExecutiveCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (dash.periodMode == DashboardPeriodMode.YEAR) {
                                    "Suivi des Plafonds (Annualisé)"
                                } else {
                                    "Suivi des Plafonds Mensuels"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            dash.budgetAlerts.take(3).forEach { progress ->
                                CompactBudgetAlertRow(progress = progress, hideBalances = hide)
                            }
                        }
                    }
                }
            }

            // 6. Lightweight Recent Operations (Top 3 only)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Dernières opérations",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = { onOpenTransactionsForCategory(null) }) {
                        Text("Tout voir")
                    }
                }
            }

            if (dash.recentTransactions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Add,
                        title = "Aucune opération sur cette sélection",
                        subtitle = "Appuyez sur + pour enregistrer une entrée, sortie ou transfert.",
                        actionLabel = "Nouvelle opération",
                        onAction = onAddTransaction
                    )
                }
            } else {
                items(dash.recentTransactions, key = { it.id }) { tx ->
                    TransactionRowItem(
                        transaction = tx,
                        category = tx.categoryId?.let { state.categoriesById[it] },
                        account = state.accountsById[tx.accountId],
                        toAccount = tx.toAccountId?.let { state.accountsById[it] },
                        tags = tx.tagIds.mapNotNull { state.tagsById[it] },
                        hideBalances = hide,
                        onClick = { onEditTransaction(tx) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountTogglePill(
    name: String,
    balanceText: String?,
    isActive: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = if (isActive) activeColor else PureWhiteSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) activeColor else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isActive) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = PureWhiteSurface,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge,
                color = if (isActive) PureWhiteSurface else PitchBlack
            )
            if (balanceText != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = balanceText,
                    style = MonoAmountSmall,
                    color = if (isActive) PureWhiteSurface.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HeroMetricCol(
    label: String,
    value: String,
    valueColor: Color,
    alignEnd: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = OnDarkMuted
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MonoAmountMedium,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompactKpiCard(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    ExecutiveCard(modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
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
                style = MonoAmountLarge,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactBudgetAlertRow(
    progress: CategoryBudgetProgress,
    hideBalances: Boolean
) {
    val statusColor = when {
        progress.isExceeded -> CoralError
        progress.isWarning -> ChampagneAmber
        else -> DarkOrangePrimary
    }
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (progress.isExceeded || progress.isWarning) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = progress.category.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${progress.percent}% • ${XofFormatter.formatCompactOrMask(progress.spentXof, hideBalances)} / ${XofFormatter.formatCompactOrMask(progress.limitXof, hideBalances)}",
                style = MonoAmountSmall,
                color = statusColor
            )
        }
        BudgetProgressBar(ratio = progress.ratio)
    }
}
