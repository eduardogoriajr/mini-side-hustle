package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ExpenseEntity
import com.example.data.local.SaleEntity
import com.example.ui.components.formatCurrency
import com.example.ui.components.formatTimestamp
import com.example.ui.state.DashboardPeriod
import com.example.ui.state.HustleUiState
import com.example.ui.theme.LocalHustleSemantics
import java.util.Locale

sealed interface RecentActivityItem {
    val timestamp: Long
    data class SaleItem(val sale: SaleEntity) : RecentActivityItem {
        override val timestamp: Long get() = sale.timestamp
    }
    data class ExpenseItem(val expense: ExpenseEntity) : RecentActivityItem {
        override val timestamp: Long get() = expense.timestamp
    }
}

@Composable
fun DashboardScreen(
    uiState: HustleUiState,
    onSelectPeriod: (DashboardPeriod) -> Unit,
    onRecordSaleClick: () -> Unit,
    onLogExpenseClick: () -> Unit,
    onAddProductClick: () -> Unit,
    onOpenStockClick: () -> Unit,
    onOpenLedgerClick: () -> Unit,
    onOpenTrendsClick: () -> Unit,
    onExportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantics = LocalHustleSemantics.current
    val currency = uiState.settings.currencySymbol
    val isBrandNew = uiState.products.isEmpty() && uiState.sales.isEmpty() && uiState.expenses.isEmpty()

    val recentItems = (uiState.sales.map { RecentActivityItem.SaleItem(it) } +
        uiState.expenses.map { RecentActivityItem.ExpenseItem(it) })
        .sortedByDescending { it.timestamp }
        .take(5)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DashboardPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = uiState.selectedPeriod == period,
                            onClick = { onSelectPeriod(period) },
                            label = { Text(period.label) },
                            modifier = Modifier.testTag("period_chip_${period.name.lowercase()}")
                        )
                    }
                }
            }

            item {
                val profitPositive = uiState.periodNetProfit >= 0.0
                val accentColor = when {
                    uiState.periodSalesTotal == 0.0 && uiState.periodExpensesTotal == 0.0 -> MaterialTheme.colorScheme.primary
                    profitPositive -> semantics.profitPositive
                    else -> semantics.expenseNegative
                }
                Card(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(accentColor)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Net Profit (${uiState.selectedPeriod.label})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        uiState.periodProfitMarginPct?.let { margin ->
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (margin >= 0.0) semantics.profitContainer else semantics.expenseContainer
                                            ) {
                                                Text(
                                                    text = String.format(Locale.US, "%.0f%%", margin),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (margin >= 0.0) semantics.onProfitContainer else semantics.onExpenseContainer,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = formatCurrency(uiState.periodNetProfit, currency),
                                        style = MaterialTheme.typography.displayMedium,
                                        color = if (profitPositive) semantics.profitPositive else semantics.expenseNegative
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable(onClick = onExportClick)
                                        .testTag("export_report_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Outlined.FileDownload,
                                            contentDescription = "Export PDF or CSV report",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "Export",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = semantics.profitContainer.copy(alpha = 0.7f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.ArrowUpward,
                                            contentDescription = null,
                                            tint = semantics.onProfitContainer,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            "Sales (${uiState.periodUnitsSold} sold)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = semantics.onProfitContainer
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = formatCurrency(uiState.periodSalesTotal, currency),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = semantics.onProfitContainer,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = semantics.expenseContainer.copy(alpha = 0.7f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.ArrowDownward,
                                            contentDescription = null,
                                            tint = semantics.onExpenseContainer,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            "Expenses",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = semantics.onExpenseContainer
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = formatCurrency(uiState.periodExpensesTotal, currency),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = semantics.onExpenseContainer,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onRecordSaleClick,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("record_sale_button")
                    ) {
                        Icon(Icons.Default.AddCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Record Sale", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onLogExpenseClick,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.2.dp, semantics.expenseNegative.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = semantics.expenseNegative),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("log_expense_button")
                    ) {
                        Icon(Icons.Default.RemoveCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Log Expense", maxLines = 1)
                    }
                }
            }

            item {
                AnimatedVisibility(visible = uiState.lowStockProducts.isNotEmpty()) {
                    val outCount = uiState.lowStockProducts.count { it.isOutOfStock }
                    val lowOnlyCount = uiState.lowStockProducts.size - outCount
                    val hasOut = outCount > 0
                    val bannerTitle = when {
                        outCount > 0 && lowOnlyCount > 0 -> "$outCount out of stock · $lowOnlyCount low"
                        outCount > 0 -> "$outCount ${if (outCount == 1) "item" else "items"} out of stock"
                        else -> "$lowOnlyCount ${if (lowOnlyCount == 1) "item" else "items"} low on stock"
                    }
                    val bannerContainer = if (hasOut) semantics.expenseContainer else semantics.warningContainer
                    val bannerContent = if (hasOut) semantics.onExpenseContainer else semantics.onWarningContainer
                    val bannerAccent = if (hasOut) semantics.expenseNegative else semantics.warningAmber
                    val previewNames = uiState.lowStockProducts.take(2).joinToString(", ") {
                        "${it.name} (${it.stockQuantity})"
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = bannerContainer,
                        border = BorderStroke(1.dp, bannerAccent.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenStockClick)
                            .testTag("low_stock_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(bannerAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.WarningAmber,
                                    contentDescription = bannerTitle,
                                    tint = bannerAccent
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bannerTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = bannerContent
                                )
                                Text(
                                    text = previewNames,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = bannerContent.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Go to stock",
                                tint = bannerContent
                            )
                        }
                    }
                }
            }

            if (isBrandNew) {
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_empty_hustle),
                                contentDescription = "MiniSideHustle shop illustration",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(176.dp)
                                    .clip(RoundedCornerShape(18.dp))
                            )
                            Text(
                                text = "Ready to start selling?",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = "Add your first product to track stock, daily sales, and profit offline.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onAddProductClick,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("empty_add_product_button")
                            ) {
                                Icon(Icons.Outlined.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Add Product")
                            }
                        }
                    }
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenTrendsClick)
                            .testTag("weekly_pulse_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.TrendingUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("7-Day Sales Pulse", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${formatCurrency(uiState.thisWeekSalesTotal, currency)} earned this week",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            uiState.weeklyGrowthPercent?.let { pct ->
                                val positive = pct >= 0
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (positive) semantics.profitContainer else semantics.expenseContainer
                                ) {
                                    Text(
                                        text = String.format(Locale.US, "%+.0f%%", pct),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (positive) semantics.onProfitContainer else semantics.onExpenseContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "View analytics",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Activity", style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = onOpenLedgerClick) {
                            Text("View All")
                        }
                    }
                }

                if (recentItems.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    "No activity yet",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(recentItems, key = {
                        when (it) {
                            is RecentActivityItem.SaleItem -> "s_${it.sale.id}"
                            is RecentActivityItem.ExpenseItem -> "e_${it.expense.id}"
                        }
                    }) { item ->
                        RecentActivityRow(
                            item = item,
                            currency = currency,
                            onClick = onOpenLedgerClick
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun RecentActivityRow(
    item: RecentActivityItem,
    currency: String,
    onClick: () -> Unit
) {
    val semantics = LocalHustleSemantics.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        when (item) {
            is RecentActivityItem.SaleItem -> {
                val sale = item.sale
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(semantics.profitContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Storefront,
                            contentDescription = "Sale",
                            tint = semantics.onProfitContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${sale.productName} ×${sale.quantity}",
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatTimestamp(sale.timestamp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "+${formatCurrency(sale.totalAmount, currency)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = semantics.profitPositive,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            is RecentActivityItem.ExpenseItem -> {
                val exp = item.expense
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(semantics.expenseContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ReceiptLong,
                            contentDescription = "Expense",
                            tint = semantics.onExpenseContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = exp.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${exp.category} · ${formatTimestamp(exp.timestamp)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "-${formatCurrency(exp.amount, currency)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = semantics.expenseNegative,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
