package com.budgetit.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.budgetit.app.BudgetItApplication
import com.budgetit.app.data.db.AccountEntity
import com.budgetit.app.data.db.BudgetEntity
import com.budgetit.app.data.db.CategoryEntity
import com.budgetit.app.data.db.ProfileEntity
import com.budgetit.app.data.db.RecurringTransactionEntity
import com.budgetit.app.data.db.TagEntity
import com.budgetit.app.data.db.TemplateEntity
import com.budgetit.app.data.db.TransactionEntity
import com.budgetit.app.data.model.AccountType
import com.budgetit.app.data.model.BudgetPeriod
import com.budgetit.app.data.model.CategoryType
import com.budgetit.app.data.model.Currencies
import com.budgetit.app.data.model.DashboardSection
import com.budgetit.app.data.model.RecurringFrequency
import com.budgetit.app.data.model.TransactionType
import com.budgetit.app.data.prefs.AppPrefsState
import com.budgetit.app.export.ReportExporter
import com.budgetit.app.update.UpdateCheckResult
import com.budgetit.app.update.UpdateInfo
import com.budgetit.app.widget.refreshBudgetWidgets
import com.budgetit.app.worker.ReminderScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class UpdateUiState(
    val checking: Boolean = false,
    val availableUpdate: UpdateInfo? = null,
    val downloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedApk: File? = null,
    val statusMessage: String? = null
)

data class BudgetUiState(
    val initialized: Boolean = false,
    val profiles: List<ProfileEntity> = emptyList(),
    val activeProfile: ProfileEntity = ProfileEntity(id = 1, name = "Personal", initial = "P"),
    val accounts: List<AccountEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val tags: List<TagEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val templates: List<TemplateEntity> = emptyList(),
    val recurring: List<RecurringTransactionEntity> = emptyList(),
    val prefs: AppPrefsState = AppPrefsState()
) {
    val accountMap: Map<Long, AccountEntity> get() = accounts.associateBy { it.id }
    val categoryMap: Map<Long, CategoryEntity> get() = categories.associateBy { it.id }
    val tagMap: Map<Long, TagEntity> get() = tags.associateBy { it.id }

    fun accountBalance(account: AccountEntity): Double {
        var bal = account.initialBalance
        for (tx in transactions) {
            when (tx.type) {
                TransactionType.INCOME -> if (tx.accountId == account.id) bal += tx.amount
                TransactionType.EXPENSE -> if (tx.accountId == account.id) bal -= tx.amount
                TransactionType.TRANSFER -> {
                    if (tx.accountId == account.id) bal -= tx.amount
                    if (tx.toAccountId == account.id) bal += tx.amount
                }
            }
        }
        return bal
    }

    val totalAccountsBalance: Double get() = accounts.sumOf { accountBalance(it) }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as BudgetItApplication
    val repo = app.repository
    val updateManager = app.updateManager

    private val _updateState = MutableStateFlow(UpdateUiState())
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    val uiState: StateFlow<BudgetUiState> = combine(
        repo.observeProfiles(),
        repo.prefs.stateFlow
    ) { profiles, prefs ->
        val active = profiles.firstOrNull { it.id == prefs.activeProfileId }
            ?: profiles.firstOrNull()
            ?: ProfileEntity(id = 1, name = "Personal", initial = "P")
        Triple(profiles, active, prefs)
    }.flatMapLatest { (profiles, active, prefs) ->
        val pid = active.id
        combine(
            combine(
                repo.observeAccounts(pid),
                repo.observeCategories(pid),
                repo.observeTags(pid),
                repo.observeTransactions(pid)
            ) { a, c, t, tx -> Quad(a, c, t, tx) },
            combine(
                repo.observeBudgets(pid),
                repo.observeTemplates(pid),
                repo.observeRecurring(pid)
            ) { b, tpl, rec -> Triple(b, tpl, rec) }
        ) { first, second ->
            BudgetUiState(
                initialized = profiles.isNotEmpty(),
                profiles = profiles,
                activeProfile = active,
                accounts = first.first,
                categories = first.second,
                tags = first.third,
                transactions = first.fourth,
                budgets = second.first,
                templates = second.second,
                recurring = second.third,
                prefs = prefs
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BudgetUiState())

    init {
        viewModelScope.launch {
            repo.ensureInitialized()
            repo.processDueRecurringTransactions()
            checkForUpdates(silent = true)
        }
    }

    fun unlockApp() {
        _isUnlocked.value = true
    }

    fun lockApp() {
        val prefs = uiState.value.prefs
        val hasLockMethod = prefs.appLockEnabled && (prefs.biometricEnabled || prefs.pinHash.isNotBlank())
        if (hasLockMethod) {
            _isUnlocked.value = false
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    // --- Profiles ---
    fun switchProfile(profileId: Long) = viewModelScope.launch {
        repo.prefs.setActiveProfileId(profileId)
        refreshBudgetWidgets(app)
    }

    fun createProfile(name: String, currencyCode: String, accentHex: Long) = viewModelScope.launch {
        val info = Currencies.byCode(currencyCode)
        val id = repo.createProfile(name, info.code, info.symbol, accentHex)
        repo.prefs.setActiveProfileId(id)
        showToast("Profile \"$name\" created")
    }

    fun updateProfileCurrency(currencyCode: String) = viewModelScope.launch {
        val active = uiState.value.activeProfile
        val info = Currencies.byCode(currencyCode)
        repo.updateProfile(active.copy(currencyCode = info.code, currencySymbol = info.symbol))
        refreshBudgetWidgets(app)
        showToast("Currency updated to ${info.code} (${info.symbol})")
    }

    fun renameProfile(profile: ProfileEntity, newName: String) = viewModelScope.launch {
        val trimmed = newName.trim().ifEmpty { return@launch }
        repo.updateProfile(profile.copy(name = trimmed, initial = trimmed.first().uppercaseChar().toString()))
    }

    fun deleteProfile(profile: ProfileEntity) = viewModelScope.launch {
        if (uiState.value.profiles.size <= 1) {
            showToast("At least one profile is required")
            return@launch
        }
        repo.deleteProfile(profile)
        showToast("Profile deleted")
    }

    // --- Accounts ---
    fun saveAccount(
        id: Long = 0,
        name: String,
        type: AccountType,
        initialBalance: Double,
        iconKey: String,
        colorHex: Long
    ) = viewModelScope.launch {
        val pid = uiState.value.activeProfile.id
        repo.saveAccount(
            AccountEntity(
                id = id,
                profileId = pid,
                name = name.trim().ifEmpty { "Account" },
                type = type,
                initialBalance = initialBalance,
                iconKey = iconKey,
                colorHex = colorHex
            )
        )
        refreshBudgetWidgets(app)
    }

    fun deleteAccount(account: AccountEntity) = viewModelScope.launch {
        if (uiState.value.accounts.size <= 1) {
            showToast("Keep at least one account")
            return@launch
        }
        repo.deleteAccount(account)
        refreshBudgetWidgets(app)
    }

    // --- Categories & Subcategories ---
    fun saveCategory(
        id: Long = 0,
        name: String,
        type: CategoryType,
        parentId: Long? = null,
        iconKey: String,
        colorHex: Long
    ) = viewModelScope.launch {
        val pid = uiState.value.activeProfile.id
        repo.saveCategory(
            CategoryEntity(
                id = id,
                profileId = pid,
                name = name.trim().ifEmpty { "Category" },
                type = type,
                parentId = parentId,
                iconKey = iconKey,
                colorHex = colorHex,
                sortOrder = uiState.value.categories.size + 1
            )
        )
    }

    fun deleteCategory(category: CategoryEntity) = viewModelScope.launch {
        repo.deleteCategory(category)
    }

    // --- Tags ---
    fun saveTag(id: Long = 0, name: String, colorHex: Long) = viewModelScope.launch {
        val pid = uiState.value.activeProfile.id
        repo.saveTag(TagEntity(id = id, profileId = pid, name = name.trim().ifEmpty { "Tag" }, colorHex = colorHex))
    }

    fun deleteTag(tag: TagEntity) = viewModelScope.launch {
        repo.deleteTag(tag)
    }

    // --- Transactions ---
    fun saveTransaction(tx: TransactionEntity) = viewModelScope.launch {
        repo.saveTransaction(tx.copy(profileId = uiState.value.activeProfile.id))
        refreshBudgetWidgets(app)
    }

    fun deleteTransaction(tx: TransactionEntity) = viewModelScope.launch {
        repo.deleteTransaction(tx)
        refreshBudgetWidgets(app)
    }

    // --- Budgets ---
    fun saveBudget(
        id: Long = 0,
        name: String,
        categoryId: Long?,
        limit: Double,
        period: BudgetPeriod,
        alertPercent: Int = 80
    ) = viewModelScope.launch {
        val pid = uiState.value.activeProfile.id
        repo.saveBudget(
            BudgetEntity(
                id = id,
                profileId = pid,
                name = name.trim().ifEmpty { "Monthly Budget" },
                categoryId = categoryId,
                amountLimit = limit,
                period = period,
                alertThresholdPercent = alertPercent
            )
        )
    }

    fun deleteBudget(budget: BudgetEntity) = viewModelScope.launch {
        repo.deleteBudget(budget)
    }

    // --- Templates ---
    fun saveTemplate(template: TemplateEntity) = viewModelScope.launch {
        repo.saveTemplate(template.copy(profileId = uiState.value.activeProfile.id))
    }

    fun deleteTemplate(template: TemplateEntity) = viewModelScope.launch {
        repo.deleteTemplate(template)
    }

    fun applyTemplateNow(template: TemplateEntity) = viewModelScope.launch {
        repo.saveTransaction(
            TransactionEntity(
                profileId = uiState.value.activeProfile.id,
                type = template.type,
                amount = template.amount,
                accountId = template.accountId,
                toAccountId = template.toAccountId,
                categoryId = template.categoryId,
                subcategoryId = template.subcategoryId,
                merchant = template.merchant.ifBlank { template.name },
                notes = template.notes,
                timestamp = System.currentTimeMillis(),
                tagIds = template.tagIds
            )
        )
        refreshBudgetWidgets(app)
        showToast("Logged \"${template.name}\"")
    }

    // --- Recurring ---
    fun saveRecurring(item: RecurringTransactionEntity) = viewModelScope.launch {
        repo.saveRecurring(item.copy(profileId = uiState.value.activeProfile.id))
    }

    fun deleteRecurring(item: RecurringTransactionEntity) = viewModelScope.launch {
        repo.deleteRecurring(item)
    }

    fun logRecurringNow(item: RecurringTransactionEntity) = viewModelScope.launch {
        repo.logRecurringNow(item)
        refreshBudgetWidgets(app)
        showToast("Logged \"${item.title}\"")
    }

    // --- Preferences ---
    fun saveDashboardLayout(order: List<DashboardSection>, hidden: Set<DashboardSection>) = viewModelScope.launch {
        repo.prefs.setDashboardLayout(order, hidden)
    }

    fun setAppLock(enabled: Boolean, pin: String? = null, biometric: Boolean? = null) = viewModelScope.launch {
        repo.prefs.setAppLock(enabled, pin, biometric)
        if (!enabled) _isUnlocked.value = true
    }

    fun setBiometricEnabled(enabled: Boolean) = viewModelScope.launch {
        repo.prefs.setBiometricEnabled(enabled)
        if (!enabled && uiState.value.prefs.pinHash.isBlank()) {
            repo.prefs.setAppLock(false, null, false)
            _isUnlocked.value = true
        }
    }

    fun clearPinLock() = viewModelScope.launch {
        repo.prefs.clearPin()
    }

    fun setAutoLockDelaySeconds(seconds: Int) = viewModelScope.launch {
        repo.prefs.setAutoLockDelaySeconds(seconds)
    }

    fun setReminders(enabled: Boolean, hour: Int, minute: Int) = viewModelScope.launch {
        repo.prefs.setReminders(enabled, hour, minute)
        ReminderScheduler.scheduleDailyReminder(app, enabled, hour, minute)
        showToast(if (enabled) "Daily reminder set for %02d:%02d".format(hour, minute) else "Reminders turned off")
    }

    fun setWeekStartsMonday(monday: Boolean) = viewModelScope.launch {
        repo.prefs.setWeekStartsMonday(monday)
    }

    fun setHideBalances(hide: Boolean) = viewModelScope.launch {
        repo.prefs.setHideBalances(hide)
    }

    // --- Backup & Export ---
    suspend fun buildBackupJson(): String = repo.exportBackupJson()

    fun restoreBackupJson(raw: String) = viewModelScope.launch {
        val result = repo.importBackupJson(raw)
        result.onSuccess { count ->
            refreshBudgetWidgets(app)
            showToast("Backup restored ($count transactions)")
        }.onFailure { err ->
            showToast("Restore failed: ${err.message}")
        }
    }

    fun exportPdf(
        periodLabel: String,
        filteredTransactions: List<TransactionEntity>,
        onUriReady: (Uri) -> Unit
    ) = viewModelScope.launch {
        val st = uiState.value
        val res = ReportExporter.exportPdfReport(
            context = app,
            profile = st.activeProfile,
            periodLabel = periodLabel,
            transactions = filteredTransactions,
            categories = st.categoryMap,
            accounts = st.accountMap
        )
        res.onSuccess(onUriReady).onFailure { showToast("PDF export failed: ${it.message}") }
    }

    fun exportCsv(onUriReady: (Uri) -> Unit) = viewModelScope.launch {
        val st = uiState.value
        val res = ReportExporter.exportCsv(
            context = app,
            profile = st.activeProfile,
            transactions = st.transactions,
            categories = st.categoryMap,
            accounts = st.accountMap
        )
        res.onSuccess(onUriReady).onFailure { showToast("CSV export failed: ${it.message}") }
    }

    // --- In-App GitHub Releases Auto-Updater ---
    fun checkForUpdates(silent: Boolean = false) = viewModelScope.launch {
        if (!silent) {
            _updateState.update { it.copy(checking = true, statusMessage = null) }
        }
        when (val result = updateManager.checkForUpdates()) {
            is UpdateCheckResult.UpdateAvailable -> {
                val info = result.info
                val cached = updateManager.getCachedApkIfValid(info)
                if (cached != null) {
                    // Already downloaded earlier — show modal directly ready to Install Now!
                    _updateState.update {
                        it.copy(
                            checking = false,
                            availableUpdate = info,
                            downloading = false,
                            downloadProgress = 1f,
                            downloadedApk = cached,
                            statusMessage = "Update ${info.versionTag} is ready to install"
                        )
                    }
                } else {
                    // Auto-download immediately in background and show modal once ready (or while downloading if manual)
                    _updateState.update {
                        it.copy(
                            checking = false,
                            availableUpdate = if (silent) null else info,
                            downloading = true,
                            downloadProgress = 0f,
                            downloadedApk = null,
                            statusMessage = "Downloading ${info.versionTag}..."
                        )
                    }
                    val dlRes = updateManager.downloadApk(info) { p ->
                        _updateState.update { it.copy(downloadProgress = p) }
                    }
                    dlRes.onSuccess { file ->
                        _updateState.update {
                            it.copy(
                                availableUpdate = info,
                                downloading = false,
                                downloadProgress = 1f,
                                downloadedApk = file,
                                statusMessage = "Update ${info.versionTag} is ready to install"
                            )
                        }
                    }.onFailure { err ->
                        _updateState.update {
                            it.copy(
                                availableUpdate = if (silent) null else info,
                                downloading = false,
                                statusMessage = if (silent) null else "Download failed: ${err.message}"
                            )
                        }
                    }
                }
            }
            is UpdateCheckResult.UpToDate -> {
                _updateState.update {
                    it.copy(
                        checking = false,
                        availableUpdate = null,
                        downloading = false,
                        statusMessage = if (silent) null else "You're on the latest version (v${result.currentVersion})"
                    )
                }
            }
            is UpdateCheckResult.Error -> {
                _updateState.update {
                    it.copy(
                        checking = false,
                        downloading = false,
                        statusMessage = if (silent) null else "Update check failed: ${result.message}"
                    )
                }
            }
        }
        repo.prefs.setLastUpdateCheck(System.currentTimeMillis())
    }

    fun dismissUpdateDialog() {
        // Keep downloadedApk cached on disk so user never has to redownload!
        _updateState.update { it.copy(availableUpdate = null) }
    }

    fun installOrDownloadUpdate(onApkReady: (File) -> Unit) = viewModelScope.launch {
        val st = _updateState.value
        val info = st.availableUpdate ?: return@launch
        val cached = st.downloadedApk?.takeIf { it.exists() } ?: updateManager.getCachedApkIfValid(info)
        if (cached != null) {
            onApkReady(cached)
            return@launch
        }
        _updateState.update { it.copy(downloading = true, downloadProgress = 0f, statusMessage = null) }
        val res = updateManager.downloadApk(info) { p ->
            _updateState.update { it.copy(downloadProgress = p) }
        }
        res.onSuccess { file ->
            _updateState.update { it.copy(downloading = false, downloadProgress = 1f, downloadedApk = file) }
            onApkReady(file)
        }.onFailure { err ->
            _updateState.update {
                it.copy(downloading = false, statusMessage = "Download failed: ${err.message}")
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
