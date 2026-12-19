package com.example.ui.sheets

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomerProfile
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.ProductionBatch
import com.example.data.model.ProductionLineItem
import com.example.data.model.ProductionStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductionEditorSheet(
    existingBatch: ProductionBatch?,
    defaultDateKey: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        dateKey: String,
        productName: String,
        batchCode: String,
        targetQty: Double,
        producedQty: Double,
        unit: String,
        shiftOrLine: String,
        supervisor: String,
        rawMaterialNotes: String,
        status: ProductionStatus,
        items: List<ProductionLineItem>
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dateKey by remember(existingBatch, defaultDateKey) {
        mutableStateOf(existingBatch?.dateKey ?: defaultDateKey)
    }
    var productName by remember(existingBatch) { mutableStateOf(existingBatch?.productName ?: "") }
    var batchCode by remember(existingBatch) { mutableStateOf(existingBatch?.batchCode ?: "") }
    var targetQtyText by remember(existingBatch) {
        mutableStateOf(existingBatch?.let { DateKeyUtils.formatQty(it.targetQty) } ?: "50")
    }
    var producedQtyText by remember(existingBatch) {
        mutableStateOf(existingBatch?.let { DateKeyUtils.formatQty(it.producedQty) } ?: "0")
    }
    var unit by remember(existingBatch) { mutableStateOf(existingBatch?.unit ?: "pcs") }
    var shiftOrLine by remember(existingBatch) { mutableStateOf(existingBatch?.shiftOrLine ?: "") }
    var supervisor by remember(existingBatch) { mutableStateOf(existingBatch?.supervisor ?: "") }
    var rawMaterialNotes by remember(existingBatch) { mutableStateOf(existingBatch?.rawMaterialNotes ?: "") }
    var status by remember(existingBatch) { mutableStateOf(existingBatch?.productionStatus ?: ProductionStatus.PLANNED) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingBatch == null) "New Production Batch" else "Edit Production Batch",
                style = MaterialTheme.typography.headlineSmall
            )

            if (!validationError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            OutlinedTextField(
                value = productName,
                onValueChange = { productName = it.take(100) },
                label = { Text("Product Name *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("prod_product_name_input")
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = batchCode,
                    onValueChange = { batchCode = it.take(40) },
                    label = { Text("Batch Code") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dateKey,
                    onValueChange = { dateKey = it.take(10) },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = targetQtyText,
                    onValueChange = { targetQtyText = it },
                    label = { Text("Target Qty *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("prod_target_qty_input")
                )
                OutlinedTextField(
                    value = producedQtyText,
                    onValueChange = { producedQtyText = it },
                    label = { Text("Produced Qty") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it.take(20) },
                    label = { Text("Unit") },
                    singleLine = true,
                    modifier = Modifier.weight(0.75f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                COMMON_UNITS.forEach { preset ->
                    FilterChip(
                        selected = unit.equals(preset, ignoreCase = true),
                        onClick = { unit = preset },
                        label = { Text(preset) }
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = shiftOrLine,
                    onValueChange = { shiftOrLine = it.take(60) },
                    label = { Text("Shift / Line") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = supervisor,
                    onValueChange = { supervisor = it.take(60) },
                    label = { Text("Supervisor") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Batch Status", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ProductionStatus.entries.forEach { option ->
                    FilterChip(
                        selected = status == option,
                        onClick = { status = option },
                        label = { Text(option.label) }
                    )
                }
            }

            OutlinedTextField(
                value = rawMaterialNotes,
                onValueChange = { rawMaterialNotes = it.take(300) },
                label = { Text("Raw Material & Quality Notes") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp)
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    enabled = !isSaving,
                    onClick = {
                        val target = targetQtyText.toDoubleOrNull()
                        val produced = producedQtyText.toDoubleOrNull() ?: 0.0
                        when {
                            productName.isBlank() -> validationError = "Please enter product name."
                            target == null || target <= 0.0 || target > 1_000_000.0 ->
                                validationError = "Target quantity must be greater than 0."
                            produced < 0.0 || produced > 1_000_000.0 ->
                                validationError = "Produced quantity cannot be negative."
                            !Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateKey.trim()) ->
                                validationError = "Date must match YYYY-MM-DD."
                            else -> {
                                validationError = null
                                val updatedItems = existingBatch?.items.orEmpty().let { existingItems ->
                                    if (existingItems.size == 1) {
                                        listOf(existingItems.first().copy(producedQty = produced, targetQty = target))
                                    } else existingItems
                                }
                                onSave(
                                    dateKey.trim(),
                                    productName,
                                    batchCode,
                                    target,
                                    produced,
                                    unit.ifBlank { "pcs" },
                                    shiftOrLine,
                                    supervisor,
                                    rawMaterialNotes,
                                    status,
                                    updatedItems
                                )
                            }
                        }
                    },
                    modifier = Modifier.testTag("save_production_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (existingBatch == null) "Save Batch" else "Update Batch")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubmitProductionToDeliverySheet(
    batch: ProductionBatch,
    savedCustomers: List<CustomerProfile>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        producedQty: Double,
        updatedItems: List<ProductionLineItem>,
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        driverName: String,
        vehicleNote: String,
        codAmount: Double,
        deliveryFee: Double,
        notes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val itemQtyTexts = remember(batch) {
        mutableStateListOf<String>().apply {
            batch.items.forEach { line ->
                val initial = if (line.producedQty > 0.0) line.producedQty else line.targetQty
                add(DateKeyUtils.formatQty(initial))
            }
        }
    }
    var singleProducedText by remember(batch) {
        val initial = if (batch.producedQty > 0.0) batch.producedQty else batch.targetQty
        mutableStateOf(DateKeyUtils.formatQty(initial))
    }

    var customerName by remember(batch) { mutableStateOf(batch.customerName) }
    var customerPhone by remember(batch) { mutableStateOf(batch.customerPhone) }
    var deliveryAddress by remember(batch) { mutableStateOf(batch.deliveryAddress) }
    var driverName by remember { mutableStateOf("") }
    var vehicleNote by remember { mutableStateOf("") }
    var codAmountText by remember(batch) { mutableStateOf(DateKeyUtils.formatQty(batch.codAmount)) }
    var deliveryFeeText by remember { mutableStateOf("0") }
    var notes by remember(batch) { mutableStateOf(batch.rawMaterialNotes) }
    var customerPickerExpanded by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Submit Production to Delivery",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Submitted produced quantities will automatically appear in the Delivery section.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!validationError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (batch.items.isNotEmpty()) {
                Text("Produced Quantity per Item", style = MaterialTheme.typography.labelLarge)
                batch.items.forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1.3f)) {
                            Text(
                                text = item.itemName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Target: ${DateKeyUtils.formatQty(item.targetQty)} ${item.unit}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedTextField(
                            value = itemQtyTexts.getOrElse(index) { "0" },
                            onValueChange = { if (index < itemQtyTexts.size) itemQtyTexts[index] = it },
                            label = { Text("Produced (${item.unit})") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = singleProducedText,
                    onValueChange = { singleProducedText = it },
                    label = { Text("Produced Quantity (${batch.unit}) *") },
                    supportingText = { Text("Target: ${DateKeyUtils.formatQty(batch.targetQty)} ${batch.unit}") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_delivery_produced_input")
                )
            }

            if (savedCustomers.isNotEmpty() && !batch.isLinkedToOrder) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { customerPickerExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PersonSearch,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = customerName.ifBlank { "Pick Saved Customer" },
                            modifier = Modifier.weight(1f)
                        )
                        Icon(imageVector = Icons.Outlined.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = customerPickerExpanded,
                        onDismissRequest = { customerPickerExpanded = false }
                    ) {
                        savedCustomers.forEach { c ->
                            DropdownMenuItem(
                                text = { Text("${c.name} • ${c.phone}") },
                                onClick = {
                                    customerName = c.name
                                    customerPhone = c.phone
                                    deliveryAddress = c.address
                                    customerPickerExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = customerName,
                onValueChange = { customerName = it.take(80) },
                label = { Text("Customer / Recipient Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it.take(30) },
                    label = { Text("Phone") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = codAmountText,
                    onValueChange = { codAmountText = it },
                    label = { Text("COD / Due (৳)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = deliveryAddress,
                onValueChange = { deliveryAddress = it.take(200) },
                label = { Text("Delivery Address") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = driverName,
                    onValueChange = { driverName = it.take(60) },
                    label = { Text("Driver / Rider") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = vehicleNote,
                    onValueChange = { vehicleNote = it.take(60) },
                    label = { Text("Vehicle / Note") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = deliveryFeeText,
                    onValueChange = { deliveryFeeText = it },
                    label = { Text("Delivery Fee") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(300) },
                    label = { Text("Delivery Notes") },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp)
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    enabled = !isSaving,
                    onClick = {
                        val updatedItems = if (batch.items.isNotEmpty()) {
                            batch.items.mapIndexed { idx, line ->
                                val qty = itemQtyTexts.getOrNull(idx)?.toDoubleOrNull() ?: -1.0
                                if (qty < 0.0) {
                                    validationError = "Enter valid produced quantity for ${line.itemName}."
                                    return@Button
                                }
                                line.copy(producedQty = qty)
                            }
                        } else emptyList()

                        val totalProduced = if (updatedItems.isNotEmpty()) {
                            updatedItems.sumOf { it.producedQty }
                        } else {
                            singleProducedText.toDoubleOrNull() ?: -1.0
                        }

                        val cod = codAmountText.toDoubleOrNull() ?: 0.0
                        val fee = deliveryFeeText.toDoubleOrNull() ?: 0.0

                        when {
                            totalProduced <= 0.0 || totalProduced > 1_000_000.0 ->
                                validationError = "Produced quantity must be greater than 0."
                            customerName.isBlank() ->
                                validationError = "Customer / Recipient name is required for delivery."
                            cod < 0.0 || fee < 0.0 ->
                                validationError = "Amounts cannot be negative."
                            else -> {
                                validationError = null
                                onSubmit(
                                    totalProduced,
                                    updatedItems,
                                    customerName,
                                    customerPhone,
                                    deliveryAddress,
                                    driverName,
                                    vehicleNote,
                                    cod,
                                    fee,
                                    notes
                                )
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_submit_to_delivery_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.LocalShipping,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Submit to Delivery")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryEditorSheet(
    existingDelivery: DeliveryRecord,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        itemsSummary: String,
        driverName: String,
        vehicleNote: String,
        codAmount: Double,
        deliveryFee: Double,
        notes: String,
        status: DeliveryStatus
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customerName by remember(existingDelivery) { mutableStateOf(existingDelivery.customerName) }
    var customerPhone by remember(existingDelivery) { mutableStateOf(existingDelivery.customerPhone) }
    var deliveryAddress by remember(existingDelivery) { mutableStateOf(existingDelivery.deliveryAddress) }
    var itemsSummary by remember(existingDelivery) { mutableStateOf(existingDelivery.itemsSummary) }
    var driverName by remember(existingDelivery) { mutableStateOf(existingDelivery.driverName) }
    var vehicleNote by remember(existingDelivery) { mutableStateOf(existingDelivery.vehicleNote) }
    var codAmountText by remember(existingDelivery) {
        mutableStateOf(DateKeyUtils.formatQty(existingDelivery.codAmount))
    }
    var deliveryFeeText by remember(existingDelivery) {
        mutableStateOf(DateKeyUtils.formatQty(existingDelivery.deliveryFee))
    }
    var notes by remember(existingDelivery) { mutableStateOf(existingDelivery.notes) }
    var status by remember(existingDelivery) { mutableStateOf(existingDelivery.deliveryStatus) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Update Delivery Details",
                style = MaterialTheme.typography.headlineSmall
            )

            if (!validationError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            OutlinedTextField(
                value = customerName,
                onValueChange = { customerName = it.take(80) },
                label = { Text("Recipient / Customer Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = customerPhone,
                onValueChange = { customerPhone = it.take(30) },
                label = { Text("Phone") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = deliveryAddress,
                onValueChange = { deliveryAddress = it.take(200) },
                label = { Text("Delivery Address") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = itemsSummary,
                onValueChange = { itemsSummary = it.take(200) },
                label = { Text("Produced Items Summary *") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = driverName,
                    onValueChange = { driverName = it.take(60) },
                    label = { Text("Driver / Rider") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = vehicleNote,
                    onValueChange = { vehicleNote = it.take(60) },
                    label = { Text("Vehicle / Note") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = codAmountText,
                    onValueChange = { codAmountText = it },
                    label = { Text("COD Amount") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = deliveryFeeText,
                    onValueChange = { deliveryFeeText = it },
                    label = { Text("Delivery Fee") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Dispatch Status", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                DeliveryStatus.entries.forEach { option ->
                    FilterChip(
                        selected = status == option,
                        onClick = { status = option },
                        label = { Text(option.label) }
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Delivery Instructions / Outcome Notes") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp)
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    enabled = !isSaving,
                    onClick = {
                        val cod = codAmountText.toDoubleOrNull() ?: 0.0
                        val fee = deliveryFeeText.toDoubleOrNull() ?: 0.0
                        when {
                            customerName.isBlank() -> validationError = "Please enter recipient name."
                            itemsSummary.isBlank() -> validationError = "Please enter items summary."
                            cod < 0.0 || fee < 0.0 -> validationError = "Amounts cannot be negative."
                            else -> {
                                validationError = null
                                onSave(
                                    customerName,
                                    customerPhone,
                                    deliveryAddress,
                                    itemsSummary,
                                    driverName,
                                    vehicleNote,
                                    cod,
                                    fee,
                                    notes,
                                    status
                                )
                            }
                        }
                    },
                    modifier = Modifier.testTag("save_delivery_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Update Delivery")
                }
            }
        }
    }
}
