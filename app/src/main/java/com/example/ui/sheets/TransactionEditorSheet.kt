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
import androidx.compose.material.icons.rounded.CalendarToday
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BudgetAccount
import com.example.data.model.BudgetCategory
import com.example.data.model.BudgetTag
import com.example.data.model.BudgetTransaction
import com.example.data.model.CategoryType
import com.example.data.model.TransactionType
import com.example.ui.theme.CategoryColorHexes
import com.example.ui.theme.CoralError
import com.example.ui.theme.MonoAmountLarge
import com.example.ui.theme.parseHexColor
import com.example.util.KoraDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    existing: BudgetTransaction?,
    accounts: List<BudgetAccount>,
    categories: List<BudgetCategory>,
    tags: List<BudgetTag>,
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
    var type by remember { mutableStateOf(existing?.transactionType ?: TransactionType.EXPENSE) }
    var amountText by remember { mutableStateOf(existing?.amountXof?.toString() ?: "") }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var selectedAccountId by remember {
        mutableStateOf(existing?.accountId?.takeIf { it.isNotBlank() } ?: activeAccounts.firstOrNull()?.id.orEmpty())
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
        mutableStateOf(existing?.categoryId ?: matchingCategories.firstOrNull()?.id.orEmpty())
    }
    var selectedTagIds by remember { mutableStateOf(existing?.tagIds?.toSet() ?: emptySet()) }
    var selectedDate by remember {
        mutableStateOf(
            existing?.let { KoraDate.fromEpochDay(it.dateEpochDay) } ?: KoraDate.today()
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) "Nouvelle opération" else "Modifier l'opération",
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

            // Type Segmented Switcher
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TransactionType.entries.forEachIndexed { idx, t ->
                    SegmentedButton(
                        selected = type == t,
                        onClick = {
                            type = t
                            val newCats = categories.filter {
                                it.categoryType == if (t == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
                            }
                            if (newCats.none { it.id == selectedCategoryId }) {
                                selectedCategoryId = newCats.firstOrNull()?.id.orEmpty()
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(idx, TransactionType.entries.size)
                    ) {
                        Text(t.labelFr)
                    }
                }
            }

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
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_amount_input")
            )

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

            // Date selector
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Date de l'opération",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = selectedDate.formatShortFr(),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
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

            // Destination Account (Transfer only)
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
                // Category picker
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
                                selectedContainerColor = catColor.copy(alpha = 0.22f),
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
                                selectedContainerColor = tagColor.copy(alpha = 0.22f),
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
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Optional Note
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(300) },
                label = { Text("Note (optionnel)") },
                maxLines = 3,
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
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_transaction_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        }
    }
}
