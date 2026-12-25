package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CustomerOrder
import com.example.data.model.CustomerProfile
import com.example.data.model.DailyExpense
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryMedia
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.OrderStatus
import com.example.data.model.ProductionBatch
import com.example.data.model.ProductionStatus
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.ErpCollectedAmountCard
import com.example.ui.components.ErpEnterpriseMetrics
import com.example.ui.components.ErpExecutiveKpiGrid
import com.example.ui.components.ErpFinancialHealthCard
import com.example.ui.components.ErpPipelineFlowCard
import com.example.ui.components.ErpPreviousDueAlertCard
import com.example.ui.components.ErpProfitSummaryCard
import com.example.ui.components.FuturisticGradientButton
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.deliveryStatusColors
import com.example.ui.components.orderStatusColors
import com.example.ui.components.paymentStatusColors
import com.example.ui.components.productionStatusColors
import com.example.ui.theme.CosmicNavySurface
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.GlassNavyElevated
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

@Composable
fun OverviewScreen(
    dashboard: DailyOpsDashboardUi,
    onToggleAllDates: () -> Unit,
    onAddOrderClick: () -> Unit,
    onAddProductionClick: () -> Unit,
    onAddCustomerClick: () -> Unit,
    onAddExpenseClick: () -> Unit = {},
    onEditProfitSettingsClick: () -> Unit = {},
    onOpenReports: () -> Unit,
    onOpenDueList: () -> Unit,
    onOpenAiHub: () -> Unit,
    onOpenSecurityVault: () -> Unit,
    onNavigateOrders: () -> Unit,
    onNavigateProduction: () -> Unit,
    onNavigateDelivery: () -> Unit,
    onNavigateCustomers: () -> Unit,
    onNavigateItems: () -> Unit = {},
    onEditOrder: (CustomerOrder) -> Unit,
    onEditExpense: (DailyExpense) -> Unit = {},
    onEditProduction: (ProductionBatch) -> Unit,
    onSubmitProductionToDelivery: (ProductionBatch) -> Unit,
    onStepProduction: (ProductionBatch, Double) -> Unit,
    onEditDelivery: (DeliveryRecord) -> Unit,
    onMarkDelivered: (DeliveryRecord) -> Unit,
    onCreateOrderForCustomer: (CustomerProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = dashboard.summary
    val metrics = remember(dashboard) { ErpEnterpriseMetrics.fromDashboard(dashboard) }
    val hasAnyEnterpriseData = dashboard.allOrders.isNotEmpty() ||
        dashboard.allProductions.isNotEmpty() ||
        dashboard.allDeliveries.isNotEmpty() ||
        dashboard.allCustomers.isNotEmpty()

    val showingGlobalOrdersFallback = !dashboard.showAllDates &&
        dashboard.orders.isEmpty() &&
        dashboard.allOrders.isNotEmpty()
    val ordersPreview = (if (dashboard.orders.isNotEmpty()) dashboard.orders else dashboard.allOrders)
        .filter { it.orderStatus != OrderStatus.CANCELLED }
        .take(4)

    val showingGlobalProdsFallback = !dashboard.showAllDates &&
        dashboard.productions.isEmpty() &&
        dashboard.allProductions.isNotEmpty()
    val batchesPreview = (if (dashboard.productions.isNotEmpty()) dashboard.productions else dashboard.allProductions)
        .sortedBy { it.productionStatus == ProductionStatus.COMPLETED && it.isSubmittedToDelivery }
        .take(4)

    val showingGlobalDelivsFallback = !dashboard.showAllDates &&
        dashboard.deliveries.isEmpty() &&
        dashboard.allDeliveries.isNotEmpty()
    val deliveriesPreview = (if (dashboard.deliveries.isNotEmpty()) dashboard.deliveries else dashboard.allDeliveries)
        .sortedBy { it.deliveryStatus == DeliveryStatus.DELIVERED }
        .take(4)

    val customersPreview = dashboard.allCustomers.take(4)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("erp_dashboard_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Futuristic ERP Executive Command Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        width = 1.3.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(NeonCyan.copy(0.85f), CyberPurple.copy(0.8f), NeonBlue.copy(0.8f))
                        ),
                        shape = RoundedCornerShape(24.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_cyber_hero_1797676445946),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    CosmicNavySurface.copy(alpha = 0.76f),
                                    Color(0xFF070F28).copy(alpha = 0.93f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "DAILYOPS ERP",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = PrestigeGold
                            )
                            Text(
                                text = "Enterprise Command Center",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextIcePrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (dashboard.showAllDates) "Showing All Recorded Dates"
                                else "Active Date: ${DateKeyUtils.formatDisplay(dashboard.selectedDateKey)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonCyan.copy(alpha = 0.9f)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroMetricTile(
                                label = "Enterprise Sales",
                                value = DateKeyUtils.formatCurrency(metrics.allOrderValue),
                                subValue = "${metrics.allOrdersCount} orders total",
                                accent = NeonCyan,
                                modifier = Modifier.weight(1f)
                            )
                            HeroMetricTile(
                                label = "Collected Amount",
                                value = DateKeyUtils.formatCurrency(metrics.allPaidValue),
                                subValue = "${metrics.collectionPercent}% • Today ${DateKeyUtils.formatCurrency(metrics.collectionMetrics.todayCollected)}",
                                accent = NeonEmerald,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("hero_collected_amount_tile")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroMetricTile(
                                label = "Production",
                                value = "${metrics.productionPercent}%",
                                subValue = "${DateKeyUtils.formatQty(metrics.allProducedQty)} / ${DateKeyUtils.formatQty(metrics.allTargetQty)}",
                                accent = CyberPurple,
                                modifier = Modifier.weight(1f)
                            )
                            HeroMetricTile(
                                label = "Dispatches",
                                value = "${metrics.deliveredCount}/${metrics.allDeliveriesCount}",
                                subValue = "COD ${DateKeyUtils.formatCurrency(metrics.pendingCodAmount)}",
                                accent = PrestigeGold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 1b. Collected Amount Spotlight & Recent Collections Card
        item {
            ErpCollectedAmountCard(
                metrics = metrics,
                dashboard = dashboard,
                onOpenDueList = onOpenDueList,
                onOpenOrderById = { orderId ->
                    dashboard.allOrders.firstOrNull { it.id == orderId }?.let(onEditOrder)
                        ?: onOpenDueList()
                }
            )
        }

        // 1c. Net Profit & Daily Expenses Card
        item {
            ErpProfitSummaryCard(
                metrics = metrics,
                dashboard = dashboard,
                onAddExpenseClick = onAddExpenseClick,
                onEditExpense = onEditExpense,
                onEditProfitSettingsClick = onEditProfitSettingsClick
            )
        }

        // 2. Executive KPI Grid (All-Time + Selected Period)
        item {
            ErpExecutiveKpiGrid(
                metrics = metrics,
                dashboard = dashboard,
                onNavigateOrders = onNavigateOrders,
                onOpenDueList = onOpenDueList,
                onNavigateProduction = onNavigateProduction,
                onNavigateDelivery = onNavigateDelivery,
                onNavigateCustomers = onNavigateCustomers,
                onNavigateItems = onNavigateItems
            )
        }

        // 3. Interactive 4-Stage ERP Operations Pipeline
        item {
            ErpPipelineFlowCard(
                metrics = metrics,
                onNavigateOrders = onNavigateOrders,
                onNavigateProduction = onNavigateProduction,
                onNavigateDelivery = onNavigateDelivery
            )
        }

        // 4. Financial Collection & Settlement Visual Bar
        item {
            ErpFinancialHealthCard(
                metrics = metrics,
                onOpenReports = onOpenReports
            )
        }

        // 7. Previous Customer Production Due Alert Banner
        if (metrics.prevDueCustomersCount > 0) {
            item {
                ErpPreviousDueAlertCard(
                    metrics = metrics,
                    onNavigateProduction = onNavigateProduction
                )
            }
        }

        if (!hasAnyEnterpriseData) {
            item {
                EmptyLedgerCard(
                    title = "Welcome to DailyOps ERP",
                    subtitle = "Create your first Customer or Customer Order to launch the automated Orders -> Production -> Delivery pipeline.",
                    actionLabel = "Add First Order",
                    onActionClick = onAddOrderClick
                )
            }
        } else {
            // 8. Customer Orders Live Ledger Preview
            item {
                SectionHeaderRow(
                    title = if (showingGlobalOrdersFallback) "Recent Customer Orders" else "Customer Orders",
                    countText = if (showingGlobalOrdersFallback) {
                        "No orders on ${dashboard.selectedDateKey} • Showing latest ${ordersPreview.size} of ${metrics.allOrdersCount}"
                    } else {
                        "${dashboard.orders.size} in view • ${summary.readyOrders} ready"
                    },
                    onViewAll = onNavigateOrders
                )
            }

            if (ordersPreview.isEmpty()) {
                item { CompactInfoStrip("No active orders recorded yet.") }
            } else {
                items(ordersPreview, key = { "ov_ord_${it.id}" }) { order ->
                    val (bg, fg) = orderStatusColors(order.orderStatus)
                    val (payBg, payFg) = paymentStatusColors(order.paymentState)
                    GlassNeonCard(
                        cornerRadius = 18.dp,
                        borderStart = if (order.urgentDelivery) NeonRose.copy(0.8f) else NeonCyan.copy(0.45f),
                        borderEnd = if (order.urgentDelivery) PrestigeGold.copy(0.6f) else NeonBlue.copy(0.45f),
                        onClick = { onEditOrder(order) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = order.customerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextIcePrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${order.dateKey} • ${order.effectiveItems.size} item(s) • ${order.itemName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextNebulaMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val deadlineSummary = order.deliveryDeadlineSummary
                                if (deadlineSummary.isNotBlank()) {
                                    Text(
                                        text = deadlineSummary,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = if (order.urgentDelivery) NeonRose else PrestigeGold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (order.urgentDelivery) {
                                        StatusBadge("URGENT", StatusDangerBg, StatusDangerFg)
                                    }
                                    StatusBadge(order.orderStatus.label, bg, fg)
                                    StatusBadge(order.paymentState.label, payBg, payFg)
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = DateKeyUtils.formatCurrency(order.totalAmount),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonCyan
                                )
                                if (order.effectivePaidAmount > 0.0) {
                                    Text(
                                        text = "Paid ${DateKeyUtils.formatCurrency(order.effectivePaidAmount)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = NeonEmerald
                                    )
                                }
                                if (order.dueAmount > 0.0) {
                                    Text(
                                        text = "Due ${DateKeyUtils.formatCurrency(order.dueAmount)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = PrestigeGold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 9. Production Floor Preview
            item {
                SectionHeaderRow(
                    title = if (showingGlobalProdsFallback) "Recent Production Floor" else "Production Floor",
                    countText = if (showingGlobalProdsFallback) {
                        "No batches on ${dashboard.selectedDateKey} • Showing latest ${batchesPreview.size} of ${metrics.allBatchesCount}"
                    } else {
                        "${summary.completedBatches}/${summary.totalBatches} batches done"
                    },
                    onViewAll = onNavigateProduction
                )
            }

            if (batchesPreview.isEmpty()) {
                item { CompactInfoStrip("No production batches logged yet.") }
            } else {
                items(batchesPreview, key = { "ov_prod_${it.id}" }) { batch ->
                    val (bg, fg) = productionStatusColors(batch.productionStatus)
                    GlassNeonCard(
                        cornerRadius = 18.dp,
                        borderStart = if (batch.urgentDelivery) NeonRose.copy(0.8f) else CyberPurple.copy(0.5f),
                        borderEnd = if (batch.urgentDelivery) PrestigeGold.copy(0.6f) else NeonBlue.copy(0.5f),
                        onClick = { onEditProduction(batch) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (batch.customerName.isNotBlank()) "${batch.customerName} • ${batch.productName}" else batch.productName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextIcePrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${batch.dateKey} • ${DateKeyUtils.formatQty(batch.producedQty)} / ${DateKeyUtils.formatQty(batch.targetQty)} ${batch.unit}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = NeonCyan
                                    )
                                    val batchDeadline = batch.deliveryDeadlineSummary
                                    if (batchDeadline.isNotBlank()) {
                                        Text(
                                            text = batchDeadline,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = if (batch.urgentDelivery) NeonRose else PrestigeGold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (batch.urgentDelivery) {
                                        StatusBadge("URGENT", StatusDangerBg, StatusDangerFg)
                                    }
                                    StatusBadge(batch.productionStatus.label, bg, fg)
                                }
                            }
                            LinearProgressIndicator(
                                progress = { batch.progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(100.dp)),
                                color = NeonCyan,
                                trackColor = GlassNavyElevated
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = { onStepProduction(batch, 1.0) },
                                    border = BorderStroke(1.dp, NeonCyan.copy(0.5f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("+1 ${batch.unit}", color = NeonCyan)
                                }
                                FuturisticGradientButton(
                                    text = when {
                                        batch.readyToDeliverQty > 0.0 && batch.isSubmittedToDelivery ->
                                            "Dispatch (${DateKeyUtils.formatQty(batch.readyToDeliverQty)})"
                                        batch.isSubmittedToDelivery ->
                                            "New Dispatch (#${batch.deliveryCount + 1})"
                                        else -> "To Delivery"
                                    },
                                    icon = Icons.Outlined.LocalShipping,
                                    gradientColors = listOf(NeonBlue, CyberPurple),
                                    contentColor = Color.White,
                                    onClick = { onSubmitProductionToDelivery(batch) },
                                    modifier = Modifier.weight(1.4f)
                                )
                            }
                        }
                    }
                }
            }

            // 10. Logistics & Delivery Queue Preview
            item {
                SectionHeaderRow(
                    title = if (showingGlobalDelivsFallback) "Recent Deliveries & Dispatch" else "Deliveries & Dispatch",
                    countText = if (showingGlobalDelivsFallback) {
                        "No dispatches on ${dashboard.selectedDateKey} • Showing latest ${deliveriesPreview.size} of ${metrics.allDeliveriesCount}"
                    } else {
                        "${summary.outForDeliveryCount} in transit • ${summary.deliveredCount} delivered"
                    },
                    onViewAll = onNavigateDelivery
                )
            }

            if (deliveriesPreview.isEmpty()) {
                item {
                    CompactInfoStrip("Submit produced quantities in Production to create deliveries.")
                }
            } else {
                items(deliveriesPreview, key = { "ov_del_${it.id}" }) { delivery ->
                    val (bg, fg) = deliveryStatusColors(delivery.deliveryStatus)
                    GlassNeonCard(
                        cornerRadius = 18.dp,
                        borderStart = PrestigeGold.copy(0.45f),
                        borderEnd = NeonCyan.copy(0.45f),
                        onClick = { onEditDelivery(delivery) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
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
                                    text = "${delivery.dateKey} • ${delivery.itemsSummary}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextNebulaMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val mediaText = if (delivery.hasCourierDetails) {
                                    buildList {
                                        add("Courier: ${delivery.courierName.ifBlank { "Courier" }}")
                                        delivery.courierBranch.trim().takeIf { it.isNotBlank() }?.let { add("Branch: $it") }
                                        delivery.courierSlipNo.trim().takeIf { it.isNotBlank() }?.let { add("Challan/Inv: $it") }
                                        if (delivery.conditionEnabled) {
                                            val condAmt = DateKeyUtils.formatCurrency(
                                                if (delivery.conditionAmount > 0.0) delivery.conditionAmount else delivery.codAmount
                                            )
                                            val condStatus = if (delivery.conditionReceived) {
                                                "Received: ${DateKeyUtils.formatDisplay(delivery.conditionReceivedDate)}"
                                            } else {
                                                "Pending"
                                            }
                                            add("Cond $condAmt ($condStatus)")
                                        }
                                    }.joinToString(" • ")
                                } else {
                                    "Rider: ${delivery.driverName.ifBlank { "Unassigned" }}"
                                }
                                val feeNote = if (delivery.deliveryFee > 0.0) {
                                    " • Fee ${DateKeyUtils.formatCurrency(delivery.deliveryFee)} (${delivery.chargePayer.shortLabel})"
                                } else ""
                                Text(
                                    text = "$mediaText$feeNote • COD ${DateKeyUtils.formatCurrency(delivery.codAmount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrestigeGold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                StatusBadge(delivery.deliveryStatus.label, bg, fg)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (delivery.deliveryStatus != DeliveryStatus.DELIVERED) {
                                FilledTonalButton(
                                    onClick = { onMarkDelivered(delivery) },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = NeonEmerald.copy(alpha = 0.22f),
                                        contentColor = NeonEmerald
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Done")
                                }
                            }
                        }
                    }
                }
            }

            // 10b. Total Items Breakdown Preview
            if (metrics.itemOptions.isNotEmpty()) {
                item {
                    SectionHeaderRow(
                        title = "Total Items Breakdown",
                        countText = "${metrics.trackedItemsCount} items • Ord ${DateKeyUtils.formatQty(metrics.totalItemsOrderedQty)} • Prod ${DateKeyUtils.formatQty(metrics.totalItemsProducedQty)} • Deliv ${DateKeyUtils.formatQty(metrics.totalItemsDeliveredQty)}",
                        onViewAll = onNavigateItems
                    )
                }
                items(metrics.itemOptions.take(4), key = { "ov_item_${it.key}" }) { itemOpt ->
                    GlassNeonCard(
                        cornerRadius = 16.dp,
                        borderStart = NeonCyan.copy(0.55f),
                        borderEnd = CyberPurple.copy(0.45f),
                        onClick = onNavigateItems,
                        contentPadding = PaddingValues(13.dp),
                        modifier = Modifier.testTag("ov_item_card_${itemOpt.key}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${itemOpt.itemName} (${itemOpt.unit})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextIcePrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Order ${DateKeyUtils.formatQty(itemOpt.totalOrderedQty)} • Prod ${DateKeyUtils.formatQty(itemOpt.totalProducedQty)} • Deliv ${DateKeyUtils.formatQty(itemOpt.totalDeliveredQty)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = DateKeyUtils.formatCurrency(itemOpt.totalBilledAmount),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = PrestigeGold
                                )
                                Text(
                                    text = if (itemOpt.dueAmount > 0.01) {
                                        "Due ${DateKeyUtils.formatCurrency(itemOpt.dueAmount)}"
                                    } else {
                                        "Settled"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = if (itemOpt.dueAmount > 0.01) NeonRose else NeonEmerald
                                )
                            }
                        }
                    }
                }
            }

            // 11. Customer Directory Snapshot
            if (customersPreview.isNotEmpty()) {
                item {
                    SectionHeaderRow(
                        title = "Saved Customers Directory",
                        countText = "${metrics.customersCount} total customers saved",
                        onViewAll = onNavigateCustomers
                    )
                }
                items(customersPreview, key = { "ov_cust_${it.id}" }) { customer ->
                    GlassNeonCard(
                        cornerRadius = 16.dp,
                        borderStart = PrestigeGold.copy(0.45f),
                        borderEnd = CyberPurple.copy(0.45f),
                        onClick = onNavigateCustomers,
                        contentPadding = PaddingValues(13.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = customer.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextIcePrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (customer.businessType.isNotBlank()) {
                                        StatusBadge(
                                            label = customer.businessType,
                                            bgColor = CyberPurple.copy(alpha = 0.22f),
                                            fgColor = NeonCyan
                                        )
                                    }
                                    if (customer.defaultProfitPercent > 0.0) {
                                        StatusBadge(
                                            label = "Profit ${DateKeyUtils.formatQty(customer.defaultProfitPercent)}%",
                                            bgColor = NeonEmerald.copy(alpha = 0.2f),
                                            fgColor = NeonEmerald
                                        )
                                    }
                                }
                                val sub = listOfNotNull(
                                    customer.phone.takeIf { it.isNotBlank() },
                                    customer.address.takeIf { it.isNotBlank() }
                                ).joinToString(" • ")
                                if (sub.isNotBlank()) {
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextNebulaMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = { onCreateOrderForCustomer(customer) },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = NeonCyan.copy(alpha = 0.18f),
                                    contentColor = NeonCyan
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddShoppingCart,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Order")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetricTile(
    label: String,
    value: String,
    subValue: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = GlassNavyElevated.copy(alpha = 0.58f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.44f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                color = TextIcePrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subValue,
                style = MaterialTheme.typography.bodySmall,
                color = TextNebulaMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickCreateButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassNeonCard(
        cornerRadius = 15.dp,
        borderStart = accent.copy(0.65f),
        borderEnd = CyberPurple.copy(0.45f),
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 11.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextIcePrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    countText: String,
    onViewAll: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextIcePrimary
            )
            Text(
                text = countText,
                style = MaterialTheme.typography.bodySmall,
                color = TextNebulaMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        TextButton(onClick = onViewAll) {
            Text("View all", color = NeonCyan)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun CompactInfoStrip(text: String) {
    GlassNeonCard(
        cornerRadius = 14.dp,
        borderStart = GlassNavyElevated,
        borderEnd = GlassNavyElevated,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = TextNebulaMuted
        )
    }
}
