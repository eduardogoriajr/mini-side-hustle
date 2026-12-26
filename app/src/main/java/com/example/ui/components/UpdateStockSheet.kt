package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.ProductEntity
import com.example.ui.theme.LocalHustleSemantics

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
        if (mode == StockAdjustmentMode.ADD && logRestockExpense && !expenseAmountEdited) {
            expenseAmountText = if (suggestedRestockCost > 0.0) formatEditableDecimal(suggestedRestockCost) else ""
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
                    val optionEnabled = option != StockAdjustmentMode.REMOVE || product.stockQuantity > 0
                    FilterChip(
                        selected = mode == option,
                        enabled = optionEnabled,
                        onClick = {
                            mode = option
                            expenseAmountEdited = false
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
                    val presetEnabled = mode != StockAdjustmentMode.REMOVE || preset <= product.stockQuantity
                    val label = when (mode) {
                        StockAdjustmentMode.ADD -> "+$preset"
                        StockAdjustmentMode.REMOVE -> "-$preset"
                        StockAdjustmentMode.SET -> if (preset == 0) "0 (Out)" else "$preset"
                    }
                    FilterChip(
                        selected = qtyText.isNotEmpty() && qtyInt == preset,
                        enabled = presetEnabled,
                        onClick = { qtyText = preset.toString() },
                        label = { Text(label) }
                    )
                }
                if (mode == StockAdjustmentMode.REMOVE && product.stockQuantity > 0) {
                    FilterChip(
                        selected = qtyInt == product.stockQuantity,
                        onClick = { qtyText = product.stockQuantity.toString() },
                        label = { Text("All (${product.stockQuantity})") }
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

                val maxIncrease = if (mode == StockAdjustmentMode.REMOVE) product.stockQuantity else 999999
                val canIncrease = qtyInt < maxIncrease
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    IconButton(
                        onClick = { qtyText = (qtyInt + 1).coerceAtMost(maxIncrease).toString() },
                        enabled = canIncrease,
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
                                            "Optional: enter what you spent"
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
                                    if (!checked) {
                                        expenseAmountEdited = false
                                    } else if (!expenseAmountEdited && suggestedRestockCost > 0.0) {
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
                                    isError = expenseAmountText.isNotEmpty() && parsedExpenseAmount <= 0.0,
                                    supportingText = if (parsedExpenseAmount <= 0.0) {
                                        { Text("Enter an amount above 0.") }
                                    } else null,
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
                        product.stockQuantity == 0 -> "Already at 0 ${product.unitLabel}. Nothing to remove."
                        qtyInt > product.stockQuantity -> "Will cap at 0. For spoilage, samples, or miscounts; does not record a sale."
                        else -> "For spoilage, samples, or miscounts. Does not record a sale."
                    }
                    StockAdjustmentMode.SET -> "Replaces the current count after a physical recount. Does not record a sale or expense."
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
