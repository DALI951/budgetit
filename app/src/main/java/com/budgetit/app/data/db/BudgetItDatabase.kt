package com.budgetit.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.budgetit.app.data.model.AccountType
import com.budgetit.app.data.model.BudgetPeriod
import com.budgetit.app.data.model.CategoryType
import com.budgetit.app.data.model.RecurringFrequency
import com.budgetit.app.data.model.TransactionType

class BudgetTypeConverters {
    @TypeConverter
    fun fromLongList(list: List<Long>): String = list.joinToString(",")

    @TypeConverter
    fun toLongList(value: String): List<Long> =
        if (value.isBlank()) emptyList()
        else value.split(",").mapNotNull { it.trim().toLongOrNull() }

    @TypeConverter fun fromTransactionType(v: TransactionType): String = v.name
    @TypeConverter fun toTransactionType(v: String): TransactionType = TransactionType.valueOf(v)

    @TypeConverter fun fromCategoryType(v: CategoryType): String = v.name
    @TypeConverter fun toCategoryType(v: String): CategoryType = CategoryType.valueOf(v)

    @TypeConverter fun fromAccountType(v: AccountType): String = v.name
    @TypeConverter fun toAccountType(v: String): AccountType = AccountType.valueOf(v)

    @TypeConverter fun fromBudgetPeriod(v: BudgetPeriod): String = v.name
    @TypeConverter fun toBudgetPeriod(v: String): BudgetPeriod = BudgetPeriod.valueOf(v)

    @TypeConverter fun fromRecurringFrequency(v: RecurringFrequency): String = v.name
    @TypeConverter fun toRecurringFrequency(v: String): RecurringFrequency = RecurringFrequency.valueOf(v)
}

@Database(
    entities = [
        ProfileEntity::class,
        AccountEntity::class,
        CategoryEntity::class,
        TagEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        TemplateEntity::class,
        RecurringTransactionEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(BudgetTypeConverters::class)
abstract class BudgetItDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun tagDao(): TagDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun templateDao(): TemplateDao
    abstract fun recurringDao(): RecurringDao

    companion object {
        @Volatile
        private var INSTANCE: BudgetItDatabase? = null

        fun getInstance(context: Context): BudgetItDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BudgetItDatabase::class.java,
                    "budgetit.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}

object DefaultSeeder {
    fun defaultExpenseCategories(profileId: Long): List<CategoryEntity> = listOf(
        CategoryEntity(profileId = profileId, name = "Education", type = CategoryType.EXPENSE, iconKey = "education", colorHex = 0xFFE84855L, sortOrder = 1),
        CategoryEntity(profileId = profileId, name = "Rent / Housing", type = CategoryType.EXPENSE, iconKey = "home", colorHex = 0xFFF4C542L, sortOrder = 2),
        CategoryEntity(profileId = profileId, name = "Groceries", type = CategoryType.EXPENSE, iconKey = "groceries", colorHex = 0xFF3993DDL, sortOrder = 3),
        CategoryEntity(profileId = profileId, name = "Utilities", type = CategoryType.EXPENSE, iconKey = "utilities", colorHex = 0xFF8AC926L, sortOrder = 4),
        CategoryEntity(profileId = profileId, name = "Food & Dining", type = CategoryType.EXPENSE, iconKey = "food", colorHex = 0xFFE84768L, sortOrder = 5),
        CategoryEntity(profileId = profileId, name = "Shopping", type = CategoryType.EXPENSE, iconKey = "shopping", colorHex = 0xFF4F86F7L, sortOrder = 6),
        CategoryEntity(profileId = profileId, name = "Entertainment", type = CategoryType.EXPENSE, iconKey = "entertainment", colorHex = 0xFFB55DFCL, sortOrder = 7),
        CategoryEntity(profileId = profileId, name = "Travel", type = CategoryType.EXPENSE, iconKey = "travel", colorHex = 0xFF2EC4B6L, sortOrder = 8),
        CategoryEntity(profileId = profileId, name = "Subscriptions", type = CategoryType.EXPENSE, iconKey = "subscriptions", colorHex = 0xFFFF6B5BL, sortOrder = 9),
        CategoryEntity(profileId = profileId, name = "Healthcare", type = CategoryType.EXPENSE, iconKey = "healthcare", colorHex = 0xFFF4B942L, sortOrder = 10),
        CategoryEntity(profileId = profileId, name = "Personal Care", type = CategoryType.EXPENSE, iconKey = "personal_care", colorHex = 0xFF4CC97DL, sortOrder = 11),
        CategoryEntity(profileId = profileId, name = "Investments", type = CategoryType.EXPENSE, iconKey = "investments", colorHex = 0xFFF29E38L, sortOrder = 12),
        CategoryEntity(profileId = profileId, name = "Transfers", type = CategoryType.EXPENSE, iconKey = "transfers", colorHex = 0xFFE8A317L, sortOrder = 13),
        CategoryEntity(profileId = profileId, name = "Other", type = CategoryType.EXPENSE, iconKey = "other", colorHex = 0xFF6B7BFFL, sortOrder = 14)
    )

    fun defaultIncomeCategories(profileId: Long): List<CategoryEntity> = listOf(
        CategoryEntity(profileId = profileId, name = "Family Support", type = CategoryType.INCOME, iconKey = "family_support", colorHex = 0xFF2EA9E0L, sortOrder = 1),
        CategoryEntity(profileId = profileId, name = "Part-time Income", type = CategoryType.INCOME, iconKey = "store", colorHex = 0xFF79C424L, sortOrder = 2),
        CategoryEntity(profileId = profileId, name = "Salary", type = CategoryType.INCOME, iconKey = "salary", colorHex = 0xFF22B066L, sortOrder = 3),
        CategoryEntity(profileId = profileId, name = "Transfers", type = CategoryType.INCOME, iconKey = "transfers", colorHex = 0xFFE8A317L, sortOrder = 4),
        CategoryEntity(profileId = profileId, name = "Investments", type = CategoryType.INCOME, iconKey = "investments", colorHex = 0xFFE84768L, sortOrder = 5),
        CategoryEntity(profileId = profileId, name = "Other", type = CategoryType.INCOME, iconKey = "other", colorHex = 0xFF4C9AFFL, sortOrder = 6)
    )
}
