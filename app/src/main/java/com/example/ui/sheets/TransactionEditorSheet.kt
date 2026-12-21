package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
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
import com.example.data.model.CategoryType
import com.example.data.model.TransactionType
import com.example.ui.components.KorosiliSegmentedBar
import com.example.ui.components.SegmentedOption
import com.example.ui.theme.CategoryColorHexes
import com.example.ui.theme.CoralError
import com.example.ui.theme.DarkOrangePrimary
import com.example.ui.theme.DarkOrangeTint
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MonoAmountLarge
import com.example.ui.theme.MonoAmountSmall
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.parseHexColor
import com.example.util.KoraDate
import com.example.util.XofFormatter

private val QuickXofIncrements = listOf(1_000L, 2_000L, 5_000L, 10_000L, 25_000L, 50_000L)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    existing: BudgetTransaction?,
    accounts: List<BudgetAccount>,
    categories: List<BudgetCategory>,
    tags: List<BudgetTag>,
    recentTransactions: List<BudgetTransaction> = emptyList(),
    defaultAccountId: String? = null,
    defaultExpenseCategoryId: String? = null,
    defaultIncomeCategoryId: String? = null,
    initialType: TransactionType? = null,
    initialFromAccountId: String? = null,
    onDismiss: () -> Unit,
    onCreateQuickTag: (name: String, colorHex: String, onCreated: (String) -> Unit) -> Unit,
    onSave: (
        id: String?,
        type: TransactionType,
        amountXof: Long,
        title: String,
        note: String?,
        accountId: String,
        toAccountId: String?,
        categoryId: String?,
        tagIds: List<String>,
        dateEpochDay: Long
    ) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val activeAccounts = remember(accounts) { accounts.filter { !it.archived } }
    val today = remember { KoraDate.today() }
    val yesterday = remember(today) { today.plusDays(-1) }

    // Deduplicated recent templates derived from user's own real history (for 1-tap quick entry)
    val quickTemplates = remember(recentTransactions, existing, initialType) {
        if (existing != null || initialType == TransactionType.TRANSFER) emptyList()
        else recentTransactions
            .filter { it.transactionType != TransactionType.TRANSFER }
            .distinctBy { "${it.transactionType.name}_${it.title.trim().lowercase()}_${it.amountXof}" }
            .take(5)
    }

    var type by remember {
        mutableStateOf(existing?.transactionType ?: initialType ?: TransactionType.EXPENSE)
    }
    var amountText by remember { mutableStateOf(existing?.amountXof?.toString() ?: "") }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var selectedAccountId by remember {
        val initialAcc = existing?.accountId?.takeIf { it.isNotBlank() }
            ?: initialFromAccountId?.takeIf { id -> activeAccounts.any { it.id == id } }
            ?: defaultAccountId?.takeIf { id -> activeAccounts.any { it.id == id } }
            ?: activeAccounts.firstOrNull()?.id.orEmpty()
        mutableStateOf(initialAcc)
    }
    var selectedToAccountId by remember {
        mutableStateOf(
            existing?.toAccountId
                ?: activeAccounts.firstOrNull { it.id != selectedAccountId }?.id.orEmpty()
        )
    }
    val matchingCategories = remember(categories, type) {
        val target = if (type == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
        categories.filter { it.categoryType == target }
    }
    var selectedCategoryId by remember {
        val preferred = if (type == TransactionType.INCOME) defaultIncomeCategoryId else defaultExpenseCategoryId
        val initialCat = existing?.categoryId
            ?: preferred?.takeIf { id -> matchingCategories.any { it.id == id } }
            ?: matchingCategories.firstOrNull()?.id.orEmpty()
        mutableStateOf(initialCat)
    }
    var selectedTagIds by remember { mutableStateOf(existing?.tagIds?.toSet() ?: emptySet()) }
    var selectedDate by remember {
        mutableStateOf(
            existing?.let { KoraDate.fromEpochDay(it.dateEpochDay) } ?: today
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var quickTagText by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = KoraDate.toUtcMillis(selectedDate)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            selectedDate = KoraDate.fromUtcMillis(it)
                        }
                        showDatePicker = false
                    }
                ) { Text("Valider") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        existing != null -> "Modifier l'opération"
                        type == TransactionType.TRANSFER -> "Nouveau transfert"
                        else -> "Nouvelle opération"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (existing != null && onDelete != null) {
                    IconButton(
                        onClick = { onDelete(existing.id) },
                        modifier = Modifier.testTag("delete_transaction_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = CoralError
                        )
                    }
                }
            }

            // 1-Tap Recent Favorites (derived from user's real history)
            if (quickTemplates.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = DarkOrangePrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Saisie express (récentes)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedInk
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("quick_templates_row")
                    ) {
                        items(quickTemplates, key = { it.id }) { tpl ->
                            Surface(
                                color = DarkOrangeTint,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, DarkOrangePrimary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        type = tpl.transactionType
                                        amountText = tpl.amountXof.toString()
                                        title = tpl.title
                                        if (activeAccounts.any { it.id == tpl.accountId }) {
                                            selectedAccountId = tpl.accountId
                                        }
                                        tpl.categoryId?.let { catId ->
                                            if (categories.any { it.id == catId }) {
                                                selectedCategoryId = catId
                                            }
                                        }
                                        selectedTagIds = tpl.tagIds.toSet()
                                        validationError = null
                                    }
                                    .testTag("quick_template_${tpl.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tpl.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PitchBlack,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${XofFormatter.formatCompact(tpl.amountXof)} F",
                                        style = MonoAmountSmall,
                                        color = DarkOrangePrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Uniform Flat Korosili Type Selector
            KorosiliSegmentedBar(
                options = remember {
                    TransactionType.entries.map { t ->
                        SegmentedOption(
                            value = t,
                            label = t.labelFr,
                            testTag = "tx_type_${t.name.lowercase()}"
                        )
                    }
                },
                selected = type,
                onSelect = { t ->
                    type = t
                    val newCats = categories.filter {
                        it.categoryType == if (t == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
                    }
                    if (newCats.none { it.id == selectedCategoryId }) {
                        val preferred = if (t == TransactionType.INCOME) {
                            defaultIncomeCategoryId
                        } else {
                            defaultExpenseCategoryId
                        }
                        selectedCategoryId = preferred?.takeIf { id -> newCats.any { it.id == id } }
                            ?: newCats.firstOrNull()?.id.orEmpty()
                    }
                }
            )

            // Amount in XOF
            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    val filtered = input.filter { it.isDigit() }.take(12)
                    amountText = filtered
                    validationError = null
                },
                label = { Text("Montant (FCFA / XOF)") },
                textStyle = MonoAmountLarge,
                suffix = { Text("FCFA") },
                trailingIcon = {
                    if (amountText.isNotEmpty()) {
                        IconButton(
                            onClick = { amountText = "" },
                            modifier = Modifier.testTag("clear_amount_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Effacer le montant",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_amount_input")
            )

            // Quick XOF Amount Buttons (+1k, +2k, +5k, +10k, +25k, +50k)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("quick_amounts_row")
            ) {
                items(QuickXofIncrements) { increment ->
                    Surface(
                        color = PureWhiteSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val current = amountText.toLongOrNull() ?: 0L
                                val updated = (current + increment).coerceAtMost(999_999_999_999L)
                                amountText = updated.toString()
                                validationError = null
                            }
                            .testTag("quick_amount_$increment")
                    ) {
                        Text(
                            text = "+${XofFormatter.format(increment, includeCurrency = false)}",
                            style = MonoAmountSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PitchBlack,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            // Title
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it.take(100)
                    validationError = null
                },
                label = { Text("Libellé") },
                placeholder = { Text("Ex : Courses, Loyer, Salaire...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_title_input")
            )

            // Fast Date Chips (Aujourd'hui / Hier / Autre date)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedDate == today,
                    onClick = { selectedDate = today },
                    label = { Text("Aujourd'hui") }
                )
                FilterChip(
                    selected = selectedDate == yesterday,
                    onClick = { selectedDate = yesterday },
                    label = { Text("Hier") }
                )
                FilterChip(
                    selected = selectedDate != today && selectedDate != yesterday,
                    onClick = { showDatePicker = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = {
                        Text(
                            if (selectedDate != today && selectedDate != yesterday) {
                                selectedDate.formatDayMonthFr()
                            } else {
                                "Date"
                            }
                        )
                    }
                )
            }

            // Source Account
            Text(
                text = if (type == TransactionType.TRANSFER) "Compte source" else "Compte",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(activeAccounts, key = { it.id }) { acc ->
                    FilterChip(
                        selected = selectedAccountId == acc.id,
                        onClick = {
                            selectedAccountId = acc.id
                            if (selectedToAccountId == acc.id) {
                                selectedToAccountId = activeAccounts.firstOrNull { it.id != acc.id }?.id.orEmpty()
                            }
                        },
                        label = { Text(acc.name) }
                    )
                }
            }

            // Destination Account (Transfer only) or Category picker
            if (type == TransactionType.TRANSFER) {
                Text(
                    text = "Compte destination",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activeAccounts.filter { it.id != selectedAccountId }, key = { it.id }) { acc ->
                        FilterChip(
                            selected = selectedToAccountId == acc.id,
                            onClick = { selectedToAccountId = acc.id },
                            label = { Text(acc.name) }
                        )
                    }
                }
            } else {
                Text(
                    text = "Catégorie",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(matchingCategories, key = { it.id }) { cat ->
                        val catColor = parseHexColor(cat.colorHex)
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = { selectedCategoryId = cat.id },
                            label = { Text(cat.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = catColor.copy(alpha = 0.20f),
                                selectedLabelColor = catColor
                            )
                        )
                    }
                }
            }

            // Multi-Tag selector + Quick inline creation
            Text(
                text = "Tags (${selectedTagIds.size}/10)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tags.forEach { tag ->
                        val isSelected = tag.id in selectedTagIds
                        val tagColor = parseHexColor(tag.colorHex)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                val next = selectedTagIds.toMutableSet()
                                if (!next.add(tag.id)) next.remove(tag.id)
                                if (next.size <= 10) selectedTagIds = next
                            },
                            label = { Text("#${tag.name}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tagColor.copy(alpha = 0.20f),
                                selectedLabelColor = tagColor
                            )
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = quickTagText,
                    onValueChange = { quickTagText = it.take(30) },
                    placeholder = { Text("Créer un nouveau tag...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val trimmed = quickTagText.trim()
                        if (trimmed.isNotEmpty()) {
                            val color = CategoryColorHexes[tags.size % CategoryColorHexes.size]
                            onCreateQuickTag(trimmed, color) { newId ->
                                if (selectedTagIds.size < 10) {
                                    selectedTagIds = selectedTagIds + newId
                                }
                            }
                            quickTagText = ""
                        }
                    },
                    modifier = Modifier.testTag("quick_add_tag_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Créer tag",
                        tint = DarkOrangePrimary
                    )
                }
            }

            // Optional Note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(300) },
                label = { Text("Note (optionnel)") },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = CoralError
                )
            }

            Button(
                onClick = {
                    val amount = amountText.toLongOrNull() ?: 0L
                    val trimmedTitle = title.trim()
                    when {
                        amount <= 0L -> validationError = "Veuillez saisir un montant supérieur à 0 FCFA."
                        trimmedTitle.isEmpty() -> validationError = "Veuillez saisir un libellé."
                        selectedAccountId.isBlank() -> validationError = "Veuillez sélectionner un compte."
                        type == TransactionType.TRANSFER && (selectedToAccountId.isBlank() || selectedToAccountId == selectedAccountId) ->
                            validationError = "Sélectionnez un compte destination différent."
                        else -> {
                            onSave(
                                existing?.id,
                                type,
                                amount,
                                trimmedTitle,
                                note.trim().takeIf { it.isNotEmpty() },
                                selectedAccountId,
                                if (type == TransactionType.TRANSFER) selectedToAccountId else null,
                                if (type == TransactionType.TRANSFER) null else selectedCategoryId.takeIf { it.isNotBlank() },
                                selectedTagIds.toList(),
                                selectedDate.toEpochDay()
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkOrangePrimary,
                    contentColor = PureWhiteSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_transaction_button")
            ) {
                Text(
                    text = stringResource(R.string.action_save),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
