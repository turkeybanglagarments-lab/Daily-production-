package com.example.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.outlined.AccountBalance
import com.example.data.model.CustomerOrder
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryMedia
import com.example.data.model.DeliveryPaymentTerm
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentChannels
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.deliveryStatusColors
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
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted

@Composable
fun DeliveryScreen(
    deliveries: List<DeliveryRecord>,
    ordersById: Map<String, CustomerOrder> = emptyMap(),
    collectorSuggestions: List<String> = emptyList(),
    showDateBadge: Boolean,
    activeDateKey: String = DateKeyUtils.todayKey(),
    onGoToProduction: () -> Unit,
    onEditDelivery: (DeliveryRecord) -> Unit,
    onCollectDeliveryPayment: (DeliveryRecord) -> Unit = {},
    onUpdateStatus: (DeliveryRecord, DeliveryStatus) -> Unit,
    onMarkConditionReceived: (
        delivery: DeliveryRecord,
        receivedDate: String,
        alsoRecordOrderPayment: Boolean,
        collectedBy: String
    ) -> Unit = { _, _, _, _ -> },
    onDeleteDelivery: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var statusFilter by remember { mutableStateOf<DeliveryStatus?>(null) }
    var filterNeedsDetails by remember { mutableStateOf(false) }
    var filterDueOnly by remember { mutableStateOf(false) }
    var deliveryPendingDelete by remember { mutableStateOf<DeliveryRecord?>(null) }
    var deliveryPendingConditionReceipt by remember { mutableStateOf<DeliveryRecord?>(null) }

    fun needsFullDetails(d: DeliveryRecord): Boolean {
        val missingCourier = (d.mediaType == DeliveryMedia.COURIER || d.conditionEnabled) &&
            (d.courierName.isBlank() || (d.conditionEnabled && d.conditionAmount <= 0.0))
        val missingRider = d.mediaType == DeliveryMedia.RIDER && d.driverName.isBlank()
        return missingCourier || missingRider
    }

    val needsDetailsCount = remember(deliveries) { deliveries.count(::needsFullDetails) }
    val dueDeliveriesCount = remember(deliveries) {
        deliveries.count { it.hasRemainingDue || it.codAmount > 0.009 }
    }

    val filtered = remember(deliveries, statusFilter, filterNeedsDetails, filterDueOnly) {
        deliveries.filter { d ->
            val statusOk = statusFilter == null || d.deliveryStatus == statusFilter
            val detailsOk = !filterNeedsDetails || needsFullDetails(d)
            val dueOk = !filterDueOnly || (d.hasRemainingDue || d.codAmount > 0.009)
            statusOk && detailsOk && dueOk
        }
    }

    val companyFeeTotal = remember(deliveries) { deliveries.sumOf { it.companyCourierCharge } }
    val customerFeeTotal = remember(deliveries) { deliveries.sumOf { it.customerCourierCharge } }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DelivFilterChip(
                selected = statusFilter == null && !filterNeedsDetails && !filterDueOnly,
                onClick = {
                    statusFilter = null
                    filterNeedsDetails = false
                    filterDueOnly = false
                },
                label = "All (${deliveries.size})"
            )
            if (dueDeliveriesCount > 0) {
                DelivFilterChip(
                    selected = filterDueOnly,
                    onClick = { filterDueOnly = !filterDueOnly },
                    label = "Due Deliveries ($dueDeliveriesCount)"
                )
            }
            if (needsDetailsCount > 0) {
                DelivFilterChip(
                    selected = filterNeedsDetails,
                    onClick = { filterNeedsDetails = !filterNeedsDetails },
                    label = "Needs Full Details ($needsDetailsCount)"
                )
            }
            DeliveryStatus.entries.forEach { st ->
                val count = deliveries.count { it.deliveryStatus == st }
                DelivFilterChip(
                    selected = statusFilter == st,
                    onClick = { statusFilter = if (statusFilter == st) null else st },
                    label = "${st.label} ($count)"
                )
            }
        }

        if (companyFeeTotal > 0.0 || customerFeeTotal > 0.0) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = CosmicNavySurface.copy(alpha = 0.78f),
                border = BorderStroke(0.8.dp, NeonCyan.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("delivery_courier_charge_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Courier/Fee: ${DateKeyUtils.formatCurrency(companyFeeTotal + customerFeeTotal)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFamily,
                        color = TextIcePrimary
                    )
                    Text(
                        text = "Own: -${DateKeyUtils.formatCurrency(companyFeeTotal)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = NeonRose
                    )
                    Text(
                        text = "Cust: ${DateKeyUtils.formatCurrency(customerFeeTotal)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = NeonEmerald
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyLedgerCard(
                    title = if (deliveries.isEmpty()) "No auto-created deliveries yet" else "No matching deliveries",
                    subtitle = "Deliveries are created automatically when you submit produced quantities in the Production section.",
                    actionLabel = "Go to Production",
                    onActionClick = onGoToProduction
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { delivery ->
                    DeliveryRecordCard(
                        delivery = delivery,
                        showDateBadge = showDateBadge,
                        onEdit = { onEditDelivery(delivery) },
                        onCollectPayment = { onCollectDeliveryPayment(delivery) },
                        onUpdateStatus = { newStatus -> onUpdateStatus(delivery, newStatus) },
                        onMarkConditionReceivedClick = { deliveryPendingConditionReceipt = delivery },
                        onDeleteRequest = { deliveryPendingDelete = delivery }
                    )
                }
            }
        }
    }

    deliveryPendingConditionReceipt?.let { target ->
        val linkedOrder = target.orderId.takeIf { it.isNotBlank() }?.let { ordersById[it] }
        MarkConditionReceivedDialog(
            delivery = target,
            linkedOrder = linkedOrder,
            collectorSuggestions = collectorSuggestions,
            defaultDateKey = DateKeyUtils.normalizeDateKey(activeDateKey)
                ?: DateKeyUtils.normalizeDateKey(target.dateKey)
                ?: DateKeyUtils.todayKey(),
            onDismiss = { deliveryPendingConditionReceipt = null },
            onConfirm = { receivedDate, alsoSyncOrder, collectedBy ->
                onMarkConditionReceived(target, receivedDate, alsoSyncOrder, collectedBy)
                deliveryPendingConditionReceipt = null
            }
        )
    }

    deliveryPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { deliveryPendingDelete = null },
            containerColor = CosmicNavySurface,
            title = { Text("Delete delivery record?", color = TextIcePrimary) },
            text = { Text("Remove delivery to ${target.customerName} permanently?", color = TextNebulaMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDelivery(target.id)
                        deliveryPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonRose)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deliveryPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DelivFilterChip(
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
            selectedContainerColor = NeonBlue.copy(alpha = 0.25f),
            selectedLabelColor = NeonCyan
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = GlassNavyElevated,
            selectedBorderColor = NeonBlue
        )
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeliveryRecordCard(
    delivery: DeliveryRecord,
    showDateBadge: Boolean,
    onEdit: () -> Unit,
    onCollectPayment: () -> Unit,
    onUpdateStatus: (DeliveryStatus) -> Unit,
    onMarkConditionReceivedClick: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val (bg, fg) = deliveryStatusColors(delivery.deliveryStatus)
    var statusMenuExpanded by remember { mutableStateOf(false) }
    val missingCourierDetails = (delivery.mediaType == DeliveryMedia.COURIER || delivery.conditionEnabled) &&
        (delivery.courierName.isBlank() || (delivery.conditionEnabled && delivery.conditionAmount <= 0.0))
    val missingRiderDetails = delivery.mediaType == DeliveryMedia.RIDER && delivery.driverName.isBlank()
    val needsFullDetails = missingCourierDetails || missingRiderDetails

    GlassNeonCard(
        cornerRadius = 20.dp,
        borderStart = NeonBlue.copy(0.55f),
        borderEnd = PrestigeGold.copy(0.45f),
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("delivery_card_${delivery.id}")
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
                            text = delivery.customerName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextIcePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (delivery.dispatchNumber > 0 && (delivery.dispatchNumber > 1 || delivery.totalDispatchedQty > 0.0)) {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = PrestigeGold.copy(alpha = 0.2f),
                                border = BorderStroke(0.8.dp, PrestigeGold.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "Dispatch #${delivery.dispatchNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrestigeGold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (showDateBadge || delivery.dispatchNumber > 1) {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = GlassNavyElevated
                            ) {
                                Text(
                                    text = delivery.dateKey,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (delivery.customerPhone.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Phone,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = delivery.customerPhone,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextNebulaMuted
                            )
                        }
                    }
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusBadge(delivery.deliveryStatus.label, bg, fg)
                    val isCourier = delivery.mediaType == DeliveryMedia.COURIER
                    StatusBadge(
                        label = if (isCourier) "Courier" else "Rider",
                        bgColor = if (isCourier) NeonBlue.copy(0.22f) else NeonCyan.copy(0.18f),
                        fgColor = if (isCourier) NeonBlue else NeonCyan
                    )
                    if (delivery.hasGiftItem) {
                        StatusBadge(
                            label = if (delivery.items.isNotEmpty() && delivery.giftItemsCount == delivery.items.size) {
                                "GIFT"
                            } else {
                                "GIFT (${delivery.giftItemsCount})"
                            },
                            bgColor = PrestigeGold.copy(0.22f),
                            fgColor = PrestigeGold
                        )
                    }
                }
            }

            if (delivery.deliveryAddress.isNotBlank()) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = delivery.deliveryAddress,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextIcePrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = CosmicNavySurface.copy(alpha = 0.72f),
                border = BorderStroke(0.8.dp, NeonBlue.copy(0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = delivery.itemsSummary,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextIcePrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (delivery.effectiveDeliveryAmount > 0.0 ||
                        delivery.codAmount > 0.0 ||
                        delivery.effectiveDueAmount > 0.0 ||
                        delivery.hasGiftItem
                    ) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            val isAllFreeGift = delivery.hasGiftItem &&
                                delivery.effectiveDeliveryAmount <= 0.0 &&
                                delivery.codAmount <= 0.0 &&
                                delivery.effectiveDueAmount <= 0.0
                            Text(
                                text = if (isAllFreeGift) {
                                    "Gift (৳0)"
                                } else {
                                    "Amt ${DateKeyUtils.formatCurrency(delivery.effectiveDeliveryAmount)}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = PrestigeGold
                            )
                            if (delivery.hasGiftItem && !isAllFreeGift) {
                                Text(
                                    text = "Incl. ${delivery.giftItemsCount} Gift (৳0)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = PrestigeGold
                                )
                            }
                            if (delivery.isDeferredDueOrPartial || delivery.effectivePaidAmount > 0.0 || delivery.effectiveDueAmount > 0.0) {
                                if (delivery.effectivePaidAmount > 0.0) {
                                    Text(
                                        text = "Paid ${DateKeyUtils.formatCurrency(delivery.effectivePaidAmount)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = NeonEmerald
                                    )
                                }
                                if (delivery.effectiveDueAmount > 0.009) {
                                    Text(
                                        text = "Due ${DateKeyUtils.formatCurrency(delivery.effectiveDueAmount)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = NeonRose
                                    )
                                }
                            } else if (delivery.codAmount > 0.0 && delivery.codAmount != delivery.effectiveDeliveryAmount) {
                                Text(
                                    text = "COD ${DateKeyUtils.formatCurrency(delivery.codAmount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonCyan
                                )
                            }
                        }
                    }
                }
            }

            // Payment Term & Channel Summary Strip + Collect Due CTA
            val term = delivery.paymentTermType
            val collectibleAmt = maxOf(delivery.effectiveDueAmount, delivery.codAmount).coerceAtLeast(0.0)
            if (term != DeliveryPaymentTerm.COD || delivery.lastPaymentMethod.isNotBlank() || delivery.hasRemainingDue || delivery.codAmount > 0.009) {
                val termColor = when (term) {
                    DeliveryPaymentTerm.PAID -> NeonEmerald
                    DeliveryPaymentTerm.DUE -> NeonRose
                    DeliveryPaymentTerm.PARTIAL -> PrestigeGold
                    DeliveryPaymentTerm.COD -> NeonCyan
                }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = termColor.copy(alpha = 0.1f),
                    border = BorderStroke(0.8.dp, termColor.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StatusBadge(
                                label = when (term) {
                                    DeliveryPaymentTerm.DUE -> "Due (Baki)"
                                    DeliveryPaymentTerm.PARTIAL -> "Partial Due"
                                    DeliveryPaymentTerm.PAID -> "Paid"
                                    DeliveryPaymentTerm.COD -> "COD"
                                },
                                bgColor = termColor.copy(alpha = 0.22f),
                                fgColor = termColor
                            )
                            if (delivery.lastPaymentMethod.isNotBlank()) {
                                val channelGroup = PaymentChannels.channelGroup(delivery.lastPaymentMethod)
                                StatusBadge(
                                    label = "${delivery.lastPaymentMethod} ($channelGroup)",
                                    bgColor = CyberPurple.copy(alpha = 0.2f),
                                    fgColor = NeonCyan
                                )
                            }
                            if (delivery.lastChequeNumber.isNotBlank()) {
                                StatusBadge(
                                    label = "Cheque #${delivery.lastChequeNumber}",
                                    bgColor = PrestigeGold.copy(alpha = 0.2f),
                                    fgColor = PrestigeGold
                                )
                            }
                            if (delivery.lastPaidDate.isNotBlank()) {
                                StatusBadge(
                                    label = "Last ${delivery.lastPaidDate}",
                                    bgColor = GlassNavyElevated,
                                    fgColor = TextIcePrimary
                                )
                            }
                        }

                        if (delivery.paymentHistory.isNotEmpty()) {
                            val latest = delivery.paymentHistory.last()
                            val chqNumSuffix = if (latest.chequeNumber.isNotBlank()) " • Cheque #${latest.chequeNumber}" else ""
                            val collectorSuffix = if (latest.collectedBy.isNotBlank()) " • ${latest.collectedBy}" else ""
                            val chqPersonSuffix = if (latest.chequePersonName.isNotBlank() &&
                                !latest.chequePersonName.equals(latest.collectedBy, ignoreCase = true)
                            ) {
                                " • Dep: ${latest.chequePersonName}"
                            } else {
                                ""
                            }
                            Text(
                                text = "Latest: +${DateKeyUtils.formatCurrency(latest.amount)} via ${latest.paymentMethod}$chqNumSuffix (${latest.paidDate})$collectorSuffix$chqPersonSuffix",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextNebulaMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (delivery.hasRemainingDue || delivery.codAmount > 0.009) {
                            FilledTonalButton(
                                onClick = onCollectPayment,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = NeonEmerald.copy(alpha = 0.22f),
                                    contentColor = NeonEmerald
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("collect_deliv_due_btn_${delivery.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AccountBalance,
                                    contentDescription = "Collect delivery payment",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Collect ${DateKeyUtils.formatCurrency(collectibleAmt)} (Cash / Bank / Mobile)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (delivery.companyChallanNo.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = NeonCyan.copy(alpha = 0.11f),
                    border = BorderStroke(0.8.dp, NeonCyan.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delivery_company_challan_badge_${delivery.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Receipt,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Company Challan No: ${delivery.companyChallanNo}",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFamily,
                            color = TextIcePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (delivery.driverName.isNotBlank() || delivery.vehicleNote.isNotBlank() || (!delivery.hasCourierDetails && delivery.deliveryFee > 0.0)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (delivery.driverName.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.PersonOutline,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Rider: ${delivery.driverName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextNebulaMuted
                            )
                        }
                    }
                    if (delivery.vehicleNote.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.DirectionsCar,
                                contentDescription = null,
                                tint = NeonBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = delivery.vehicleNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextNebulaMuted
                            )
                        }
                    }
                    if (!delivery.hasCourierDetails && delivery.deliveryFee > 0.0) {
                        Text(
                            text = "Fee: ${DateKeyUtils.formatCurrency(delivery.deliveryFee)} (${delivery.chargePayer.shortLabel})",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = if (delivery.companyCourierCharge > 0.0) NeonRose else NeonEmerald
                        )
                    }
                }
            }

            if (delivery.hasCourierDetails) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = NeonBlue.copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, NeonCyan.copy(0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocalShipping,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Courier: ${delivery.courierName.ifBlank { "Courier Selected (Add Courier Name & Challan)" }}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (delivery.courierName.isBlank()) PrestigeGold else TextIcePrimary
                            )
                        }
                        val branchSlipParts = buildList {
                            if (delivery.courierBranch.isNotBlank()) add("Branch: ${delivery.courierBranch}")
                            if (delivery.courierSlipNo.isNotBlank()) add("Challan / Invoice: ${delivery.courierSlipNo}")
                            if (delivery.deliveryFee > 0.0) {
                                add("Charge: ${DateKeyUtils.formatCurrency(delivery.deliveryFee)} (${delivery.chargePayer.shortLabel})")
                            }
                        }
                        if (branchSlipParts.isNotEmpty()) {
                            Text(
                                text = branchSlipParts.joinToString("  •  "),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextNebulaMuted
                            )
                        }
                    }
                }
            }

            if (needsFullDetails) {
                FilledTonalButton(
                    onClick = onEdit,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = PrestigeGold.copy(alpha = 0.2f),
                        contentColor = PrestigeGold
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("add_full_delivery_details_${delivery.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (delivery.mediaType == DeliveryMedia.COURIER || delivery.conditionEnabled) {
                            "Add Full Details (Courier, Branch, Challan & Charge)"
                        } else {
                            "Add Full Details (Rider, Vehicle, Challan & Charge)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (delivery.conditionEnabled) {
                val condBorder = if (delivery.conditionReceived) NeonEmerald.copy(0.6f) else PrestigeGold.copy(0.55f)
                val condBg = if (delivery.conditionReceived) NeonEmerald.copy(alpha = 0.12f) else PrestigeGold.copy(alpha = 0.14f)
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = condBg,
                    border = BorderStroke(0.9.dp, condBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Condition Amount",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (delivery.conditionReceived) NeonEmerald else PrestigeGold
                            )
                            Text(
                                text = DateKeyUtils.formatCurrency(delivery.conditionAmount),
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (delivery.conditionReceived) NeonEmerald else PrestigeGold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (delivery.conditionReceived) {
                                val dateStr = if (delivery.conditionReceivedDate.isNotBlank()) {
                                    "${DateKeyUtils.formatDisplay(delivery.conditionReceivedDate)} (${delivery.conditionReceivedDate})"
                                } else {
                                    "Date Recorded"
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = NeonEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Received: $dateStr",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = NeonEmerald
                                    )
                                }
                                TextButton(onClick = onEdit) {
                                    Text("Edit Date", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                }
                            } else {
                                Text(
                                    text = "Condition Pending",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PrestigeGold,
                                    modifier = Modifier.weight(1f)
                                )
                                FilledTonalButton(
                                    onClick = onMarkConditionReceivedClick,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = NeonEmerald.copy(alpha = 0.22f),
                                        contentColor = NeonEmerald
                                    ),
                                    modifier = Modifier.testTag("mark_condition_received_${delivery.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Payments,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Mark Received", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            if (delivery.notes.isNotBlank()) {
                Text(
                    text = "Note: ${delivery.notes}",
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box {
                        OutlinedButton(
                            onClick = { statusMenuExpanded = true },
                            border = BorderStroke(1.dp, NeonCyan.copy(0.5f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Status", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                        }
                        DropdownMenu(
                            expanded = statusMenuExpanded,
                            onDismissRequest = { statusMenuExpanded = false }
                        ) {
                            DeliveryStatus.entries.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st.label) },
                                    onClick = {
                                        statusMenuExpanded = false
                                        onUpdateStatus(st)
                                    }
                                )
                            }
                        }
                    }

                    if (delivery.deliveryStatus == DeliveryStatus.PENDING) {
                        FilledTonalButton(
                            onClick = { onUpdateStatus(DeliveryStatus.OUT_FOR_DELIVERY) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = NeonBlue.copy(0.24f),
                                contentColor = NeonCyan
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocalShipping,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Dispatch", style = MaterialTheme.typography.labelMedium)
                        }
                    } else if (delivery.deliveryStatus == DeliveryStatus.OUT_FOR_DELIVERY) {
                        FilledTonalButton(
                            onClick = { onUpdateStatus(DeliveryStatus.DELIVERED) },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = NeonEmerald.copy(0.24f),
                                contentColor = NeonEmerald
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Delivered", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit delivery",
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDeleteRequest) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete delivery",
                            tint = NeonRose,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MarkConditionReceivedDialog(
    delivery: DeliveryRecord,
    linkedOrder: CustomerOrder?,
    collectorSuggestions: List<String>,
    defaultDateKey: String = DateKeyUtils.todayKey(),
    onDismiss: () -> Unit,
    onConfirm: (receivedDate: String, alsoRecordOrderPayment: Boolean, collectedBy: String) -> Unit
) {
    var receivedDate by remember(delivery.id, defaultDateKey) {
        mutableStateOf(
            DateKeyUtils.normalizeDateKey(defaultDateKey)
                ?: DateKeyUtils.normalizeDateKey(delivery.dateKey)
                ?: DateKeyUtils.todayKey()
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }
    val hasOrderDue = linkedOrder != null &&
        linkedOrder.orderStatus != OrderStatus.CANCELLED &&
        linkedOrder.dueAmount > 0.009
    var alsoRecordOrderPayment by remember(delivery.id, hasOrderDue) { mutableStateOf(hasOrderDue) }
    var collectedBy by remember(delivery.id) {
        mutableStateOf(linkedOrder?.lastCollectedBy?.trim()?.take(80).orEmpty())
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CosmicNavySurface,
        title = { Text("Condition Money Received", color = TextIcePrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${delivery.customerName} • ${DateKeyUtils.formatCurrency(delivery.conditionAmount)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = PrestigeGold
                )
                if (delivery.conditionCourierSummary.isNotBlank()) {
                    Text(
                        text = delivery.conditionCourierSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCyan
                    )
                }
                OutlinedTextField(
                    value = receivedDate,
                    onValueChange = {
                        receivedDate = it.take(10)
                        validationError = null
                    },
                    label = { Text("Received Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = "Pick condition received date",
                                tint = NeonCyan
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_condition_received_date_input")
                )
                if (hasOrderDue && linkedOrder != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { alsoRecordOrderPayment = !alsoRecordOrderPayment }
                    ) {
                        Checkbox(
                            checked = alsoRecordOrderPayment,
                            onCheckedChange = { alsoRecordOrderPayment = it }
                        )
                        Text(
                            text = "Also apply payment to Order (Due: ${DateKeyUtils.formatCurrency(linkedOrder.dueAmount)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextIcePrimary
                        )
                    }
                    if (alsoRecordOrderPayment) {
                        OutlinedTextField(
                            value = collectedBy,
                            onValueChange = { collectedBy = it.take(80) },
                            label = { Text("Collected By (Optional)") },
                            placeholder = {
                                Text(collectorSuggestions.firstOrNull() ?: "e.g., Owner, Manager")
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (!validationError.isNullOrBlank()) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonRose
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val normalized = DateKeyUtils.normalizeDateKey(receivedDate)
                    if (normalized == null) {
                        validationError = "Date must match YYYY-MM-DD."
                    } else {
                        onConfirm(normalized, alsoRecordOrderPayment && hasOrderDue, collectedBy.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                modifier = Modifier.testTag("confirm_condition_received_button")
            ) {
                Text("Confirm Received")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showDatePicker) {
        val initKey = DateKeyUtils.normalizeDateKey(receivedDate) ?: DateKeyUtils.todayKey()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toUtcMillis(initKey)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            receivedDate = DateKeyUtils.fromUtcMillis(millis)
                            validationError = null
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
