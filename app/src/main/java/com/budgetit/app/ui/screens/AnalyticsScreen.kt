package com.budgetit.app.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.budgetit.app.data.db.CategoryEntity
import com.budgetit.app.data.db.TransactionEntity
import com.budgetit.app.data.model.TransactionType
import com.budgetit.app.ui.BudgetUiState
import com.budgetit.app.ui.components.BudgetCard
import com.budgetit.app.ui.components.CalendarDaySummary
import com.budgetit.app.ui.components.CircleIconButton
import com.budgetit.app.ui.components.DayWiseBarChart
import com.budgetit.app.ui.components.DonutSlice
import com.budgetit.app.ui.components.IconRegistry
import com.budgetit.app.ui.components.IncomeExpenseSummaryCard
import com.budgetit.app.ui.components.InteractiveCalendarCard
import com.budgetit.app.ui.components.MultiCategoryDonutChart
import com.budgetit.app.ui.components.TransactionRowItem
import com.budgetit.app.ui.components.TrendBarEntry
import com.budgetit.app.ui.theme.BudgetColors
import com.budgetit.app.util.Formatters
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class AnalyticsRange(val label: String) {
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Year"),
    CUSTOM("Custom")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    state: BudgetUiState,
    onExportPdf: (periodLabel: String, transactions: List<TransactionEntity>) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit
) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }

    var range by remember { mutableStateOf(AnalyticsRange.MONTH) }
    var periodOffset by remember { mutableIntStateOf(0) }
    var customStart by remember { mutableStateOf(today.withDayOfMonth(1)) }
    var customEnd by remember { mutableStateOf(today) }

    var filterAccountId by remember { mutableStateOf<Long?>(null) }
    var showFilterSheet by remember { mutableStateOf(false) }

    var trendModeExpense by remember { mutableStateOf(true) }
    var totalModeExpense by remember { mutableStateOf(true) }
    var accountsModeExpense by remember { mutableStateOf(true) }

    var drilldownCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var selectedCalendarDate by remember { mutableStateOf<LocalDate?>(null) }

    val (startDate, endDate, periodLabel) = remember(range, periodOffset, customStart, customEnd) {
        when (range) {
            AnalyticsRange.WEEK -> {
                val baseStart = today.minusDays((today.dayOfWeek.value - 1).toLong()).plusWeeks(periodOffset.toLong())
                val end = baseStart.plusDays(6)
                val fmt = DateTimeFormatter.ofPattern("MMM d", Locale.US)
                Triple(baseStart, end, "${baseStart.format(fmt)} – ${end.format(fmt)}, ${end.year}")
            }
            AnalyticsRange.MONTH -> {
                val ym = YearMonth.now().plusMonths(periodOffset.toLong())
                Triple(ym.atDay(1), ym.atEndOfMonth(), Formatters.formatMonthFull(ym))
            }
            AnalyticsRange.YEAR -> {
                val yr = today.year + periodOffset
                Triple(LocalDate.of(yr, 1, 1), LocalDate.of(yr, 12, 31), yr.toString())
            }
            AnalyticsRange.CUSTOM -> {
                val s = minOf(customStart, customEnd)
                val e = maxOf(customStart, customEnd)
                val fmt = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
                Triple(s, e, "${s.format(fmt)} – ${e.format(fmt)}")
            }
        }
    }

    val zone = ZoneId.systemDefault()
    val filteredTxs = remember(state.transactions, startDate, endDate, filterAccountId) {
        val sMillis = startDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val eMillis = endDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        state.transactions.filter { tx ->
            tx.timestamp in sMillis until eMillis &&
                (filterAccountId == null || tx.accountId == filterAccountId || tx.toAccountId == filterAccountId)
        }
    }

    val income = remember(filteredTxs) { filteredTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount } }
    val expense = remember(filteredTxs) { filteredTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount } }

    // Day-wise / Month-wise Trend bars
    val trendBars = remember(filteredTxs, startDate, endDate, range, trendModeExpense) {
        val targetType = if (trendModeExpense) TransactionType.EXPENSE else TransactionType.INCOME
        val matching = filteredTxs.filter { it.type == targetType }
        if (range == AnalyticsRange.YEAR) {
            val year = startDate.year
            val shortM = DateTimeFormatter.ofPattern("MMM", Locale.US)
            (1..12).map { m ->
                val ym = YearMonth.of(year, m)
                val sum = matching.filter { YearMonth.from(Formatters.toLocalDate(it.timestamp)) == ym }.sumOf { it.amount }
                TrendBarEntry(ym.atDay(1).format(shortM), Formatters.formatMonthFull(ym), sum)
            }
        } else {
            val days = generateSequence(startDate) { d -> if (d < endDate) d.plusDays(1) else null }.toList()
            val byDate = matching.groupBy { Formatters.toLocalDate(it.timestamp) }
            days.map { d ->
                val sum = byDate[d]?.sumOf { it.amount } ?: 0.0
                TrendBarEntry(Formatters.formatDayMonth(d), Formatters.formatDayHeader(d), sum)
            }
        }
    }

    val calendarYm = remember(startDate) { YearMonth.from(startDate) }
    val dailySummaries = remember(state.transactions, calendarYm, filterAccountId) {
        state.transactions
            .filter { filterAccountId == null || it.accountId == filterAccountId }
            .groupBy { Formatters.toLocalDate(it.timestamp) }
            .filterKeys { YearMonth.from(it) == calendarYm }
            .mapValues { (d, list) ->
                CalendarDaySummary(
                    date = d,
                    income = list.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
                    expense = list.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount },
                    count = list.size
                )
            }
    }

    // Category Breakdown (Total Trend)
    val categoryBreakdown = remember(filteredTxs, totalModeExpense, state.categoryMap) {
        val targetType = if (totalModeExpense) TransactionType.EXPENSE else TransactionType.INCOME
        filteredTxs
            .filter { it.type == targetType }
            .groupBy { it.categoryId }
            .map { (catId, txs) ->
                val cat = state.categoryMap[catId]
                Triple(cat, txs.sumOf { it.amount }, txs.size)
            }
            .sortedByDescending { it.second }
    }
    val categoryTotal = remember(categoryBreakdown) { categoryBreakdown.sumOf { it.second } }

    // Accounts Breakdown
    val accountsBreakdown = remember(filteredTxs, accountsModeExpense, state.accountMap) {
        val targetType = if (accountsModeExpense) TransactionType.EXPENSE else TransactionType.INCOME
        filteredTxs
            .filter { it.type == targetType }
            .groupBy { it.accountId }
            .map { (accId, txs) ->
                val acc = state.accountMap[accId]
                Pair(acc, txs.sumOf { it.amount })
            }
            .sortedByDescending { it.second }
    }
    val accountsTotal = remember(accountsBreakdown) { accountsBreakdown.sumOf { it.second } }

    val currency = state.activeProfile.currencyCode
    val hide = state.prefs.hideBalances

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BudgetColors.Background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item(key = "hdr") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Analytics",
                        color = BudgetColors.TextPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = state.activeProfile.name + (filterAccountId?.let { " • ${state.accountMap[it]?.name}" } ?: ""),
                        color = BudgetColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircleIconButton(
                        icon = Icons.Rounded.IosShare,
                        contentDescription = "Export PDF Report",
                        onClick = { onExportPdf(periodLabel, filteredTxs) }
                    )
                    CircleIconButton(
                        icon = Icons.Rounded.FilterList,
                        contentDescription = "Filter Analytics",
                        tint = if (filterAccountId != null) BudgetColors.AccentYellow else BudgetColors.TextPrimary,
                        onClick = { showFilterSheet = true }
                    )
                }
            }
        }

        // Week / Month / Year / Custom Segmented Pill (All Unlocked!)
        item(key = "range_tabs") {
            Surface(
                shape = CircleShape,
                color = BudgetColors.SurfaceCard,
                border = BorderStroke(1.dp, BudgetColors.CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                ) {
                    AnalyticsRange.entries.forEach { r ->
                        val active = r == range
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (active) BudgetColors.SurfaceCardElevated else Color.Transparent)
                                .clickable {
                                    range = r
                                    periodOffset = 0
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = r.label,
                                color = if (active) BudgetColors.TextPrimary else BudgetColors.TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Period Navigator or Custom Date Picker Row
        item(key = "period_nav") {
            if (range == AnalyticsRange.CUSTOM) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BudgetCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 14.dp,
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, y, m, d -> customStart = LocalDate.of(y, m + 1, d) },
                                customStart.year,
                                customStart.monthValue - 1,
                                customStart.dayOfMonth
                            ).show()
                        }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("From", color = BudgetColors.TextMuted, fontSize = 11.sp)
                            Text(
                                Formatters.formatShortDate(customStart.atStartOfDay(zone).toInstant().toEpochMilli()),
                                color = BudgetColors.AccentYellow,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                    BudgetCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 14.dp,
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, y, m, d -> customEnd = LocalDate.of(y, m + 1, d) },
                                customEnd.year,
                                customEnd.monthValue - 1,
                                customEnd.dayOfMonth
                            ).show()
                        }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("To", color = BudgetColors.TextMuted, fontSize = 11.sp)
                            Text(
                                Formatters.formatShortDate(customEnd.atStartOfDay(zone).toInstant().toEpochMilli()),
                                color = BudgetColors.AccentYellow,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            } else {
                BudgetCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous",
                            tint = BudgetColors.TextPrimary,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { periodOffset-- }
                                .padding(2.dp)
                        )
                        Text(
                            text = periodLabel,
                            color = BudgetColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next",
                            tint = BudgetColors.TextPrimary,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { periodOffset++ }
                                .padding(2.dp)
                        )
                    }
                }
            }
        }

        // Income / Expense Donut Summary
        item(key = "summary") {
            IncomeExpenseSummaryCard(
                income = income,
                expense = expense,
                currencyCode = currency,
                hideBalances = hide
            )
        }

        // Day-wise Trend
        item(key = "trend") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (range == AnalyticsRange.YEAR) "Month-wise Trend" else "Day-wise Trend",
                    color = BudgetColors.TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                BudgetCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ExpenseIncomePillSwitch(
                            isExpense = trendModeExpense,
                            onChange = { trendModeExpense = it }
                        )
                        Spacer(Modifier.height(16.dp))
                        DayWiseBarChart(
                            entries = trendBars,
                            barColor = if (trendModeExpense) BudgetColors.ExpenseRed else BudgetColors.IncomeGreen,
                            currencyCode = currency,
                            hideBalances = hide
                        )
                    }
                }
            }
        }

        // Calendar (Unlocked!)
        item(key = "calendar") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Calendar",
                    color = BudgetColors.TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                InteractiveCalendarCard(
                    yearMonth = calendarYm,
                    dailySummaries = dailySummaries,
                    weekStartsMonday = state.prefs.weekStartsMonday,
                    currencyCode = currency,
                    hideBalances = hide,
                    onDayClick = { selectedCalendarDate = it }
                )
            }
        }

        // Total Trend (Multi-segment Category Donut + Breakdown)
        item(key = "total_trend") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Total Trend",
                    color = BudgetColors.TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                BudgetCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ExpenseIncomePillSwitch(
                            isExpense = totalModeExpense,
                            onChange = { totalModeExpense = it }
                        )
                        Spacer(Modifier.height(20.dp))
                        MultiCategoryDonutChart(
                            slices = categoryBreakdown.map { (cat, amt, _) ->
                                DonutSlice(
                                    label = cat?.name ?: "Other",
                                    value = amt,
                                    color = IconRegistry.colorFor(cat?.colorHex)
                                )
                            }
                        )
                        Spacer(Modifier.height(20.dp))
                        if (categoryBreakdown.isEmpty()) {
                            Text(
                                text = "No ${if (totalModeExpense) "expenses" else "income"} in this period",
                                color = BudgetColors.TextSecondary,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            categoryBreakdown.forEach { (cat, amt, _) ->
                                val pct = if (categoryTotal > 0) (amt / categoryTotal) * 100.0 else 0.0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { if (cat != null) drilldownCategory = cat }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF0E0E11)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = IconRegistry.iconFor(cat?.iconKey),
                                            contentDescription = null,
                                            tint = IconRegistry.colorFor(cat?.colorHex),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cat?.name ?: "Uncategorized",
                                            color = BudgetColors.TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${"%.1f".format(pct)}% of total",
                                            color = BudgetColors.TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Text(
                                        text = Formatters.formatMoney(amt, currency, compactWhole = true, hideBalances = hide),
                                        color = BudgetColors.TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        Icons.Rounded.ChevronRight,
                                        null,
                                        tint = BudgetColors.TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider(color = BudgetColors.Divider)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = Formatters.formatMoney(categoryTotal, currency, compactWhole = true, hideBalances = hide),
                                    color = BudgetColors.TextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Accounts Breakdown
        item(key = "accounts_breakdown") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Accounts",
                    color = BudgetColors.TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                BudgetCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ExpenseIncomePillSwitch(
                            isExpense = accountsModeExpense,
                            onChange = { accountsModeExpense = it }
                        )
                        Spacer(Modifier.height(14.dp))
                        if (accountsBreakdown.isEmpty()) {
                            Text(
                                text = "No account activity in this period",
                                color = BudgetColors.TextSecondary,
                                fontSize = 13.sp
                            )
                        } else {
                            accountsBreakdown.forEach { (acc, amt) ->
                                val pct = if (accountsTotal > 0) (amt / accountsTotal) * 100.0 else 0.0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF0E0E11)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = IconRegistry.iconFor(acc?.iconKey ?: "cash"),
                                            contentDescription = null,
                                            tint = IconRegistry.colorFor(acc?.colorHex ?: 0xFF1DB985L),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = acc?.name ?: "Account",
                                            color = BudgetColors.TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${"%.1f".format(pct)}% of total",
                                            color = BudgetColors.TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Text(
                                        text = Formatters.formatMoney(amt, currency, compactWhole = true, hideBalances = hide),
                                        color = BudgetColors.TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider(color = BudgetColors.Divider)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = Formatters.formatMoney(accountsTotal, currency, compactWhole = true, hideBalances = hide),
                                    color = BudgetColors.TextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Account Filter Bottom Sheet
    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = BudgetColors.SurfaceCard,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Filter by Account", color = BudgetColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterAccountId == null,
                        onClick = { filterAccountId = null; showFilterSheet = false },
                        label = { Text("All Accounts") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BudgetColors.AccentYellowMuted,
                            selectedLabelColor = BudgetColors.AccentYellow
                        )
                    )
                    state.accounts.forEach { acc ->
                        FilterChip(
                            selected = filterAccountId == acc.id,
                            onClick = { filterAccountId = acc.id; showFilterSheet = false },
                            label = { Text(acc.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BudgetColors.AccentYellowMuted,
                                selectedLabelColor = BudgetColors.AccentYellow
                            )
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    // Category Drilldown Sheet
    drilldownCategory?.let { cat ->
        val catTxs = filteredTxs.filter { it.categoryId == cat.id }
        ModalBottomSheet(
            onDismissRequest = { drilldownCategory = null },
            containerColor = BudgetColors.SurfaceCard,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "${cat.name} ($periodLabel)",
                    color = BudgetColors.TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                catTxs.forEach { tx ->
                    TransactionRowItem(
                        tx = tx,
                        category = cat,
                        account = state.accountMap[tx.accountId],
                        toAccount = state.accountMap[tx.toAccountId],
                        currencyCode = currency,
                        hideBalances = hide,
                        showDateInSubtitle = true,
                        onClick = {
                            drilldownCategory = null
                            onEditTransaction(tx)
                        }
                    )
                    HorizontalDivider(color = BudgetColors.Divider)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // Calendar Day Sheet
    selectedCalendarDate?.let { date ->
        val dayTxs = state.transactions.filter { Formatters.toLocalDate(it.timestamp) == date }
        ModalBottomSheet(
            onDismissRequest = { selectedCalendarDate = null },
            containerColor = BudgetColors.SurfaceCard,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                Text(Formatters.formatDayHeader(date), color = BudgetColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(10.dp))
                if (dayTxs.isEmpty()) {
                    Text("No transactions on this day.", color = BudgetColors.TextSecondary, fontSize = 13.sp)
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
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun ExpenseIncomePillSwitch(
    isExpense: Boolean,
    onChange: (Boolean) -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color(0xFF0E0E11),
        border = BorderStroke(1.dp, BudgetColors.CardBorder)
    ) {
        Row(modifier = Modifier.padding(3.dp)) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isExpense) BudgetColors.SurfaceCardElevated else Color.Transparent)
                    .clickable { onChange(true) }
                    .padding(horizontal = 24.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "Expense",
                    color = if (isExpense) BudgetColors.TextPrimary else BudgetColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = if (isExpense) FontWeight.Bold else FontWeight.Medium
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (!isExpense) BudgetColors.SurfaceCardElevated else Color.Transparent)
                    .clickable { onChange(false) }
                    .padding(horizontal = 24.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "Income",
                    color = if (!isExpense) BudgetColors.TextPrimary else BudgetColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = if (!isExpense) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}
