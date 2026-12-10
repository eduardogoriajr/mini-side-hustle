package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BatchIngredientLine
import com.example.data.local.ProductEntity
import com.example.data.local.decodeBatchIngredients
import com.example.data.local.encodeBatchIngredients
import com.example.export.ReportPeriod
import com.example.ui.theme.LocalHustleSemantics
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickSaleSheet(
    products: List<ProductEntity>,
    currencySymbol: String,
    preselectedProduct: ProductEntity? = null,
    onDismiss: () -> Unit,
    onConfirmSale: (product: ProductEntity?, customName: String, quantity: Int, unitPrice: Double, note: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var useCustomItem by remember { mutableStateOf(products.isEmpty() && preselectedProduct == null) }
    var selectedProduct by remember { mutableStateOf(preselectedProduct ?: products.firstOrNull()) }
    var customName by remember { mutableStateOf("") }
    var quantity by remember { mutableIntStateOf(1) }
    var unitPriceText by remember(selectedProduct, useCustomItem) {
        mutableStateOf(
            if (!useCustomItem && selectedProduct != null) {
                selectedProduct!!.sellingPrice.toString()
            } else {
                ""
            }
        )
    }
    var note by remember { mutableStateOf("") }
    var cashReceivedText by remember { mutableStateOf("") }

    val parsedPrice = unitPriceText.toDoubleOrNull() ?: 0.0
    val total = parsedPrice * quantity
    val parsedCash = cashReceivedText.toDoubleOrNull()
    val isValid = (useCustomItem && customName.isNotBlank() && parsedPrice > 0) ||
        (!useCustomItem && selectedProduct != null && parsedPrice >= 0)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Record Sale", style = MaterialTheme.typography.headlineSmall)

            if (products.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = !useCustomItem,
                        onClick = { useCustomItem = false },
                        label = { Text("From Inventory") },
                        modifier = Modifier.testTag("sale_mode_inventory")
                    )
                    FilterChip(
                        selected = useCustomItem,
                        onClick = { useCustomItem = true },
                        label = { Text("Custom Item") },
                        modifier = Modifier.testTag("sale_mode_custom")
                    )
                }
            }

            if (!useCustomItem && products.isNotEmpty()) {
                Text("Select Product", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    products.forEach { product ->
                        val isSelected = selectedProduct?.id == product.id
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .clickable {
                                    selectedProduct = product
                                    unitPriceText = product.sellingPrice.toString()
                                }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(
                                    text = product.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatCurrency(product.sellingPrice, currencySymbol)} • ${product.stockQuantity} ${product.unitLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Item Name (e.g., Graham Balls Box)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sale_custom_name_input")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = unitPriceText,
                    onValueChange = { unitPriceText = it },
                    label = { Text("Price ($currencySymbol)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sale_price_input")
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        IconButton(
                            onClick = { if (quantity > 1) quantity-- },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sale_qty_minus")
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease quantity")
                        }
                        Text(
                            text = quantity.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        IconButton(
                            onClick = { quantity++ },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sale_qty_plus")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase quantity")
                        }
                    }
                }
            }

            if (!useCustomItem && selectedProduct != null && quantity > selectedProduct!!.stockQuantity) {
                Text(
                    text = "Note: Selling $quantity exceeds current stock (${selectedProduct!!.stockQuantity}). Stock will drop to 0.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalHustleSemantics.current.warningAmber
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note or Buyer (Optional)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = cashReceivedText,
                    onValueChange = { cashReceivedText = it },
                    label = { Text("Cash Received (Optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sale_cash_received_input")
                )
                if (total > 0.0) {
                    OutlinedButton(
                        onClick = {
                            cashReceivedText = String.format(Locale.US, "%.2f", total)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("sale_exact_cash_button")
                    ) {
                        Text("Exact")
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LocalHustleSemantics.current.profitContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                val unitCost = if (!useCustomItem && selectedProduct != null) selectedProduct!!.costPrice else 0.0
                val marginPct = if (total > 0.0 && unitCost > 0.0) ((total - unitCost * quantity) / total) * 100.0 else null
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Sale Total",
                                style = MaterialTheme.typography.titleMedium,
                                color = LocalHustleSemantics.current.onProfitContainer
                            )
                            if (marginPct != null) {
                                Text(
                                    String.format(
                                        Locale.US,
                                        "Unit cost guide %s • %.0f%% est. margin",
                                        formatCurrency(unitCost, currencySymbol),
                                        marginPct
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LocalHustleSemantics.current.onProfitContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                        Text(
                            formatCurrency(total, currencySymbol),
                            style = MaterialTheme.typography.headlineSmall,
                            color = LocalHustleSemantics.current.onProfitContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (parsedCash != null && total > 0.0) {
                        val diff = parsedCash - total
                        HorizontalDivider(
                            color = LocalHustleSemantics.current.onProfitContainer.copy(alpha = 0.2f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (diff >= 0.0) "Change to Give" else "Short by",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (diff >= 0.0) {
                                    LocalHustleSemantics.current.onProfitContainer
                                } else {
                                    LocalHustleSemantics.current.expenseNegative
                                }
                            )
                            Text(
                                text = formatCurrency(kotlin.math.abs(diff), currencySymbol),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (diff >= 0.0) {
                                    LocalHustleSemantics.current.onProfitContainer
                                } else {
                                    LocalHustleSemantics.current.expenseNegative
                                }
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    onConfirmSale(
                        if (useCustomItem) null else selectedProduct,
                        customName,
                        quantity,
                        parsedPrice,
                        note
                    )
                },
                enabled = isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_sale_button")
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save Sale")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickExpenseSheet(
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirmExpense: (title: String, category: String, amount: Double, note: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(EXPENSE_CATEGORIES.first()) }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val isValid = title.isNotBlank() && parsedAmount > 0.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Log Expense", style = MaterialTheme.typography.headlineSmall)

            val expensePresets = remember {
                listOf(
                    "Ingredients" to "Ingredients",
                    "Packaging" to "Packaging",
                    "Delivery Fee" to "Delivery",
                    "Ice / Gas" to "Utilities",
                    "Booth Fee" to "Booth / Rent"
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                expensePresets.forEach { (presetLabel, presetCategory) ->
                    SuggestionChip(
                        onClick = {
                            category = presetCategory
                            if (title.isBlank() || expensePresets.any { it.first == title }) {
                                title = presetLabel
                            }
                        },
                        label = { Text(presetLabel) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("What did you spend on? (e.g., Graham & Milk)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_title_input")
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount ($currencySymbol)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_amount_input")
            )

            Text("Category", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EXPENSE_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Notes (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onConfirmExpense(title, category, parsedAmount, note) },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LocalHustleSemantics.current.expenseNegative
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_expense_button")
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save Expense")
            }
        }
    }
}

private data class EditableIngredientRow(
    val name: String = "",
    val costText: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductEditorSheet(
    currencySymbol: String,
    existingProduct: ProductEntity? = null,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        name: String,
        category: String,
        unitLabel: String,
        sellingPrice: Double,
        costPrice: Double,
        stockQuantity: Int,
        lowStockThreshold: Int,
        batchYield: Int,
        batchIngredientsData: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantics = LocalHustleSemantics.current
    var name by remember { mutableStateOf(existingProduct?.name ?: "") }
    var category by remember { mutableStateOf(existingProduct?.category ?: PRODUCT_CATEGORIES.first()) }
    var unitLabel by remember { mutableStateOf(existingProduct?.unitLabel ?: "pcs") }
    var sellingPriceText by remember { mutableStateOf(existingProduct?.sellingPrice?.toString() ?: "") }
    var costPriceText by remember { mutableStateOf(existingProduct?.costPrice?.takeIf { it > 0 }?.toString() ?: "") }
    var stockText by remember { mutableStateOf(existingProduct?.stockQuantity?.toString() ?: "10") }
    var thresholdText by remember { mutableStateOf(existingProduct?.lowStockThreshold?.toString() ?: "5") }

    val decodedSaved = remember(existingProduct?.id) {
        decodeBatchIngredients(existingProduct?.batchIngredientsData.orEmpty())
    }
    var showBatchCalc by remember { mutableStateOf(decodedSaved.isNotEmpty()) }
    var batchYieldText by remember {
        mutableStateOf(
            (existingProduct?.batchYield?.takeIf { it > 1 } ?: 12).toString()
        )
    }
    val ingredientRows = remember(existingProduct?.id) {
        mutableStateListOf<EditableIngredientRow>().apply {
            if (decodedSaved.isNotEmpty()) {
                decodedSaved.forEach { line ->
                    add(EditableIngredientRow(line.name, if (line.cost > 0) line.cost.toString() else ""))
                }
            } else {
                add(EditableIngredientRow("", ""))
            }
        }
    }

    val batchYield = (batchYieldText.toIntOrNull() ?: 1).coerceAtLeast(1)
    val batchTotalCost = ingredientRows.sumOf { it.costText.toDoubleOrNull() ?: 0.0 }
    val calculatedUnitCost = if (batchTotalCost > 0.0) batchTotalCost / batchYield else 0.0

    val sellingPrice = sellingPriceText.toDoubleOrNull()
    val isValid = name.isNotBlank() && sellingPrice != null && sellingPrice >= 0.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingProduct == null) "Add Product" else "Edit Product",
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Product Name (e.g., Choco Chip Cookies)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_name_input")
            )

            Text("Category", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PRODUCT_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = sellingPriceText,
                    onValueChange = { sellingPriceText = it },
                    label = { Text("Selling Price ($currencySymbol)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_price_input")
                )
                OutlinedTextField(
                    value = costPriceText,
                    onValueChange = { costPriceText = it },
                    label = { Text("Unit Cost Guide ($currencySymbol)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_unit_cost_input")
                )
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showBatchCalc = !showBatchCalc }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("toggle_batch_calculator"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Outlined.Calculate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    "Cost-per-Unit Pricing Guide",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    "Figure out what 1 item costs to make • Pricing only",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showBatchCalc) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (showBatchCalc) "Collapse calculator" else "Expand calculator"
                        )
                    }

                    AnimatedVisibility(visible = showBatchCalc) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .padding(bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        "Guide only — log your actual ingredient & supply receipts in Log Expense so nothing gets counted twice.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = batchYieldText,
                                onValueChange = { batchYieldText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Batch Yield (how many $unitLabel this batch makes)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("batch_yield_input")
                            )

                            Text("Batch Ingredients & Supplies", style = MaterialTheme.typography.labelLarge)

                            ingredientRows.forEachIndexed { idx, row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = row.name,
                                        onValueChange = { updated ->
                                            ingredientRows[idx] = row.copy(name = updated)
                                        },
                                        label = { Text("Ingredient") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                        modifier = Modifier.weight(1.4f)
                                    )
                                    OutlinedTextField(
                                        value = row.costText,
                                        onValueChange = { updated ->
                                            ingredientRows[idx] = row.copy(costText = updated)
                                        },
                                        label = { Text(currencySymbol) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            if (ingredientRows.size > 1) {
                                                ingredientRows.removeAt(idx)
                                            } else {
                                                ingredientRows[0] = EditableIngredientRow()
                                            }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Remove ingredient",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            TextButton(
                                onClick = { ingredientRows.add(EditableIngredientRow()) },
                                modifier = Modifier.testTag("add_ingredient_row_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Ingredient")
                            }

                            if (batchTotalCost > 0.0) {
                                val price = sellingPrice ?: 0.0
                                val unitProfit = price - calculatedUnitCost
                                val marginPct = if (price > 0.0) (unitProfit / price) * 100.0 else null
                                val suggestedPrice = kotlin.math.ceil(calculatedUnitCost * 2.0)

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (unitProfit >= 0 || price == 0.0) semantics.profitContainer else semantics.expenseContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "Batch Total: ${formatCurrency(batchTotalCost, currencySymbol)}",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                            Text(
                                                "${formatCurrency(calculatedUnitCost, currencySymbol)}/$unitLabel",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (marginPct != null) {
                                            Text(
                                                text = if (unitProfit < 0.0) {
                                                    String.format(
                                                        Locale.US,
                                                        "Below cost to make (%s/%s) — try raising your price",
                                                        formatCurrency(unitProfit, currencySymbol),
                                                        unitLabel
                                                    )
                                                } else {
                                                    String.format(
                                                        Locale.US,
                                                        "Est. Margin: %.0f%% (%s/%s profit)",
                                                        marginPct,
                                                        formatCurrency(unitProfit, currencySymbol),
                                                        unitLabel
                                                    )
                                                },
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        OutlinedButton(
                                            onClick = {
                                                costPriceText = String.format(Locale.US, "%.2f", calculatedUnitCost)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("apply_unit_cost_button")
                                        ) {
                                            Text("Use ${formatCurrency(calculatedUnitCost, currencySymbol)} as Unit Cost Guide")
                                        }
                                        if (suggestedPrice > calculatedUnitCost) {
                                            TextButton(
                                                onClick = {
                                                    sellingPriceText = String.format(Locale.US, "%.0f", suggestedPrice)
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("apply_suggested_price_button")
                                            ) {
                                                Text("Suggest ${formatCurrency(suggestedPrice, currencySymbol)} selling price (~50% margin)")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = stockText,
                    onValueChange = { stockText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Current Stock") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_stock_input")
                )
                OutlinedTextField(
                    value = thresholdText,
                    onValueChange = { thresholdText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Alert Below") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Unit", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PRODUCT_UNITS.forEach { unit ->
                    FilterChip(
                        selected = unitLabel == unit,
                        onClick = { unitLabel = unit },
                        label = { Text(unit) }
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val encodedBatch = encodeBatchIngredients(
                        ingredientRows.map {
                            BatchIngredientLine(
                                name = it.name,
                                cost = it.costText.toDoubleOrNull() ?: 0.0
                            )
                        }
                    )
                    onSave(
                        existingProduct?.id ?: 0L,
                        name,
                        category,
                        unitLabel,
                        sellingPrice ?: 0.0,
                        costPriceText.toDoubleOrNull() ?: 0.0,
                        stockText.toIntOrNull() ?: 0,
                        thresholdText.toIntOrNull() ?: 5,
                        batchYield,
                        encodedBatch
                    )
                },
                enabled = isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_product_button")
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (existingProduct == null) "Add to Inventory" else "Save Changes")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RestockSheet(
    product: ProductEntity,
    onDismiss: () -> Unit,
    onConfirmRestock: (addedQty: Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var addedQtyText by remember { mutableStateOf("10") }
    val qtyInt = addedQtyText.toIntOrNull() ?: 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Restock ${product.name}", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Current stock: ${product.stockQuantity} ${product.unitLabel}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(5, 10, 20, 50).forEach { preset ->
                    FilterChip(
                        selected = qtyInt == preset,
                        onClick = { addedQtyText = preset.toString() },
                        label = { Text("+$preset") }
                    )
                }
            }

            OutlinedTextField(
                value = addedQtyText,
                onValueChange = { input ->
                    addedQtyText = input.filter { it.isDigit() }
                },
                label = { Text("Quantity to Add (${product.unitLabel})") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("restock_qty_input")
            )

            Text(
                "Updates stock count only. Log any new ingredient or supply receipts separately via Log Expense.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = { onConfirmRestock(qtyInt) },
                enabled = qtyInt > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("confirm_restock_button")
            ) {
                Text("Add +$qtyInt ${product.unitLabel}")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportReportSheet(
    onDismiss: () -> Unit,
    onSharePdf: (ReportPeriod) -> Unit,
    onSavePdf: (ReportPeriod) -> Unit,
    onShareCsv: (ReportPeriod) -> Unit,
    onSaveCsv: (ReportPeriod) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedPeriod by remember { mutableStateOf(ReportPeriod.THIS_WEEK) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Export Business Report", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Generate an offline PDF summary or CSV spreadsheet ready for sharing or bookkeeping.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text("Report Period", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                ReportPeriod.entries.forEach { period ->
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { selectedPeriod = period },
                        label = { Text(period.label) }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("PDF Summary Report", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Clean printable summary with sales & expenses",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onSharePdf(selectedPeriod) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_share_pdf")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share PDF")
                        }
                        OutlinedButton(
                            onClick = { onSavePdf(selectedPeriod) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_save_pdf")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save PDF")
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.TableChart,
                            contentDescription = null,
                            tint = LocalHustleSemantics.current.profitPositive
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("CSV Spreadsheet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Open in Excel, Google Sheets, or Numbers",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onShareCsv(selectedPeriod) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LocalHustleSemantics.current.profitPositive
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_share_csv")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share CSV")
                        }
                        OutlinedButton(
                            onClick = { onSaveCsv(selectedPeriod) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_save_csv")
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save CSV")
                        }
                    }
                }
            }
        }
    }
}
