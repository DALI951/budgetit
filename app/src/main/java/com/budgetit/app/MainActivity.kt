package com.budgetit.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.budgetit.app.data.db.TransactionEntity
import com.budgetit.app.data.model.TransactionType
import com.budgetit.app.ui.MainViewModel
import com.budgetit.app.ui.components.FloatingBottomNavBar
import com.budgetit.app.ui.screens.AccountsScreen
import com.budgetit.app.ui.screens.AddEditTransactionScreen
import com.budgetit.app.ui.screens.AnalyticsScreen
import com.budgetit.app.ui.screens.AppLockGateScreen
import com.budgetit.app.ui.screens.AppLockSettingsScreen
import com.budgetit.app.ui.screens.BudgetsScreen
import com.budgetit.app.ui.screens.CategoriesScreen
import com.budgetit.app.ui.screens.DashboardScreen
import com.budgetit.app.ui.screens.GeneralSettingsScreen
import com.budgetit.app.ui.screens.PreferencesScreen
import com.budgetit.app.ui.screens.ProfileSwitcherSheet
import com.budgetit.app.ui.screens.RecurringScreen
import com.budgetit.app.ui.screens.RemindersScreen
import com.budgetit.app.ui.screens.TagsScreen
import com.budgetit.app.ui.screens.TemplatesScreen
import com.budgetit.app.ui.screens.TransactionsScreen
import com.budgetit.app.ui.screens.UpdateAvailableDialog
import com.budgetit.app.ui.screens.WidgetsScreen
import com.budgetit.app.ui.theme.BudgetColors
import com.budgetit.app.ui.theme.BudgetItTheme
import kotlinx.coroutines.launch
import java.io.File

private enum class SubRoute {
    NONE,
    ACCOUNTS,
    BUDGETS,
    CATEGORIES,
    TAGS,
    TEMPLATES,
    RECURRING,
    GENERAL_SETTINGS,
    WIDGETS,
    REMINDERS,
    APP_LOCK
}

class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            BudgetItTheme {
                BudgetItRoot(
                    viewModel = viewModel,
                    onRequestBiometric = { promptBiometricUnlock() },
                    onShareUri = { uri, mime -> shareFileUri(uri, mime) },
                    onInstallApk = { file -> installApkFile(file) }
                )
            }
        }
    }

    private fun promptBiometricUnlock() {
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    viewModel.unlockApp()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock BudgetIt")
            .setSubtitle("Verify your identity to access your finances")
            .setNegativeButtonText("Use PIN")
            .build()
        runCatching { prompt.authenticate(info) }
    }

    private fun shareFileUri(uri: Uri, mimeType: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "Share BudgetIt Export"))
    }

    private fun installApkFile(file: File) {
        if (!packageManager.canRequestPackageInstalls()) {
            Toast.makeText(
                this,
                "Allow 'Install unknown apps' for BudgetIt, then tap Update again.",
                Toast.LENGTH_LONG
            ).show()
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:$packageName")
            )
            startActivity(settingsIntent)
            return
        }
        val intent = viewModel.updateManager.buildInstallIntent(file)
        startActivity(intent)
    }
}

@Composable
private fun BudgetItRoot(
    viewModel: MainViewModel,
    onRequestBiometric: () -> Unit,
    onShareUri: (Uri, String) -> Unit,
    onInstallApk: (File) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    // Toast handler
    LaunchedEffect(toastMsg) {
        toastMsg?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    // SAF Backup Export / Import launchers
    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.buildBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                }.onSuccess { viewModel.showToast("Backup saved successfully") }
                    .onFailure { viewModel.showToast("Backup failed: ${it.message}") }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                }.onSuccess { raw ->
                    if (raw.isNotBlank()) viewModel.restoreBackupJson(raw)
                }.onFailure { viewModel.showToast("Read failed: ${it.message}") }
            }
        }
    }

    // App Lock Gate
    val lockActive = state.prefs.appLockEnabled && state.prefs.pinHash.isNotBlank() && !isUnlocked
    if (lockActive) {
        LaunchedEffect(state.prefs.biometricEnabled) {
            if (state.prefs.biometricEnabled) onRequestBiometric()
        }
        AppLockGateScreen(
            expectedPinHash = state.prefs.pinHash,
            biometricEnabled = state.prefs.biometricEnabled,
            onRequestBiometric = onRequestBiometric,
            onUnlocked = { viewModel.unlockApp() }
        )
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var subRoute by remember { mutableStateOf(SubRoute.NONE) }
    var showProfileSheet by remember { mutableStateOf(false) }

    // Add / Edit Transaction Modal State
    var showAddTxModal by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var initialTxType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var initialTxTimestamp by remember { mutableStateOf<Long?>(null) }

    // Deep-link filters for Transactions tab
    var txInitialSearch by remember { mutableStateOf(false) }
    var txInitialCategory by remember { mutableStateOf<Long?>(null) }

    fun openAddTx(type: TransactionType = TransactionType.EXPENSE, ts: Long? = null, edit: TransactionEntity? = null) {
        editingTx = edit
        initialTxType = edit?.type ?: type
        initialTxTimestamp = ts
        showAddTxModal = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BudgetColors.Background)
    ) {
        if (showAddTxModal) {
            AddEditTransactionScreen(
                state = state,
                editingTransaction = editingTx,
                initialType = initialTxType,
                initialTimestamp = initialTxTimestamp,
                onSave = { tx ->
                    viewModel.saveTransaction(tx)
                    showAddTxModal = false
                    editingTx = null
                },
                onDelete = { tx ->
                    viewModel.deleteTransaction(tx)
                    showAddTxModal = false
                    editingTx = null
                },
                onQuickCreateAccount = { name, type ->
                    viewModel.saveAccount(name = name, type = type, initialBalance = 0.0, iconKey = "bank", colorHex = 0xFF4C9AFFL)
                },
                onQuickCreateCategory = { name, catType ->
                    viewModel.saveCategory(name = name, type = catType, iconKey = "other", colorHex = 0xFFF4F06BL)
                },
                onCancel = {
                    showAddTxModal = false
                    editingTx = null
                }
            )
        } else if (subRoute != SubRoute.NONE) {
            when (subRoute) {
                SubRoute.ACCOUNTS -> AccountsScreen(
                    state = state,
                    onBack = { subRoute = SubRoute.NONE },
                    onQuickTransfer = { openAddTx(TransactionType.TRANSFER) },
                    onSaveAccount = { id, name, type, initBal, iconKey, color ->
                        viewModel.saveAccount(id, name, type, initBal, iconKey, color)
                    },
                    onDeleteAccount = { viewModel.deleteAccount(it) }
                )
                SubRoute.BUDGETS -> BudgetsScreen(
                    state = state,
                    onBack = { subRoute = SubRoute.NONE },
                    onSaveBudget = { id, name, catId, limit, period ->
                        viewModel.saveBudget(id, name, catId, limit, period)
                    },
                    onDeleteBudget = { viewModel.deleteBudget(it) }
                )
                SubRoute.CATEGORIES -> CategoriesScreen(
                    state = state,
                    onBack = { subRoute = SubRoute.NONE },
                    onSaveCategory = { id, name, type, parentId, iconKey, color ->
                        viewModel.saveCategory(id, name, type, parentId, iconKey, color)
                    },
                    onDeleteCategory = { viewModel.deleteCategory(it) }
                )
                SubRoute.TAGS -> TagsScreen(
                    state = state,
                    onBack = { subRoute = SubRoute.NONE },
                    onSaveTag = { id, name, color -> viewModel.saveTag(id, name, color) },
                    onDeleteTag = { viewModel.deleteTag(it) }
                )
                SubRoute.TEMPLATES -> TemplatesScreen(
                    state = state,
                    onBack = { subRoute = SubRoute.NONE },
                    onSaveTemplate = { viewModel.saveTemplate(it) },
                    onDeleteTemplate = { viewModel.deleteTemplate(it) },
                    onApplyTemplate = { viewModel.applyTemplateNow(it) }
                )
                SubRoute.RECURRING -> RecurringScreen(
                    state = state,
                    onBack = { subRoute = SubRoute.NONE },
                    onSaveRecurring = { viewModel.saveRecurring(it) },
                    onDeleteRecurring = { viewModel.deleteRecurring(it) },
                    onLogNow = { viewModel.logRecurringNow(it) }
                )
                SubRoute.GENERAL_SETTINGS -> GeneralSettingsScreen(
                    state = state,
                    updateState = updateState,
                    onBack = { subRoute = SubRoute.NONE },
                    onChangeCurrency = { viewModel.updateProfileCurrency(it) },
                    onSetWeekStartsMonday = { viewModel.setWeekStartsMonday(it) },
                    onSetHideBalances = { viewModel.setHideBalances(it) },
                    onExportJsonBackup = {
                        exportBackupLauncher.launch("BudgetIt_backup_${System.currentTimeMillis()}.json")
                    },
                    onImportJsonBackup = {
                        importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    onExportPdf = {
                        viewModel.exportPdf("All Time", state.transactions) { uri ->
                            onShareUri(uri, "application/pdf")
                        }
                    },
                    onExportCsv = {
                        viewModel.exportCsv { uri -> onShareUri(uri, "text/csv") }
                    },
                    onCheckUpdates = { viewModel.checkForUpdates(silent = false) }
                )
                SubRoute.WIDGETS -> WidgetsScreen(
                    onBack = { subRoute = SubRoute.NONE },
                    onMessage = { viewModel.showToast(it) }
                )
                SubRoute.REMINDERS -> RemindersScreen(
                    state = state,
                    onBack = { subRoute = SubRoute.NONE },
                    onSaveReminder = { en, h, m -> viewModel.setReminders(en, h, m) }
                )
                SubRoute.APP_LOCK -> AppLockSettingsScreen(
                    state = state,
                    onBack = { subRoute = SubRoute.NONE },
                    onSetAppLock = { en, pin, bio -> viewModel.setAppLock(en, pin, bio) },
                    onSetBiometric = { viewModel.setBiometricEnabled(it) }
                )
                SubRoute.NONE -> Unit
            }
        } else {
            // Top-level 4-tab shell
            when (selectedTab) {
                0 -> DashboardScreen(
                    state = state,
                    onOpenProfileSwitcher = { showProfileSheet = true },
                    onOpenSearch = {
                        txInitialSearch = true
                        selectedTab = 1
                    },
                    onToggleHideBalances = { viewModel.setHideBalances(!state.prefs.hideBalances) },
                    onQuickAdd = { type, ts -> openAddTx(type, ts) },
                    onEditTransaction = { tx -> openAddTx(edit = tx) },
                    onOpenBudgets = { subRoute = SubRoute.BUDGETS },
                    onOpenCategoryFilter = { catId ->
                        txInitialCategory = catId
                        selectedTab = 1
                    },
                    onOpenRecurring = { subRoute = SubRoute.RECURRING },
                    onLogRecurring = { viewModel.logRecurringNow(it) },
                    onOpenTemplates = { subRoute = SubRoute.TEMPLATES },
                    onSaveDashboardLayout = { order, hidden -> viewModel.saveDashboardLayout(order, hidden) }
                )
                1 -> TransactionsScreen(
                    state = state,
                    initialSearchOpen = txInitialSearch,
                    initialCategoryFilterId = txInitialCategory,
                    onClearInitialArgs = {
                        txInitialSearch = false
                        txInitialCategory = null
                    },
                    onEditTransaction = { tx -> openAddTx(edit = tx) }
                )
                2 -> AnalyticsScreen(
                    state = state,
                    onExportPdf = { periodLabel, txs ->
                        viewModel.exportPdf(periodLabel, txs) { uri ->
                            onShareUri(uri, "application/pdf")
                        }
                    },
                    onEditTransaction = { tx -> openAddTx(edit = tx) }
                )
                3 -> PreferencesScreen(
                    state = state,
                    hasUpdateAvailable = updateState.availableUpdate != null,
                    onOpenProfileSwitcher = { showProfileSheet = true },
                    onOpenAccounts = { subRoute = SubRoute.ACCOUNTS },
                    onOpenBudgets = { subRoute = SubRoute.BUDGETS },
                    onOpenCategories = { subRoute = SubRoute.CATEGORIES },
                    onOpenTags = { subRoute = SubRoute.TAGS },
                    onOpenTemplates = { subRoute = SubRoute.TEMPLATES },
                    onOpenRecurring = { subRoute = SubRoute.RECURRING },
                    onOpenGeneralSettings = { subRoute = SubRoute.GENERAL_SETTINGS },
                    onOpenWidgets = { subRoute = SubRoute.WIDGETS },
                    onOpenReminders = { subRoute = SubRoute.REMINDERS },
                    onOpenAppLock = { subRoute = SubRoute.APP_LOCK },
                    onCheckUpdates = { viewModel.checkForUpdates(silent = false) }
                )
            }

            // Floating bottom pill nav + yellow '+' FAB
            FloatingBottomNavBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                onAddClick = { openAddTx(TransactionType.EXPENSE) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (showProfileSheet) {
        ProfileSwitcherSheet(
            profiles = state.profiles,
            activeProfileId = state.activeProfile.id,
            onSelect = { viewModel.switchProfile(it) },
            onCreate = { name, cur, color -> viewModel.createProfile(name, cur, color) },
            onDelete = { viewModel.deleteProfile(it) },
            onDismiss = { showProfileSheet = false }
        )
    }

    if (updateState.availableUpdate != null) {
        UpdateAvailableDialog(
            updateState = updateState,
            onDownloadAndInstall = {
                viewModel.downloadAndInstallUpdate { apkFile -> onInstallApk(apkFile) }
            },
            onDismiss = { skip -> viewModel.dismissUpdateDialog(skip) }
        )
    }
}
