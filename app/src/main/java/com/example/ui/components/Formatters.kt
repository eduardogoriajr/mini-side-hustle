package com.example.ui.components

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

fun formatCurrency(amount: Double, currencySymbol: String): String {
    val safeAmount = if (abs(amount) < 0.005) 0.0 else amount
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    val prefix = if (safeAmount < 0) "-" else ""
    return "$prefix$currencySymbol${nf.format(abs(safeAmount))}"
}

fun formatCompactCurrency(amount: Double, currencySymbol: String): String {
    val safeAmount = if (abs(amount) < 0.5) 0.0 else amount
    val absAmount = abs(safeAmount)
    val prefix = if (safeAmount < 0) "-" else ""
    return when {
        absAmount >= 1_000_000 -> "$prefix$currencySymbol${String.format(Locale.US, "%.1fM", absAmount / 1_000_000)}"
        absAmount >= 1_000 -> "$prefix$currencySymbol${String.format(Locale.US, "%.1fk", absAmount / 1_000)}"
        else -> "$prefix$currencySymbol${String.format(Locale.US, "%.0f", absAmount)}"
    }
}

fun formatEditableDecimal(amount: Double): String {
    if (amount == 0.0) return "0"
    val formatted = String.format(Locale.US, "%.2f", amount)
    return formatted.trimEnd('0').trimEnd('.')
}

fun sanitizeDecimalInput(raw: String): String {
    val sb = StringBuilder()
    var hasDot = false
    for (ch in raw) {
        if (ch.isDigit()) {
            sb.append(ch)
        } else if (ch == '.' && !hasDot) {
            hasDot = true
            sb.append(ch)
        }
    }
    return sb.toString()
}

fun formatTimestamp(timestamp: Long): String {
    val fmt = SimpleDateFormat("MMM d · h:mm a", Locale.getDefault())
    return fmt.format(Date(timestamp))
}

fun formatTimeOnly(timestamp: Long): String {
    val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())
    return fmt.format(Date(timestamp))
}

fun formatDayGroupLabel(timestamp: Long, nowMillis: Long = System.currentTimeMillis()): String {
    val target = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
    val today = java.util.Calendar.getInstance().apply { timeInMillis = nowMillis }
    val yesterday = java.util.Calendar.getInstance().apply {
        timeInMillis = nowMillis
        add(java.util.Calendar.DAY_OF_YEAR, -1)
    }
    val sameYearToday = target.get(java.util.Calendar.YEAR) == today.get(java.util.Calendar.YEAR)
    return when {
        sameYearToday && target.get(java.util.Calendar.DAY_OF_YEAR) == today.get(java.util.Calendar.DAY_OF_YEAR) -> "Today"
        target.get(java.util.Calendar.YEAR) == yesterday.get(java.util.Calendar.YEAR) &&
            target.get(java.util.Calendar.DAY_OF_YEAR) == yesterday.get(java.util.Calendar.DAY_OF_YEAR) -> "Yesterday"
        sameYearToday -> SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(timestamp))
        else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestamp))
    }
}

fun suggestCashTenderAmounts(total: Double): List<Double> {
    if (total <= 0.0) return emptyList()
    val candidates = linkedSetOf<Double>()
    val stepBills = listOf(10.0, 20.0, 50.0, 100.0, 200.0, 500.0, 1000.0, 2000.0, 5000.0)
    val nextTen = kotlin.math.ceil(total / 10.0) * 10.0
    if (nextTen > total) candidates.add(nextTen)
    val nextFifty = kotlin.math.ceil(total / 50.0) * 50.0
    if (nextFifty > total) candidates.add(nextFifty)
    val nextHundred = kotlin.math.ceil(total / 100.0) * 100.0
    if (nextHundred > total) candidates.add(nextHundred)
    stepBills.filter { it > total }.forEach { candidates.add(it) }
    return candidates.sorted().take(3)
}

val PRODUCT_CATEGORIES = listOf("Snacks", "Baked Goods", "Drinks", "Crafts", "Merch", "Other")
val PRODUCT_UNITS = listOf("pcs", "pack", "box", "jar", "cup", "bottle", "set")
val EXPENSE_CATEGORIES = listOf("Ingredients", "Packaging", "Delivery", "Marketing", "Booth / Rent", "Utilities", "Other")
val CURRENCY_OPTIONS = listOf(
    "₱" to "PHP (₱)",
    "$" to "USD ($)",
    "€" to "EUR (€)",
    "£" to "GBP (£)",
    "S$" to "SGD (S$)",
    "RM" to "MYR (RM)",
    "¥" to "JPY (¥)"
)
