package com.example.ui.components

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

fun formatCurrency(amount: Double, currencySymbol: String): String {
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    val prefix = if (amount < 0) "-" else ""
    return "$prefix$currencySymbol${nf.format(abs(amount))}"
}

fun formatCompactCurrency(amount: Double, currencySymbol: String): String {
    val absAmount = abs(amount)
    val prefix = if (amount < 0) "-" else ""
    return when {
        absAmount >= 1_000_000 -> "$prefix$currencySymbol${String.format(Locale.US, "%.1fM", absAmount / 1_000_000)}"
        absAmount >= 1_000 -> "$prefix$currencySymbol${String.format(Locale.US, "%.1fk", absAmount / 1_000)}"
        else -> "$prefix$currencySymbol${String.format(Locale.US, "%.0f", absAmount)}"
    }
}

fun formatTimestamp(timestamp: Long): String {
    val fmt = SimpleDateFormat("MMM d • h:mm a", Locale.getDefault())
    return fmt.format(Date(timestamp))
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
