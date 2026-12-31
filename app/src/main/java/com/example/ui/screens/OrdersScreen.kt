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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.CustomerItemPreset
import com.example.data.model.CustomerOrder
import com.example.data.model.CustomerProfile
import com.example.data.model.DateKeyUtils
import com.example.data.model.OrderProfitResolution
import com.example.data.model.OrderProfitResolver
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.ProfitSettings
import com.example.data.model.RegularPriceItem
import com.example.data.model.SavedItem
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.orderStatusColors
import com.example.ui.components.paymentStatusColors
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
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted

@Composable
fun OrdersScreen(
    orders: List<CustomerOrder>,
    showDateBadge: Boolean,
    onAddOrder: () -> Unit,
    onOpenDueList: () -> Unit,
    onEditOrder: (CustomerOrder) -> Unit,
    onCollectPayment: (CustomerOrder) -> Unit,
    onUpdateOrderStatus: (CustomerOrder, OrderStatus, PaymentStatus) -> Unit,
    onDeleteOrder: (String) -> Unit,
    modifier: Modifier = Modifier,
    allCustomers: List<CustomerProfile> = emptyList(),
    savedItems: List<SavedItem> = emptyList(),
    allRegularPrices: List<RegularPriceItem> = emptyList(),
    customerItemPresets: List<CustomerItemPreset> = emptyList(),
    profitSettings: ProfitSettings = ProfitSettings(),
    dueDeliveriesCount: Int? = null
) {
    var statusFilter by remember { mutableStateOf<OrderStatus?>(null) }
    var onlyUrgent by remember { mutableStateOf(false) }
    var orderPendingDelete by remember { mutableStateOf<CustomerOrder?>(null) }

    val profitLookupIndex = remember(
        allCustomers,
        savedItems,
        allRegularPrices,
        customerItemPresets,
        profitSettings
    ) {
        OrderProfitResolver.LookupIndex(
            allCustomers = allCustomers,
            savedItems = savedItems,
            regularPrices = allRegularPrices,
            customerItemPresets = customerItemPresets,
            profitSettings = profitSettings
        )
    }

    val filtered = remember(orders, statusFilter, onlyUrgent) {
        orders.filter { order ->
            val matchesStatus = statusFilter == null || order.orderStatus == statusFilter
            val matchesUrgent = !onlyUrgent || order.urgentDelivery
            matchesStatus && matchesUrgent
        }
    }
    val dueCount = dueDeliveriesCount ?: remember(orders) { 0 }
    val urgentCount = remember(orders) {
        orders.count { it.urgentDelivery && it.orderStatus != OrderStatus.CANCELLED }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = false,
                onClick = onOpenDueList,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Payments,
                        contentDescription = null,
                        tint = PrestigeGold,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Deliv Due List ($dueCount)") },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = PrestigeGold.copy(alpha = 0.14f),
                    labelColor = PrestigeGold
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = false,
                    borderColor = PrestigeGold.copy(alpha = 0.65f)
                ),
                modifier = Modifier.testTag("orders_due_list_chip")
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
                    modifier = Modifier.testTag("orders_urgent_filter_chip")
                )
            }
            CyberFilterChip(
                selected = statusFilter == null && !onlyUrgent,
                onClick = {
                    statusFilter = null
                    onlyUrgent = false
                },
                label = "All (${orders.size})"
            )
            OrderStatus.entries.forEach { status ->
                val count = orders.count { it.orderStatus == status }
                CyberFilterChip(
                    selected = statusFilter == status,
                    onClick = { statusFilter = if (statusFilter == status) null else status },
                    label = "${status.label} ($count)"
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyLedgerCard(
                    title = if (orders.isEmpty()) "No customer orders yet" else "No matching orders",
                    subtitle = "Add a customer order with multiple items and payment details. New orders automatically go to Production.",
                    actionLabel = "New Customer Order",
                    onActionClick = onAddOrder
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { order ->
                    val profitResolution = remember(order, profitLookupIndex) {
                        OrderProfitResolver.resolveOrderWithIndex(order, profitLookupIndex)
                    }
                    CustomerOrderCard(
                        order = order,
                        profitResolution = profitResolution,
                        showDateBadge = showDateBadge,
                        onEdit = { onEditOrder(order) },
                        onCollectPayment = { onCollectPayment(order) },
                        onUpdateStatus = { newStatus, newPayment ->
                            onUpdateOrderStatus(order, newStatus, newPayment)
                        },
                        onDeleteRequest = { orderPendingDelete = order }
                    )
                }
            }
        }
    }

    orderPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { orderPendingDelete = null },
            containerColor = CosmicNavySurface,
            title = { Text("Delete order?", color = TextIcePrimary) },
            text = { Text("Remove ${target.customerName}'s order (${target.itemName}) permanently?", color = TextNebulaMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteOrder(target.id)
                        orderPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonRose)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { orderPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CyberFilterChip(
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
            selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
            selectedLabelColor = NeonCyan
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = GlassNavyElevated,
            selectedBorderColor = NeonCyan
        )
    )
}

@Composable
private fun CustomerOrderCard(
    order: CustomerOrder,
    profitResolution: OrderProfitResolution,
    showDateBadge: Boolean,
    onEdit: () -> Unit,
    onCollectPayment: () -> Unit,
    onUpdateStatus: (OrderStatus, PaymentStatus) -> Unit,
    onDeleteRequest: () -> Unit
) {
    val (statusBg, statusFg) = orderStatusColors(order.orderStatus)
    val (payBg, payFg) = paymentStatusColors(order.paymentState)
    var statusMenuExpanded by remember { mutableStateOf(false) }
    val itemsList = order.effectiveItems

    GlassNeonCard(
        cornerRadius = 20.dp,
        borderStart = if (order.urgentDelivery) NeonRose.copy(0.85f) else NeonCyan.copy(0.55f),
        borderEnd = if (order.urgentDelivery) PrestigeGold.copy(0.65f) else CyberPurple.copy(0.45f),
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.id}")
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
                            text = order.customerName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextIcePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (showDateBadge) {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = GlassNavyElevated
                            ) {
                                Text(
                                    text = order.dateKey,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (order.customerPhone.isNotBlank()) {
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
                                text = order.customerPhone,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextNebulaMuted
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Ord ${DateKeyUtils.formatCurrency(order.totalAmount)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (order.hasGiftItem && order.totalAmount <= 0.0) PrestigeGold else NeonCyan
                    )
                    if (order.hasGiftItem && order.totalAmount <= 0.0) {
                        Text(
                            text = "Free Gift Order",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = PrestigeGold
                        )
                    } else if (order.paymentState == PaymentStatus.PARTIAL) {
                        Text(
                            text = "Adv ${DateKeyUtils.formatCurrency(order.effectivePaidAmount)} • Ord Bal ${DateKeyUtils.formatCurrency(order.dueAmount)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = PrestigeGold
                        )
                    } else if (order.paymentState == PaymentStatus.UNPAID && order.totalAmount > 0.0) {
                        Text(
                            text = "Order Amt (Not Delivered)",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = TextNebulaMuted
                        )
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = CosmicNavySurface.copy(alpha = 0.72f),
                border = BorderStroke(0.8.dp, NeonBlue.copy(0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    itemsList.forEachIndexed { idx, line ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val itemMeta = listOfNotNull(
                                line.itemSize.takeIf { it.isNotBlank() },
                                line.brandType.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            val metaSuffix = if (itemMeta.isNotBlank()) " ($itemMeta)" else ""
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${idx + 1}. ${line.itemName}$metaSuffix",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = TextIcePrimary,
                                    modifier = Modifier.weight(1f, fill = false),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (line.gift) {
                                    Surface(
                                        shape = MaterialTheme.shapes.extraSmall,
                                        color = PrestigeGold.copy(alpha = 0.2f),
                                        border = BorderStroke(0.8.dp, PrestigeGold.copy(alpha = 0.65f))
                                    ) {
                                        Text(
                                            text = "GIFT",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = PrestigeGold,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (line.gift) {
                                    "${DateKeyUtils.formatQty(line.quantity)} ${line.unit} • Gift (৳0)"
                                } else {
                                    "${DateKeyUtils.formatQty(line.quantity)} ${line.unit} • ${DateKeyUtils.formatCurrency(line.lineTotal)}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMonoFamily,
                                color = if (line.gift) PrestigeGold else NeonCyan
                            )
                        }
                    }
                    if (order.hasVatOrTax) {
                        HorizontalDivider(
                            color = GlassNavyElevated,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                        val taxParts = buildList {
                            add("Sub ${DateKeyUtils.formatCurrency(order.effectiveSubtotalAmount)}")
                            if (order.vatAmount > 0.0 || order.vatPercent > 0.0) {
                                add("VAT ${DateKeyUtils.formatQty(order.vatPercent)}% (${DateKeyUtils.formatCurrency(order.vatAmount)})")
                            }
                            if (order.taxAmount > 0.0 || order.taxPercent > 0.0) {
                                add("Tax ${DateKeyUtils.formatQty(order.taxPercent)}% (${DateKeyUtils.formatCurrency(order.taxAmount)})")
                            }
                        }
                        Text(
                            text = taxParts.joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = PrestigeGold
                        )
                    }
                    if (profitResolution.hasProfitBasis || order.effectiveCostAmount > 0.0) {
                        if (!order.hasVatOrTax) {
                            HorizontalDivider(
                                color = GlassNavyElevated,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                        val grossProfit = if (profitResolution.hasProfitBasis) {
                            profitResolution.grossProfitAmount
                        } else {
                            order.grossProfitAmount
                        }
                        val profitColor = if (grossProfit >= 0.0) NeonEmerald else NeonRose
                        val exclNote = if (order.hasVatOrTax) " (Excl. VAT/Tax)" else ""
                        val sourceSuffix = if (profitResolution.hasProfitBasis) {
                            " [${profitResolution.primarySource.label}]"
                        } else {
                            ""
                        }
                        val costPrefix = if (profitResolution.explicitCostAmount > 0.0) {
                            "Cost ${DateKeyUtils.formatCurrency(profitResolution.explicitCostAmount)} • "
                        } else if (order.effectiveCostAmount > 0.0) {
                            "Cost ${DateKeyUtils.formatCurrency(order.effectiveCostAmount)} • "
                        } else {
                            ""
                        }
                        Text(
                            text = "${costPrefix}Gross Profit ${DateKeyUtils.formatCurrency(grossProfit)}$sourceSuffix$exclNote",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Medium,
                            color = profitColor
                        )
                    }
                }
            }

            if (order.deliveryAddress.isNotBlank()) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = NeonBlue,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = order.deliveryAddress,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextNebulaMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (order.notes.isNotBlank()) {
                Text(
                    text = "Note: ${order.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextNebulaMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val deadlineSummary = order.deliveryDeadlineSummary
            if (deadlineSummary.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EventAvailable,
                        contentDescription = null,
                        tint = if (order.urgentDelivery) NeonRose else PrestigeGold,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = deadlineSummary,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFamily,
                        color = if (order.urgentDelivery) NeonRose else PrestigeGold
                    )
                }
            }

            if (order.effectivePaidAmount > 0.0 && (order.lastCollectedBy.isNotBlank() || order.lastPaidDate.isNotBlank() || order.lastChequeNumber.isNotBlank())) {
                val paidWhen = order.lastPaidDate.ifBlank { order.dateKey }
                val paidMethod = order.lastPaymentMethod.ifBlank { "Cash" }
                val chequeNumPart = if (order.lastChequeNumber.isNotBlank()) " • Cheque #${order.lastChequeNumber}" else ""
                val collectedSuffix = if (order.lastCollectedBy.isNotBlank()) " • Collected by ${order.lastCollectedBy}" else ""
                val depositorSuffix = if (order.lastChequePersonName.isNotBlank() &&
                    !order.lastChequePersonName.equals(order.lastCollectedBy, ignoreCase = true)
                ) {
                    " • Deposited by ${order.lastChequePersonName}"
                } else {
                    ""
                }
                Text(
                    text = "Paid $paidWhen ($paidMethod)$chequeNumPart$collectedSuffix$depositorSuffix",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonEmerald,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (order.urgentDelivery) {
                    StatusBadge("URGENT", StatusDangerBg, StatusDangerFg)
                }
                if (order.hasGiftItem) {
                    StatusBadge(
                        label = if (order.giftItemsCount == itemsList.size) "GIFT" else "GIFT (${order.giftItemsCount})",
                        bgColor = PrestigeGold.copy(alpha = 0.2f),
                        fgColor = PrestigeGold
                    )
                }
                StatusBadge(order.orderStatus.label, statusBg, statusFg)
                StatusBadge("Pay: ${order.paymentState.label}", payBg, payFg)
            }

            HorizontalDivider(color = GlassNavyElevated)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (order.orderStatus != OrderStatus.CANCELLED) {
                    Box {
                        OutlinedButton(
                            onClick = { statusMenuExpanded = true },
                            border = BorderStroke(1.dp, NeonCyan.copy(0.5f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Update Status", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                        }
                        DropdownMenu(
                            expanded = statusMenuExpanded,
                            onDismissRequest = { statusMenuExpanded = false }
                        ) {
                            OrderStatus.entries.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text("Order: ${st.label}") },
                                    onClick = {
                                        statusMenuExpanded = false
                                        onUpdateStatus(st, order.paymentState)
                                    }
                                )
                            }
                            HorizontalDivider()
                            PaymentStatus.entries.forEach { pay ->
                                DropdownMenuItem(
                                    text = { Text("Payment: ${pay.label}") },
                                    onClick = {
                                        statusMenuExpanded = false
                                        onUpdateStatus(order.orderStatus, pay)
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (order.orderStatus != OrderStatus.CANCELLED &&
                        order.paymentState != PaymentStatus.PAID &&
                        order.dueAmount > 0.009
                    ) {
                        OutlinedButton(
                            onClick = onCollectPayment,
                            border = BorderStroke(1.dp, PrestigeGold.copy(0.65f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Payments,
                                contentDescription = null,
                                tint = PrestigeGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pay Due", style = MaterialTheme.typography.labelMedium, color = PrestigeGold)
                        }
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit order",
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDeleteRequest) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete order",
                            tint = NeonRose,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
