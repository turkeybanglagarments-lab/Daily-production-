package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import com.example.data.model.ProductionPriceCalculator
import com.example.data.model.ProductionStatus
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.PrestigeGold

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
        unitPrice: Double,
        shiftOrLine: String,
        supervisor: String,
        rawMaterialNotes: String,
        status: ProductionStatus,
        items: List<ProductionLineItem>
    ) -> Unit,
    onSubmitToDelivery: (
        dateKey: String,
        productName: String,
        batchCode: String,
        targetQty: Double,
        producedQty: Double,
        unit: String,
        unitPrice: Double,
        shiftOrLine: String,
        supervisor: String,
        rawMaterialNotes: String,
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
    var unitPriceText by remember(existingBatch) {
        mutableStateOf(
            existingBatch?.let {
                if (it.unitPrice > 0.0) DateKeyUtils.formatQty(it.unitPrice) else "0"
            } ?: "0"
        )
    }
    var shiftOrLine by remember(existingBatch) { mutableStateOf(existingBatch?.shiftOrLine ?: "") }
    var supervisor by remember(existingBatch) { mutableStateOf(existingBatch?.supervisor ?: "") }
    var rawMaterialNotes by remember(existingBatch) { mutableStateOf(existingBatch?.rawMaterialNotes ?: "") }
    var status by remember(existingBatch) { mutableStateOf(existingBatch?.productionStatus ?: ProductionStatus.PLANNED) }

    val lineItems = remember(existingBatch) {
        mutableStateListOf<ProductionLineItem>().apply {
            existingBatch?.items?.let { addAll(it) }
        }
    }
    val itemProducedTexts = remember(existingBatch) {
        mutableStateListOf<String>().apply {
            existingBatch?.items?.forEach { line ->
                add(DateKeyUtils.formatQty(line.producedQty))
            }
        }
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val parsedTarget = targetQtyText.toDoubleOrNull() ?: (existingBatch?.targetQty ?: 0.0)
    val parsedUnitPrice = unitPriceText.toDoubleOrNull() ?: 0.0
    val effectiveLineItems = if (lineItems.isNotEmpty()) {
        lineItems.mapIndexed { idx, line ->
            val q = itemProducedTexts.getOrNull(idx)?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
            line.copy(producedQty = q)
        }
    } else {
        emptyList()
    }
    val effectiveProducedQty = if (effectiveLineItems.isNotEmpty()) {
        effectiveLineItems.sumOf { it.producedQty }
    } else {
        (producedQtyText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    }

    val previewBatch = (existingBatch ?: ProductionBatch()).copy(
        targetQty = parsedTarget.coerceAtLeast(0.01),
        producedQty = effectiveProducedQty,
        unitPrice = parsedUnitPrice,
        items = effectiveLineItems
    )
    val priceBreakdown = ProductionPriceCalculator.calculate(previewBatch, effectiveProducedQty, effectiveLineItems)

    fun applyProducedPreset(fraction: Float) {
        if (lineItems.isNotEmpty()) {
            lineItems.forEachIndexed { idx, line ->
                val qty = (line.targetQty * fraction).coerceAtLeast(0.0)
                if (idx < itemProducedTexts.size) {
                    itemProducedTexts[idx] = DateKeyUtils.formatQty(qty)
                }
            }
            val totalSum = lineItems.sumOf { (it.targetQty * fraction).coerceAtLeast(0.0) }
            producedQtyText = DateKeyUtils.formatQty(totalSum)
        } else {
            val qty = (parsedTarget * fraction).coerceAtLeast(0.0)
            producedQtyText = DateKeyUtils.formatQty(qty)
        }
        status = when {
            fraction >= 1f -> ProductionStatus.COMPLETED
            fraction > 0f -> ProductionStatus.IN_PROGRESS
            else -> ProductionStatus.PLANNED
        }
    }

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
                text = when {
                    existingBatch == null -> "New Production Batch"
                    existingBatch.isLinkedToOrder -> "Order Production Details"
                    else -> "Edit Production Batch"
                },
                style = MaterialTheme.typography.headlineSmall
            )

            if (existingBatch != null && existingBatch.customerName.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Order Customer: ${existingBatch.customerName}" +
                                if (existingBatch.customerPhone.isNotBlank()) " • ${existingBatch.customerPhone}" else "",
                            style = MaterialTheme.typography.labelLarge
                        )
                        if (existingBatch.deliveryAddress.isNotBlank()) {
                            Text(
                                text = existingBatch.deliveryAddress,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = targetQtyText,
                    onValueChange = { targetQtyText = it },
                    label = { Text("Target Qty *") },
                    enabled = lineItems.isEmpty(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("prod_target_qty_input")
                )
                OutlinedTextField(
                    value = if (lineItems.isNotEmpty()) DateKeyUtils.formatQty(effectiveProducedQty) else producedQtyText,
                    onValueChange = {
                        if (lineItems.isEmpty()) {
                            producedQtyText = it
                            val p = it.toDoubleOrNull() ?: 0.0
                            status = when {
                                p >= parsedTarget && parsedTarget > 0 -> ProductionStatus.COMPLETED
                                p > 0.0 -> ProductionStatus.IN_PROGRESS
                                else -> ProductionStatus.PLANNED
                            }
                        }
                    },
                    enabled = lineItems.isEmpty(),
                    label = { Text("Produced Qty") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("prod_produced_qty_input")
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it.take(20) },
                    label = { Text("Unit") },
                    singleLine = true,
                    modifier = Modifier.weight(0.72f)
                )
            }

            if (lineItems.isEmpty()) {
                OutlinedTextField(
                    value = unitPriceText,
                    onValueChange = { unitPriceText = it },
                    label = { Text("Unit Price (৳)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Quick Produced Qty Selection Chips
            Text("Select Produced Quantity", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                listOf(
                    "0" to 0f,
                    "25%" to 0.25f,
                    "50%" to 0.50f,
                    "75%" to 0.75f,
                    "Full 100%" to 1f
                ).forEach { (label, frac) ->
                    val approxMatch = parsedTarget > 0 &&
                        kotlin.math.abs(effectiveProducedQty - (parsedTarget * frac)) < 0.01
                    FilterChip(
                        selected = approxMatch,
                        onClick = { applyProducedPreset(frac) },
                        label = { Text(label) }
                    )
                }
            }

            if (lineItems.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Items Produced Quantity (${lineItems.size})",
                            style = MaterialTheme.typography.labelLarge
                        )
                        HorizontalDivider()
                        lineItems.forEachIndexed { idx, item ->
                            val itemProd = itemProducedTexts.getOrNull(idx)?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                            val linePrice = itemProd * item.unitPrice
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1.25f)) {
                                    Text(
                                        text = "${idx + 1}. ${item.itemName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Target: ${DateKeyUtils.formatQty(item.targetQty)} ${item.unit}" +
                                            if (item.unitPrice > 0.0) " • ${DateKeyUtils.formatCurrency(item.unitPrice)}/${item.unit}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (item.unitPrice > 0.0) {
                                        Text(
                                            text = "Amount: ${DateKeyUtils.formatCurrency(linePrice)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = NeonCyan
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = itemProducedTexts.getOrElse(idx) { "0" },
                                    onValueChange = { nextVal ->
                                        if (idx < itemProducedTexts.size) {
                                            itemProducedTexts[idx] = nextVal
                                        }
                                    },
                                    label = { Text("Prod (${item.unit})") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(0.95f)
                                )
                            }
                        }
                    }
                }
            }

            // Live Calculated Produced & Delivery Price Summary
            if (priceBreakdown.producedValue > 0.0 || priceBreakdown.advancePaid > 0.0) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = PrestigeGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Produced Price Amount", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = DateKeyUtils.formatCurrency(priceBreakdown.producedValue),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = PrestigeGold
                            )
                        }
                        if (priceBreakdown.advancePaid > 0.0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Order Advance Paid: ${DateKeyUtils.formatCurrency(priceBreakdown.advancePaid)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonEmerald
                                )
                                Text(
                                    text = "Net COD: ${DateKeyUtils.formatCurrency(priceBreakdown.payableCod)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonCyan
                                )
                            }
                        }
                    }
                }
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                OutlinedButton(
                    enabled = !isSaving,
                    onClick = {
                        val target = targetQtyText.toDoubleOrNull()
                        val prod = effectiveProducedQty
                        val uPrice = unitPriceText.toDoubleOrNull() ?: 0.0
                        when {
                            productName.isBlank() -> validationError = "Please enter product name."
                            target == null || target <= 0.0 || target > 1_000_000.0 ->
                                validationError = "Target quantity must be greater than 0."
                            prod < 0.0 || prod > 1_000_000.0 ->
                                validationError = "Produced quantity cannot be negative."
                            uPrice < 0.0 ->
                                validationError = "Unit price cannot be negative."
                            !Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateKey.trim()) ->
                                validationError = "Date must match YYYY-MM-DD."
                            else -> {
                                validationError = null
                                val finalItems = if (effectiveLineItems.isNotEmpty()) {
                                    effectiveLineItems
                                } else {
                                    emptyList()
                                }
                                onSave(
                                    dateKey.trim(),
                                    productName,
                                    batchCode,
                                    target,
                                    prod,
                                    unit.ifBlank { "pcs" },
                                    uPrice,
                                    shiftOrLine,
                                    supervisor,
                                    rawMaterialNotes,
                                    status,
                                    finalItems
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_production_button")
                ) {
                    Text(if (existingBatch == null) "Save Batch" else "Save Only")
                }

                if (existingBatch != null) {
                    Button(
                        enabled = !isSaving && effectiveProducedQty > 0.0,
                        onClick = {
                            val target = targetQtyText.toDoubleOrNull()
                            val prod = effectiveProducedQty
                            val uPrice = unitPriceText.toDoubleOrNull() ?: 0.0
                            when {
                                productName.isBlank() -> validationError = "Please enter product name."
                                target == null || target <= 0.0 || target > 1_000_000.0 ->
                                    validationError = "Target quantity must be greater than 0."
                                prod <= 0.0 || prod > 1_000_000.0 ->
                                    validationError = "Select produced quantity > 0 to submit to delivery."
                                !Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateKey.trim()) ->
                                    validationError = "Date must match YYYY-MM-DD."
                                else -> {
                                    validationError = null
                                    onSubmitToDelivery(
                                        dateKey.trim(),
                                        productName,
                                        batchCode,
                                        target,
                                        prod,
                                        unit.ifBlank { "pcs" },
                                        uPrice,
                                        shiftOrLine,
                                        supervisor,
                                        rawMaterialNotes,
                                        effectiveLineItems
                                    )
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("editor_submit_delivery_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.LocalShipping,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = if (existingBatch.isSubmittedToDelivery) "Update Delivery" else "Submit to Delivery",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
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
        deliveryAmount: Double,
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

    val currentItems = if (batch.items.isNotEmpty()) {
        batch.items.mapIndexed { idx, line ->
            val q = itemQtyTexts.getOrNull(idx)?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
            line.copy(producedQty = q)
        }
    } else emptyList()

    val currentProducedTotal = if (currentItems.isNotEmpty()) {
        currentItems.sumOf { it.producedQty }
    } else {
        (singleProducedText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    }

    val liveBreakdown = ProductionPriceCalculator.calculate(batch, currentProducedTotal, currentItems)

    var customerName by remember(batch) { mutableStateOf(batch.customerName) }
    var customerPhone by remember(batch) { mutableStateOf(batch.customerPhone) }
    var deliveryAddress by remember(batch) { mutableStateOf(batch.deliveryAddress) }
    var driverName by remember { mutableStateOf("") }
    var vehicleNote by remember { mutableStateOf("") }
    var codManualOverride by remember(batch) { mutableStateOf(false) }
    var codAmountText by remember(batch) {
        mutableStateOf(DateKeyUtils.formatQty(liveBreakdown.payableCod))
    }
    var deliveryFeeText by remember { mutableStateOf("0") }
    var notes by remember(batch) { mutableStateOf(batch.rawMaterialNotes) }
    var customerPickerExpanded by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Keep COD synced dynamically with produced qty unless manually overridden
    val displayedCodText = if (codManualOverride) {
        codAmountText
    } else {
        DateKeyUtils.formatQty(liveBreakdown.payableCod)
    }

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
                text = "Delivery amount is automatically calculated from the produced quantity.",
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
                    val itemProd = itemQtyTexts.getOrNull(index)?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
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
                                text = "Target: ${DateKeyUtils.formatQty(item.targetQty)} ${item.unit}" +
                                    if (item.unitPrice > 0.0) " • ${DateKeyUtils.formatCurrency(itemProd * item.unitPrice)}" else "",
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

            // Live Delivery Price Banner
            Surface(
                shape = MaterialTheme.shapes.small,
                color = PrestigeGold.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Produced Delivery Amount", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = DateKeyUtils.formatCurrency(liveBreakdown.producedValue),
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = PrestigeGold
                        )
                    }
                    if (liveBreakdown.advancePaid > 0.0) {
                        Text(
                            text = "Advance Paid: ${DateKeyUtils.formatCurrency(liveBreakdown.advancePaid)} • Payable Due: ${DateKeyUtils.formatCurrency(liveBreakdown.payableCod)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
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
                    value = displayedCodText,
                    onValueChange = {
                        codManualOverride = true
                        codAmountText = it
                    },
                    label = { Text("COD / Payable (৳)") },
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

                        val breakdown = ProductionPriceCalculator.calculate(batch, totalProduced, updatedItems)
                        val cod = (if (codManualOverride) codAmountText.toDoubleOrNull() else breakdown.payableCod) ?: 0.0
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
                                    breakdown.producedValue,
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
