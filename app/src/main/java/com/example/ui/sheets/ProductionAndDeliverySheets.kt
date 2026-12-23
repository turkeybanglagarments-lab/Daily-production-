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
import com.example.data.model.DeliveryLineItem
import com.example.data.model.DeliveryMedia
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.ItemCatalogUtils
import com.example.data.model.ProductionBatch
import com.example.data.model.ProductionLineItem
import com.example.data.model.ProductionPriceCalculator
import com.example.data.model.ProductionRunEntry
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
    existingDeliveries: List<DeliveryRecord> = emptyList(),
    activeDateKey: String = DateKeyUtils.todayKey(),
    prevDueSummary: CustomerProductionDueSummary? = null,
    savedItems: List<SavedItem> = emptyList(),
    defaultDateKey: String,
    isSaving: Boolean,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onOpenLogRun: (() -> Unit)? = null,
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

            if (existingBatch != null && (existingBatch.customerName.isNotBlank() || existingBatch.urgentDelivery || existingBatch.deliveryDeadlineSummary.isNotBlank() || existingBatch.deliveredQty > 0.0 || existingBatch.productionRuns.isNotEmpty())) {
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
                        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                        val sortedDelivs = existingDeliveries.sortedWith(
                            compareBy<DeliveryRecord> { it.dispatchNumber }.thenBy { it.dateKey }
                        )
                        val todayProdVal = existingBatch.producedQtyOnDate(activeDateKey)
                        Text(
                            text = "Total Order: ${DateKeyUtils.formatQty(existingBatch.targetQty)} • Today Prod: ${DateKeyUtils.formatQty(todayProdVal)} • Prev Deliv: ${DateKeyUtils.formatQty(existingBatch.deliveredQty)} • Due: ${DateKeyUtils.formatQty(existingBatch.orderRemainingDueQty)} ${existingBatch.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = NeonCyan
                        )
                        if (sortedDelivs.isNotEmpty()) {
                            val datesSummary = sortedDelivs.joinToString(", ") { d ->
                                val q = if (d.totalDispatchedQty > 0.0) d.totalDispatchedQty else d.items.sumOf { it.qty }
                                "${DateKeyUtils.formatDisplay(d.dateKey)}: ${DateKeyUtils.formatQty(q)}"
                            }
                            Text(
                                text = "Prev Deliveries: $datesSummary",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = NeonEmerald
                            )
                        }
                        if (existingBatch.deliveredQty > 0.0 || existingBatch.isSubmittedToDelivery || existingBatch.productionRuns.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Runs: ${existingBatch.productionRuns.size} • Dispatched: ${DateKeyUtils.formatQty(existingBatch.deliveredQty)} ${existingBatch.unit} (${existingBatch.deliveryCount}x) • Ready: ${DateKeyUtils.formatQty(existingBatch.readyToDeliverQty)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                                if (onOpenLogRun != null) {
                                    TextButton(
                                        onClick = onOpenLogRun,
                                        modifier = Modifier.testTag("editor_open_log_run_button")
                                    ) {
                                        Text("+ Add Run")
                                    }
                                }
                            }
                        } else if (onOpenLogRun != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = onOpenLogRun,
                                    modifier = Modifier.testTag("editor_open_log_run_button")
                                ) {
                                    Text("+ Log Today's Run")
                                }
                            }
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
                                    val itemTodayProd = existingBatch?.producedQtyForItemOnDate(item.itemName, activeDateKey) ?: 0.0
                                    Text(
                                        text = "Order: ${DateKeyUtils.formatQty(item.targetQty)} • Today: ${DateKeyUtils.formatQty(itemTodayProd)} • Deliv: ${DateKeyUtils.formatQty(item.deliveredQty)} • Due: ${DateKeyUtils.formatQty(item.orderRemainingDueQty)} ${item.unit}" +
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
                            text = when {
                                existingBatch.readyToDeliverQty > 0.0 -> "Dispatch Ready"
                                existingBatch.isSubmittedToDelivery -> "Update Delivery"
                                else -> "Submit to Delivery"
                            },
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
fun LogProductionRunSheet(
    batch: ProductionBatch,
    existingDeliveries: List<DeliveryRecord> = emptyList(),
    defaultDateKey: String,
    isSaving: Boolean,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onSaveRun: (
        runDate: String,
        runLines: List<ProductionRunEntry>,
        shiftOrLine: String,
        supervisor: String,
        notes: String,
        dispatchAfterSave: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var runDate by remember(batch, defaultDateKey) {
        mutableStateOf(DateKeyUtils.normalizeDateKey(defaultDateKey) ?: DateKeyUtils.todayKey())
    }
    var showDatePicker by remember { mutableStateOf(false) }

    val itemRunTexts = remember(batch) {
        mutableStateListOf<String>().apply {
            batch.items.forEach { line ->
                val rem = line.remainingToProduceQty
                add(if (rem > 0.0) DateKeyUtils.formatQty(rem) else "0")
            }
        }
    }
    var singleRunQtyText by remember(batch) {
        val rem = (batch.targetQty - batch.producedQty).coerceAtLeast(0.0)
        mutableStateOf(if (rem > 0.0) DateKeyUtils.formatQty(rem) else "0")
    }
    var shiftOrLine by remember(batch) { mutableStateOf(batch.shiftOrLine) }
    var supervisor by remember(batch) { mutableStateOf(batch.supervisor) }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    val displayedError = validationError?.takeIf { it.isNotBlank() } ?: saveError?.takeIf { it.isNotBlank() }

    val runQtyThisRound = if (batch.items.isNotEmpty()) {
        batch.items.indices.sumOf { idx ->
            (DateKeyUtils.parseNumber(itemRunTexts.getOrNull(idx) ?: "") ?: 0.0).coerceAtLeast(0.0)
        }
    } else {
        (DateKeyUtils.parseNumber(singleRunQtyText) ?: 0.0).coerceAtLeast(0.0)
    }
    val projectedProduced = batch.producedQty + runQtyThisRound
    val projectedReady = (projectedProduced - batch.deliveredQty).coerceAtLeast(0.0)

    fun fillRemainingFraction(fraction: Float) {
        if (batch.items.isNotEmpty()) {
            batch.items.forEachIndexed { idx, line ->
                val q = (line.remainingToProduceQty * fraction).coerceAtLeast(0.0)
                if (idx < itemRunTexts.size) {
                    itemRunTexts[idx] = DateKeyUtils.formatQty(q)
                }
            }
        } else {
            val rem = (batch.targetQty - batch.producedQty).coerceAtLeast(0.0)
            singleRunQtyText = DateKeyUtils.formatQty((rem * fraction).coerceAtLeast(0.0))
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
            val sortedDelivs = remember(existingDeliveries) {
                existingDeliveries.sortedWith(
                    compareBy<DeliveryRecord> { it.dispatchNumber }.thenBy { it.dateKey }
                )
            }
            val alreadyProducedOnRunDate = remember(batch, runDate) {
                batch.producedQtyOnDate(runDate)
            }

            Text(
                text = "Log Production Run #${batch.productionRuns.size + 1}",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "${batch.productName}${if (batch.customerName.isNotBlank()) " • ${batch.customerName}" else ""}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Same-Invoice Order, Previous Deliveries (Qty & Date), Due & Already Produced on Run Date
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Total Order: ${DateKeyUtils.formatQty(batch.targetQty)} ${batch.unit}",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFamily
                        )
                        Text(
                            text = "Order Due: ${DateKeyUtils.formatQty(batch.orderRemainingDueQty)} ${batch.unit}",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFamily,
                            color = if (batch.orderRemainingDueQty > 0.0) PrestigeGold else NeonEmerald
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Prev Delivered: ${DateKeyUtils.formatQty(batch.deliveredQty)} ${batch.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = NeonEmerald
                        )
                        Text(
                            text = "Prod on ${DateKeyUtils.formatDisplay(runDate)}: ${DateKeyUtils.formatQty(alreadyProducedOnRunDate)} ${batch.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = NeonCyan
                        )
                    }
                    if (sortedDelivs.isNotEmpty()) {
                        val timeline = sortedDelivs.joinToString(", ") { d ->
                            val q = if (d.totalDispatchedQty > 0.0) d.totalDispatchedQty else d.items.sumOf { it.qty }
                            "${DateKeyUtils.formatDisplay(d.dateKey)}: ${DateKeyUtils.formatQty(q)} ${batch.unit}"
                        }
                        Text(
                            text = "Delivery Dates: $timeline",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = runDate,
                onValueChange = { runDate = it.take(10) },
                label = { Text("Production Date (YYYY-MM-DD) *") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = "Pick run date"
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("log_run_date_input")
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                FilterChip(
                    selected = false,
                    onClick = { fillRemainingFraction(1f) },
                    label = { Text("All Remaining") }
                )
                FilterChip(
                    selected = false,
                    onClick = { fillRemainingFraction(0.5f) },
                    label = { Text("50% Remaining") }
                )
                FilterChip(
                    selected = false,
                    onClick = { fillRemainingFraction(0.25f) },
                    label = { Text("25%") }
                )
                FilterChip(
                    selected = false,
                    onClick = { fillRemainingFraction(0f) },
                    label = { Text("Clear") }
                )
            }

            if (batch.items.isNotEmpty()) {
                Text("Produced Qty for This Run", style = MaterialTheme.typography.labelLarge)
                batch.items.forEachIndexed { idx, line ->
                    val metaParts = listOfNotNull(
                        line.itemSize.takeIf { it.isNotBlank() },
                        line.brandType.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    val metaSuffix = if (metaParts.isNotBlank()) " ($metaParts)" else ""
                    val itemOnDate = batch.producedQtyForItemOnDate(line.itemName, runDate)
                    val itemDelivTimeline = sortedDelivs.mapNotNull { deliv ->
                        val matched = deliv.items
                            .filter { it.itemName.trim().equals(line.itemName.trim(), ignoreCase = true) }
                            .sumOf { it.qty }
                        val q = when {
                            matched > 0.0 -> matched
                            deliv.items.isEmpty() && batch.items.size == 1 && deliv.totalDispatchedQty > 0.0 ->
                                deliv.totalDispatchedQty
                            else -> 0.0
                        }
                        if (q > 0.0) "${DateKeyUtils.formatDisplay(deliv.dateKey)}: ${DateKeyUtils.formatQty(q)}" else null
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1.35f)) {
                            Text(
                                text = "${idx + 1}. ${line.itemName}$metaSuffix",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Order ${DateKeyUtils.formatQty(line.targetQty)} • Due ${DateKeyUtils.formatQty(line.orderRemainingDueQty)} • Unprod ${DateKeyUtils.formatQty(line.remainingToProduceQty)} ${line.unit}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = PrestigeGold
                            )
                            Text(
                                text = "Total Prod ${DateKeyUtils.formatQty(line.producedQty)} • On ${DateKeyUtils.formatDisplay(runDate)}: ${DateKeyUtils.formatQty(itemOnDate)} ${line.unit}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = NeonCyan
                            )
                            if (line.deliveredQty > 0.0 || itemDelivTimeline.isNotEmpty()) {
                                val datesPart = if (itemDelivTimeline.isNotEmpty()) " (${itemDelivTimeline.joinToString(", ")})" else ""
                                Text(
                                    text = "Prev Deliv: ${DateKeyUtils.formatQty(line.deliveredQty)} ${line.unit}$datesPart",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonEmerald
                                )
                            }
                        }
                        OutlinedTextField(
                            value = itemRunTexts.getOrElse(idx) { "0" },
                            onValueChange = { if (idx < itemRunTexts.size) itemRunTexts[idx] = it },
                            label = { Text("+Prod (${line.unit})") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(0.9f)
                                .testTag("log_run_item_qty_$idx")
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = singleRunQtyText,
                    onValueChange = { singleRunQtyText = it },
                    label = { Text("Add Produced Qty (${batch.unit}) *") },
                    supportingText = {
                        val remProd = (batch.targetQty - batch.producedQty).coerceAtLeast(0.0)
                        Text("Order: ${DateKeyUtils.formatQty(batch.targetQty)} • Prev Deliv: ${DateKeyUtils.formatQty(batch.deliveredQty)} • Order Due: ${DateKeyUtils.formatQty(batch.orderRemainingDueQty)} • Unproduced: ${DateKeyUtils.formatQty(remProd)}")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("log_run_single_qty_input")
                )
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = NeonCyan.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("This Run Qty", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "+${DateKeyUtils.formatQty(runQtyThisRound)} ${batch.unit}",
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Total Produced: ${DateKeyUtils.formatQty(projectedProduced)} / ${DateKeyUtils.formatQty(batch.targetQty)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily
                        )
                        Text(
                            text = "Ready to Dispatch: ${DateKeyUtils.formatQty(projectedReady)} ${batch.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = NeonEmerald
                        )
                    }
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

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(200) },
                label = { Text("Run Notes (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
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

            fun validateAndSubmit(dispatchAfterSave: Boolean) {
                val normalizedDate = DateKeyUtils.normalizeDateKey(runDate)
                if (normalizedDate == null) {
                    validationError = "Date must match YYYY-MM-DD."
                    return
                }
                val entries = if (batch.items.isNotEmpty()) {
                    batch.items.mapIndexedNotNull { idx, line ->
                        val q = DateKeyUtils.parseNumber(itemRunTexts.getOrNull(idx) ?: "") ?: -1.0
                        if (q < 0.0) {
                            validationError = "Enter a valid quantity for ${line.itemName}."
                            return
                        }
                        if (q > 0.0) {
                            ProductionRunEntry(
                                runDate = normalizedDate,
                                itemName = line.itemName,
                                itemSize = line.itemSize,
                                brandType = line.brandType,
                                qty = q,
                                unit = line.unit,
                                shiftOrLine = shiftOrLine,
                                supervisor = supervisor,
                                notes = notes
                            )
                        } else null
                    }
                } else {
                    val q = DateKeyUtils.parseNumber(singleRunQtyText) ?: -1.0
                    if (q <= 0.0 || q > 1_000_000.0) {
                        validationError = "Enter a run quantity greater than 0."
                        return
                    }
                    listOf(
                        ProductionRunEntry(
                            runDate = normalizedDate,
                            itemName = batch.productName,
                            qty = q,
                            unit = batch.unit,
                            shiftOrLine = shiftOrLine,
                            supervisor = supervisor,
                            notes = notes
                        )
                    )
                }
                if (entries.isEmpty()) {
                    validationError = "Enter at least one quantity greater than 0."
                    return
                }
                validationError = null
                onSaveRun(normalizedDate, entries, shiftOrLine, supervisor, notes, dispatchAfterSave)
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
                    enabled = !isSaving && runQtyThisRound > 0.0,
                    onClick = { validateAndSubmit(false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_production_run_button")
                ) {
                    Text("Save Run")
                }
                Button(
                    enabled = !isSaving && runQtyThisRound > 0.0,
                    onClick = { validateAndSubmit(true) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("save_and_dispatch_run_button")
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
                    Text("Save & Dispatch", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toUtcMillis(runDate)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            runDate = DateKeyUtils.fromUtcMillis(millis)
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
    existingDeliveries: List<DeliveryRecord> = emptyList(),
    orderRemainingDue: Double? = null,
    savedCustomers: List<CustomerProfile>,
    isSaving: Boolean,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onSubmit: (
        dispatchDateKey: String,
        dispatchedQty: Double,
        dispatchedItems: List<DeliveryLineItem>,
        targetDeliveryId: String?,
        producedQtyOverride: Double?,
        updatedProductionItems: List<ProductionLineItem>?,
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
        conditionReceived: Boolean,
        conditionReceivedDate: String,
        deliveryAmount: Double,
        codAmount: Double,
        deliveryFee: Double,
        notes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sortedDispatches = remember(existingDeliveries) {
        existingDeliveries.sortedWith(
            compareBy<DeliveryRecord> { it.dispatchNumber }
                .thenBy { it.dateKey }
                .thenBy { it.id }
        )
    }

    var selectedTargetDeliveryId by remember(batch.id) { mutableStateOf<String?>(null) }
    val selectedExistingDeliv = sortedDispatches.firstOrNull { it.id == selectedTargetDeliveryId }
    val nextDispatchNumber = (sortedDispatches.maxOfOrNull { it.dispatchNumber } ?: sortedDispatches.size) + 1

    var dispatchDateKey by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.dateKey ?: DateKeyUtils.todayKey())
    }
    var showDispatchDatePicker by remember { mutableStateOf(false) }

    val itemQtyTexts = remember(batch.id, selectedTargetDeliveryId) {
        mutableStateListOf<String>().apply {
            if (selectedExistingDeliv != null && selectedExistingDeliv.items.isNotEmpty()) {
                val byName = selectedExistingDeliv.items.associateBy { it.itemName.trim().lowercase() }
                batch.items.forEachIndexed { idx, line ->
                    val prev = byName[line.itemName.trim().lowercase()] ?: selectedExistingDeliv.items.getOrNull(idx)
                    add(DateKeyUtils.formatQty(prev?.qty ?: 0.0))
                }
            } else {
                batch.items.forEach { line ->
                    val initial = when {
                        line.readyToDeliverQty > 0.0 -> line.readyToDeliverQty
                        line.remainingToProduceQty > 0.0 -> line.remainingToProduceQty
                        else -> 0.0
                    }
                    add(DateKeyUtils.formatQty(initial))
                }
            }
        }
    }
    var singleDispatchText by remember(batch.id, selectedTargetDeliveryId) {
        val initial = if (selectedExistingDeliv != null) {
            selectedExistingDeliv.totalDispatchedQty.takeIf { it > 0.0 } ?: batch.producedQty
        } else {
            when {
                batch.readyToDeliverQty > 0.0 -> batch.readyToDeliverQty
                (batch.targetQty - batch.deliveredQty) > 0.0 -> (batch.targetQty - batch.deliveredQty).coerceAtLeast(0.0)
                else -> batch.targetQty
            }
        }
        mutableStateOf(DateKeyUtils.formatQty(initial))
    }

    val dispatchLineItems = if (batch.items.isNotEmpty()) {
        batch.items.mapIndexed { idx, line ->
            val q = DateKeyUtils.parseNumber(itemQtyTexts.getOrNull(idx) ?: "")?.coerceAtLeast(0.0) ?: 0.0
            DeliveryLineItem(
                itemName = line.itemName,
                itemSize = line.itemSize,
                brandType = line.brandType,
                qty = q,
                unit = line.unit,
                unitPrice = line.unitPrice
            )
        }
    } else emptyList()

    val currentDispatchTotal = if (dispatchLineItems.isNotEmpty()) {
        dispatchLineItems.sumOf { it.qty }
    } else {
        (DateKeyUtils.parseNumber(singleDispatchText) ?: 0.0).coerceAtLeast(0.0)
    }

    val priorDeliveredValue = sortedDispatches
        .filter { it.id != selectedTargetDeliveryId }
        .sumOf { it.effectiveDeliveryAmount }
    val liveBreakdown = ProductionPriceCalculator.calculateDispatch(
        batch = batch,
        dispatchQty = currentDispatchTotal,
        dispatchItems = dispatchLineItems,
        alreadyDeliveredValue = priorDeliveredValue,
        orderRemainingDue = orderRemainingDue
    )

    var customerName by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.customerName?.ifBlank { batch.customerName } ?: batch.customerName)
    }
    var customerPhone by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.customerPhone?.ifBlank { batch.customerPhone } ?: batch.customerPhone)
    }
    var deliveryAddress by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.deliveryAddress?.ifBlank { batch.deliveryAddress } ?: batch.deliveryAddress)
    }
    var deliveryMedia by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.mediaType ?: DeliveryMedia.RIDER)
    }
    var driverName by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.driverName ?: "")
    }
    var vehicleNote by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.vehicleNote ?: "")
    }
    var courierName by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.courierName ?: "")
    }
    var courierBranch by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.courierBranch ?: "")
    }
    var courierSlipNo by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.courierSlipNo ?: "")
    }
    var conditionEnabled by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.conditionEnabled ?: false)
    }
    var conditionManualOverride by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv != null && selectedExistingDeliv.conditionEnabled)
    }
    var conditionAmountText by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(
            DateKeyUtils.formatQty(
                selectedExistingDeliv?.conditionAmount?.takeIf { it > 0.0 } ?: liveBreakdown.payableCod
            )
        )
    }
    var conditionReceived by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.conditionReceived ?: false)
    }
    var conditionReceivedDate by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(
            selectedExistingDeliv?.conditionReceivedDate?.ifBlank { DateKeyUtils.todayKey() }
                ?: DateKeyUtils.todayKey()
        )
    }
    var codManualOverride by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv != null)
    }
    var codAmountText by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(
            DateKeyUtils.formatQty(
                selectedExistingDeliv?.codAmount ?: liveBreakdown.payableCod
            )
        )
    }
    var deliveryFeeText by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(DateKeyUtils.formatQty(selectedExistingDeliv?.deliveryFee ?: 0.0))
    }
    var notes by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.notes ?: batch.rawMaterialNotes)
    }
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
                text = if (selectedExistingDeliv != null) {
                    "Update Dispatch #${selectedExistingDeliv.dispatchNumber}"
                } else {
                    "New Delivery Dispatch #$nextDispatchNumber"
                },
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Order: ${DateKeyUtils.formatQty(batch.targetQty)} • Produced: ${DateKeyUtils.formatQty(batch.producedQty)} • Prev Deliv: ${DateKeyUtils.formatQty(batch.deliveredQty)} • Due: ${DateKeyUtils.formatQty(batch.orderRemainingDueQty)} ${batch.unit}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (sortedDispatches.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Dispatch Round (${sortedDispatches.size} Previous)",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            FilterChip(
                                selected = selectedTargetDeliveryId == null,
                                onClick = { selectedTargetDeliveryId = null },
                                label = { Text("+ New Dispatch (#$nextDispatchNumber)") },
                                modifier = Modifier.testTag("dispatch_mode_new_chip")
                            )
                            sortedDispatches.forEach { prevDeliv ->
                                FilterChip(
                                    selected = selectedTargetDeliveryId == prevDeliv.id,
                                    onClick = { selectedTargetDeliveryId = prevDeliv.id },
                                    label = {
                                        val qTxt = if (prevDeliv.totalDispatchedQty > 0.0) {
                                            " (${DateKeyUtils.formatQty(prevDeliv.totalDispatchedQty)})"
                                        } else ""
                                        Text("Edit #${prevDeliv.dispatchNumber}$qTxt")
                                    }
                                )
                            }
                        }
                        sortedDispatches.forEach { prevDeliv ->
                            Text(
                                text = "#${prevDeliv.dispatchNumber} • ${prevDeliv.dateKey} • ${prevDeliv.itemsSummary} • ${prevDeliv.deliveryStatus.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = dispatchDateKey,
                onValueChange = { dispatchDateKey = it.take(10) },
                label = { Text("Dispatch Date (YYYY-MM-DD) *") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { showDispatchDatePicker = true }) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = "Pick dispatch date"
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_delivery_date_input")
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
                Text("Dispatch Quantity per Item", style = MaterialTheme.typography.labelLarge)
                batch.items.forEachIndexed { index, item ->
                    val itemDisp = DateKeyUtils.parseNumber(itemQtyTexts.getOrNull(index) ?: "")?.coerceAtLeast(0.0) ?: 0.0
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
                                text = "Order ${DateKeyUtils.formatQty(item.targetQty)} • Prev Deliv ${DateKeyUtils.formatQty(item.deliveredQty)} • Due ${DateKeyUtils.formatQty(item.orderRemainingDueQty)} • Ready ${DateKeyUtils.formatQty(item.readyToDeliverQty)}" +
                                    if (item.unitPrice > 0.0) " • ${DateKeyUtils.formatCurrency(itemDisp * item.unitPrice)}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedTextField(
                            value = itemQtyTexts.getOrElse(index) { "0" },
                            onValueChange = { if (index < itemQtyTexts.size) itemQtyTexts[index] = it },
                            label = { Text("Dispatch (${item.unit})") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dispatch_item_qty_$index")
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = singleDispatchText,
                    onValueChange = { singleDispatchText = it },
                    label = { Text("Dispatch Quantity (${batch.unit}) *") },
                    supportingText = {
                        Text("Target: ${DateKeyUtils.formatQty(batch.targetQty)} • Prod: ${DateKeyUtils.formatQty(batch.producedQty)} • Prev Deliv: ${DateKeyUtils.formatQty(batch.deliveredQty)}")
                    },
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
                        Text("This Dispatch Amount", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = DateKeyUtils.formatCurrency(liveBreakdown.producedValue),
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = PrestigeGold
                        )
                    }
                    if (liveBreakdown.advancePaid > 0.0 || priorDeliveredValue > 0.0) {
                        Text(
                            text = "Advance Paid: ${DateKeyUtils.formatCurrency(liveBreakdown.advancePaid)} • Prior Dispatched: ${DateKeyUtils.formatCurrency(priorDeliveredValue)} • Payable COD: ${DateKeyUtils.formatCurrency(liveBreakdown.payableCod)}",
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
                onConditionEnabledChange = { enabled ->
                    conditionEnabled = enabled
                    if (!enabled) {
                        conditionReceived = false
                    }
                },
                conditionAmountText = displayedConditionText,
                onConditionAmountChange = {
                    conditionManualOverride = true
                    conditionAmountText = it
                },
                conditionReceived = conditionReceived,
                onConditionReceivedChange = { rec ->
                    conditionReceived = rec
                    if (rec && conditionReceivedDate.isBlank()) {
                        conditionReceivedDate = DateKeyUtils.todayKey()
                    }
                },
                conditionReceivedDate = conditionReceivedDate,
                onConditionReceivedDateChange = { conditionReceivedDate = it.take(10) },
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
                        val normalizedDispatchDate = DateKeyUtils.normalizeDateKey(dispatchDateKey)
                        val parsedItems = if (batch.items.isNotEmpty()) {
                            batch.items.mapIndexed { idx, line ->
                                val qty = DateKeyUtils.parseNumber(itemQtyTexts.getOrNull(idx) ?: "") ?: -1.0
                                if (qty < 0.0) {
                                    validationError = "Enter valid dispatch quantity for ${line.itemName}."
                                    return@Button
                                }
                                DeliveryLineItem(
                                    itemName = line.itemName,
                                    itemSize = line.itemSize,
                                    brandType = line.brandType,
                                    qty = qty,
                                    unit = line.unit,
                                    unitPrice = line.unitPrice
                                )
                            }
                        } else emptyList()

                        val totalDispatched = if (parsedItems.isNotEmpty()) {
                            parsedItems.sumOf { it.qty }
                        } else {
                            DateKeyUtils.parseNumber(singleDispatchText) ?: -1.0
                        }

                        val breakdown = ProductionPriceCalculator.calculateDispatch(
                            batch = batch,
                            dispatchQty = totalDispatched,
                            dispatchItems = parsedItems,
                            alreadyDeliveredValue = priorDeliveredValue,
                            orderRemainingDue = orderRemainingDue
                        )
                        val cod = (if (codManualOverride) DateKeyUtils.parseNumber(codAmountText) else breakdown.payableCod) ?: 0.0
                        val condAmt = if (conditionEnabled) {
                            (if (conditionManualOverride) DateKeyUtils.parseNumber(conditionAmountText) else breakdown.payableCod) ?: -1.0
                        } else {
                            0.0
                        }
                        val fee = DateKeyUtils.parseNumber(deliveryFeeText) ?: 0.0

                        val normalizedCondReceivedDate = if (conditionEnabled && conditionReceived) {
                            DateKeyUtils.normalizeDateKey(conditionReceivedDate)
                        } else {
                            ""
                        }

                        when {
                            normalizedDispatchDate == null ->
                                validationError = "Dispatch date must match YYYY-MM-DD."
                            totalDispatched <= 0.0 || totalDispatched > 1_000_000.0 ->
                                validationError = "Dispatch quantity must be greater than 0."
                            customerName.isBlank() ->
                                validationError = "Customer / Recipient name is required for delivery."
                            (deliveryMedia == DeliveryMedia.COURIER || conditionEnabled) && courierName.isBlank() ->
                                validationError = "Please enter Courier Name."
                            conditionEnabled && condAmt <= 0.0 ->
                                validationError = "Please enter Condition Amount greater than 0."
                            conditionEnabled && conditionReceived && normalizedCondReceivedDate == null ->
                                validationError = "Condition received date must match YYYY-MM-DD."
                            cod < 0.0 || fee < 0.0 ->
                                validationError = "Amounts cannot be negative."
                            else -> {
                                validationError = null
                                onSubmit(
                                    normalizedDispatchDate,
                                    totalDispatched,
                                    parsedItems.filter { it.qty > 0.0 },
                                    selectedTargetDeliveryId,
                                    null,
                                    null,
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
                                    conditionEnabled && conditionReceived,
                                    normalizedCondReceivedDate.orEmpty(),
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
                    Text(
                        if (selectedExistingDeliv != null) {
                            "Update Dispatch #${selectedExistingDeliv.dispatchNumber}"
                        } else {
                            "Create Dispatch #$nextDispatchNumber"
                        }
                    )
                }
            }
        }
    }

    if (showDispatchDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toUtcMillis(dispatchDateKey)
        )
        DatePickerDialog(
            onDismissRequest = { showDispatchDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            dispatchDateKey = DateKeyUtils.fromUtcMillis(millis)
                        }
                        showDispatchDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDispatchDatePicker = false }) {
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
        conditionReceived: Boolean,
        conditionReceivedDate: String,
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
    var conditionReceived by remember(existingDelivery) { mutableStateOf(existingDelivery.conditionReceived) }
    var conditionReceivedDate by remember(existingDelivery) {
        mutableStateOf(
            existingDelivery.conditionReceivedDate.ifBlank { DateKeyUtils.todayKey() }
        )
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
                onConditionEnabledChange = { enabled ->
                    conditionEnabled = enabled
                    if (!enabled) {
                        conditionReceived = false
                    }
                },
                conditionAmountText = conditionAmountText,
                onConditionAmountChange = { conditionAmountText = it },
                conditionReceived = conditionReceived,
                onConditionReceivedChange = { rec ->
                    conditionReceived = rec
                    if (rec && conditionReceivedDate.isBlank()) {
                        conditionReceivedDate = DateKeyUtils.todayKey()
                    }
                },
                conditionReceivedDate = conditionReceivedDate,
                onConditionReceivedDateChange = { conditionReceivedDate = it.take(10) },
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
                        val normalizedCondReceivedDate = if (conditionEnabled && conditionReceived) {
                            DateKeyUtils.normalizeDateKey(conditionReceivedDate)
                        } else {
                            ""
                        }
                        when {
                            customerName.isBlank() -> validationError = "Please enter recipient name."
                            itemsSummary.isBlank() -> validationError = "Please enter items summary."
                            (deliveryMedia == DeliveryMedia.COURIER || conditionEnabled) && courierName.isBlank() ->
                                validationError = "Please enter Courier Name."
                            conditionEnabled && condAmt <= 0.0 ->
                                validationError = "Please enter Condition Amount greater than 0."
                            conditionEnabled && conditionReceived && normalizedCondReceivedDate == null ->
                                validationError = "Condition received date must match YYYY-MM-DD."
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
                                    conditionEnabled && conditionReceived,
                                    normalizedCondReceivedDate.orEmpty(),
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

@OptIn(ExperimentalMaterial3Api::class)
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
    conditionReceived: Boolean,
    onConditionReceivedChange: (Boolean) -> Unit,
    conditionReceivedDate: String,
    onConditionReceivedDateChange: (String) -> Unit,
    codAmountText: String,
    onCodAmountChange: (String) -> Unit,
    deliveryFeeText: String,
    onDeliveryFeeChange: (String) -> Unit
) {
    var showCondReceivedDatePicker by remember { mutableStateOf(false) }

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
        } else if (!conditionEnabled) {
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
                            label = { Text("Challan / Invoice No") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("courier_slip_input")
                        )
                    }
                }
            }
        } else {
            Text(
                text = "Courier Name, Branch & Challan/Invoice No are managed in the Condition section below.",
                style = MaterialTheme.typography.bodySmall,
                color = NeonCyan
            )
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
                label = { Text(if (deliveryMedia == DeliveryMedia.COURIER || conditionEnabled) "Courier Charge (৳)" else "Delivery Fee (৳)") },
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
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = PrestigeGold.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Condition Courier & Challan Details",
                        style = MaterialTheme.typography.labelLarge,
                        color = PrestigeGold
                    )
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
                        label = { Text("Condition Courier Name *") },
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
                            label = { Text("Courier Branch") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("courier_branch_input")
                        )
                        OutlinedTextField(
                            value = courierSlipNo,
                            onValueChange = onCourierSlipNoChange,
                            label = { Text("Challan / Invoice No") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("courier_slip_input")
                        )
                    }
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
                    Text(
                        text = "Condition Money Status",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = !conditionReceived,
                            onClick = { onConditionReceivedChange(false) },
                            label = { Text("Pending") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("condition_pending_chip")
                        )
                        FilterChip(
                            selected = conditionReceived,
                            onClick = { onConditionReceivedChange(true) },
                            label = { Text("Money Received") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("condition_received_chip")
                        )
                    }
                    if (conditionReceived) {
                        OutlinedTextField(
                            value = conditionReceivedDate,
                            onValueChange = onConditionReceivedDateChange,
                            label = { Text("Condition Received Date (YYYY-MM-DD) *") },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(onClick = { showCondReceivedDatePicker = true }) {
                                    Icon(
                                        imageVector = Icons.Outlined.CalendarMonth,
                                        contentDescription = "Pick condition received date"
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("condition_received_date_input")
                        )
                    }
                }
            }
        }
    }

    if (showCondReceivedDatePicker) {
        val initKey = DateKeyUtils.normalizeDateKey(conditionReceivedDate) ?: DateKeyUtils.todayKey()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toUtcMillis(initKey)
        )
        DatePickerDialog(
            onDismissRequest = { showCondReceivedDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onConditionReceivedDateChange(DateKeyUtils.fromUtcMillis(millis))
                        }
                        showCondReceivedDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCondReceivedDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
