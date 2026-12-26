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
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import com.example.data.local.BatchIngredientLine
import com.example.data.local.ProductEntity
import com.example.data.local.decodeBatchIngredients
import com.example.data.local.encodeBatchIngredients
import com.example.ui.theme.LocalHustleSemantics
import java.util.Locale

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
        batchIngredientsData: String,
        logExpenseAmount: Double?,
        logExpenseCategory: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantics = LocalHustleSemantics.current
    val isNewProduct = existingProduct == null
    var name by remember { mutableStateOf(existingProduct?.name ?: "") }
    var category by remember { mutableStateOf(existingProduct?.category ?: PRODUCT_CATEGORIES.first()) }
    var unitLabel by remember { mutableStateOf(existingProduct?.unitLabel ?: "pcs") }
    var sellingPriceText by remember {
        mutableStateOf(existingProduct?.sellingPrice?.let { formatEditableDecimal(it) } ?: "")
    }
    var costPriceText by remember {
        mutableStateOf(existingProduct?.costPrice?.takeIf { it > 0 }?.let { formatEditableDecimal(it) } ?: "")
    }
    var stockText by remember { mutableStateOf(existingProduct?.stockQuantity?.toString() ?: "10") }
    var thresholdText by remember { mutableStateOf(existingProduct?.lowStockThreshold?.toString() ?: "5") }

    val decodedSaved = remember(existingProduct?.id) {
        decodeBatchIngredients(existingProduct?.batchIngredientsData.orEmpty())
    }
    var showBatchCalc by remember { mutableStateOf(decodedSaved.isNotEmpty()) }
    var batchYieldText by remember {
        mutableStateOf(
            if (decodedSaved.isNotEmpty()) {
                (existingProduct?.batchYield?.coerceAtLeast(1) ?: 12).toString()
            } else {
                (existingProduct?.batchYield?.takeIf { it > 1 } ?: 12).toString()
            }
        )
    }
    val ingredientRows = remember(existingProduct?.id) {
        mutableStateListOf<EditableIngredientRow>().apply {
            if (decodedSaved.isNotEmpty()) {
                decodedSaved.forEach { line ->
                    add(EditableIngredientRow(line.name, if (line.cost > 0) formatEditableDecimal(line.cost) else ""))
                }
            } else {
                add(EditableIngredientRow("", ""))
            }
        }
    }

    val batchYield = (batchYieldText.toIntOrNull() ?: 1).coerceAtLeast(1)
    val batchTotalCost = ingredientRows.sumOf { it.costText.toDoubleOrNull() ?: 0.0 }
    val calculatedUnitCost = if (batchTotalCost > 0.0) batchTotalCost / batchYield else 0.0
    val manualUnitCost = costPriceText.toDoubleOrNull() ?: 0.0
    val effectiveUnitCost = if (manualUnitCost > 0.0) manualUnitCost else calculatedUnitCost
    val stockQty = stockText.toIntOrNull() ?: 0

    val suggestedBatchExpense = when {
        batchTotalCost > 0.0 -> batchTotalCost
        effectiveUnitCost > 0.0 && stockQty > 0 -> effectiveUnitCost * stockQty
        else -> 0.0
    }
    var logBatchExpense by remember { mutableStateOf(false) }
    var expenseAmountText by remember { mutableStateOf("") }
    var expenseAmountEdited by remember { mutableStateOf(false) }
    var expenseCategory by remember { mutableStateOf("Ingredients") }

    LaunchedEffect(suggestedBatchExpense, logBatchExpense) {
        if (logBatchExpense && !expenseAmountEdited && suggestedBatchExpense > 0.0) {
            expenseAmountText = formatEditableDecimal(suggestedBatchExpense)
        }
    }

    val parsedExpenseAmount = expenseAmountText.toDoubleOrNull() ?: 0.0
    val expenseValid = !isNewProduct || !logBatchExpense || parsedExpenseAmount > 0.0

    val sellingPrice = sellingPriceText.toDoubleOrNull()
    val isPriceInvalid = sellingPriceText.isNotEmpty() && (sellingPrice == null || sellingPrice <= 0.0)
    val isValid = name.isNotBlank() && sellingPrice != null && sellingPrice > 0.0 && expenseValid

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
                    onValueChange = { sellingPriceText = sanitizeDecimalInput(it) },
                    label = { Text("Selling Price ($currencySymbol)") },
                    singleLine = true,
                    isError = isPriceInvalid,
                    supportingText = if (isPriceInvalid) {
                        { Text("Price must be above 0.") }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_price_input")
                )
                OutlinedTextField(
                    value = costPriceText,
                    onValueChange = { costPriceText = sanitizeDecimalInput(it) },
                    label = { Text("Unit Cost Guide ($currencySymbol)") },
                    placeholder = if (calculatedUnitCost > 0.0) {
                        { Text(formatEditableDecimal(calculatedUnitCost)) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_unit_cost_input")
                )
            }

            if (sellingPrice != null && sellingPrice > 0.0 && effectiveUnitCost > 0.0 && !showBatchCalc) {
                val unitProfit = sellingPrice - effectiveUnitCost
                val marginPct = (unitProfit / sellingPrice) * 100.0
                val isLoss = unitProfit < 0.0
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isLoss) semantics.expenseContainer else semantics.profitContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isLoss) {
                                "Below unit cost (${formatCurrency(unitProfit, currencySymbol)}/$unitLabel)"
                            } else {
                                "Est. profit: ${formatCurrency(unitProfit, currencySymbol)}/$unitLabel"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isLoss) semantics.onExpenseContainer else semantics.onProfitContainer
                        )
                        Text(
                            text = String.format(Locale.US, "%.0f%% margin", marginPct),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isLoss) semantics.onExpenseContainer else semantics.onProfitContainer
                        )
                    }
                }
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
                                    if (isNewProduct) {
                                        "Find cost per item · Optional expense log below"
                                    } else {
                                        "Figure out what 1 item costs to make"
                                    },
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
                                        if (isNewProduct) {
                                            "Calculates your cost per $unitLabel. Toggle \"Log batch as expense\" below if you bought these ingredients for this batch."
                                        } else {
                                            "Guide only. Editing a product never adds an expense. To restock and log a new batch, use Update Stock."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = batchYieldText,
                                onValueChange = { batchYieldText = it.filter { ch -> ch.isDigit() }.take(6) },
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
                                            ingredientRows[idx] = row.copy(costText = sanitizeDecimalInput(updated))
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
                                                        "Below cost to make (%s/%s). Try raising your price.",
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
                                                costPriceText = formatEditableDecimal(calculatedUnitCost)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("apply_unit_cost_button")
                                        ) {
                                            Text("Use ${formatCurrency(calculatedUnitCost, currencySymbol)} as Unit Cost Guide")
                                        }
                                        if (stockQty != batchYield) {
                                            OutlinedButton(
                                                onClick = { stockText = batchYield.toString() },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("apply_yield_as_stock_button")
                                            ) {
                                                Text("Set Current Stock to $batchYield $unitLabel")
                                            }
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
                    onValueChange = { stockText = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("Current Stock") },
                    placeholder = { Text("0") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_stock_input")
                )
                OutlinedTextField(
                    value = thresholdText,
                    onValueChange = { thresholdText = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("Alert at ≤") },
                    placeholder = { Text("0") },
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

            if (isNewProduct && suggestedBatchExpense > 0.0) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (logBatchExpense) semantics.expenseNegative.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.ReceiptLong,
                                    contentDescription = null,
                                    tint = if (logBatchExpense) semantics.expenseNegative else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text("Log batch as expense", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Suggested ${formatCurrency(suggestedBatchExpense, currencySymbol)} · Optional",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = logBatchExpense,
                                onCheckedChange = { checked ->
                                    logBatchExpense = checked
                                    if (!checked) {
                                        expenseAmountEdited = false
                                    } else if (!expenseAmountEdited) {
                                        expenseAmountText = formatEditableDecimal(suggestedBatchExpense)
                                    }
                                },
                                modifier = Modifier.testTag("product_log_expense_switch")
                            )
                        }

                        AnimatedVisibility(visible = logBatchExpense) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = expenseAmountText,
                                    onValueChange = {
                                        expenseAmountEdited = true
                                        expenseAmountText = sanitizeDecimalInput(it)
                                    },
                                    label = { Text("Expense Amount ($currencySymbol)") },
                                    singleLine = true,
                                    isError = expenseAmountText.isNotEmpty() && parsedExpenseAmount <= 0.0,
                                    supportingText = if (parsedExpenseAmount <= 0.0) {
                                        { Text("Enter an expense amount above 0.") }
                                    } else null,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("product_expense_amount_input")
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("Ingredients", "Packaging", "Other").forEach { cat ->
                                        FilterChip(
                                            selected = expenseCategory == cat,
                                            onClick = { expenseCategory = cat },
                                            label = { Text(cat) }
                                        )
                                    }
                                }
                            }
                        }
                    }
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
                        effectiveUnitCost,
                        stockQty,
                        thresholdText.toIntOrNull() ?: 0,
                        batchYield,
                        encodedBatch,
                        if (isNewProduct && logBatchExpense && parsedExpenseAmount > 0.0) parsedExpenseAmount else null,
                        expenseCategory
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
                Text(
                    when {
                        !isNewProduct -> "Save Changes"
                        logBatchExpense && parsedExpenseAmount > 0.0 -> "Add & Log ${formatCurrency(parsedExpenseAmount, currencySymbol)}"
                        else -> "Add to Inventory"
                    }
                )
            }
        }
    }
}
