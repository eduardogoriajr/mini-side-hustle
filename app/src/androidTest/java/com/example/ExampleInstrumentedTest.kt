package com.example

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.local.ExpenseEntity
import com.example.data.local.SaleEntity
import com.example.export.ReportExporter
import com.example.export.ReportPayload
import com.example.export.ReportPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @Test
    fun useAppContext() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals(BuildConfig.APPLICATION_ID, appContext.packageName)
    }

    @Test
    fun pdfExporterProducesValidPdfBytes() {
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

        val pdfOut = ByteArrayOutputStream()
        ReportExporter.writePdf(pdfOut, payload)
        val pdfBytes = pdfOut.toByteArray()
        assertTrue(pdfBytes.isNotEmpty())
        assertEquals("%PDF", String(pdfBytes, 0, 4, Charsets.US_ASCII))
    }
}
