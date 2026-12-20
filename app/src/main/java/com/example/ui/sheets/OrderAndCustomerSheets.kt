package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import com.example.data.model.CustomerOrder
import com.example.data.model.CustomerProfile
import com.example.data.model.DateKeyUtils
import com.example.data.model.ItemCatalogUtils
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.SavedItem
import com.example.ui.theme.JetBrainsMonoFamily

val COMMON_UNITS = listOf("pcs", "kg", "box", "pack", "L", "dozen")
val BUSINESS_TYPES = listOf(
    "Retail",
    "Wholesale",
    "Factory",
    "Distributor",
    "Restaurant",
    "Corporate",
    "Dealer",
    "Online Shop"
)

private enum class OrderDatePickerTarget {
    ORDER_DATE,
    EST_DELIVERY_DATE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderEditorSheet(
    existingOrder: CustomerOrder?,
    prefillCustomer: CustomerProfile?,
    savedCustomers: List<CustomerProfile>,
    savedItems: List<SavedItem>,
    defaultDateKey: String,
    isSaving: Boolean,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onSaveItemToCatalog: (name: String, unit: String, unitPrice: Double) -> Unit,
    onSave: (
        dateKey: String,
        customerId: String,
        customerName: String,
        customerPhone: String,
        items: List<OrderLineItem>,
        totalAmount: Double,
        paidAmount: Double,
        deliveryAddress: String,
        estimatedDeliveryDate: String,
        notes: String,
        status: OrderStatus,
        paymentStatus: PaymentStatus,
        saveCustomerToDirectory: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isCancelled = existingOrder?.orderStatus == OrderStatus.CANCELLED

    var dateKey by remember(existingOrder, defaultDateKey) {
        mutableStateOf(existingOrder?.dateKey ?: defaultDateKey)
    }
    var selectedCustomerId by remember(existingOrder, prefillCustomer) {
        mutableStateOf(existingOrder?.customerId ?: prefillCustomer?.id ?: "")
    }
    var customerName by remember(existingOrder, prefillCustomer) {
        mutableStateOf(existingOrder?.customerName ?: prefillCustomer?.name ?: "")
    }
    var customerPhone by remember(existingOrder, prefillCustomer) {
        mutableStateOf(existingOrder?.customerPhone ?: prefillCustomer?.phone ?: "")
    }
    var deliveryAddress by remember(existingOrder, prefillCustomer) {
        mutableStateOf(existingOrder?.deliveryAddress ?: prefillCustomer?.address ?: "")
    }
    var saveCustomerChecked by remember(existingOrder, prefillCustomer) {
        mutableStateOf(existingOrder == null && prefillCustomer == null)
    }
    var customerPickerExpanded by remember { mutableStateOf(false) }

    val orderItems = remember(existingOrder) {
        mutableStateListOf<OrderLineItem>().apply {
            if (existingOrder != null) {
                addAll(existingOrder.effectiveItems)
            }
        }
    }

    // Current draft item inputs
    var draftItemName by remember { mutableStateOf("") }
    var draftQtyText by remember { mutableStateOf("1") }
    var draftUnit by remember { mutableStateOf("pcs") }
    var draftUnitPriceText by remember { mutableStateOf("0") }
    var suppressSuggestionsForName by remember { mutableStateOf<String?>(null) }

    val matchedItemSuggestions = remember(draftItemName, savedItems) {
        ItemCatalogUtils.filterByFirstWordPrefix(savedItems, draftItemName)
    }

    var paymentStatus by remember(existingOrder) {
        mutableStateOf(existingOrder?.paymentState ?: PaymentStatus.UNPAID)
    }
    var paidAmountText by remember(existingOrder) {
        mutableStateOf(
            existingOrder?.let {
                if (it.paymentState == PaymentStatus.PARTIAL) DateKeyUtils.formatQty(it.effectivePaidAmount)
                else ""
            } ?: ""
        )
    }
    var status by remember(existingOrder) {
        mutableStateOf(existingOrder?.orderStatus ?: OrderStatus.PENDING)
    }
    var notes by remember(existingOrder) { mutableStateOf(existingOrder?.notes ?: "") }
    var estimatedDeliveryDate by remember(existingOrder) {
        mutableStateOf(existingOrder?.estimatedDeliveryDate ?: "")
    }
    var activeDatePicker by remember { mutableStateOf<OrderDatePickerTarget?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val displayedError = validationError?.takeIf { it.isNotBlank() } ?: saveError?.takeIf { it.isNotBlank() }

    val itemsTotal = orderItems.sumOf { it.lineTotal }
    val draftQty = DateKeyUtils.parseNumber(draftQtyText) ?: 0.0
    val draftPrice = DateKeyUtils.parseNumber(draftUnitPriceText) ?: 0.0
    val previewTotal = if (orderItems.isNotEmpty()) {
        itemsTotal + if (draftItemName.isNotBlank() && draftQty > 0.0) (draftQty * draftPrice) else 0.0
    } else {
        (draftQty * draftPrice).coerceAtLeast(0.0)
    }
    val parsedPaid = when (paymentStatus) {
        PaymentStatus.PAID -> previewTotal
        PaymentStatus.UNPAID -> 0.0
        PaymentStatus.PARTIAL -> (DateKeyUtils.parseNumber(paidAmountText) ?: 0.0).coerceIn(0.0, previewTotal)
    }
    val previewDue = (previewTotal - parsedPaid).coerceAtLeast(0.0)

    fun addDraftItemToList(): Boolean {
        val cleanName = draftItemName.trim()
        val qty = DateKeyUtils.parseNumber(draftQtyText)
        val price = DateKeyUtils.parseNumber(draftUnitPriceText) ?: 0.0
        return when {
            cleanName.isEmpty() -> {
                validationError = "Enter item name before adding to list."
                false
            }
            qty == null || qty <= 0.0 || qty > 1_000_000.0 -> {
                validationError = "Item quantity must be greater than 0."
                false
            }
            price < 0.0 || price > 10_000_000.0 -> {
                validationError = "Unit price cannot be negative."
                false
            }
            orderItems.size >= 50 -> {
                validationError = "Maximum 50 items per order."
                false
            }
            else -> {
                validationError = null
                val finalName = ItemCatalogUtils.normalizeItemName(cleanName)
                val finalUnit = draftUnit.trim().ifBlank { "pcs" }.take(20)
                orderItems.add(
                    OrderLineItem(
                        itemName = finalName,
                        quantity = qty,
                        unit = finalUnit,
                        unitPrice = price,
                        lineTotal = qty * price
                    )
                )
                onSaveItemToCatalog(finalName, finalUnit, price)
                draftItemName = ""
                draftQtyText = "1"
                draftUnitPriceText = "0"
                suppressSuggestionsForName = null
                true
            }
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

            if (existingOrder == null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "New orders automatically go to the Production section once saved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (isCancelled) {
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

            if (!displayedError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = displayedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Saved Customer Selector
            if (savedCustomers.isNotEmpty() && !isCancelled) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { customerPickerExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("select_saved_customer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PersonSearch,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (selectedCustomerId.isNotBlank() && customerName.isNotBlank()) {
                                "Saved Customer: $customerName"
                            } else {
                                "Select Saved Customer (${savedCustomers.size})"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Outlined.ArrowDropDown,
                            contentDescription = null
                        )
                    }

                    DropdownMenu(
                        expanded = customerPickerExpanded,
                        onDismissRequest = { customerPickerExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.85f)
                    ) {
                        savedCustomers.forEach { customer ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(customer.name, fontWeight = FontWeight.SemiBold)
                                            if (customer.businessType.isNotBlank()) {
                                                Text(
                                                    text = "• ${customer.businessType}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        val detail = listOfNotNull(
                                            customer.phone.takeIf { it.isNotBlank() },
                                            customer.address.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ")
                                        if (detail.isNotBlank()) {
                                            Text(
                                                text = detail,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    selectedCustomerId = customer.id
                                    customerName = customer.name
                                    customerPhone = customer.phone
                                    deliveryAddress = customer.address
                                    saveCustomerChecked = false
                                    customerPickerExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = customerName,
                onValueChange = {
                    customerName = it.take(80)
                    if (selectedCustomerId.isNotBlank()) {
                        selectedCustomerId = ""
                    }
                },
                label = { Text("Customer Name *") },
                enabled = !isCancelled,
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
                    enabled = !isCancelled,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dateKey,
                    onValueChange = { dateKey = it.take(10) },
                    label = { Text("Date (YYYY-MM-DD)") },
                    enabled = !isCancelled,
                    singleLine = true,
                    trailingIcon = {
                        if (!isCancelled) {
                            IconButton(onClick = { activeDatePicker = OrderDatePickerTarget.ORDER_DATE }) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = "Pick order date"
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1.15f)
                )
            }

            OutlinedTextField(
                value = deliveryAddress,
                onValueChange = { deliveryAddress = it.take(200) },
                label = { Text("Customer Address") },
                enabled = !isCancelled,
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (existingOrder == null && selectedCustomerId.isBlank() && customerName.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = saveCustomerChecked,
                        onCheckedChange = { saveCustomerChecked = it }
                    )
                    Text(
                        text = "Save customer to Customers list for future orders",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Multi-item Entry Builder
            Text("Add Order Items", style = MaterialTheme.typography.titleSmall)

            OutlinedTextField(
                value = draftItemName,
                onValueChange = {
                    val next = it.take(100)
                    draftItemName = next
                    if (suppressSuggestionsForName != next) {
                        suppressSuggestionsForName = null
                    }
                },
                label = { Text("Item / Product Name *") },
                supportingText = if (!isCancelled && savedItems.isNotEmpty() && draftItemName.isBlank()) {
                    { Text("Type 1st letter to pick from ${savedItems.size} saved items") }
                } else {
                    null
                },
                enabled = !isCancelled,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_item_name_input")
            )

            if (!isCancelled &&
                draftItemName.trim().isNotEmpty() &&
                draftItemName != suppressSuggestionsForName &&
                matchedItemSuggestions.isNotEmpty()
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_item_suggestions_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "Saved Items (${matchedItemSuggestions.size}) — Tap to select",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        matchedItemSuggestions.forEachIndexed { idx, suggestion ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        draftItemName = suggestion.name
                                        draftUnit = suggestion.unit.ifBlank { "pcs" }
                                        draftUnitPriceText = DateKeyUtils.formatQty(suggestion.unitPrice)
                                        suppressSuggestionsForName = suggestion.name
                                        validationError = null
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("item_suggestion_row_${idx}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = suggestion.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${suggestion.unit} • ${DateKeyUtils.formatCurrency(suggestion.unitPrice)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Select ${suggestion.name}",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (idx < matchedItemSuggestions.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = draftQtyText,
                    onValueChange = { draftQtyText = it },
                    label = { Text("Qty *") },
                    enabled = !isCancelled,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("order_quantity_input")
                )
                OutlinedTextField(
                    value = draftUnit,
                    onValueChange = { draftUnit = it.take(20) },
                    label = { Text("Unit") },
                    enabled = !isCancelled,
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
                OutlinedTextField(
                    value = draftUnitPriceText,
                    onValueChange = { draftUnitPriceText = it },
                    label = { Text("Unit Price") },
                    enabled = !isCancelled,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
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
                        selected = draftUnit.equals(preset, ignoreCase = true),
                        onClick = { if (!isCancelled) draftUnit = preset },
                        label = { Text(preset) }
                    )
                }
            }

            FilledTonalButton(
                onClick = { addDraftItemToList() },
                enabled = !isCancelled,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_item_to_order_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Item to List")
            }

            // Item List Shown Directly Below
            if (orderItems.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_items_list_container")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Order Items List (${orderItems.size})",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "Subtotal: ${DateKeyUtils.formatCurrency(itemsTotal)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        orderItems.forEachIndexed { index, item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${index + 1}. ${item.itemName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${DateKeyUtils.formatQty(item.quantity)} ${item.unit} × ${DateKeyUtils.formatCurrency(item.unitPrice)} = ${DateKeyUtils.formatCurrency(item.lineTotal)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!isCancelled) {
                                    IconButton(onClick = { orderItems.removeAt(index) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Remove ${item.itemName}",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Summary + Payment Status & Partial Paid Input
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Order Total", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = DateKeyUtils.formatCurrency(previewTotal),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text("Payment Status", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                PaymentStatus.entries.forEach { option ->
                    FilterChip(
                        selected = paymentStatus == option,
                        onClick = {
                            if (!isCancelled) {
                                paymentStatus = option
                                if (option == PaymentStatus.PARTIAL && paidAmountText.isBlank()) {
                                    paidAmountText = ""
                                }
                            }
                        },
                        label = { Text(option.label) }
                    )
                }
            }

            if (paymentStatus == PaymentStatus.PARTIAL) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = paidAmountText,
                        onValueChange = { paidAmountText = it },
                        label = { Text("Paid Amount (৳) *") },
                        enabled = !isCancelled,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("order_partial_paid_input")
                    )
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                        modifier = Modifier.weight(0.9f)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(
                                text = "Due Amount",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = DateKeyUtils.formatCurrency(previewDue),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            if (!isCancelled && existingOrder != null) {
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

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Order Notes") },
                enabled = !isCancelled,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            val estPreviewFormatted = DateKeyUtils.normalizeDateKey(estimatedDeliveryDate)
                ?.let { DateKeyUtils.formatDisplay(it) }
            OutlinedTextField(
                value = estimatedDeliveryDate,
                onValueChange = { estimatedDeliveryDate = it.take(10) },
                label = { Text("Estimate Delivery Date (YYYY-MM-DD)") },
                placeholder = { Text("Optional • Select from calendar") },
                supportingText = if (!estPreviewFormatted.isNullOrBlank()) {
                    { Text(estPreviewFormatted) }
                } else {
                    null
                },
                enabled = !isCancelled,
                singleLine = true,
                trailingIcon = {
                    if (!isCancelled) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (estimatedDeliveryDate.isNotBlank()) {
                                IconButton(onClick = { estimatedDeliveryDate = "" }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear estimate delivery date"
                                    )
                                }
                            }
                            IconButton(
                                onClick = { activeDatePicker = OrderDatePickerTarget.EST_DELIVERY_DATE },
                                modifier = Modifier.testTag("order_est_delivery_date_picker_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = "Pick estimate delivery date"
                                )
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_est_delivery_date_input")
            )

            if (!isCancelled) {
                val baseDateKey = DateKeyUtils.normalizeDateKey(dateKey) ?: defaultDateKey
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    listOf(
                        "Same Day" to 0,
                        "+1 Day" to 1,
                        "+2 Days" to 2,
                        "+3 Days" to 3,
                        "+7 Days" to 7
                    ).forEach { (label, offset) ->
                        val targetKey = DateKeyUtils.shiftDays(baseDateKey, offset)
                        FilterChip(
                            selected = DateKeyUtils.normalizeDateKey(estimatedDeliveryDate) == targetKey,
                            onClick = {
                                estimatedDeliveryDate = if (DateKeyUtils.normalizeDateKey(estimatedDeliveryDate) == targetKey) {
                                    ""
                                } else {
                                    targetKey
                                }
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (!displayedError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_error_banner")
                ) {
                    Text(
                        text = displayedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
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
                    enabled = !isSaving && !isCancelled,
                    onClick = {
                        val finalItems = orderItems.toMutableList()
                        if (draftItemName.isNotBlank()) {
                            val qty = DateKeyUtils.parseNumber(draftQtyText)
                            val price = DateKeyUtils.parseNumber(draftUnitPriceText) ?: 0.0
                            if (qty == null || qty <= 0.0 || qty > 1_000_000.0 || price < 0.0) {
                                validationError = "Check your pending item quantity and price."
                                return@Button
                            }
                            finalItems.add(
                                OrderLineItem(
                                    itemName = draftItemName.trim().take(100),
                                    quantity = qty,
                                    unit = draftUnit.trim().ifBlank { "pcs" }.take(20),
                                    unitPrice = price,
                                    lineTotal = qty * price
                                )
                            )
                        }
                        val finalTotal = finalItems.sumOf { it.lineTotal }
                        val partialPaid = DateKeyUtils.parseNumber(paidAmountText)
                        val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey)
                        val normalizedEstDelivery = if (estimatedDeliveryDate.isBlank()) {
                            ""
                        } else {
                            DateKeyUtils.normalizeDateKey(estimatedDeliveryDate)
                        }

                        when {
                            customerName.isBlank() -> validationError = "Please enter or select a customer name."
                            finalItems.isEmpty() -> validationError = "Please add at least one item to the order."
                            normalizedDate == null ->
                                validationError = "Date must match YYYY-MM-DD."
                            normalizedEstDelivery == null ->
                                validationError = "Estimate Delivery Date must match YYYY-MM-DD."
                            paymentStatus == PaymentStatus.PARTIAL && (partialPaid == null || partialPaid <= 0.0 || partialPaid > finalTotal) ->
                                validationError = "Enter a valid partial paid amount between 1 and ${DateKeyUtils.formatCurrency(finalTotal)}."
                            else -> {
                                validationError = null
                                dateKey = normalizedDate
                                estimatedDeliveryDate = normalizedEstDelivery
                                val resolvedPaid = when (paymentStatus) {
                                    PaymentStatus.PAID -> finalTotal
                                    PaymentStatus.UNPAID -> 0.0
                                    PaymentStatus.PARTIAL -> partialPaid ?: 0.0
                                }
                                onSave(
                                    normalizedDate,
                                    selectedCustomerId,
                                    customerName,
                                    customerPhone,
                                    finalItems,
                                    finalTotal,
                                    resolvedPaid,
                                    deliveryAddress,
                                    normalizedEstDelivery,
                                    notes,
                                    status,
                                    paymentStatus,
                                    saveCustomerChecked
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

    val pickerTarget = activeDatePicker
    if (pickerTarget != null) {
        val initialKey = when (pickerTarget) {
            OrderDatePickerTarget.ORDER_DATE -> dateKey
            OrderDatePickerTarget.EST_DELIVERY_DATE -> estimatedDeliveryDate.ifBlank { dateKey }
        }
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toUtcMillis(initialKey)
        )
        DatePickerDialog(
            onDismissRequest = { activeDatePicker = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = DateKeyUtils.fromUtcMillis(millis)
                            when (pickerTarget) {
                                OrderDatePickerTarget.ORDER_DATE -> dateKey = picked
                                OrderDatePickerTarget.EST_DELIVERY_DATE -> estimatedDeliveryDate = picked
                            }
                        }
                        activeDatePicker = null
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDatePicker = null }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerEditorSheet(
    existingCustomer: CustomerProfile?,
    isSaving: Boolean,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, businessType: String, phone: String, address: String, notes: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(existingCustomer) { mutableStateOf(existingCustomer?.name ?: "") }
    var businessType by remember(existingCustomer) { mutableStateOf(existingCustomer?.businessType ?: "") }
    var phone by remember(existingCustomer) { mutableStateOf(existingCustomer?.phone ?: "") }
    var address by remember(existingCustomer) { mutableStateOf(existingCustomer?.address ?: "") }
    var notes by remember(existingCustomer) { mutableStateOf(existingCustomer?.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }
    val displayedError = validationError?.takeIf { it.isNotBlank() } ?: saveError?.takeIf { it.isNotBlank() }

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
                text = if (existingCustomer == null) "New Customer Details" else "Edit Customer Details",
                style = MaterialTheme.typography.headlineSmall
            )

            if (!displayedError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = displayedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(80) },
                label = { Text("Customer Name *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_dir_name_input")
            )

            Text("Business Type", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                BUSINESS_TYPES.forEach { preset ->
                    FilterChip(
                        selected = businessType.equals(preset, ignoreCase = true),
                        onClick = {
                            businessType = if (businessType.equals(preset, ignoreCase = true)) "" else preset
                        },
                        label = { Text(preset) }
                    )
                }
            }
            OutlinedTextField(
                value = businessType,
                onValueChange = { businessType = it.take(60) },
                label = { Text("Business Type (select above or type)") },
                placeholder = { Text("e.g. Retail, Wholesale, Factory...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_dir_business_type_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.take(30) },
                label = { Text("Phone Number") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = address,
                onValueChange = { address = it.take(200) },
                label = { Text("Customer Address") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Customer Notes") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            if (!displayedError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_error_banner")
                ) {
                    Text(
                        text = displayedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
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
                        if (name.isBlank()) {
                            validationError = "Please enter customer name."
                        } else {
                            validationError = null
                            onSave(name, businessType, phone, address, notes)
                        }
                    },
                    modifier = Modifier.testTag("save_customer_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (existingCustomer == null) "Save Customer" else "Update Customer")
                }
            }
        }
    }
}
