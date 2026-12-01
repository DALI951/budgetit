package com.budgetit.app.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class TransactionType {
    INCOME,
    EXPENSE,
    TRANSFER
}

@Serializable
enum class CategoryType {
    EXPENSE,
    INCOME
}

@Serializable
enum class AccountType(val displayName: String) {
    CASH("CASH"),
    BANK("BANK"),
    CARD("CARD"),
    SAVINGS("SAVINGS"),
    WALLET("WALLET"),
    INVESTMENT("INVESTMENT")
}

@Serializable
enum class BudgetPeriod(val displayName: String) {
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

@Serializable
enum class RecurringFrequency(val displayName: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    BIWEEKLY("Every 2 Weeks"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

enum class DashboardSection(val key: String, val label: String) {
    SUMMARY("SUMMARY", "Income & Expense Summary"),
    QUICK_ACTIONS("QUICK_ACTIONS", "Quick Actions"),
    BUDGET("BUDGET", "Budget"),
    CATEGORIES("CATEGORIES", "Categories"),
    CALENDAR("CALENDAR", "Calendar"),
    RECENT_TRANSACTIONS("RECENT_TRANSACTIONS", "Recent Transactions"),
    RECURRING_TRANSACTIONS("RECURRING_TRANSACTIONS", "Recurring Transactions");

    companion object {
        val defaultOrder: List<DashboardSection> = entries.toList()
        fun fromKey(key: String): DashboardSection? = entries.firstOrNull { it.key == key }
    }
}

data class CurrencyInfo(
    val code: String,
    val symbol: String,
    val name: String,
    val symbolAfter: Boolean = false
)

object Currencies {
    val all = listOf(
        CurrencyInfo("TND", "د.ت", "Tunisian Dinar", symbolAfter = true),
        CurrencyInfo("USD", "$", "US Dollar", symbolAfter = false),
        CurrencyInfo("EUR", "€", "Euro", symbolAfter = false),
        CurrencyInfo("GBP", "£", "British Pound", symbolAfter = false),
        CurrencyInfo("MAD", "د.م", "Moroccan Dirham", symbolAfter = true),
        CurrencyInfo("DZD", "د.ج", "Algerian Dinar", symbolAfter = true),
        CurrencyInfo("SAR", "ر.س", "Saudi Riyal", symbolAfter = true),
        CurrencyInfo("AED", "د.إ", "UAE Dirham", symbolAfter = true),
        CurrencyInfo("EGP", "ج.م", "Egyptian Pound", symbolAfter = true),
        CurrencyInfo("QAR", "ر.ق", "Qatari Riyal", symbolAfter = true),
        CurrencyInfo("KWD", "د.ك", "Kuwaiti Dinar", symbolAfter = true),
        CurrencyInfo("CAD", "C$", "Canadian Dollar", symbolAfter = false),
        CurrencyInfo("CHF", "CHF", "Swiss Franc", symbolAfter = true),
        CurrencyInfo("JPY", "¥", "Japanese Yen", symbolAfter = false),
        CurrencyInfo("TRY", "₺", "Turkish Lira", symbolAfter = false),
        CurrencyInfo("INR", "₹", "Indian Rupee", symbolAfter = false),
        CurrencyInfo("AUD", "A$", "Australian Dollar", symbolAfter = false),
        CurrencyInfo("BRL", "R$", "Brazilian Real", symbolAfter = false)
    )

    fun byCode(code: String): CurrencyInfo =
        all.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: all.first()
}
