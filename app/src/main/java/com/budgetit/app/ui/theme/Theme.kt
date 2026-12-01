package com.budgetit.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object BudgetColors {
    val Background = Color(0xFF09090B)
    val SurfaceCard = Color(0xFF141416)
    val SurfaceCardElevated = Color(0xFF1C1C20)
    val SurfaceInput = Color(0xFF111114)
    val CardBorder = Color(0xFF232328)
    val Divider = Color(0xFF202025)

    // Signature Lemon-Yellow Accent
    val AccentYellow = Color(0xFFF4F06B)
    val AccentYellowSoft = Color(0xFFE7E25D)
    val AccentYellowMuted = Color(0xFF2E2C1B)
    val AccentYellowBorder = Color(0xFF726E38)
    val OnAccentYellow = Color(0xFF0A0A0C)

    // Semantic Financial Colors
    val IncomeGreen = Color(0xFF22B066)
    val IncomeGreenBg = Color(0xFF11291D)
    val ExpenseRed = Color(0xFFE84768)
    val ExpenseRedBg = Color(0xFF2C131A)
    val TransferBlue = Color(0xFF4C9AFF)
    val TransferBlueBg = Color(0xFF132236)
    val WarningAmber = Color(0xFFF5A623)

    // Text
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF9A9AA3)
    val TextMuted = Color(0xFF66666F)

    // Floating Bottom Bar
    val NavPillBg = Color(0xFF141417)
    val NavPillBorder = Color(0xFF242429)
    val NavItemInactiveBg = Color(0xFF1E1E22)
    val NavItemActiveBg = Color(0xFFE7E7EB)
    val NavItemActiveIcon = Color(0xFF0A0A0C)
}

private val BudgetDarkColorScheme = darkColorScheme(
    primary = BudgetColors.AccentYellow,
    onPrimary = BudgetColors.OnAccentYellow,
    primaryContainer = BudgetColors.AccentYellowMuted,
    onPrimaryContainer = BudgetColors.AccentYellow,
    secondary = BudgetColors.IncomeGreen,
    onSecondary = Color.White,
    tertiary = BudgetColors.ExpenseRed,
    onTertiary = Color.White,
    background = BudgetColors.Background,
    onBackground = BudgetColors.TextPrimary,
    surface = BudgetColors.SurfaceCard,
    onSurface = BudgetColors.TextPrimary,
    surfaceVariant = BudgetColors.SurfaceCardElevated,
    onSurfaceVariant = BudgetColors.TextSecondary,
    outline = BudgetColors.CardBorder,
    error = BudgetColors.ExpenseRed,
    onError = Color.White
)

private val BudgetTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun BudgetItTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BudgetDarkColorScheme,
        typography = BudgetTypography,
        content = content
    )
}
