package com.budgetit.app.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.budgetit.app.data.db.TransactionEntity
import com.budgetit.app.data.model.AccountType
import com.budgetit.app.data.model.CategoryType
import com.budgetit.app.data.model.TransactionType
import com.budgetit.app.ui.BudgetUiState
import com.budgetit.app.ui.components.IconRegistry
import com.budgetit.app.ui.theme.BudgetColors
import com.budgetit.app.util.CalculatorEngine
import com.budgetit.app.util.Formatters
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionScreen(
    state: BudgetUiState,
    editingTransaction: TransactionEntity?,
    initialType: TransactionType,
    initialTimestamp: Long?,
    onSave: (TransactionEntity) -> Unit,
    onDelete: ((TransactionEntity) -> Unit)?,
    onQuickCreateAccount: (String, AccountType) -> Unit,
    onQuickCreateCategory: (String, CategoryType) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()

    var txType by remember { mutableStateOf(editingTransaction?.type ?: initialType) }
    var timestamp by remember {
        mutableLongStateOf(editingTransaction?.timestamp ?: initialTimestamp ?: System.currentTimeMillis())
    }
    var accountId by remember {
        mutableLongStateOf(editingTransaction?.accountId ?: state.accounts.firstOrNull()?.id ?: 0L)
    }
    var toAccountId by remember {
        mutableLongStateOf(
            editingTransaction?.toAccountId
                ?: state.accounts.getOrNull(1)?.id
                ?: state.accounts.firstOrNull()?.id
                ?: 0L
        )
    }

    val matchingCategories = remember(state.categories, txType) {
        val ct = if (txType == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
        state.categories.filter { it.type == ct && it.parentId == null }
    }

    var categoryId by remember {
        mutableStateOf(
            editingTransaction?.categoryId
                ?: matchingCategories.firstOrNull()?.id
        )
    }
    var subcategoryId by remember { mutableStateOf(editingTransaction?.subcategoryId) }
    var selectedTagIds by remember { mutableStateOf(editingTransaction?.tagIds ?: emptyList()) }
    var merchant by remember { mutableStateOf(editingTransaction?.merchant ?: "") }
    var notes by remember { mutableStateOf(editingTransaction?.notes ?: "") }
    var expr by remember {
        mutableStateOf(
            editingTransaction?.let { CalculatorEngine.formatDisplay(it.amount) } ?: "0"
        )
    }

    var showAccountSheet by remember { mutableStateOf(false) }
    var pickingToAccount by remember { mutableStateOf(false) }
    var showCategorySheet by remember { mutableStateOf(false) }
    var showTemplateSheet by remember { mutableStateOf(false) }
    var showQuickAddAccountDialog by remember { mutableStateOf(false) }
    var showQuickAddCategoryDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Ensure valid category selected when toggling Income <-> Expense
    val currentCategory = state.categoryMap[categoryId]?.takeIf {
        (txType == TransactionType.INCOME && it.type == CategoryType.INCOME) ||
            (txType == TransactionType.EXPENSE && it.type == CategoryType.EXPENSE)
    } ?: matchingCategories.firstOrNull()
    val effectiveCategoryId = currentCategory?.id

    val currentAccount = state.accountMap[accountId] ?: state.accounts.firstOrNull()
    val currentToAccount = state.accountMap[toAccountId] ?: state.accounts.getOrNull(1) ?: state.accounts.firstOrNull()

    fun appendKey(key: String) {
        val ops = setOf("+", "-", "x", "÷")
        expr = when {
            key in ops -> {
                if (expr == "0" && key == "-") "-"
                else if (expr.isNotEmpty() && expr.last().toString() in ops) expr.dropLast(1) + key
                else expr + key
            }
            key == "." -> {
                val lastSegment = expr.split("+", "-", "x", "÷").lastOrNull() ?: ""
                if (lastSegment.contains(".")) expr else expr + "."
            }
            else -> {
                if (expr == "0") key else expr + key
            }
        }
    }

    fun evaluateNow() {
        val result = CalculatorEngine.evaluate(expr)
        if (result != null) {
            expr = CalculatorEngine.formatDisplay(result.coerceAtLeast(0.0))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudgetColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Top Date & Time Bar (matches Screenshot_20261201_180854.png)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        val zdt = Instant.ofEpochMilli(timestamp).atZone(zone)
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val updated = zdt.withYear(y).withMonth(m + 1).withDayOfMonth(d)
                                timestamp = updated.toInstant().toEpochMilli()
                            },
                            zdt.year,
                            zdt.monthValue - 1,
                            zdt.dayOfMonth
                        ).show()
                    }
                    .padding(vertical = 6.dp, horizontal = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarToday,
                    contentDescription = "Pick date",
                    tint = BudgetColors.AccentYellow,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = Formatters.formatShortDate(timestamp),
                    color = BudgetColors.AccentYellow,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (editingTransaction != null && onDelete != null) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Delete transaction",
                            tint = BudgetColors.ExpenseRed
                        )
                    }
                } else if (state.templates.isNotEmpty()) {
                    IconButton(onClick = { showTemplateSheet = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "Use Template",
                            tint = BudgetColors.AccentYellow
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            val zdt = Instant.ofEpochMilli(timestamp).atZone(zone)
                            TimePickerDialog(
                                context,
                                { _, h, min ->
                                    val updated = zdt.withHour(h).withMinute(min)
                                    timestamp = updated.toInstant().toEpochMilli()
                                },
                                zdt.hour,
                                zdt.minute,
                                false
                            ).show()
                        }
                        .padding(vertical = 6.dp, horizontal = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccessTime,
                        contentDescription = "Pick time",
                        tint = BudgetColors.AccentYellow,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = Formatters.formatTime(timestamp),
                        color = BudgetColors.AccentYellow,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Income / Expense Pill + Transfer Square Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                color = BudgetColors.SurfaceInput,
                border = BorderStroke(1.dp, BudgetColors.CardBorder)
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    val incSelected = txType == TransactionType.INCOME
                    val expSelected = txType == TransactionType.EXPENSE
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (incSelected) BudgetColors.AccentYellowMuted else Color.Transparent)
                            .then(
                                if (incSelected) Modifier.border(1.dp, BudgetColors.AccentYellowBorder, RoundedCornerShape(12.dp))
                                else Modifier
                            )
                            .clickable {
                                txType = TransactionType.INCOME
                                subcategoryId = null
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Income",
                            color = if (incSelected) BudgetColors.TextPrimary else BudgetColors.TextSecondary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (expSelected) BudgetColors.AccentYellowMuted else Color.Transparent)
                            .then(
                                if (expSelected) Modifier.border(1.dp, BudgetColors.AccentYellowBorder, RoundedCornerShape(12.dp))
                                else Modifier
                            )
                            .clickable {
                                txType = TransactionType.EXPENSE
                                subcategoryId = null
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Expense",
                            color = if (expSelected) BudgetColors.TextPrimary else BudgetColors.TextSecondary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            // Transfer square toggle button
            val transferSelected = txType == TransactionType.TRANSFER
            Surface(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { txType = TransactionType.TRANSFER },
                shape = RoundedCornerShape(16.dp),
                color = if (transferSelected) BudgetColors.AccentYellowMuted else BudgetColors.SurfaceInput,
                border = BorderStroke(
                    1.dp,
                    if (transferSelected) BudgetColors.AccentYellowBorder else BudgetColors.CardBorder
                )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Transfer",
                        tint = if (transferSelected) BudgetColors.AccentYellow else BudgetColors.TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Account & Category (or From Account & To Account) Pickers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PickerBox(
                label = if (txType == TransactionType.TRANSFER) "From Account" else "Account",
                value = currentAccount?.name ?: "Cash",
                icon = IconRegistry.iconFor(currentAccount?.iconKey ?: "cash"),
                iconTint = IconRegistry.colorFor(currentAccount?.colorHex ?: 0xFF1DB985L),
                onClick = {
                    pickingToAccount = false
                    showAccountSheet = true
                },
                modifier = Modifier.weight(1f)
            )

            if (txType == TransactionType.TRANSFER) {
                PickerBox(
                    label = "To Account",
                    value = currentToAccount?.name ?: "Account",
                    icon = IconRegistry.iconFor(currentToAccount?.iconKey ?: "bank"),
                    iconTint = IconRegistry.colorFor(currentToAccount?.colorHex ?: 0xFF4C9AFFL),
                    onClick = {
                        pickingToAccount = true
                        showAccountSheet = true
                    },
                    modifier = Modifier.weight(1f)
                )
            } else {
                val subName = subcategoryId?.let { state.categoryMap[it]?.name }
                val catLabel = if (subName != null) "${currentCategory?.name} / $subName" else currentCategory?.name ?: "Select"
                PickerBox(
                    label = "Category",
                    value = catLabel,
                    icon = IconRegistry.iconFor(currentCategory?.iconKey),
                    iconTint = IconRegistry.colorFor(currentCategory?.colorHex),
                    onClick = { showCategorySheet = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Optional Tags strip (only shown if user has created tags)
        if (state.tags.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.tags.forEach { tag ->
                    val selected = tag.id in selectedTagIds
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) BudgetColors.AccentYellowMuted else BudgetColors.SurfaceCard,
                        border = BorderStroke(1.dp, if (selected) BudgetColors.AccentYellowBorder else BudgetColors.CardBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                selectedTagIds = if (selected) selectedTagIds - tag.id else selectedTagIds + tag.id
                            }
                    ) {
                        Text(
                            text = "#${tag.name}",
                            color = if (selected) BudgetColors.AccentYellow else BudgetColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Merchant & Notes combined box (matches Screenshot_20261201_180854.png)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(16.dp),
            color = BudgetColors.SurfaceInput,
            border = BorderStroke(1.dp, BudgetColors.CardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                BasicTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    singleLine = true,
                    textStyle = TextStyle(color = BudgetColors.TextPrimary, fontSize = 15.sp),
                    cursorBrush = SolidColor(BudgetColors.AccentYellow),
                    decorationBox = { inner ->
                        Box {
                            if (merchant.isEmpty()) {
                                Text("Merchant name", color = BudgetColors.TextMuted, fontSize = 15.sp)
                            }
                            inner()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider(
                    color = BudgetColors.Divider,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
                BasicTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    textStyle = TextStyle(color = BudgetColors.TextPrimary, fontSize = 14.sp),
                    cursorBrush = SolidColor(BudgetColors.AccentYellow),
                    decorationBox = { inner ->
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (notes.isEmpty()) {
                                Text("Add notes", color = BudgetColors.TextMuted, fontSize = 14.sp)
                            }
                            inner()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Amount Display Box + Backspace
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp),
            shape = RoundedCornerShape(16.dp),
            color = BudgetColors.SurfaceInput,
            border = BorderStroke(1.dp, BudgetColors.CardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = expr,
                    color = BudgetColors.TextPrimary,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End
                )
                Spacer(Modifier.width(12.dp))
                IconButton(
                    onClick = {
                        expr = if (expr.length <= 1) "0" else expr.dropLast(1)
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Backspace",
                        tint = BudgetColors.TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // 4x4 Calculator Keypad (exact layout & colors from Screenshot_20261201_180854.png)
        val rows = listOf(
            listOf("+", "7", "8", "9"),
            listOf("-", "4", "5", "6"),
            listOf("x", "1", "2", "3"),
            listOf("÷", "0", ".", "=")
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { key ->
                        val isOp = key in listOf("+", "-", "x", "÷")
                        val isEq = key == "="
                        val bg = when {
                            isEq -> BudgetColors.AccentYellow
                            isOp -> BudgetColors.AccentYellowMuted
                            else -> BudgetColors.SurfaceCard
                        }
                        val fg = if (isEq) BudgetColors.OnAccentYellow else BudgetColors.TextPrimary
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    if (isEq) evaluateNow() else appendKey(key)
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = bg,
                            border = BorderStroke(1.dp, if (isEq) BudgetColors.AccentYellow else BudgetColors.CardBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = key,
                                    color = fg,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Bottom Cancel & Save Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onCancel)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Close, null, tint = BudgetColors.AccentYellow, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Cancel", color = BudgetColors.AccentYellow, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        val evaluated = (CalculatorEngine.evaluate(expr) ?: 0.0).coerceAtLeast(0.0)
                        if (evaluated <= 0.0) return@clickable
                        val accId = currentAccount?.id ?: return@clickable
                        onSave(
                            TransactionEntity(
                                id = editingTransaction?.id ?: 0L,
                                profileId = state.activeProfile.id,
                                type = txType,
                                amount = evaluated,
                                accountId = accId,
                                toAccountId = if (txType == TransactionType.TRANSFER) currentToAccount?.id else null,
                                categoryId = if (txType == TransactionType.TRANSFER) null else effectiveCategoryId,
                                subcategoryId = if (txType == TransactionType.TRANSFER) null else subcategoryId,
                                merchant = merchant.trim(),
                                notes = notes.trim(),
                                timestamp = timestamp,
                                recurringId = editingTransaction?.recurringId,
                                tagIds = selectedTagIds
                            )
                        )
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Check, null, tint = BudgetColors.AccentYellow, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save", color = BudgetColors.AccentYellow, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    // Select Account Bottom Sheet (matches Screenshot_20261201_180903.png)
    if (showAccountSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAccountSheet = false },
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
                        text = if (pickingToAccount) "Select Target Account" else "Select Account",
                        color = BudgetColors.TextPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = CircleShape,
                        color = BudgetColors.AccentYellowMuted,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { showQuickAddAccountDialog = true }
                    ) {
                        Text(
                            text = "+ Add New",
                            color = BudgetColors.AccentYellow,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                state.accounts.forEach { acc ->
                    val selected = if (pickingToAccount) acc.id == currentToAccount?.id else acc.id == currentAccount?.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (pickingToAccount) toAccountId = acc.id else accountId = acc.id
                                showAccountSheet = false
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(IconRegistry.colorFor(acc.colorHex)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = IconRegistry.iconFor(acc.iconKey),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(acc.name, color = BudgetColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${acc.type.displayName} • ${Formatters.formatMoney(state.accountBalance(acc), state.activeProfile.currencyCode)}",
                                color = BudgetColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        if (selected) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = BudgetColors.AccentYellow, modifier = Modifier.size(22.dp))
                        }
                    }
                    HorizontalDivider(color = BudgetColors.Divider)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // Select Category Bottom Sheet (matches Screenshot_20261201_180859.png & 180910.png, with subcategories!)
    if (showCategorySheet) {
        var expandedParentId by remember { mutableStateOf<Long?>(null) }
        ModalBottomSheet(
            onDismissRequest = { showCategorySheet = false },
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
                    Text("Select Category", color = BudgetColors.TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Surface(
                        shape = CircleShape,
                        color = BudgetColors.AccentYellowMuted,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { showQuickAddCategoryDialog = true }
                    ) {
                        Text(
                            text = "+ Add New",
                            color = BudgetColors.AccentYellow,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                LazyColumn(modifier = Modifier.height(420.dp)) {
                    items(matchingCategories, key = { it.id }) { cat ->
                        val subs = state.categories.filter { it.parentId == cat.id }
                        val selected = cat.id == effectiveCategoryId && subcategoryId == null
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        categoryId = cat.id
                                        subcategoryId = null
                                        showCategorySheet = false
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0E0E11)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = IconRegistry.iconFor(cat.iconKey),
                                        contentDescription = null,
                                        tint = IconRegistry.colorFor(cat.colorHex),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cat.name, color = BudgetColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                    if (subs.isNotEmpty()) {
                                        Text("${subs.size} subcategories", color = BudgetColors.TextMuted, fontSize = 11.sp)
                                    }
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = BudgetColors.AccentYellow, modifier = Modifier.size(22.dp))
                                } else if (subs.isNotEmpty()) {
                                    IconButton(onClick = {
                                        expandedParentId = if (expandedParentId == cat.id) null else cat.id
                                    }) {
                                        Icon(
                                            if (expandedParentId == cat.id) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.ChevronRight,
                                            null,
                                            tint = BudgetColors.TextSecondary
                                        )
                                    }
                                } else {
                                    Icon(Icons.Rounded.ChevronRight, null, tint = BudgetColors.TextMuted, modifier = Modifier.size(20.dp))
                                }
                            }
                            if (expandedParentId == cat.id) {
                                subs.forEach { sub ->
                                    val subSelected = subcategoryId == sub.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                categoryId = cat.id
                                                subcategoryId = sub.id
                                                showCategorySheet = false
                                            }
                                            .padding(start = 52.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(sub.name, color = BudgetColors.TextSecondary, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                        if (subSelected) {
                                            Icon(Icons.Rounded.CheckCircle, null, tint = BudgetColors.AccentYellow, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = BudgetColors.Divider)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Quick Template Fill Sheet
    if (showTemplateSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTemplateSheet = false },
            containerColor = BudgetColors.SurfaceCard
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                Text("Fill from Template", color = BudgetColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                state.templates.forEach { tpl ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                txType = tpl.type
                                accountId = tpl.accountId
                                toAccountId = tpl.toAccountId ?: toAccountId
                                categoryId = tpl.categoryId
                                subcategoryId = tpl.subcategoryId
                                merchant = tpl.merchant
                                notes = tpl.notes
                                expr = CalculatorEngine.formatDisplay(tpl.amount)
                                selectedTagIds = tpl.tagIds
                                showTemplateSheet = false
                            }
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(tpl.name, color = BudgetColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                        Text(
                            Formatters.formatMoney(tpl.amount, state.activeProfile.currencyCode),
                            color = BudgetColors.AccentYellow,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    HorizontalDivider(color = BudgetColors.Divider)
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showQuickAddAccountDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showQuickAddAccountDialog = false },
            containerColor = BudgetColors.SurfaceCard,
            title = { Text("New Account", color = BudgetColors.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Account name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        onQuickCreateAccount(name.trim(), AccountType.BANK)
                        showQuickAddAccountDialog = false
                    }
                }) { Text("Add", color = BudgetColors.AccentYellow) }
            },
            dismissButton = {
                TextButton(onClick = { showQuickAddAccountDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showQuickAddCategoryDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showQuickAddCategoryDialog = false },
            containerColor = BudgetColors.SurfaceCard,
            title = { Text("New Category", color = BudgetColors.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        val ct = if (txType == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
                        onQuickCreateCategory(name.trim(), ct)
                        showQuickAddCategoryDialog = false
                    }
                }) { Text("Add", color = BudgetColors.AccentYellow) }
            },
            dismissButton = {
                TextButton(onClick = { showQuickAddCategoryDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteConfirm && editingTransaction != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = BudgetColors.SurfaceCard,
            title = { Text("Delete Transaction?", color = BudgetColors.TextPrimary) },
            text = { Text("This action cannot be undone.", color = BudgetColors.TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(editingTransaction)
                }) { Text("Delete", color = BudgetColors.ExpenseRed) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PickerBox(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = BudgetColors.SurfaceInput,
        border = BorderStroke(1.dp, BudgetColors.CardBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(text = label, color = BudgetColors.TextMuted, fontSize = 11.sp)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = iconTint, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = value,
                    color = BudgetColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(Icons.Rounded.KeyboardArrowDown, null, tint = BudgetColors.TextSecondary, modifier = Modifier.size(18.dp))
            }
        }
    }
}
