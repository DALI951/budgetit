package com.budgetit.app.util

import com.budgetit.app.data.model.Currencies
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object Formatters {
    private val usSymbols = DecimalFormatSymbols(Locale.US)
    private val twoDecimals = DecimalFormat("#,##0.00", usSymbols)
    private val wholeOrTwo = DecimalFormat("#,##0.##", usSymbols)

    private val shortDateFmt = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)
    private val shortMonthDayFmt = DateTimeFormatter.ofPattern("MMM d", Locale.US)
    private val dayHeaderFmt = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.US)
    private val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private val monthTabFmt = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US)
    private val monthFullFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)
    private val dayMonthShortFmt = DateTimeFormatter.ofPattern("dd/MM", Locale.US)

    fun formatMoney(
        amount: Double,
        currencyCode: String,
        compactWhole: Boolean = false,
        showSign: Boolean = false,
        forcePlus: Boolean = false,
        forceMinus: Boolean = false,
        hideBalances: Boolean = false
    ): String {
        if (hideBalances) return "••••"
        val info = Currencies.byCode(currencyCode)
        val absVal = abs(amount)
        val isWhole = abs(absVal - absVal.roundToLong()) < 0.005
        val numStr = if (compactWhole && isWhole) {
            wholeOrTwo.format(absVal)
        } else {
            twoDecimals.format(absVal)
        }

        val prefix = when {
            forcePlus -> "+ "
            forceMinus -> "- "
            showSign && amount > 0.004 -> "+ "
            showSign && amount < -0.004 -> "- "
            amount < -0.004 -> "-"
            else -> ""
        }

        return if (info.symbolAfter) {
            "$prefix$numStr ${info.symbol}"
        } else {
            "$prefix${info.symbol}$numStr"
        }
    }

    fun formatShortDate(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(shortDateFmt)

    fun formatMonthDayTime(millis: Long): String {
        val zdt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        return "${zdt.format(shortMonthDayFmt)} • ${zdt.format(timeFmt)}"
    }

    fun formatTime(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(timeFmt)

    fun formatDayHeader(date: LocalDate): String = date.format(dayHeaderFmt)

    fun formatMonthTab(ym: YearMonth): String = ym.format(monthTabFmt)

    fun formatMonthFull(ym: YearMonth): String = ym.format(monthFullFmt)

    fun formatDayMonth(date: LocalDate): String = date.format(dayMonthShortFmt)

    fun toLocalDate(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
}

object CalculatorEngine {
    /**
     * Evaluates arithmetic expressions with +, -, *, / (or ×, ÷, x).
     * Returns null if invalid or empty.
     */
    fun evaluate(expression: String): Double? {
        val cleaned = expression
            .replace("×", "*")
            .replace("x", "*")
            .replace("X", "*")
            .replace("÷", "/")
            .replace(" ", "")
        if (cleaned.isEmpty()) return 0.0

        return try {
            val tokens = tokenize(cleaned) ?: return null
            if (tokens.isEmpty()) return 0.0
            // Pass 1: * and /
            val addSubTokens = mutableListOf<Any>()
            var i = 0
            var current = (tokens[0] as? Double) ?: return null
            i = 1
            while (i < tokens.size) {
                val op = tokens[i] as? Char ?: return null
                val next = tokens.getOrNull(i + 1) as? Double ?: break
                when (op) {
                    '*' -> current *= next
                    '/' -> current = if (abs(next) < 1e-12) 0.0 else current / next
                    '+', '-' -> {
                        addSubTokens.add(current)
                        addSubTokens.add(op)
                        current = next
                    }
                }
                i += 2
            }
            addSubTokens.add(current)

            // Pass 2: + and -
            var result = addSubTokens[0] as Double
            var j = 1
            while (j < addSubTokens.size) {
                val op = addSubTokens[j] as Char
                val next = addSubTokens[j + 1] as Double
                result = if (op == '+') result + next else result - next
                j += 2
            }
            if (result.isNaN() || result.isInfinite()) null else result
        } catch (_: Exception) {
            null
        }
    }

    private fun tokenize(expr: String): List<Any>? {
        val tokens = mutableListOf<Any>()
        var idx = 0
        while (idx < expr.length) {
            val c = expr[idx]
            if (c.isDigit() || c == '.' || (c == '-' && (tokens.isEmpty() || tokens.last() is Char))) {
                val sb = StringBuilder()
                if (c == '-') {
                    sb.append(c)
                    idx++
                }
                while (idx < expr.length && (expr[idx].isDigit() || expr[idx] == '.')) {
                    sb.append(expr[idx])
                    idx++
                }
                val num = sb.toString().toDoubleOrNull() ?: return null
                tokens.add(num)
            } else if (c in listOf('+', '-', '*', '/')) {
                tokens.add(c)
                idx++
            } else {
                return null
            }
        }
        return tokens
    }

    fun formatDisplay(value: Double): String {
        if (abs(value) < 1e-9) return "0"
        val rounded = (value * 100.0).roundToLong() / 100.0
        return if (abs(rounded - rounded.roundToLong()) < 1e-6) {
            rounded.roundToLong().toString()
        } else {
            DecimalFormat("0.##", DecimalFormatSymbols(Locale.US)).format(rounded)
        }
    }
}
