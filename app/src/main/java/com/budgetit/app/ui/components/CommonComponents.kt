package com.budgetit.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.budgetit.app.data.db.AccountEntity
import com.budgetit.app.data.db.CategoryEntity
import com.budgetit.app.data.db.TransactionEntity
import com.budgetit.app.data.model.TransactionType
import com.budgetit.app.ui.theme.BudgetColors
import com.budgetit.app.util.Formatters
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

@Composable
fun BudgetCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    backgroundColor: Color = BudgetColors.SurfaceCard,
    borderColor: Color = BudgetColors.CardBorder,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .then(
                if (onClick != null) Modifier
                    .clip(RoundedCornerShape(cornerRadius))
                    .clickable(onClick = onClick)
                else Modifier
            ),
        shape = RoundedCornerShape(cornerRadius),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        content()
    }
}

@Composable
fun ProfileAvatarBadge(
    initial: String,
    accentColor: Color = BudgetColors.AccentYellow,
    size: Dp = 40.dp,
    onClick: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF151510))
            .border(1.5.dp, accentColor, CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial.take(1).uppercase(),
            color = accentColor,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.42f).sp
        )
    }
}

@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = BudgetColors.TextPrimary,
    background: Color = BudgetColors.SurfaceCardElevated
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(background)
            .border(1.dp, BudgetColors.CardBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun YellowOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = BudgetColors.SurfaceCard,
        border = BorderStroke(1.dp, BudgetColors.CardBorder)
    ) {
        Text(
            text = text,
            color = BudgetColors.AccentYellow,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun IncomeExpenseSummaryCard(
    income: Double,
    expense: Double,
    currencyCode: String,
    hideBalances: Boolean,
    modifier: Modifier = Modifier
) {
    val net = income - expense
    val total = income + expense
    val incomeSweepTarget = if (total > 0.0) ((income / total) * 360.0).toFloat() else 0f
    val expenseSweepTarget = if (total > 0.0) ((expense / total) * 360.0).toFloat() else 0f
    val animIncomeSweep by animateFloatAsState(incomeSweepTarget, tween(550), label = "inc")
    val animExpenseSweep by animateFloatAsState(expenseSweepTarget, tween(550), label = "exp")

    BudgetCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    // Income block
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(16.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(BudgetColors.IncomeGreen)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Income",
                            color = BudgetColors.TextSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = Formatters.formatMoney(income, currencyCode, hideBalances = hideBalances),
                        color = BudgetColors.TextPrimary,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(16.dp))

                    // Expense block
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(16.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(BudgetColors.ExpenseRed)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Expense",
                            color = BudgetColors.TextSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = Formatters.formatMoney(expense, currencyCode, hideBalances = hideBalances),
                        color = BudgetColors.TextPrimary,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(14.dp))

                // Donut Ring
                Canvas(modifier = Modifier.size(104.dp)) {
                    val strokeWidth = 10.dp.toPx()
                    val inset = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    val topLeft = Offset(inset, inset)

                    // Track
                    drawArc(
                        color = Color(0xFF25252A),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )

                    if (total > 0.0) {
                        val gap = if (income > 0 && expense > 0) 4f else 0f
                        // Expense starts at -90 (top) going clockwise, Income fills rest
                        if (animExpenseSweep > 0.5f) {
                            drawArc(
                                color = BudgetColors.ExpenseRed,
                                startAngle = -90f + gap / 2f,
                                sweepAngle = (animExpenseSweep - gap).coerceAtLeast(1f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )
                        }
                        if (animIncomeSweep > 0.5f) {
                            drawArc(
                                color = BudgetColors.IncomeGreen,
                                startAngle = -90f + animExpenseSweep + gap / 2f,
                                sweepAngle = (animIncomeSweep - gap).coerceAtLeast(1f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Net Balance Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(BudgetColors.SurfaceCardElevated)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Net Balance",
                    color = BudgetColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = Formatters.formatMoney(net, currencyCode, hideBalances = hideBalances),
                    color = if (net < -0.004) BudgetColors.ExpenseRed else BudgetColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun TransactionRowItem(
    tx: TransactionEntity,
    category: CategoryEntity?,
    account: AccountEntity?,
    toAccount: AccountEntity?,
    currencyCode: String,
    hideBalances: Boolean,
    showDateInSubtitle: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconColor = when (tx.type) {
        TransactionType.TRANSFER -> BudgetColors.TransferBlue
        else -> IconRegistry.colorFor(category?.colorHex)
    }
    val iconVector = when (tx.type) {
        TransactionType.TRANSFER -> Icons.Rounded.SwapHoriz
        else -> IconRegistry.iconFor(category?.iconKey)
    }
    val primaryTitle = when {
        tx.type == TransactionType.TRANSFER ->
            "${account?.name ?: "Account"} → ${toAccount?.name ?: "Account"}"
        tx.merchant.isNotBlank() -> tx.merchant
        category != null -> category.name
        else -> if (tx.type == TransactionType.INCOME) "Income" else "Expense"
    }
    val subtitleLeft = when {
        tx.type == TransactionType.TRANSFER -> "Transfer"
        tx.merchant.isNotBlank() && category != null -> "${category.name} • ${account?.name ?: "Cash"}"
        else -> account?.name ?: "Cash"
    }
    val amountText = when (tx.type) {
        TransactionType.INCOME -> Formatters.formatMoney(tx.amount, currencyCode, forcePlus = true, hideBalances = hideBalances)
        TransactionType.EXPENSE -> Formatters.formatMoney(tx.amount, currencyCode, forceMinus = true, hideBalances = hideBalances)
        TransactionType.TRANSFER -> Formatters.formatMoney(tx.amount, currencyCode, hideBalances = hideBalances)
    }
    val amountColor = when (tx.type) {
        TransactionType.INCOME -> BudgetColors.IncomeGreen
        TransactionType.EXPENSE -> BudgetColors.ExpenseRed
        TransactionType.TRANSFER -> BudgetColors.TransferBlue
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0xFF0E0E11)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = primaryTitle,
                color = BudgetColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitleLeft,
                color = BudgetColors.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = amountText,
                color = amountColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (showDateInSubtitle) Formatters.formatMonthDayTime(tx.timestamp) else Formatters.formatTime(tx.timestamp),
                color = BudgetColors.TextMuted,
                fontSize = 11.sp
            )
        }
    }
}

data class CalendarDaySummary(
    val date: LocalDate,
    val income: Double,
    val expense: Double,
    val count: Int
) {
    val net: Double get() = income - expense
}

@Composable
fun InteractiveCalendarCard(
    yearMonth: YearMonth,
    dailySummaries: Map<LocalDate, CalendarDaySummary>,
    weekStartsMonday: Boolean,
    currencyCode: String,
    hideBalances: Boolean,
    onMonthChange: ((YearMonth) -> Unit)? = null,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val daysOfWeek = if (weekStartsMonday) {
        listOf("M", "T", "W", "T", "F", "S", "S")
    } else {
        listOf("S", "M", "T", "W", "T", "F", "S")
    }
    val firstDay = yearMonth.atDay(1)
    val firstOffset = if (weekStartsMonday) {
        firstDay.dayOfWeek.value - 1
    } else {
        if (firstDay.dayOfWeek == DayOfWeek.SUNDAY) 0 else firstDay.dayOfWeek.value
    }
    val daysInMonth = yearMonth.lengthOfMonth()
    val totalCells = ((firstOffset + daysInMonth + 6) / 7) * 7
    val today = LocalDate.now()

    BudgetCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            if (onMonthChange != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = "Previous month",
                        tint = BudgetColors.TextSecondary,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable { onMonthChange(yearMonth.minusMonths(1)) }
                            .padding(2.dp)
                    )
                    Text(
                        text = Formatters.formatMonthFull(yearMonth),
                        color = BudgetColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Next month",
                        tint = BudgetColors.TextSecondary,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable { onMonthChange(yearMonth.plusMonths(1)) }
                            .padding(2.dp)
                    )
                }
            }

            // Weekday header
            Row(modifier = Modifier.fillMaxWidth()) {
                daysOfWeek.forEach { d ->
                    Text(
                        text = d,
                        color = BudgetColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            val rows = totalCells / 7
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (c in 0 until 7) {
                        val cellIndex = r * 7 + c
                        val dayNum = cellIndex - firstOffset + 1
                        if (dayNum !in 1..daysInMonth) {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(0.95f))
                        } else {
                            val date = yearMonth.atDay(dayNum)
                            val summary = dailySummaries[date]
                            val isToday = date == today
                            val hasActivity = summary != null && summary.count > 0
                            val bgColor = when {
                                hasActivity && summary!!.net > 0.004 -> BudgetColors.IncomeGreenBg
                                hasActivity && summary!!.net < -0.004 -> BudgetColors.ExpenseRedBg
                                hasActivity -> BudgetColors.SurfaceCardElevated
                                else -> Color(0xFF101013)
                            }
                            val borderColor = when {
                                isToday -> BudgetColors.AccentYellow
                                hasActivity && summary!!.net > 0.004 -> BudgetColors.IncomeGreen.copy(alpha = 0.45f)
                                hasActivity && summary!!.net < -0.004 -> BudgetColors.ExpenseRed.copy(alpha = 0.45f)
                                else -> Color.Transparent
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.92f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bgColor)
                                    .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                                    .clickable { onDayClick(date) }
                                    .padding(vertical = 4.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    color = if (isToday) BudgetColors.AccentYellow else BudgetColors.TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = if (isToday || hasActivity) FontWeight.Bold else FontWeight.Medium
                                )
                                if (hasActivity && !hideBalances) {
                                    val netVal = summary!!.net
                                    val compactLabel = when {
                                        abs(netVal) >= 1000 -> "${"%.0f".format(abs(netVal) / 1000)}k"
                                        abs(netVal) >= 10 -> "${"%.0f".format(abs(netVal))}"
                                        else -> "${"%.1f".format(abs(netVal))}"
                                    }
                                    Text(
                                        text = (if (netVal >= 0) "+" else "-") + compactLabel,
                                        color = if (netVal >= 0) BudgetColors.IncomeGreen else BudgetColors.ExpenseRed,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                } else {
                                    Spacer(Modifier.height(10.dp))
                                }
                            }
                        }
                    }
                }
                if (r < rows - 1) Spacer(Modifier.height(4.dp))
            }
        }
    }
}

data class TrendBarEntry(
    val label: String,
    val fullLabel: String,
    val value: Double
)

@Composable
fun DayWiseBarChart(
    entries: List<TrendBarEntry>,
    barColor: Color,
    currencyCode: String,
    hideBalances: Boolean,
    modifier: Modifier = Modifier
) {
    var selectedIdx by remember(entries) { mutableStateOf<Int?>(null) }
    val maxVal = (entries.maxOfOrNull { it.value } ?: 0.0).coerceAtLeast(1.0)
    val yTicks = listOf(maxVal, maxVal * 0.75, maxVal * 0.5, maxVal * 0.25, 0.0)

    Column(modifier = modifier.fillMaxWidth()) {
        selectedIdx?.let { idx ->
            entries.getOrNull(idx)?.let { sel ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BudgetColors.SurfaceCardElevated,
                        border = BorderStroke(1.dp, BudgetColors.CardBorder)
                    ) {
                        Text(
                            text = "${sel.fullLabel}: ${Formatters.formatMoney(sel.value, currencyCode, hideBalances = hideBalances)}",
                            color = BudgetColors.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Y-Axis ticks
            Column(
                modifier = Modifier
                    .width(34.dp)
                    .height(155.dp)
                    .padding(bottom = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                yTicks.forEach { t ->
                    val label = when {
                        hideBalances -> "•"
                        t >= 1000 -> "${"%.0f".format(t / 1000)}k"
                        else -> "${t.toInt()}"
                    }
                    Text(
                        text = label,
                        color = BudgetColors.TextMuted,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.width(8.dp))

            // Bars + Grid
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Horizontal gridlines
                        for (i in 0..4) {
                            val y = size.height * (i / 4f)
                            drawLine(
                                color = Color(0xFF222227),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        if (entries.isNotEmpty()) {
                            val slotW = size.width / entries.size
                            val barW = (slotW * 0.55f).coerceIn(4.dp.toPx(), 18.dp.toPx())
                            entries.forEachIndexed { idx, entry ->
                                if (entry.value > 0.0) {
                                    val hRatio = (entry.value / maxVal).toFloat().coerceIn(0.02f, 1f)
                                    val barH = size.height * hRatio
                                    val left = idx * slotW + (slotW - barW) / 2f
                                    drawRoundRect(
                                        color = if (selectedIdx == idx) BudgetColors.AccentYellow else barColor,
                                        topLeft = Offset(left, size.height - barH),
                                        size = Size(barW, barH),
                                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                    )
                                }
                            }
                        }
                    }

                    // Invisible tap columns
                    Row(modifier = Modifier.fillMaxSize()) {
                        entries.forEachIndexed { idx, _ ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clickable {
                                        selectedIdx = if (selectedIdx == idx) null else idx
                                    }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                // X-Axis sparse labels (up to 6 labels evenly spaced)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (entries.isNotEmpty()) {
                        val step = (entries.size / 5).coerceAtLeast(1)
                        val indices = buildList {
                            var i = 0
                            while (i < entries.size) {
                                add(i)
                                i += step
                            }
                            if (last() != entries.lastIndex && entries.size > 1) {
                                add(entries.lastIndex)
                            }
                        }.distinct().take(6)
                        indices.forEach { idx ->
                            Text(
                                text = entries[idx].label,
                                color = BudgetColors.TextMuted,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

data class DonutSlice(
    val label: String,
    val value: Double,
    val color: Color
)

@Composable
fun MultiCategoryDonutChart(
    slices: List<DonutSlice>,
    modifier: Modifier = Modifier,
    size: Dp = 188.dp,
    strokeWidth: Dp = 26.dp
) {
    val total = slices.sumOf { it.value }
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            if (total <= 0.0 || slices.isEmpty()) {
                drawArc(
                    color = Color(0xFF232328),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx)
                )
            } else {
                var startAngle = -90f
                val gap = if (slices.size > 1) 2.5f else 0f
                slices.forEach { slice ->
                    val sweep = ((slice.value / total) * 360.0).toFloat()
                    if (sweep > 0.4f) {
                        drawArc(
                            color = slice.color,
                            startAngle = startAngle + gap / 2f,
                            sweepAngle = (sweep - gap).coerceAtLeast(1f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                        )
                    }
                    startAngle += sweep
                }
            }
        }
    }
}

@Composable
fun FloatingBottomNavBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navIcons = listOf(
        Icons.Rounded.Home to "Home",
        Icons.AutoMirrored.Rounded.FormatListBulleted to "Transactions",
        Icons.Rounded.BarChart to "Analytics",
        Icons.Rounded.MoreHoriz to "Preferences"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Floating pill with 4 circular tab buttons
        Surface(
            shape = CircleShape,
            color = BudgetColors.NavPillBg,
            border = BorderStroke(1.dp, BudgetColors.NavPillBorder),
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                navIcons.forEachIndexed { idx, (icon, desc) ->
                    val active = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (active) BudgetColors.NavItemActiveBg else BudgetColors.NavItemInactiveBg)
                            .clickable { onSelectTab(idx) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = desc,
                            tint = if (active) BudgetColors.NavItemActiveIcon else BudgetColors.TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        // Signature circular lemon-yellow '+' FAB
        Surface(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .clickable(onClick = onAddClick),
            shape = CircleShape,
            color = BudgetColors.AccentYellow,
            shadowElevation = 10.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add Transaction",
                    tint = BudgetColors.OnAccentYellow,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}
