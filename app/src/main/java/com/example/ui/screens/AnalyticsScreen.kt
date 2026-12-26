package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.formatCompactCurrency
import com.example.ui.components.formatCurrency
import com.example.ui.state.AnalyticsPeriod
import com.example.ui.state.HustleUiState
import com.example.ui.theme.LocalHustleSemantics
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class TrendRangeMode(val label: String) {
    DAILY_7("7-Day Daily"),
    WEEKLY_4("4-Week Trend")
}

private enum class ChartMetricMode(val label: String) {
    SALES_VS_EXPENSES("Sales vs. Expenses"),
    NET_PROFIT("Net Profit")
}

private data class ChartBarBucket(
    val shortLabel: String,
    val detailLabel: String,
    val sales: Double,
    val expenses: Double,
    val netProfit: Double
)

@Composable
fun AnalyticsScreen(
    uiState: HustleUiState,
    onSelectPeriod: (AnalyticsPeriod) -> Unit,
    onExportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantics = LocalHustleSemantics.current
    val currency = uiState.settings.currencySymbol
    var rangeMode by remember { mutableStateOf(TrendRangeMode.DAILY_7) }
    var chartMetricMode by remember { mutableStateOf(ChartMetricMode.SALES_VS_EXPENSES) }

    val buckets = remember(rangeMode, uiState.weeklyDailyPoints, uiState.fourWeekPoints) {
        when (rangeMode) {
            TrendRangeMode.DAILY_7 -> uiState.weeklyDailyPoints.map {
                ChartBarBucket(it.dayShortLabel, it.fullDateLabel, it.sales, it.expenses, it.netProfit)
            }
            TrendRangeMode.WEEKLY_4 -> uiState.fourWeekPoints.map {
                ChartBarBucket(it.weekLabel, it.rangeLabel, it.sales, it.expenses, it.netProfit)
            }
        }
    }

    var selectedIndex by remember(rangeMode, buckets.size) {
        mutableIntStateOf((buckets.size - 1).coerceAtLeast(0))
    }

    val selectedBucket = buckets.getOrNull(selectedIndex)
    val maxSalesExpenseVal = remember(buckets) {
        buckets.maxOfOrNull { maxOf(it.sales, it.expenses) }?.coerceAtLeast(10.0) ?: 100.0
    }
    val maxAbsProfitVal = remember(buckets) {
        buckets.maxOfOrNull { abs(it.netProfit) }?.coerceAtLeast(10.0) ?: 100.0
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Trends", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Profit, expenses & top sellers",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onExportClick,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("analytics_export_button")
                    ) {
                        Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export")
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalyticsPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = uiState.selectedAnalyticsPeriod == period,
                            onClick = { onSelectPeriod(period) },
                            label = { Text(period.label) },
                            modifier = Modifier.testTag("analytics_period_${period.name.lowercase()}")
                        )
                    }
                }
            }

            item {
                val profitPositive = uiState.analyticsNetProfit >= 0.0
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Net Profit (${uiState.selectedAnalyticsPeriod.label})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = formatCurrency(uiState.analyticsNetProfit, currency),
                                    style = MaterialTheme.typography.displayMedium,
                                    color = if (profitPositive) semantics.profitPositive else semantics.expenseNegative
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                uiState.analyticsProfitMarginPct?.let { margin ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (margin >= 0) semantics.profitContainer else semantics.expenseContainer
                                    ) {
                                        Text(
                                            text = String.format(Locale.US, "%.0f%% margin", margin),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (margin >= 0) semantics.onProfitContainer else semantics.onExpenseContainer,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                val comparisonPct = uiState.analyticsComparisonPct
                                val comparisonLabel = uiState.analyticsComparisonLabel
                                if (comparisonPct != null && comparisonLabel != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = String.format(Locale.US, "%+.0f%% %s", comparisonPct, comparisonLabel),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Total Sales (${uiState.analyticsUnitsSold} sold)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    formatCurrency(uiState.analyticsSalesTotal, currency),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = semantics.profitPositive,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Logged Expenses",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    formatCurrency(uiState.analyticsExpensesTotal, currency),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = semantics.expenseNegative,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ChartMetricMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = chartMetricMode == mode,
                                    onClick = { chartMetricMode = mode },
                                    label = { Text(mode.label) }
                                )
                            }
                            TrendRangeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = rangeMode == mode,
                                    onClick = { rangeMode = mode },
                                    label = { Text(mode.label) }
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (chartMetricMode == ChartMetricMode.SALES_VS_EXPENSES) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(semantics.chartBarSales)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Sales", style = MaterialTheme.typography.labelSmall)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(semantics.chartBarExpenses)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Expenses", style = MaterialTheme.typography.labelSmall)
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(semantics.profitPositive)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Profit", style = MaterialTheme.typography.labelSmall)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(semantics.expenseNegative)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Loss", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        selectedBucket?.let { bucket ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        bucket.detailLabel,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    val netColor = if (bucket.netProfit >= 0) semantics.profitPositive else semantics.expenseNegative
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            "Sales ${formatCompactCurrency(bucket.sales, currency)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = semantics.profitPositive
                                        )
                                        Text(
                                            "Exp ${formatCompactCurrency(bucket.expenses, currency)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = semantics.expenseNegative
                                        )
                                        Text(
                                            "Net ${formatCompactCurrency(bucket.netProfit, currency)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = netColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        val gridColor = MaterialTheme.colorScheme.outlineVariant
                        val highlightBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                        val salesColor = semantics.chartBarSales
                        val expenseColor = semantics.chartBarExpenses
                        val profitPosColor = semantics.profitPositive
                        val profitNegColor = semantics.expenseNegative

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val count = buckets.size.coerceAtLeast(1)
                                val slotWidth = size.width / count
                                val topPad = 12.dp.toPx()
                                val bottomPad = 8.dp.toPx()
                                val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                                if (chartMetricMode == ChartMetricMode.SALES_VS_EXPENSES) {
                                    listOf(0f, 0.5f, 1f).forEach { frac ->
                                        val y = topPad + chartHeight * frac
                                        drawLine(
                                            color = gridColor,
                                            start = Offset(0f, y),
                                            end = Offset(size.width, y),
                                            strokeWidth = 1.dp.toPx(),
                                            pathEffect = if (frac < 1f) dashEffect else null
                                        )
                                    }

                                    buckets.forEachIndexed { idx, b ->
                                        val slotLeft = idx * slotWidth
                                        if (idx == selectedIndex) {
                                            drawRoundRect(
                                                color = highlightBg,
                                                topLeft = Offset(slotLeft + 4.dp.toPx(), 0f),
                                                size = Size(slotWidth - 8.dp.toPx(), size.height),
                                                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                                            )
                                        }

                                        val barWidth = (slotWidth * 0.24f).coerceIn(8.dp.toPx(), 20.dp.toPx())
                                        val gap = 4.dp.toPx()
                                        val groupWidth = barWidth * 2 + gap
                                        val groupLeft = slotLeft + (slotWidth - groupWidth) / 2f
                                        val baselineY = topPad + chartHeight

                                        val salesRatio = (b.sales / maxSalesExpenseVal).toFloat().coerceIn(0f, 1f)
                                        val salesH = (chartHeight * salesRatio).coerceAtLeast(if (b.sales > 0) 4.dp.toPx() else 2.dp.toPx())
                                        drawRoundRect(
                                            color = if (b.sales > 0) salesColor else gridColor.copy(alpha = 0.45f),
                                            topLeft = Offset(groupLeft, baselineY - salesH),
                                            size = Size(barWidth, salesH),
                                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                        )

                                        val expRatio = (b.expenses / maxSalesExpenseVal).toFloat().coerceIn(0f, 1f)
                                        val expH = (chartHeight * expRatio).coerceAtLeast(if (b.expenses > 0) 4.dp.toPx() else 2.dp.toPx())
                                        drawRoundRect(
                                            color = if (b.expenses > 0) expenseColor else gridColor.copy(alpha = 0.45f),
                                            topLeft = Offset(groupLeft + barWidth + gap, baselineY - expH),
                                            size = Size(barWidth, expH),
                                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                        )
                                    }
                                } else {
                                    val midY = topPad + chartHeight / 2f
                                    val halfH = chartHeight / 2f
                                    drawLine(
                                        color = gridColor,
                                        start = Offset(0f, topPad),
                                        end = Offset(size.width, topPad),
                                        strokeWidth = 1.dp.toPx(),
                                        pathEffect = dashEffect
                                    )
                                    drawLine(
                                        color = gridColor,
                                        start = Offset(0f, midY),
                                        end = Offset(size.width, midY),
                                        strokeWidth = 1.5.dp.toPx()
                                    )
                                    drawLine(
                                        color = gridColor,
                                        start = Offset(0f, topPad + chartHeight),
                                        end = Offset(size.width, topPad + chartHeight),
                                        strokeWidth = 1.dp.toPx(),
                                        pathEffect = dashEffect
                                    )

                                    buckets.forEachIndexed { idx, b ->
                                        val slotLeft = idx * slotWidth
                                        if (idx == selectedIndex) {
                                            drawRoundRect(
                                                color = highlightBg,
                                                topLeft = Offset(slotLeft + 4.dp.toPx(), 0f),
                                                size = Size(slotWidth - 8.dp.toPx(), size.height),
                                                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                                            )
                                        }

                                        val barWidth = (slotWidth * 0.38f).coerceIn(10.dp.toPx(), 28.dp.toPx())
                                        val barLeft = slotLeft + (slotWidth - barWidth) / 2f
                                        val ratio = (abs(b.netProfit) / maxAbsProfitVal).toFloat().coerceIn(0f, 1f)
                                        val barH = (halfH * ratio).coerceAtLeast(if (b.netProfit != 0.0) 4.dp.toPx() else 2.dp.toPx())

                                        if (b.netProfit >= 0) {
                                            drawRoundRect(
                                                color = if (b.netProfit > 0) profitPosColor else gridColor.copy(alpha = 0.45f),
                                                topLeft = Offset(barLeft, midY - barH),
                                                size = Size(barWidth, barH),
                                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                            )
                                        } else {
                                            drawRoundRect(
                                                color = profitNegColor,
                                                topLeft = Offset(barLeft, midY),
                                                size = Size(barWidth, barH),
                                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                            )
                                        }
                                    }
                                }
                            }

                            Row(modifier = Modifier.fillMaxSize()) {
                                buckets.forEachIndexed { idx, _ ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clickable { selectedIndex = idx }
                                    )
                                }
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            buckets.forEachIndexed { idx, bucket ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { selectedIndex = idx },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = bucket.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (idx == selectedIndex) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Medium,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(semantics.warningContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.EmojiEvents,
                                    contentDescription = null,
                                    tint = semantics.warningAmber,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                "Best Sellers (${uiState.selectedAnalyticsPeriod.label})",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }

                        if (uiState.topProducts.isEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.ShowChart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "No sales in this period",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            uiState.topProducts.forEachIndexed { index, item ->
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (index == 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                                            ) {
                                                Text(
                                                    "#${index + 1}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (index == 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = item.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val marginSub = item.estimatedMarginPct?.let { pct ->
                                                    String.format(Locale.US, " · %.0f%% est. margin", pct)
                                                } ?: ""
                                                Text(
                                                    text = "${item.unitsSold} sold$marginSub",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = formatCurrency(item.revenue, currency),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = semantics.profitPositive,
                                                fontWeight = FontWeight.Bold
                                            )
                                            item.estimatedGrossProfit?.let { estGp ->
                                                Text(
                                                    text = "~${formatCompactCurrency(estGp, currency)} gross",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { item.unitShare },
                                        color = if (index == 0) MaterialTheme.colorScheme.primary else semantics.profitPositive,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(semantics.expenseContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.LocalOffer,
                                    contentDescription = null,
                                    tint = semantics.expenseNegative,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                "Logged Expenses (${uiState.selectedAnalyticsPeriod.label})",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }

                        if (uiState.expenseCategories.isEmpty()) {
                            Text(
                                "No expenses in this period",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            uiState.expenseCategories.forEach { cat ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val roundedPct = (cat.ratio * 100f).roundToInt()
                                        val pctLabel = if (cat.amount > 0.0 && roundedPct == 0) "<1%" else "$roundedPct%"
                                        Text(
                                            text = "${cat.category} ($pctLabel)",
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = formatCurrency(cat.amount, currency),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = semantics.expenseNegative,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { cat.ratio },
                                        color = semantics.expenseNegative,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
