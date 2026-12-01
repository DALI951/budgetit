package com.budgetit.app.data.repository

import androidx.room.withTransaction
import com.budgetit.app.data.db.AccountEntity
import com.budgetit.app.data.db.BudgetEntity
import com.budgetit.app.data.db.BudgetItDatabase
import com.budgetit.app.data.db.CategoryEntity
import com.budgetit.app.data.db.DefaultSeeder
import com.budgetit.app.data.db.ProfileEntity
import com.budgetit.app.data.db.RecurringTransactionEntity
import com.budgetit.app.data.db.TagEntity
import com.budgetit.app.data.db.TemplateEntity
import com.budgetit.app.data.db.TransactionEntity
import com.budgetit.app.data.model.AccountType
import com.budgetit.app.data.model.RecurringFrequency
import com.budgetit.app.data.model.TransactionType
import com.budgetit.app.data.prefs.PreferencesManager
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.ZoneId

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val profiles: List<ProfileEntity>,
    val accounts: List<AccountEntity>,
    val categories: List<CategoryEntity>,
    val tags: List<TagEntity>,
    val transactions: List<TransactionEntity>,
    val budgets: List<BudgetEntity>,
    val templates: List<TemplateEntity>,
    val recurring: List<RecurringTransactionEntity>
)

class BudgetRepository(
    private val db: BudgetItDatabase,
    val prefs: PreferencesManager
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun observeProfiles(): Flow<List<ProfileEntity>> = db.profileDao().observeAll()
    fun observeAccounts(profileId: Long): Flow<List<AccountEntity>> = db.accountDao().observeByProfile(profileId)
    fun observeCategories(profileId: Long): Flow<List<CategoryEntity>> = db.categoryDao().observeByProfile(profileId)
    fun observeTags(profileId: Long): Flow<List<TagEntity>> = db.tagDao().observeByProfile(profileId)
    fun observeTransactions(profileId: Long): Flow<List<TransactionEntity>> = db.transactionDao().observeByProfile(profileId)
    fun observeBudgets(profileId: Long): Flow<List<BudgetEntity>> = db.budgetDao().observeByProfile(profileId)
    fun observeTemplates(profileId: Long): Flow<List<TemplateEntity>> = db.templateDao().observeByProfile(profileId)
    fun observeRecurring(profileId: Long): Flow<List<RecurringTransactionEntity>> = db.recurringDao().observeByProfile(profileId)

    suspend fun ensureInitialized(): Long {
        val existing = db.profileDao().getAll()
        if (existing.isNotEmpty()) {
            return existing.first().id
        }
        val profileId = createProfile(
            name = "Personal",
            currencyCode = "TND",
            currencySymbol = "د.ت",
            accentColorHex = 0xFFF4F06BL
        )
        prefs.setActiveProfileId(profileId)
        return profileId
    }

    suspend fun createProfile(
        name: String,
        currencyCode: String = "TND",
        currencySymbol: String = "د.ت",
        accentColorHex: Long = 0xFFF4F06BL
    ): Long {
        val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "P"
        val profileId = db.profileDao().insert(
            ProfileEntity(
                name = name.trim().ifEmpty { "Personal" },
                initial = initial,
                accentColorHex = accentColorHex,
                currencyCode = currencyCode,
                currencySymbol = currencySymbol
            )
        )
        db.accountDao().insert(
            AccountEntity(
                profileId = profileId,
                name = "Cash",
                type = AccountType.CASH,
                initialBalance = 0.0,
                iconKey = "cash",
                colorHex = 0xFF1DB985L
            )
        )
        db.categoryDao().insertAll(DefaultSeeder.defaultExpenseCategories(profileId))
        db.categoryDao().insertAll(DefaultSeeder.defaultIncomeCategories(profileId))
        return profileId
    }

    suspend fun updateProfile(profile: ProfileEntity) = db.profileDao().update(profile)

    suspend fun deleteProfile(profile: ProfileEntity) {
        val all = db.profileDao().getAll()
        if (all.size <= 1) return
        db.profileDao().delete(profile)
        val remaining = db.profileDao().getAll().firstOrNull()
        if (remaining != null) {
            prefs.setActiveProfileId(remaining.id)
        }
    }

    suspend fun saveAccount(account: AccountEntity): Long =
        if (account.id == 0L) db.accountDao().insert(account)
        else { db.accountDao().update(account); account.id }

    suspend fun deleteAccount(account: AccountEntity) = db.accountDao().delete(account)

    suspend fun saveCategory(category: CategoryEntity): Long =
        if (category.id == 0L) db.categoryDao().insert(category)
        else { db.categoryDao().update(category); category.id }

    suspend fun deleteCategory(category: CategoryEntity) {
        db.categoryDao().deleteSubcategories(category.id)
        db.categoryDao().delete(category)
    }

    suspend fun saveTag(tag: TagEntity): Long =
        if (tag.id == 0L) db.tagDao().insert(tag)
        else { db.tagDao().update(tag); tag.id }

    suspend fun deleteTag(tag: TagEntity) = db.tagDao().delete(tag)

    suspend fun saveTransaction(tx: TransactionEntity): Long =
        if (tx.id == 0L) db.transactionDao().insert(tx)
        else { db.transactionDao().update(tx); tx.id }

    suspend fun deleteTransaction(tx: TransactionEntity) = db.transactionDao().delete(tx)

    suspend fun saveBudget(budget: BudgetEntity): Long =
        if (budget.id == 0L) db.budgetDao().insert(budget)
        else { db.budgetDao().update(budget); budget.id }

    suspend fun deleteBudget(budget: BudgetEntity) = db.budgetDao().delete(budget)

    suspend fun saveTemplate(template: TemplateEntity): Long =
        if (template.id == 0L) db.templateDao().insert(template)
        else { db.templateDao().update(template); template.id }

    suspend fun deleteTemplate(template: TemplateEntity) = db.templateDao().delete(template)

    suspend fun saveRecurring(item: RecurringTransactionEntity): Long =
        if (item.id == 0L) db.recurringDao().insert(item)
        else { db.recurringDao().update(item); item.id }

    suspend fun deleteRecurring(item: RecurringTransactionEntity) = db.recurringDao().delete(item)

    suspend fun logRecurringNow(item: RecurringTransactionEntity) {
        val now = System.currentTimeMillis()
        db.transactionDao().insert(
            TransactionEntity(
                profileId = item.profileId,
                type = item.type,
                amount = item.amount,
                accountId = item.accountId,
                toAccountId = item.toAccountId,
                categoryId = item.categoryId,
                subcategoryId = item.subcategoryId,
                merchant = item.merchant.ifBlank { item.title },
                notes = item.notes,
                timestamp = now,
                recurringId = item.id
            )
        )
        val next = advanceDate(item.nextDueDate.coerceAtLeast(now), item.frequency)
        db.recurringDao().update(item.copy(nextDueDate = next))
    }

    suspend fun processDueRecurringTransactions(): Int {
        val now = System.currentTimeMillis()
        val dueItems = db.recurringDao().getDueAutoLog(now)
        var logged = 0
        for (item in dueItems) {
            var cursor = item.nextDueDate
            var safety = 0
            while (cursor <= now && safety < 24) {
                db.transactionDao().insert(
                    TransactionEntity(
                        profileId = item.profileId,
                        type = item.type,
                        amount = item.amount,
                        accountId = item.accountId,
                        toAccountId = item.toAccountId,
                        categoryId = item.categoryId,
                        subcategoryId = item.subcategoryId,
                        merchant = item.merchant.ifBlank { item.title },
                        notes = item.notes,
                        timestamp = cursor,
                        recurringId = item.id
                    )
                )
                cursor = advanceDate(cursor, item.frequency)
                logged++
                safety++
            }
            db.recurringDao().update(item.copy(nextDueDate = cursor))
        }
        return logged
    }

    fun computeAccountBalance(account: AccountEntity, transactions: List<TransactionEntity>): Double {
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

    suspend fun exportBackupJson(): String {
        val payload = BackupPayload(
            profiles = db.profileDao().getAll(),
            accounts = db.accountDao().getAll(),
            categories = db.categoryDao().getAll(),
            tags = db.tagDao().getAll(),
            transactions = db.transactionDao().getAll(),
            budgets = db.budgetDao().getAll(),
            templates = db.templateDao().getAll(),
            recurring = db.recurringDao().getAll()
        )
        return json.encodeToString(payload)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = runCatching {
        val payload = json.decodeFromString<BackupPayload>(rawJson)
        require(payload.profiles.isNotEmpty()) { "Backup contains no profiles" }
        db.withTransaction {
            db.profileDao().deleteAll()
            payload.profiles.forEach { db.profileDao().insert(it) }
            db.accountDao().insertAll(payload.accounts)
            db.categoryDao().insertAll(payload.categories)
            db.tagDao().insertAll(payload.tags)
            db.transactionDao().insertAll(payload.transactions)
            db.budgetDao().insertAll(payload.budgets)
            db.templateDao().insertAll(payload.templates)
            db.recurringDao().insertAll(payload.recurring)
        }
        prefs.setActiveProfileId(payload.profiles.first().id)
        payload.transactions.size
    }

    suspend fun getMonthlyWidgetSummary(): Triple<Double, Double, String> {
        val profiles = db.profileDao().getAll()
        val profile = profiles.firstOrNull() ?: return Triple(0.0, 0.0, "TND")
        val txs = db.transactionDao().getByProfile(profile.id)
        val zone = ZoneId.systemDefault()
        val now = Instant.now().atZone(zone)
        val monthStart = now.withDayOfMonth(1).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
        val monthEnd = now.withDayOfMonth(1).plusMonths(1).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
        val monthTxs = txs.filter { it.timestamp in monthStart until monthEnd }
        val income = monthTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val expense = monthTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        return Triple(income, expense, profile.currencyCode)
    }

    companion object {
        fun advanceDate(epochMillis: Long, frequency: RecurringFrequency): Long {
            val zone = ZoneId.systemDefault()
            val zdt = Instant.ofEpochMilli(epochMillis).atZone(zone)
            val next = when (frequency) {
                RecurringFrequency.DAILY -> zdt.plusDays(1)
                RecurringFrequency.WEEKLY -> zdt.plusWeeks(1)
                RecurringFrequency.BIWEEKLY -> zdt.plusWeeks(2)
                RecurringFrequency.MONTHLY -> zdt.plusMonths(1)
                RecurringFrequency.YEARLY -> zdt.plusYears(1)
            }
            return next.toInstant().toEpochMilli()
        }
    }
}
