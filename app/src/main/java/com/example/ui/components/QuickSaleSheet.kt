package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.data.local.ProductEntity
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
                                    text = "${formatCurrency(product.sellingPrice, currencySymbol)} · ${product.stockQuantity} ${product.unitLabel}",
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
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("sale_restock_button")
                                    ) {
                                        Text("Restock ${target.name}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { useCustomItem = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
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
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("sale_restock_button")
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
                    } else if (exceedsStock && selectedProduct != null) {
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
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("sale_use_max_button")
                                    ) {
                                        Text("Use max (${selectedProduct.stockQuantity})")
                                    }
                                    TextButton(
                                        onClick = { onRestockProduct(selectedProduct) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("sale_restock_inline_button")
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

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                    cashReceivedText = formatEditableDecimal(total)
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

                    val tenderSuggestions = remember(total) { suggestCashTenderAmounts(total) }
                    if (tenderSuggestions.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tenderSuggestions.forEach { bill ->
                                SuggestionChip(
                                    onClick = { cashReceivedText = formatEditableDecimal(bill) },
                                    label = { Text("$currencySymbol${formatEditableDecimal(bill)}") }
                                )
                            }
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
                                            "Unit cost guide %s · %.0f%% est. margin",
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
                        quantity >= 1 -> "Save Sale · $quantity $unitLabel"
                        else -> "Save Sale"
                    }
                )
            }
        }
    }
}
