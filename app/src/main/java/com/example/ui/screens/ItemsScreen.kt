package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DateKeyUtils
import com.example.reports.ReportDataBuilder
import com.example.reports.ReportItemOption
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.StatusBadge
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
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted
import com.example.ui.viewmodel.DailyOpsDashboardUi

private enum class ItemStatusFilter(val label: String, val tag: String) {
    ALL("All Items", "items_filter_all"),
    PROD_BAKI("Prod Due", "items_filter_prod_baki"),
    DUE_TAKA("Due Amount", "items_filter_due_taka"),
    CLEARED("Cleared", "items_filter_cleared")
}

private enum class ItemSortOption(val label: String, val tag: String) {
    HIGH_SELL("High Sell", "items_sort_sell"),
    HIGH_DUE("High Due", "items_sort_due"),
    PROD_BAKI("Prod Due", "items_sort_prod_baki"),
    NAME_ASC("A–Z", "items_sort_name")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ItemsScreen(
    dashboard: DailyOpsDashboardUi,
    onOpenItemLedger: (String) -> Unit,
    onGoToOrders: () -> Unit,
    modifier: Modifier = Modifier
) {
    var useAllTime by rememberSaveable { mutableStateOf(true) }
    var customDateKey by rememberSaveable(dashboard.selectedDateKey) { mutableStateOf(dashboard.selectedDateKey) }
    var showDatePicker by remember { mutableStateOf(false) }
    var activeFilter by rememberSaveable { mutableStateOf(ItemStatusFilter.ALL) }
    var activeSort by rememberSaveable { mutableStateOf(ItemSortOption.HIGH_SELL) }

    val scopedOrders = remember(dashboard.allOrders, useAllTime, customDateKey) {
        if (useAllTime) dashboard.allOrders
        else dashboard.allOrders.filter { it.dateKey == customDateKey }
    }
    val scopedProductions = remember(dashboard.allProductions, useAllTime, customDateKey) {
        if (useAllTime) dashboard.allProductions
        else dashboard.allProductions.filter { batch ->
            batch.dateKey == customDateKey ||
                batch.productionRuns.any { it.runDate == customDateKey }
        }
    }
    val scopedDeliveries = remember(dashboard.allDeliveries, useAllTime, customDateKey) {
        if (useAllTime) dashboard.allDeliveries
        else dashboard.allDeliveries.filter { it.dateKey == customDateKey }
    }

    val allScopedItems = remember(
        scopedOrders,
        scopedProductions,
        scopedDeliveries,
        dashboard.allCustomers,
        dashboard.savedItems,
        dashboard.allRegularPrices,
        dashboard.customerItemPresets,
        dashboard.profitSettings
    ) {
        ReportDataBuilder.collectItemOptions(
            allOrders = scopedOrders,
            allProductions = scopedProductions,
            allDeliveries = scopedDeliveries,
            allCustomers = dashboard.allCustomers,
            savedItems = dashboard.savedItems,
            allRegularPrices = dashboard.allRegularPrices,
            customerItemPresets = dashboard.customerItemPresets,
            profitSettings = dashboard.profitSettings
        )
    }

    val queryClean = dashboard.searchQuery.trim().lowercase()
    val searchedItems = remember(allScopedItems, queryClean) {
        if (queryClean.isEmpty()) allScopedItems
        else allScopedItems.filter { item ->
            item.itemName.lowercase().contains(queryClean) ||
                item.unit.lowercase().contains(queryClean) ||
                item.brandTypes.any { it.lowercase().contains(queryClean) } ||
                item.sizes.any { it.lowercase().contains(queryClean) }
        }
    }

    val prodBakiCount = remember(searchedItems) {
        searchedItems.count { it.productionRemainingQty > 0.001 }
    }
    val dueTakaCount = remember(searchedItems) {
        searchedItems.count { it.dueAmount > 0.01 }
    }
    val clearedCount = remember(searchedItems) {
        searchedItems.count {
            it.productionRemainingQty <= 0.001 &&
                it.deliveryRemainingQty <= 0.001 &&
                it.dueAmount <= 0.01
        }
    }

    val displayedItems = remember(searchedItems, activeFilter, activeSort) {
        val filtered = when (activeFilter) {
            ItemStatusFilter.ALL -> searchedItems
            ItemStatusFilter.PROD_BAKI -> searchedItems.filter { it.productionRemainingQty > 0.001 }
            ItemStatusFilter.DUE_TAKA -> searchedItems.filter { it.dueAmount > 0.01 }
            ItemStatusFilter.CLEARED -> searchedItems.filter {
                it.productionRemainingQty <= 0.001 &&
                    it.deliveryRemainingQty <= 0.001 &&
                    it.dueAmount <= 0.01
            }
        }
        when (activeSort) {
            ItemSortOption.HIGH_SELL -> filtered.sortedWith(
                compareByDescending<ReportItemOption> { it.totalBilledAmount }
                    .thenByDescending { it.totalOrderedQty }
                    .thenBy { it.itemName.lowercase() }
            )
            ItemSortOption.HIGH_DUE -> filtered.sortedWith(
                compareByDescending<ReportItemOption> { it.dueAmount }
                    .thenByDescending { it.productionRemainingQty }
                    .thenBy { it.itemName.lowercase() }
            )
            ItemSortOption.PROD_BAKI -> filtered.sortedWith(
                compareByDescending<ReportItemOption> { it.productionRemainingQty }
                    .thenByDescending { it.deliveryRemainingQty }
                    .thenByDescending { it.totalOrderedQty }
            )
            ItemSortOption.NAME_ASC -> filtered.sortedBy { it.itemName.lowercase() }
        }
    }

    val aggregateOrdered = remember(displayedItems) { displayedItems.sumOf { it.totalOrderedQty } }
    val aggregateProduced = remember(displayedItems) { displayedItems.sumOf { it.totalProducedQty } }
    val aggregateDelivered = remember(displayedItems) { displayedItems.sumOf { it.totalDeliveredQty } }
    val aggregateProdBaki = remember(displayedItems) { displayedItems.sumOf { it.productionRemainingQty } }
    val aggregateSell = remember(displayedItems) { displayedItems.sumOf { it.totalBilledAmount } }
    val aggregateCollected = remember(displayedItems) { displayedItems.sumOf { it.estCollectedAmount } }
    val aggregateDueTaka = remember(displayedItems) { displayedItems.sumOf { it.dueAmount } }
    val aggregateCompanyCourier = remember(displayedItems) { displayedItems.sumOf { it.companyCourierCharge } }
    val aggregateNetBalance = remember(displayedItems) { displayedItems.sumOf { it.netAccountBalance } }
    val aggregateCost = remember(displayedItems) { displayedItems.sumOf { it.totalCostAmount } }
    val aggregateGrossProfit = remember(displayedItems) { displayedItems.sumOf { it.grossProfitAmount } }
    val aggregateNetProfit = remember(displayedItems) { displayedItems.sumOf { it.netProfitAfterCourier } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("items_screen")
    ) {
        // Scope Bar: All Time vs By Date
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                FilterChip(
                    selected = useAllTime,
                    onClick = { useAllTime = true },
                    label = { Text("All Time (${dashboard.allOrders.size} ord)") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Inventory2,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                        selectedLabelColor = NeonCyan,
                        selectedLeadingIconColor = NeonCyan,
                        containerColor = GlassNavySurface,
                        labelColor = TextIcePrimary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("items_scope_all_time")
                )
            }
            item {
                FilterChip(
                    selected = !useAllTime,
                    onClick = {
                        if (useAllTime) {
                            useAllTime = false
                        } else {
                            showDatePicker = true
                        }
                    },
                    label = {
                        Text(
                            if (useAllTime) "Filter Date"
                            else "Date: ${DateKeyUtils.formatDisplay(customDateKey)}"
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyberPurple.copy(alpha = 0.22f),
                        selectedLabelColor = NeonCyan,
                        selectedLeadingIconColor = NeonCyan,
                        containerColor = GlassNavySurface,
                        labelColor = TextIcePrimary
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("items_scope_by_date")
                )
            }
            if (!useAllTime) {
                item {
                    FilledTonalButton(
                        onClick = { showDatePicker = true },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = GlassNavyElevated,
                            contentColor = NeonCyan
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("items_change_date_button")
                    ) {
                        Text("Pick Date")
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Aggregate Summary Card
            item(key = "items_aggregate_summary") {
                GlassNeonCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("items_summary_banner"),
                    borderStart = NeonCyan.copy(alpha = 0.7f),
                    borderEnd = NeonEmerald.copy(alpha = 0.65f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "All Items Live Summary",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextIcePrimary
                                )
                                Text(
                                    text = if (useAllTime) {
                                        "${displayedItems.size} items • Full history across orders & production"
                                    } else {
                                        "${displayedItems.size} items • Date ${DateKeyUtils.formatDisplay(customDateKey)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextNebulaMuted
                                )
                            }
                            StatusBadge(
                                label = "${displayedItems.size} Items",
                                bgColor = StatusInfoBg,
                                fgColor = StatusInfoFg
                            )
                        }

                        // Aggregate Qty Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryMetricPill(
                                label = "Ordered",
                                value = DateKeyUtils.formatQty(aggregateOrdered),
                                accent = NeonCyan,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryMetricPill(
                                label = "Produced",
                                value = DateKeyUtils.formatQty(aggregateProduced),
                                accent = CyberPurple,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryMetricPill(
                                label = "Delivered",
                                value = DateKeyUtils.formatQty(aggregateDelivered),
                                accent = NeonEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryMetricPill(
                                label = "Prod Due",
                                value = DateKeyUtils.formatQty(aggregateProdBaki),
                                accent = if (aggregateProdBaki > 0.001) PrestigeGold else NeonEmerald,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Aggregate Finance Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SummaryMetricPill(
                                label = "Total Sell",
                                value = DateKeyUtils.formatCurrency(aggregateSell),
                                accent = NeonCyan,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryMetricPill(
                                label = "Collected",
                                value = DateKeyUtils.formatCurrency(aggregateCollected),
                                accent = NeonEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryMetricPill(
                                label = "Due Amount",
                                value = DateKeyUtils.formatCurrency(aggregateDueTaka),
                                accent = if (aggregateDueTaka > 0.01) NeonRose else NeonEmerald,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (aggregateCost > 0.01 || aggregateGrossProfit != 0.0 || aggregateNetProfit != 0.0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SummaryMetricPill(
                                    label = "Item Cost",
                                    value = DateKeyUtils.formatCurrency(aggregateCost),
                                    accent = PrestigeGold,
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryMetricPill(
                                    label = "Gross Profit",
                                    value = DateKeyUtils.formatCurrency(aggregateGrossProfit),
                                    accent = if (aggregateGrossProfit >= 0.0) NeonEmerald else NeonRose,
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryMetricPill(
                                    label = "Net Profit",
                                    value = DateKeyUtils.formatCurrency(aggregateNetProfit),
                                    accent = if (aggregateNetProfit >= 0.0) NeonCyan else NeonRose,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (aggregateCompanyCourier > 0.01) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Own Courier Cost: ${DateKeyUtils.formatCurrency(aggregateCompanyCourier)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = PrestigeGold
                                )
                                Text(
                                    text = "Net Balance: ${DateKeyUtils.formatCurrency(aggregateNetBalance)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = if (aggregateNetBalance >= 0.0) NeonEmerald else NeonRose
                                )
                            }
                        }
                    }
                }
            }

            // Status Filter Chips
            item(key = "items_filter_row") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(ItemStatusFilter.entries) { filter ->
                        val count = when (filter) {
                            ItemStatusFilter.ALL -> searchedItems.size
                            ItemStatusFilter.PROD_BAKI -> prodBakiCount
                            ItemStatusFilter.DUE_TAKA -> dueTakaCount
                            ItemStatusFilter.CLEARED -> clearedCount
                        }
                        val accent = when (filter) {
                            ItemStatusFilter.ALL -> NeonCyan
                            ItemStatusFilter.PROD_BAKI -> PrestigeGold
                            ItemStatusFilter.DUE_TAKA -> NeonRose
                            ItemStatusFilter.CLEARED -> NeonEmerald
                        }
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter },
                            label = { Text("${filter.label} ($count)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.22f),
                                selectedLabelColor = accent,
                                containerColor = GlassNavySurface,
                                labelColor = TextIcePrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(filter.tag)
                        )
                    }
                }
            }

            // Sort Chips
            item(key = "items_sort_row") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SwapVert,
                                contentDescription = null,
                                tint = TextNebulaMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Sort:",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextNebulaMuted
                            )
                        }
                    }
                    items(ItemSortOption.entries) { sortOption ->
                        FilterChip(
                            selected = activeSort == sortOption,
                            onClick = { activeSort = sortOption },
                            label = { Text(sortOption.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonBlue.copy(alpha = 0.25f),
                                selectedLabelColor = NeonCyan,
                                containerColor = CosmicNavySurface,
                                labelColor = TextNebulaMuted
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(sortOption.tag)
                        )
                    }
                }
            }

            if (displayedItems.isEmpty()) {
                item(key = "items_empty_state") {
                    val hasAnyOrders = dashboard.allOrders.isNotEmpty() || dashboard.allProductions.isNotEmpty()
                    EmptyLedgerCard(
                        title = if (hasAnyOrders) "No matching items found" else "No item records yet",
                        subtitle = if (hasAnyOrders) {
                            "Try switching to All Time, clearing search text, or selecting 'All Items'."
                        } else {
                            "Create your first order or production batch to see ordered, produced, delivered, sell, due, and remaining production per item."
                        },
                        actionLabel = if (hasAnyOrders && (activeFilter != ItemStatusFilter.ALL || !useAllTime)) {
                            "Show All Items (All Time)"
                        } else {
                            "Go to Orders"
                        },
                        onActionClick = {
                            if (hasAnyOrders && (activeFilter != ItemStatusFilter.ALL || !useAllTime)) {
                                activeFilter = ItemStatusFilter.ALL
                                useAllTime = true
                            } else {
                                onGoToOrders()
                            }
                        }
                    )
                }
            } else {
                items(
                    items = displayedItems,
                    key = { it.key }
                ) { item ->
                    ItemDetailSummaryCard(
                        item = item,
                        onOpenLedger = { onOpenItemLedger(item.key) }
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toUtcMillis(customDateKey)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            customDateKey = DateKeyUtils.fromUtcMillis(millis)
                            useAllTime = false
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Apply")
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ItemDetailSummaryCard(
    item: ReportItemOption,
    onOpenLedger: () -> Unit
) {
    val hasProdBaki = item.productionRemainingQty > 0.001
    val hasDelivBaki = item.deliveryRemainingQty > 0.001
    val hasPayDue = item.dueAmount > 0.01

    val (badgeLabel, badgeBg, badgeFg) = when {
        hasProdBaki && hasPayDue -> Triple("Prod & Pay Due", StatusDangerBg, StatusDangerFg)
        hasProdBaki -> Triple("Prod Due", StatusWarningBg, StatusWarningFg)
        hasDelivBaki -> Triple("Deliv Pending", StatusInfoBg, StatusInfoFg)
        hasPayDue -> Triple("Due Amount", StatusWarningBg, StatusWarningFg)
        else -> Triple("Cleared", StatusSuccessBg, StatusSuccessFg)
    }

    val cardBorderStart = when {
        hasProdBaki -> PrestigeGold.copy(alpha = 0.72f)
        hasPayDue -> NeonRose.copy(alpha = 0.65f)
        else -> NeonEmerald.copy(alpha = 0.65f)
    }

    GlassNeonCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("item_summary_card_${item.key}"),
        borderStart = cardBorderStart,
        borderEnd = NeonCyan.copy(alpha = 0.5f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Header: Item Name, Meta, and Status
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
                            text = item.itemName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextIcePrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = NeonCyan.copy(alpha = 0.14f),
                            border = BorderStroke(0.8.dp, NeonCyan.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = item.unit,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = NeonCyan,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = buildString {
                            append("${item.ordersCount} order(s)")
                            append(" • ${item.batchesCount} batch(es)")
                            if (item.customersCount > 0) {
                                append(" • ${item.customersCount} customer(s)")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextNebulaMuted
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))
                StatusBadge(label = badgeLabel, bgColor = badgeBg, fgColor = badgeFg)
            }

            // Brand / Size Metadata Pills
            if (item.brandTypes.isNotEmpty() || item.sizes.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item.brandTypes.forEach { brand ->
                        val brandAccent = if (brand.equals("Branded", ignoreCase = true)) NeonCyan else PrestigeGold
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = brandAccent.copy(alpha = 0.14f),
                            border = BorderStroke(0.8.dp, brandAccent.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = brand,
                                style = MaterialTheme.typography.labelSmall,
                                color = brandAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    item.sizes.take(4).forEach { sz ->
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = GlassNavyElevated,
                            border = BorderStroke(0.8.dp, TextNebulaMuted.copy(alpha = 0.3f))
                        ) {
                            Text(
                                text = "Size: $sz",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextIcePrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // 4-Metric Quantity Grid: Ordered, Produced, Delivered, Prod Baki
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ItemQuantityStatTile(
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        label = "Ordered Qty",
                        value = "${DateKeyUtils.formatQty(item.totalOrderedQty)} ${item.unit}",
                        accent = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                    ItemQuantityStatTile(
                        icon = Icons.Outlined.Factory,
                        label = "Produced Qty",
                        value = "${DateKeyUtils.formatQty(item.totalProducedQty)} ${item.unit}",
                        accent = CyberPurple,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ItemQuantityStatTile(
                        icon = Icons.Outlined.LocalShipping,
                        label = "Delivered Qty",
                        value = "${DateKeyUtils.formatQty(item.totalDeliveredQty)} ${item.unit}",
                        accent = NeonEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    ItemQuantityStatTile(
                        icon = if (hasProdBaki) Icons.Outlined.Schedule else Icons.Outlined.CheckCircle,
                        label = "Prod Due",
                        value = "${DateKeyUtils.formatQty(item.productionRemainingQty)} ${item.unit}",
                        accent = if (hasProdBaki) PrestigeGold else NeonEmerald,
                        highlighted = hasProdBaki,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Dual Progress Bars (Production & Delivery)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Production Progress (${(item.productionProgressFraction * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextNebulaMuted
                    )
                    Text(
                        text = "Deliv Due: ${DateKeyUtils.formatQty(item.deliveryRemainingQty)} ${item.unit}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = if (hasDelivBaki) NeonCyan else NeonEmerald
                    )
                }
                LinearProgressIndicator(
                    progress = { item.productionProgressFraction },
                    color = CyberPurple,
                    trackColor = GlassNavyElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(100.dp))
                )
                LinearProgressIndicator(
                    progress = { item.deliveryProgressFraction },
                    color = NeonEmerald,
                    trackColor = GlassNavyElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(100.dp))
                )
            }

            HorizontalDivider(color = GlassNavyElevated)

            // Financial Summary Box: Total Sell, Collected, Due Taka
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DeepNavyBg.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, GlassNavyElevated)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ItemFinanceColumn(
                            label = "Total Sell",
                            amount = DateKeyUtils.formatCurrency(item.totalBilledAmount),
                            color = TextIcePrimary,
                            modifier = Modifier.weight(1f)
                        )
                        ItemFinanceColumn(
                            label = "Collected",
                            amount = DateKeyUtils.formatCurrency(item.estCollectedAmount),
                            color = NeonEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        ItemFinanceColumn(
                            label = "Due Amount",
                            amount = DateKeyUtils.formatCurrency(item.dueAmount),
                            color = if (hasPayDue) NeonRose else NeonEmerald,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (item.hasProfitData) {
                        HorizontalDivider(color = GlassNavyElevated.copy(alpha = 0.7f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val leftLabel = buildString {
                                if (item.totalCostAmount > 0.01) {
                                    append("Cost: ${DateKeyUtils.formatCurrency(item.totalCostAmount)}")
                                }
                                if (item.percentBasedGrossProfit > 0.009) {
                                    if (isNotEmpty()) append(" • ")
                                    append("Sell %: +${DateKeyUtils.formatCurrency(item.percentBasedGrossProfit)}")
                                }
                                if (isNotEmpty()) append(" • ")
                                append("Gross: ${DateKeyUtils.formatCurrency(item.grossProfitAmount)}")
                            }
                            Text(
                                text = leftLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = PrestigeGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Profit: ${DateKeyUtils.formatCurrency(item.netProfitAfterCourier)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (item.netProfitAfterCourier >= 0.0) NeonEmerald else NeonRose
                            )
                        }
                    }

                    if (item.companyCourierCharge > 0.01 || item.customerCourierCharge > 0.01) {
                        HorizontalDivider(color = GlassNavyElevated.copy(alpha = 0.7f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Courier Own: ${DateKeyUtils.formatCurrency(item.companyCourierCharge)} • Cust: ${DateKeyUtils.formatCurrency(item.customerCourierCharge)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextNebulaMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Net: ${DateKeyUtils.formatCurrency(item.netAccountBalance)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (item.netAccountBalance >= 0.0) NeonCyan else NeonRose
                            )
                        }
                    }
                }
            }

            // Drill into full item ledger in Reports
            FilledTonalButton(
                onClick = onOpenLedger,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = NeonBlue.copy(alpha = 0.22f),
                    contentColor = NeonCyan
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("item_ledger_button_${item.key}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Assessment,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Item Full Ledger & Report",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DeepNavyBg.copy(alpha = 0.65f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextNebulaMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ItemQuantityStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) accent.copy(alpha = 0.14f) else GlassNavySurface.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (highlighted) 1.dp else 0.8.dp,
            color = accent.copy(alpha = if (highlighted) 0.65f else 0.32f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextNebulaMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    color = if (highlighted) accent else TextIcePrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ItemFinanceColumn(
    label: String,
    amount: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (label == "Due Amount") {
                Icon(
                    imageVector = Icons.Outlined.Payments,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextNebulaMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = amount,
            style = MaterialTheme.typography.titleSmall,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
