package com.budgetit.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.budgetit.app.data.db.TransactionEntity
import com.budgetit.app.data.model.TransactionType
import com.budgetit.app.ui.BudgetUiState
import com.budgetit.app.ui.components.BudgetCard
import com.budgetit.app.ui.components.CircleIconButton
import com.budgetit.app.ui.components.TransactionRowItem
import com.budgetit.app.ui.theme.BudgetColors
import com.budgetit.app.util.Formatters
import java.time.YearMonth

enum class TxSortOrder(val label: String) {
    DATE_DESC("Newest First"),
    DATE_ASC("Oldest First"),
    AMOUNT_DESC("Highest Amount"),
    AMOUNT_ASC("Lowest Amount")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    state: BudgetUiState,
    initialSearchOpen: Boolean,
    initialCategoryFilterId: Long?,
    onClearInitialArgs: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit
) {
    val currentMonth = remember { YearMonth.now() }
    val months = remember { (-12..6).map { currentMonth.plusMonths(it.toLong()) } }
    var selectedMonth by remember { mutableStateOf(currentMonth) }
    val monthRowState = rememberLazyListState(initialFirstVisibleItemIndex = 11)

    var searchOpen by remember { mutableStateOf(initialSearchOpen) }
    var searchQuery by remember { mutableStateOf("") }
    var filterType by remember { mutableStateOf<TransactionType?>(null) }
    var filterCategoryId by remember { mutableStateOf(initialCategoryFilterId) }
    var filterAccountId by remember { mutableStateOf<Long?>(null) }
    var filterTagId by remember { mutableStateOf<Long?>(null) }
    var sortOrder by remember { mutableStateOf(TxSortOrder.DATE_DESC) }
    var showSortFilterSheet by remember { mutableStateOf(false) }

    LaunchedEffect(initialSearchOpen, initialCategoryFilterId) {
        if (initialSearchOpen) searchOpen = true
        if (initialCategoryFilterId != null) filterCategoryId = initialCategoryFilterId
        if (initialSearchOpen || initialCategoryFilterId != null) onClearInitialArgs()
    }

    val monthFiltered = remember(
        state.transactions,
        selectedMonth,
        searchQuery,
        filterType,
        filterCategoryId,
        filterAccountId,
        filterTagId,
        sortOrder
    ) {
        val list = state.transactions.filter { tx ->
            val inMonth = if (searchQuery.isNotBlank()) true
            else YearMonth.from(Formatters.toLocalDate(tx.timestamp)) == selectedMonth
            val matchType = filterType == null || tx.type == filterType
            val matchCat = filterCategoryId == null || tx.categoryId == filterCategoryId
            val matchAcc = filterAccountId == null || tx.accountId == filterAccountId || tx.toAccountId == filterAccountId
            val matchTag = filterTagId == null || filterTagId in tx.tagIds
            val matchQuery = if (searchQuery.isBlank()) true else {
                val q = searchQuery.trim().lowercase()
                val catName = state.categoryMap[tx.categoryId]?.name?.lowercase() ?: ""
                val accName = state.accountMap[tx.accountId]?.name?.lowercase() ?: ""
                tx.merchant.lowercase().contains(q) ||
                    tx.notes.lowercase().contains(q) ||
                    catName.contains(q) ||
                    accName.contains(q) ||
                    tx.amount.toString().contains(q)
            }
            inMonth && matchType && matchCat && matchAcc && matchTag && matchQuery
        }
        when (sortOrder) {
            TxSortOrder.DATE_DESC -> list.sortedByDescending { it.timestamp }
            TxSortOrder.DATE_ASC -> list.sortedBy { it.timestamp }
            TxSortOrder.AMOUNT_DESC -> list.sortedByDescending { it.amount }
            TxSortOrder.AMOUNT_ASC -> list.sortedBy { it.amount }
        }
    }

    val totalIncome = remember(monthFiltered) {
        monthFiltered.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    }
    val totalExpense = remember(monthFiltered) {
        monthFiltered.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    }
    val totalNet = totalIncome - totalExpense

    val groupedByDate = remember(monthFiltered, sortOrder) {
        monthFiltered.groupBy { Formatters.toLocalDate(it.timestamp) }.entries.toList()
    }

    val currency = state.activeProfile.currencyCode
    val hide = state.prefs.hideBalances
    val hasActiveFilters = filterType != null || filterCategoryId != null || filterAccountId != null || filterTagId != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudgetColors.Background)
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Transactions",
                    color = BudgetColors.TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = state.activeProfile.name,
                    color = BudgetColors.TextSecondary,
                    fontSize = 13.sp
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircleIconButton(
                    icon = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = if (searchOpen) BudgetColors.AccentYellow else BudgetColors.TextPrimary,
                    onClick = {
                        searchOpen = !searchOpen
                        if (!searchOpen) searchQuery = ""
                    }
                )
                CircleIconButton(
                    icon = Icons.Rounded.SwapVert,
                    contentDescription = "Sort and Filter",
                    tint = if (hasActiveFilters) BudgetColors.AccentYellow else BudgetColors.TextPrimary,
                    onClick = { showSortFilterSheet = true }
                )
            }
        }

        // Expandable Search Bar
        if (searchOpen) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search merchant, category, notes...", color = BudgetColors.TextMuted) },
                singleLine = true,
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, null, tint = BudgetColors.TextSecondary)
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BudgetColors.AccentYellow,
                    unfocusedBorderColor = BudgetColors.CardBorder,
                    focusedContainerColor = BudgetColors.SurfaceCard,
                    unfocusedContainerColor = BudgetColors.SurfaceCard,
                    focusedTextColor = BudgetColors.TextPrimary,
                    unfocusedTextColor = BudgetColors.TextPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        // Horizontal Month Tabs
        LazyRow(
            state = monthRowState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        ) {
            items(months, key = { it.toString() }) { ym ->
                val active = ym == selectedMonth
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { selectedMonth = ym }
                        .padding(vertical = 4.dp)
                ) {
                    Text(
                        text = Formatters.formatMonthTab(ym),
                        color = if (active) BudgetColors.AccentYellow else BudgetColors.TextMuted,
                        fontSize = 14.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .width(64.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (active) BudgetColors.AccentYellow else BudgetColors.Background)
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(BudgetColors.Divider)
        )

        // Active filter chips bar
        if (hasActiveFilters) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filterType?.let { t ->
                    ActiveFilterTag(t.name) { filterType = null }
                }
                filterCategoryId?.let { id ->
                    ActiveFilterTag(state.categoryMap[id]?.name ?: "Category") { filterCategoryId = null }
                }
                filterAccountId?.let { id ->
                    ActiveFilterTag(state.accountMap[id]?.name ?: "Account") { filterAccountId = null }
                }
                filterTagId?.let { id ->
                    ActiveFilterTag("#${state.tagMap[id]?.name ?: "Tag"}") { filterTagId = null }
                }
            }
        }

        // Summary Bar (+ income  - expense  = net)
        BudgetCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            cornerRadius = 14.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Formatters.formatMoney(totalIncome, currency, forcePlus = true, hideBalances = hide),
                    color = BudgetColors.IncomeGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = Formatters.formatMoney(totalExpense, currency, forceMinus = true, hideBalances = hide),
                    color = BudgetColors.ExpenseRed,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "= ${Formatters.formatMoney(totalNet, currency, hideBalances = hide)}",
                    color = BudgetColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Grouped list
        if (groupedByDate.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 100.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No transactions for ${Formatters.formatMonthFull(selectedMonth)}",
                    color = BudgetColors.TextSecondary,
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                groupedByDate.forEach { (date, dayList) ->
                    val dayNet = dayList.sumOf {
                        when (it.type) {
                            TransactionType.INCOME -> it.amount
                            TransactionType.EXPENSE -> -it.amount
                            TransactionType.TRANSFER -> 0.0
                        }
                    }
                    item(key = "hdr_$date") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = Formatters.formatDayHeader(date),
                                color = BudgetColors.TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = Formatters.formatMoney(dayNet, currency, hideBalances = hide),
                                color = BudgetColors.TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    items(dayList, key = { it.id }) { tx ->
                        BudgetCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                            TransactionRowItem(
                                tx = tx,
                                category = state.categoryMap[tx.categoryId],
                                account = state.accountMap[tx.accountId],
                                toAccount = state.accountMap[tx.toAccountId],
                                currencyCode = currency,
                                hideBalances = hide,
                                showDateInSubtitle = false,
                                onClick = { onEditTransaction(tx) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSortFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSortFilterSheet = false },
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sort & Filter", color = BudgetColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Reset",
                        color = BudgetColors.AccentYellow,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable {
                            filterType = null
                            filterCategoryId = null
                            filterAccountId = null
                            filterTagId = null
                            sortOrder = TxSortOrder.DATE_DESC
                        }
                    )
                }

                Text("Sort By", color = BudgetColors.TextSecondary, fontSize = 13.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TxSortOrder.entries.forEach { ord ->
                        FilterChip(
                            selected = sortOrder == ord,
                            onClick = { sortOrder = ord },
                            label = { Text(ord.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BudgetColors.AccentYellowMuted,
                                selectedLabelColor = BudgetColors.AccentYellow
                            )
                        )
                    }
                }

                Text("Type", color = BudgetColors.TextSecondary, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(null to "All", TransactionType.INCOME to "Income", TransactionType.EXPENSE to "Expense", TransactionType.TRANSFER to "Transfer").forEach { (type, lbl) ->
                        FilterChip(
                            selected = filterType == type,
                            onClick = { filterType = type },
                            label = { Text(lbl) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BudgetColors.AccentYellowMuted,
                                selectedLabelColor = BudgetColors.AccentYellow
                            )
                        )
                    }
                }

                if (state.accounts.isNotEmpty()) {
                    Text("Account", color = BudgetColors.TextSecondary, fontSize = 13.sp)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = filterAccountId == null,
                            onClick = { filterAccountId = null },
                            label = { Text("All") }
                        )
                        state.accounts.forEach { acc ->
                            FilterChip(
                                selected = filterAccountId == acc.id,
                                onClick = { filterAccountId = acc.id },
                                label = { Text(acc.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BudgetColors.AccentYellowMuted,
                                    selectedLabelColor = BudgetColors.AccentYellow
                                )
                            )
                        }
                    }
                }

                if (state.tags.isNotEmpty()) {
                    Text("Tag", color = BudgetColors.TextSecondary, fontSize = 13.sp)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = filterTagId == null,
                            onClick = { filterTagId = null },
                            label = { Text("All") }
                        )
                        state.tags.forEach { tag ->
                            FilterChip(
                                selected = filterTagId == tag.id,
                                onClick = { filterTagId = tag.id },
                                label = { Text("#${tag.name}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BudgetColors.AccentYellowMuted,
                                    selectedLabelColor = BudgetColors.AccentYellow
                                )
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun ActiveFilterTag(label: String, onRemove: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = BudgetColors.AccentYellowMuted,
        border = BorderStroke(1.dp, BudgetColors.AccentYellowBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onRemove)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = BudgetColors.AccentYellow, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.Close, null, tint = BudgetColors.AccentYellow, modifier = Modifier.size(13.dp))
        }
    }
}
