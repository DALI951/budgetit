package com.budgetit.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.budgetit.app.data.db.CategoryEntity
import com.budgetit.app.data.db.RecurringTransactionEntity
import com.budgetit.app.data.db.TransactionEntity
import com.budgetit.app.data.model.CategoryType
import com.budgetit.app.data.model.DashboardSection
import com.budgetit.app.data.model.TransactionType
import com.budgetit.app.ui.BudgetUiState
import com.budgetit.app.ui.components.BudgetCard
import com.budgetit.app.ui.components.CalendarDaySummary
import com.budgetit.app.ui.components.CircleIconButton
import com.budgetit.app.ui.components.IconRegistry
import com.budgetit.app.ui.components.IncomeExpenseSummaryCard
import com.budgetit.app.ui.components.InteractiveCalendarCard
import com.budgetit.app.ui.components.ProfileAvatarBadge
import com.budgetit.app.ui.components.TransactionRowItem
import com.budgetit.app.ui.theme.BudgetColors
import com.budgetit.app.util.Formatters
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

enum class DashboardPeriod(val label: String) {
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    THIS_YEAR("This Year"),
    ALL_TIME("All Time")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: BudgetUiState,
    onOpenProfileSwitcher: () -> Unit,
    onOpenSearch: () -> Unit,
    onToggleHideBalances: () -> Unit,
    onQuickAdd: (TransactionType, Long?) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenCategoryFilter: (Long) -> Unit,
    onOpenRecurring: () -> Unit,
    onLogRecurring: (RecurringTransactionEntity) -> Unit,
    onOpenTemplates: () -> Unit,
    onSaveDashboardLayout: (List<DashboardSection>, Set<DashboardSection>) -> Unit
) {
    var period by remember { mutableStateOf(DashboardPeriod.THIS_MONTH) }
    var periodMenuExpanded by remember { mutableStateOf(false) }
    var calendarMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedCalendarDate by remember { mutableStateOf<LocalDate?>(null) }
    var showCustomizeSheet by remember { mutableStateOf(false) }

    val zone = ZoneId.systemDefault()
    val today = LocalDate.now()
    val filteredTxs = remember(state.transactions, period) {
        val startDate = when (period) {
            DashboardPeriod.THIS_WEEK -> today.minusDays((today.dayOfWeek.value - 1).toLong())
            DashboardPeriod.THIS_MONTH -> today.withDayOfMonth(1)
            DashboardPeriod.THIS_YEAR -> today.withDayOfYear(1)
            DashboardPeriod.ALL_TIME -> null
        }
        val startMillis = startDate?.atStartOfDay(zone)?.toInstant()?.toEpochMilli()
        if (startMillis == null) state.transactions
        else state.transactions.filter { it.timestamp >= startMillis }
    }

    val periodIncome = remember(filteredTxs) {
        filteredTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    }
    val periodExpense = remember(filteredTxs) {
        filteredTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    }

    // Categories carousel (top-level expense categories, sorted by spending descending then sortOrder)
    val expenseCategories = remember(state.categories, filteredTxs) {
        val tops = state.categories.filter { it.type == CategoryType.EXPENSE && it.parentId == null }
        tops.map { cat ->
            val txs = filteredTxs.filter { it.type == TransactionType.EXPENSE && it.categoryId == cat.id }
            Triple(cat, txs.sumOf { it.amount }, txs.size)
        }.sortedWith(compareByDescending<Triple<CategoryEntity, Double, Int>> { it.second }.thenBy { it.first.sortOrder })
    }

    // Calendar daily summaries for calendarMonth
    val dailySummaries = remember(state.transactions, calendarMonth) {
        state.transactions
            .groupBy { Formatters.toLocalDate(it.timestamp) }
            .filterKeys { YearMonth.from(it) == calendarMonth }
            .mapValues { (date, list) ->
                CalendarDaySummary(
                    date = date,
                    income = list.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
                    expense = list.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount },
                    count = list.size
                )
            }
    }

    val monthStartMillis = remember {
        today.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
    }
    val thisMonthExpenses = remember(state.transactions) {
        state.transactions.filter { it.type == TransactionType.EXPENSE && it.timestamp >= monthStartMillis }
    }

    val currency = state.activeProfile.currencyCode
    val hide = state.prefs.hideBalances
    val visibleSections = remember(state.prefs.dashboardOrder, state.prefs.hiddenDashboardSections) {
        state.prefs.dashboardOrder.filter { it !in state.prefs.hiddenDashboardSections }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BudgetColors.Background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    ProfileAvatarBadge(
                        initial = state.activeProfile.initial,
                        accentColor = Color(state.activeProfile.accentColorHex),
                        size = 42.dp,
                        onClick = onOpenProfileSwitcher
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = state.activeProfile.name,
                            color = BudgetColors.TextPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable(onClick = onOpenProfileSwitcher)
                        )
                        Box {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { periodMenuExpanded = true }
                            ) {
                                Text(
                                    text = period.label,
                                    color = BudgetColors.TextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Change period",
                                    tint = BudgetColors.TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = periodMenuExpanded,
                                onDismissRequest = { periodMenuExpanded = false },
                                containerColor = BudgetColors.SurfaceCardElevated
                            ) {
                                DashboardPeriod.entries.forEach { p ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = p.label,
                                                color = if (p == period) BudgetColors.AccentYellow else BudgetColors.TextPrimary,
                                                fontWeight = if (p == period) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            period = p
                                            periodMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircleIconButton(
                        icon = if (hide) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = "Toggle balance privacy",
                        tint = if (hide) BudgetColors.AccentYellow else BudgetColors.TextPrimary,
                        onClick = onToggleHideBalances
                    )
                    CircleIconButton(
                        icon = Icons.Rounded.Search,
                        contentDescription = "Search transactions",
                        onClick = onOpenSearch
                    )
                }
            }
        }

        // Dynamic customized sections
        visibleSections.forEach { section ->
            when (section) {
                DashboardSection.SUMMARY -> {
                    item(key = "sec_summary") {
                        IncomeExpenseSummaryCard(
                            income = periodIncome,
                            expense = periodExpense,
                            currencyCode = currency,
                            hideBalances = hide
                        )
                    }
                }

                DashboardSection.QUICK_ACTIONS -> {
                    item(key = "sec_quick") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionPill(
                                label = "Add Income",
                                icon = Icons.Rounded.AddCircle,
                                iconTint = BudgetColors.IncomeGreen,
                                onClick = { onQuickAdd(TransactionType.INCOME, null) }
                            )
                            QuickActionPill(
                                label = "Add Expense",
                                icon = Icons.Rounded.RemoveCircle,
                                iconTint = BudgetColors.ExpenseRed,
                                onClick = { onQuickAdd(TransactionType.EXPENSE, null) }
                            )
                            QuickActionPill(
                                label = "Add Transfer",
                                icon = Icons.Rounded.SwapHoriz,
                                iconTint = BudgetColors.TransferBlue,
                                onClick = { onQuickAdd(TransactionType.TRANSFER, null) }
                            )
                            QuickActionPill(
                                label = "Templates",
                                icon = Icons.Rounded.Bolt,
                                iconTint = BudgetColors.AccentYellow,
                                onClick = onOpenTemplates
                            )
                        }
                    }
                }

                DashboardSection.BUDGET -> {
                    item(key = "sec_budget") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Budget",
                                    color = BudgetColors.TextPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (state.budgets.isNotEmpty()) {
                                    Text(
                                        text = "Manage",
                                        color = BudgetColors.AccentYellow,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.clickable(onClick = onOpenBudgets)
                                    )
                                }
                            }

                            if (state.budgets.isEmpty()) {
                                BudgetCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = onOpenBudgets
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 26.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = BudgetColors.TextSecondary,
                                            modifier = Modifier.size(34.dp)
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = "No monthly budget yet",
                                            color = BudgetColors.TextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Add a monthly budget to track your expenses and stay on top of your finances",
                                            color = BudgetColors.TextSecondary,
                                            fontSize = 13.sp,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.AddCircleOutline,
                                                contentDescription = null,
                                                tint = BudgetColors.AccentYellow,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Add Monthly Budget",
                                                color = BudgetColors.AccentYellow,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    state.budgets.take(3).forEach { budget ->
                                        val spent = if (budget.categoryId == null) {
                                            thisMonthExpenses.sumOf { it.amount }
                                        } else {
                                            thisMonthExpenses.filter { it.categoryId == budget.categoryId }.sumOf { it.amount }
                                        }
                                        val ratio = if (budget.amountLimit > 0) (spent / budget.amountLimit).toFloat() else 0f
                                        val isOver = spent > budget.amountLimit
                                        val isWarn = ratio >= (budget.alertThresholdPercent / 100f)
                                        val barColor = when {
                                            isOver -> BudgetColors.ExpenseRed
                                            isWarn -> BudgetColors.WarningAmber
                                            else -> BudgetColors.IncomeGreen
                                        }
                                        BudgetCard(
                                            modifier = Modifier.fillMaxWidth(),
                                            onClick = onOpenBudgets
                                        ) {
                                            Column(modifier = Modifier.padding(16.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column {
                                                        Text(
                                                            text = budget.name,
                                                            color = BudgetColors.TextPrimary,
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 15.sp
                                                        )
                                                        Text(
                                                            text = budget.categoryId?.let { state.categoryMap[it]?.name } ?: "All Categories • ${budget.period.displayName}",
                                                            color = BudgetColors.TextSecondary,
                                                            fontSize = 12.sp
                                                        )
                                                    }
                                                    Text(
                                                        text = "${(ratio * 100).toInt()}%",
                                                        color = barColor,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp
                                                    )
                                                }
                                                Spacer(Modifier.height(10.dp))
                                                LinearProgressIndicator(
                                                    progress = { ratio.coerceIn(0f, 1f) },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(7.dp)
                                                        .clip(RoundedCornerShape(4.dp)),
                                                    color = barColor,
                                                    trackColor = BudgetColors.SurfaceCardElevated
                                                )
                                                Spacer(Modifier.height(8.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "Spent: ${Formatters.formatMoney(spent, currency, hideBalances = hide)}",
                                                        color = BudgetColors.TextSecondary,
                                                        fontSize = 12.sp
                                                    )
                                                    val remaining = budget.amountLimit - spent
                                                    Text(
                                                        text = if (remaining >= 0) {
                                                            "Left: ${Formatters.formatMoney(remaining, currency, hideBalances = hide)}"
                                                        } else {
                                                            "Over by ${Formatters.formatMoney(-remaining, currency, hideBalances = hide)}"
                                                        },
                                                        color = if (remaining >= 0) BudgetColors.TextPrimary else BudgetColors.ExpenseRed,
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
                    }
                }

                DashboardSection.CATEGORIES -> {
                    item(key = "sec_categories") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Categories",
                                color = BudgetColors.TextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(expenseCategories, key = { it.first.id }) { (cat, spent, count) ->
                                    val pct = if (periodExpense > 0) ((spent / periodExpense) * 100.0).toInt() else 0
                                    val catColor = IconRegistry.colorFor(cat.colorHex)
                                    BudgetCard(
                                        modifier = Modifier.width(178.dp),
                                        onClick = { onOpenCategoryFilter(cat.id) }
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFF0E0E11)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = IconRegistry.iconFor(cat.iconKey),
                                                        contentDescription = null,
                                                        tint = catColor,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Spacer(Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = cat.name,
                                                        color = BudgetColors.TextPrimary,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "$pct% of total",
                                                        color = BudgetColors.TextSecondary,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(14.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.Bottom
                                            ) {
                                                Column {
                                                    Text(
                                                        text = Formatters.formatMoney(spent, currency, compactWhole = true, hideBalances = hide),
                                                        color = BudgetColors.TextPrimary,
                                                        fontSize = 18.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "$count ${if (count == 1) "Transaction" else "Transactions"}",
                                                        color = BudgetColors.TextMuted,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                                // Small category progress ring
                                                Canvas(modifier = Modifier.size(36.dp)) {
                                                    val sw = 3.5.dp.toPx()
                                                    val inset = sw / 2f
                                                    val arcSz = Size(size.width - sw, size.height - sw)
                                                    drawArc(
                                                        color = Color(0xFF28282E),
                                                        startAngle = 0f,
                                                        sweepAngle = 360f,
                                                        useCenter = false,
                                                        topLeft = Offset(inset, inset),
                                                        size = arcSz,
                                                        style = Stroke(width = sw)
                                                    )
                                                    if (pct > 0) {
                                                        drawArc(
                                                            color = catColor,
                                                            startAngle = -90f,
                                                            sweepAngle = (pct / 100f) * 360f,
                                                            useCenter = false,
                                                            topLeft = Offset(inset, inset),
                                                            size = arcSz,
                                                            style = Stroke(width = sw, cap = StrokeCap.Round)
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
                }

                DashboardSection.CALENDAR -> {
                    item(key = "sec_calendar") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Calendar",
                                color = BudgetColors.TextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            InteractiveCalendarCard(
                                yearMonth = calendarMonth,
                                dailySummaries = dailySummaries,
                                weekStartsMonday = state.prefs.weekStartsMonday,
                                currencyCode = currency,
                                hideBalances = hide,
                                onMonthChange = { calendarMonth = it },
                                onDayClick = { selectedCalendarDate = it }
                            )
                        }
                    }
                }

                DashboardSection.RECENT_TRANSACTIONS -> {
                    item(key = "sec_recent") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Recent Transactions",
                                color = BudgetColors.TextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            val recent = state.transactions.take(5)
                            if (recent.isEmpty()) {
                                BudgetCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "No transactions yet. Tap + to add your first entry.",
                                        color = BudgetColors.TextSecondary,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(20.dp)
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    recent.forEach { tx ->
                                        BudgetCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                                            TransactionRowItem(
                                                tx = tx,
                                                category = state.categoryMap[tx.categoryId],
                                                account = state.accountMap[tx.accountId],
                                                toAccount = state.accountMap[tx.toAccountId],
                                                currencyCode = currency,
                                                hideBalances = hide,
                                                showDateInSubtitle = true,
                                                onClick = { onEditTransaction(tx) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                DashboardSection.RECURRING_TRANSACTIONS -> {
                    item(key = "sec_recurring") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Recurring Transactions",
                                    color = BudgetColors.TextPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (state.recurring.isNotEmpty()) {
                                    Text(
                                        text = "Manage",
                                        color = BudgetColors.AccentYellow,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.clickable(onClick = onOpenRecurring)
                                    )
                                }
                            }

                            if (state.recurring.isEmpty()) {
                                BudgetCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenRecurring) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(BudgetColors.SurfaceCardElevated),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Repeat,
                                                contentDescription = null,
                                                tint = BudgetColors.TextSecondary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = "No recurring transactions",
                                            color = BudgetColors.TextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Track subscriptions, bills and regular income all in one place",
                                            color = BudgetColors.TextSecondary,
                                            fontSize = 13.sp,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = BudgetColors.SurfaceCardElevated,
                                            border = BorderStroke(1.dp, BudgetColors.CardBorder)
                                        ) {
                                            Text(
                                                text = "+ Add recurring",
                                                color = BudgetColors.TextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    state.recurring.take(3).forEach { rec ->
                                        BudgetCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable(onClick = onOpenRecurring)
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val cat = state.categoryMap[rec.categoryId]
                                                Box(
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFF0E0E11)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = IconRegistry.iconFor(cat?.iconKey),
                                                        contentDescription = null,
                                                        tint = IconRegistry.colorFor(cat?.colorHex),
                                                        modifier = Modifier.size(19.dp)
                                                    )
                                                }
                                                Spacer(Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = rec.title,
                                                        color = BudgetColors.TextPrimary,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 14.sp
                                                    )
                                                    Text(
                                                        text = "${rec.frequency.displayName} • Next: ${Formatters.formatShortDate(rec.nextDueDate)}",
                                                        color = BudgetColors.TextSecondary,
                                                        fontSize = 12.sp
                                                    )
                                                }
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(
                                                        text = Formatters.formatMoney(rec.amount, currency, hideBalances = hide),
                                                        color = if (rec.type == TransactionType.INCOME) BudgetColors.IncomeGreen else BudgetColors.ExpenseRed,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp
                                                    )
                                                    Text(
                                                        text = "Log now",
                                                        color = BudgetColors.AccentYellow,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.clickable { onLogRecurring(rec) }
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
            }
        }

        // Customize Dashboard Link
        item(key = "customize_btn") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Customize Dashboard",
                    color = BudgetColors.AccentYellow,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showCustomizeSheet = true }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }

    // Calendar Day Details Bottom Sheet
    selectedCalendarDate?.let { date ->
        val dayTxs = state.transactions.filter { Formatters.toLocalDate(it.timestamp) == date }
        ModalBottomSheet(
            onDismissRequest = { selectedCalendarDate = null },
            containerColor = BudgetColors.SurfaceCard,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = Formatters.formatDayHeader(date),
                        color = BudgetColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BudgetColors.AccentYellowMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val millis = date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
                                selectedCalendarDate = null
                                onQuickAdd(TransactionType.EXPENSE, millis)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = BudgetColors.AccentYellow, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add", color = BudgetColors.AccentYellow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (dayTxs.isEmpty()) {
                    Text(
                        text = "No transactions recorded on this day.",
                        color = BudgetColors.TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    dayTxs.forEach { tx ->
                        TransactionRowItem(
                            tx = tx,
                            category = state.categoryMap[tx.categoryId],
                            account = state.accountMap[tx.accountId],
                            toAccount = state.accountMap[tx.toAccountId],
                            currencyCode = currency,
                            hideBalances = hide,
                            showDateInSubtitle = false,
                            onClick = {
                                selectedCalendarDate = null
                                onEditTransaction(tx)
                            }
                        )
                        HorizontalDivider(color = BudgetColors.Divider)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // Customize Dashboard Bottom Sheet
    if (showCustomizeSheet) {
        var order by remember(state.prefs.dashboardOrder) { mutableStateOf(state.prefs.dashboardOrder) }
        var hidden by remember(state.prefs.hiddenDashboardSections) { mutableStateOf(state.prefs.hiddenDashboardSections) }

        ModalBottomSheet(
            onDismissRequest = { showCustomizeSheet = false },
            containerColor = BudgetColors.SurfaceCard,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Customize Dashboard",
                        color = BudgetColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Save",
                        color = BudgetColors.AccentYellow,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onSaveDashboardLayout(order, hidden)
                                showCustomizeSheet = false
                            }
                            .padding(8.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                order.forEachIndexed { idx, sec ->
                    val isVisible = sec !in hidden
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (idx > 0) {
                                    val m = order.toMutableList()
                                    val item = m.removeAt(idx)
                                    m.add(idx - 1, item)
                                    order = m
                                }
                            },
                            enabled = idx > 0
                        ) {
                            Icon(
                                Icons.Rounded.ArrowUpward,
                                "Move up",
                                tint = if (idx > 0) BudgetColors.TextPrimary else BudgetColors.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (idx < order.lastIndex) {
                                    val m = order.toMutableList()
                                    val item = m.removeAt(idx)
                                    m.add(idx + 1, item)
                                    order = m
                                }
                            },
                            enabled = idx < order.lastIndex
                        ) {
                            Icon(
                                Icons.Rounded.ArrowDownward,
                                "Move down",
                                tint = if (idx < order.lastIndex) BudgetColors.TextPrimary else BudgetColors.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = sec.label,
                            color = BudgetColors.TextPrimary,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = isVisible,
                            onCheckedChange = { checked ->
                                hidden = if (checked) hidden - sec else hidden + sec
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = BudgetColors.OnAccentYellow,
                                checkedTrackColor = BudgetColors.AccentYellow
                            )
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = BudgetColors.SurfaceCard,
        border = BorderStroke(1.dp, BudgetColors.CardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                color = BudgetColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
