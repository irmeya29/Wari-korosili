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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.ui.theme.DarkOrangeTint
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MonoAmountHero
import com.example.ui.theme.MonoAmountLarge
import com.example.ui.theme.MonoAmountMedium
import com.example.ui.theme.MonoAmountSmall
import com.example.ui.theme.MutedInk
import com.example.ui.theme.OnDarkMuted
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.parseHexColor
import com.example.util.KoraDate
import com.example.util.XofFormatter
import com.example.viewmodel.BudgetUiState
import com.example.viewmodel.CategoryBudgetProgress
import com.example.viewmodel.DashboardPeriodMode

private enum class DashboardFlowTab(val labelFr: String) {
    EXPENSES("Dépenses"),
    INCOME("Revenus")
}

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

    var activeTab by remember { mutableStateOf(DashboardFlowTab.EXPENSES) }
    var accountDropdownExpanded by remember { mutableStateOf(false) }

    val activeSlices = if (activeTab == DashboardFlowTab.EXPENSES) dash.expenseSlices else dash.incomeSlices
    val activeRecentTxs = if (activeTab == DashboardFlowTab.EXPENSES) {
        dash.recentExpenseTransactions
    } else {
        dash.recentIncomeTransactions
    }

    var selectedSliceIdx by remember(
        activeTab,
        dash.periodMode,
        dash.periodDate,
        dash.activeAccountIds,
        activeSlices.size
    ) {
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
            // 1. Minimal Pro Header: Korosili Piggy Logo + Eye Toggle + Settings Gear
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
                                text = "Discipline financière • XOF",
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

            // 2. Signature Pitch-Black Hero Card with Integrated Accounts Dropdown + Mois/Année Switcher (ZERO GRADIENTS)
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

                        // Account Selector Dropdown Trigger (Click to toggle active accounts!)
                        if (dash.accountsWithBalance.isNotEmpty()) {
                            Box {
                                Surface(
                                    color = CharcoalSurface,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (accountDropdownExpanded || !dash.allAccountsActive) DarkOrangePrimary else CharcoalBorder
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { accountDropdownExpanded = true }
                                        .testTag("dashboard_accounts_dropdown_trigger")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .heightIn(min = 40.dp)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = DarkOrangePrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = dash.activeScopeLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = PureWhiteSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = if (accountDropdownExpanded) {
                                                Icons.Rounded.KeyboardArrowUp
                                            } else {
                                                Icons.Rounded.KeyboardArrowDown
                                            },
                                            contentDescription = "Choisir les comptes affichés",
                                            tint = OnDarkMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = accountDropdownExpanded,
                                    onDismissRequest = { accountDropdownExpanded = false },
                                    containerColor = PureWhiteSurface,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, HairlineBorder),
                                    modifier = Modifier
                                        .widthIn(min = 276.dp, max = 330.dp)
                                        .testTag("dashboard_accounts_dropdown_menu")
                                ) {
                                    // Dropdown header
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "COMPTES AFFICHÉS",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MutedInk
                                        )
                                        if (!dash.allAccountsActive) {
                                            TextButton(
                                                onClick = onSelectAllAccounts,
                                                modifier = Modifier.testTag("account_toggle_all")
                                            ) {
                                                Text(
                                                    text = "Tout activer",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = DarkOrangePrimary
                                                )
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = HairlineBorder)

                                    // Interactive account toggle rows (stay open for multi-select!)
                                    dash.accountsWithBalance.forEach { accItem ->
                                        val isActive = accItem.account.id in dash.activeAccountIds
                                        val accColor = parseHexColor(accItem.account.colorHex)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    onToggleAccount(accItem.account.id, allActiveIds)
                                                }
                                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                                .testTag("account_toggle_${accItem.account.id}"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(accColor)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = accItem.account.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = PitchBlack,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = XofFormatter.formatOrMask(accItem.currentBalanceXof, hide),
                                                    style = MonoAmountSmall,
                                                    color = MutedInk,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Switch(
                                                checked = isActive,
                                                onCheckedChange = {
                                                    onToggleAccount(accItem.account.id, allActiveIds)
                                                },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = PureWhiteSurface,
                                                    checkedTrackColor = DarkOrangePrimary,
                                                    uncheckedThumbColor = PureWhiteSurface,
                                                    uncheckedTrackColor = HairlineBorder
                                                )
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = HairlineBorder)

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 2.dp),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = { accountDropdownExpanded = false },
                                            modifier = Modifier.testTag("dashboard_accounts_dropdown_close")
                                        ) {
                                            Text(
                                                text = "Fermer",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = PitchBlack
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SOLDE DISPONIBLE",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnDarkMuted
                            )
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

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = XofFormatter.formatOrMask(dash.displayedBalanceXof, hide),
                            style = MonoAmountHero,
                            color = PureWhiteSurface,
                            modifier = Modifier.testTag("dashboard_displayed_balance")
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = CharcoalBorder, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(12.dp))

                        // Clean Discipline Footer Strip (Net Flow + Savings Rate)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (dash.periodMode == DashboardPeriodMode.YEAR) "Épargne annuelle" else "Épargne mensuelle",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnDarkMuted
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = XofFormatter.formatOrMask(dash.periodNetFlowXof, hide, showSign = true),
                                    style = MonoAmountMedium,
                                    color = if (dash.periodNetFlowXof >= 0L) PureWhiteSurface else CoralError
                                )
                            }

                            Surface(
                                color = CharcoalSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CharcoalBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Discipline ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OnDarkMuted
                                    )
                                    Text(
                                        text = "${String.format(java.util.Locale.FRANCE, "%.0f", dash.savingsRatePercent)} %",
                                        style = MonoAmountSmall,
                                        color = if (dash.savingsRatePercent >= 0f) Color(0xFF34D399) else CoralError
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Revenus & Dépenses Tabs (Clean Switchable Flow View)
            item {
                ExecutiveCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(5.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FlowTabItem(
                            title = DashboardFlowTab.EXPENSES.labelFr,
                            amountText = XofFormatter.formatCompactOrMask(dash.periodExpenseXof, hide, " F"),
                            isSelected = activeTab == DashboardFlowTab.EXPENSES,
                            selectedContainerColor = DarkOrangePrimary,
                            isExpense = true,
                            onClick = { activeTab = DashboardFlowTab.EXPENSES },
                            testTag = "dashboard_tab_expenses",
                            modifier = Modifier.weight(1f)
                        )
                        FlowTabItem(
                            title = DashboardFlowTab.INCOME.labelFr,
                            amountText = XofFormatter.formatCompactOrMask(dash.periodIncomeXof, hide, " F"),
                            isSelected = activeTab == DashboardFlowTab.INCOME,
                            selectedContainerColor = PitchBlack,
                            isExpense = false,
                            onClick = { activeTab = DashboardFlowTab.INCOME },
                            testTag = "dashboard_tab_income",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 4. Contextual 2-Metric Discipline Strip (Adapts to Dépenses vs Revenus Tab)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (activeTab == DashboardFlowTab.EXPENSES) {
                        CompactKpiCard(
                            label = dash.averageExpenseLabel,
                            value = XofFormatter.formatCompactOrMask(dash.averageExpenseXof, hide, " F"),
                            accentColor = PitchBlack,
                            modifier = Modifier.weight(1f)
                        )
                        CompactKpiCard(
                            label = "Part des revenus",
                            value = "${String.format(java.util.Locale.FRANCE, "%.0f", dash.expenseToIncomeRatioPercent)} %",
                            accentColor = if (dash.expenseToIncomeRatioPercent <= 80f) EmeraldPrimary else DarkOrangePrimary,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        CompactKpiCard(
                            label = if (dash.periodMode == DashboardPeriodMode.YEAR) "Total revenus" else "Revenus du mois",
                            value = XofFormatter.formatCompactOrMask(dash.periodIncomeXof, hide, " F"),
                            accentColor = EmeraldPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        CompactKpiCard(
                            label = "Taux d'épargne",
                            value = "${String.format(java.util.Locale.FRANCE, "%.0f", dash.savingsRatePercent)} %",
                            accentColor = if (dash.savingsRatePercent >= 0f) PitchBlack else CoralError,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Conditional Due Recurring Banner (only shown when action is needed)
            if (dash.dueRecurringRules.isNotEmpty()) {
                item {
                    ExecutiveCard(
                        containerColor = DarkOrangeTint,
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
                                    color = PitchBlack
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

            // 5. Interactive Category Breakdown Donut (Scoped to active Dépenses / Revenus Tab!)
            item {
                val isExpenses = activeTab == DashboardFlowTab.EXPENSES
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
                                    text = if (isExpenses) {
                                        "Dépenses par catégorie (${dash.periodShortLabel})"
                                    } else {
                                        "Sources de revenus (${dash.periodShortLabel})"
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
                                activeSlices.getOrNull(idx)?.category?.let { cat ->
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

                        if (activeSlices.isEmpty()) {
                            EmptyStateCard(
                                icon = Icons.Rounded.AutoGraph,
                                title = if (isExpenses) "Aucune dépense sur cette période" else "Aucun revenu sur cette période",
                                subtitle = "Ajoutez une opération ou ajustez les comptes dans le menu déroulant.",
                                actionLabel = "Nouvelle opération",
                                onAction = onAddTransaction
                            )
                        } else {
                            InteractiveCategoryDonutChart(
                                slices = activeSlices,
                                selectedIndex = selectedSliceIdx,
                                onSelectSlice = { selectedSliceIdx = it },
                                hideBalances = hide,
                                defaultCenterLabel = activeTab.labelFr
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                activeSlices.take(4).forEachIndexed { idx, slice ->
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

            // Conditional Budget Alerts (Only on Dépenses tab when limits are configured)
            if (activeTab == DashboardFlowTab.EXPENSES && dash.budgetAlerts.isNotEmpty()) {
                item {
                    ExecutiveCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (dash.periodMode == DashboardPeriodMode.YEAR) {
                                    "Plafonds de discipline (Annualisés)"
                                } else {
                                    "Plafonds de discipline mensuels"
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

            // 6. Lightweight Recent Operations for Active Tab (Top 3)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (activeTab == DashboardFlowTab.EXPENSES) {
                            "Dernières dépenses"
                        } else {
                            "Derniers revenus"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = { onOpenTransactionsForCategory(null) }) {
                        Text("Tout voir")
                    }
                }
            }

            if (activeRecentTxs.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Add,
                        title = if (activeTab == DashboardFlowTab.EXPENSES) {
                            "Aucune dépense sur cette sélection"
                        } else {
                            "Aucun revenu sur cette sélection"
                        },
                        subtitle = "Appuyez sur + pour enregistrer une opération.",
                        actionLabel = "Nouvelle opération",
                        onAction = onAddTransaction
                    )
                }
            } else {
                items(activeRecentTxs, key = { it.id }) { tx ->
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
private fun FlowTabItem(
    title: String,
    amountText: String,
    isSelected: Boolean,
    selectedContainerColor: Color,
    isExpense: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (isSelected) selectedContainerColor else Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isExpense) Icons.Rounded.NorthEast else Icons.Rounded.SouthWest,
                    contentDescription = null,
                    tint = if (isSelected) PureWhiteSurface else if (isExpense) DarkOrangePrimary else EmeraldPrimary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) PureWhiteSurface else PitchBlack
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = amountText,
                style = MonoAmountSmall,
                color = if (isSelected) PureWhiteSurface.copy(alpha = 0.92f) else MutedInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
