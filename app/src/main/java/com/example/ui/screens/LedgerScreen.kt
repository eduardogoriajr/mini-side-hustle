package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ExpenseEntity
import com.example.data.local.SaleEntity
import com.example.ui.components.formatCurrency
import com.example.ui.components.formatDayGroupLabel
import com.example.ui.components.formatTimeOnly
import com.example.ui.state.HustleUiState
import com.example.ui.theme.LocalHustleSemantics
import java.util.Calendar
import java.util.Locale

private enum class LedgerFilter(val label: String) {
    ALL("All"),
    SALES("Sales"),
    EXPENSES("Expenses")
}

private data class LedgerDayGroup(
    val dayKey: Long,
    val label: String,
    val netTotal: Double,
    val items: List<RecentActivityItem>
)

private fun dayBucketKey(timestamp: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = timestamp
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
}

@Composable
fun LedgerScreen(
    uiState: HustleUiState,
    onRecordSaleClick: () -> Unit,
    onLogExpenseClick: () -> Unit,
    onDeleteSale: (SaleEntity, restoreStock: Boolean) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(LedgerFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var expandedKey by remember { mutableStateOf<String?>(null) }
    var salePendingDelete by remember { mutableStateOf<SaleEntity?>(null) }
    var expensePendingDelete by remember { mutableStateOf<ExpenseEntity?>(null) }

    val semantics = LocalHustleSemantics.current
    val currency = uiState.settings.currencySymbol

    val combinedItems = remember(uiState.sales, uiState.expenses, filter, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        val salesList = if (filter == LedgerFilter.EXPENSES) emptyList() else {
            uiState.sales.filter {
                q.isEmpty() || it.productName.lowercase(Locale.US).contains(q) || it.note.lowercase(Locale.US).contains(q)
            }.map { RecentActivityItem.SaleItem(it) }
        }
        val expensesList = if (filter == LedgerFilter.SALES) emptyList() else {
            uiState.expenses.filter {
                q.isEmpty() || it.title.lowercase(Locale.US).contains(q) ||
                    it.category.lowercase(Locale.US).contains(q) ||
                    it.note.lowercase(Locale.US).contains(q)
            }.map { RecentActivityItem.ExpenseItem(it) }
        }
        (salesList + expensesList).sortedByDescending { it.timestamp }
    }

    val filteredSalesSum = remember(combinedItems) {
        combinedItems.filterIsInstance<RecentActivityItem.SaleItem>().sumOf { it.sale.totalAmount }
    }
    val filteredExpensesSum = remember(combinedItems) {
        combinedItems.filterIsInstance<RecentActivityItem.ExpenseItem>().sumOf { it.expense.amount }
    }

    val dayGroups = remember(combinedItems) {
        val now = System.currentTimeMillis()
        combinedItems
            .groupBy { dayBucketKey(it.timestamp) }
            .entries
            .sortedByDescending { it.key }
            .map { (dayKey, groupItems) ->
                val dayNet = groupItems.sumOf {
                    when (it) {
                        is RecentActivityItem.SaleItem -> it.sale.totalAmount
                        is RecentActivityItem.ExpenseItem -> -it.expense.amount
                    }
                }
                LedgerDayGroup(
                    dayKey = dayKey,
                    label = formatDayGroupLabel(dayKey, now),
                    netTotal = dayNet,
                    items = groupItems
                )
            }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search ledger…") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "Search ledger") },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ledger_search_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LedgerFilter.entries.forEach { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f.label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onRecordSaleClick,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("ledger_add_sale_button")
                ) {
                    Icon(Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Record Sale", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onLogExpenseClick,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, semantics.expenseNegative.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = semantics.expenseNegative),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("ledger_add_expense_button")
                ) {
                    Icon(Icons.Default.RemoveCircle, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Log Expense", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }

            if (combinedItems.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${combinedItems.size} ${if (combinedItems.size == 1) "entry" else "entries"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (filter != LedgerFilter.EXPENSES) {
                                Text(
                                    text = "+${formatCurrency(filteredSalesSum, currency)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = semantics.profitPositive,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (filter != LedgerFilter.SALES) {
                                Text(
                                    text = "-${formatCurrency(filteredExpensesSum, currency)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = semantics.expenseNegative,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (combinedItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = if (uiState.sales.isEmpty() && uiState.expenses.isEmpty()) {
                                "No transactions yet"
                            } else {
                                "No matching transactions"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    dayGroups.forEach { group ->
                        item(key = "header_${group.dayKey}") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, bottom = 2.dp, start = 2.dp, end = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = group.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Net ${formatCurrency(group.netTotal, currency)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (group.netTotal >= 0.0) semantics.profitPositive else semantics.expenseNegative,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        items(group.items, key = {
                            when (it) {
                                is RecentActivityItem.SaleItem -> "sale_${it.sale.id}"
                                is RecentActivityItem.ExpenseItem -> "exp_${it.expense.id}"
                            }
                        }) { item ->
                            when (item) {
                                is RecentActivityItem.SaleItem -> {
                                    val sale = item.sale
                                    val rowKey = "sale_${sale.id}"
                                    val isExpanded = expandedKey == rowKey
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                expandedKey = if (isExpanded) null else rowKey
                                            }
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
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
                                                        "${sale.productName} ×${sale.quantity}",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    val subtitle = buildString {
                                                        append(formatTimeOnly(sale.timestamp))
                                                        if (sale.unitCost > 0.0 && sale.totalAmount > 0.0) {
                                                            val marginPct = ((sale.totalAmount - sale.unitCost * sale.quantity) / sale.totalAmount) * 100.0
                                                            append(String.format(Locale.US, " · %.0f%% margin", marginPct))
                                                        }
                                                        if (sale.note.isNotBlank()) {
                                                            append(" · ")
                                                            append(sale.note)
                                                        }
                                                    }
                                                    Text(
                                                        subtitle,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    "+${formatCurrency(sale.totalAmount, currency)}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = semantics.profitPositive,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                IconButton(
                                                    onClick = { salePendingDelete = sale },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.DeleteOutline,
                                                        contentDescription = "Delete sale",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            AnimatedVisibility(visible = isExpanded) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(
                                                        text = "${sale.quantity} × ${formatCurrency(sale.unitPrice, currency)} = ${formatCurrency(sale.totalAmount, currency)}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if (sale.unitCost > 0.0) {
                                                        val estGross = sale.totalAmount - (sale.unitCost * sale.quantity)
                                                        Text(
                                                            text = "Unit cost guide ${formatCurrency(sale.unitCost, currency)} · Est. gross ${formatCurrency(estGross, currency)}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    if (sale.note.isNotBlank()) {
                                                        Text(
                                                            text = "Note: ${sale.note}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                is RecentActivityItem.ExpenseItem -> {
                                    val exp = item.expense
                                    val rowKey = "exp_${exp.id}"
                                    val isExpanded = expandedKey == rowKey
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                expandedKey = if (isExpanded) null else rowKey
                                            }
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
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
                                                        exp.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    val subtitle = buildString {
                                                        append(exp.category)
                                                        append(" · ")
                                                        append(formatTimeOnly(exp.timestamp))
                                                        if (exp.note.isNotBlank()) append(" · ${exp.note}")
                                                    }
                                                    Text(
                                                        subtitle,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    "-${formatCurrency(exp.amount, currency)}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = semantics.expenseNegative,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                IconButton(
                                                    onClick = { expensePendingDelete = exp },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.DeleteOutline,
                                                        contentDescription = "Delete expense",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            AnimatedVisibility(visible = isExpanded && exp.note.isNotBlank()) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(
                                                        text = "Note: ${exp.note}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    salePendingDelete?.let { sale ->
        val linkedProduct = sale.productId?.let { id -> uiState.products.find { it.id == id } }
        AlertDialog(
            onDismissRequest = { salePendingDelete = null },
            title = { Text("Remove Sale?") },
            text = {
                Text(
                    when {
                        linkedProduct != null ->
                            "Delete \"${sale.productName} ×${sale.quantity}\"? You can also restore ${sale.quantity} ${linkedProduct.unitLabel} back to ${linkedProduct.name}."
                        sale.productId != null ->
                            "Delete \"${sale.productName} ×${sale.quantity}\"? This product is no longer in inventory, so stock won't change."
                        else ->
                            "Delete \"${sale.productName} ×${sale.quantity}\" from your ledger?"
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    onDeleteSale(sale, linkedProduct != null)
                    salePendingDelete = null
                }) {
                    Text(if (linkedProduct != null) "Delete & Restore Stock" else "Delete")
                }
            },
            dismissButton = {
                Row {
                    if (linkedProduct != null) {
                        TextButton(onClick = {
                            onDeleteSale(sale, false)
                            salePendingDelete = null
                        }) {
                            Text("Delete Only")
                        }
                    }
                    TextButton(onClick = { salePendingDelete = null }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }

    expensePendingDelete?.let { exp ->
        AlertDialog(
            onDismissRequest = { expensePendingDelete = null },
            title = { Text("Delete Expense?") },
            text = { Text("Remove \"${exp.title}\" (${formatCurrency(exp.amount, currency)}) from your ledger?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteExpense(exp)
                        expensePendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semantics.expenseNegative)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { expensePendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
