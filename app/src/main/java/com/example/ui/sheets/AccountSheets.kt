package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BudgetAccount
import com.example.data.model.BudgetCategory
import com.example.data.model.BudgetTag
import com.example.data.model.BudgetTransaction
import com.example.ui.components.TransactionRowItem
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
import com.example.util.IconCatalog
import com.example.util.XofFormatter
import com.example.viewmodel.AccountWithBalance
import java.util.Locale

/**
 * Modern Bottom Sheet for selecting active accounts on the Dashboard,
 * excluding vaults with 1 tap, launching a quick transfer, or creating a new account.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardAccountsSheet(
    accountsWithBalance: List<AccountWithBalance>,
    activeAccountIds: Set<String>,
    allAccountsActive: Boolean,
    displayedBalanceXof: Long,
    hideBalances: Boolean,
    onToggleAccount: (String, Set<String>) -> Unit,
    onSelectAll: () -> Unit,
    onSelectDailyOnly: () -> Unit,
    onQuickTransfer: () -> Unit,
    onCreateAccount: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val allIds = remember(accountsWithBalance) { accountsWithBalance.map { it.account.id }.toSet() }
    val hasVaults = remember(accountsWithBalance) { accountsWithBalance.any { it.account.isVault } }
    val hasNonVaults = remember(accountsWithBalance) { accountsWithBalance.any { !it.account.isVault } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PORTEFEUILLE KOROSILI",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = DarkOrangePrimary
                    )
                    Text(
                        text = "Comptes affichés",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dashboard_accounts_sheet_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Fermer"
                    )
                }
            }

            // Live Filtered Total Strip (Flat Pitch Black)
            Surface(
                color = PitchBlack,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SOLDE SÉLECTIONNÉ (${activeAccountIds.size}/${accountsWithBalance.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = OnDarkMuted
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = XofFormatter.formatOrMask(displayedBalanceXof, hideBalances),
                            style = MonoAmountLarge,
                            color = PureWhiteSurface
                        )
                    }
                    Surface(
                        color = DarkOrangePrimary,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "XOF",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhiteSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Quick Scope Shortcuts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = if (allAccountsActive) DarkOrangePrimary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onSelectAll)
                        .testTag("account_toggle_all")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp)
                    ) {
                        Text(
                            text = "Tout activer",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (allAccountsActive) PureWhiteSurface else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (hasVaults && hasNonVaults) {
                    val onlyDailyActive = accountsWithBalance
                        .filter { !it.account.isVault }
                        .map { it.account.id }
                        .toSet() == activeAccountIds
                    Surface(
                        color = if (onlyDailyActive) DarkOrangePrimary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onSelectDailyOnly)
                            .testTag("account_toggle_daily_only")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp)
                        ) {
                            Text(
                                text = "Hors coffres",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (onlyDailyActive) PureWhiteSurface else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Account Toggle Cards
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                accountsWithBalance.forEach { accItem ->
                    val acc = accItem.account
                    val isActive = acc.id in activeAccountIds
                    val accent = parseHexColor(acc.colorHex)

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isActive) DarkOrangePrimary.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggleAccount(acc.id, allIds) }
                            .testTag("account_toggle_${acc.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = if (acc.isVault) PitchBlack else accent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (acc.isVault) Icons.Rounded.Lock else IconCatalog.iconFor(acc.iconKey),
                                        contentDescription = null,
                                        tint = if (acc.isVault) DarkOrangePrimary else accent,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = acc.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (acc.isVault) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(5.dp)
                                        ) {
                                            Text(
                                                text = "COFFRE",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = DarkOrangePrimary,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${acc.accountType.labelFr} • ${XofFormatter.formatOrMask(accItem.currentBalanceXof, hideBalances)}",
                                    style = MonoAmountSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = isActive,
                                onCheckedChange = { onToggleAccount(acc.id, allIds) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = PureWhiteSurface,
                                    checkedTrackColor = DarkOrangePrimary
                                )
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Bottom Quick Actions: Transfer & New Account
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onQuickTransfer()
                    },
                    enabled = accountsWithBalance.size >= 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("accounts_sheet_transfer_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Transférer", maxLines = 1)
                }

                Button(
                    onClick = {
                        onDismiss()
                        onCreateAccount()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkOrangePrimary,
                        contentColor = PureWhiteSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("accounts_sheet_new_account_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Nouveau", maxLines = 1)
                }
            }
        }
    }
}

/**
 * Dedicated Account Detail Bottom Sheet showing live balance, monthly flows,
 * optional Vault goal progress, Quick Transfer, Balance Adjustment, Edit/Delete, and recent history.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailSheet(
    item: AccountWithBalance,
    allTransactions: List<BudgetTransaction>,
    accountsById: Map<String, BudgetAccount>,
    categoriesById: Map<String, BudgetCategory>,
    tagsById: Map<String, BudgetTag>,
    hideBalances: Boolean,
    canTransfer: Boolean,
    onDismiss: () -> Unit,
    onTransferFromAccount: (String) -> Unit,
    onAdjustBalance: (targetBalanceXof: Long) -> Unit,
    onEditAccount: (BudgetAccount) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onClickTransaction: (BudgetTransaction) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val acc = item.account
    var showAdjustDialog by remember { mutableStateOf(false) }

    val accountTransactions = remember(allTransactions, acc.id) {
        allTransactions
            .filter { it.accountId == acc.id || it.toAccountId == acc.id }
            .sortedByDescending { it.dateEpochDay }
            .take(12)
    }

    if (showAdjustDialog) {
        AdjustBalanceDialog(
            accountName = acc.name,
            currentBalanceXof = item.currentBalanceXof,
            onDismiss = { showAdjustDialog = false },
            onConfirm = { targetBalance ->
                showAdjustDialog = false
                onAdjustBalance(targetBalance)
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = PitchBlack,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (acc.isVault) Icons.Rounded.Lock else IconCatalog.iconFor(acc.iconKey),
                                contentDescription = null,
                                tint = DarkOrangePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = acc.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(acc.accountType.labelFr)
                                if (acc.isVault) append(" • Coffre protégé")
                                if (item.wealthSharePercent > 0f) {
                                    append(" • ${String.format(Locale.FRANCE, "%.0f", item.wealthSharePercent)} % du patrimoine")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fermer")
                }
            }

            // Pitch Black Summary Card
            Surface(
                color = PitchBlack,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "SOLDE ACTUEL",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnDarkMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = XofFormatter.formatOrMask(item.currentBalanceXof, hideBalances),
                        style = MonoAmountHero,
                        color = if (item.currentBalanceXof >= 0L) PureWhiteSurface else CoralError
                    )

                    val goal = acc.savingsGoalXof
                    if (acc.isVault && goal != null && goal > 0L) {
                        val ratio = (item.currentBalanceXof.coerceAtLeast(0L).toFloat() / goal.toFloat()).coerceIn(0f, 1f)
                        val pct = (ratio * 100f).toInt()
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Objectif coffre : ${XofFormatter.formatOrMask(goal, hideBalances)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnDarkMuted
                            )
                            Text(
                                text = "$pct %",
                                style = MonoAmountSmall,
                                fontWeight = FontWeight.Bold,
                                color = DarkOrangePrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(CharcoalSurface)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(ratio)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(DarkOrangePrimary)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = CharcoalBorder)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SouthWest,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text("Entrées du mois", style = MaterialTheme.typography.labelSmall, color = OnDarkMuted)
                            }
                            Text(
                                text = "+${XofFormatter.formatOrMask(item.monthlyInflowXof, hideBalances)}",
                                style = MonoAmountMedium,
                                color = PureWhiteSurface
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NorthEast,
                                    contentDescription = null,
                                    tint = CoralError,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text("Sorties du mois", style = MaterialTheme.typography.labelSmall, color = OnDarkMuted)
                            }
                            Text(
                                text = "-${XofFormatter.formatOrMask(item.monthlyOutflowXof, hideBalances)}",
                                style = MonoAmountMedium,
                                color = PureWhiteSurface
                            )
                        }
                    }
                }
            }

            // Action Buttons: Transfer + Adjust Balance + Edit + Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onDismiss()
                        onTransferFromAccount(acc.id)
                    },
                    enabled = canTransfer,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkOrangePrimary,
                        contentColor = PureWhiteSurface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("account_detail_transfer_button")
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Transférer", maxLines = 1)
                }

                OutlinedButton(
                    onClick = { showAdjustDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("account_detail_adjust_button")
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ajuster", maxLines = 1)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onEditAccount(acc)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("account_detail_edit_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Modifier")
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onDeleteAccount(acc.id)
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CoralError.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralError),
                    modifier = Modifier
                        .height(46.dp)
                        .testTag("account_detail_delete_button")
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete), modifier = Modifier.size(18.dp))
                }
            }

            // Recent Operations Scoped to this Account
            Text(
                text = "DERNIÈRES OPÉRATIONS (${accountTransactions.size})",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (accountTransactions.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Aucune opération enregistrée sur ce compte pour le moment.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    accountTransactions.forEach { tx ->
                        TransactionRowItem(
                            transaction = tx,
                            category = tx.categoryId?.let { categoriesById[it] },
                            account = accountsById[tx.accountId],
                            toAccount = tx.toAccountId?.let { accountsById[it] },
                            tags = tx.tagIds.mapNotNull { tagsById[it] },
                            hideBalances = hideBalances,
                            onClick = {
                                onDismiss()
                                onClickTransaction(tx)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AdjustBalanceDialog(
    accountName: String,
    currentBalanceXof: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var inputText by remember { mutableStateOf(currentBalanceXof.toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    val parsedTarget = inputText.toLongOrNull()
    val delta = if (parsedTarget != null) parsedTarget - currentBalanceXof else null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajuster le solde • $accountName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Solde actuel calculé : ${XofFormatter.format(currentBalanceXof)}",
                    style = MonoAmountSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { raw ->
                        inputText = raw.filterIndexed { idx, ch ->
                            ch.isDigit() || (idx == 0 && ch == '-')
                        }.take(13)
                        error = null
                    },
                    label = { Text("Solde réel constaté (XOF)") },
                    suffix = { Text("FCFA") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("adjust_balance_input")
                )
                if (delta != null && delta != 0L) {
                    Text(
                        text = "Écart appliqué : ${XofFormatter.format(delta, showSign = true)}",
                        style = MonoAmountSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (delta > 0L) EmeraldPrimary else CoralError
                    )
                }
                Text(
                    text = "Recale votre solde réel sans fausser vos revenus ni vos dépenses du mois.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (error != null) {
                    Text(error ?: "", color = CoralError, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val target = inputText.toLongOrNull()
                    if (target == null) {
                        error = "Veuillez saisir un montant valide."
                        return@TextButton
                    }
                    onConfirm(target)
                },
                modifier = Modifier.testTag("confirm_adjust_balance_button")
            ) {
                Text("Recaler")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
