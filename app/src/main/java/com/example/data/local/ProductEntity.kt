package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

data class BatchIngredientLine(
    val name: String,
    val cost: Double
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val unitLabel: String = "pcs",
    val sellingPrice: Double,
    val costPrice: Double = 0.0,
    val stockQuantity: Int,
    val lowStockThreshold: Int = 5,
    val batchYield: Int = 1,
    val batchIngredientsData: String = "",
    val updatedAt: Long = System.currentTimeMillis()
) {
    val isLowStock: Boolean
        get() = stockQuantity in 1..lowStockThreshold

    val isOutOfStock: Boolean
        get() = stockQuantity <= 0

    val needsRestockAlert: Boolean
        get() = stockQuantity <= lowStockThreshold

    fun canSell(quantity: Int): Boolean = quantity >= 1 && stockQuantity >= quantity

    val estimatedMarginPercent: Double?
        get() = if (sellingPrice > 0.0 && costPrice > 0.0) {
            ((sellingPrice - costPrice) / sellingPrice) * 100.0
        } else {
            null
        }
}

private fun escapeField(value: String): String {
    return value
        .replace("\\", "\\\\")
        .replace("\t", "\\t")
        .replace("\n", "\\n")
}

private fun unescapeField(value: String): String {
    val sb = StringBuilder(value.length)
    var i = 0
    while (i < value.length) {
        val ch = value[i]
        if (ch == '\\' && i + 1 < value.length) {
            when (value[i + 1]) {
                '\\' -> { sb.append('\\'); i += 2; continue }
                't' -> { sb.append('\t'); i += 2; continue }
                'n' -> { sb.append('\n'); i += 2; continue }
            }
        }
        sb.append(ch)
        i++
    }
    return sb.toString()
}

fun encodeBatchIngredients(items: List<BatchIngredientLine>): String {
    val cleaned = items.filter { it.name.isNotBlank() || it.cost > 0.0 }
    if (cleaned.isEmpty()) return ""
    return cleaned.joinToString("\n") { item ->
        "${escapeField(item.name.trim())}\t${item.cost}"
    }
}

fun decodeBatchIngredients(raw: String): List<BatchIngredientLine> {
    if (raw.isBlank()) return emptyList()
    return raw.split("\n").mapNotNull { line ->
        val parts = line.split("\t", limit = 2)
        if (parts.size != 2) return@mapNotNull null
        BatchIngredientLine(
            name = unescapeField(parts[0]),
            cost = parts[1].toDoubleOrNull() ?: 0.0
        )
    }
}
