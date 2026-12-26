package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalHustleSemantics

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

    val parsedAmountOrNull = amountText.toDoubleOrNull()
    val parsedAmount = parsedAmountOrNull ?: 0.0
    val isAmountInvalid = amountText.isNotEmpty() && (parsedAmountOrNull == null || parsedAmountOrNull <= 0.0)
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
                label = { Text("What did you spend on? (e.g., Booth Fee)") },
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
                isError = isAmountInvalid,
                supportingText = if (isAmountInvalid) {
                    { Text("Enter an amount above 0.") }
                } else null,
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
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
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
                Text(
                    if (parsedAmount > 0.0) {
                        "Save Expense · ${formatCurrency(parsedAmount, currencySymbol)}"
                    } else {
                        "Save Expense"
                    }
                )
            }
        }
    }
}
