package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.BudgetRepository
import com.example.data.model.BudgetTransaction
import com.example.data.model.TransactionType
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.components.KorosiliSkeletonScreen
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.onboarding.SplashScreen
import com.example.ui.screens.AnnualReportScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ManagementScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.security.PinLockMode
import com.example.ui.security.PinLockScreen
import com.example.ui.sheets.AccountEditorDialog
import com.example.ui.sheets.TransactionEditorSheet
import com.example.ui.theme.DarkOrangePrimary
import com.example.ui.theme.KoraBudgetTheme
import com.example.ui.theme.PureWhiteSurface
import com.example.util.KorosiliPreferences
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
            val context = LocalContext.current
            val preferences = remember(context) { KorosiliPreferences(context) }
            var darkModeEnabled by remember { mutableStateOf(preferences.isDarkModeEnabled()) }

            KoraBudgetTheme(darkTheme = darkModeEnabled) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppContent(
                        preferences = preferences,
                        darkModeEnabled = darkModeEnabled,
                        onSetDarkMode = { enabled ->
                            darkModeEnabled = enabled
                            preferences.setDarkModeEnabled(enabled)
                        }
                    )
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

@Composable
fun AppContent(
    preferences: KorosiliPreferences,
    darkModeEnabled: Boolean,
    onSetDarkMode: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val biometricAvailable = remember(context) { KorosiliPreferences.isBiometricHardwareAvailable(context) }

    var showSplash by remember { mutableStateOf(true) }
    var showOnboarding by remember { mutableStateOf(!preferences.isOnboardingCompleted()) }
    var isPinUnlocked by remember { mutableStateOf(!preferences.isPinLockEnabled()) }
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
                    preferences.setOnboardingCompleted(true)
                    showOnboarding = false
                }
            )
        }

        currentUser == null -> {
            AuthScreen(
                onAuthSuccess = {
                    isPinUnlocked = true
                    currentUser = Firebase.auth.currentUser
                }
            )
        }

        preferences.isPinLockEnabled() && !isPinUnlocked -> {
            PinLockScreen(
                mode = PinLockMode.UNLOCK,
                canUseBiometric = biometricAvailable && preferences.isBiometricUnlockEnabled(),
                onVerifyPin = { candidate -> preferences.verifyPin(candidate) },
                onUnlocked = { isPinUnlocked = true },
                onForgotPinSignOut = {
                    preferences.clearPin()
                    isPinUnlocked = true
                    signOutUser(credentialManager = credentialManager, scope = scope)
                }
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
                    preferences = preferences,
                    darkModeEnabled = darkModeEnabled,
                    onSetDarkMode = onSetDarkMode,
                    biometricAvailable = biometricAvailable,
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
    preferences: KorosiliPreferences,
    darkModeEnabled: Boolean,
    onSetDarkMode: (Boolean) -> Unit,
    biometricAvailable: Boolean,
    onReplayOnboarding: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: BudgetViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                BudgetViewModel(
                    repository = BudgetRepository(context.applicationContext),
                    preferences = preferences
                )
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
    var isPinEnabled by remember { mutableStateOf(preferences.isPinLockEnabled()) }
    var isBiometricEnabled by remember { mutableStateOf(preferences.isBiometricUnlockEnabled()) }
    var pinFlowMode by remember { mutableStateOf<PinLockMode?>(null) }

    var showTransactionSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<BudgetTransaction?>(null) }
    var pendingTxInitialType by remember { mutableStateOf<TransactionType?>(null) }
    var pendingTxFromAccountId by remember { mutableStateOf<String?>(null) }
    var showQuickAccountDialog by remember { mutableStateOf(false) }

    if (pinFlowMode != null) {
        PinLockScreen(
            mode = pinFlowMode!!,
            canUseBiometric = false,
            onVerifyPin = { candidate -> preferences.verifyPin(candidate) },
            onPinCreated = { newPin ->
                preferences.savePin(newPin)
                isPinEnabled = true
                if (biometricAvailable) {
                    preferences.setBiometricUnlockEnabled(true)
                    isBiometricEnabled = true
                }
                pinFlowMode = null
                viewModel.notifyMessage("Verrouillage PIN activé")
            },
            onUnlocked = {
                preferences.clearPin()
                isPinEnabled = false
                isBiometricEnabled = false
                pinFlowMode = null
                viewModel.notifyMessage("Verrouillage PIN désactivé")
            },
            onCancel = { pinFlowMode = null }
        )
        return
    }

    if (showQuickAccountDialog) {
        AccountEditorDialog(
            existing = null,
            onDismiss = { showQuickAccountDialog = false },
            onSave = { id, name, type, initialBal, colorHex, iconKey, isVault, savingsGoal ->
                viewModel.saveAccount(
                    id = id,
                    name = name,
                    type = type,
                    initialBalanceXof = initialBal,
                    colorHex = colorHex,
                    iconKey = iconKey,
                    isVault = isVault,
                    savingsGoalXof = savingsGoal,
                    onComplete = { showQuickAccountDialog = false }
                )
            }
        )
    }

    val onSignOut: () -> Unit = {
        showSettings = false
        signOutUser(credentialManager = credentialManager, scope = scope)
    }

    val openNewTransaction = {
        editingTransaction = null
        pendingTxInitialType = null
        pendingTxFromAccountId = null
        showTransactionSheet = true
    }

    val openQuickTransfer: (String?) -> Unit = { fromAccountId ->
        editingTransaction = null
        pendingTxInitialType = TransactionType.TRANSFER
        pendingTxFromAccountId = fromAccountId
        showTransactionSheet = true
    }

    val openEditTransaction: (BudgetTransaction) -> Unit = { tx ->
        editingTransaction = tx
        pendingTxInitialType = null
        pendingTxFromAccountId = null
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
                    KorosiliIntegratedBottomBar(
                        currentDestination = currentDestination,
                        onSelectDestination = { currentDestination = it },
                        onCenterAddClick = openNewTransaction
                    )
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
                        containerColor = MaterialTheme.colorScheme.surface,
                        header = {
                            FloatingActionButton(
                                onClick = openNewTransaction,
                                shape = RoundedCornerShape(14.dp),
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
                                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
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
                            darkModeEnabled = darkModeEnabled,
                            isPinEnabled = isPinEnabled,
                            isBiometricAvailable = biometricAvailable,
                            isBiometricEnabled = isBiometricEnabled,
                            isDeletingAccount = isDeletingAccount,
                            onBack = { showSettings = false },
                            onSetHideBalances = viewModel::setHideBalances,
                            onSetDarkMode = onSetDarkMode,
                            onTogglePinLock = { enable ->
                                pinFlowMode = if (enable) {
                                    PinLockMode.CREATE_PIN
                                } else {
                                    PinLockMode.VERIFY_TO_DISABLE
                                }
                            },
                            onToggleBiometric = { enable ->
                                preferences.setBiometricUnlockEnabled(enable)
                                isBiometricEnabled = preferences.isBiometricUnlockEnabled()
                            },
                            onReplayOnboarding = {
                                showSettings = false
                                onReplayOnboarding()
                            },
                            onSignOut = onSignOut,
                            onConfirmDeleteAccount = {
                                viewModel.deleteUserAccountPermanently(
                                    onSuccess = {
                                        preferences.clearPin()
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
                                KorosiliSkeletonScreen()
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
                                Crossfade(
                                    targetState = currentDestination,
                                    animationSpec = tween(durationMillis = 190),
                                    label = "korosili_destination_crossfade"
                                ) { destination ->
                                    when (destination) {
                                        AppDestination.DASHBOARD -> {
                                            DashboardScreen(
                                                state = state,
                                                onSetPeriodMode = viewModel::setDashboardPeriodMode,
                                                onShiftPeriod = viewModel::shiftDashboardPeriod,
                                                onToggleAccount = viewModel::toggleDashboardAccount,
                                                onSelectAllAccounts = viewModel::selectAllDashboardAccounts,
                                                onSelectDailyAccountsOnly = {
                                                    viewModel.selectDailyNonVaultAccounts(state.accounts)
                                                },
                                                onQuickTransfer = { openQuickTransfer(null) },
                                                onCreateAccount = { showQuickAccountDialog = true },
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
                                                onEditTransaction = openEditTransaction,
                                                onDeleteTransaction = viewModel::deleteTransaction,
                                                onDuplicateTransaction = viewModel::duplicateTransaction
                                            )
                                        }

                                        AppDestination.ANNUAL_REPORT -> {
                                            AnnualReportScreen(
                                                state = state,
                                                onBack = { currentDestination = AppDestination.DASHBOARD },
                                                onShiftYear = viewModel::shiftReportYear,
                                                onExportPdf = {
                                                    ReportExporter.exportAnnualPdf(
                                                        context = context,
                                                        report = state.annualReport,
                                                        userDisplayName = userDisplayName
                                                    ).onFailure {
                                                        viewModel.notifyMessage("Impossible d'exporter le PDF : ${it.localizedMessage}")
                                                    }
                                                },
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
                                                onSaveAccount = { id, name, type, initialBal, colorHex, iconKey, isVault, savingsGoal, done ->
                                                    viewModel.saveAccount(
                                                        id = id,
                                                        name = name,
                                                        type = type,
                                                        initialBalanceXof = initialBal,
                                                        colorHex = colorHex,
                                                        iconKey = iconKey,
                                                        isVault = isVault,
                                                        savingsGoalXof = savingsGoal,
                                                        onComplete = done
                                                    )
                                                },
                                                onAdjustAccountBalance = { acc, currentBal, targetBal, done ->
                                                    viewModel.adjustAccountBalance(
                                                        account = acc,
                                                        currentLiveBalanceXof = currentBal,
                                                        targetBalanceXof = targetBal,
                                                        onComplete = done
                                                    )
                                                },
                                                onTransferFromAccount = { fromAccId ->
                                                    openQuickTransfer(fromAccId)
                                                },
                                                onEditTransaction = openEditTransaction,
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
                                }

                                if (showTransactionSheet) {
                                    TransactionEditorSheet(
                                        existing = editingTransaction,
                                        accounts = state.accounts,
                                        categories = state.categories,
                                        tags = state.tags,
                                        recentTransactions = state.transactions,
                                        defaultAccountId = preferences.getLastAccountId(),
                                        defaultExpenseCategoryId = preferences.getLastExpenseCategoryId(),
                                        defaultIncomeCategoryId = preferences.getLastIncomeCategoryId(),
                                        initialType = pendingTxInitialType,
                                        initialFromAccountId = pendingTxFromAccountId,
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

/**
 * Refined flat Swiss Fintech Bottom Navigation Bar with an integrated centered Dark Orange '+' button.
 * Keeps all 4 tabs balanced (2 left, 2 right) and prevents any floating FAB from overlapping cards.
 */
@Composable
private fun KorosiliIntegratedBottomBar(
    currentDestination: AppDestination,
    onSelectDestination: (AppDestination) -> Unit,
    onCenterAddClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                thickness = 1.dp
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                BottomNavTabSlot(
                    destination = AppDestination.DASHBOARD,
                    selected = currentDestination == AppDestination.DASHBOARD,
                    onClick = { onSelectDestination(AppDestination.DASHBOARD) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavTabSlot(
                    destination = AppDestination.TRANSACTIONS,
                    selected = currentDestination == AppDestination.TRANSACTIONS,
                    onClick = { onSelectDestination(AppDestination.TRANSACTIONS) },
                    modifier = Modifier.weight(1f)
                )

                // Centered Integrated Dark Orange '+' Action Button (48.dp+ touch target)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Surface(
                        color = DarkOrangePrimary,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(width = 54.dp, height = 46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onCenterAddClick)
                            .testTag("fab_add_transaction")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.action_add_transaction),
                                tint = PureWhiteSurface,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                BottomNavTabSlot(
                    destination = AppDestination.ANNUAL_REPORT,
                    selected = currentDestination == AppDestination.ANNUAL_REPORT,
                    onClick = { onSelectDestination(AppDestination.ANNUAL_REPORT) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavTabSlot(
                    destination = AppDestination.MANAGEMENT,
                    selected = currentDestination == AppDestination.MANAGEMENT,
                    onClick = { onSelectDestination(AppDestination.MANAGEMENT) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BottomNavTabSlot(
    destination: AppDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconColor = if (selected) DarkOrangePrimary else MaterialTheme.colorScheme.onSurfaceVariant
    val labelColor = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag(destination.tag)
    ) {
        Icon(
            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
            contentDescription = stringResource(destination.labelRes),
            tint = iconColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = stringResource(destination.labelRes),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
