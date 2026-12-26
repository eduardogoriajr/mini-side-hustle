package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.ProductEntity
import com.example.data.local.SaleRecordOutcome
import com.example.export.ReportExporter
import com.example.export.ReportPeriod
import com.example.ui.components.ExportReportSheet
import com.example.ui.components.ProductEditorSheet
import com.example.ui.components.QuickExpenseSheet
import com.example.ui.components.QuickSaleSheet
import com.example.ui.components.StockAdjustmentMode
import com.example.ui.components.UpdateStockSheet
import com.example.ui.navigation.Routes
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BootSplashScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GetStartedTutorialScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.state.HustleViewModel
import com.example.ui.theme.MiniSideHustleTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AppPhase {
    BOOT,
    TUTORIAL,
    MAIN
}

private data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainNavItems = listOf(
    BottomNavItem(Routes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavItem(Routes.LEDGER, "Ledger", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
    BottomNavItem(Routes.STOCK, "Stock", Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
    BottomNavItem(Routes.TRENDS, "Trends", Icons.AutoMirrored.Filled.TrendingUp, Icons.AutoMirrored.Outlined.TrendingUp)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MiniSideHustleApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiniSideHustleApp(viewModel: HustleViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showSaleSheet by remember { mutableStateOf(false) }
    var salePreselectedProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var saleSubmitting by remember { mutableStateOf(false) }
    var saleErrorMessage by remember { mutableStateOf<String?>(null) }
    var returnToSaleAfterRestock by remember { mutableStateOf(false) }
    var showExpenseSheet by remember { mutableStateOf(false) }
    var showProductSheet by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var restockingProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showExportSheet by remember { mutableStateOf(false) }

    var bootDelayElapsed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(1050)
        bootDelayElapsed = true
    }

    val appPhase = when {
        !bootDelayElapsed || !uiState.isSettingsLoaded -> AppPhase.BOOT
        !uiState.settings.hasCompletedOnboarding -> AppPhase.TUTORIAL
        else -> AppPhase.MAIN
    }

    var pendingSavePeriod by remember { mutableStateOf<ReportPeriod?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val period = pendingSavePeriod ?: ReportPeriod.THIS_WEEK
        if (uri != null) {
            scope.launch {
                val payload = viewModel.buildReportPayload(period)
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            ReportExporter.writePdf(out, payload)
                        } ?: error("Unable to open destination file")
                    }
                }
                snackbarHostState.showSnackbar(
                    if (result.isSuccess) "PDF report saved!" else "Could not save PDF."
                )
            }
        }
    }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val period = pendingSavePeriod ?: ReportPeriod.THIS_WEEK
        if (uri != null) {
            scope.launch {
                val payload = viewModel.buildReportPayload(period)
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            ReportExporter.writeCsv(out, payload)
                        } ?: error("Unable to open destination file")
                    }
                }
                snackbarHostState.showSnackbar(
                    if (result.isSuccess) "CSV spreadsheet saved!" else "Could not save CSV."
                )
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDateWindow()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {}
    var hasPromptedNotificationPermission by remember { mutableStateOf(false) }

    LaunchedEffect(appPhase, uiState.products.isNotEmpty()) {
        if (appPhase == AppPhase.MAIN &&
            !hasPromptedNotificationPermission &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            uiState.products.isNotEmpty() &&
            uiState.settings.lowStockAlertsEnabled &&
            !viewModel.hasNotificationPermission()
        ) {
            hasPromptedNotificationPermission = true
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    MiniSideHustleTheme(themeOption = uiState.settings.themeOption) {
        Crossfade(targetState = appPhase, label = "app_phase") { phase ->
            when (phase) {
                AppPhase.BOOT -> BootSplashScreen()
                AppPhase.TUTORIAL -> GetStartedTutorialScreen(
                    initialBusinessName = uiState.settings.businessName,
                    initialCurrencySymbol = uiState.settings.currencySymbol,
                    onSaveShopSetup = { shopName, symbol ->
                        viewModel.updateBusinessName(shopName)
                        viewModel.updateCurrencySymbol(symbol)
                    },
                    onFinish = { openAddProduct ->
                        viewModel.completeOnboarding()
                        if (openAddProduct) {
                            editingProduct = null
                            showProductSheet = true
                        }
                    }
                )
                AppPhase.MAIN -> {
                    val navController = rememberNavController()
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentDestination = navBackStackEntry?.destination
                    val isSettingsRoute = currentDestination?.route == Routes.SETTINGS

                    fun navigateToTab(route: String) {
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useNavigationRail = maxWidth >= 640.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = if (isSettingsRoute) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (!isSettingsRoute) {
                        TopAppBar(
                            title = {
                                Text(
                                    text = uiState.settings.businessName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            actions = {
                                IconButton(
                                    onClick = {
                                        navController.navigate(Routes.SETTINGS) {
                                            launchSingleTop = true
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("settings_button")
                                ) {
                                    Icon(
                                        Icons.Outlined.Settings,
                                        contentDescription = "Open Settings"
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                            )
                        )
                    }
                },
                bottomBar = {
                    if (!isSettingsRoute && !useNavigationRail) {
                        NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                mainNavItems.forEach { item ->
                                    val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(item.route) },
                                        icon = {
                                            if (item.route == Routes.STOCK && uiState.lowStockProducts.isNotEmpty()) {
                                                BadgedBox(
                                                    badge = {
                                                        Badge { Text(uiState.lowStockProducts.size.toString()) }
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                        contentDescription = item.label
                                                    )
                                                }
                                            } else {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.label
                                                )
                                            }
                                        },
                                        label = { Text(item.label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_tab_${item.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (!isSettingsRoute && useNavigationRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                Spacer(Modifier.size(12.dp))
                                mainNavItems.forEach { item ->
                                    val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateToTab(item.route) },
                                        icon = {
                                            if (item.route == Routes.STOCK && uiState.lowStockProducts.isNotEmpty()) {
                                                BadgedBox(
                                                    badge = {
                                                        Badge { Text(uiState.lowStockProducts.size.toString()) }
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                        contentDescription = item.label
                                                    )
                                                }
                                            } else {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.label
                                                )
                                            }
                                        },
                                        label = { Text(item.label) }
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = Routes.HOME,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(Routes.HOME) {
                                DashboardScreen(
                                    uiState = uiState,
                                    onSelectPeriod = viewModel::setDashboardPeriod,
                                    onRecordSaleClick = {
                                        salePreselectedProduct = null
                                        saleErrorMessage = null
                                        saleSubmitting = false
                                        showSaleSheet = true
                                    },
                                    onLogExpenseClick = { showExpenseSheet = true },
                                    onAddProductClick = {
                                        editingProduct = null
                                        showProductSheet = true
                                    },
                                    onOpenStockClick = { navigateToTab(Routes.STOCK) },
                                    onOpenLedgerClick = { navigateToTab(Routes.LEDGER) },
                                    onOpenTrendsClick = { navigateToTab(Routes.TRENDS) },
                                    onExportClick = { showExportSheet = true }
                                )
                            }

                            composable(Routes.LEDGER) {
                                LedgerScreen(
                                    uiState = uiState,
                                    onRecordSaleClick = {
                                        salePreselectedProduct = null
                                        saleErrorMessage = null
                                        saleSubmitting = false
                                        showSaleSheet = true
                                    },
                                    onLogExpenseClick = { showExpenseSheet = true },
                                    onDeleteSale = viewModel::deleteSale,
                                    onDeleteExpense = viewModel::deleteExpense
                                )
                            }

                            composable(Routes.STOCK) {
                                InventoryScreen(
                                    uiState = uiState,
                                    onAddProductClick = {
                                        editingProduct = null
                                        showProductSheet = true
                                    },
                                    onEditProductClick = { product ->
                                        editingProduct = product
                                        showProductSheet = true
                                    },
                                    onDeleteProduct = viewModel::deleteProduct,
                                    onUpdateStockClick = { product -> restockingProduct = product },
                                    onSellProductClick = { product ->
                                        salePreselectedProduct = product
                                        saleErrorMessage = null
                                        saleSubmitting = false
                                        showSaleSheet = true
                                    }
                                )
                            }

                            composable(Routes.TRENDS) {
                                AnalyticsScreen(
                                    uiState = uiState,
                                    onSelectPeriod = viewModel::setAnalyticsPeriod,
                                    onExportClick = { showExportSheet = true }
                                )
                            }

                            composable(Routes.SETTINGS) {
                                SettingsScreen(
                                    uiState = uiState,
                                    hasNotificationPermission = viewModel.hasNotificationPermission(),
                                    onBack = { navController.popBackStack() },
                                    onSaveBusinessName = viewModel::updateBusinessName,
                                    onSelectCurrency = viewModel::updateCurrencySymbol,
                                    onSelectTheme = viewModel::updateTheme,
                                    onToggleLowStockAlerts = viewModel::updateLowStockAlerts,
                                    onCheckNotificationPermission = viewModel::hasNotificationPermission,
                                    onSendTestNotification = viewModel::sendTestNotification,
                                    onOpenExport = { showExportSheet = true },
                                    onReplayTutorial = {
                                        viewModel.replayOnboarding()
                                    }
                                )
                            }
                        }
                    }
                }
            }
                }
            }
        }

        if (showSaleSheet) {
            QuickSaleSheet(
                products = uiState.products,
                currencySymbol = uiState.settings.currencySymbol,
                preselectedProduct = salePreselectedProduct,
                isSubmitting = saleSubmitting,
                errorMessage = saleErrorMessage,
                onClearError = { saleErrorMessage = null },
                onRestockProduct = { product ->
                    showSaleSheet = false
                    salePreselectedProduct = product
                    returnToSaleAfterRestock = true
                    saleErrorMessage = null
                    restockingProduct = product
                },
                onDismiss = {
                    showSaleSheet = false
                    saleSubmitting = false
                    saleErrorMessage = null
                },
                onConfirmSale = { product, customName, qty, price, note ->
                    saleSubmitting = true
                    saleErrorMessage = null
                    viewModel.recordSale(product, customName, qty, price, note) { outcome ->
                        saleSubmitting = false
                        when (outcome) {
                            is SaleRecordOutcome.InventorySaved -> {
                                showSaleSheet = false
                                salePreselectedProduct = null
                                val p = outcome.updatedProduct
                                val msg = if (p.isOutOfStock) {
                                    "Sale recorded! ${p.name} is now out of stock."
                                } else {
                                    "Sale recorded! ${p.stockQuantity} ${p.unitLabel} of ${p.name} left."
                                }
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                            is SaleRecordOutcome.CustomSaved -> {
                                showSaleSheet = false
                                salePreselectedProduct = null
                                scope.launch { snackbarHostState.showSnackbar("Sale recorded!") }
                            }
                            is SaleRecordOutcome.OutOfStock -> {
                                saleErrorMessage = "${outcome.productName} is out of stock (0 ${outcome.unitLabel}). Restock first."
                            }
                            is SaleRecordOutcome.InsufficientStock -> {
                                saleErrorMessage = "Only ${outcome.available} ${outcome.unitLabel} of ${outcome.productName} left in stock."
                            }
                            is SaleRecordOutcome.ProductNotFound -> {
                                saleErrorMessage = "${outcome.productName} is no longer in inventory."
                            }
                            is SaleRecordOutcome.InvalidSale -> {
                                saleErrorMessage = outcome.message
                            }
                        }
                    }
                }
            )
        }

        if (showExpenseSheet) {
            QuickExpenseSheet(
                currencySymbol = uiState.settings.currencySymbol,
                onDismiss = { showExpenseSheet = false },
                onConfirmExpense = { title, category, amount, note ->
                    viewModel.recordExpense(title, category, amount, note)
                    showExpenseSheet = false
                    scope.launch { snackbarHostState.showSnackbar("Expense logged!") }
                }
            )
        }

        if (showProductSheet) {
            ProductEditorSheet(
                currencySymbol = uiState.settings.currencySymbol,
                existingProduct = editingProduct,
                onDismiss = { showProductSheet = false },
                onSave = { id, name, category, unitLabel, price, cost, stock, threshold, batchYield, batchData, expenseAmount, expenseCategory ->
                    viewModel.saveProduct(
                        existingId = id,
                        name = name,
                        category = category,
                        unitLabel = unitLabel,
                        sellingPrice = price,
                        costPrice = cost,
                        stockQuantity = stock,
                        lowStockThreshold = threshold,
                        batchYield = batchYield,
                        batchIngredientsData = batchData,
                        logExpenseAmount = expenseAmount,
                        logExpenseCategory = expenseCategory
                    )
                    showProductSheet = false
                    val msg = when {
                        id != 0L -> "Product updated!"
                        expenseAmount != null && expenseAmount > 0.0 -> "Product added & expense logged!"
                        else -> "Product added!"
                    }
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            )
        }

        restockingProduct?.let { product ->
            UpdateStockSheet(
                product = product,
                currencySymbol = uiState.settings.currencySymbol,
                onDismiss = {
                    restockingProduct = null
                    if (returnToSaleAfterRestock) {
                        returnToSaleAfterRestock = false
                        showSaleSheet = true
                    }
                },
                onConfirmUpdate = { mode, enteredQty, resultingStock, expenseAmount, expenseCategory ->
                    val reopenSale = returnToSaleAfterRestock
                    returnToSaleAfterRestock = false
                    restockingProduct = null
                    val message = when (mode) {
                        StockAdjustmentMode.ADD -> if (expenseAmount != null && expenseAmount > 0.0) {
                            "Added +$enteredQty ${product.unitLabel} & logged expense"
                        } else {
                            "Added +$enteredQty ${product.unitLabel} ($resultingStock in stock)"
                        }
                        StockAdjustmentMode.REMOVE -> "Removed ${product.stockQuantity - resultingStock} ${product.unitLabel} ($resultingStock left)"
                        StockAdjustmentMode.SET -> "Stock set to $resultingStock ${product.unitLabel}"
                    }
                    val onStockSaved: (ProductEntity?) -> Unit = { updated ->
                        if (reopenSale) {
                            salePreselectedProduct = updated ?: product.copy(stockQuantity = resultingStock)
                            saleErrorMessage = null
                            saleSubmitting = false
                            showSaleSheet = true
                        }
                        scope.launch { snackbarHostState.showSnackbar(message) }
                    }
                    when (mode) {
                        StockAdjustmentMode.ADD -> viewModel.restockProduct(
                            product = product,
                            addedQty = enteredQty,
                            logExpenseAmount = expenseAmount,
                            logExpenseCategory = expenseCategory,
                            onUpdated = onStockSaved
                        )
                        StockAdjustmentMode.REMOVE -> viewModel.adjustStock(product, -enteredQty, onUpdated = onStockSaved)
                        StockAdjustmentMode.SET -> viewModel.setStock(product, resultingStock, onUpdated = onStockSaved)
                    }
                }
            )
        }

        if (showExportSheet) {
            ExportReportSheet(
                onDismiss = { showExportSheet = false },
                onSharePdf = { period ->
                    showExportSheet = false
                    scope.launch {
                        val result = runCatching {
                            val payload = viewModel.buildReportPayload(period)
                            val uri = withContext(Dispatchers.IO) {
                                ReportExporter.createShareablePdfUri(context, payload)
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/pdf"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(Intent.EXTRA_SUBJECT, "${payload.businessName} - ${period.label} Report")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share PDF Report"))
                        }
                        if (result.isFailure) {
                            snackbarHostState.showSnackbar("Could not share PDF report.")
                        }
                    }
                },
                onSavePdf = { period ->
                    showExportSheet = false
                    pendingSavePeriod = period
                    savePdfLauncher.launch(ReportExporter.suggestedFileName(period, "pdf"))
                },
                onShareCsv = { period ->
                    showExportSheet = false
                    scope.launch {
                        val result = runCatching {
                            val payload = viewModel.buildReportPayload(period)
                            val uri = withContext(Dispatchers.IO) {
                                ReportExporter.createShareableCsvUri(context, payload)
                            }
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(Intent.EXTRA_SUBJECT, "${payload.businessName} - ${period.label} CSV")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share CSV Spreadsheet"))
                        }
                        if (result.isFailure) {
                            snackbarHostState.showSnackbar("Could not share CSV spreadsheet.")
                        }
                    }
                },
                onSaveCsv = { period ->
                    showExportSheet = false
                    pendingSavePeriod = period
                    saveCsvLauncher.launch(ReportExporter.suggestedFileName(period, "csv"))
                }
            )
        }
    }
}
