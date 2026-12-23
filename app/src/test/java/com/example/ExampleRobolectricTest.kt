package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.ExpenseEntity
import com.example.data.local.ProductEntity
import com.example.data.local.SaleEntity
import com.example.data.local.SaleRecordOutcome
import com.example.data.repository.HustleRepository
import com.example.export.ReportExporter
import com.example.export.ReportPayload
import com.example.export.ReportPeriod
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches MiniSideHustle`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("MiniSideHustle", appName)
    }

    @Test
    fun `recording sale decrements product stock and triggers low stock state`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = HustleRepository(db.miniHustleDao())
            val saved = repo.saveProduct(
                ProductEntity(
                    name = "Graham Balls",
                    category = "Snacks",
                    unitLabel = "pack",
                    sellingPrice = 50.0,
                    costPrice = 25.0,
                    stockQuantity = 8,
                    lowStockThreshold = 5
                )
            )
            val outcome = repo.recordSale(
                SaleEntity(
                    productId = saved.id,
                    productName = saved.name,
                    quantity = 4,
                    unitPrice = 50.0,
                    unitCost = 25.0,
                    totalAmount = 200.0
                )
            )
            assertTrue(outcome is SaleRecordOutcome.InventorySaved)
            val updated = (outcome as SaleRecordOutcome.InventorySaved).updatedProduct
            assertEquals(4, updated.stockQuantity)
            assertTrue(updated.needsRestockAlert)
            assertEquals(1, repo.sales.first().size)

            val oversellOutcome = repo.recordSale(
                SaleEntity(
                    productId = saved.id,
                    productName = saved.name,
                    quantity = 5,
                    unitPrice = 50.0,
                    unitCost = 25.0,
                    totalAmount = 250.0
                )
            )
            assertTrue(oversellOutcome is SaleRecordOutcome.InsufficientStock)
            assertEquals(1, repo.sales.first().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun `csv and pdf exporters produce non-empty outputs`() {
        val payload = ReportPayload(
            businessName = "Kuya Cookies",
            currencySymbol = "₱",
            period = ReportPeriod.THIS_WEEK,
            sales = listOf(
                SaleEntity(id = 1, productName = "Choco Chip Cookie", quantity = 3, unitPrice = 45.0, totalAmount = 135.0)
            ),
            expenses = listOf(
                ExpenseEntity(id = 1, title = "Butter & Flour", category = "Ingredients", amount = 60.0)
            ),
            totalSales = 135.0,
            totalExpenses = 60.0,
            netProfit = 75.0
        )

        val csvOut = ByteArrayOutputStream()
        ReportExporter.writeCsv(csvOut, payload)
        val csvText = csvOut.toString(Charsets.UTF_8.name())
        assertTrue(csvText.contains("Kuya Cookies"))
        assertTrue(csvText.contains("Choco Chip Cookie"))
        assertTrue(csvText.contains("75.00"))

        val pdfOut = ByteArrayOutputStream()
        ReportExporter.writePdf(pdfOut, payload)
        val pdfBytes = pdfOut.toByteArray()
        assertTrue(pdfBytes.isNotEmpty())
        assertTrue(String(pdfBytes, 0, 4, Charsets.US_ASCII) == "%PDF")
    }
}
