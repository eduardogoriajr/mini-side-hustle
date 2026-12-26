package com.example

import com.example.data.local.BatchIngredientLine
import com.example.data.local.ExpenseEntity
import com.example.data.local.ProductEntity
import com.example.data.local.SaleEntity
import com.example.data.local.decodeBatchIngredients
import com.example.data.local.encodeBatchIngredients
import com.example.export.ReportExporter
import com.example.export.ReportPayload
import com.example.export.ReportPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class ExampleUnitTest {

    @Test
    fun `product low stock threshold and estimated margin work`() {
        val okProduct = ProductEntity(
            name = "Cookies",
            category = "Baked Goods",
            sellingPrice = 50.0,
            costPrice = 20.0,
            stockQuantity = 10,
            lowStockThreshold = 5
        )
        val lowProduct = okProduct.copy(stockQuantity = 5)
        val outProduct = okProduct.copy(stockQuantity = 0)

        assertFalse(okProduct.needsRestockAlert)
        assertTrue(lowProduct.isLowStock)
        assertTrue(lowProduct.needsRestockAlert)
        assertTrue(outProduct.isOutOfStock)
        assertTrue(outProduct.needsRestockAlert)
        assertEquals(60.0, okProduct.estimatedMarginPercent ?: 0.0, 0.01)
    }

    @Test
    fun `batch ingredients encode and decode cleanly`() {
        val lines = listOf(
            BatchIngredientLine("Graham Crackers", 90.0),
            BatchIngredientLine("Condensed Milk", 65.0)
        )
        val encoded = encodeBatchIngredients(lines)
        val decoded = decodeBatchIngredients(encoded)
        assertEquals(2, decoded.size)
        assertEquals("Graham Crackers", decoded[0].name)
        assertEquals(90.0, decoded[0].cost, 0.01)
        assertEquals("Condensed Milk", decoded[1].name)
        assertEquals(65.0, decoded[1].cost, 0.01)
    }

    @Test
    fun `csv exporter formats manual cash-flow sales expenses and net profit accurately`() {
        val payload = ReportPayload(
            businessName = "Kuya Cookies",
            currencySymbol = "₱",
            period = ReportPeriod.THIS_WEEK,
            sales = listOf(
                SaleEntity(
                    id = 1,
                    productName = "Graham Balls, Pack",
                    quantity = 3,
                    unitPrice = 45.0,
                    unitCost = 15.0,
                    totalAmount = 135.0
                )
            ),
            expenses = listOf(
                ExpenseEntity(id = 1, title = "Graham & Milk Receipt", category = "Ingredients", amount = 60.0)
            ),
            totalSales = 135.0,
            totalExpenses = 60.0,
            netProfit = 75.0
        )

        val csvOut = ByteArrayOutputStream()
        ReportExporter.writeCsv(csvOut, payload)
        val csvText = csvOut.toString(Charsets.UTF_8.name())

        assertTrue(csvText.contains("Business,Kuya Cookies"))
        assertTrue(csvText.contains("Logged Expenses,60.00"))
        assertTrue(csvText.contains("Net Profit,75.00"))
        assertTrue(csvText.contains("\"Graham Balls, Pack\""))
        assertTrue(csvText.contains("Graham & Milk Receipt"))
    }

    @Test
    fun `currency and decimal helpers handle negative zero and invalid input`() {
        assertEquals("₱0.00", com.example.ui.components.formatCurrency(-0.001, "₱"))
        assertEquals("₱0", com.example.ui.components.formatCompactCurrency(-0.1, "₱"))
        assertEquals("50", com.example.ui.components.formatEditableDecimal(50.0))
        assertEquals("9.5", com.example.ui.components.formatEditableDecimal(9.5))
        assertEquals("12.75", com.example.ui.components.formatEditableDecimal(12.75))
        assertEquals("190.50", com.example.ui.components.sanitizeDecimalInput("190.5.0abc"))
    }

    @Test
    fun `product canSell blocks out of stock oversell and non-positive quantities`() {
        val inStock = ProductEntity(
            name = "Coffee Jelly",
            category = "Desserts",
            sellingPrice = 35.0,
            stockQuantity = 5
        )
        val outOfStock = inStock.copy(stockQuantity = 0)

        assertTrue(inStock.canSell(1))
        assertTrue(inStock.canSell(5))
        assertFalse(inStock.canSell(6))
        assertFalse(inStock.canSell(0))
        assertFalse(inStock.canSell(-2))
        assertFalse(outOfStock.canSell(1))
        assertFalse(outOfStock.canSell(0))
    }

    @Test
    fun `cash tender suggestions pick practical next bill denominations`() {
        assertEquals(
            listOf(40.0, 50.0, 100.0),
            com.example.ui.components.suggestCashTenderAmounts(35.0)
        )
        assertEquals(
            listOf(150.0, 200.0, 500.0),
            com.example.ui.components.suggestCashTenderAmounts(140.0)
        )
        assertTrue(com.example.ui.components.suggestCashTenderAmounts(0.0).isEmpty())
    }

    @Test
    fun `day group labels categorize today yesterday and earlier dates`() {
        val now = System.currentTimeMillis()
        val oneDayMs = 24L * 60L * 60L * 1000L
        assertEquals("Today", com.example.ui.components.formatDayGroupLabel(now, now))
        assertEquals("Yesterday", com.example.ui.components.formatDayGroupLabel(now - oneDayMs, now))
        val olderLabel = com.example.ui.components.formatDayGroupLabel(now - (5L * oneDayMs), now)
        assertFalse(olderLabel == "Today" || olderLabel == "Yesterday")
        assertTrue(olderLabel.isNotBlank())
    }
}
