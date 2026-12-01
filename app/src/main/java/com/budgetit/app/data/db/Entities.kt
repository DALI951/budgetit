package com.budgetit.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.budgetit.app.data.model.AccountType
import com.budgetit.app.data.model.BudgetPeriod
import com.budgetit.app.data.model.CategoryType
import com.budgetit.app.data.model.RecurringFrequency
import com.budgetit.app.data.model.TransactionType
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val initial: String,
    val accentColorHex: Long = 0xFFF4F06BL,
    val currencyCode: String = "TND",
    val currencySymbol: String = "د.ت",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "accounts",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId")]
)
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val name: String,
    val type: AccountType = AccountType.CASH,
    val initialBalance: Double = 0.0,
    val iconKey: String = "cash",
    val colorHex: Long = 0xFF1DB985L,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "categories",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId"), Index("parentId")]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val name: String,
    val type: CategoryType,
    val parentId: Long? = null,
    val iconKey: String = "other",
    val colorHex: Long = 0xFF6B7BFFL,
    val sortOrder: Int = 0
)

@Serializable
@Entity(
    tableName = "tags",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId")]
)
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val name: String,
    val colorHex: Long = 0xFFF4F06BL
)

@Serializable
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId"), Index("timestamp"), Index("accountId"), Index("categoryId")]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val type: TransactionType,
    val amount: Double,
    val accountId: Long,
    val toAccountId: Long? = null,
    val categoryId: Long? = null,
    val subcategoryId: Long? = null,
    val merchant: String = "",
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val recurringId: Long? = null,
    val tagIds: List<Long> = emptyList()
)

@Serializable
@Entity(
    tableName = "budgets",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId"), Index("categoryId")]
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val name: String,
    val categoryId: Long? = null, // null = overall budget for period
    val amountLimit: Double,
    val period: BudgetPeriod = BudgetPeriod.MONTHLY,
    val alertThresholdPercent: Int = 80,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "templates",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId")]
)
data class TemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val name: String,
    val type: TransactionType = TransactionType.EXPENSE,
    val amount: Double = 0.0,
    val accountId: Long,
    val toAccountId: Long? = null,
    val categoryId: Long? = null,
    val subcategoryId: Long? = null,
    val merchant: String = "",
    val notes: String = "",
    val tagIds: List<Long> = emptyList()
)

@Serializable
@Entity(
    tableName = "recurring_transactions",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId"), Index("nextDueDate")]
)
data class RecurringTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    val title: String,
    val type: TransactionType = TransactionType.EXPENSE,
    val amount: Double,
    val accountId: Long,
    val toAccountId: Long? = null,
    val categoryId: Long? = null,
    val subcategoryId: Long? = null,
    val merchant: String = "",
    val notes: String = "",
    val frequency: RecurringFrequency = RecurringFrequency.MONTHLY,
    val nextDueDate: Long = System.currentTimeMillis(),
    val isActive: Boolean = true,
    val autoLog: Boolean = true
)
