package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import android.content.Context
import com.example.data.BudgetRepository
import com.example.data.model.BudgetTransaction
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.onboarding.SplashScreen
import com.example.ui.screens.AnnualReportScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ManagementScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.sheets.TransactionEditorSheet
import com.example.ui.theme.DarkOrangePrimary
import com.example.ui.theme.DarkOrangeTint
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.KoraBudgetTheme
import com.example.ui.theme.MutedInk
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhiteSurface
import com.example.util.ReportExporter
import com.example.viewmodel.BudgetUiState
import com.example.viewmodel.BudgetViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KoraBudgetTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppContent()
                }
            }
        }
    }
}

private enum class AppDestination(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    DASHBOARD(R.string.nav_dashboard, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    TRANSACTIONS(R.string.nav_transactions, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_transactions"),
    ANNUAL_REPORT(R.string.nav_annual_report, Icons.Rounded.Assessment, Icons.Outlined.Assessment, "nav_annual_report"),
    MANAGEMENT(R.string.nav_management, Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_management")
}

private const val KOROSILI_PREFS = "korosili_prefs"
private const val KEY_ONBOARDING_DONE = "onboarding_completed"

@Composable
fun AppContent() {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences(KOROSILI_PREFS, Context.MODE_PRIVATE)
    }

    var showSplash by remember { mutableStateOf(true) }
    var showOnboarding by remember {
        mutableStateOf(!prefs.getBoolean(KEY_ONBOARDING_DONE, false))
    }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    when {
        showSplash -> {
            SplashScreen(onFinished = { showSplash = false })
        }

        showOnboarding -> {
            OnboardingScreen(
                onComplete = {
                    prefs.edit().putBoolean(KEY_ONBOARDING_DONE, true).apply()
                    showOnboarding = false
                }
            )
        }

        currentUser == null -> {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }

        else -> {
            val uid = currentUser!!.uid
            val displayName = currentUser?.displayName ?: currentUser?.email ?: "Korosili"
            val userEmail = currentUser?.email.orEmpty()
            key(uid) {
                KorosiliAppShell(
                    currentUserId = uid,
                    userDisplayName = displayName,
                    userEmail = userEmail,
                    onReplayOnboarding = { showOnboarding = true }
                )
            }
        }
    }
}

@Composable
private fun KorosiliAppShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    onReplayOnboarding: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: BudgetViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                BudgetViewModel(BudgetRepository(context.applicationContext))
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isDeletingAccount by viewModel.isDeletingAccount.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var currentDestination by remember { mutableStateOf(AppDestination.DASHBOARD) }
    var showSettings by remember { mutableStateOf(false) }
    var showTransactionSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<BudgetTransaction?>(null) }

    val onSignOut: () -> Unit = {
        showSettings = false
        signOutUser(credentialManager = credentialManager, scope = scope)
    }

    val openNewTransaction = {
        editingTransaction = null
        showTransactionSheet = true
    }

    val openEditTransaction: (BudgetTransaction) -> Unit = { tx ->
        editingTransaction = tx
        showTransactionSheet = true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp
        val showPrimaryChrome = !showSettings && uiState is BudgetUiState.Ready

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail && showPrimaryChrome) {
                    Column {
                        HorizontalDivider(color = HairlineBorder, thickness = 1.dp)
                        NavigationBar(
                            containerColor = PureWhiteSurface,
                            tonalElevation = 0.dp
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentDestination == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentDestination = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = DarkOrangePrimary,
                                        selectedTextColor = PitchBlack,
                                        indicatorColor = DarkOrangeTint,
                                        unselectedIconColor = MutedInk,
                                        unselectedTextColor = MutedInk
                                    ),
                                    modifier = Modifier.testTag(dest.tag)
                                )
                            }
                        }
                    }
                }
            },
            floatingActionButton = {
                if (!useNavigationRail && showPrimaryChrome) {
                    FloatingActionButton(
                        onClick = openNewTransaction,
                        shape = RoundedCornerShape(16.dp),
                        containerColor = DarkOrangePrimary,
                        contentColor = PureWhiteSurface,
                        modifier = Modifier.testTag("fab_add_transaction")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.action_add_transaction)
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail && showPrimaryChrome) {
                    NavigationRail(
                        containerColor = PureWhiteSurface,
                        header = {
                            FloatingActionButton(
                                onClick = openNewTransaction,
                                shape = RoundedCornerShape(16.dp),
                                containerColor = DarkOrangePrimary,
                                contentColor = PureWhiteSurface,
                                modifier = Modifier
                                    .padding(vertical = 8.dp)
                                    .testTag("fab_add_transaction")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.action_add_transaction)
                                )
                            }
                        },
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = DarkOrangePrimary,
                                    selectedTextColor = PitchBlack,
                                    indicatorColor = DarkOrangeTint,
                                    unselectedIconColor = MutedInk,
                                    unselectedTextColor = MutedInk
                                ),
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (showSettings) {
                        val currentHideBalances = (uiState as? BudgetUiState.Ready)?.hideBalances ?: false
                        SettingsScreen(
                            userDisplayName = userDisplayName,
                            userEmail = userEmail,
                            hideBalances = currentHideBalances,
                            isDeletingAccount = isDeletingAccount,
                            onBack = { showSettings = false },
                            onSetHideBalances = viewModel::setHideBalances,
                            onReplayOnboarding = {
                                showSettings = false
                                onReplayOnboarding()
                            },
                            onSignOut = onSignOut,
                            onConfirmDeleteAccount = {
                                viewModel.deleteUserAccountPermanently(
                                    onSuccess = {
                                        showSettings = false
                                        signOutUser(credentialManager = credentialManager, scope = scope)
                                    },
                                    onError = {}
                                )
                            }
                        )
                    } else {
                        when (val state = uiState) {
                            is BudgetUiState.Loading -> {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CircularProgressIndicator(color = DarkOrangePrimary)
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = "Synchronisation de vos comptes Korosili...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            is BudgetUiState.Error -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(28.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Erreur de synchronisation",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(20.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        OutlinedButton(onClick = onSignOut) {
                                            Text(stringResource(R.string.action_sign_out))
                                        }
                                        Button(onClick = { viewModel.notifyMessage("Vérifiez votre connexion réseau.") }) {
                                            Text(stringResource(R.string.action_retry))
                                        }
                                    }
                                }
                            }

                            is BudgetUiState.Ready -> {
                                when (currentDestination) {
                                    AppDestination.DASHBOARD -> {
                                        DashboardScreen(
                                            state = state,
                                            onSetPeriodMode = viewModel::setDashboardPeriodMode,
                                            onShiftPeriod = viewModel::shiftDashboardPeriod,
                                            onToggleAccount = viewModel::toggleDashboardAccount,
                                            onSelectAllAccounts = viewModel::selectAllDashboardAccounts,
                                            onToggleHideBalances = viewModel::toggleHideBalances,
                                            onOpenSettings = { showSettings = true },
                                            onAddTransaction = openNewTransaction,
                                            onEditTransaction = openEditTransaction,
                                            onExecuteRecurring = viewModel::executeRecurringRule,
                                            onOpenTransactionsForCategory = { categoryId ->
                                                viewModel.setCategoryFilter(categoryId)
                                                currentDestination = AppDestination.TRANSACTIONS
                                            }
                                        )
                                    }

                                    AppDestination.TRANSACTIONS -> {
                                        TransactionsScreen(
                                            state = state,
                                            onBack = { currentDestination = AppDestination.DASHBOARD },
                                            onSetGranularity = viewModel::setGranularity,
                                            onShiftPeriod = viewModel::shiftFilterPeriod,
                                            onSetAnchorDate = viewModel::setFilterAnchorDate,
                                            onSetSearchQuery = viewModel::setSearchQuery,
                                            onSetTypeFilter = viewModel::setTypeFilter,
                                            onSetCategoryFilter = viewModel::setCategoryFilter,
                                            onSetAccountFilter = viewModel::setAccountFilter,
                                            onToggleTagFilter = viewModel::toggleTagFilter,
                                            onSetSort = viewModel::setTransactionSort,
                                            onResetFilters = viewModel::resetFilters,
                                            onAddTransaction = openNewTransaction,
                                            onEditTransaction = openEditTransaction
                                        )
                                    }

                                    AppDestination.ANNUAL_REPORT -> {
                                        AnnualReportScreen(
                                            state = state,
                                            onBack = { currentDestination = AppDestination.DASHBOARD },
                                            onShiftYear = viewModel::shiftReportYear,
                                            onExportCsv = {
                                                ReportExporter.exportAnnualCsv(
                                                    context = context,
                                                    report = state.annualReport,
                                                    accountsById = state.accountsById,
                                                    categoriesById = state.categoriesById,
                                                    tagsById = state.tagsById
                                                ).onFailure {
                                                    viewModel.notifyMessage("Impossible d'exporter le CSV : ${it.localizedMessage}")
                                                }
                                            },
                                            onShareSummary = {
                                                ReportExporter.shareExecutiveSummary(
                                                    context = context,
                                                    report = state.annualReport
                                                ).onFailure {
                                                    viewModel.notifyMessage("Impossible de partager le résumé.")
                                                }
                                            }
                                        )
                                    }

                                    AppDestination.MANAGEMENT -> {
                                        ManagementScreen(
                                            state = state,
                                            onBack = { currentDestination = AppDestination.DASHBOARD },
                                            onSaveCategory = viewModel::saveCategory,
                                            onDeleteCategory = viewModel::deleteCategory,
                                            onSaveTag = viewModel::saveTag,
                                            onDeleteTag = viewModel::deleteTag,
                                            onSaveAccount = { id, name, type, initialBal, colorHex, iconKey, done ->
                                                viewModel.saveAccount(
                                                    id = id,
                                                    name = name,
                                                    type = type,
                                                    initialBalanceXof = initialBal,
                                                    colorHex = colorHex,
                                                    iconKey = iconKey,
                                                    onComplete = done
                                                )
                                            },
                                            onDeleteAccount = viewModel::deleteAccount,
                                            onSaveRecurringRule = { id, title, type, amt, accId, catId, freq, nextDue, active, done ->
                                                viewModel.saveRecurringRule(
                                                    id = id,
                                                    title = title,
                                                    type = type,
                                                    amountXof = amt,
                                                    accountId = accId,
                                                    categoryId = catId,
                                                    tagIds = emptyList(),
                                                    note = null,
                                                    frequency = freq,
                                                    nextDueEpochDay = nextDue,
                                                    active = active,
                                                    onComplete = done
                                                )
                                            },
                                            onToggleRecurringRule = viewModel::toggleRecurringRule,
                                            onExecuteRecurringRule = viewModel::executeRecurringRule,
                                            onDeleteRecurringRule = viewModel::deleteRecurringRule
                                        )
                                    }
                                }

                                if (showTransactionSheet) {
                                    TransactionEditorSheet(
                                        existing = editingTransaction,
                                        accounts = state.accounts,
                                        categories = state.categories,
                                        tags = state.tags,
                                        onDismiss = { showTransactionSheet = false },
                                        onCreateQuickTag = { tagName, colorHex, onCreated ->
                                            viewModel.saveTag(null, tagName, colorHex, onCreated)
                                        },
                                        onSave = { id, type, amount, title, note, accId, toAccId, catId, tagIds, dateEpoch ->
                                            viewModel.saveTransaction(
                                                id = id,
                                                type = type,
                                                amountXof = amount,
                                                title = title,
                                                note = note,
                                                accountId = accId,
                                                toAccountId = toAccId,
                                                categoryId = catId,
                                                tagIds = tagIds,
                                                dateEpochDay = dateEpoch,
                                                onComplete = { showTransactionSheet = false }
                                            )
                                        },
                                        onDelete = editingTransaction?.let { tx ->
                                            { txId ->
                                                viewModel.deleteTransaction(txId)
                                                showTransactionSheet = false
                                            }
                                        }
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
