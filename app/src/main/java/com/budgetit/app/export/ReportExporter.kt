package com.budgetit.app.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.budgetit.app.data.db.AccountEntity
import com.budgetit.app.data.db.CategoryEntity
import com.budgetit.app.data.db.ProfileEntity
import com.budgetit.app.data.db.TransactionEntity
import com.budgetit.app.data.model.TransactionType
import com.budgetit.app.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ReportExporter {

    suspend fun exportPdfReport(
        context: Context,
        profile: ProfileEntity,
        periodLabel: String,
        transactions: List<TransactionEntity>,
        categories: Map<Long, CategoryEntity>,
        accounts: Map<Long, AccountEntity>
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val doc = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val margin = 40f

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111114")
                textSize = 22f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#555560")
                textSize = 11f
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111114")
                textSize = 14f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#222228")
                textSize = 10.5f
            }
            val greenPaint = Paint(bodyPaint).apply {
                color = Color.parseColor("#178A4E")
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val redPaint = Paint(bodyPaint).apply {
                color = Color.parseColor("#C93052")
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F5F5F7")
                style = Paint.Style.FILL
            }
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E0E0E5")
                strokeWidth = 1f
            }

            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            var canvas = page.canvas
            var y = 52f

            fun ensureSpace(needed: Float) {
                if (y + needed > pageHeight - 48f) {
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    y = 48f
                }
            }

            // Header
            canvas.drawText("BudgetIt Financial Report", margin, y, titlePaint)
            y += 20f
            canvas.drawText("Profile: ${profile.name}   |   Period: $periodLabel", margin, y, subPaint)
            y += 22f

            val income = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
            val expense = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
            val net = income - expense

            // Summary Box
            canvas.drawRoundRect(margin, y, pageWidth - margin, y + 66f, 10f, 10f, cardBgPaint)
            canvas.drawText("Income", margin + 16f, y + 22f, subPaint)
            canvas.drawText(Formatters.formatMoney(income, profile.currencyCode), margin + 16f, y + 44f, greenPaint)

            canvas.drawText("Expense", margin + 190f, y + 22f, subPaint)
            canvas.drawText(Formatters.formatMoney(expense, profile.currencyCode), margin + 190f, y + 44f, redPaint)

            canvas.drawText("Net Balance", margin + 365f, y + 22f, subPaint)
            canvas.drawText(
                Formatters.formatMoney(net, profile.currencyCode),
                margin + 365f,
                y + 44f,
                if (net >= 0) greenPaint else redPaint
            )
            y += 88f

            // Category Breakdown (Expenses)
            val expByCat = transactions
                .filter { it.type == TransactionType.EXPENSE }
                .groupBy { it.categoryId }
                .map { (catId, list) -> (categories[catId]?.name ?: "Uncategorized") to list.sumOf { it.amount } }
                .sortedByDescending { it.second }

            if (expByCat.isNotEmpty()) {
                ensureSpace(40f)
                canvas.drawText("Expense Breakdown by Category", margin, y, sectionPaint)
                y += 16f
                expByCat.forEach { (catName, amt) ->
                    ensureSpace(20f)
                    val pct = if (expense > 0) (amt / expense) * 100.0 else 0.0
                    canvas.drawText(catName, margin + 6f, y, bodyPaint)
                    canvas.drawText("${"%.1f".format(pct)}%", pageWidth - margin - 140f, y, subPaint)
                    canvas.drawText(Formatters.formatMoney(amt, profile.currencyCode), pageWidth - margin - 80f, y, redPaint)
                    y += 16f
                }
                y += 12f
            }

            // Transactions Ledger
            ensureSpace(42f)
            canvas.drawText("Transactions (${transactions.size})", margin, y, sectionPaint)
            y += 14f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 16f

            transactions.sortedByDescending { it.timestamp }.forEach { tx ->
                ensureSpace(24f)
                val dateStr = Formatters.formatShortDate(tx.timestamp)
                val catName = categories[tx.categoryId]?.name ?: tx.type.name
                val accName = accounts[tx.accountId]?.name ?: "Account"
                val label = buildString {
                    append(if (tx.merchant.isNotBlank()) tx.merchant else catName)
                    if (tx.merchant.isNotBlank()) append(" ($catName)")
                }.take(36)

                canvas.drawText(dateStr, margin, y, subPaint)
                canvas.drawText(label, margin + 82f, y, bodyPaint)
                canvas.drawText(accName.take(14), margin + 325f, y, subPaint)

                val amtPaint = when (tx.type) {
                    TransactionType.INCOME -> greenPaint
                    TransactionType.EXPENSE -> redPaint
                    TransactionType.TRANSFER -> bodyPaint
                }
                val amtStr = when (tx.type) {
                    TransactionType.INCOME -> Formatters.formatMoney(tx.amount, profile.currencyCode, forcePlus = true)
                    TransactionType.EXPENSE -> Formatters.formatMoney(tx.amount, profile.currencyCode, forceMinus = true)
                    TransactionType.TRANSFER -> Formatters.formatMoney(tx.amount, profile.currencyCode)
                }
                canvas.drawText(amtStr, pageWidth - margin - 85f, y, amtPaint)
                y += 18f
            }

            doc.finishPage(page)

            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = "BudgetIt_${profile.name.replace(Regex("[^a-zA-Z0-9]"), "_")}_${System.currentTimeMillis()}.pdf"
            val outFile = File(exportsDir, safeName)
            FileOutputStream(outFile).use { doc.writeTo(it) }
            doc.close()

            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }
    }

    suspend fun exportCsv(
        context: Context,
        profile: ProfileEntity,
        transactions: List<TransactionEntity>,
        categories: Map<Long, CategoryEntity>,
        accounts: Map<Long, AccountEntity>
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(exportsDir, "BudgetIt_${profile.name}_${System.currentTimeMillis()}.csv")
            val sb = StringBuilder()
            sb.appendLine("Date,Time,Type,Category,Account,ToAccount,Merchant,Amount,Currency,Notes")
            transactions.sortedByDescending { it.timestamp }.forEach { tx ->
                val date = Formatters.formatShortDate(tx.timestamp)
                val time = Formatters.formatTime(tx.timestamp)
                val cat = escapeCsv(categories[tx.categoryId]?.name ?: "")
                val acc = escapeCsv(accounts[tx.accountId]?.name ?: "")
                val toAcc = escapeCsv(tx.toAccountId?.let { accounts[it]?.name } ?: "")
                val merchant = escapeCsv(tx.merchant)
                val notes = escapeCsv(tx.notes)
                sb.appendLine("$date,$time,${tx.type.name},$cat,$acc,$toAcc,$merchant,${tx.amount},${profile.currencyCode},$notes")
            }
            outFile.writeText(sb.toString())
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }
    }

    private fun escapeCsv(s: String): String {
        val escaped = s.replace("\"", "\"\"")
        return if (escaped.contains(",") || escaped.contains("\n") || escaped.contains("\"")) "\"$escaped\"" else escaped
    }
}
