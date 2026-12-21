package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BudgetRepository
import com.example.data.model.AccountType
import com.example.data.model.BudgetAccount
import com.example.data.model.BudgetCategory
import com.example.data.model.BudgetTag
import com.example.data.model.BudgetTransaction
import com.example.data.model.CategoryType
import com.example.data.model.RecurrenceFrequency
import com.example.data.model.RecurringRule
import com.example.data.model.TransactionType
import com.example.util.AnnualMonthStats
import com.example.util.AnnualReportSnapshot
import com.example.util.KoraDate
import com.example.util.KorosiliPreferences
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DashboardPeriodMode(val labelFr: String) {
    MONTH("Mois"),
    YEAR("Année")
}

enum class TimeGranularity(val labelFr: String) {
    DAY("Jour"),
    MONTH("Mois"),
    YEAR("Année")
}

enum class TransactionSort(val labelFr: String) {
    DATE_DESC("Plus récentes"),
    DATE_ASC("Plus anciennes"),
    AMOUNT_DESC("Montant décroissant"),
    AMOUNT_ASC("Montant croissant")
}

data class TransactionFilterState(
    val granularity: TimeGranularity = TimeGranularity.MONTH,
    val anchorDate: KoraDate = KoraDate.today(),
    val searchQuery: String = "",
    val selectedType: TransactionType? = null,
    val selectedCategoryId: String? = null,
    val selectedAccountId: String? = null,
    val selectedTagIds: Set<String> = emptySet(),
    val sort: TransactionSort = TransactionSort.DATE_DESC
) {
    val activeFilterCount: Int
        get() = listOfNotNull(
            selectedType,
            selectedCategoryId,
            selectedAccountId
        ).size + selectedTagIds.size + if (searchQuery.isNotBlank()) 1 else 0
}

data class AccountWithBalance(
    val account: BudgetAccount,
    val currentBalanceXof: Long,
    val monthlyInflowXof: Long = 0L,
    val monthlyOutflowXof: Long = 0L,
    val wealthSharePercent: Float = 0f
)

data class CategoryExpenseSlice(
    val category: BudgetCategory?,
    val totalXof: Long,
    val sharePercent: Float,
    val transactionCount: Int
)

data class CategoryBudgetProgress(
    val category: BudgetCategory,
    val spentXof: Long,
    val limitXof: Long
) {
    val ratio: Float get() = if (limitXof > 0) spentXof.toFloat() / limitXof.toFloat() else 0f
    val percent: Int get() = (ratio * 100f).toInt()
    val isWarning: Boolean get() = ratio >= 0.8f && ratio <= 1.0f
    val isExceeded: Boolean get() = ratio > 1.0f
}

data class DashboardMetrics(
    val periodMode: DashboardPeriodMode,
    val periodDate: KoraDate,
    val periodShortLabel: String,
    val accountsWithBalance: List<AccountWithBalance>,
    val activeAccountIds: Set<String>,
    val allAccountsActive: Boolean,
    val activeScopeLabel: String,
    val displayedBalanceXof: Long,
    val periodIncomeXof: Long,
    val periodExpenseXof: Long,
    val periodNetFlowXof: Long,
    val savingsRatePercent: Float,
    val averageExpenseXof: Long,
    val averageExpenseLabel: String,
    val expenseToIncomeRatioPercent: Float,
    val expenseSlices: List<CategoryExpenseSlice>,
    val incomeSlices: List<CategoryExpenseSlice>,
    val budgetAlerts: List<CategoryBudgetProgress>,
    val dueRecurringRules: List<RecurringRule>,
    val recentTransactions: List<BudgetTransaction>,
    val recentExpenseTransactions: List<BudgetTransaction>,
    val recentIncomeTransactions: List<BudgetTransaction>
)

sealed interface BudgetUiState {
    data object Loading : BudgetUiState
    data class Error(val message: String) : BudgetUiState
    data class Ready(
        val hideBalances: Boolean,
        val accounts: List<BudgetAccount>,
        val categories: List<BudgetCategory>,
        val tags: List<BudgetTag>,
        val transactions: List<BudgetTransaction>,
        val recurringRules: List<RecurringRule>,
        val accountsById: Map<String, BudgetAccount>,
        val categoriesById: Map<String, BudgetCategory>,
        val tagsById: Map<String, BudgetTag>,
        val dashboard: DashboardMetrics,
        val filterState: TransactionFilterState,
        val filteredTransactions: List<BudgetTransaction>,
        val filteredIncomeXof: Long,
        val filteredExpenseXof: Long,
        val annualReport: AnnualReportSnapshot
    ) : BudgetUiState
}

private data class RawBudgetBundle(
    val accounts: List<BudgetAccount>,
    val categories: List<BudgetCategory>,
    val tags: List<BudgetTag>,
    val transactions: List<BudgetTransaction>,
    val recurringRules: List<RecurringRule>
)

private data class DashboardControls(
    val mode: DashboardPeriodMode,
    val date: KoraDate,
    val selectedAccountIds: Set<String>?, // null = all active accounts enabled
    val hideBalances: Boolean
)

private data class ViewControls(
    val dashboardControls: DashboardControls,
    val filterState: TransactionFilterState,
    val reportYear: Int
)

class BudgetViewModel(
    private val repository: BudgetRepository,
    private val preferences: KorosiliPreferences
) : ViewModel() {

    private val _dashboardMode = MutableStateFlow(DashboardPeriodMode.MONTH)
    private val _dashboardDate = MutableStateFlow(KoraDate.today().copy(day = 1))
    private val _selectedDashboardAccountIds = MutableStateFlow<Set<String>?>(null)
    private val _hideBalances = MutableStateFlow(preferences.isHideBalancesEnabled())
    private val _filterState = MutableStateFlow(TransactionFilterState())
    private val _reportYear = MutableStateFlow(KoraDate.today().year)

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _isDeletingAccount = MutableStateFlow(false)
    val isDeletingAccount: StateFlow<Boolean> = _isDeletingAccount.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureStarterStructure()
        }
    }

    private val rawDataFlow = combine(
        repository.observeAccounts(),
        repository.observeCategories(),
        repository.observeTags(),
        repository.observeTransactions(),
        repository.observeRecurringRules()
    ) { accounts, categories, tags, transactions, recurringRules ->
        RawBudgetBundle(accounts, categories, tags, transactions, recurringRules)
    }

    private val dashboardControlsFlow = combine(
        _dashboardMode,
        _dashboardDate,
        _selectedDashboardAccountIds,
        _hideBalances
    ) { mode, date, selectedAccs, hideBal ->
        DashboardControls(mode, date, selectedAccs, hideBal)
    }

    private val controlsFlow = combine(
        dashboardControlsFlow,
        _filterState,
        _reportYear
    ) { dashCtrl, filter, year ->
        ViewControls(dashCtrl, filter, year)
    }

    val uiState: StateFlow<BudgetUiState> = combine(rawDataFlow, controlsFlow) { raw, controls ->
        buildReadyState(raw, controls) as BudgetUiState
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        emit(
            BudgetUiState.Error(
                rootError.localizedMessage
                    ?: "Impossible de synchroniser vos données budgétaires."
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = BudgetUiState.Loading
    )

    private fun buildReadyState(
        raw: RawBudgetBundle,
        controls: ViewControls
    ): BudgetUiState.Ready {
        val accountsById = raw.accounts.associateBy { it.id }
        val categoriesById = raw.categories.associateBy { it.id }
        val tagsById = raw.tags.associateBy { it.id }
        val today = KoraDate.today()
        val todayEpoch = today.toEpochDay()

        // 1. Live account balances + current month inflows/outflows per account
        val balanceDelta = mutableMapOf<String, Long>()
        val monthInflowByAcc = mutableMapOf<String, Long>()
        val monthOutflowByAcc = mutableMapOf<String, Long>()
        raw.transactions.forEach { tx ->
            val d = KoraDate.fromEpochDay(tx.dateEpochDay)
            val isCurrentMonth = d.year == today.year && d.month == today.month
            when (tx.transactionType) {
                TransactionType.INCOME -> {
                    balanceDelta[tx.accountId] = (balanceDelta[tx.accountId] ?: 0L) + tx.amountXof
                    if (isCurrentMonth) {
                        monthInflowByAcc[tx.accountId] = (monthInflowByAcc[tx.accountId] ?: 0L) + tx.amountXof
                    }
                }
                TransactionType.EXPENSE -> {
                    balanceDelta[tx.accountId] = (balanceDelta[tx.accountId] ?: 0L) - tx.amountXof
                    if (isCurrentMonth) {
                        monthOutflowByAcc[tx.accountId] = (monthOutflowByAcc[tx.accountId] ?: 0L) + tx.amountXof
                    }
                }
                TransactionType.TRANSFER -> {
                    balanceDelta[tx.accountId] = (balanceDelta[tx.accountId] ?: 0L) - tx.amountXof
                    if (isCurrentMonth) {
                        monthOutflowByAcc[tx.accountId] = (monthOutflowByAcc[tx.accountId] ?: 0L) + tx.amountXof
                    }
                    tx.toAccountId?.let { destId ->
                        balanceDelta[destId] = (balanceDelta[destId] ?: 0L) + tx.amountXof
                        if (isCurrentMonth) {
                            monthInflowByAcc[destId] = (monthInflowByAcc[destId] ?: 0L) + tx.amountXof
                        }
                    }
                }
            }
        }

        val activeAccounts = raw.accounts.filter { !it.archived }.sortedWith(
            compareBy<BudgetAccount> { it.isVault }.thenBy { it.name.lowercase() }
        )
        val rawAccountBalances = activeAccounts.associate { acc ->
            acc.id to (acc.initialBalanceXof + (balanceDelta[acc.id] ?: 0L))
        }
        val totalPositiveWealth = rawAccountBalances.values.filter { it > 0L }.sum()
        val accountsWithBalance = activeAccounts.map { acc ->
            val liveBal = rawAccountBalances[acc.id] ?: acc.initialBalanceXof
            val share = if (totalPositiveWealth > 0L && liveBal > 0L) {
                (liveBal.toDouble() / totalPositiveWealth.toDouble() * 100.0).toFloat()
            } else 0f
            AccountWithBalance(
                account = acc,
                currentBalanceXof = liveBal,
                monthlyInflowXof = monthInflowByAcc[acc.id] ?: 0L,
                monthlyOutflowXof = monthOutflowByAcc[acc.id] ?: 0L,
                wealthSharePercent = share
            )
        }
        val allActiveAccountIds = activeAccounts.map { it.id }.toSet()

        // Resolve toggled/active accounts for Dashboard
        val dashCtrl = controls.dashboardControls
        val validSelection = dashCtrl.selectedAccountIds
            ?.intersect(allActiveAccountIds)
            ?.takeIf { it.isNotEmpty() }
        val effectiveAccountIds = validSelection ?: allActiveAccountIds
        val allAccountsActive = effectiveAccountIds.size == allActiveAccountIds.size && allActiveAccountIds.isNotEmpty()

        val activeScopeLabel = when {
            activeAccounts.isEmpty() -> "Aucun compte"
            effectiveAccountIds.size == 1 -> {
                val singleAcc = accountsById[effectiveAccountIds.first()]
                singleAcc?.name ?: "1 compte actif"
            }
            allAccountsActive -> "Tous les comptes (${effectiveAccountIds.size})"
            else -> "${effectiveAccountIds.size} comptes actifs"
        }

        val displayedBalanceXof = accountsWithBalance
            .filter { it.account.id in effectiveAccountIds }
            .sumOf { it.currentBalanceXof }

        // 2. Dashboard Analytics scoped to toggled accounts AND selected period (Month or Year)
        val dm = dashCtrl.date
        val dashMode = dashCtrl.mode
        val periodScopedTxs = raw.transactions.filter { tx ->
            val d = KoraDate.fromEpochDay(tx.dateEpochDay)
            val matchesPeriod = when (dashMode) {
                DashboardPeriodMode.MONTH -> d.year == dm.year && d.month == dm.month
                DashboardPeriodMode.YEAR -> d.year == dm.year
            }
            if (!matchesPeriod) return@filter false
            if (effectiveAccountIds.isEmpty()) return@filter true
            tx.accountId in effectiveAccountIds || (tx.toAccountId != null && tx.toAccountId in effectiveAccountIds)
        }

        val periodIncomes = periodScopedTxs
            .filter { it.transactionType == TransactionType.INCOME && it.accountId in effectiveAccountIds }
        val periodIncome = periodIncomes.sumOf { it.amountXof }
        val periodExpenses = periodScopedTxs
            .filter { it.transactionType == TransactionType.EXPENSE && it.accountId in effectiveAccountIds }
        val periodExpenseTotal = periodExpenses.sumOf { it.amountXof }
        val periodNetFlow = periodIncome - periodExpenseTotal
        val savingsRate = if (periodIncome > 0L) {
            ((periodNetFlow.toDouble() / periodIncome.toDouble()) * 100.0).toFloat()
        } else 0f
        val expenseRatio = if (periodIncome > 0L) {
            ((periodExpenseTotal.toDouble() / periodIncome.toDouble()) * 100.0).toFloat()
        } else 0f

        val (averageExpense, averageLabel) = when (dashMode) {
            DashboardPeriodMode.MONTH -> {
                val elapsedDays = when {
                    dm.year == today.year && dm.month == today.month -> today.day.coerceAtLeast(1)
                    else -> KoraDate.daysInMonth(dm.year, dm.month)
                }
                (periodExpenseTotal / elapsedDays.toLong()) to "Moy. / jour"
            }
            DashboardPeriodMode.YEAR -> {
                val elapsedMonths = when {
                    dm.year == today.year -> today.month.coerceAtLeast(1)
                    else -> 12
                }
                (periodExpenseTotal / elapsedMonths.toLong()) to "Moy. / mois"
            }
        }

        val periodShortLabel = when (dashMode) {
            DashboardPeriodMode.MONTH -> "${KoraDate.MONTH_SHORT_FR[dm.month - 1]} ${dm.year}"
            DashboardPeriodMode.YEAR -> "${dm.year}"
        }

        val expenseByCatMap = periodExpenses.groupBy { it.categoryId }
        val expenseSlices = expenseByCatMap.entries
            .map { (catId, list) ->
                val sum = list.sumOf { it.amountXof }
                val share = if (periodExpenseTotal > 0L) {
                    (sum.toDouble() / periodExpenseTotal.toDouble() * 100.0).toFloat()
                } else 0f
                CategoryExpenseSlice(
                    category = catId?.let { categoriesById[it] },
                    totalXof = sum,
                    sharePercent = share,
                    transactionCount = list.size
                )
            }
            .sortedByDescending { it.totalXof }

        val incomeByCatMap = periodIncomes.groupBy { it.categoryId }
        val incomeSlices = incomeByCatMap.entries
            .map { (catId, list) ->
                val sum = list.sumOf { it.amountXof }
                val share = if (periodIncome > 0L) {
                    (sum.toDouble() / periodIncome.toDouble() * 100.0).toFloat()
                } else 0f
                CategoryExpenseSlice(
                    category = catId?.let { categoriesById[it] },
                    totalXof = sum,
                    sharePercent = share,
                    transactionCount = list.size
                )
            }
            .sortedByDescending { it.totalXof }

        val limitMultiplier = if (dashMode == DashboardPeriodMode.YEAR) 12L else 1L
        val budgetAlerts = raw.categories
            .filter { it.categoryType == CategoryType.EXPENSE && (it.monthlyLimitXof ?: 0L) > 0L }
            .map { cat ->
                val spent = expenseByCatMap[cat.id]?.sumOf { it.amountXof } ?: 0L
                CategoryBudgetProgress(
                    category = cat,
                    spentXof = spent,
                    limitXof = (cat.monthlyLimitXof ?: 1L) * limitMultiplier
                )
            }
            .sortedByDescending { it.ratio }

        val dueRecurringRules = raw.recurringRules
            .filter { it.active && it.nextDueEpochDay <= todayEpoch && (effectiveAccountIds.isEmpty() || it.accountId in effectiveAccountIds) }
            .sortedBy { it.nextDueEpochDay }

        val dashboard = DashboardMetrics(
            periodMode = dashMode,
            periodDate = dm,
            periodShortLabel = periodShortLabel,
            accountsWithBalance = accountsWithBalance,
            activeAccountIds = effectiveAccountIds,
            allAccountsActive = allAccountsActive,
            activeScopeLabel = activeScopeLabel,
            displayedBalanceXof = displayedBalanceXof,
            periodIncomeXof = periodIncome,
            periodExpenseXof = periodExpenseTotal,
            periodNetFlowXof = periodNetFlow,
            savingsRatePercent = savingsRate,
            averageExpenseXof = averageExpense,
            averageExpenseLabel = averageLabel,
            expenseToIncomeRatioPercent = expenseRatio,
            expenseSlices = expenseSlices,
            incomeSlices = incomeSlices,
            budgetAlerts = budgetAlerts,
            dueRecurringRules = dueRecurringRules,
            recentTransactions = periodScopedTxs.take(3),
            recentExpenseTransactions = periodExpenses.take(3),
            recentIncomeTransactions = periodIncomes.take(3)
        )

        // 3. Filtered Transactions (Day / Month / Year + Category + Multi-Tags + Account + Type + Search)
        val filter = controls.filterState
        val queryLower = filter.searchQuery.trim().lowercase()
        val filtered = raw.transactions.filter { tx ->
            val d = KoraDate.fromEpochDay(tx.dateEpochDay)
            val dateMatches = when (filter.granularity) {
                TimeGranularity.DAY -> d == filter.anchorDate
                TimeGranularity.MONTH -> d.year == filter.anchorDate.year && d.month == filter.anchorDate.month
                TimeGranularity.YEAR -> d.year == filter.anchorDate.year
            }
            if (!dateMatches) return@filter false
            if (filter.selectedType != null && tx.transactionType != filter.selectedType) return@filter false
            if (filter.selectedCategoryId != null && tx.categoryId != filter.selectedCategoryId) return@filter false
            if (filter.selectedAccountId != null &&
                tx.accountId != filter.selectedAccountId &&
                tx.toAccountId != filter.selectedAccountId
            ) return@filter false
            if (filter.selectedTagIds.isNotEmpty() &&
                !filter.selectedTagIds.all { it in tx.tagIds }
            ) return@filter false
            if (queryLower.isNotEmpty()) {
                val catName = tx.categoryId?.let { categoriesById[it]?.name }.orEmpty().lowercase()
                val accName = accountsById[tx.accountId]?.name.orEmpty().lowercase()
                val tagNames = tx.tagIds.mapNotNull { tagsById[it]?.name?.lowercase() }.joinToString(" ")
                val matchesText = tx.title.lowercase().contains(queryLower) ||
                    tx.note.orEmpty().lowercase().contains(queryLower) ||
                    catName.contains(queryLower) ||
                    accName.contains(queryLower) ||
                    tagNames.contains(queryLower)
                if (!matchesText) return@filter false
            }
            true
        }

        val sortedFiltered = when (filter.sort) {
            TransactionSort.DATE_DESC -> filtered.sortedWith(
                compareByDescending<BudgetTransaction> { it.dateEpochDay }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
            )
            TransactionSort.DATE_ASC -> filtered.sortedWith(
                compareBy<BudgetTransaction> { it.dateEpochDay }
                    .thenBy { it.createdAt?.seconds ?: 0L }
            )
            TransactionSort.AMOUNT_DESC -> filtered.sortedByDescending { it.amountXof }
            TransactionSort.AMOUNT_ASC -> filtered.sortedBy { it.amountXof }
        }

        val filteredIncome = sortedFiltered.filter { it.transactionType == TransactionType.INCOME }.sumOf { it.amountXof }
        val filteredExpense = sortedFiltered.filter { it.transactionType == TransactionType.EXPENSE }.sumOf { it.amountXof }

        // 4. Annual Report Snapshot
        val reportYear = controls.reportYear
        val yearTxs = raw.transactions.filter { tx ->
            KoraDate.fromEpochDay(tx.dateEpochDay).year == reportYear
        }
        val monthlyStats = (1..12).map { month ->
            val mTxs = yearTxs.filter { KoraDate.fromEpochDay(it.dateEpochDay).month == month }
            AnnualMonthStats(
                month = month,
                incomeXof = mTxs.filter { it.transactionType == TransactionType.INCOME }.sumOf { it.amountXof },
                expenseXof = mTxs.filter { it.transactionType == TransactionType.EXPENSE }.sumOf { it.amountXof }
            )
        }
        val annualIncome = monthlyStats.sumOf { it.incomeXof }
        val annualExpense = monthlyStats.sumOf { it.expenseXof }
        val annualNet = annualIncome - annualExpense
        val annualSavingsRate = if (annualIncome > 0L) {
            ((annualNet.toDouble() / annualIncome.toDouble()) * 100.0).toFloat()
        } else 0f

        val activeMonths = monthlyStats.filter { it.incomeXof > 0L || it.expenseXof > 0L }
        val bestMonth = activeMonths.maxByOrNull { it.netXof }
        val highestExpenseMonth = activeMonths.filter { it.expenseXof > 0L }.maxByOrNull { it.expenseXof }

        val yearExpenses = yearTxs.filter { it.transactionType == TransactionType.EXPENSE }
        val annualExpenseByCat = yearExpenses
            .groupBy { it.categoryId }
            .map { (catId, list) -> (catId?.let { categoriesById[it] }) to list.sumOf { it.amountXof } }
            .sortedByDescending { it.second }

        val tagTotals = mutableMapOf<String, Long>()
        yearExpenses.forEach { tx ->
            tx.tagIds.forEach { tagId ->
                tagTotals[tagId] = (tagTotals[tagId] ?: 0L) + tx.amountXof
            }
        }
        val annualExpenseByTag = tagTotals.entries
            .mapNotNull { (tagId, total) -> tagsById[tagId]?.let { it to total } }
            .sortedByDescending { it.second }

        val annualReport = AnnualReportSnapshot(
            year = reportYear,
            totalIncomeXof = annualIncome,
            totalExpenseXof = annualExpense,
            netSavingsXof = annualNet,
            savingsRatePercent = annualSavingsRate,
            monthlyStats = monthlyStats,
            bestMonth = bestMonth,
            highestExpenseMonth = highestExpenseMonth,
            expenseByCategory = annualExpenseByCat,
            expenseByTag = annualExpenseByTag,
            yearTransactions = yearTxs
        )

        return BudgetUiState.Ready(
            hideBalances = dashCtrl.hideBalances,
            accounts = raw.accounts.sortedBy { it.name.lowercase() },
            categories = raw.categories.sortedBy { it.name.lowercase() },
            tags = raw.tags.sortedBy { it.name.lowercase() },
            transactions = raw.transactions,
            recurringRules = raw.recurringRules.sortedBy { it.nextDueEpochDay },
            accountsById = accountsById,
            categoriesById = categoriesById,
            tagsById = tagsById,
            dashboard = dashboard,
            filterState = filter,
            filteredTransactions = sortedFiltered,
            filteredIncomeXof = filteredIncome,
            filteredExpenseXof = filteredExpense,
            annualReport = annualReport
        )
    }

    // --- Dashboard Period, Account Toggles & Privacy Controls ---

    fun setDashboardPeriodMode(mode: DashboardPeriodMode) {
        _dashboardMode.value = mode
    }

    fun shiftDashboardPeriod(delta: Int) {
        _dashboardDate.update { date ->
            when (_dashboardMode.value) {
                DashboardPeriodMode.MONTH -> date.plusMonths(delta)
                DashboardPeriodMode.YEAR -> date.plusYears(delta)
            }
        }
    }

    fun toggleDashboardAccount(accountId: String, allActiveIds: Set<String>) {
        _selectedDashboardAccountIds.update { current ->
            val base = (current ?: allActiveIds).intersect(allActiveIds).toMutableSet()
            if (accountId in base) {
                if (base.size > 1) {
                    base.remove(accountId)
                } else {
                    _snackbarMessages.tryEmit("Gardez au moins un compte activé.")
                }
            } else {
                base.add(accountId)
            }
            if (base.size == allActiveIds.size) null else base
        }
    }

    fun selectAllDashboardAccounts() {
        _selectedDashboardAccountIds.value = null
    }

    fun selectDailyNonVaultAccounts(accounts: List<BudgetAccount>) {
        val nonVaultIds = accounts.filter { !it.archived && !it.isVault }.map { it.id }.toSet()
        if (nonVaultIds.isNotEmpty()) {
            _selectedDashboardAccountIds.value = nonVaultIds
        } else {
            _snackbarMessages.tryEmit("Tous vos comptes sont configurés en coffres.")
        }
    }

    fun toggleHideBalances() {
        val next = !_hideBalances.value
        _hideBalances.value = next
        preferences.setHideBalancesEnabled(next)
    }

    fun setHideBalances(hidden: Boolean) {
        _hideBalances.value = hidden
        preferences.setHideBalancesEnabled(hidden)
    }

    // --- Permanent Account Deletion ---

    fun deleteUserAccountPermanently(
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isDeletingAccount.value = true
            val result = repository.deleteAllUserDataAndAccount()
            _isDeletingAccount.value = false
            result.onSuccess {
                onSuccess()
            }.onFailure { err ->
                val message = err.localizedMessage
                    ?: "Impossible de supprimer le compte. Réessayez après reconnexion."
                _snackbarMessages.tryEmit(message)
                onError(message)
            }
        }
    }

    // --- Filter Controls ---

    fun setGranularity(granularity: TimeGranularity) {
        _filterState.update { it.copy(granularity = granularity) }
    }

    fun shiftFilterPeriod(delta: Int) {
        _filterState.update { state ->
            val shifted = when (state.granularity) {
                TimeGranularity.DAY -> state.anchorDate.plusDays(delta)
                TimeGranularity.MONTH -> state.anchorDate.plusMonths(delta)
                TimeGranularity.YEAR -> state.anchorDate.plusYears(delta)
            }
            state.copy(anchorDate = shifted)
        }
    }

    fun setFilterAnchorDate(date: KoraDate) {
        _filterState.update { it.copy(anchorDate = date) }
    }

    fun setSearchQuery(query: String) {
        _filterState.update { it.copy(searchQuery = query) }
    }

    fun setTypeFilter(type: TransactionType?) {
        _filterState.update { it.copy(selectedType = type) }
    }

    fun setCategoryFilter(categoryId: String?) {
        _filterState.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun setAccountFilter(accountId: String?) {
        _filterState.update { it.copy(selectedAccountId = accountId) }
    }

    fun toggleTagFilter(tagId: String) {
        _filterState.update { state ->
            val next = state.selectedTagIds.toMutableSet()
            if (!next.add(tagId)) next.remove(tagId)
            state.copy(selectedTagIds = next)
        }
    }

    fun setTransactionSort(sort: TransactionSort) {
        _filterState.update { it.copy(sort = sort) }
    }

    fun resetFilters() {
        _filterState.update {
            TransactionFilterState(
                granularity = it.granularity,
                anchorDate = it.anchorDate
            )
        }
    }

    fun shiftReportYear(delta: Int) {
        _reportYear.update { (it + delta).coerceIn(2000, 2100) }
    }

    // --- Mutations ---

    fun saveTransaction(
        id: String?,
        type: TransactionType,
        amountXof: Long,
        title: String,
        note: String?,
        accountId: String,
        toAccountId: String?,
        categoryId: String?,
        tagIds: List<String>,
        dateEpochDay: Long,
        onComplete: () -> Unit = {}
    ) = runMutation(
        successMessage = if (id == null) "Opération enregistrée" else "Opération mise à jour",
        onComplete = onComplete
    ) {
        preferences.setLastAccountId(accountId)
        if (!categoryId.isNullOrBlank()) {
            when (type) {
                TransactionType.EXPENSE -> preferences.setLastExpenseCategoryId(categoryId)
                TransactionType.INCOME -> preferences.setLastIncomeCategoryId(categoryId)
                TransactionType.TRANSFER -> Unit
            }
        }
        repository.saveTransaction(
            id = id,
            type = type,
            amountXof = amountXof,
            title = title,
            note = note,
            accountId = accountId,
            toAccountId = toAccountId,
            categoryId = categoryId,
            tagIds = tagIds,
            dateEpochDay = dateEpochDay
        )
    }

    fun deleteTransaction(id: String) = runMutation("Opération supprimée") {
        repository.deleteTransaction(id)
    }

    fun duplicateTransaction(tx: BudgetTransaction) = runMutation("Opération dupliquée aujourd'hui") {
        repository.saveTransaction(
            id = null,
            type = tx.transactionType,
            amountXof = tx.amountXof,
            title = tx.title,
            note = tx.note,
            accountId = tx.accountId,
            toAccountId = tx.toAccountId,
            categoryId = tx.categoryId,
            tagIds = tx.tagIds,
            dateEpochDay = KoraDate.today().toEpochDay()
        )
    }

    fun saveCategory(
        id: String?,
        name: String,
        type: CategoryType,
        iconKey: String,
        colorHex: String,
        monthlyLimitXof: Long?,
        onComplete: () -> Unit = {}
    ) = runMutation(
        successMessage = if (id == null) "Catégorie créée" else "Catégorie mise à jour",
        onComplete = onComplete
    ) {
        repository.saveCategory(id, name, type, iconKey, colorHex, monthlyLimitXof)
    }

    fun deleteCategory(id: String) = runMutation("Catégorie supprimée") {
        repository.deleteCategory(id)
    }

    fun saveTag(
        id: String?,
        name: String,
        colorHex: String,
        onComplete: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveTag(id, name, colorHex)
            _isMutating.value = false
            result.onSuccess { tagId ->
                _snackbarMessages.tryEmit(if (id == null) "Tag créé" else "Tag mis à jour")
                onComplete(tagId)
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Erreur lors de l'enregistrement du tag")
            }
        }
    }

    fun deleteTag(id: String) = runMutation("Tag supprimé") {
        repository.deleteTag(id)
    }

    fun saveAccount(
        id: String?,
        name: String,
        type: AccountType,
        initialBalanceXof: Long,
        colorHex: String,
        iconKey: String,
        archived: Boolean = false,
        isVault: Boolean = false,
        savingsGoalXof: Long? = null,
        onComplete: () -> Unit = {}
    ) = runMutation(
        successMessage = if (id == null) "Compte créé" else "Compte mis à jour",
        onComplete = onComplete
    ) {
        repository.saveAccount(
            id = id,
            name = name,
            type = type,
            initialBalanceXof = initialBalanceXof,
            colorHex = colorHex,
            iconKey = iconKey,
            archived = archived,
            isVault = isVault,
            savingsGoalXof = savingsGoalXof
        )
    }

    fun adjustAccountBalance(
        account: BudgetAccount,
        currentLiveBalanceXof: Long,
        targetBalanceXof: Long,
        onComplete: () -> Unit = {}
    ) = runMutation(
        successMessage = "Solde recalé à ${com.example.util.XofFormatter.format(targetBalanceXof)}",
        onComplete = onComplete
    ) {
        repository.adjustAccountBalance(account, currentLiveBalanceXof, targetBalanceXof)
    }

    fun deleteAccount(id: String) = runMutation("Compte supprimé") {
        repository.deleteAccount(id)
    }

    fun saveRecurringRule(
        id: String?,
        title: String,
        type: TransactionType,
        amountXof: Long,
        accountId: String,
        categoryId: String,
        tagIds: List<String>,
        note: String?,
        frequency: RecurrenceFrequency,
        nextDueEpochDay: Long,
        active: Boolean,
        onComplete: () -> Unit = {}
    ) = runMutation(
        successMessage = if (id == null) "Récurrence créée" else "Récurrence mise à jour",
        onComplete = onComplete
    ) {
        repository.saveRecurringRule(
            id, title, type, amountXof, accountId, categoryId, tagIds, note, frequency, nextDueEpochDay, active
        )
    }

    fun toggleRecurringRule(ruleId: String, active: Boolean) = runMutation(
        if (active) "Récurrence activée" else "Récurrence mise en pause"
    ) {
        repository.toggleRecurringRule(ruleId, active)
    }

    fun executeRecurringRule(rule: RecurringRule) = runMutation("Échéance comptabilisée") {
        repository.executeRecurringRule(rule)
    }

    fun deleteRecurringRule(ruleId: String) = runMutation("Récurrence supprimée") {
        repository.deleteRecurringRule(ruleId)
    }

    fun notifyMessage(message: String) {
        _snackbarMessages.tryEmit(message)
    }

    private fun runMutation(
        successMessage: String,
        onComplete: () -> Unit = {},
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = block()
            _isMutating.value = false
            result.onSuccess {
                _snackbarMessages.tryEmit(successMessage)
                onComplete()
            }.onFailure { err ->
                _snackbarMessages.tryEmit(err.localizedMessage ?: "Une erreur s'est produite.")
            }
        }
    }
}
