package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyExpense
import com.example.data.model.DateKeyUtils
import com.example.data.model.ExpenseCategory
import com.example.data.model.PaymentChannels
import com.example.ui.theme.CosmicNavySurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.PrestigeGold
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted

private val EXPENSE_PAYMENT_METHODS = listOf("Cash", "bKash", "Nagad", "Bank", "Cheque", "Other")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseEditorSheet(
    existingExpense: DailyExpense?,
    defaultDateKey: String,
    isSaving: Boolean,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onSave: (
        dateKey: String,
        category: String,
        title: String,
        amount: Double,
        paymentMethod: String,
        notes: String,
        chequeNumber: String,
        chequePersonName: String
    ) -> Unit,
    onDelete: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )
    var dateKey by remember(existingExpense, defaultDateKey) {
        mutableStateOf(existingExpense?.dateKey?.ifBlank { defaultDateKey } ?: defaultDateKey)
    }
    var category by remember(existingExpense) {
        mutableStateOf(ExpenseCategory.fromRaw(existingExpense?.category.orEmpty()).label)
    }
    var title by remember(existingExpense) {
        mutableStateOf(existingExpense?.title.orEmpty())
    }
    var amountText by remember(existingExpense) {
        mutableStateOf(
            existingExpense?.amount?.takeIf { it > 0.0 }?.let { DateKeyUtils.formatQty(it) } ?: ""
        )
    }
    var paymentMethod by remember(existingExpense) {
        mutableStateOf(existingExpense?.paymentMethod?.ifBlank { "Cash" } ?: "Cash")
    }
    var chequeNumber by remember(existingExpense) {
        mutableStateOf(existingExpense?.chequeNumber.orEmpty().take(60))
    }
    var chequePersonName by remember(existingExpense) {
        mutableStateOf(existingExpense?.chequePersonName.orEmpty().take(80))
    }
    var notes by remember(existingExpense) {
        mutableStateOf(existingExpense?.notes.orEmpty())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val displayedError = validationError?.takeIf { it.isNotBlank() } ?: saveError?.takeIf { it.isNotBlank() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 16.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ReceiptLong,
                        contentDescription = null,
                        tint = NeonRose
                    )
                    Column {
                        Text(
                            text = if (existingExpense == null) "Add Daily Expense" else "Edit Daily Expense",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextIcePrimary
                        )
                        Text(
                            text = "Deducted from Gross Profit to calculate Net Profit",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextNebulaMuted
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_expense_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close expense editor"
                    )
                }
            }

            if (!displayedError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_error_banner")
                ) {
                    Text(
                        text = displayedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            val formattedDate = DateKeyUtils.normalizeDateKey(dateKey)?.let { DateKeyUtils.formatDisplay(it) }
            OutlinedTextField(
                value = dateKey,
                onValueChange = {
                    dateKey = it.take(10)
                    validationError = null
                },
                label = { Text("Expense Date (YYYY-MM-DD) *") },
                supportingText = if (!formattedDate.isNullOrBlank()) {
                    { Text(formattedDate) }
                } else null,
                trailingIcon = {
                    IconButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.testTag("expense_date_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = "Pick expense date"
                        )
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_date_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Expense Category *",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextNebulaMuted
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        val selected = category.equals(cat.label, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                category = cat.label
                                validationError = null
                            },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrestigeGold.copy(alpha = 0.2f),
                                selectedLabelColor = PrestigeGold
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("expense_category_chip_${cat.name.lowercase()}")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it.take(100)
                    validationError = null
                },
                label = { Text("Expense Title / Description *") },
                placeholder = { Text("e.g., Factory rent, Staff lunch, Glue & ink") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_title_input")
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it.take(16)
                    validationError = null
                },
                label = { Text("Expense Amount (৳) *") },
                placeholder = { Text("0.00") },
                prefix = { Text("৳ ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_amount_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Payment Method",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextNebulaMuted
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EXPENSE_PAYMENT_METHODS.forEach { method ->
                        val selected = paymentMethod.equals(method, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { paymentMethod = method },
                            label = { Text(method) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                                selectedLabelColor = NeonCyan
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("expense_payment_method_${method.lowercase()}")
                        )
                    }
                }
            }

            if (PaymentChannels.isChequeMethod(paymentMethod)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NeonCyan.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_cheque_section")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Cheque Details (চেক উত্তোলনের তথ্য)",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan
                        )
                        OutlinedTextField(
                            value = chequeNumber,
                            onValueChange = { chequeNumber = it.take(60) },
                            label = { Text("Cheque Number (চেক নম্বর)") },
                            placeholder = { Text("e.g., CHQ-458921") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("expense_cheque_number_input")
                        )
                        OutlinedTextField(
                            value = chequePersonName,
                            onValueChange = { chequePersonName = it.take(80) },
                            label = { Text("Withdrawn By / উত্তোলনকারীর নাম") },
                            placeholder = { Text("Name of person who withdrew cash/cheque") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("expense_cheque_person_input")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Notes (Optional)") },
                placeholder = { Text("Voucher no, vendor name, or remark") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_notes_input")
            )

            val previewAmt = DateKeyUtils.parseNumber(amountText)
            if (previewAmt != null && previewAmt > 0.0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NeonRose.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, NeonRose.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$category ($paymentMethod)",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextIcePrimary
                            )
                            if (PaymentChannels.isChequeMethod(paymentMethod) &&
                                (chequeNumber.isNotBlank() || chequePersonName.isNotBlank())
                            ) {
                                val meta = listOfNotNull(
                                    chequeNumber.trim().takeIf { it.isNotBlank() }?.let { "Cheque #$it" },
                                    chequePersonName.trim().takeIf { it.isNotBlank() }?.let { "Withdrawn by $it" }
                                ).joinToString(" • ")
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NeonCyan
                                )
                            }
                        }
                        Text(
                            text = "-${DateKeyUtils.formatCurrency(previewAmt)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = NeonRose
                        )
                    }
                }
            }

            if (existingExpense != null) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    enabled = !isSaving,
                    border = BorderStroke(1.dp, NeonRose.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonRose),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("delete_expense_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete This Expense")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("cancel_expense_button")
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val normDate = DateKeyUtils.normalizeDateKey(dateKey)
                        val cleanTitle = title.trim().take(100)
                        val parsedAmt = DateKeyUtils.parseNumber(amountText)
                        when {
                            normDate == null -> validationError = "Expense date must be YYYY-MM-DD."
                            cleanTitle.isEmpty() -> validationError = "Please enter an expense title."
                            parsedAmt == null || parsedAmt <= 0.0 || parsedAmt > 100_000_000.0 ->
                                validationError = "Enter a valid expense amount greater than 0."
                            else -> {
                                validationError = null
                                val resolvedMethod = paymentMethod.trim().ifBlank { "Cash" }.take(40)
                                val isCheque = PaymentChannels.isChequeMethod(resolvedMethod)
                                onSave(
                                    normDate,
                                    category.trim().ifBlank { ExpenseCategory.OTHER.label }.take(40),
                                    cleanTitle,
                                    parsedAmt,
                                    resolvedMethod,
                                    notes.trim().take(300),
                                    if (isCheque) chequeNumber.trim().take(60) else "",
                                    if (isCheque) chequePersonName.trim().take(80) else ""
                                )
                            }
                        }
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = CosmicNavySurface),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("save_expense_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (existingExpense == null) "Save Expense" else "Update Expense")
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toUtcMillis(dateKey)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            dateKey = DateKeyUtils.fromUtcMillis(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDeleteConfirm && existingExpense != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = CosmicNavySurface,
            title = { Text("Delete expense?", color = TextIcePrimary) },
            text = {
                Text(
                    text = "Remove \"${existingExpense.title}\" (${DateKeyUtils.formatCurrency(existingExpense.amount)})?",
                    color = TextNebulaMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existingExpense.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonRose),
                    modifier = Modifier.testTag("confirm_delete_expense_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
