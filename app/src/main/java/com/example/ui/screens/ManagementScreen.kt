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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccountType
import com.example.data.model.BudgetAccount
import com.example.data.model.BudgetCategory
import com.example.data.model.BudgetTag
import com.example.data.model.BudgetTransaction
import com.example.data.model.CategoryType
import com.example.data.model.RecurrenceFrequency
import com.example.data.model.RecurringRule
import com.example.data.model.TransactionType
import com.example.ui.components.AccountWalletCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.KorosiliSegmentedBar
import com.example.ui.components.SegmentedOption
import com.example.ui.sheets.AccountDetailSheet
import com.example.ui.sheets.AccountEditorDialog
import com.example.ui.sheets.CategoryEditorDialog
import com.example.ui.sheets.RecurringRuleEditorDialog
import com.example.ui.sheets.TagEditorDialog
import com.example.ui.theme.ChampagneAmber
import com.example.ui.theme.CoralError
import com.example.ui.theme.DarkOrangePrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoAmountMedium
import com.example.ui.theme.MonoAmountSmall
import com.example.ui.theme.parseHexColor
import com.example.util.IconCatalog
import com.example.util.KoraDate
import com.example.util.XofFormatter
import com.example.viewmodel.BudgetUiState

private enum class ManagementSection(val labelFr: String) {
    ACCOUNTS("Comptes"),
    CATEGORIES("Catégories"),
    TAGS("Tags"),
    RECURRING("Récurrents")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagementScreen(
    state: BudgetUiState.Ready,
    onBack: () -> Unit,
    onSaveCategory: (String?, String, CategoryType, String, String, Long?, () -> Unit) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSaveTag: (String?, String, String, (String) -> Unit) -> Unit,
    onDeleteTag: (String) -> Unit,
    onSaveAccount: (String?, String, AccountType, Long, String, String, Boolean, Long?, () -> Unit) -> Unit,
    onAdjustAccountBalance: (BudgetAccount, Long, Long, () -> Unit) -> Unit,
    onTransferFromAccount: (String?) -> Unit,
    onEditTransaction: (BudgetTransaction) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onSaveRecurringRule: (String?, String, TransactionType, Long, String, String, RecurrenceFrequency, Long, Boolean, () -> Unit) -> Unit,
    onToggleRecurringRule: (String, Boolean) -> Unit,
    onExecuteRecurringRule: (RecurringRule) -> Unit,
    onDeleteRecurringRule: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    var activeSection by remember { mutableStateOf(ManagementSection.ACCOUNTS) }
    var editingCategory by remember { mutableStateOf<BudgetCategory?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }

    var editingTag by remember { mutableStateOf<BudgetTag?>(null) }
    var showTagDialog by remember { mutableStateOf(false) }

    var editingAccount by remember { mutableStateOf<BudgetAccount?>(null) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var inspectedAccountId by remember { mutableStateOf<String?>(null) }

    var editingRule by remember { mutableStateOf<RecurringRule?>(null) }
    var showRuleDialog by remember { mutableStateOf(false) }

    val accountsWithBalance = state.dashboard.accountsWithBalance
    val inspectedAccountItem = remember(accountsWithBalance, inspectedAccountId) {
        inspectedAccountId?.let { id -> accountsWithBalance.firstOrNull { it.account.id == id } }
    }
    val todayEpoch = remember { KoraDate.today().toEpochDay() }

    if (showCategoryDialog) {
        CategoryEditorDialog(
            existing = editingCategory,
            onDismiss = { showCategoryDialog = false },
            onSave = { id, name, type, iconKey, colorHex, limit ->
                onSaveCategory(id, name, type, iconKey, colorHex, limit) {
                    showCategoryDialog = false
                }
            }
        )
    }

    if (showTagDialog) {
        TagEditorDialog(
            existing = editingTag,
            onDismiss = { showTagDialog = false },
            onSave = { id, name, colorHex ->
                onSaveTag(id, name, colorHex) {
                    showTagDialog = false
                }
            }
        )
    }

    if (showAccountDialog) {
        AccountEditorDialog(
            existing = editingAccount,
            onDismiss = { showAccountDialog = false },
            onSave = { id, name, type, initialBal, colorHex, iconKey, isVault, savingsGoal ->
                onSaveAccount(id, name, type, initialBal, colorHex, iconKey, isVault, savingsGoal) {
                    showAccountDialog = false
                }
            }
        )
    }

    if (inspectedAccountItem != null) {
        AccountDetailSheet(
            item = inspectedAccountItem,
            allTransactions = state.transactions,
            accountsById = state.accountsById,
            categoriesById = state.categoriesById,
            tagsById = state.tagsById,
            hideBalances = state.hideBalances,
            canTransfer = accountsWithBalance.size >= 2,
            onDismiss = { inspectedAccountId = null },
            onTransferFromAccount = { accId -> onTransferFromAccount(accId) },
            onAdjustBalance = { targetBal ->
                onAdjustAccountBalance(
                    inspectedAccountItem.account,
                    inspectedAccountItem.currentBalanceXof,
                    targetBal
                ) {}
            },
            onEditAccount = { acc ->
                editingAccount = acc
                showAccountDialog = true
            },
            onDeleteAccount = { accId ->
                inspectedAccountId = null
                onDeleteAccount(accId)
            },
            onClickTransaction = onEditTransaction
        )
    }

    if (showRuleDialog) {
        RecurringRuleEditorDialog(
            existing = editingRule,
            accounts = state.accounts,
            categories = state.categories,
            onDismiss = { showRuleDialog = false },
            onSave = { id, title, type, amt, accId, catId, freq, nextDue, active ->
                onSaveRecurringRule(id, title, type, amt, accId, catId, freq, nextDue, active) {
                    showRuleDialog = false
                }
            }
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "CONFIGURATION BUDGÉTAIRE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Hub Gestion",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            item {
                KorosiliSegmentedBar(
                    options = remember {
                        ManagementSection.entries.map { section ->
                            SegmentedOption(
                                value = section,
                                label = section.labelFr,
                                testTag = "mgmt_tab_${section.name.lowercase()}"
                            )
                        }
                    },
                    selected = activeSection,
                    onSelect = { activeSection = it },
                    scrollable = true,
                    modifier = Modifier.testTag("management_section_tabs")
                )
            }

            // Contextual Create / Quick Transfer Bar
            item {
                val (ctaLabel, onCta) = when (activeSection) {
                    ManagementSection.ACCOUNTS -> "Nouveau compte" to {
                        editingAccount = null
                        showAccountDialog = true
                    }
                    ManagementSection.CATEGORIES -> "Créer une catégorie" to {
                        editingCategory = null
                        showCategoryDialog = true
                    }
                    ManagementSection.TAGS -> "Créer un tag" to {
                        editingTag = null
                        showTagDialog = true
                    }
                    ManagementSection.RECURRING -> "Créer une opération récurrente" to {
                        editingRule = null
                        showRuleDialog = true
                    }
                }

                if (activeSection == ManagementSection.ACCOUNTS && accountsWithBalance.size >= 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onCta,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("mgmt_create_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(ctaLabel, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onTransferFromAccount(null) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("mgmt_quick_transfer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = DarkOrangePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Transférer", maxLines = 1)
                        }
                    }
                } else {
                    Button(
                        onClick = onCta,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("mgmt_create_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(ctaLabel)
                    }
                }
            }

            when (activeSection) {
                ManagementSection.CATEGORIES -> {
                    if (state.categories.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Category,
                                title = "Aucune catégorie",
                                subtitle = "Créez vos catégories de dépenses et revenus avec plafonds mensuels XOF."
                            )
                        }
                    } else {
                        items(state.categories, key = { it.id }) { cat ->
                            val color = parseHexColor(cat.colorHex)
                            ExecutiveCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = color.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = IconCatalog.iconFor(cat.iconKey),
                                                contentDescription = cat.name,
                                                tint = color,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cat.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val limitLabel = cat.monthlyLimitXof?.let {
                                            " • Plafond ${XofFormatter.formatOrMask(it, state.hideBalances)}"
                                        } ?: ""
                                        Text(
                                            text = cat.categoryType.labelFr + limitLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = {
                                        editingCategory = cat
                                        showCategoryDialog = true
                                    }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = stringResource(R.string.cd_edit),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDeleteCategory(cat.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = stringResource(R.string.cd_delete),
                                            tint = CoralError,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ManagementSection.TAGS -> {
                    if (state.tags.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Tag,
                                title = "Aucun tag personnalisé",
                                subtitle = "Créez des tags (ex: #Pro, #Urgent, #Vacances) pour croiser vos analyses."
                            )
                        }
                    } else {
                        items(state.tags, key = { it.id }) { tag ->
                            val color = parseHexColor(tag.colorHex)
                            ExecutiveCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "#${tag.name}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = {
                                        editingTag = tag
                                        showTagDialog = true
                                    }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = stringResource(R.string.cd_edit),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDeleteTag(tag.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = stringResource(R.string.cd_delete),
                                            tint = CoralError,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ManagementSection.ACCOUNTS -> {
                    if (accountsWithBalance.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.AccountBalanceWallet,
                                title = "Aucun compte configuré",
                                subtitle = "Ajoutez vos comptes Espèces, Banque, Épargne ou Mobile Money."
                            )
                        }
                    } else {
                        // Patrimoine Breakdown Strip (Courant vs Coffres protégés)
                        val dailyTotal = accountsWithBalance.filter { !it.account.isVault }.sumOf { it.currentBalanceXof }
                        val vaultTotal = accountsWithBalance.filter { it.account.isVault }.sumOf { it.currentBalanceXof }
                        item {
                            ExecutiveCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "COMPTES COURANTS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = XofFormatter.formatOrMask(dailyTotal, state.hideBalances),
                                            style = MonoAmountMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "COFFRES ÉPARGNE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DarkOrangePrimary
                                        )
                                        Text(
                                            text = XofFormatter.formatOrMask(vaultTotal, state.hideBalances),
                                            style = MonoAmountMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = DarkOrangePrimary
                                        )
                                    }
                                }
                            }
                        }

                        items(accountsWithBalance, key = { it.account.id }) { item ->
                            AccountWalletCard(
                                item = item,
                                hideBalances = state.hideBalances,
                                onClick = { inspectedAccountId = item.account.id },
                                onQuickTransfer = { onTransferFromAccount(item.account.id) }
                            )
                        }
                    }
                }

                ManagementSection.RECURRING -> {
                    if (state.recurringRules.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.EventRepeat,
                                title = "Aucune opération récurrente",
                                subtitle = "Planifiez votre loyer, salaire ou abonnements mensuels pour ne plus rien oublier."
                            )
                        }
                    } else {
                        items(state.recurringRules, key = { it.id }) { rule ->
                            val isDue = rule.active && rule.nextDueEpochDay <= todayEpoch
                            val catName = state.categoriesById[rule.categoryId]?.name ?: "Catégorie"
                            ExecutiveCard(
                                borderColor = if (isDue) ChampagneAmber.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = rule.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${rule.recurrenceFrequency.labelFr} • $catName",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = XofFormatter.formatOrMask(rule.amountXof, state.hideBalances) +
                                                    " • Prochaine : ${KoraDate.fromEpochDay(rule.nextDueEpochDay).formatShortFr()}",
                                                style = MonoAmountSmall,
                                                color = if (rule.transactionType == TransactionType.INCOME) EmeraldPrimary else CoralError
                                            )
                                        }
                                        Switch(
                                            checked = rule.active,
                                            onCheckedChange = { onToggleRecurringRule(rule.id, it) }
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (rule.active) {
                                            Button(
                                                onClick = { onExecuteRecurringRule(rule) },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (isDue) ChampagneAmber else MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = if (isDue) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(if (isDue) "Comptabiliser" else "Exécuter maintenant")
                                            }
                                        } else {
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                            ) {
                                                Text(
                                                    text = "En pause",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                        }

                                        Row {
                                            IconButton(onClick = {
                                                editingRule = rule
                                                showRuleDialog = true
                                            }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = stringResource(R.string.cd_edit),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            IconButton(onClick = { onDeleteRecurringRule(rule.id) }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Delete,
                                                    contentDescription = stringResource(R.string.cd_delete),
                                                    tint = CoralError,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
