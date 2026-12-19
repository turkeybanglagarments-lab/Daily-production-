package com.example.ui.sheets

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomerOrder
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductionBatch
import com.example.data.model.ProductionStatus

private val COMMON_UNITS = listOf("pcs", "kg", "box", "pack", "L", "dozen")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderEditorSheet(
    existingOrder: CustomerOrder?,
    defaultDateKey: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        dateKey: String,
        customerName: String,
        customerPhone: String,
        itemName: String,
        quantity: Double,
        unit: String,
        unitPrice: Double,
        totalAmount: Double,
        deliveryAddress: String,
        notes: String,
        status: OrderStatus,
        paymentStatus: PaymentStatus
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDelivered = existingOrder?.orderStatus == OrderStatus.DELIVERED
    val isCancelled = existingOrder?.orderStatus == OrderStatus.CANCELLED

    var dateKey by remember(existingOrder, defaultDateKey) {
        mutableStateOf(existingOrder?.dateKey ?: defaultDateKey)
    }
    var customerName by remember(existingOrder) { mutableStateOf(existingOrder?.customerName ?: "") }
    var customerPhone by remember(existingOrder) { mutableStateOf(existingOrder?.customerPhone ?: "") }
    var itemName by remember(existingOrder) { mutableStateOf(existingOrder?.itemName ?: "") }
    var quantityText by remember(existingOrder) {
        mutableStateOf(existingOrder?.let { DateKeyUtils.formatQty(it.quantity) } ?: "1")
    }
    var unit by remember(existingOrder) { mutableStateOf(existingOrder?.unit ?: "pcs") }
    var unitPriceText by remember(existingOrder) {
        mutableStateOf(existingOrder?.let { DateKeyUtils.formatQty(it.unitPrice) } ?: "0")
    }
    var totalAmountText by remember(existingOrder) {
        mutableStateOf(existingOrder?.let { DateKeyUtils.formatQty(it.totalAmount) } ?: "0")
    }
    var totalManuallyEdited by remember(existingOrder) { mutableStateOf(existingOrder != null) }
    var deliveryAddress by remember(existingOrder) { mutableStateOf(existingOrder?.deliveryAddress ?: "") }
    var notes by remember(existingOrder) { mutableStateOf(existingOrder?.notes ?: "") }
    var status by remember(existingOrder) { mutableStateOf(existingOrder?.orderStatus ?: OrderStatus.PENDING) }
    var paymentStatus by remember(existingOrder) { mutableStateOf(existingOrder?.paymentState ?: PaymentStatus.UNPAID) }
    var validationError by remember { mutableStateOf<String?>(null) }

    fun recomputeTotal(qtyStr: String, priceStr: String) {
        if (!totalManuallyEdited) {
            val q = qtyStr.toDoubleOrNull() ?: 0.0
            val p = priceStr.toDoubleOrNull() ?: 0.0
            totalAmountText = DateKeyUtils.formatQty(q * p)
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
                text = if (existingOrder == null) "New Customer Order" else "Edit Customer Order",
                style = MaterialTheme.typography.headlineSmall
            )

            if (isDelivered) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Order is Delivered. Payment status and notes can still be updated.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else if (isCancelled) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Cancelled orders are locked from edits.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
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
                value = customerName,
                onValueChange = { customerName = it.take(80) },
                label = { Text("Customer Name *") },
                enabled = !isDelivered && !isCancelled,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_customer_name_input")
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it.take(30) },
                    label = { Text("Phone") },
                    enabled = !isDelivered && !isCancelled,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dateKey,
                    onValueChange = { dateKey = it.take(10) },
                    label = { Text("Date (YYYY-MM-DD)") },
                    enabled = !isDelivered && !isCancelled,
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = itemName,
                onValueChange = { itemName = it.take(100) },
                label = { Text("Item / Product Name *") },
                enabled = !isDelivered && !isCancelled,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_item_name_input")
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = {
                        quantityText = it
                        recomputeTotal(it, unitPriceText)
                    },
                    label = { Text("Quantity *") },
                    enabled = !isDelivered && !isCancelled,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("order_quantity_input")
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it.take(20) },
                    label = { Text("Unit") },
                    enabled = !isDelivered && !isCancelled,
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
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
                        onClick = { if (!isDelivered && !isCancelled) unit = preset },
                        label = { Text(preset) }
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = unitPriceText,
                    onValueChange = {
                        unitPriceText = it
                        recomputeTotal(quantityText, it)
                    },
                    label = { Text("Unit Price") },
                    enabled = !isDelivered && !isCancelled,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = totalAmountText,
                    onValueChange = {
                        totalManuallyEdited = true
                        totalAmountText = it
                    },
                    label = { Text("Total Amount") },
                    enabled = !isDelivered && !isCancelled,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = deliveryAddress,
                onValueChange = { deliveryAddress = it.take(200) },
                label = { Text("Delivery Address") },
                enabled = !isDelivered && !isCancelled,
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (!isDelivered && !isCancelled) {
                Text("Order Status", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    OrderStatus.entries.forEach { option ->
                        FilterChip(
                            selected = status == option,
                            onClick = { status = option },
                            label = { Text(option.label) }
                        )
                    }
                }
            }

            Text("Payment Status", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                PaymentStatus.entries.forEach { option ->
                    FilterChip(
                        selected = paymentStatus == option,
                        onClick = { if (!isCancelled) paymentStatus = option },
                        label = { Text(option.label) }
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Notes") },
                enabled = !isCancelled,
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
                    enabled = !isSaving && !isCancelled,
                    onClick = {
                        val qty = quantityText.toDoubleOrNull()
                        val unitPrice = unitPriceText.toDoubleOrNull() ?: 0.0
                        val total = totalAmountText.toDoubleOrNull() ?: ((qty ?: 0.0) * unitPrice)
                        when {
                            customerName.isBlank() -> validationError = "Please enter customer name."
                            itemName.isBlank() -> validationError = "Please enter item or product name."
                            qty == null || qty <= 0.0 || qty > 1_000_000.0 -> validationError = "Quantity must be between 0.01 and 1,000,000."
                            unitPrice < 0.0 || total < 0.0 -> validationError = "Price and total cannot be negative."
                            !Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateKey.trim()) ->
                                validationError = "Date must match YYYY-MM-DD."
                            else -> {
                                validationError = null
                                onSave(
                                    dateKey.trim(),
                                    customerName,
                                    customerPhone,
                                    itemName,
                                    qty,
                                    unit.ifBlank { "pcs" },
                                    unitPrice,
                                    total,
                                    deliveryAddress,
                                    notes,
                                    status,
                                    paymentStatus
                                )
                            }
                        }
                    },
                    modifier = Modifier.testTag("save_order_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (existingOrder == null) "Save Order" else "Update Order")
                }
            }
        }
    }
}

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
        status: ProductionStatus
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
                                    status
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
fun DeliveryEditorSheet(
    existingDelivery: DeliveryRecord?,
    prefillOrder: CustomerOrder?,
    defaultDateKey: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        dateKey: String,
        orderId: String,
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
    var dateKey by remember(existingDelivery, prefillOrder, defaultDateKey) {
        mutableStateOf(existingDelivery?.dateKey ?: prefillOrder?.dateKey ?: defaultDateKey)
    }
    val orderId = existingDelivery?.orderId ?: prefillOrder?.id ?: ""
    var customerName by remember(existingDelivery, prefillOrder) {
        mutableStateOf(existingDelivery?.customerName ?: prefillOrder?.customerName ?: "")
    }
    var customerPhone by remember(existingDelivery, prefillOrder) {
        mutableStateOf(existingDelivery?.customerPhone ?: prefillOrder?.customerPhone ?: "")
    }
    var deliveryAddress by remember(existingDelivery, prefillOrder) {
        mutableStateOf(existingDelivery?.deliveryAddress ?: prefillOrder?.deliveryAddress ?: "")
    }
    var itemsSummary by remember(existingDelivery, prefillOrder) {
        val prefillItems = prefillOrder?.let {
            "${DateKeyUtils.formatQty(it.quantity)} ${it.unit} ${it.itemName}"
        } ?: ""
        mutableStateOf(existingDelivery?.itemsSummary ?: prefillItems)
    }
    var driverName by remember(existingDelivery) { mutableStateOf(existingDelivery?.driverName ?: "") }
    var vehicleNote by remember(existingDelivery) { mutableStateOf(existingDelivery?.vehicleNote ?: "") }
    var codAmountText by remember(existingDelivery, prefillOrder) {
        val initialCod = existingDelivery?.codAmount
            ?: if (prefillOrder != null && prefillOrder.paymentState != PaymentStatus.PAID) {
                prefillOrder.totalAmount
            } else 0.0
        mutableStateOf(DateKeyUtils.formatQty(initialCod))
    }
    var deliveryFeeText by remember(existingDelivery) {
        mutableStateOf(existingDelivery?.let { DateKeyUtils.formatQty(it.deliveryFee) } ?: "0")
    }
    var notes by remember(existingDelivery, prefillOrder) {
        mutableStateOf(existingDelivery?.notes ?: prefillOrder?.notes ?: "")
    }
    var status by remember(existingDelivery) {
        mutableStateOf(existingDelivery?.deliveryStatus ?: DeliveryStatus.PENDING)
    }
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
                text = if (existingDelivery == null) "Schedule Delivery" else "Edit Delivery",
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
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deliv_customer_name_input")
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
                    value = dateKey,
                    onValueChange = { dateKey = it.take(10) },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = deliveryAddress,
                onValueChange = { deliveryAddress = it.take(200) },
                label = { Text("Delivery Address *") },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deliv_address_input")
            )

            OutlinedTextField(
                value = itemsSummary,
                onValueChange = { itemsSummary = it.take(200) },
                label = { Text("Items / Packages Summary *") },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deliv_items_input")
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
                            deliveryAddress.isBlank() -> validationError = "Please enter delivery address."
                            itemsSummary.isBlank() -> validationError = "Please enter items summary."
                            cod < 0.0 || fee < 0.0 -> validationError = "Amounts cannot be negative."
                            !Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateKey.trim()) ->
                                validationError = "Date must match YYYY-MM-DD."
                            else -> {
                                validationError = null
                                onSave(
                                    dateKey.trim(),
                                    orderId,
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
                    Text(if (existingDelivery == null) "Save Delivery" else "Update Delivery")
                }
            }
        }
    }
}
