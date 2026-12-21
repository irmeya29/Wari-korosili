package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccountType
import com.example.data.model.BudgetAccount
import com.example.data.model.BudgetCategory
import com.example.data.model.BudgetTag
import com.example.data.model.CategoryType
import com.example.data.model.RecurrenceFrequency
import com.example.data.model.RecurringRule
import com.example.data.model.TransactionType
import com.example.ui.theme.CategoryColorHexes
import com.example.ui.theme.CoralError
import com.example.ui.theme.parseHexColor
import com.example.util.IconCatalog
import com.example.util.KoraDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoryEditorDialog(
    existing: BudgetCategory?,
    onDismiss: () -> Unit,
    onSave: (
        id: String?,
        name: String,
        type: CategoryType,
        iconKey: String,
        colorHex: String,
        monthlyLimitXof: Long?
    ) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.categoryType ?: CategoryType.EXPENSE) }
    var iconKey by remember { mutableStateOf(existing?.iconKey ?: "tag") }
    var colorHex by remember { mutableStateOf(existing?.colorHex ?: CategoryColorHexes.first()) }
    var limitText by remember { mutableStateOf(existing?.monthlyLimitXof?.toString() ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existing == null) "Nouvelle catégorie" else "Modifier la catégorie")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    CategoryType.entries.forEachIndexed { idx, ct ->
                        SegmentedButton(
                            selected = type == ct,
                            onClick = { type = ct },
                            shape = SegmentedButtonDefaults.itemShape(idx, CategoryType.entries.size)
                        ) { Text(ct.labelFr) }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(50); error = null },
                    label = { Text("Nom de la catégorie") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_name_input")
                )

                if (type == CategoryType.EXPENSE) {
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { limitText = it.filter { c -> c.isDigit() }.take(12) },
                        label = { Text("Plafond mensuel XOF (optionnel)") },
                        placeholder = { Text("Ex : 150000") },
                        suffix = { Text("FCFA") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("category_limit_input")
                    )
                }

                Text("Couleur", style = MaterialTheme.typography.labelLarge)
                ColorSwatchPicker(selectedHex = colorHex, onSelect = { colorHex = it })

                Text("Icône", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconCatalog.all.forEach { opt ->
                        val selected = iconKey == opt.key
                        val accent = parseHexColor(colorHex)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) accent.copy(alpha = 0.24f)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .border(
                                    width = if (selected) 1.5.dp else 0.dp,
                                    color = if (selected) accent else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { iconKey = opt.key }
                        ) {
                            Icon(
                                imageVector = opt.icon,
                                contentDescription = opt.labelFr,
                                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (error != null) {
                    Text(error ?: "", color = CoralError, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        error = "Veuillez entrer un nom."
                        return@TextButton
                    }
                    val parsedLimit = if (type == CategoryType.EXPENSE) {
                        limitText.toLongOrNull()?.takeIf { it > 0L }
                    } else null
                    onSave(existing?.id, trimmed, type, iconKey, colorHex, parsedLimit)
                },
                modifier = Modifier.testTag("save_category_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
fun TagEditorDialog(
    existing: BudgetTag?,
    onDismiss: () -> Unit,
    onSave: (id: String?, name: String, colorHex: String) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var colorHex by remember { mutableStateOf(existing?.colorHex ?: CategoryColorHexes[2]) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nouveau tag" else "Modifier le tag") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(30); error = null },
                    label = { Text("Nom du tag") },
                    prefix = { Text("#") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tag_name_input")
                )
                Text("Couleur", style = MaterialTheme.typography.labelLarge)
                ColorSwatchPicker(selectedHex = colorHex, onSelect = { colorHex = it })
                if (error != null) {
                    Text(error ?: "", color = CoralError, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        error = "Veuillez entrer un nom de tag."
                        return@TextButton
                    }
                    onSave(existing?.id, trimmed, colorHex)
                },
                modifier = Modifier.testTag("save_tag_button")
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountEditorDialog(
    existing: BudgetAccount?,
    onDismiss: () -> Unit,
    onSave: (
        id: String?,
        name: String,
        type: AccountType,
        initialBalanceXof: Long,
        colorHex: String,
        iconKey: String,
        isVault: Boolean,
        savingsGoalXof: Long?
    ) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.accountType ?: AccountType.BANK) }
    var initialText by remember { mutableStateOf(existing?.initialBalanceXof?.toString() ?: "0") }
    var colorHex by remember { mutableStateOf(existing?.colorHex ?: CategoryColorHexes[0]) }
    var isVault by remember { mutableStateOf(existing?.isVault ?: false) }
    var goalText by remember { mutableStateOf(existing?.savingsGoalXof?.toString() ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    val iconForType = when (type) {
        AccountType.CASH -> "cash"
        AccountType.BANK -> "bank"
        AccountType.SAVINGS -> "savings"
        AccountType.MOBILE_MONEY -> "phone"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nouveau compte" else "Modifier le compte") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60); error = null },
                    label = { Text("Nom du compte") },
                    placeholder = { Text("Ex : Compte BOA, Wave, Espèces") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_name_input")
                )

                Text("Type de compte", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AccountType.entries.forEach { accType ->
                        FilterChip(
                            selected = type == accType,
                            onClick = {
                                type = accType
                                if (existing == null && accType == AccountType.SAVINGS) {
                                    isVault = true
                                }
                            },
                            label = { Text(accType.labelFr) }
                        )
                    }
                }

                OutlinedTextField(
                    value = initialText,
                    onValueChange = { input ->
                        val cleaned = input.filterIndexed { idx, ch ->
                            ch.isDigit() || (idx == 0 && ch == '-')
                        }.take(13)
                        initialText = cleaned
                    },
                    label = { Text("Solde initial (XOF)") },
                    suffix = { Text("FCFA") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                // Protected Savings Vault toggle
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Coffre d'épargne protégé",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Séparer de l'argent du quotidien",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = isVault,
                            onCheckedChange = { isVault = it },
                            modifier = Modifier.testTag("account_vault_switch")
                        )
                    }
                }

                if (isVault) {
                    OutlinedTextField(
                        value = goalText,
                        onValueChange = { goalText = it.filter { c -> c.isDigit() }.take(12) },
                        label = { Text("Objectif d'épargne XOF (optionnel)") },
                        placeholder = { Text("Ex : 500000") },
                        suffix = { Text("FCFA") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("account_savings_goal_input")
                    )
                }

                Text("Couleur", style = MaterialTheme.typography.labelLarge)
                ColorSwatchPicker(selectedHex = colorHex, onSelect = { colorHex = it })

                if (error != null) {
                    Text(error ?: "", color = CoralError, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        error = "Veuillez saisir le nom du compte."
                        return@TextButton
                    }
                    val initialBal = initialText.toLongOrNull() ?: 0L
                    val parsedGoal = if (isVault) {
                        goalText.toLongOrNull()?.takeIf { it > 0L }
                    } else null
                    onSave(existing?.id, trimmed, type, initialBal, colorHex, iconForType, isVault, parsedGoal)
                },
                modifier = Modifier.testTag("save_account_button")
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringRuleEditorDialog(
    existing: RecurringRule?,
    accounts: List<BudgetAccount>,
    categories: List<BudgetCategory>,
    onDismiss: () -> Unit,
    onSave: (
        id: String?,
        title: String,
        type: TransactionType,
        amountXof: Long,
        accountId: String,
        categoryId: String,
        frequency: RecurrenceFrequency,
        nextDueEpochDay: Long,
        active: Boolean
    ) -> Unit
) {
    val activeAccounts = remember(accounts) { accounts.filter { !it.archived } }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var type by remember {
        mutableStateOf(
            if (existing?.transactionType == TransactionType.INCOME) TransactionType.INCOME
            else TransactionType.EXPENSE
        )
    }
    var amountText by remember { mutableStateOf(existing?.amountXof?.toString() ?: "") }
    var accountId by remember {
        mutableStateOf(existing?.accountId ?: activeAccounts.firstOrNull()?.id.orEmpty())
    }
    val filteredCats = remember(categories, type) {
        val target = if (type == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
        categories.filter { it.categoryType == target }
    }
    var categoryId by remember {
        mutableStateOf(existing?.categoryId ?: filteredCats.firstOrNull()?.id.orEmpty())
    }
    var frequency by remember {
        mutableStateOf(existing?.recurrenceFrequency ?: RecurrenceFrequency.MONTHLY)
    }
    var nextDueDate by remember {
        mutableStateOf(
            existing?.let { KoraDate.fromEpochDay(it.nextDueEpochDay) } ?: KoraDate.today()
        )
    }
    var active by remember { mutableStateOf(existing?.active ?: true) }
    var showDatePicker by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = KoraDate.toUtcMillis(nextDueDate)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            nextDueDate = KoraDate.fromUtcMillis(it)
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
        ) { DatePicker(state = pickerState) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existing == null) "Nouvelle opération récurrente" else "Modifier la récurrence")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(TransactionType.EXPENSE, TransactionType.INCOME).forEachIndexed { idx, t ->
                        SegmentedButton(
                            selected = type == t,
                            onClick = {
                                type = t
                                val newCats = categories.filter {
                                    it.categoryType == if (t == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
                                }
                                if (newCats.none { it.id == categoryId }) {
                                    categoryId = newCats.firstOrNull()?.id.orEmpty()
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, 2)
                        ) { Text(t.labelFr) }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100); error = null },
                    label = { Text("Titre (Loyer, Salaire, Fibre...)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recurring_title_input")
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() }.take(12); error = null },
                    label = { Text("Montant (XOF)") },
                    suffix = { Text("FCFA") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recurring_amount_input")
                )

                Text("Fréquence", style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    RecurrenceFrequency.entries.forEachIndexed { idx, freq ->
                        SegmentedButton(
                            selected = frequency == freq,
                            onClick = { frequency = freq },
                            shape = SegmentedButtonDefaults.itemShape(idx, RecurrenceFrequency.entries.size)
                        ) { Text(freq.labelFr.take(5) + ".") }
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Prochaine échéance", style = MaterialTheme.typography.bodyMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(nextDueDate.formatShortFr(), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }

                Text("Compte", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activeAccounts, key = { it.id }) { acc ->
                        FilterChip(
                            selected = accountId == acc.id,
                            onClick = { accountId = acc.id },
                            label = { Text(acc.name) }
                        )
                    }
                }

                Text("Catégorie", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredCats, key = { it.id }) { cat ->
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = { categoryId = cat.id },
                            label = { Text(cat.name) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Règle active", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }

                if (error != null) {
                    Text(error ?: "", color = CoralError, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = title.trim()
                    val amt = amountText.toLongOrNull() ?: 0L
                    when {
                        trimmed.isEmpty() -> error = "Veuillez entrer un titre."
                        amt <= 0L -> error = "Montant supérieur à 0 requis."
                        accountId.isBlank() || categoryId.isBlank() -> error = "Choisissez un compte et une catégorie."
                        else -> onSave(
                            existing?.id,
                            trimmed,
                            type,
                            amt,
                            accountId,
                            categoryId,
                            frequency,
                            nextDueDate.toEpochDay(),
                            active
                        )
                    }
                },
                modifier = Modifier.testTag("save_recurring_button")
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSwatchPicker(
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CategoryColorHexes.forEach { hex ->
            val color = parseHexColor(hex)
            val isSelected = selectedHex.equals(hex, ignoreCase = true)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (isSelected) 2.5.dp else 0.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                        shape = CircleShape
                    )
                    .clickable { onSelect(hex) }
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
