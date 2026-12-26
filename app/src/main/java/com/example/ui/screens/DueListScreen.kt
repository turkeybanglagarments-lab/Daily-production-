package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomerOrder
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryPaymentTerm
import com.example.data.model.DeliveryRecord
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentChannels
import com.example.data.model.PaymentStatus
import com.example.ui.components.BackSubheaderButton
import com.example.ui.components.BackToHome3DButton
import com.example.ui.components.Floating3DIconBadge
import com.example.ui.components.FuturisticGradientButton
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.orderStatusColors
import com.example.ui.components.paymentStatusColors
import com.example.ui.theme.CosmicNavySurface
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.DeepNavyBg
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
import com.example.ui.viewmodel.DailyOpsDashboardUi

private enum class DueListFilter(val label: String) {
    ALL_DUE("All Due & Partial"),
    UNPAID_ONLY("Unpaid"),
    PARTIAL_ONLY("Partial Due"),
    SETTLED("Paid / Settled")
}

@Composable
fun DueListScreen(
    dashboard: DailyOpsDashboardUi,
    onCollectPayment: (CustomerOrder) -> Unit,
    onCollectDeliveryPayment: (DeliveryRecord) -> Unit = {},
    onEditOrder: (CustomerOrder) -> Unit,
    onEditDelivery: (DeliveryRecord) -> Unit = {},
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by rememberSaveable { mutableStateOf(DueListFilter.ALL_DUE) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val customerBusinessMap = remember(dashboard.allCustomers) {
        dashboard.allCustomers.associate {
            it.name.trim().lowercase() to it.businessType
        }
    }

    val activeOrders = remember(dashboard.allOrders) {
        dashboard.allOrders.filter { it.orderStatus != OrderStatus.CANCELLED }
    }

    val allDueOrders = remember(activeOrders) {
        activeOrders.filter { it.paymentState != PaymentStatus.PAID && it.dueAmount > 0.009 }
    }
    val unpaidOrders = remember(allDueOrders) {
        allDueOrders.filter { it.paymentState == PaymentStatus.UNPAID }
    }
    val partialOrders = remember(allDueOrders) {
        allDueOrders.filter { it.paymentState == PaymentStatus.PARTIAL }
    }
    val settledOrders = remember(activeOrders) {
        activeOrders.filter { it.paymentState == PaymentStatus.PAID || it.dueAmount <= 0.009 }
    }

    val totalBilledAmount = remember(activeOrders) { activeOrders.sumOf { it.totalAmount } }
    val totalDueAmount = remember(allDueOrders) { allDueOrders.sumOf { it.dueAmount } }
    val unpaidTotalDue = remember(unpaidOrders) { unpaidOrders.sumOf { it.dueAmount } }
    val partialTotalDue = remember(partialOrders) { partialOrders.sumOf { it.dueAmount } }
    val totalCollected = remember(activeOrders) { activeOrders.sumOf { it.effectivePaidAmount } }
    val companyCourierCharge = remember(dashboard.allDeliveries) {
        dashboard.allDeliveries.sumOf { it.companyCourierCharge }
    }
    val customerCourierCharge = remember(dashboard.allDeliveries) {
        dashboard.allDeliveries.sumOf { it.customerCourierCharge }
    }
    val netAccountBalance = totalCollected - companyCourierCharge
    val collectedSelectedDate = remember(activeOrders, dashboard.selectedDateKey, dashboard.showAllDates) {
        if (dashboard.showAllDates) {
            activeOrders.sumOf { it.effectivePaidAmount }
        } else {
            activeOrders.sumOf { it.collectedAmountOnDate(dashboard.selectedDateKey) }
        }
    }

    val baseList = when (selectedFilter) {
        DueListFilter.ALL_DUE -> allDueOrders
        DueListFilter.UNPAID_ONLY -> unpaidOrders
        DueListFilter.PARTIAL_ONLY -> partialOrders
        DueListFilter.SETTLED -> settledOrders
    }

    val filteredList = remember(baseList, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        val matching = if (q.isEmpty()) {
            baseList
        } else {
            baseList.filter { order ->
                order.customerName.lowercase().contains(q) ||
                    order.customerPhone.lowercase().contains(q) ||
                    order.itemName.lowercase().contains(q) ||
                    order.lastPaymentMethod.lowercase().contains(q) ||
                    order.lastCollectedBy.lowercase().contains(q) ||
                    (order.urgentDelivery && "urgent".contains(q)) ||
                    order.items.any {
                        it.itemName.lowercase().contains(q) ||
                            it.brandType.lowercase().contains(q)
                    } ||
                    order.paymentHistory.any {
                        it.paymentMethod.lowercase().contains(q) ||
                            it.collectedBy.lowercase().contains(q)
                    }
            }
        }
        if (selectedFilter == DueListFilter.SETTLED) {
            matching.sortedByDescending { it.lastPaidDate.ifBlank { it.dateKey } }
        } else {
            matching.sortedByDescending { it.dueAmount }
        }
    }

    val dueDeliveries = remember(dashboard.allDeliveries, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        dashboard.allDeliveries.filter { d ->
            val termMatch = when (selectedFilter) {
                DueListFilter.ALL_DUE -> d.hasRemainingDue
                DueListFilter.UNPAID_ONLY -> d.paymentTermType == DeliveryPaymentTerm.DUE && d.hasRemainingDue
                DueListFilter.PARTIAL_ONLY -> d.paymentTermType == DeliveryPaymentTerm.PARTIAL && d.hasRemainingDue
                DueListFilter.SETTLED -> d.paymentTermType == DeliveryPaymentTerm.PAID || d.paymentHistory.isNotEmpty()
            }
            val queryMatch = q.isEmpty() ||
                d.customerName.lowercase().contains(q) ||
                d.customerPhone.lowercase().contains(q) ||
                d.itemsSummary.lowercase().contains(q) ||
                d.lastPaymentMethod.lowercase().contains(q) ||
                d.companyChallanNo.lowercase().contains(q)
            termMatch && queryMatch
        }
    }
    val totalDeliveryDue = remember(dashboard.allDeliveries) {
        dashboard.allDeliveries.filter { it.hasRemainingDue }.sumOf { it.effectiveDueAmount }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("due_list_screen")
    ) {
        // Subheader Bar with Back to Home
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                BackToHome3DButton(onClick = onBackToHome)
                Column {
                    Text(
                        text = "Due & Payment Ledger",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextIcePrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append("${allDueOrders.size} due order(s) • ${DateKeyUtils.formatCurrency(totalDueAmount)}")
                            if (totalDeliveryDue > 0.009) {
                                append(" + Deliv Due ${DateKeyUtils.formatCurrency(totalDeliveryDue)}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = PrestigeGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            BackSubheaderButton(onClick = onBackToHome)
        }

        // Executive Receivable & Collected Balance Card
        GlassNeonCard(
            cornerRadius = 18.dp,
            borderStart = PrestigeGold.copy(alpha = 0.7f),
            borderEnd = NeonEmerald.copy(alpha = 0.6f),
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DueSummaryColumn(
                        label = "Remaining Due",
                        value = DateKeyUtils.formatCurrency(totalDueAmount),
                        color = if (totalDueAmount > 0.009) PrestigeGold else NeonEmerald
                    )
                    DueSummaryColumn(
                        label = "Gross Collect.",
                        value = DateKeyUtils.formatCurrency(totalCollected),
                        color = NeonCyan
                    )
                    DueSummaryColumn(
                        label = "Courier (Own)",
                        value = "-${DateKeyUtils.formatCurrency(companyCourierCharge)}",
                        color = if (companyCourierCharge > 0.009) NeonRose else TextNebulaMuted
                    )
                    DueSummaryColumn(
                        label = "Net Acc. Bal.",
                        value = DateKeyUtils.formatCurrency(netAccountBalance),
                        color = if (netAccountBalance >= 0.0) NeonEmerald else NeonRose
                    )
                }
                HorizontalDivider(color = GlassNavyElevated)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val custCourierNote = if (customerCourierCharge > 0.009) {
                        " • Cust.Courier ${DateKeyUtils.formatCurrency(customerCourierCharge)}"
                    } else ""
                    Text(
                        text = "Billed ${DateKeyUtils.formatCurrency(totalBilledAmount)} • Unpaid ${DateKeyUtils.formatCurrency(unpaidTotalDue)} • Partial ${DateKeyUtils.formatCurrency(partialTotalDue)}$custCourierNote",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = TextNebulaMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!dashboard.showAllDates && collectedSelectedDate > 0.009) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${dashboard.selectedDateKey.takeLast(5)}: +${DateKeyUtils.formatCurrency(collectedSelectedDate)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = NeonEmerald
                        )
                    }
                }
            }
        }

        // Search Field
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    text = "Search customer, phone, item, method, collector...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextNebulaMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Clear search",
                            tint = TextNebulaMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = GlassNavySurface.copy(alpha = 0.8f),
                unfocusedContainerColor = CosmicNavySurface.copy(alpha = 0.78f),
                focusedBorderColor = NeonCyan,
                unfocusedBorderColor = GlassNavyElevated,
                focusedTextColor = TextIcePrimary,
                unfocusedTextColor = TextIcePrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("due_list_search_input")
        )

        // Filter Chips Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DueListFilter.entries.forEach { filter ->
                val count = when (filter) {
                    DueListFilter.ALL_DUE -> allDueOrders.size
                    DueListFilter.UNPAID_ONLY -> unpaidOrders.size
                    DueListFilter.PARTIAL_ONLY -> partialOrders.size
                    DueListFilter.SETTLED -> settledOrders.size
                }
                val selected = selectedFilter == filter
                FilterChip(
                    selected = selected,
                    onClick = { selectedFilter = filter },
                    label = { Text("${filter.label} ($count)") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = GlassNavySurface.copy(alpha = 0.7f),
                        labelColor = TextNebulaMuted,
                        selectedContainerColor = PrestigeGold.copy(alpha = 0.22f),
                        selectedLabelColor = PrestigeGold
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = GlassNavyElevated,
                        selectedBorderColor = PrestigeGold
                    ),
                    modifier = Modifier.testTag("due_filter_${filter.name.lowercase()}")
                )
            }
        }

        if (filteredList.isEmpty() && dueDeliveries.isEmpty()) {
            GlassNeonCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                borderStart = NeonEmerald.copy(0.6f),
                borderEnd = NeonCyan.copy(0.5f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Floating3DIconBadge(
                        icon = if (selectedFilter == DueListFilter.SETTLED) {
                            Icons.Outlined.AccountBalanceWallet
                        } else {
                            Icons.Outlined.CheckCircle
                        },
                        size = 48.dp,
                        primaryGlow = NeonEmerald,
                        secondaryGlow = NeonCyan
                    )
                    Text(
                        text = if (selectedFilter == DueListFilter.SETTLED) {
                            "No Paid Orders Found"
                        } else {
                            "All Dues Settled!"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = TextIcePrimary
                    )
                    Text(
                        text = if (selectedFilter == DueListFilter.SETTLED) {
                            "Orders paid in full will appear here with payment dates and methods."
                        } else {
                            "No unpaid or partial due orders match the current filter."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextNebulaMuted
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredList, key = { "due_${it.id}" }) { order ->
                    val businessType = customerBusinessMap[order.customerName.trim().lowercase()].orEmpty()
                    DueOrderCard(
                        order = order,
                        businessType = businessType,
                        onCollectPayment = { onCollectPayment(order) },
                        onEditOrder = { onEditOrder(order) }
                    )
                }

                if (dueDeliveries.isNotEmpty()) {
                    item(key = "due_deliveries_header") {
                        Text(
                            text = if (selectedFilter == DueListFilter.SETTLED) {
                                "Paid Delivery Payments (${dueDeliveries.size})"
                            } else {
                                "Delivery Due Receivables (${dueDeliveries.size})"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PrestigeGold,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    items(dueDeliveries, key = { "due_deliv_${it.id}" }) { delivery ->
                        DueDeliveryCard(
                            delivery = delivery,
                            onCollectPayment = { onCollectDeliveryPayment(delivery) },
                            onEditDelivery = { onEditDelivery(delivery) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DueDeliveryCard(
    delivery: DeliveryRecord,
    onCollectPayment: () -> Unit,
    onEditDelivery: () -> Unit
) {
    val hasDue = delivery.hasRemainingDue
    val term = delivery.paymentTermType
    val accent = when {
        !hasDue -> NeonEmerald
        term == DeliveryPaymentTerm.DUE -> NeonRose
        else -> PrestigeGold
    }
    GlassNeonCard(
        cornerRadius = 18.dp,
        borderStart = accent.copy(alpha = 0.72f),
        borderEnd = NeonCyan.copy(alpha = 0.45f),
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("due_delivery_card_${delivery.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = delivery.customerName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextIcePrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Dispatch #${delivery.dispatchNumber} • ${delivery.dateKey} • ${delivery.itemsSummary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextNebulaMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (hasDue) {
                            "Due ${DateKeyUtils.formatCurrency(delivery.effectiveDueAmount)}"
                        } else {
                            "Paid ${DateKeyUtils.formatCurrency(delivery.effectivePaidAmount)}"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Text(
                        text = "Bill ${DateKeyUtils.formatCurrency(delivery.effectiveDeliveryAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = TextNebulaMuted
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatusBadge(term.shortLabel, accent.copy(alpha = 0.2f), accent)
                if (delivery.lastPaymentMethod.isNotBlank()) {
                    StatusBadge(
                        "${delivery.lastPaymentMethod} (${PaymentChannels.channelGroup(delivery.lastPaymentMethod)})",
                        CyberPurple.copy(alpha = 0.2f),
                        NeonCyan
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onEditDelivery,
                    border = BorderStroke(1.dp, NeonCyan.copy(0.45f)),
                    modifier = Modifier.weight(0.9f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Delivery", color = NeonCyan)
                }
                if (hasDue) {
                    FuturisticGradientButton(
                        text = "Collect Due",
                        icon = Icons.Outlined.Payments,
                        gradientColors = listOf(NeonEmerald, NeonCyan),
                        contentColor = DeepNavyBg,
                        onClick = onCollectPayment,
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("due_screen_collect_deliv_${delivery.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun DueSummaryColumn(
    label: String,
    value: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextNebulaMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun DueOrderCard(
    order: CustomerOrder,
    businessType: String,
    onCollectPayment: () -> Unit,
    onEditOrder: () -> Unit
) {
    val (ordBg, ordFg) = orderStatusColors(order.orderStatus)
    val (payBg, payFg) = paymentStatusColors(order.paymentState)
    val hasDue = order.dueAmount > 0.009 && order.paymentState != PaymentStatus.PAID

    GlassNeonCard(
        cornerRadius = 20.dp,
        borderStart = if (order.paymentState == PaymentStatus.UNPAID) NeonRose.copy(0.6f)
        else if (hasDue) PrestigeGold.copy(0.65f)
        else NeonEmerald.copy(0.6f),
        borderEnd = NeonBlue.copy(0.45f),
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("due_order_card_${order.id}")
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
                        if (businessType.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CyberPurple.copy(alpha = 0.2f),
                                border = BorderStroke(0.8.dp, CyberPurple.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = businessType,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyberPurple,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text(
                            text = "Order: ${order.dateKey}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextNebulaMuted
                        )
                        if (order.customerPhone.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Phone,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = order.customerPhone,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextNebulaMuted
                                )
                            }
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (hasDue) "Due ${DateKeyUtils.formatCurrency(order.dueAmount)}" else "Paid in Full",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (hasDue) PrestigeGold else NeonEmerald
                    )
                    Text(
                        text = "Total ${DateKeyUtils.formatCurrency(order.totalAmount)} • Paid ${DateKeyUtils.formatCurrency(order.effectivePaidAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = TextNebulaMuted
                    )
                }
            }

            // Item summary box
            Surface(
                shape = MaterialTheme.shapes.small,
                color = CosmicNavySurface.copy(alpha = 0.7f),
                border = BorderStroke(0.8.dp, NeonBlue.copy(0.26f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    order.effectiveItems.forEachIndexed { idx, line ->
                        val itemMeta = listOfNotNull(
                            line.itemSize.takeIf { it.isNotBlank() },
                            line.brandType.takeIf { it.isNotBlank() }
                        ).joinToString(" • ")
                        val metaSuffix = if (itemMeta.isNotBlank()) " ($itemMeta)" else ""
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${idx + 1}. ${line.itemName}$metaSuffix",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextIcePrimary,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${DateKeyUtils.formatQty(line.quantity)} ${line.unit} • ${DateKeyUtils.formatCurrency(line.lineTotal)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = NeonCyan
                            )
                        }
                    }
                }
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
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = deadlineSummary,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = if (order.urgentDelivery) NeonRose else PrestigeGold
                    )
                }
            }

            // Latest Payment / Payment History Log
            if (order.paymentHistory.isNotEmpty() || order.lastPaidDate.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = GlassNavySurface.copy(alpha = 0.65f),
                    border = BorderStroke(0.8.dp, NeonEmerald.copy(0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = null,
                                tint = NeonEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            val lastBySuffix = if (order.lastCollectedBy.isNotBlank()) " • by ${order.lastCollectedBy}" else ""
                            Text(
                                text = if (order.lastPaidDate.isNotBlank()) {
                                    "Last Paid: ${DateKeyUtils.formatDisplay(order.lastPaidDate)} via ${order.lastPaymentMethod.ifBlank { "Cash" }}$lastBySuffix"
                                } else {
                                    "Payment History (${order.paymentHistory.size})"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonEmerald
                            )
                        }
                        order.paymentHistory.asReversed().take(4).forEach { entry ->
                            val bySuffix = if (entry.collectedBy.isNotBlank()) " • by ${entry.collectedBy}" else ""
                            val refSuffix = if (entry.referenceNote.isNotBlank()) " • ${entry.referenceNote}" else ""
                            Text(
                                text = "• ${entry.paidDate}: ${DateKeyUtils.formatCurrency(entry.amount)} (${entry.paymentMethod})$bySuffix$refSuffix",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextNebulaMuted
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (order.urgentDelivery) {
                    StatusBadge("URGENT", StatusDangerBg, StatusDangerFg)
                }
                StatusBadge(order.orderStatus.label, ordBg, ordFg)
                StatusBadge("Pay: ${order.paymentState.label}", payBg, payFg)
            }

            HorizontalDivider(color = GlassNavyElevated)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onEditOrder,
                    border = BorderStroke(1.dp, NeonCyan.copy(0.45f)),
                    modifier = Modifier.weight(0.9f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Order", color = NeonCyan)
                }

                if (hasDue) {
                    FuturisticGradientButton(
                        text = "Collect / Pay",
                        icon = Icons.Outlined.Payments,
                        gradientColors = listOf(NeonEmerald, NeonCyan),
                        contentColor = DeepNavyBg,
                        onClick = onCollectPayment,
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("collect_due_button_${order.id}")
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NeonEmerald.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, NeonEmerald.copy(0.45f)),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = NeonEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Settled",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonEmerald
                            )
                        }
                    }
                }
            }
        }
    }
}
