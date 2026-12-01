package com.budgetit.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.budgetit.app.data.db.AccountEntity
import com.budgetit.app.data.db.BudgetEntity
import com.budgetit.app.data.db.CategoryEntity
import com.budgetit.app.data.db.RecurringTransactionEntity
import com.budgetit.app.data.db.TagEntity
import com.budgetit.app.data.db.TemplateEntity
import com.budgetit.app.data.model.AccountType
import com.budgetit.app.data.model.BudgetPeriod
import com.budgetit.app.data.model.CategoryType
import com.budgetit.app.data.model.RecurringFrequency
import com.budgetit.app.data.model.TransactionType
import com.budgetit.app.ui.BudgetUiState
import com.budgetit.app.ui.components.BudgetCard
import com.budgetit.app.ui.components.IconRegistry
import com.budgetit.app.ui.components.YellowOutlineButton
import com.budgetit.app.ui.theme.BudgetColors
import com.budgetit.app.util.Formatters
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

@Composable
fun SubScreenTopBar(
    title: String,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = BudgetColors.TextPrimary)
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = title,
            color = BudgetColors.TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (actionText != null && onActionClick != null) {
            YellowOutlineButton(text = actionText, onClick = onActionClick)
        }
    }
}

@Composable
private fun EmptyCenterState(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(BudgetColors.SurfaceCardElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = BudgetColors.TextSecondary, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(title, color = BudgetColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, color = BudgetColors.TextSecondary, fontSize = 14.sp, textAlign = TextAlign.Center)
        }
    }
}

// =========================================================================
// 1. ACCOUNTS SCREEN (matches Screenshot_20261201_180944.png)
// =========================================================================
@Composable
fun AccountsScreen(
    state: BudgetUiState,
    onBack: () -> Unit,
    onQuickTransfer: () -> Unit,
    onSaveAccount: (Long, String, AccountType, Double, String, Long) -> Unit,
    onDeleteAccount: (AccountEntity) -> Unit
) {
    var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
    var showAccountDialog by remember { mutableStateOf(false) }

    val currency = state.activeProfile.currencyCode
    val hide = state.prefs.hideBalances
    val totalBalance = state.totalAccountsBalance
    val zone = ZoneId.systemDefault()
    val monthStart = remember { LocalDate.now().withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli() }
    val thisMonthNet = remember(state.transactions) {
        state.transactions.filter { it.timestamp >= monthStart }.sumOf {
            when (it.type) {
                TransactionType.INCOME -> it.amount
                TransactionType.EXPENSE -> -it.amount
                TransactionType.TRANSFER -> 0.0
            }
        }
    }
    val grouped = remember(state.accounts) { state.accounts.groupBy { it.type } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BudgetColors.Background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SubScreenTopBar(
                title = "Accounts",
                actionText = "Add Account",
                onActionClick = {
                    editingAccount = null
                    showAccountDialog = true
                },
                onBack = onBack
            )

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Total Balance Hero Card
                item(key = "hero") {
                    BudgetCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(BudgetColors.SurfaceCardElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.AccountBalanceWallet,
                                        null,
                                        tint = BudgetColors.TextPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Total Balance", color = BudgetColors.TextSecondary, fontSize = 13.sp)
                                    Text(
                                        text = Formatters.formatMoney(totalBalance, currency, hideBalances = hide),
                                        color = BudgetColors.TextPrimary,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (thisMonthNet >= 0) BudgetColors.IncomeGreenBg else BudgetColors.ExpenseRedBg
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (thisMonthNet >= 0) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                                contentDescription = null,
                                                tint = if (thisMonthNet >= 0) BudgetColors.IncomeGreen else BudgetColors.ExpenseRed,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(Modifier.width(3.dp))
                                            Text(
                                                text = Formatters.formatMoney(abs(thisMonthNet), currency, hideBalances = hide),
                                                color = if (thisMonthNet >= 0) BudgetColors.IncomeGreen else BudgetColors.ExpenseRed,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text("this month", color = BudgetColors.TextMuted, fontSize = 11.sp)
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                            HorizontalDivider(color = BudgetColors.Divider)
                            Spacer(Modifier.height(12.dp))

                            // Account distribution pills
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val positiveSum = state.accounts.sumOf { state.accountBalance(it).coerceAtLeast(0.0) }
                                state.accounts.forEach { acc ->
                                    val bal = state.accountBalance(acc).coerceAtLeast(0.0)
                                    val pct = if (positiveSum > 0) ((bal / positiveSum) * 100).toInt() else (if (state.accounts.size == 1) 100 else 0)
                                    Surface(
                                        shape = CircleShape,
                                        color = BudgetColors.SurfaceCardElevated,
                                        border = BorderStroke(1.dp, BudgetColors.CardBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(IconRegistry.colorFor(acc.colorHex))
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(acc.name, color = BudgetColors.TextSecondary, fontSize = 12.sp)
                                            Spacer(Modifier.width(5.dp))
                                            Text("$pct%", color = BudgetColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Grouped Account Type sections
                grouped.forEach { (type, accList) ->
                    item(key = "grp_${type.name}") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = type.displayName,
                                    color = BudgetColors.TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = "${accList.size} ${if (accList.size == 1) "account" else "accounts"}",
                                    color = BudgetColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }

                            accList.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEach { acc ->
                                        val bal = state.accountBalance(acc)
                                        BudgetCard(
                                            modifier = Modifier.weight(1f),
                                            cornerRadius = 18.dp,
                                            onClick = {
                                                editingAccount = acc
                                                showAccountDialog = true
                                            }
                                        ) {
                                            Column(modifier = Modifier.padding(16.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(IconRegistry.colorFor(acc.colorHex).copy(alpha = 0.2f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            IconRegistry.iconFor(acc.iconKey),
                                                            null,
                                                            tint = IconRegistry.colorFor(acc.colorHex),
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                    }
                                                    Spacer(Modifier.width(10.dp))
                                                    Text(
                                                        text = acc.name,
                                                        color = BudgetColors.TextPrimary,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 15.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(Modifier.height(18.dp))
                                                Text("Account Balance", color = BudgetColors.TextSecondary, fontSize = 12.sp)
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = Formatters.formatMoney(bal, currency, hideBalances = hide),
                                                    color = if (bal < 0) BudgetColors.ExpenseRed else BudgetColors.TextPrimary,
                                                    fontSize = 19.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Yellow Transfer FAB (matches Screenshot_20261201_180944.png)
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(20.dp)
                .size(58.dp)
                .clip(CircleShape)
                .clickable(onClick = onQuickTransfer),
            shape = CircleShape,
            color = BudgetColors.AccentYellow,
            shadowElevation = 8.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.SwapHoriz, "Transfer between accounts", tint = BudgetColors.OnAccentYellow, modifier = Modifier.size(26.dp))
            }
        }
    }

    if (showAccountDialog) {
        AccountEditorDialog(
            existing = editingAccount,
            canDelete = state.accounts.size > 1,
            onSave = { name, type, initBal, iconKey, colorHex ->
                onSaveAccount(editingAccount?.id ?: 0L, name, type, initBal, iconKey, colorHex)
                showAccountDialog = false
            },
            onDelete = {
                editingAccount?.let(onDeleteAccount)
                showAccountDialog = false
            },
            onDismiss = { showAccountDialog = false }
        )
    }
}

@Composable
private fun AccountEditorDialog(
    existing: AccountEntity?,
    canDelete: Boolean,
    onSave: (String, AccountType, Double, String, Long) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: AccountType.CASH) }
    var initBalText by remember { mutableStateOf(existing?.initialBalance?.toString() ?: "0") }
    var iconKey by remember { mutableStateOf(existing?.iconKey ?: "cash") }
    var colorHex by remember { mutableLongStateOf(existing?.colorHex ?: 0xFF1DB985L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BudgetColors.SurfaceCard,
        title = { Text(if (existing == null) "Add Account" else "Edit Account", color = BudgetColors.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Account name") }, singleLine = true)
                OutlinedTextField(
                    value = initBalText,
                    onValueChange = { initBalText = it },
                    label = { Text("Initial balance") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Text("Account Type", color = BudgetColors.TextSecondary, fontSize = 12.sp)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AccountType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = {
                                type = t
                                iconKey = when (t) {
                                    AccountType.CASH -> "cash"
                                    AccountType.BANK -> "bank"
                                    AccountType.CARD -> "card"
                                    AccountType.SAVINGS -> "savings"
                                    AccountType.WALLET -> "wallet"
                                    AccountType.INVESTMENT -> "investments"
                                }
                            },
                            label = { Text(t.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BudgetColors.AccentYellowMuted,
                                selectedLabelColor = BudgetColors.AccentYellow
                            )
                        )
                    }
                }
                Text("Color", color = BudgetColors.TextSecondary, fontSize = 12.sp)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconRegistry.colorPalette.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .then(if (colorHex == hex) Modifier.border(2.dp, Color.White, CircleShape) else Modifier)
                                .clickable { colorHex = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) {
                    onSave(name.trim(), type, initBalText.toDoubleOrNull() ?: 0.0, iconKey, colorHex)
                }
            }) { Text("Save", color = BudgetColors.AccentYellow, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            Row {
                if (existing != null && canDelete) {
                    TextButton(onClick = onDelete) { Text("Delete", color = BudgetColors.ExpenseRed) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

// =========================================================================
// 2. BUDGETS SCREEN (matches Screenshot_20261201_180948.png)
// =========================================================================
@Composable
fun BudgetsScreen(
    state: BudgetUiState,
    onBack: () -> Unit,
    onSaveBudget: (Long, String, Long?, Double, BudgetPeriod) -> Unit,
    onDeleteBudget: (BudgetEntity) -> Unit
) {
    var editing by remember { mutableStateOf<BudgetEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    val zone = ZoneId.systemDefault()
    val today = LocalDate.now()
    val currency = state.activeProfile.currencyCode
    val hide = state.prefs.hideBalances

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudgetColors.Background)
    ) {
        SubScreenTopBar(
            title = "Budgets",
            actionText = "Add Budget",
            onActionClick = { editing = null; showDialog = true },
            onBack = onBack
        )

        if (state.budgets.isEmpty()) {
            EmptyCenterState(
                icon = Icons.Rounded.AccountBalanceWallet,
                title = "No budgets yet",
                subtitle = "Create your first budget to start tracking expenses."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.budgets, key = { it.id }) { budget ->
                    val startMillis = when (budget.period) {
                        BudgetPeriod.WEEKLY -> today.minusDays((today.dayOfWeek.value - 1).toLong())
                        BudgetPeriod.MONTHLY -> today.withDayOfMonth(1)
                        BudgetPeriod.YEARLY -> today.withDayOfYear(1)
                    }.atStartOfDay(zone).toInstant().toEpochMilli()

                    val spent = state.transactions
                        .filter { it.type == TransactionType.EXPENSE && it.timestamp >= startMillis }
                        .filter { budget.categoryId == null || it.categoryId == budget.categoryId }
                        .sumOf { it.amount }
                    val ratio = if (budget.amountLimit > 0) (spent / budget.amountLimit).toFloat() else 0f
                    val color = when {
                        spent > budget.amountLimit -> BudgetColors.ExpenseRed
                        ratio >= 0.8f -> BudgetColors.WarningAmber
                        else -> BudgetColors.IncomeGreen
                    }

                    BudgetCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { editing = budget; showDialog = true }
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(budget.name, color = BudgetColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${budget.categoryId?.let { state.categoryMap[it]?.name } ?: "All Expenses"} • ${budget.period.displayName}",
                                        color = BudgetColors.TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                                Text("${(ratio * 100).toInt()}%", color = color, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                            }
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { ratio.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                color = color,
                                trackColor = BudgetColors.SurfaceCardElevated
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "Spent ${Formatters.formatMoney(spent, currency, hideBalances = hide)}",
                                    color = BudgetColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                                Text(
                                    "Limit ${Formatters.formatMoney(budget.amountLimit, currency, hideBalances = hide)}",
                                    color = BudgetColors.TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember { mutableStateOf(editing?.name ?: "Monthly Budget") }
        var limitText by remember { mutableStateOf(editing?.amountLimit?.toString() ?: "") }
        var period by remember { mutableStateOf(editing?.period ?: BudgetPeriod.MONTHLY) }
        var categoryId by remember { mutableStateOf(editing?.categoryId) }
        val expCats = state.categories.filter { it.type == CategoryType.EXPENSE && it.parentId == null }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = BudgetColors.SurfaceCard,
            title = { Text(if (editing == null) "Add Budget" else "Edit Budget", color = BudgetColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Budget name") }, singleLine = true)
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { limitText = it },
                        label = { Text("Limit amount (${state.activeProfile.currencySymbol})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Text("Period", color = BudgetColors.TextSecondary, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BudgetPeriod.entries.forEach { p ->
                            FilterChip(
                                selected = period == p,
                                onClick = { period = p },
                                label = { Text(p.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BudgetColors.AccentYellowMuted,
                                    selectedLabelColor = BudgetColors.AccentYellow
                                )
                            )
                        }
                    }
                    Text("Category Scope", color = BudgetColors.TextSecondary, fontSize = 12.sp)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = categoryId == null,
                            onClick = { categoryId = null },
                            label = { Text("All Expenses") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BudgetColors.AccentYellowMuted,
                                selectedLabelColor = BudgetColors.AccentYellow
                            )
                        )
                        expCats.forEach { cat ->
                            FilterChip(
                                selected = categoryId == cat.id,
                                onClick = { categoryId = cat.id },
                                label = { Text(cat.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BudgetColors.AccentYellowMuted,
                                    selectedLabelColor = BudgetColors.AccentYellow
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val lim = limitText.toDoubleOrNull() ?: return@TextButton
                    if (lim > 0) {
                        onSaveBudget(editing?.id ?: 0L, name.ifBlank { "Monthly Budget" }, categoryId, lim, period)
                        showDialog = false
                    }
                }) { Text("Save", color = BudgetColors.AccentYellow, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                Row {
                    editing?.let { b ->
                        TextButton(onClick = { onDeleteBudget(b); showDialog = false }) { Text("Delete", color = BudgetColors.ExpenseRed) }
                    }
                    TextButton(onClick = { showDialog = false }) { Text("Cancel") }
                }
            }
        )
    }
}

// =========================================================================
// 3. CATEGORIES SCREEN + UNLIMITED SUBCATEGORIES (Screenshot 180928 & 180939)
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    state: BudgetUiState,
    onBack: () -> Unit,
    onSaveCategory: (Long, String, CategoryType, Long?, String, Long) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit
) {
    var selectedType by remember { mutableStateOf(CategoryType.EXPENSE) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var parentForSubcategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var inspectingCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    val topCategories = remember(state.categories, selectedType) {
        state.categories.filter { it.type == selectedType && it.parentId == null }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudgetColors.Background)
    ) {
        SubScreenTopBar(
            title = "Categories",
            actionText = "Add Category",
            onActionClick = {
                editingCategory = null
                parentForSubcategory = null
                showAddDialog = true
            },
            onBack = onBack
        )

        // Expenses / Income pill toggle
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            shape = CircleShape,
            color = BudgetColors.SurfaceCard,
            border = BorderStroke(1.dp, BudgetColors.CardBorder)
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                listOf(CategoryType.EXPENSE to "Expenses", CategoryType.INCOME to "Income").forEach { (t, lbl) ->
                    val active = selectedType == t
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (active) Color(0xFF0A0A0D) else Color.Transparent)
                            .clickable { selectedType = t }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lbl,
                            color = if (active) BudgetColors.TextPrimary else BudgetColors.TextSecondary,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = BudgetColors.Divider, modifier = Modifier.padding(top = 8.dp))

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(topCategories, key = { it.id }) { cat ->
                val subCount = state.categories.count { it.parentId == cat.id }
                BudgetCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    onClick = { inspectingCategory = cat }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0D0D10)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = IconRegistry.iconFor(cat.iconKey),
                                contentDescription = null,
                                tint = IconRegistry.colorFor(cat.colorHex),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.name, color = BudgetColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            if (subCount > 0) {
                                Text("$subCount subcategories", color = BudgetColors.TextMuted, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    // Category Detail + Unlimited Subcategories Sheet
    inspectingCategory?.let { cat ->
        val subs = state.categories.filter { it.parentId == cat.id }
        ModalBottomSheet(
            onDismissRequest = { inspectingCategory = null },
            containerColor = BudgetColors.SurfaceCard,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(IconRegistry.iconFor(cat.iconKey), null, tint = IconRegistry.colorFor(cat.colorHex))
                        Spacer(Modifier.width(10.dp))
                        Text(cat.name, color = BudgetColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Row {
                        TextButton(onClick = {
                            editingCategory = cat
                            parentForSubcategory = null
                            inspectingCategory = null
                            showAddDialog = true
                        }) { Text("Edit", color = BudgetColors.AccentYellow) }
                        TextButton(onClick = {
                            onDeleteCategory(cat)
                            inspectingCategory = null
                        }) { Text("Delete", color = BudgetColors.ExpenseRed) }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Subcategories (${subs.size})", color = BudgetColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Surface(
                        shape = CircleShape,
                        color = BudgetColors.AccentYellowMuted,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                editingCategory = null
                                parentForSubcategory = cat
                                showAddDialog = true
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = BudgetColors.AccentYellow, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Subcategory", color = BudgetColors.AccentYellow, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (subs.isEmpty()) {
                    Text("No subcategories yet. Break this category into unlimited subcategories.", color = BudgetColors.TextMuted, fontSize = 13.sp)
                } else {
                    subs.forEach { sub ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(sub.name, color = BudgetColors.TextPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteCategory(sub) }) {
                                Icon(Icons.Rounded.Delete, null, tint = BudgetColors.TextMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                        HorizontalDivider(color = BudgetColors.Divider)
                    }
                }
                Spacer(Modifier.height(22.dp))
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf(editingCategory?.name ?: "") }
        var iconKey by remember { mutableStateOf(editingCategory?.iconKey ?: parentForSubcategory?.iconKey ?: "other") }
        var colorHex by remember { mutableLongStateOf(editingCategory?.colorHex ?: parentForSubcategory?.colorHex ?: 0xFFE84768L) }
        val targetType = parentForSubcategory?.type ?: editingCategory?.type ?: selectedType

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = BudgetColors.SurfaceCard,
            title = {
                Text(
                    when {
                        parentForSubcategory != null -> "Add Subcategory to ${parentForSubcategory!!.name}"
                        editingCategory != null -> "Edit Category"
                        else -> "Add Category"
                    },
                    color = BudgetColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    if (parentForSubcategory == null) {
                        Text("Icon", color = BudgetColors.TextSecondary, fontSize = 12.sp)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconRegistry.allIcons.forEach { opt ->
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (iconKey == opt.key) BudgetColors.AccentYellowMuted else BudgetColors.SurfaceCardElevated)
                                        .then(if (iconKey == opt.key) Modifier.border(1.dp, BudgetColors.AccentYellow, RoundedCornerShape(10.dp)) else Modifier)
                                        .clickable { iconKey = opt.key },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(opt.icon, opt.label, tint = Color(colorHex), modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                        Text("Color", color = BudgetColors.TextSecondary, fontSize = 12.sp)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconRegistry.colorPalette.forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .then(if (colorHex == hex) Modifier.border(2.dp, Color.White, CircleShape) else Modifier)
                                        .clickable { colorHex = hex }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        onSaveCategory(
                            editingCategory?.id ?: 0L,
                            name.trim(),
                            targetType,
                            parentForSubcategory?.id ?: editingCategory?.parentId,
                            iconKey,
                            colorHex
                        )
                        showAddDialog = false
                    }
                }) { Text("Save", color = BudgetColors.AccentYellow, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}

// =========================================================================
// 4. TAGS SCREEN (matches Screenshot_20261201_180952.png)
// =========================================================================
@Composable
fun TagsScreen(
    state: BudgetUiState,
    onBack: () -> Unit,
    onSaveTag: (Long, String, Long) -> Unit,
    onDeleteTag: (TagEntity) -> Unit
) {
    var editing by remember { mutableStateOf<TagEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(BudgetColors.Background)) {
        SubScreenTopBar(
            title = "Tags",
            actionText = "Add New Tag",
            onActionClick = { editing = null; showDialog = true },
            onBack = onBack
        )

        if (state.tags.isEmpty()) {
            EmptyCenterState(
                icon = Icons.AutoMirrored.Rounded.Label,
                title = "No tags yet",
                subtitle = "Tap Add New Tag to create your first tag."
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.tags, key = { it.id }) { tag ->
                    BudgetCard(modifier = Modifier.fillMaxWidth(), onClick = { editing = tag; showDialog = true }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(tag.colorHex)))
                            Spacer(Modifier.width(12.dp))
                            Text("#${tag.name}", color = BudgetColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteTag(tag) }) {
                                Icon(Icons.Rounded.Delete, "Delete tag", tint = BudgetColors.TextMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember { mutableStateOf(editing?.name ?: "") }
        var colorHex by remember { mutableLongStateOf(editing?.colorHex ?: 0xFFF4F06BL) }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = BudgetColors.SurfaceCard,
            title = { Text(if (editing == null) "New Tag" else "Edit Tag", color = BudgetColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tag name") }, singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconRegistry.colorPalette.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .then(if (colorHex == hex) Modifier.border(2.dp, Color.White, CircleShape) else Modifier)
                                    .clickable { colorHex = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        onSaveTag(editing?.id ?: 0L, name.trim(), colorHex)
                        showDialog = false
                    }
                }) { Text("Save", color = BudgetColors.AccentYellow, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}

// =========================================================================
// 5. TEMPLATES SCREEN (matches Screenshot_20261201_180925.png)
// =========================================================================
@Composable
fun TemplatesScreen(
    state: BudgetUiState,
    onBack: () -> Unit,
    onSaveTemplate: (TemplateEntity) -> Unit,
    onDeleteTemplate: (TemplateEntity) -> Unit,
    onApplyTemplate: (TemplateEntity) -> Unit
) {
    var editing by remember { mutableStateOf<TemplateEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    val currency = state.activeProfile.currencyCode

    Column(modifier = Modifier.fillMaxSize().background(BudgetColors.Background)) {
        SubScreenTopBar(
            title = "Templates",
            actionText = "Add Template",
            onActionClick = { editing = null; showDialog = true },
            onBack = onBack
        )

        if (state.templates.isEmpty()) {
            EmptyCenterState(
                icon = Icons.Rounded.GridView,
                title = "No templates yet",
                subtitle = "Create reusable templates for expenses and income you add often. Tap a template to use it instantly."
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.templates, key = { it.id }) { tpl ->
                    val cat = state.categoryMap[tpl.categoryId]
                    val acc = state.accountMap[tpl.accountId]
                    BudgetCard(modifier = Modifier.fillMaxWidth(), onClick = { editing = tpl; showDialog = true }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF0E0E11)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(IconRegistry.iconFor(cat?.iconKey), null, tint = IconRegistry.colorFor(cat?.colorHex), modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tpl.name, color = BudgetColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(
                                    "${cat?.name ?: tpl.type.name} • ${acc?.name ?: "Cash"}",
                                    color = BudgetColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            Text(
                                Formatters.formatMoney(tpl.amount, currency),
                                color = if (tpl.type == TransactionType.INCOME) BudgetColors.IncomeGreen else BudgetColors.ExpenseRed,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(Modifier.width(6.dp))
                            IconButton(onClick = { onApplyTemplate(tpl) }) {
                                Icon(Icons.Rounded.PlayArrow, "Log now", tint = BudgetColors.AccentYellow)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember { mutableStateOf(editing?.name ?: "") }
        var type by remember { mutableStateOf(editing?.type ?: TransactionType.EXPENSE) }
        var amountText by remember { mutableStateOf(editing?.amount?.toString() ?: "") }
        var accountId by remember { mutableLongStateOf(editing?.accountId ?: state.accounts.firstOrNull()?.id ?: 0L) }
        val cats = state.categories.filter {
            it.parentId == null && it.type == (if (type == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE)
        }
        var categoryId by remember { mutableStateOf(editing?.categoryId ?: cats.firstOrNull()?.id) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = BudgetColors.SurfaceCard,
            title = { Text(if (editing == null) "Add Template" else "Edit Template", color = BudgetColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Template name (e.g. Morning Coffee)") }, singleLine = true)
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(TransactionType.EXPENSE, TransactionType.INCOME).forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.name) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        cats.forEach { c ->
                            FilterChip(selected = categoryId == c.id, onClick = { categoryId = c.id }, label = { Text(c.name) })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank() && amt > 0) {
                        onSaveTemplate(
                            TemplateEntity(
                                id = editing?.id ?: 0L,
                                profileId = state.activeProfile.id,
                                name = name.trim(),
                                type = type,
                                amount = amt,
                                accountId = accountId,
                                categoryId = categoryId ?: cats.firstOrNull()?.id,
                                merchant = name.trim()
                            )
                        )
                        showDialog = false
                    }
                }) { Text("Save", color = BudgetColors.AccentYellow, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                Row {
                    editing?.let { t ->
                        TextButton(onClick = { onDeleteTemplate(t); showDialog = false }) { Text("Delete", color = BudgetColors.ExpenseRed) }
                    }
                    TextButton(onClick = { showDialog = false }) { Text("Cancel") }
                }
            }
        )
    }
}

// =========================================================================
// 6. RECURRING TRANSACTIONS SCREEN (matches Screenshot_20261201_180922.png)
// =========================================================================
@Composable
fun RecurringScreen(
    state: BudgetUiState,
    onBack: () -> Unit,
    onSaveRecurring: (RecurringTransactionEntity) -> Unit,
    onDeleteRecurring: (RecurringTransactionEntity) -> Unit,
    onLogNow: (RecurringTransactionEntity) -> Unit
) {
    var editing by remember { mutableStateOf<RecurringTransactionEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    val currency = state.activeProfile.currencyCode

    Column(modifier = Modifier.fillMaxSize().background(BudgetColors.Background)) {
        SubScreenTopBar(
            title = "Recurring Transactions",
            actionText = "Add Recurring",
            onActionClick = { editing = null; showDialog = true },
            onBack = onBack
        )

        if (state.recurring.isEmpty()) {
            EmptyCenterState(
                icon = Icons.Rounded.Repeat,
                title = "No recurring transactions yet",
                subtitle = "Tap Add Recurring to track subscriptions, salaries, and other repeating transactions."
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.recurring, key = { it.id }) { item ->
                    val cat = state.categoryMap[item.categoryId]
                    BudgetCard(modifier = Modifier.fillMaxWidth(), onClick = { editing = item; showDialog = true }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF0E0E11)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(IconRegistry.iconFor(cat?.iconKey), null, tint = IconRegistry.colorFor(cat?.colorHex), modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, color = BudgetColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(
                                    "${item.frequency.displayName} • Next: ${Formatters.formatShortDate(item.nextDueDate)}",
                                    color = BudgetColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    Formatters.formatMoney(item.amount, currency),
                                    color = if (item.type == TransactionType.INCOME) BudgetColors.IncomeGreen else BudgetColors.ExpenseRed,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Log now",
                                    color = BudgetColors.AccentYellow,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable { onLogNow(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var title by remember { mutableStateOf(editing?.title ?: "") }
        var amountText by remember { mutableStateOf(editing?.amount?.toString() ?: "") }
        var type by remember { mutableStateOf(editing?.type ?: TransactionType.EXPENSE) }
        var freq by remember { mutableStateOf(editing?.frequency ?: RecurringFrequency.MONTHLY) }
        var autoLog by remember { mutableStateOf(editing?.autoLog ?: true) }
        val accountId = editing?.accountId ?: state.accounts.firstOrNull()?.id ?: 0L
        val cats = state.categories.filter {
            it.parentId == null && it.type == (if (type == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE)
        }
        var categoryId by remember { mutableStateOf(editing?.categoryId ?: cats.firstOrNull()?.id) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = BudgetColors.SurfaceCard,
            title = { Text(if (editing == null) "Add Recurring" else "Edit Recurring", color = BudgetColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title (e.g. Netflix, Rent, Salary)") }, singleLine = true)
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(TransactionType.EXPENSE, TransactionType.INCOME).forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.name) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RecurringFrequency.entries.forEach { f ->
                            FilterChip(selected = freq == f, onClick = { freq = f }, label = { Text(f.displayName) })
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        cats.forEach { c ->
                            FilterChip(selected = categoryId == c.id, onClick = { categoryId = c.id }, label = { Text(c.name) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Auto-log when due", color = BudgetColors.TextPrimary, fontSize = 14.sp)
                        Switch(
                            checked = autoLog,
                            onCheckedChange = { autoLog = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = BudgetColors.OnAccentYellow, checkedTrackColor = BudgetColors.AccentYellow)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (title.isNotBlank() && amt > 0) {
                        onSaveRecurring(
                            RecurringTransactionEntity(
                                id = editing?.id ?: 0L,
                                profileId = state.activeProfile.id,
                                title = title.trim(),
                                type = type,
                                amount = amt,
                                accountId = accountId,
                                categoryId = categoryId ?: cats.firstOrNull()?.id,
                                merchant = title.trim(),
                                frequency = freq,
                                nextDueDate = editing?.nextDueDate ?: System.currentTimeMillis(),
                                isActive = true,
                                autoLog = autoLog
                            )
                        )
                        showDialog = false
                    }
                }) { Text("Save", color = BudgetColors.AccentYellow, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                Row {
                    editing?.let { r ->
                        TextButton(onClick = { onDeleteRecurring(r); showDialog = false }) { Text("Delete", color = BudgetColors.ExpenseRed) }
                    }
                    TextButton(onClick = { showDialog = false }) { Text("Cancel") }
                }
            }
        )
    }
}
