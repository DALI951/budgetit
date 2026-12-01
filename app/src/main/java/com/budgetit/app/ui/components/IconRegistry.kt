package com.budgetit.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalPizza
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class IconOption(val key: String, val label: String, val icon: ImageVector)

object IconRegistry {
    val allIcons: List<IconOption> = listOf(
        IconOption("food", "Food", Icons.Rounded.LocalPizza),
        IconOption("education", "Education", Icons.Rounded.School),
        IconOption("home", "Housing", Icons.Rounded.Home),
        IconOption("groceries", "Groceries", Icons.Rounded.ShoppingCart),
        IconOption("utilities", "Utilities", Icons.Rounded.Bolt),
        IconOption("shopping", "Shopping", Icons.Rounded.Checkroom),
        IconOption("entertainment", "Media", Icons.Rounded.Movie),
        IconOption("travel", "Travel", Icons.Rounded.Flight),
        IconOption("subscriptions", "Subs", Icons.Rounded.Subscriptions),
        IconOption("healthcare", "Health", Icons.Rounded.LocalHospital),
        IconOption("personal_care", "Care", Icons.Rounded.Eco),
        IconOption("investments", "Invest", Icons.AutoMirrored.Rounded.TrendingUp),
        IconOption("transfers", "Transfer", Icons.Rounded.CardGiftcard),
        IconOption("family_support", "Support", Icons.Rounded.AccountBalanceWallet),
        IconOption("store", "Part-time", Icons.Rounded.Storefront),
        IconOption("salary", "Salary", Icons.Rounded.Work),
        IconOption("cash", "Cash", Icons.Rounded.Payments),
        IconOption("bank", "Bank", Icons.Rounded.AccountBalance),
        IconOption("card", "Card", Icons.Rounded.CreditCard),
        IconOption("savings", "Savings", Icons.Rounded.Savings),
        IconOption("wallet", "Wallet", Icons.Rounded.AccountBalanceWallet),
        IconOption("car", "Transport", Icons.Rounded.DirectionsCar),
        IconOption("coffee", "Coffee", Icons.Rounded.LocalCafe),
        IconOption("gym", "Fitness", Icons.Rounded.FitnessCenter),
        IconOption("pet", "Pets", Icons.Rounded.Pets),
        IconOption("phone", "Tech", Icons.Rounded.PhoneAndroid),
        IconOption("music", "Music", Icons.Rounded.MusicNote),
        IconOption("book", "Books", Icons.AutoMirrored.Rounded.MenuBook),
        IconOption("swap", "Swap", Icons.Rounded.SwapHoriz),
        IconOption("other", "Other", Icons.Rounded.MoreHoriz)
    )

    val colorPalette: List<Long> = listOf(
        0xFFE84768L, // Rose Red
        0xFF22B066L, // Emerald Green
        0xFFF4F06BL, // Lemon Yellow
        0xFF3993DDL, // Sky Blue
        0xFF2EA9E0L, // Cyan Blue
        0xFF4F86F7L, // Royal Blue
        0xFFB55DFCL, // Purple
        0xFF2EC4B6L, // Teal
        0xFF8AC926L, // Lime Green
        0xFFF4C542L, // Gold Yellow
        0xFFFF6B5BL, // Coral Orange
        0xFFF29E38L, // Warm Amber
        0xFF1DB985L, // Mint Green
        0xFF6B7BFFL  // Indigo
    )

    fun iconFor(key: String?): ImageVector =
        allIcons.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.MoreHoriz

    fun colorFor(hex: Long?): Color =
        if (hex == null || hex == 0L) Color(0xFF6B7BFFL) else Color(hex)
}
