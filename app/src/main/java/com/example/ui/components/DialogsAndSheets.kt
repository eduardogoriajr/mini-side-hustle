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
import androidx.compose.ui.text.style.TextAlign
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
    isSubmitting: Boolean = false,
    errorMessage: String? = null,
    onClearError: () -> Unit = {},
    onRestockProduct: (ProductEntity) -> Unit = {},
    onDismiss: () -> Unit,
    onConfirmSale: (product: ProductEntity?, customName: String, quantity: Int, unitPrice: Double, note: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantics = LocalHustleSemantics.current
    val sortedProducts = remember(products) { products.sortedBy { it.isOutOfStock } }
    val inStockProducts = remember(sortedProducts) { sortedProducts.filter { !it.isOutOfStock } }

    var useCustomItem by remember { mutableStateOf(products.isEmpty() && preselectedProduct == null) }
    var selectedProductId by remember {
        mutableStateOf(
            preselectedProduct?.takeIf { !it.isOutOfStock }?.id
                ?: inStockProducts.firstOrNull()?.id
        )
    }
    var tappedOutOfStockId by remember {
        mutableStateOf(
            preselectedProduct?.takeIf { it.isOutOfStock }?.id
                ?: if (inStockProducts.isEmpty()) sortedProducts.firstOrNull()?.id else null
        )
    }

    val selectedProduct = remember(sortedProducts, selectedProductId) {
        selectedProductId?.let { id -> sortedProducts.find { it.id == id && !it.isOutOfStock } }
    }
    val tappedOutOfStock = remember(sortedProducts, tappedOutOfStockId) {
        tappedOutOfStockId?.let { id -> sortedProducts.find { it.id == id && it.isOutOfStock } }
    }

    var customName by remember { mutableStateOf("") }
    var quantityText by remember { mutableStateOf("1") }
    var unitPriceText by remember(selectedProduct?.id, useCustomItem) {
        mutableStateOf(
            if (!useCustomItem && selectedProduct != null) {
                formatEditableDecimal(selectedProduct.sellingPrice)
            } else {
                ""
            }
        )
    }
    var note by remember { mutableStateOf("") }
    var cashReceivedText by remember { mutableStateOf("") }

    LaunchedEffect(inStockProducts, sortedProducts, selectedProductId) {
        if (selectedProductId != null && sortedProducts.none { it.id == selectedProductId }) {
            val replacement = inStockProducts.firstOrNull()
            selectedProductId = replacement?.id
            if (replacement != null) {
                unitPriceText = formatEditableDecimal(replacement.sellingPrice)
            }
        }
    }

    val quantity = quantityText.toIntOrNull() ?: 0
    val unitLabel = if (!useCustomItem && selectedProduct != null) selectedProduct.unitLabel else "items"
    val parsedPriceOrNull = unitPriceText.toDoubleOrNull()
    val parsedPrice = parsedPriceOrNull ?: 0.0
    val total = parsedPrice * quantity
    val parsedCash = cashReceivedText.toDoubleOrNull()
    val availableStock = selectedProduct?.stockQuantity ?: 0
    val exceedsStock = !useCustomItem && selectedProduct != null && quantity > availableStock
    val isPriceInvalid = unitPriceText.isNotEmpty() && (parsedPriceOrNull == null || parsedPriceOrNull <= 0.0)
    val isValid = !isSubmitting &&
        quantity >= 1 &&
        parsedPriceOrNull != null &&
        parsedPriceOrNull > 0.0 && (
            (useCustomItem && customName.isNotBlank()) ||
                (!useCustomItem && selectedProduct != null && selectedProduct.canSell(quantity))
            )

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
                        onClick = {
                            useCustomItem = false
                            onClearError()
                        },
                        label = { Text("From Inventory") },
                        modifier = Modifier.testTag("sale_mode_inventory")
                    )
                    FilterChip(
                        selected = useCustomItem,
                        onClick = {
                            useCustomItem = true
                            onClearError()
                        },
                        label = { Text("Custom Item") },
                        modifier = Modifier.testTag("sale_mode_custom")
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = semantics.expenseContainer,
                    border = BorderStroke(1.dp, semantics.expenseNegative.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = semantics.onExpenseContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            if (!useCustomItem && sortedProducts.isNotEmpty()) {
                Text("Select Product", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sortedProducts.forEach { product ->
                        val isOut = product.isOutOfStock
                        val isSelected = !isOut && selectedProduct?.id == product.id
                        val isTappedOut = isOut && tappedOutOfStock?.id == product.id
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.primaryContainer
                                isOut -> MaterialTheme.colorScheme.surfaceContainerLow
                                else -> MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                width = if (isSelected || isTappedOut) 1.5.dp else 1.dp,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isTappedOut -> semantics.expenseNegative
                                    isOut -> semantics.expenseNegative.copy(alpha = 0.35f)
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .testTag("sale_product_${product.id}")
                                .clickable {
                                    onClearError()
                                    if (isOut) {
                                        tappedOutOfStockId = product.id
                                    } else {
                                        tappedOutOfStockId = null
                                        selectedProductId = product.id
                                        unitPriceText = formatEditableDecimal(product.sellingPrice)
                                        val currentQty = quantityText.toIntOrNull() ?: 1
                                        if (currentQty > product.stockQuantity) {
                                            quantityText = product.stockQuantity.coerceAtLeast(1).toString()
                                        }
                                    }
                                }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = product.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isOut) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isOut) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = semantics.expenseContainer
                                        ) {
                                            Text(
                                                "Out",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = semantics.onExpenseContainer,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${formatCurrency(product.sellingPrice, currencySymbol)} • ${product.stockQuantity} ${product.unitLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isOut) semantics.expenseNegative else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (inStockProducts.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = semantics.expenseContainer.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, semantics.expenseNegative.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "All inventory products are out of stock.",
                                style = MaterialTheme.typography.titleSmall,
                                color = semantics.onExpenseContainer
                            )
                            Text(
                                text = "Restock a product to sell from inventory, or switch to Custom Item for a one-off sale.",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantics.onExpenseContainer.copy(alpha = 0.9f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                tappedOutOfStock?.let { target ->
                                    Button(
                                        onClick = { onRestockProduct(target) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("sale_restock_button")
                                    ) {
                                        Text("Restock ${target.name}")
                                    }
                                }
                                OutlinedButton(
                                    onClick = { useCustomItem = true },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Custom Item")
                                }
                            }
                        }
                    }
                } else if (tappedOutOfStock != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = semantics.expenseContainer.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, semantics.expenseNegative.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${tappedOutOfStock.name} is out of stock",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = semantics.onExpenseContainer
                                )
                                Text(
                                    text = "Restock before recording a sale for this item.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantics.onExpenseContainer.copy(alpha = 0.9f)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            TextButton(
                                onClick = { onRestockProduct(tappedOutOfStock) },
                                modifier = Modifier.testTag("sale_restock_button")
                            ) {
                                Text("Restock", color = semantics.onExpenseContainer, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else if (useCustomItem) {
                OutlinedTextField(
                    value = customName,
                    onValueChange = {
                        customName = it
                        onClearError()
                    },
                    label = { Text("Item Name (e.g., Graham Balls Box)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sale_custom_name_input")
                )
            }

            if (useCustomItem || selectedProduct != null) {
                OutlinedTextField(
                    value = unitPriceText,
                    onValueChange = {
                        unitPriceText = sanitizeDecimalInput(it)
                        onClearError()
                    },
                    label = { Text("Unit Price ($currencySymbol per $unitLabel)") },
                    singleLine = true,
                    isError = isPriceInvalid,
                    supportingText = if (isPriceInvalid) {
                        { Text("Enter a unit price above 0.") }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sale_price_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Quantity ($unitLabel)", style = MaterialTheme.typography.labelLarge)
                        if (!useCustomItem && selectedProduct != null) {
                            val stockColor = when {
                                selectedProduct.isOutOfStock -> semantics.expenseNegative
                                selectedProduct.isLowStock -> semantics.warningAmber
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Text(
                                text = "${selectedProduct.stockQuantity} $unitLabel in stock",
                                style = MaterialTheme.typography.labelMedium,
                                color = stockColor
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            IconButton(
                                onClick = {
                                    onClearError()
                                    val maxAllowed = if (!useCustomItem && selectedProduct != null) selectedProduct.stockQuantity else 999999
                                    val next = (quantity - 1).coerceIn(1, maxAllowed.coerceAtLeast(1))
                                    quantityText = next.toString()
                                },
                                enabled = quantity > 1,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(52.dp)
                                    .testTag("sale_qty_minus")
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease quantity")
                            }
                        }

                        OutlinedTextField(
                            value = quantityText,
                            onValueChange = { input ->
                                onClearError()
                                quantityText = input.filter { it.isDigit() }.take(6)
                            },
                            placeholder = {
                                Text(
                                    "1",
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                            },
                            textStyle = MaterialTheme.typography.titleLarge.copy(
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold
                            ),
                            singleLine = true,
                            isError = (quantityText.isNotEmpty() && quantity < 1) || exceedsStock,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sale_qty_input")
                        )

                        val canIncrease = useCustomItem || (selectedProduct != null && quantity < selectedProduct.stockQuantity)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            IconButton(
                                onClick = {
                                    onClearError()
                                    val maxAllowed = if (!useCustomItem && selectedProduct != null) selectedProduct.stockQuantity else 999999
                                    val next = (quantity + 1).coerceAtMost(maxAllowed)
                                    quantityText = next.toString()
                                },
                                enabled = canIncrease,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(52.dp)
                                    .testTag("sale_qty_plus")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase quantity")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1, 5, 10, 12, 20).forEach { preset ->
                            val presetAllowed = useCustomItem || (selectedProduct != null && preset <= selectedProduct.stockQuantity)
                            FilterChip(
                                selected = quantity == preset,
                                enabled = presetAllowed,
                                onClick = {
                                    onClearError()
                                    quantityText = preset.toString()
                                },
                                label = { Text(preset.toString()) },
                                modifier = Modifier.testTag("sale_qty_preset_$preset")
                            )
                        }
                        if (!useCustomItem && selectedProduct != null && selectedProduct.stockQuantity > 0) {
                            val allStock = selectedProduct.stockQuantity
                            FilterChip(
                                selected = quantity == allStock,
                                onClick = {
                                    onClearError()
                                    quantityText = allStock.toString()
                                },
                                label = { Text("All ($allStock)") },
                                modifier = Modifier.testTag("sale_qty_preset_all")
                            )
                        }
                    }

                    if (quantityText.isNotEmpty() && quantity < 1) {
                        Text(
                            text = "Enter a quantity of at least 1.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else if (exceedsStock) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = semantics.expenseContainer.copy(alpha = 0.75f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Only ${selectedProduct.stockQuantity} ${selectedProduct.unitLabel} in stock. Reduce quantity or restock first.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantics.onExpenseContainer
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { quantityText = selectedProduct.stockQuantity.toString() },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("sale_use_max_button")
                                    ) {
                                        Text("Use max (${selectedProduct.stockQuantity})")
                                    }
                                    TextButton(
                                        onClick = { onRestockProduct(selectedProduct) },
                                        modifier = Modifier.testTag("sale_restock_inline_button")
                                    ) {
                                        Text("Restock", color = semantics.onExpenseContainer)
                                    }
                                }
                            }
                        }
                    }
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
                        onValueChange = { cashReceivedText = sanitizeDecimalInput(it) },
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
                    color = semantics.profitContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val unitCost = if (!useCustomItem && selectedProduct != null) selectedProduct.costPrice else 0.0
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
                                    color = semantics.onProfitContainer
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
                                        color = semantics.onProfitContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Text(
                                formatCurrency(total, currencySymbol),
                                style = MaterialTheme.typography.headlineSmall,
                                color = semantics.onProfitContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (parsedCash != null && total > 0.0) {
                            val diff = parsedCash - total
                            HorizontalDivider(
                                color = semantics.onProfitContainer.copy(alpha = 0.2f)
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
                                        semantics.onProfitContainer
                                    } else {
                                        semantics.expenseNegative
                                    }
                                )
                                Text(
                                    text = formatCurrency(kotlin.math.abs(diff), currencySymbol),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (diff >= 0.0) {
                                        semantics.onProfitContainer
                                    } else {
                                        semantics.expenseNegative
                                    }
                                )
                            }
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
                Text(
                    when {
                        isSubmitting -> "Saving..."
                        exceedsStock -> "Not enough stock"
                        !useCustomItem && selectedProduct == null -> "Select an in-stock item"
                        quantity >= 1 -> "Save Sale • $quantity $unitLabel"
                        else -> "Save Sale"
                    }
                )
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
                onValueChange = { amountText = sanitizeDecimalInput(it) },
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
    val isValid = name.isNotBlank() && sellingPrice != null && sellingPrice >= 0.0 && expenseValid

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
                                        "Find cost per item • Optional expense log below"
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
                                            "Guide only — editing a product never adds an expense. To restock and log a new batch, use Update Stock."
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
                                    if (checked && !expenseAmountEdited) {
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
                                    isError = parsedExpenseAmount <= 0.0,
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
                        thresholdText.toIntOrNull() ?: 5,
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

enum class StockAdjustmentMode(val label: String) {
    ADD("Add Stock"),
    REMOVE("Remove"),
    SET("Set Count")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateStockSheet(
    product: ProductEntity,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirmUpdate: (
        mode: StockAdjustmentMode,
        enteredQty: Int,
        resultingStock: Int,
        logExpenseAmount: Double?,
        logExpenseCategory: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantics = LocalHustleSemantics.current
    var mode by remember { mutableStateOf(StockAdjustmentMode.ADD) }
    var qtyText by remember { mutableStateOf("10") }
    var logRestockExpense by remember { mutableStateOf(false) }
    var expenseAmountText by remember { mutableStateOf("") }
    var expenseAmountEdited by remember { mutableStateOf(false) }
    var expenseCategory by remember { mutableStateOf("Ingredients") }

    val qtyInt = qtyText.toIntOrNull() ?: 0
    val suggestedRestockCost = if (mode == StockAdjustmentMode.ADD && product.costPrice > 0.0 && qtyInt > 0) {
        product.costPrice * qtyInt
    } else {
        0.0
    }
    LaunchedEffect(suggestedRestockCost, logRestockExpense, mode) {
        if (mode == StockAdjustmentMode.ADD && logRestockExpense && !expenseAmountEdited && suggestedRestockCost > 0.0) {
            expenseAmountText = formatEditableDecimal(suggestedRestockCost)
        }
    }
    val parsedExpenseAmount = expenseAmountText.toDoubleOrNull() ?: 0.0
    val expenseValid = mode != StockAdjustmentMode.ADD || !logRestockExpense || parsedExpenseAmount > 0.0

    val resultingStock = when (mode) {
        StockAdjustmentMode.ADD -> product.stockQuantity + qtyInt
        StockAdjustmentMode.REMOVE -> (product.stockQuantity - qtyInt).coerceAtLeast(0)
        StockAdjustmentMode.SET -> qtyInt.coerceAtLeast(0)
    }
    val delta = resultingStock - product.stockQuantity
    val isValid = expenseValid && when (mode) {
        StockAdjustmentMode.ADD -> qtyInt > 0
        StockAdjustmentMode.REMOVE -> qtyInt > 0 && product.stockQuantity > 0
        StockAdjustmentMode.SET -> qtyText.isNotEmpty() && resultingStock != product.stockQuantity
    }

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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Update Stock", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${product.name} · Current: ${product.stockQuantity} ${product.unitLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StockAdjustmentMode.entries.forEach { option ->
                    FilterChip(
                        selected = mode == option,
                        onClick = {
                            mode = option
                            qtyText = when (option) {
                                StockAdjustmentMode.ADD -> "10"
                                StockAdjustmentMode.REMOVE -> "1"
                                StockAdjustmentMode.SET -> product.stockQuantity.toString()
                            }
                        },
                        label = { Text(option.label) },
                        modifier = Modifier.testTag("stock_mode_${option.name.lowercase()}")
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val presets = when (mode) {
                    StockAdjustmentMode.ADD -> listOf(5, 10, 20, 50)
                    StockAdjustmentMode.REMOVE -> listOf(1, 2, 5, 10)
                    StockAdjustmentMode.SET -> listOf(0, 10, 20, 50)
                }
                presets.forEach { preset ->
                    val label = when (mode) {
                        StockAdjustmentMode.ADD -> "+$preset"
                        StockAdjustmentMode.REMOVE -> "-$preset"
                        StockAdjustmentMode.SET -> if (preset == 0) "0 (Out)" else "$preset"
                    }
                    FilterChip(
                        selected = qtyText.isNotEmpty() && qtyInt == preset,
                        onClick = { qtyText = preset.toString() },
                        label = { Text(label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    IconButton(
                        onClick = {
                            val minVal = if (mode == StockAdjustmentMode.SET) 0 else 1
                            qtyText = (qtyInt - 1).coerceAtLeast(minVal).toString()
                        },
                        enabled = qtyInt > if (mode == StockAdjustmentMode.SET) 0 else 1,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(52.dp)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease value")
                    }
                }

                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { input ->
                        qtyText = input.filter { it.isDigit() }.take(6)
                    },
                    label = {
                        Text(
                            when (mode) {
                                StockAdjustmentMode.ADD -> "Add (${product.unitLabel})"
                                StockAdjustmentMode.REMOVE -> "Remove (${product.unitLabel})"
                                StockAdjustmentMode.SET -> "New Count (${product.unitLabel})"
                            }
                        )
                    },
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("restock_qty_input")
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    IconButton(
                        onClick = { qtyText = (qtyInt + 1).coerceAtMost(999999).toString() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(52.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase value")
                    }
                }
            }

            val previewContainer = when {
                delta > 0 -> semantics.profitContainer
                delta < 0 -> semantics.warningContainer
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            }
            val previewContent = when {
                delta > 0 -> semantics.onProfitContainer
                delta < 0 -> semantics.onWarningContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = previewContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${product.stockQuantity} → $resultingStock ${product.unitLabel}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = previewContent
                    )
                    Text(
                        text = when {
                            delta > 0 -> "+$delta"
                            delta < 0 -> "$delta"
                            else -> "No change"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = previewContent
                    )
                }
            }

            if (mode == StockAdjustmentMode.ADD) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (logRestockExpense) semantics.expenseNegative.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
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
                                    tint = if (logRestockExpense) semantics.expenseNegative else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text("Log restock as expense", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        if (suggestedRestockCost > 0.0) {
                                            "Est. ${formatCurrency(suggestedRestockCost, currencySymbol)} ($qtyInt × ${formatCurrency(product.costPrice, currencySymbol)})"
                                        } else {
                                            "Optional — enter what you spent"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = logRestockExpense,
                                onCheckedChange = { checked ->
                                    logRestockExpense = checked
                                    if (checked && !expenseAmountEdited && suggestedRestockCost > 0.0) {
                                        expenseAmountText = formatEditableDecimal(suggestedRestockCost)
                                    }
                                },
                                modifier = Modifier.testTag("restock_log_expense_switch")
                            )
                        }

                        AnimatedVisibility(visible = logRestockExpense) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = expenseAmountText,
                                    onValueChange = {
                                        expenseAmountEdited = true
                                        expenseAmountText = sanitizeDecimalInput(it)
                                    },
                                    label = { Text("Expense Amount ($currencySymbol)") },
                                    singleLine = true,
                                    isError = parsedExpenseAmount <= 0.0,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("restock_expense_amount_input")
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

            Text(
                text = when (mode) {
                    StockAdjustmentMode.ADD -> if (logRestockExpense) {
                        "Updates stock and logs the receipt above in your ledger."
                    } else {
                        "Updates stock only. Turn on the toggle above to log this batch's cost."
                    }
                    StockAdjustmentMode.REMOVE -> when {
                        product.stockQuantity == 0 -> "Already at 0 ${product.unitLabel} — nothing to remove."
                        qtyInt > product.stockQuantity -> "Will cap at 0. For spoilage, samples, or miscounts — does not record a sale."
                        else -> "For spoilage, samples, or miscounts — does not record a sale."
                    }
                    StockAdjustmentMode.SET -> "Replaces the current count after a physical recount — does not record a sale or expense."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = {
                    val expenseOut = if (mode == StockAdjustmentMode.ADD && logRestockExpense && parsedExpenseAmount > 0.0) {
                        parsedExpenseAmount
                    } else {
                        null
                    }
                    onConfirmUpdate(mode, qtyInt, resultingStock, expenseOut, expenseCategory)
                },
                enabled = isValid,
                colors = if (mode == StockAdjustmentMode.REMOVE) {
                    ButtonDefaults.buttonColors(containerColor = semantics.warningAmber)
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("confirm_restock_button")
            ) {
                Text(
                    when (mode) {
                        StockAdjustmentMode.ADD -> if (logRestockExpense && parsedExpenseAmount > 0.0) {
                            "Add +$qtyInt ${product.unitLabel} & Log ${formatCurrency(parsedExpenseAmount, currencySymbol)}"
                        } else {
                            "Add +$qtyInt ${product.unitLabel}"
                        }
                        StockAdjustmentMode.REMOVE -> "Remove ${product.stockQuantity - resultingStock} ${product.unitLabel}"
                        StockAdjustmentMode.SET -> "Set Stock to $resultingStock ${product.unitLabel}"
                    }
                )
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
