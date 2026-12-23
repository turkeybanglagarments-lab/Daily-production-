package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomerProductionDueSummary
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryRecord
import com.example.data.model.ProductionBatch
import com.example.data.model.ProductionPriceCalculator
import com.example.data.model.ProductionStatus
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.FuturisticGradientButton
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.productionStatusColors
import com.example.ui.theme.CosmicNavySurface
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.GlassNavyElevated
import com.example.ui.theme.GlassNavySurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.PrestigeGold
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusDangerFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted

@Composable
fun ProductionScreen(
    batches: List<ProductionBatch>,
    customerPrevDueMap: Map<String, CustomerProductionDueSummary>,
    deliveriesByBatchId: Map<String, List<DeliveryRecord>> = emptyMap(),
    activeDateKey: String = DateKeyUtils.todayKey(),
    showDateBadge: Boolean,
    onAddBatch: () -> Unit,
    onEditBatch: (ProductionBatch) -> Unit,
    onLogProductionRun: (ProductionBatch) -> Unit,
    onStepBatch: (ProductionBatch, Double) -> Unit,
    onSubmitToDelivery: (ProductionBatch) -> Unit,
    onDeleteBatch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var statusFilter by remember { mutableStateOf<ProductionStatus?>(null) }
    var onlyWithPrevDue by remember { mutableStateOf(false) }
    var onlyUrgent by remember { mutableStateOf(false) }
    var showPrevDueOption by remember { mutableStateOf(true) }
    var batchPendingDelete by remember { mutableStateOf<ProductionBatch?>(null) }

    val prevDueCount = remember(batches, customerPrevDueMap) {
        batches.count { customerPrevDueMap.containsKey(it.id) }
    }
    val urgentCount = remember(batches) {
        batches.count { it.urgentDelivery }
    }

    val filtered = remember(batches, statusFilter, onlyWithPrevDue, onlyUrgent, customerPrevDueMap) {
        batches.filter { batch ->
            val statusMatches = statusFilter == null || batch.productionStatus == statusFilter
            val prevDueMatches = !onlyWithPrevDue || customerPrevDueMap.containsKey(batch.id)
            val urgentMatches = !onlyUrgent || batch.urgentDelivery
            statusMatches && prevDueMatches && urgentMatches
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Option toggle strip: Show previous customer production due for multi-order customers
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (showPrevDueOption) PrestigeGold.copy(alpha = 0.12f) else GlassNavySurface.copy(alpha = 0.72f),
            border = BorderStroke(
                1.dp,
                if (showPrevDueOption) PrestigeGold.copy(alpha = 0.5f) else GlassNavyElevated
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        tint = if (showPrevDueOption) PrestigeGold else TextNebulaMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Show Previous Customer Due",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextIcePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (prevDueCount > 0) {
                                "$prevDueCount batch(es) have prior undelivered customer orders"
                            } else {
                                "Displays prior undelivered production due for repeat customers"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (prevDueCount > 0 && showPrevDueOption) PrestigeGold else TextNebulaMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Switch(
                    checked = showPrevDueOption,
                    onCheckedChange = { showPrevDueOption = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = DeepSwitchThumb,
                        checkedTrackColor = PrestigeGold,
                        uncheckedThumbColor = TextNebulaMuted,
                        uncheckedTrackColor = GlassNavyElevated
                    ),
                    modifier = Modifier.testTag("toggle_prev_customer_due_switch")
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProdFilterChip(
                selected = statusFilter == null && !onlyWithPrevDue && !onlyUrgent,
                onClick = {
                    statusFilter = null
                    onlyWithPrevDue = false
                    onlyUrgent = false
                },
                label = "All (${batches.size})"
            )
            if (urgentCount > 0) {
                FilterChip(
                    selected = onlyUrgent,
                    onClick = { onlyUrgent = !onlyUrgent },
                    label = { Text("Urgent ($urgentCount)") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = StatusDangerBg.copy(alpha = 0.72f),
                        labelColor = StatusDangerFg,
                        selectedContainerColor = NeonRose.copy(alpha = 0.28f),
                        selectedLabelColor = StatusDangerFg
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = onlyUrgent,
                        borderColor = NeonRose.copy(alpha = 0.6f),
                        selectedBorderColor = NeonRose
                    ),
                    modifier = Modifier.testTag("production_urgent_filter_chip")
                )
            }
            if (prevDueCount > 0) {
                ProdFilterChip(
                    selected = onlyWithPrevDue,
                    onClick = {
                        onlyWithPrevDue = !onlyWithPrevDue
                        if (onlyWithPrevDue) showPrevDueOption = true
                    },
                    label = "Prev Due ($prevDueCount)"
                )
            }
            ProductionStatus.entries.forEach { st ->
                val count = batches.count { it.productionStatus == st }
                ProdFilterChip(
                    selected = statusFilter == st,
                    onClick = { statusFilter = if (statusFilter == st) null else st },
                    label = "${st.label} ($count)"
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyLedgerCard(
                    title = if (batches.isEmpty()) "No production batches logged" else "No matching batches",
                    subtitle = "New customer orders appear here automatically. Enter produced quantities and submit to send to Delivery.",
                    actionLabel = "Add Production Batch",
                    onActionClick = onAddBatch
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { batch ->
                    ProductionBatchCard(
                        batch = batch,
                        linkedDeliveries = deliveriesByBatchId[batch.id].orEmpty(),
                        activeDateKey = activeDateKey,
                        prevDue = customerPrevDueMap[batch.id],
                        showPrevDueOption = showPrevDueOption,
                        showDateBadge = showDateBadge,
                        onEdit = { onEditBatch(batch) },
                        onLogRun = { onLogProductionRun(batch) },
                        onStep = { delta -> onStepBatch(batch, delta) },
                        onSubmitToDelivery = { onSubmitToDelivery(batch) },
                        onDeleteRequest = { batchPendingDelete = batch }
                    )
                }
            }
        }
    }

    batchPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { batchPendingDelete = null },
            containerColor = CosmicNavySurface,
            title = { Text("Delete production batch?", color = TextIcePrimary) },
            text = { Text("Remove ${target.productName} batch permanently?", color = TextNebulaMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBatch(target.id)
                        batchPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonRose)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { batchPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ProdFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = GlassNavySurface.copy(alpha = 0.7f),
            labelColor = TextNebulaMuted,
            selectedContainerColor = CyberPurple.copy(alpha = 0.28f),
            selectedLabelColor = NeonCyan
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = GlassNavyElevated,
            selectedBorderColor = CyberPurple
        )
    )
}

private val DeepSwitchThumb = Color(0xFF060B1E)

@Composable
private fun ProductionBatchCard(
    batch: ProductionBatch,
    linkedDeliveries: List<DeliveryRecord>,
    activeDateKey: String,
    prevDue: CustomerProductionDueSummary?,
    showPrevDueOption: Boolean,
    showDateBadge: Boolean,
    onEdit: () -> Unit,
    onLogRun: () -> Unit,
    onStep: (Double) -> Unit,
    onSubmitToDelivery: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val (bg, fg) = productionStatusColors(batch.productionStatus)
    val percent = (batch.progressFraction * 100).toInt()
    val producedPrice = ProductionPriceCalculator.calculate(batch, batch.producedQty, batch.items)
    val sortedDeliveries = remember(linkedDeliveries) {
        linkedDeliveries.sortedWith(
            compareBy<DeliveryRecord> { it.dispatchNumber }
                .thenBy { it.dateKey }
                .thenBy { it.id }
        )
    }
    val todayProducedQty = remember(batch, activeDateKey) {
        batch.producedQtyOnDate(activeDateKey)
    }
    var expandPrevDue by remember(batch.id) { mutableStateOf(false) }
    var expandRunDispatchHistory by remember(batch.id) { mutableStateOf(false) }

    GlassNeonCard(
        cornerRadius = 20.dp,
        borderStart = if (batch.urgentDelivery) NeonRose.copy(0.85f) else CyberPurple.copy(0.6f),
        borderEnd = if (batch.urgentDelivery) PrestigeGold.copy(0.65f) else NeonBlue.copy(0.55f),
        onClick = onEdit,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("production_card_${batch.id}")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = batch.productName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextIcePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (batch.batchCode.isNotBlank()) {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = CyberPurple.copy(0.25f),
                                border = BorderStroke(0.8.dp, CyberPurple.copy(0.55f))
                            ) {
                                Text(
                                    text = batch.batchCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (showDateBadge) {
                        Text(
                            text = batch.dateKey,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextNebulaMuted
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (batch.urgentDelivery) {
                        StatusBadge("URGENT", StatusDangerBg, StatusDangerFg)
                    }
                    StatusBadge(batch.productionStatus.label, bg, fg)
                }
            }

            if (batch.customerName.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = NeonBlue.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, NeonCyan.copy(0.32f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = buildString {
                                    append("Order: ${batch.customerName}")
                                    if (batch.customerPhone.isNotBlank()) append(" • ${batch.customerPhone}")
                                    if (batch.isLinkedToOrder) append(" • Inv #${batch.orderId.takeLast(5).uppercase()}")
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = TextIcePrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (batch.codAmount > 0.0) {
                                Text(
                                    text = "Due ${DateKeyUtils.formatCurrency(batch.codAmount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = PrestigeGold
                                )
                            }
                        }
                        if (batch.deliveryAddress.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = batch.deliveryAddress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextNebulaMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        val batchDeadline = batch.deliveryDeadlineSummary
                        if (batchDeadline.isNotBlank()) {
                            Text(
                                text = batchDeadline,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = if (batch.urgentDelivery) NeonRose else PrestigeGold
                            )
                        }
                    }
                }
            }

            if (showPrevDueOption && prevDue != null && (prevDue.previousPendingCount > 0 || prevDue.matchingItemPrevDueQty > 0.0)) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = PrestigeGold.copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.58f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prev_customer_due_banner_${batch.id}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.History,
                                    contentDescription = null,
                                    tint = PrestigeGold,
                                    modifier = Modifier.size(17.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (prevDue.matchingItemPrevDueQty > 0.0) {
                                            "Prev Item Due + Combined Target"
                                        } else {
                                            "Prev Production Due (${prevDue.previousPendingCount} pending order${if (prevDue.previousPendingCount > 1) "s" else ""})"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = PrestigeGold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Prev Due Qty: ${DateKeyUtils.formatQty(prevDue.matchingItemPrevDueQty)} ${batch.unit} • Customer Rem: ${DateKeyUtils.formatQty(prevDue.previousRemainingProductionQty)} qty",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = TextIcePrimary
                                    )
                                }
                            }
                            IconButton(
                                onClick = { expandPrevDue = !expandPrevDue },
                                modifier = Modifier.testTag("expand_prev_due_${batch.id}")
                            ) {
                                Icon(
                                    imageVector = if (expandPrevDue) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = if (expandPrevDue) "Hide previous due details" else "Show previous due details",
                                    tint = PrestigeGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Dedicated separate Total Target Qty & Price field combining Previous Due + New Order
                        if (prevDue.matchingItemPrevDueQty > 0.0) {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = CosmicNavySurface.copy(alpha = 0.85f),
                                border = BorderStroke(0.9.dp, NeonCyan.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Total Target Qty (New + Prev Due)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextNebulaMuted
                                        )
                                        Text(
                                            text = "${DateKeyUtils.formatQty(batch.targetQty)} + ${DateKeyUtils.formatQty(prevDue.matchingItemPrevDueQty)} = ${DateKeyUtils.formatQty(prevDue.combinedTotalTargetQty)} ${batch.unit}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = NeonCyan
                                        )
                                    }
                                    if (prevDue.combinedTotalPrice > 0.0) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "Total Price",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextNebulaMuted
                                            )
                                            Text(
                                                text = DateKeyUtils.formatCurrency(prevDue.combinedTotalPrice),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = PrestigeGold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = expandPrevDue) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                HorizontalDivider(color = PrestigeGold.copy(alpha = 0.28f))
                                if (prevDue.itemDueDetails.any { it.prevDueProdQty > 0.0 }) {
                                    prevDue.itemDueDetails.filter { it.prevDueProdQty > 0.0 }.forEach { d ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${d.itemName}: New ${DateKeyUtils.formatQty(d.newOrderTargetQty)} + Prev ${DateKeyUtils.formatQty(d.prevDueProdQty)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextIcePrimary,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Total ${DateKeyUtils.formatQty(d.totalTargetQty)} ${d.unit}" +
                                                    if (d.totalCombinedPrice > 0.0) " • ${DateKeyUtils.formatCurrency(d.totalCombinedPrice)}" else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMonoFamily,
                                                color = NeonCyan
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = PrestigeGold.copy(alpha = 0.2f))
                                }
                                prevDue.previousUndeliveredItems.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${item.dateKey} • ${item.productName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = TextIcePrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Produced ${DateKeyUtils.formatQty(item.producedQty)}/${DateKeyUtils.formatQty(item.targetQty)} ${item.unit} • ${item.deliveryStatusLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextNebulaMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Rem ${DateKeyUtils.formatQty(item.remainingProductionQty)} ${item.unit}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = PrestigeGold
                                        )
                                    }
                                }
                                if (prevDue.totalPendingCodDue > 0.0) {
                                    Text(
                                        text = "Total Customer Payment Due: ${DateKeyUtils.formatCurrency(prevDue.totalPendingCodDue)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = NeonCyan
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Order Invoice Progress Ledger: Total Order, Today Produced, Prev Delivered (+ dates), Order Due
            Surface(
                shape = MaterialTheme.shapes.small,
                color = CosmicNavySurface.copy(alpha = 0.82f),
                border = BorderStroke(0.9.dp, NeonCyan.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("production_order_ledger_${batch.id}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Total Order",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextNebulaMuted
                            )
                            Text(
                                text = "${DateKeyUtils.formatQty(batch.targetQty)} ${batch.unit}",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = TextIcePrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Today Prod (${DateKeyUtils.formatDisplay(activeDateKey)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextNebulaMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${DateKeyUtils.formatQty(todayProducedQty)} ${batch.unit}",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Prev Delivered",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextNebulaMuted
                            )
                            Text(
                                text = "${DateKeyUtils.formatQty(batch.deliveredQty)} ${batch.unit}" +
                                    if (sortedDeliveries.isNotEmpty()) " (${sortedDeliveries.size}x)" else "",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = NeonEmerald
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Remaining Due",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextNebulaMuted
                            )
                            Text(
                                text = if (batch.orderRemainingDueQty > 0.0) {
                                    "${DateKeyUtils.formatQty(batch.orderRemainingDueQty)} ${batch.unit}"
                                } else {
                                    "0 ${batch.unit} (Done)"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (batch.orderRemainingDueQty > 0.0) PrestigeGold else NeonEmerald
                            )
                        }
                    }
                    if (sortedDeliveries.isNotEmpty()) {
                        HorizontalDivider(color = GlassNavyElevated)
                        val dispatchTimeline = sortedDeliveries.joinToString(" • ") { deliv ->
                            val q = if (deliv.totalDispatchedQty > 0.0) {
                                "${DateKeyUtils.formatQty(deliv.totalDispatchedQty)} ${batch.unit}"
                            } else {
                                "${deliv.items.sumOf { it.qty }.let { DateKeyUtils.formatQty(it) }} ${batch.unit}"
                            }
                            "${DateKeyUtils.formatDisplay(deliv.dateKey)}: $q"
                        }
                        Text(
                            text = "Prev Deliveries: $dispatchTimeline",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = NeonEmerald
                        )
                    }
                }
            }

            if (batch.items.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = CosmicNavySurface.copy(alpha = 0.72f),
                    border = BorderStroke(0.8.dp, CyberPurple.copy(0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        batch.items.forEachIndexed { idx, line ->
                            val itemMeta = listOfNotNull(
                                line.itemSize.takeIf { it.isNotBlank() },
                                line.brandType.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            val metaSuffix = if (itemMeta.isNotBlank()) " ($itemMeta)" else ""
                            val itemTodayProd = batch.producedQtyForItemOnDate(line.itemName, activeDateKey)
                            val itemDeliveryDates = sortedDeliveries.mapNotNull { deliv ->
                                val matchedQty = deliv.items
                                    .filter { it.itemName.trim().equals(line.itemName.trim(), ignoreCase = true) }
                                    .sumOf { it.qty }
                                val effectiveItemQty = when {
                                    matchedQty > 0.0 -> matchedQty
                                    deliv.items.isEmpty() && batch.items.size == 1 && deliv.totalDispatchedQty > 0.0 ->
                                        deliv.totalDispatchedQty
                                    else -> 0.0
                                }
                                if (effectiveItemQty > 0.0) {
                                    "${DateKeyUtils.formatDisplay(deliv.dateKey)}: ${DateKeyUtils.formatQty(effectiveItemQty)}"
                                } else null
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${line.itemName}$metaSuffix",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextIcePrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (line.orderRemainingDueQty > 0.0) {
                                            "Due: ${DateKeyUtils.formatQty(line.orderRemainingDueQty)} ${line.unit}"
                                        } else {
                                            "Delivered"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = if (line.orderRemainingDueQty > 0.0) PrestigeGold else NeonEmerald
                                    )
                                }
                                Text(
                                    text = "Order: ${DateKeyUtils.formatQty(line.targetQty)} • Today Prod: ${DateKeyUtils.formatQty(itemTodayProd)} • Total Prod: ${DateKeyUtils.formatQty(line.producedQty)} ${line.unit}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonCyan
                                )
                                if (line.deliveredQty > 0.0 || itemDeliveryDates.isNotEmpty()) {
                                    val datesSuffix = if (itemDeliveryDates.isNotEmpty()) {
                                        " (${itemDeliveryDates.joinToString(", ")})"
                                    } else ""
                                    Text(
                                        text = "Prev Deliv: ${DateKeyUtils.formatQty(line.deliveredQty)} ${line.unit}$datesSuffix",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = NeonEmerald
                                    )
                                }
                                if (line.readyToDeliverQty > 0.0) {
                                    Text(
                                        text = "Ready to Deliver: ${DateKeyUtils.formatQty(line.readyToDeliverQty)} ${line.unit}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = TextIcePrimary
                                    )
                                }
                            }
                            if (idx < batch.items.lastIndex) {
                                HorizontalDivider(color = GlassNavyElevated.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Produced: ${DateKeyUtils.formatQty(batch.producedQty)} / ${DateKeyUtils.formatQty(batch.targetQty)} ${batch.unit}",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan
                    )
                    if (batch.deliveredQty > 0.0 || linkedDeliveries.isNotEmpty() || batch.productionRuns.isNotEmpty()) {
                        val dispatchCount = maxOf(linkedDeliveries.size, batch.deliveryCount)
                        Text(
                            text = "Runs: ${batch.productionRuns.size} • Dispatched: ${DateKeyUtils.formatQty(batch.deliveredQty)} ${batch.unit} (${dispatchCount}x) • Ready: ${DateKeyUtils.formatQty(batch.readyToDeliverQty)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = NeonEmerald
                        )
                    }
                    if (producedPrice.producedValue > 0.0) {
                        Text(
                            text = "Produced Value: ${DateKeyUtils.formatCurrency(producedPrice.producedValue)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = PrestigeGold
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val dispatchCount = maxOf(linkedDeliveries.size, batch.deliveryCount)
                    if (dispatchCount > 0) {
                        StatusBadge(
                            label = if (dispatchCount > 1) "${dispatchCount}x Dispatched" else "Sent to Delivery",
                            bgColor = StatusSuccessBg,
                            fgColor = StatusSuccessFg
                        )
                    }
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFamily,
                        color = TextNebulaMuted
                    )
                }
            }

            LinearProgressIndicator(
                progress = { batch.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(100.dp)),
                color = NeonCyan,
                trackColor = GlassNavyElevated
            )

            if (batch.productionRuns.isNotEmpty() || linkedDeliveries.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = CosmicNavySurface.copy(alpha = 0.72f),
                    border = BorderStroke(0.8.dp, NeonCyan.copy(0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "History: ${batch.productionRuns.size} Run(s) • ${linkedDeliveries.size} Dispatch(es)",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCyan,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { expandRunDispatchHistory = !expandRunDispatchHistory },
                                modifier = Modifier.testTag("toggle_prod_history_${batch.id}")
                            ) {
                                Icon(
                                    imageVector = if (expandRunDispatchHistory) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = if (expandRunDispatchHistory) "Hide runs and dispatches" else "Show runs and dispatches",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        AnimatedVisibility(visible = expandRunDispatchHistory) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (batch.productionRuns.isNotEmpty()) {
                                    HorizontalDivider(color = GlassNavyElevated)
                                    Text(
                                        text = "Production Runs",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PrestigeGold
                                    )
                                    batch.productionRuns.reversed().take(10).forEachIndexed { rIdx, run ->
                                        val runNo = batch.productionRuns.size - rIdx
                                        Text(
                                            text = "Run #$runNo • ${run.runDate} • +${DateKeyUtils.formatQty(run.qty)} ${run.unit} ${run.itemName}" +
                                                if (run.shiftOrLine.isNotBlank()) " (${run.shiftOrLine})" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextIcePrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (linkedDeliveries.isNotEmpty()) {
                                    HorizontalDivider(color = GlassNavyElevated)
                                    Text(
                                        text = "Delivery Dispatches",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonEmerald
                                    )
                                    linkedDeliveries.sortedBy { it.dispatchNumber }.forEach { deliv ->
                                        val qtyPart = if (deliv.totalDispatchedQty > 0.0) {
                                            "${DateKeyUtils.formatQty(deliv.totalDispatchedQty)} ${batch.unit} • "
                                        } else ""
                                        Text(
                                            text = "Dispatch #${deliv.dispatchNumber} • ${deliv.dateKey} • $qtyPart${DateKeyUtils.formatCurrency(deliv.effectiveDeliveryAmount)} • ${deliv.deliveryStatus.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextIcePrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (batch.shiftOrLine.isNotBlank() || batch.supervisor.isNotBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (batch.shiftOrLine.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = batch.shiftOrLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextNebulaMuted
                            )
                        }
                    }
                    if (batch.supervisor.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.PersonOutline,
                                contentDescription = null,
                                tint = CyberPurple,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = batch.supervisor,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextNebulaMuted
                            )
                        }
                    }
                }
            }

            if (batch.rawMaterialNotes.isNotBlank()) {
                Text(
                    text = "Notes: ${batch.rawMaterialNotes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextNebulaMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider(color = GlassNavyElevated)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                ) {
                    FilledTonalButton(
                        onClick = onLogRun,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = NeonCyan.copy(0.20f),
                            contentColor = NeonCyan
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("add_production_run_${batch.id}")
                    ) {
                        Text("+ Add Run")
                    }
                    OutlinedButton(
                        onClick = { onStep(-1.0) },
                        enabled = batch.producedQty > 0.0,
                        border = BorderStroke(1.dp, GlassNavyElevated),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("-1", color = TextIcePrimary)
                    }
                    OutlinedButton(
                        onClick = { onStep(1.0) },
                        border = BorderStroke(1.dp, NeonCyan.copy(0.55f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("+1", color = NeonCyan)
                    }
                    FilledTonalButton(
                        onClick = { onStep(10.0) },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = CyberPurple.copy(0.24f),
                            contentColor = TextIcePrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("+10")
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit batch",
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDeleteRequest) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete batch",
                            tint = NeonRose,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            val nextDispatchNum = maxOf(linkedDeliveries.size, batch.deliveryCount) + 1
            val readyQty = batch.readyToDeliverQty
            val dispatchBtnText = when {
                readyQty > 0.0 && batch.isSubmittedToDelivery ->
                    "Dispatch Ready (${DateKeyUtils.formatQty(readyQty)} ${batch.unit}) • #$nextDispatchNum"
                batch.isSubmittedToDelivery ->
                    "New Dispatch (#$nextDispatchNum) / Edit"
                else ->
                    "Submit Produced Qty to Delivery"
            }
            FuturisticGradientButton(
                text = dispatchBtnText,
                icon = if (batch.isSubmittedToDelivery && readyQty <= 0.0) Icons.Outlined.CheckCircle else Icons.Outlined.LocalShipping,
                gradientColors = if (batch.isSubmittedToDelivery && readyQty <= 0.0) {
                    listOf(NeonEmerald, NeonCyan)
                } else {
                    listOf(NeonBlue, CyberPurple, NeonCyan)
                },
                contentColor = Color.White,
                cornerRadius = 14.dp,
                onClick = onSubmitToDelivery,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_production_delivery_${batch.id}")
            )
        }
    }
}
