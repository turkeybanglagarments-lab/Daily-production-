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
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.data.model.CustomerProductionDueSummary
import com.example.data.model.CustomerProfile
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryMedia
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.ItemCatalogUtils
import com.example.data.model.ProductionBatch
import com.example.data.model.ProductionLineItem
import com.example.data.model.ProductionPriceCalculator
import com.example.data.model.ProductionStatus
import com.example.data.model.SavedItem
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.PrestigeGold

private val COURIER_PRESETS = listOf(
    "Sundarban",
    "SA Paribahan",
    "Steadfast",
    "Pathao",
    "RedX",
    "Karatoa"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductionEditorSheet(
    existingBatch: ProductionBatch?,
    prevDueSummary: CustomerProductionDueSummary? = null,
    savedItems: List<SavedItem> = emptyList(),
    defaultDateKey: String,
    isSaving: Boolean,
    saveError: String? = null,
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
    var prevDueQtyText by remember(existingBatch, prevDueSummary) {
        mutableStateOf(DateKeyUtils.formatQty(prevDueSummary?.matchingItemPrevDueQty ?: 0.0))
    }
    var unit by remember(existingBatch) { mutableStateOf(existingBatch?.unit ?: "pcs") }
    var unitPriceText by remember(existingBatch) {
        mutableStateOf(
            existingBatch?.let {
                val derivedPrice = when {
                    it.unitPrice > 0.0 -> it.unitPrice
                    it.orderTotalAmount > 0.0 && it.targetQty > 0.0 -> it.orderTotalAmount / it.targetQty
                    else -> 0.0
                }
                if (derivedPrice > 0.0) DateKeyUtils.formatQty(derivedPrice) else "0"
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
    var showDatePicker by remember { mutableStateOf(false) }
    var suppressProdSuggestionsForName by remember(existingBatch) {
        mutableStateOf(existingBatch?.productName?.takeIf { it.isNotBlank() })
    }
    val matchedProdSuggestions = remember(productName, savedItems) {
        ItemCatalogUtils.filterByFirstWordPrefix(savedItems, productName)
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    val displayedError = validationError?.takeIf { it.isNotBlank() } ?: saveError?.takeIf { it.isNotBlank() }

    val parsedTarget = DateKeyUtils.parseNumber(targetQtyText) ?: (existingBatch?.targetQty ?: 0.0)
    val parsedUnitPrice = DateKeyUtils.parseNumber(unitPriceText) ?: 0.0
    val parsedPrevDueQty = (DateKeyUtils.parseNumber(prevDueQtyText) ?: 0.0).coerceAtLeast(0.0)
    val effectiveLineItems = if (lineItems.isNotEmpty()) {
        lineItems.mapIndexed { idx, line ->
            val q = DateKeyUtils.parseNumber(itemProducedTexts.getOrNull(idx) ?: "")?.coerceAtLeast(0.0) ?: 0.0
            line.copy(producedQty = q)
        }
    } else {
        emptyList()
    }
    val effectiveProducedQty = if (effectiveLineItems.isNotEmpty()) {
        effectiveLineItems.sumOf { it.producedQty }
    } else {
        (DateKeyUtils.parseNumber(producedQtyText) ?: 0.0).coerceAtLeast(0.0)
    }

    val previewBatch = (existingBatch ?: ProductionBatch()).copy(
        targetQty = parsedTarget.coerceAtLeast(0.01),
        producedQty = effectiveProducedQty,
        unitPrice = parsedUnitPrice,
        items = effectiveLineItems
    )
    val priceBreakdown = ProductionPriceCalculator.calculate(previewBatch, effectiveProducedQty, effectiveLineItems)
    val newOrderTargetPrice = if (effectiveLineItems.isNotEmpty()) {
        effectiveLineItems.sumOf { it.targetQty * it.unitPrice }.let {
            if (it > 0.0) it else (existingBatch?.orderTotalAmount ?: 0.0)
        }
    } else {
        (parsedTarget * parsedUnitPrice).let {
            if (it > 0.0) it else (existingBatch?.orderTotalAmount ?: 0.0)
        }
    }
    val prevDuePrice = if (prevDueSummary != null && kotlin.math.abs(parsedPrevDueQty - prevDueSummary.matchingItemPrevDueQty) < 0.001 && prevDueSummary.matchingItemPrevDuePrice > 0.0) {
        prevDueSummary.matchingItemPrevDuePrice
    } else {
        parsedPrevDueQty * parsedUnitPrice
    }
    val combinedTotalTargetQty = (parsedTarget.coerceAtLeast(0.0) + parsedPrevDueQty)
    val combinedTotalTargetPrice = newOrderTargetPrice + prevDuePrice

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

            if (existingBatch != null && (existingBatch.customerName.isNotBlank() || existingBatch.urgentDelivery || existingBatch.deliveryDeadlineSummary.isNotBlank())) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (existingBatch.urgentDelivery) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (existingBatch.urgentDelivery) MaterialTheme.colorScheme.error.copy(alpha = 0.65f) else NeonCyan.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (existingBatch.customerName.isNotBlank()) {
                            Text(
                                text = "Order Customer: ${existingBatch.customerName}" +
                                    if (existingBatch.customerPhone.isNotBlank()) " • ${existingBatch.customerPhone}" else "",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        if (existingBatch.deliveryAddress.isNotBlank()) {
                            Text(
                                text = existingBatch.deliveryAddress,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val deadlineText = existingBatch.deliveryDeadlineSummary
                        if (existingBatch.urgentDelivery || deadlineText.isNotBlank()) {
                            val prefix = if (existingBatch.urgentDelivery) "URGENT • " else ""
                            Text(
                                text = "$prefix${deadlineText.ifBlank { "Priority Delivery" }}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (existingBatch.urgentDelivery) MaterialTheme.colorScheme.error else PrestigeGold
                            )
                        }
                    }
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

            OutlinedTextField(
                value = productName,
                onValueChange = {
                    val next = it.take(100)
                    productName = next
                    if (suppressProdSuggestionsForName != next) {
                        suppressProdSuggestionsForName = null
                    }
                },
                label = { Text("Product Name *") },
                supportingText = if (savedItems.isNotEmpty() && productName.isBlank()) {
                    { Text("Type 1st letter to pick from ${savedItems.size} saved items") }
                } else {
                    null
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("prod_product_name_input")
            )

            if (productName.trim().isNotEmpty() &&
                productName != suppressProdSuggestionsForName &&
                matchedProdSuggestions.isNotEmpty()
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prod_item_suggestions_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "Saved Items (${matchedProdSuggestions.size}) — Tap to select",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        matchedProdSuggestions.forEachIndexed { idx, suggestion ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        productName = suggestion.name
                                        unit = suggestion.unit.ifBlank { "pcs" }
                                        unitPriceText = DateKeyUtils.formatQty(suggestion.unitPrice)
                                        suppressProdSuggestionsForName = suggestion.name
                                        validationError = null
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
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
                            if (idx < matchedProdSuggestions.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }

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
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = "Pick production date"
                            )
                        }
                    },
                    modifier = Modifier.weight(1.15f)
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
                            val p = DateKeyUtils.parseNumber(it) ?: 0.0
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

            // Dedicated Previous Item Due Qty & Separate Combined Total Target Qty & Price Fields
            if (existingBatch != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = PrestigeGold.copy(alpha = 0.11f),
                    border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prod_editor_prev_due_panel")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Previous Production Due & Combined Target",
                            style = MaterialTheme.typography.labelLarge,
                            color = PrestigeGold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = prevDueQtyText,
                                onValueChange = { prevDueQtyText = it },
                                label = { Text("Prev Due Qty (${unit.ifBlank { "pcs" }})") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("prod_prev_due_qty_input")
                            )
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                                modifier = Modifier.weight(1.2f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Total Target Qty & Price",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${DateKeyUtils.formatQty(combinedTotalTargetQty)} ${unit.ifBlank { "pcs" }}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = NeonCyan
                                    )
                                    Text(
                                        text = "Total Price: ${DateKeyUtils.formatCurrency(combinedTotalTargetPrice)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = PrestigeGold
                                    )
                                }
                            }
                        }
                        if (parsedPrevDueQty > 0.0) {
                            Text(
                                text = "New Order (${DateKeyUtils.formatQty(parsedTarget)} • ${DateKeyUtils.formatCurrency(newOrderTargetPrice)}) + Prev Due (${DateKeyUtils.formatQty(parsedPrevDueQty)} • ${DateKeyUtils.formatCurrency(prevDuePrice)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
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
                            val itemProd = DateKeyUtils.parseNumber(itemProducedTexts.getOrNull(idx) ?: "")?.coerceAtLeast(0.0) ?: 0.0
                            val linePrice = itemProd * item.unitPrice
                            val itemDueInfo = prevDueSummary?.itemDueDetails?.firstOrNull {
                                it.itemName.trim().equals(item.itemName.trim(), ignoreCase = true)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1.25f)) {
                                    val itemMeta = listOfNotNull(
                                        item.itemSize.takeIf { it.isNotBlank() },
                                        item.brandType.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")
                                    val metaSuffix = if (itemMeta.isNotBlank()) " ($itemMeta)" else ""
                                    Text(
                                        text = "${idx + 1}. ${item.itemName}$metaSuffix",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "New Target: ${DateKeyUtils.formatQty(item.targetQty)} ${item.unit}" +
                                            if (item.unitPrice > 0.0) " • ${DateKeyUtils.formatCurrency(item.unitPrice)}/${item.unit}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (itemDueInfo != null && itemDueInfo.prevDueProdQty > 0.0) {
                                        Text(
                                            text = "Prev Due: ${DateKeyUtils.formatQty(itemDueInfo.prevDueProdQty)} • Total Target: ${DateKeyUtils.formatQty(itemDueInfo.totalTargetQty)} ${item.unit} (${DateKeyUtils.formatCurrency(itemDueInfo.totalCombinedPrice)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = PrestigeGold
                                        )
                                    }
                                    if (item.unitPrice > 0.0) {
                                        Text(
                                            text = "Produced Amt: ${DateKeyUtils.formatCurrency(linePrice)}",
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

            if (!displayedError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("production_error_banner")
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
                        val target = DateKeyUtils.parseNumber(targetQtyText)
                        val prod = effectiveProducedQty
                        val uPrice = DateKeyUtils.parseNumber(unitPriceText) ?: 0.0
                        val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey)
                        when {
                            productName.isBlank() -> validationError = "Please enter product name."
                            target == null || target <= 0.0 || target > 1_000_000.0 ->
                                validationError = "Target quantity must be greater than 0."
                            prod < 0.0 || prod > 1_000_000.0 ->
                                validationError = "Produced quantity cannot be negative."
                            uPrice < 0.0 ->
                                validationError = "Unit price cannot be negative."
                            normalizedDate == null ->
                                validationError = "Date must match YYYY-MM-DD."
                            else -> {
                                validationError = null
                                dateKey = normalizedDate
                                val finalItems = if (effectiveLineItems.isNotEmpty()) {
                                    effectiveLineItems
                                } else {
                                    emptyList()
                                }
                                onSave(
                                    normalizedDate,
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
                            val target = DateKeyUtils.parseNumber(targetQtyText)
                            val prod = effectiveProducedQty
                            val uPrice = DateKeyUtils.parseNumber(unitPriceText) ?: 0.0
                            val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey)
                            when {
                                productName.isBlank() -> validationError = "Please enter product name."
                                target == null || target <= 0.0 || target > 1_000_000.0 ->
                                    validationError = "Target quantity must be greater than 0."
                                prod <= 0.0 || prod > 1_000_000.0 ->
                                    validationError = "Select produced quantity > 0 to submit to delivery."
                                normalizedDate == null ->
                                    validationError = "Date must match YYYY-MM-DD."
                                else -> {
                                    validationError = null
                                    dateKey = normalizedDate
                                    onSubmitToDelivery(
                                        normalizedDate,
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubmitProductionToDeliverySheet(
    batch: ProductionBatch,
    savedCustomers: List<CustomerProfile>,
    isSaving: Boolean,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onSubmit: (
        producedQty: Double,
        updatedItems: List<ProductionLineItem>,
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        deliveryMedia: DeliveryMedia,
        driverName: String,
        vehicleNote: String,
        courierName: String,
        courierBranch: String,
        courierSlipNo: String,
        conditionEnabled: Boolean,
        conditionAmount: Double,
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
            val q = DateKeyUtils.parseNumber(itemQtyTexts.getOrNull(idx) ?: "")?.coerceAtLeast(0.0) ?: 0.0
            line.copy(producedQty = q)
        }
    } else emptyList()

    val currentProducedTotal = if (currentItems.isNotEmpty()) {
        currentItems.sumOf { it.producedQty }
    } else {
        (DateKeyUtils.parseNumber(singleProducedText) ?: 0.0).coerceAtLeast(0.0)
    }

    val liveBreakdown = ProductionPriceCalculator.calculate(batch, currentProducedTotal, currentItems)

    var customerName by remember(batch) { mutableStateOf(batch.customerName) }
    var customerPhone by remember(batch) { mutableStateOf(batch.customerPhone) }
    var deliveryAddress by remember(batch) { mutableStateOf(batch.deliveryAddress) }
    var deliveryMedia by remember { mutableStateOf(DeliveryMedia.RIDER) }
    var driverName by remember { mutableStateOf("") }
    var vehicleNote by remember { mutableStateOf("") }
    var courierName by remember { mutableStateOf("") }
    var courierBranch by remember { mutableStateOf("") }
    var courierSlipNo by remember { mutableStateOf("") }
    var conditionEnabled by remember { mutableStateOf(false) }
    var conditionManualOverride by remember(batch) { mutableStateOf(false) }
    var conditionAmountText by remember(batch) {
        mutableStateOf(DateKeyUtils.formatQty(liveBreakdown.payableCod))
    }
    var codManualOverride by remember(batch) { mutableStateOf(false) }
    var codAmountText by remember(batch) {
        mutableStateOf(DateKeyUtils.formatQty(liveBreakdown.payableCod))
    }
    var deliveryFeeText by remember { mutableStateOf("0") }
    var notes by remember(batch) { mutableStateOf(batch.rawMaterialNotes) }
    var customerPickerExpanded by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    val displayedError = validationError?.takeIf { it.isNotBlank() } ?: saveError?.takeIf { it.isNotBlank() }

    val displayedCodText = if (codManualOverride) codAmountText else DateKeyUtils.formatQty(liveBreakdown.payableCod)
    val displayedConditionText = if (conditionManualOverride) conditionAmountText else DateKeyUtils.formatQty(liveBreakdown.payableCod)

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

            val batchDeadline = batch.deliveryDeadlineSummary
            if (batch.urgentDelivery || batchDeadline.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (batch.urgentDelivery) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                    } else {
                        PrestigeGold.copy(alpha = 0.14f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (batch.urgentDelivery) MaterialTheme.colorScheme.error.copy(alpha = 0.7f) else PrestigeGold.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val prefix = if (batch.urgentDelivery) "URGENT DELIVERY • " else ""
                    Text(
                        text = "$prefix${batchDeadline.ifBlank { "Priority Dispatch" }}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (batch.urgentDelivery) MaterialTheme.colorScheme.error else PrestigeGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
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

            if (batch.items.isNotEmpty()) {
                Text("Produced Quantity per Item", style = MaterialTheme.typography.labelLarge)
                batch.items.forEachIndexed { index, item ->
                    val itemProd = DateKeyUtils.parseNumber(itemQtyTexts.getOrNull(index) ?: "")?.coerceAtLeast(0.0) ?: 0.0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1.3f)) {
                            val itemMeta = listOfNotNull(
                                item.itemSize.takeIf { it.isNotBlank() },
                                item.brandType.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            val metaSuffix = if (itemMeta.isNotBlank()) " ($itemMeta)" else ""
                            Text(
                                text = "${item.itemName}$metaSuffix",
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

            DeliveryMediaDetailsSection(
                deliveryMedia = deliveryMedia,
                onMediaChange = { deliveryMedia = it },
                driverName = driverName,
                onDriverNameChange = { driverName = it.take(60) },
                vehicleNote = vehicleNote,
                onVehicleNoteChange = { vehicleNote = it.take(60) },
                courierName = courierName,
                onCourierNameChange = { courierName = it.take(80) },
                courierBranch = courierBranch,
                onCourierBranchChange = { courierBranch = it.take(80) },
                courierSlipNo = courierSlipNo,
                onCourierSlipNoChange = { courierSlipNo = it.take(60) },
                conditionEnabled = conditionEnabled,
                onConditionEnabledChange = { conditionEnabled = it },
                conditionAmountText = displayedConditionText,
                onConditionAmountChange = {
                    conditionManualOverride = true
                    conditionAmountText = it
                },
                codAmountText = displayedCodText,
                onCodAmountChange = {
                    codManualOverride = true
                    codAmountText = it
                },
                deliveryFeeText = deliveryFeeText,
                onDeliveryFeeChange = { deliveryFeeText = it }
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Delivery Notes") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (!displayedError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_delivery_error_banner")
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
                        val updatedItems = if (batch.items.isNotEmpty()) {
                            batch.items.mapIndexed { idx, line ->
                                val qty = DateKeyUtils.parseNumber(itemQtyTexts.getOrNull(idx) ?: "") ?: -1.0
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
                            DateKeyUtils.parseNumber(singleProducedText) ?: -1.0
                        }

                        val breakdown = ProductionPriceCalculator.calculate(batch, totalProduced, updatedItems)
                        val cod = (if (codManualOverride) DateKeyUtils.parseNumber(codAmountText) else breakdown.payableCod) ?: 0.0
                        val condAmt = if (conditionEnabled) {
                            (if (conditionManualOverride) DateKeyUtils.parseNumber(conditionAmountText) else breakdown.payableCod) ?: -1.0
                        } else {
                            0.0
                        }
                        val fee = DateKeyUtils.parseNumber(deliveryFeeText) ?: 0.0

                        when {
                            totalProduced <= 0.0 || totalProduced > 1_000_000.0 ->
                                validationError = "Produced quantity must be greater than 0."
                            customerName.isBlank() ->
                                validationError = "Customer / Recipient name is required for delivery."
                            deliveryMedia == DeliveryMedia.COURIER && courierName.isBlank() ->
                                validationError = "Please enter Courier Name."
                            conditionEnabled && condAmt <= 0.0 ->
                                validationError = "Please enter Condition Amount greater than 0."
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
                                    deliveryMedia,
                                    driverName,
                                    vehicleNote,
                                    courierName,
                                    courierBranch,
                                    courierSlipNo,
                                    conditionEnabled,
                                    condAmt.coerceAtLeast(0.0),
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
    saveError: String? = null,
    onDismiss: () -> Unit,
    onSave: (
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        itemsSummary: String,
        deliveryMedia: DeliveryMedia,
        driverName: String,
        vehicleNote: String,
        courierName: String,
        courierBranch: String,
        courierSlipNo: String,
        conditionEnabled: Boolean,
        conditionAmount: Double,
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
    var deliveryMedia by remember(existingDelivery) { mutableStateOf(existingDelivery.mediaType) }
    var driverName by remember(existingDelivery) { mutableStateOf(existingDelivery.driverName) }
    var vehicleNote by remember(existingDelivery) { mutableStateOf(existingDelivery.vehicleNote) }
    var courierName by remember(existingDelivery) { mutableStateOf(existingDelivery.courierName) }
    var courierBranch by remember(existingDelivery) { mutableStateOf(existingDelivery.courierBranch) }
    var courierSlipNo by remember(existingDelivery) { mutableStateOf(existingDelivery.courierSlipNo) }
    var conditionEnabled by remember(existingDelivery) { mutableStateOf(existingDelivery.conditionEnabled) }
    var conditionAmountText by remember(existingDelivery) {
        val initCond = if (existingDelivery.conditionAmount > 0.0) existingDelivery.conditionAmount else existingDelivery.codAmount
        mutableStateOf(DateKeyUtils.formatQty(initCond))
    }
    var codAmountText by remember(existingDelivery) {
        mutableStateOf(DateKeyUtils.formatQty(existingDelivery.codAmount))
    }
    var deliveryFeeText by remember(existingDelivery) {
        mutableStateOf(DateKeyUtils.formatQty(existingDelivery.deliveryFee))
    }
    var notes by remember(existingDelivery) { mutableStateOf(existingDelivery.notes) }
    var status by remember(existingDelivery) { mutableStateOf(existingDelivery.deliveryStatus) }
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
                text = "Update Delivery Details",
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

            DeliveryMediaDetailsSection(
                deliveryMedia = deliveryMedia,
                onMediaChange = { deliveryMedia = it },
                driverName = driverName,
                onDriverNameChange = { driverName = it.take(60) },
                vehicleNote = vehicleNote,
                onVehicleNoteChange = { vehicleNote = it.take(60) },
                courierName = courierName,
                onCourierNameChange = { courierName = it.take(80) },
                courierBranch = courierBranch,
                onCourierBranchChange = { courierBranch = it.take(80) },
                courierSlipNo = courierSlipNo,
                onCourierSlipNoChange = { courierSlipNo = it.take(60) },
                conditionEnabled = conditionEnabled,
                onConditionEnabledChange = { conditionEnabled = it },
                conditionAmountText = conditionAmountText,
                onConditionAmountChange = { conditionAmountText = it },
                codAmountText = codAmountText,
                onCodAmountChange = { codAmountText = it },
                deliveryFeeText = deliveryFeeText,
                onDeliveryFeeChange = { deliveryFeeText = it }
            )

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

            if (!displayedError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delivery_error_banner")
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
                        val cod = DateKeyUtils.parseNumber(codAmountText) ?: 0.0
                        val condAmt = if (conditionEnabled) (DateKeyUtils.parseNumber(conditionAmountText) ?: -1.0) else 0.0
                        val fee = DateKeyUtils.parseNumber(deliveryFeeText) ?: 0.0
                        when {
                            customerName.isBlank() -> validationError = "Please enter recipient name."
                            itemsSummary.isBlank() -> validationError = "Please enter items summary."
                            deliveryMedia == DeliveryMedia.COURIER && courierName.isBlank() ->
                                validationError = "Please enter Courier Name."
                            conditionEnabled && condAmt <= 0.0 ->
                                validationError = "Please enter Condition Amount greater than 0."
                            cod < 0.0 || fee < 0.0 -> validationError = "Amounts cannot be negative."
                            else -> {
                                validationError = null
                                onSave(
                                    customerName,
                                    customerPhone,
                                    deliveryAddress,
                                    itemsSummary,
                                    deliveryMedia,
                                    driverName,
                                    vehicleNote,
                                    courierName,
                                    courierBranch,
                                    courierSlipNo,
                                    conditionEnabled,
                                    condAmt.coerceAtLeast(0.0),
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

@Composable
private fun DeliveryMediaDetailsSection(
    deliveryMedia: DeliveryMedia,
    onMediaChange: (DeliveryMedia) -> Unit,
    driverName: String,
    onDriverNameChange: (String) -> Unit,
    vehicleNote: String,
    onVehicleNoteChange: (String) -> Unit,
    courierName: String,
    onCourierNameChange: (String) -> Unit,
    courierBranch: String,
    onCourierBranchChange: (String) -> Unit,
    courierSlipNo: String,
    onCourierSlipNoChange: (String) -> Unit,
    conditionEnabled: Boolean,
    onConditionEnabledChange: (Boolean) -> Unit,
    conditionAmountText: String,
    onConditionAmountChange: (String) -> Unit,
    codAmountText: String,
    onCodAmountChange: (String) -> Unit,
    deliveryFeeText: String,
    onDeliveryFeeChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Delivery Media", style = MaterialTheme.typography.labelLarge)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            DeliveryMedia.entries.forEach { media ->
                FilterChip(
                    selected = deliveryMedia == media,
                    onClick = { onMediaChange(media) },
                    label = { Text(media.label) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("delivery_media_${media.name.lowercase()}")
                )
            }
        }

        if (deliveryMedia == DeliveryMedia.RIDER) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = driverName,
                    onValueChange = onDriverNameChange,
                    label = { Text("Driver / Rider Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = vehicleNote,
                    onValueChange = onVehicleNoteChange,
                    label = { Text("Vehicle / Contact") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Courier Details", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        COURIER_PRESETS.forEach { preset ->
                            FilterChip(
                                selected = courierName.equals(preset, ignoreCase = true),
                                onClick = { onCourierNameChange(preset) },
                                label = { Text(preset) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = courierName,
                        onValueChange = onCourierNameChange,
                        label = { Text("Courier Name *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("courier_name_input")
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = courierBranch,
                            onValueChange = onCourierBranchChange,
                            label = { Text("Branch") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("courier_branch_input")
                        )
                        OutlinedTextField(
                            value = courierSlipNo,
                            onValueChange = onCourierSlipNoChange,
                            label = { Text("Slip / CN No") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("courier_slip_input")
                        )
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = codAmountText,
                onValueChange = onCodAmountChange,
                label = { Text("COD Amount (৳)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = deliveryFeeText,
                onValueChange = onDeliveryFeeChange,
                label = { Text(if (deliveryMedia == DeliveryMedia.COURIER) "Courier Charge (৳)" else "Delivery Fee (৳)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
        }

        // Condition / Payment Option
        Text("Condition Option", style = MaterialTheme.typography.labelLarge)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = !conditionEnabled,
                onClick = { onConditionEnabledChange(false) },
                label = { Text("Normal / No Condition") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = conditionEnabled,
                onClick = { onConditionEnabledChange(true) },
                label = { Text("Condition") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("delivery_condition_chip")
            )
        }

        if (conditionEnabled) {
            OutlinedTextField(
                value = conditionAmountText,
                onValueChange = onConditionAmountChange,
                label = { Text("Condition Amount (৳) *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("delivery_condition_amount_input")
            )
        }
    }
}
