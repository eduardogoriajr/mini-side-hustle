package com.example.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.AppSettings
import com.example.data.local.ExpenseEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.ProductEntity
import com.example.data.local.SaleEntity
import com.example.data.local.SaleRecordOutcome
import com.example.data.repository.HustleRepository
import com.example.export.ReportExporter
import com.example.export.ReportPayload
import com.example.export.ReportPeriod
import com.example.notifications.LowStockNotifier
import com.example.ui.theme.AppThemeOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class DashboardPeriod(val label: String) {
    TODAY("Today"),
    SEVEN_DAYS("7 Days"),
    THIRTY_DAYS("30 Days"),
    ALL_TIME("All Time")
}

enum class AnalyticsPeriod(val label: String) {
    SEVEN_DAYS("7 Days"),
    THIRTY_DAYS("30 Days"),
    ALL_TIME("All Time")
}

data class DailyTrendPoint(
    val dayShortLabel: String,
    val fullDateLabel: String,
    val sales: Double,
    val expenses: Double
) {
    val netProfit: Double get() = sales - expenses
}

data class WeeklyTrendPoint(
    val weekLabel: String,
    val rangeLabel: String,
    val sales: Double,
    val expenses: Double
) {
    val netProfit: Double get() = sales - expenses
}

data class TopProductStat(
    val name: String,
    val unitsSold: Int,
    val revenue: Double,
    val estimatedGrossProfit: Double?,
    val estimatedMarginPct: Double?,
    val unitShare: Float
)

data class ExpenseCategoryStat(
    val category: String,
    val amount: Double,
    val ratio: Float
)

data class HustleUiState(
    val isSettingsLoaded: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val products: List<ProductEntity> = emptyList(),
    val sales: List<SaleEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val selectedPeriod: DashboardPeriod = DashboardPeriod.TODAY,
    val selectedAnalyticsPeriod: AnalyticsPeriod = AnalyticsPeriod.SEVEN_DAYS,
    val periodSalesTotal: Double = 0.0,
    val periodExpensesTotal: Double = 0.0,
    val periodNetProfit: Double = 0.0,
    val periodUnitsSold: Int = 0,
    val periodProfitMarginPct: Double? = null,
    val inventoryTotalUnits: Int = 0,
    val inventoryRetailValue: Double = 0.0,
    val lowStockProducts: List<ProductEntity> = emptyList(),
    val analyticsSalesTotal: Double = 0.0,
    val analyticsExpensesTotal: Double = 0.0,
    val analyticsNetProfit: Double = 0.0,
    val analyticsUnitsSold: Int = 0,
    val analyticsProfitMarginPct: Double? = null,
    val analyticsComparisonPct: Double? = null,
    val analyticsComparisonLabel: String? = null,
    val weeklyDailyPoints: List<DailyTrendPoint> = emptyList(),
    val fourWeekPoints: List<WeeklyTrendPoint> = emptyList(),
    val thisWeekSalesTotal: Double = 0.0,
    val prevWeekSalesTotal: Double = 0.0,
    val weeklyGrowthPercent: Double? = null,
    val topProducts: List<TopProductStat> = emptyList(),
    val expenseCategories: List<ExpenseCategoryStat> = emptyList()
)

class HustleViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val repository = HustleRepository(database.miniHustleDao())
    private val preferences = PreferencesRepository(application)
    private val notifier = LowStockNotifier(application)

    private val selectedPeriod = MutableStateFlow(DashboardPeriod.TODAY)
    private val selectedAnalyticsPeriod = MutableStateFlow(AnalyticsPeriod.SEVEN_DAYS)
    private val clockRefreshTick = MutableStateFlow(0L)

    val uiState: StateFlow<HustleUiState> = combine(
        combine(preferences.settingsFlow, repository.products, repository.sales) { settings, products, sales ->
            Triple(settings, products, sales)
        },
        repository.expenses,
        selectedPeriod,
        selectedAnalyticsPeriod,
        clockRefreshTick
    ) { (settings, products, sales), expenses, dashPeriod, analyticsPeriod, _ ->
        buildUiState(settings, products, sales, expenses, dashPeriod, analyticsPeriod)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HustleUiState()
    )

    init {
        notifier.ensureChannel()
    }

    fun refreshDateWindow() {
        clockRefreshTick.value = System.currentTimeMillis()
    }

    fun setDashboardPeriod(period: DashboardPeriod) {
        selectedPeriod.value = period
    }

    fun setAnalyticsPeriod(period: AnalyticsPeriod) {
        selectedAnalyticsPeriod.value = period
    }

    fun saveProduct(
        existingId: Long = 0L,
        name: String,
        category: String,
        unitLabel: String,
        sellingPrice: Double,
        costPrice: Double,
        stockQuantity: Int,
        lowStockThreshold: Int,
        batchYield: Int = 1,
        batchIngredientsData: String = "",
        logExpenseAmount: Double? = null,
        logExpenseCategory: String = "Ingredients"
    ) {
        viewModelScope.launch {
            val cleanName = name.trim()
            val cleanUnit = unitLabel.trim().ifEmpty { "pcs" }
            val safeYield = batchYield.coerceAtLeast(1)
            val safeStock = stockQuantity.coerceAtLeast(0)
            val product = ProductEntity(
                id = existingId,
                name = cleanName,
                category = category.trim().ifEmpty { "General" },
                unitLabel = cleanUnit,
                sellingPrice = sellingPrice.coerceAtLeast(0.0),
                costPrice = costPrice.coerceAtLeast(0.0),
                stockQuantity = safeStock,
                lowStockThreshold = lowStockThreshold.coerceAtLeast(0),
                batchYield = safeYield,
                batchIngredientsData = batchIngredientsData
            )
            val expense = if (existingId == 0L && logExpenseAmount != null && logExpenseAmount > 0.0) {
                ExpenseEntity(
                    title = "Initial batch: $cleanName ($safeStock $cleanUnit)",
                    category = logExpenseCategory.trim().ifEmpty { "Ingredients" },
                    amount = logExpenseAmount,
                    note = "Logged when adding product"
                )
            } else {
                null
            }
            val saved = repository.saveProductWithExpense(product, expense)
            notifier.notifyIfLowStock(saved, uiState.value.settings.lowStockAlertsEnabled)
        }
    }

    fun deleteProduct(product: ProductEntity) {
        viewModelScope.launch {
            repository.deleteProduct(product)
        }
    }

    fun adjustStock(product: ProductEntity, delta: Int, onUpdated: (ProductEntity?) -> Unit = {}) {
        if (delta == 0) {
            onUpdated(product)
            return
        }
        viewModelScope.launch {
            val updated = repository.adjustStock(product.id, delta)
            if (updated != null && delta < 0) {
                notifier.notifyIfLowStock(updated, uiState.value.settings.lowStockAlertsEnabled)
            }
            onUpdated(updated)
        }
    }

    fun setStock(product: ProductEntity, newStock: Int, onUpdated: (ProductEntity?) -> Unit = {}) {
        val safeStock = newStock.coerceAtLeast(0)
        viewModelScope.launch {
            val updated = repository.setStock(product.id, safeStock)
            if (updated != null && updated.stockQuantity < product.stockQuantity) {
                notifier.notifyIfLowStock(updated, uiState.value.settings.lowStockAlertsEnabled)
            }
            onUpdated(updated)
        }
    }

    fun restockProduct(
        product: ProductEntity,
        addedQty: Int,
        logExpenseAmount: Double? = null,
        logExpenseCategory: String = "Ingredients",
        onUpdated: (ProductEntity?) -> Unit = {}
    ) {
        if (addedQty <= 0) {
            onUpdated(product)
            return
        }
        viewModelScope.launch {
            val expense = if (logExpenseAmount != null && logExpenseAmount > 0.0) {
                ExpenseEntity(
                    title = "Restock: ${product.name} (+$addedQty ${product.unitLabel})",
                    category = logExpenseCategory.trim().ifEmpty { "Ingredients" },
                    amount = logExpenseAmount,
                    note = "Logged when restocking"
                )
            } else {
                null
            }
            val updated = repository.adjustStockWithExpense(product.id, addedQty, expense)
            onUpdated(updated)
        }
    }

    fun recordSale(
        product: ProductEntity?,
        customName: String,
        quantity: Int,
        unitPrice: Double,
        note: String,
        timestamp: Long = System.currentTimeMillis(),
        onResult: (SaleRecordOutcome) -> Unit = {}
    ) {
        if (quantity < 1) {
            onResult(SaleRecordOutcome.InvalidSale("Quantity must be at least 1."))
            return
        }
        if (unitPrice <= 0.0) {
            onResult(SaleRecordOutcome.InvalidSale("Enter a unit price above 0."))
            return
        }
        val cleanCustomName = customName.trim()
        if (product == null && cleanCustomName.isEmpty()) {
            onResult(SaleRecordOutcome.InvalidSale("Enter an item name."))
            return
        }
        if (product != null) {
            if (product.stockQuantity <= 0) {
                onResult(SaleRecordOutcome.OutOfStock(product.name, product.unitLabel))
                return
            }
            if (quantity > product.stockQuantity) {
                onResult(SaleRecordOutcome.InsufficientStock(product.name, product.stockQuantity, product.unitLabel))
                return
            }
        }
        val title = product?.name ?: cleanCustomName
        val unitCost = product?.costPrice ?: 0.0
        val sale = SaleEntity(
            productId = product?.id,
            productName = title,
            quantity = quantity,
            unitPrice = unitPrice,
            unitCost = unitCost,
            totalAmount = quantity * unitPrice,
            note = note.trim(),
            timestamp = timestamp
        )
        viewModelScope.launch {
            val outcome = repository.recordSale(sale)
            if (outcome is SaleRecordOutcome.InventorySaved) {
                notifier.notifyIfLowStock(outcome.updatedProduct, uiState.value.settings.lowStockAlertsEnabled)
            }
            onResult(outcome)
        }
    }

    fun deleteSale(sale: SaleEntity, restoreStock: Boolean) {
        viewModelScope.launch {
            repository.deleteSale(sale, restoreStock)
        }
    }

    fun recordExpense(
        title: String,
        category: String,
        amount: Double,
        note: String,
        timestamp: Long = System.currentTimeMillis()
    ) {
        if (amount <= 0.0) return
        val expense = ExpenseEntity(
            title = title.trim().ifEmpty { category },
            category = category.trim().ifEmpty { "Other" },
            amount = amount,
            note = note.trim(),
            timestamp = timestamp
        )
        viewModelScope.launch {
            repository.recordExpense(expense)
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
        }
    }

    fun updateBusinessName(name: String) {
        viewModelScope.launch { preferences.setBusinessName(name) }
    }

    fun updateCurrencySymbol(symbol: String) {
        viewModelScope.launch { preferences.setCurrencySymbol(symbol) }
    }

    fun updateTheme(themeOption: AppThemeOption) {
        viewModelScope.launch { preferences.setThemeOption(themeOption) }
    }

    fun updateLowStockAlerts(enabled: Boolean) {
        viewModelScope.launch { preferences.setLowStockAlertsEnabled(enabled) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { preferences.setOnboardingCompleted(true) }
    }

    fun replayOnboarding() {
        viewModelScope.launch { preferences.setOnboardingCompleted(false) }
    }

    fun hasNotificationPermission(): Boolean = notifier.hasNotificationPermission()

    fun sendTestNotification(): Boolean {
        return notifier.sendTestNotification(uiState.value.settings.businessName)
    }

    fun buildReportPayload(period: ReportPeriod): ReportPayload {
        val state = uiState.value
        val startMs = ReportExporter.filterRangeStart(period)
        val filteredSales = state.sales.filter { it.timestamp >= startMs }
        val filteredExpenses = state.expenses.filter { it.timestamp >= startMs }
        val salesSum = filteredSales.sumOf { it.totalAmount }
        val expensesSum = filteredExpenses.sumOf { it.amount }
        return ReportPayload(
            businessName = state.settings.businessName,
            currencySymbol = state.settings.currencySymbol,
            period = period,
            sales = filteredSales,
            expenses = filteredExpenses,
            totalSales = salesSum,
            totalExpenses = expensesSum,
            netProfit = salesSum - expensesSum
        )
    }

    private fun buildUiState(
        settings: AppSettings,
        products: List<ProductEntity>,
        sales: List<SaleEntity>,
        expenses: List<ExpenseEntity>,
        period: DashboardPeriod,
        analyticsPeriod: AnalyticsPeriod
    ): HustleUiState {
        val periodStart = periodStartMillis(period)
        val periodSales = sales.filter { it.timestamp >= periodStart }
        val periodExpenses = expenses.filter { it.timestamp >= periodStart }

        val salesTotal = periodSales.sumOf { it.totalAmount }
        val expensesTotal = periodExpenses.sumOf { it.amount }
        val periodNet = salesTotal - expensesTotal
        val unitsSold = periodSales.sumOf { it.quantity }
        val periodMarginPct = if (salesTotal > 0.0) (periodNet / salesTotal) * 100.0 else null

        val inventoryTotalUnits = products.sumOf { it.stockQuantity }
        val inventoryRetailValue = products.sumOf { it.stockQuantity * it.sellingPrice }

        val analyticsStart = analyticsPeriodStartMillis(analyticsPeriod)
        val analyticsSales = sales.filter { it.timestamp >= analyticsStart }
        val analyticsExpenses = expenses.filter { it.timestamp >= analyticsStart }

        val aSalesTotal = analyticsSales.sumOf { it.totalAmount }
        val aExpensesTotal = analyticsExpenses.sumOf { it.amount }
        val aNetProfit = aSalesTotal - aExpensesTotal
        val aUnitsSold = analyticsSales.sumOf { it.quantity }
        val aMarginPct = if (aSalesTotal > 0.0) (aNetProfit / aSalesTotal) * 100.0 else null

        val dayShortFmt = SimpleDateFormat("EEE", Locale.getDefault())
        val fullDateFmt = SimpleDateFormat("MMM d", Locale.getDefault())
        val dailyPoints = (6 downTo 0).map { daysAgo ->
            val (start, end) = dayBoundsMillis(daysAgo)
            val daySales = sales.filter { it.timestamp in start..end }.sumOf { it.totalAmount }
            val dayExpenses = expenses.filter { it.timestamp in start..end }.sumOf { it.amount }
            val d = Date(start)
            DailyTrendPoint(
                dayShortLabel = dayShortFmt.format(d).take(3),
                fullDateLabel = fullDateFmt.format(d),
                sales = daySales,
                expenses = dayExpenses
            )
        }

        val thisWeekStart = dayBoundsMillis(6).first
        val prevWeekStart = dayBoundsMillis(13).first
        val prevWeekEnd = dayBoundsMillis(7).second
        val thisWeekSales = sales.filter { it.timestamp >= thisWeekStart }.sumOf { it.totalAmount }
        val prevWeekSales = sales.filter { it.timestamp in prevWeekStart..prevWeekEnd }.sumOf { it.totalAmount }
        val growthPct = if (prevWeekSales > 0.0) {
            ((thisWeekSales - prevWeekSales) / prevWeekSales) * 100.0
        } else {
            null
        }

        val (analyticsComparisonPct, analyticsComparisonLabel) = when (analyticsPeriod) {
            AnalyticsPeriod.SEVEN_DAYS -> growthPct to "vs prev 7d"
            AnalyticsPeriod.THIRTY_DAYS -> {
                val prev30Start = dayBoundsMillis(59).first
                val prev30End = dayBoundsMillis(30).second
                val prev30Sales = sales.filter { it.timestamp in prev30Start..prev30End }.sumOf { it.totalAmount }
                val pct30 = if (prev30Sales > 0.0) {
                    ((aSalesTotal - prev30Sales) / prev30Sales) * 100.0
                } else {
                    null
                }
                pct30 to "vs prev 30d"
            }
            AnalyticsPeriod.ALL_TIME -> null to null
        }

        val weekFmt = SimpleDateFormat("MMM d", Locale.getDefault())
        val fourWeeks = (3 downTo 0).map { weekOffset ->
            val startDayAgo = weekOffset * 7 + 6
            val endDayAgo = weekOffset * 7
            val start = dayBoundsMillis(startDayAgo).first
            val end = dayBoundsMillis(endDayAgo).second
            val wSales = sales.filter { it.timestamp in start..end }.sumOf { it.totalAmount }
            val wExp = expenses.filter { it.timestamp in start..end }.sumOf { it.amount }
            WeeklyTrendPoint(
                weekLabel = if (weekOffset == 0) "This Wk" else "${weekOffset}w ago",
                rangeLabel = "${weekFmt.format(Date(start))} - ${weekFmt.format(Date(end))}",
                sales = wSales,
                expenses = wExp
            )
        }

        val productLookup = products.associateBy { it.id }
        val groupedSales = analyticsSales.groupBy { sale ->
            sale.productId?.let { "p_$it" } ?: "c_${sale.productName.trim().lowercase(Locale.US)}"
        }
        val maxUnits = groupedSales.maxOfOrNull { (_, list) -> list.sumOf { it.quantity } }?.coerceAtLeast(1) ?: 1
        val topProducts = groupedSales
            .map { (_, items) ->
                val latestSale = items.maxByOrNull { it.timestamp } ?: items.first()
                val displayName = latestSale.productId?.let { productLookup[it]?.name } ?: latestSale.productName
                val units = items.sumOf { it.quantity }
                val rev = items.sumOf { it.totalAmount }
                val costSum = items.sumOf { sale ->
                    val refCost = if (sale.unitCost > 0.0) {
                        sale.unitCost
                    } else {
                        sale.productId?.let { productLookup[it]?.costPrice } ?: 0.0
                    }
                    refCost * sale.quantity
                }
                val hasCostRef = costSum > 0.0 && rev > 0.0
                TopProductStat(
                    name = displayName,
                    unitsSold = units,
                    revenue = rev,
                    estimatedGrossProfit = if (hasCostRef) rev - costSum else null,
                    estimatedMarginPct = if (hasCostRef) ((rev - costSum) / rev) * 100.0 else null,
                    unitShare = (units.toFloat() / maxUnits.toFloat()).coerceIn(0f, 1f)
                )
            }
            .sortedWith(compareByDescending<TopProductStat> { it.unitsSold }.thenByDescending { it.revenue })
            .take(6)

        val totalExpDenom = aExpensesTotal.coerceAtLeast(0.01)
        val expenseCats = analyticsExpenses
            .groupBy { it.category }
            .map { (cat, items) ->
                val sum = items.sumOf { it.amount }
                ExpenseCategoryStat(
                    category = cat,
                    amount = sum,
                    ratio = (sum / totalExpDenom).toFloat().coerceIn(0f, 1f)
                )
            }
            .sortedByDescending { it.amount }

        return HustleUiState(
            isSettingsLoaded = true,
            settings = settings,
            products = products,
            sales = sales,
            expenses = expenses,
            selectedPeriod = period,
            selectedAnalyticsPeriod = analyticsPeriod,
            periodSalesTotal = salesTotal,
            periodExpensesTotal = expensesTotal,
            periodNetProfit = periodNet,
            periodUnitsSold = unitsSold,
            periodProfitMarginPct = periodMarginPct,
            inventoryTotalUnits = inventoryTotalUnits,
            inventoryRetailValue = inventoryRetailValue,
            lowStockProducts = products.filter { it.needsRestockAlert }.sortedBy { it.stockQuantity },
            analyticsSalesTotal = aSalesTotal,
            analyticsExpensesTotal = aExpensesTotal,
            analyticsNetProfit = aNetProfit,
            analyticsUnitsSold = aUnitsSold,
            analyticsProfitMarginPct = aMarginPct,
            analyticsComparisonPct = analyticsComparisonPct,
            analyticsComparisonLabel = analyticsComparisonLabel,
            weeklyDailyPoints = dailyPoints,
            fourWeekPoints = fourWeeks,
            thisWeekSalesTotal = thisWeekSales,
            prevWeekSalesTotal = prevWeekSales,
            weeklyGrowthPercent = growthPct,
            topProducts = topProducts,
            expenseCategories = expenseCats
        )
    }

    private fun periodStartMillis(period: DashboardPeriod): Long {
        val cal = Calendar.getInstance()
        return when (period) {
            DashboardPeriod.TODAY -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                cal.timeInMillis
            }
            DashboardPeriod.SEVEN_DAYS -> dayBoundsMillis(6).first
            DashboardPeriod.THIRTY_DAYS -> dayBoundsMillis(29).first
            DashboardPeriod.ALL_TIME -> 0L
        }
    }

    private fun analyticsPeriodStartMillis(period: AnalyticsPeriod): Long {
        return when (period) {
            AnalyticsPeriod.SEVEN_DAYS -> dayBoundsMillis(6).first
            AnalyticsPeriod.THIRTY_DAYS -> dayBoundsMillis(29).first
            AnalyticsPeriod.ALL_TIME -> 0L
        }
    }

    private fun dayBoundsMillis(daysAgo: Int): Pair<Long, Long> {
        val startCal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -daysAgo)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -daysAgo)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return startCal.timeInMillis to endCal.timeInMillis
    }
}
