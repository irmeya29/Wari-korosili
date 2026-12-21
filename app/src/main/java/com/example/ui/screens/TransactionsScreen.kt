package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BudgetTransaction
import com.example.data.model.TransactionType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExecutiveCard
import com.example.ui.components.KorosiliSegmentedBar
import com.example.ui.components.SegmentedOption
import com.example.ui.components.TransactionRowItem
import com.example.ui.theme.CoralError
import com.example.ui.theme.DarkOrangePrimary
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MonoAmountMedium
import com.example.ui.theme.MonoAmountSmall
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.parseHexColor
import com.example.util.KoraDate
import com.example.util.XofFormatter
import com.example.viewmodel.BudgetUiState
import com.example.viewmodel.TimeGranularity
import com.example.viewmodel.TransactionSort

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionsScreen(
    state: BudgetUiState.Ready,
    onBack: () -> Unit,
    onSetGranularity: (TimeGranularity) -> Unit,
    onShiftPeriod: (Int) -> Unit,
    onSetAnchorDate: (KoraDate) -> Unit,
    onSetSearchQuery: (String) -> Unit,
    onSetTypeFilter: (TransactionType?) -> Unit,
    onSetCategoryFilter: (String?) -> Unit,
    onSetAccountFilter: (String?) -> Unit,
    onToggleTagFilter: (String) -> Unit,
    onSetSort: (TransactionSort) -> Unit,
    onResetFilters: () -> Unit,
    onAddTransaction: () -> Unit,
    onEditTransaction: (BudgetTransaction) -> Unit,
    onDeleteTransaction: (String) -> Unit,
    onDuplicateTransaction: (BudgetTransaction) -> Unit
) {
    BackHandler(onBack = onBack)

    val filter = state.filterState
    var showFiltersPanel by remember { mutableStateOf(filter.activeFilterCount > 0) }
    var showDatePicker by remember { mutableStateOf(false) }
    val todayEpoch = remember { KoraDate.today().toEpochDay() }
    val yesterdayEpoch = remember(todayEpoch) { todayEpoch - 1L }

    val periodLabel = when (filter.granularity) {
        TimeGranularity.DAY -> filter.anchorDate.formatShortFr()
        TimeGranularity.MONTH -> filter.anchorDate.formatMonthYearFr()
        TimeGranularity.YEAR -> "Année ${filter.anchorDate.year}"
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = KoraDate.toUtcMillis(filter.anchorDate)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onSetAnchorDate(KoraDate.fromUtcMillis(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Valider")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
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
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "JOURNAL & FILTRES",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Opérations",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    IconButton(
                        onClick = { showFiltersPanel = !showFiltersPanel },
                        modifier = Modifier.testTag("toggle_filters_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (filter.activeFilterCount > 0) {
                                    Badge { Text(filter.activeFilterCount.toString()) }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = stringResource(R.string.cd_filter),
                                tint = if (showFiltersPanel || filter.activeFilterCount > 0) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            // Uniform Flat Korosili Granularity Selector (Jour | Mois | Année)
            item {
                KorosiliSegmentedBar(
                    options = remember {
                        TimeGranularity.entries.map { gran ->
                            SegmentedOption(
                                value = gran,
                                label = gran.labelFr,
                                testTag = "granularity_${gran.name.lowercase()}"
                            )
                        }
                    },
                    selected = filter.granularity,
                    onSelect = onSetGranularity,
                    modifier = Modifier.testTag("granularity_selector")
                )
            }

            // Period Navigator Bar (< Date >)
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { onShiftPeriod(-1) },
                            modifier = Modifier.testTag("period_prev_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = stringResource(R.string.cd_previous_period)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable { showDatePicker = true }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("period_date_picker_trigger")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = periodLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        IconButton(
                            onClick = { onShiftPeriod(1) },
                            modifier = Modifier.testTag("period_next_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = stringResource(R.string.cd_next_period)
                            )
                        }
                    }
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = filter.searchQuery,
                    onValueChange = onSetSearchQuery,
                    placeholder = { Text("Rechercher titre, catégorie, tag, compte...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null
                        )
                    },
                    trailingIcon = {
                        if (filter.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSetSearchQuery("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_close)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transactions_search_input")
                )
            }

            // Collapsible Advanced Filters (Type, Category, Multi-Tags, Account, Sort)
            item {
                AnimatedVisibility(visible = showFiltersPanel) {
                    ExecutiveCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Filtres avancés",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (filter.activeFilterCount > 0) {
                                    TextButton(onClick = onResetFilters) {
                                        Text("Réinitialiser")
                                    }
                                }
                            }

                            // Type filter
                            Text(
                                text = "Type d'opération",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = filter.selectedType == null,
                                    onClick = { onSetTypeFilter(null) },
                                    label = { Text("Tous") }
                                )
                                TransactionType.entries.forEach { t ->
                                    FilterChip(
                                        selected = filter.selectedType == t,
                                        onClick = {
                                            onSetTypeFilter(if (filter.selectedType == t) null else t)
                                        },
                                        label = { Text(t.labelFr) }
                                    )
                                }
                            }

                            // Category filter
                            if (state.categories.isNotEmpty()) {
                                Text(
                                    text = "Catégorie",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterChip(
                                            selected = filter.selectedCategoryId == null,
                                            onClick = { onSetCategoryFilter(null) },
                                            label = { Text("Toutes") }
                                        )
                                    }
                                    items(state.categories, key = { it.id }) { cat ->
                                        FilterChip(
                                            selected = filter.selectedCategoryId == cat.id,
                                            onClick = {
                                                onSetCategoryFilter(
                                                    if (filter.selectedCategoryId == cat.id) null else cat.id
                                                )
                                            },
                                            label = { Text(cat.name) }
                                        )
                                    }
                                }
                            }

                            // Multi-Tag filter
                            if (state.tags.isNotEmpty()) {
                                Text(
                                    text = "Tags (sélection multiple)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    state.tags.forEach { tag ->
                                        val selected = tag.id in filter.selectedTagIds
                                        val tagColor = parseHexColor(tag.colorHex)
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onToggleTagFilter(tag.id) },
                                            label = { Text("#${tag.name}") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = tagColor.copy(alpha = 0.22f),
                                                selectedLabelColor = tagColor
                                            )
                                        )
                                    }
                                }
                            }

                            // Account filter
                            if (state.accounts.isNotEmpty()) {
                                Text(
                                    text = "Compte",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterChip(
                                            selected = filter.selectedAccountId == null,
                                            onClick = { onSetAccountFilter(null) },
                                            label = { Text("Tous") }
                                        )
                                    }
                                    items(state.accounts, key = { it.id }) { acc ->
                                        FilterChip(
                                            selected = filter.selectedAccountId == acc.id,
                                            onClick = {
                                                onSetAccountFilter(
                                                    if (filter.selectedAccountId == acc.id) null else acc.id
                                                )
                                            },
                                            label = { Text(acc.name) }
                                        )
                                    }
                                }
                            }

                            // Sort
                            Text(
                                text = "Trier par",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(TransactionSort.entries) { sortOpt ->
                                    FilterChip(
                                        selected = filter.sort == sortOpt,
                                        onClick = { onSetSort(sortOpt) },
                                        label = { Text(sortOpt.labelFr) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Dynamic Filtered Summary Strip
            item {
                val netFiltered = state.filteredIncomeXof - state.filteredExpenseXof
                val hide = state.hideBalances
                ExecutiveCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SummaryMiniCol(
                            label = "Entrées",
                            value = if (hide) "••••" else "+${XofFormatter.formatCompact(state.filteredIncomeXof)}",
                            color = EmeraldPrimary
                        )
                        SummaryMiniCol(
                            label = "Sorties",
                            value = if (hide) "••••" else "-${XofFormatter.formatCompact(state.filteredExpenseXof)}",
                            color = CoralError
                        )
                        SummaryMiniCol(
                            label = "Bilan (${state.filteredTransactions.size})",
                            value = XofFormatter.formatCompactOrMask(netFiltered, hide, " F"),
                            color = if (netFiltered >= 0L) EmeraldPrimary else CoralError
                        )
                    }
                }
            }

            // Transactions List (Grouped by Day with Swipe-to-Duplicate & Swipe-to-Delete)
            if (state.filteredTransactions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "Aucune opération trouvée",
                        subtitle = if (filter.activeFilterCount > 0) {
                            "Essayez d'élargir vos filtres ou de changer de période."
                        } else {
                            "Aucune opération enregistrée sur cette période ($periodLabel)."
                        },
                        actionLabel = if (filter.activeFilterCount > 0) "Effacer les filtres" else "Ajouter une opération",
                        onAction = if (filter.activeFilterCount > 0) onResetFilters else onAddTransaction
                    )
                }
            } else {
                item {
                    Text(
                        text = "Glissez vers la droite pour dupliquer • vers la gauche pour supprimer",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val groupByDay = filter.sort == TransactionSort.DATE_DESC || filter.sort == TransactionSort.DATE_ASC
                if (groupByDay) {
                    val groupedDays = state.filteredTransactions.groupBy { it.dateEpochDay }
                    groupedDays.forEach { (epochDay, dayTransactions) ->
                        val dayLabel = when (epochDay) {
                            todayEpoch -> "Aujourd'hui"
                            yesterdayEpoch -> "Hier"
                            else -> KoraDate.fromEpochDay(epochDay).formatShortFr()
                        }
                        val dayNetXof = dayTransactions.sumOf { tx ->
                            when (tx.transactionType) {
                                TransactionType.INCOME -> tx.amountXof
                                TransactionType.EXPENSE -> -tx.amountXof
                                TransactionType.TRANSFER -> 0L
                            }
                        }

                        item(key = "day_header_$epochDay") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, bottom = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dayLabel.uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (dayNetXof != 0L) {
                                    Text(
                                        text = XofFormatter.formatOrMask(dayNetXof, state.hideBalances, showSign = true),
                                        style = MonoAmountSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (dayNetXof > 0L) EmeraldPrimary else CoralError
                                    )
                                }
                            }
                        }

                        items(dayTransactions, key = { it.id }) { tx ->
                            SwipeableTransactionRow(
                                transaction = tx,
                                state = state,
                                onEdit = { onEditTransaction(tx) },
                                onDelete = { onDeleteTransaction(tx.id) },
                                onDuplicate = { onDuplicateTransaction(tx) }
                            )
                        }
                    }
                } else {
                    items(state.filteredTransactions, key = { it.id }) { tx ->
                        SwipeableTransactionRow(
                            transaction = tx,
                            state = state,
                            onEdit = { onEditTransaction(tx) },
                            onDelete = { onDeleteTransaction(tx.id) },
                            onDuplicate = { onDuplicateTransaction(tx) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTransactionRow(
    transaction: BudgetTransaction,
    state: BudgetUiState.Ready,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { target ->
            when (target) {
                SwipeToDismissBoxValue.EndToStart -> {
                    onDelete()
                    true
                }
                SwipeToDismissBoxValue.StartToEnd -> {
                    onDuplicate()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val bgColor = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> DarkOrangePrimary
                SwipeToDismissBoxValue.EndToStart -> CoralError
                else -> Color.Transparent
            }
            val alignment = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                else -> Alignment.CenterEnd
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = alignment
            ) {
                if (direction == SwipeToDismissBoxValue.StartToEnd) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Dupliquer",
                            tint = PureWhiteSurface,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Dupliquer",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhiteSurface
                        )
                    }
                } else if (direction == SwipeToDismissBoxValue.EndToStart) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Supprimer",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhiteSurface
                        )
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Supprimer",
                            tint = PureWhiteSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    ) {
        TransactionRowItem(
            transaction = transaction,
            category = transaction.categoryId?.let { state.categoriesById[it] },
            account = state.accountsById[transaction.accountId],
            toAccount = transaction.toAccountId?.let { state.accountsById[it] },
            tags = transaction.tagIds.mapNotNull { state.tagsById[it] },
            hideBalances = state.hideBalances,
            onClick = onEdit
        )
    }
}

@Composable
private fun SummaryMiniCol(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MonoAmountMedium,
            color = color
        )
    }
}
