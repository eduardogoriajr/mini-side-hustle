package com.example.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.ExpenseEntity
import com.example.data.local.SaleEntity
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ReportPeriod(val label: String) {
    THIS_WEEK("This Week"),
    LAST_30_DAYS("Last 30 Days"),
    ALL_TIME("All Time")
}

data class ReportPayload(
    val businessName: String,
    val currencySymbol: String,
    val period: ReportPeriod,
    val sales: List<SaleEntity>,
    val expenses: List<ExpenseEntity>,
    val totalSales: Double,
    val totalExpenses: Double,
    val netProfit: Double
)

object ReportExporter {

    fun filterRangeStart(period: ReportPeriod): Long {
        val cal = Calendar.getInstance()
        return when (period) {
            ReportPeriod.THIS_WEEK -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.add(Calendar.DAY_OF_YEAR, -6)
                cal.timeInMillis
            }
            ReportPeriod.LAST_30_DAYS -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.add(Calendar.DAY_OF_YEAR, -29)
                cal.timeInMillis
            }
            ReportPeriod.ALL_TIME -> 0L
        }
    }

    fun suggestedFileName(period: ReportPeriod, extension: String): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
        val slug = period.name.lowercase(Locale.US)
        return "MiniSideHustle_${slug}_$stamp.$extension"
    }

    fun createShareableCsvUri(context: Context, payload: ReportPayload): Uri {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, suggestedFileName(payload.period, "csv"))
        FileOutputStream(file).use { out ->
            writeCsv(out, payload)
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun createShareablePdfUri(context: Context, payload: ReportPayload): Uri {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, suggestedFileName(payload.period, "pdf"))
        FileOutputStream(file).use { out ->
            writePdf(out, payload)
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun writeCsv(outputStream: OutputStream, payload: ReportPayload) {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val sb = StringBuilder()
        sb.appendLine("Business,${csvEscape(payload.businessName)}")
        sb.appendLine("Period,${csvEscape(payload.period.label)}")
        sb.appendLine("Currency,${csvEscape(payload.currencySymbol)}")
        sb.appendLine("Total Sales,${formatPlainNumber(payload.totalSales)}")
        sb.appendLine("Logged Expenses,${formatPlainNumber(payload.totalExpenses)}")
        sb.appendLine("Net Profit,${formatPlainNumber(payload.netProfit)}")
        sb.appendLine()
        sb.appendLine("Type,Date,Title,Category,Quantity,UnitPrice,RefUnitCost,Amount,Note")

        payload.sales.forEach { sale ->
            sb.appendLine(
                listOf(
                    "SALE",
                    csvEscape(dateFmt.format(Date(sale.timestamp))),
                    csvEscape(sale.productName),
                    "Sales",
                    sale.quantity.toString(),
                    formatPlainNumber(sale.unitPrice),
                    formatPlainNumber(sale.unitCost),
                    formatPlainNumber(sale.totalAmount),
                    csvEscape(sale.note)
                ).joinToString(",")
            )
        }

        payload.expenses.forEach { expense ->
            sb.appendLine(
                listOf(
                    "EXPENSE",
                    csvEscape(dateFmt.format(Date(expense.timestamp))),
                    csvEscape(expense.title),
                    csvEscape(expense.category),
                    "1",
                    formatPlainNumber(expense.amount),
                    "0.00",
                    formatPlainNumber(-expense.amount),
                    csvEscape(expense.note)
                ).joinToString(",")
            )
        }

        outputStream.write(sb.toString().toByteArray(Charsets.UTF_8))
        outputStream.flush()
    }

    fun writePdf(outputStream: OutputStream, payload: ReportPayload) {
        val pdf = PdfDocument()
        try {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 42f
        val contentWidth = pageWidth - margin * 2

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F1A16")
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6E5A4F")
            textSize = 11f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C4552A")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F1A16")
            textSize = 10.5f
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F1A16")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val profitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (payload.netProfit >= 0) Color.parseColor("#247A52") else Color.parseColor("#C2443E")
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#E7DDD0")
            strokeWidth = 1f
        }
        val boxBgPaint = Paint().apply {
            color = Color.parseColor("#FAF6EE")
        }

        val dateFmt = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        val rowDateFmt = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas: Canvas = page.canvas
        var y = margin + 12f

        fun newPage() {
            pdf.finishPage(page)
            pageNum++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            canvas = page.canvas
            y = margin + 16f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - margin) {
                newPage()
            }
        }

        canvas.drawText(payload.businessName, margin, y, titlePaint)
        y += 18f
        canvas.drawText(
            "MiniSideHustle Report • ${payload.period.label} • Generated ${dateFmt.format(Date())}",
            margin,
            y,
            subtitlePaint
        )
        y += 16f
        canvas.drawLine(margin, y, margin + contentWidth, y, linePaint)
        y += 18f

        canvas.drawRect(margin, y, margin + contentWidth, y + 66f, boxBgPaint)
        canvas.drawText("Total Sales", margin + 14f, y + 20f, subtitlePaint)
        canvas.drawText(formatMoney(payload.totalSales, payload.currencySymbol), margin + 14f, y + 42f, boldPaint)

        canvas.drawText("Logged Expenses", margin + 190f, y + 20f, subtitlePaint)
        canvas.drawText(formatMoney(payload.totalExpenses, payload.currencySymbol), margin + 190f, y + 42f, boldPaint)

        canvas.drawText("Net Profit", margin + 370f, y + 20f, subtitlePaint)
        canvas.drawText(formatMoney(payload.netProfit, payload.currencySymbol), margin + 370f, y + 43f, profitPaint)
        y += 86f

        canvas.drawText("Sales (${payload.sales.size})", margin, y, sectionPaint)
        y += 16f
        if (payload.sales.isEmpty()) {
            canvas.drawText("No sales recorded in this period.", margin, y, subtitlePaint)
            y += 20f
        } else {
            payload.sales.forEach { sale ->
                ensureSpace(22f)
                val dateStr = rowDateFmt.format(Date(sale.timestamp))
                val label = "${sale.productName} ×${sale.quantity}"
                val truncatedLabel = if (label.length > 36) label.take(33) + "..." else label
                canvas.drawText(dateStr, margin, y, subtitlePaint)
                canvas.drawText(truncatedLabel, margin + 98f, y, bodyPaint)
                val amtStr = "+${formatMoney(sale.totalAmount, payload.currencySymbol)}"
                val amtWidth = boldPaint.measureText(amtStr)
                canvas.drawText(amtStr, margin + contentWidth - amtWidth, y, boldPaint)
                y += 16f
            }
        }

        y += 14f
        ensureSpace(40f)
        canvas.drawLine(margin, y, margin + contentWidth, y, linePaint)
        y += 20f

        canvas.drawText("Logged Expenses (${payload.expenses.size})", margin, y, sectionPaint)
        y += 16f
        if (payload.expenses.isEmpty()) {
            canvas.drawText("No expenses recorded in this period.", margin, y, subtitlePaint)
            y += 20f
        } else {
            payload.expenses.forEach { expense ->
                ensureSpace(22f)
                val dateStr = rowDateFmt.format(Date(expense.timestamp))
                val label = "${expense.title} [${expense.category}]"
                val truncatedLabel = if (label.length > 36) label.take(33) + "..." else label
                canvas.drawText(dateStr, margin, y, subtitlePaint)
                canvas.drawText(truncatedLabel, margin + 98f, y, bodyPaint)
                val amtStr = "-${formatMoney(expense.amount, payload.currencySymbol)}"
                val amtWidth = boldPaint.measureText(amtStr)
                canvas.drawText(amtStr, margin + contentWidth - amtWidth, y, boldPaint)
                y += 16f
            }
        }

        pdf.finishPage(page)
        pdf.writeTo(outputStream)
        outputStream.flush()
        } finally {
            pdf.close()
        }
    }

    private fun csvEscape(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun formatPlainNumber(amount: Double): String {
        val safeAmount = if (kotlin.math.abs(amount) < 0.005) 0.0 else amount
        return String.format(Locale.US, "%.2f", safeAmount)
    }

    private fun formatMoney(amount: Double, currencySymbol: String): String {
        val safeAmount = if (kotlin.math.abs(amount) < 0.005) 0.0 else amount
        val absVal = kotlin.math.abs(safeAmount)
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        val sign = if (safeAmount < 0) "-" else ""
        return "$sign$currencySymbol${nf.format(absVal)}"
    }
}
