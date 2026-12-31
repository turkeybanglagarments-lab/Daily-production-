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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiUiState
import com.example.data.model.CustomerOrder
import com.example.data.model.CustomerProfile
import com.example.data.model.DailyExpense
import com.example.data.model.DailyProductionLog
import com.example.data.model.DashboardSearchAction
import com.example.data.model.DashboardSearchSection
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryPaymentTerm
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.OrderStatus
import com.example.data.model.ProductionBatch
import com.example.data.model.QcRecord
import com.example.data.model.RawMaterialEntry
import com.example.ui.components.DashboardUniversalSearchSection
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.ErpCollectedAmountCard
import com.example.ui.components.ErpCompactModulePulseGrid
import com.example.ui.components.ErpEnterpriseMetrics
import com.example.ui.components.ErpOrderSummaryCard
import com.example.ui.components.ErpPipelineFlowCard
import com.example.ui.components.ErpPreviousDueAlertCard
import com.example.ui.components.ErpProfitSummaryCard
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.deliveryStatusColors
import com.example.ui.components.orderStatusColors
import com.example.ui.components.paymentStatusColors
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
    searchAiState: AiUiState = AiUiState.Idle,
    onAskSearchAiFormat: (query: String, matchedContext: String) -> Unit = { _, _ -> },
    onClearSearchAi: () -> Unit = {},
    onToggleAllDates: () -> Unit,
    onAddOrderClick: () -> Unit,
    onAddProductionClick: () -> Unit,
    onAddDailyProductionClick: () -> Unit = {},
    onAddRawMaterialInClick: () -> Unit = {},
    onAddRawMaterialOutClick: () -> Unit = {},
    onAddQcClick: () -> Unit = {},
    onAddCustomerClick: () -> Unit,
    onAddExpenseClick: () -> Unit = {},
    onEditProfitSettingsClick: () -> Unit = {},
    onOpenReports: () -> Unit,
    onOpenDueList: () -> Unit,
    onOpenAiHub: () -> Unit,
    onOpenSecurityVault: () -> Unit,
    onNavigateOrders: () -> Unit,
    onNavigateProduction: () -> Unit,
    onNavigateDailyProduction: () -> Unit = {},
    onNavigateRawMaterial: () -> Unit = {},
    onNavigateQc: () -> Unit = {},
    onNavigateDelivery: () -> Unit,
    onNavigateBankMobile: () -> Unit = {},
    onNavigateCustomers: () -> Unit,
    onNavigateItems: () -> Unit = {},
    onEditOrder: (CustomerOrder) -> Unit,
    onEditExpense: (DailyExpense) -> Unit = {},
    onEditProduction: (ProductionBatch) -> Unit,
    onEditDailyProduction: (DailyProductionLog) -> Unit = {},
    onEditRawMaterial: (RawMaterialEntry) -> Unit = {},
    onEditQc: (QcRecord) -> Unit = {},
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
        dashboard.allDailyProductions.isNotEmpty() ||
        dashboard.allRawMaterialEntries.isNotEmpty() ||
        dashboard.allQcRecords.isNotEmpty() ||
        dashboard.allDeliveries.isNotEmpty() ||
        dashboard.allCustomers.isNotEmpty()

    val showingGlobalOrdersFallback = !dashboard.showAllDates &&
        dashboard.orders.isEmpty() &&
        dashboard.allOrders.isNotEmpty()
    val ordersPreview = (if (dashboard.orders.isNotEmpty()) dashboard.orders else dashboard.allOrders)
        .filter { it.orderStatus != OrderStatus.CANCELLED }
        .take(3)

    val showingGlobalDelivsFallback = !dashboard.showAllDates &&
        dashboard.deliveries.isEmpty() &&
        dashboard.allDeliveries.isNotEmpty()
    val deliveriesPreview = (if (dashboard.deliveries.isNotEmpty()) dashboard.deliveries else dashboard.allDeliveries)
        .sortedBy { it.deliveryStatus == DeliveryStatus.DELIVERED }
        .take(3)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("erp_dashboard_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 0. Universal Full-App Text & Voice Command Search
        item(key = "dashboard_universal_search") {
            DashboardUniversalSearchSection(
                dashboard = dashboard,
                searchAiState = searchAiState,
                onAskAiFormat = onAskSearchAiFormat,
                onClearAiState = onClearSearchAi,
                onExecuteAction = { action ->
                    when (action) {
                        is DashboardSearchAction.EditOrder -> onEditOrder(action.order)
                        is DashboardSearchAction.EditProduction -> onEditProduction(action.batch)
                        is DashboardSearchAction.EditDailyProduction -> onEditDailyProduction(action.log)
                        is DashboardSearchAction.EditQc -> onEditQc(action.record)
                        is DashboardSearchAction.EditRawMaterial -> onEditRawMaterial(action.entry)
                        is DashboardSearchAction.EditDelivery -> onEditDelivery(action.delivery)
                        is DashboardSearchAction.EditExpense -> onEditExpense(action.expense)
                        is DashboardSearchAction.CreateOrderForCustomer -> onCreateOrderForCustomer(action.customer)
                        is DashboardSearchAction.OpenSection -> when (action.section) {
                            DashboardSearchSection.ORDER -> onNavigateOrders()
                            DashboardSearchSection.PRODUCTION -> onNavigateProduction()
                            DashboardSearchSection.DAILY_PROD -> onNavigateDailyProduction()
                            DashboardSearchSection.QC -> onNavigateQc()
                            DashboardSearchSection.RAW_MATERIAL -> onNavigateRawMaterial()
                            DashboardSearchSection.DELIVERY -> onNavigateDelivery()
                            DashboardSearchSection.EXPENSE -> onNavigateBankMobile()
                            DashboardSearchSection.CUSTOMER -> onNavigateCustomers()
                            DashboardSearchSection.ITEM_CATALOG -> onNavigateItems()
                            DashboardSearchSection.BANK_MOBILE -> onNavigateBankMobile()
                        }
                    }
                }
            )
        }

        // 1. Executive Command Banner (Primary Snapshot)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        width = 1.2.dp,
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
                                    CosmicNavySurface.copy(alpha = 0.78f),
                                    Color(0xFF070F28).copy(alpha = 0.94f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                value = DateKeyUtils.formatCurrency(metrics.allDeliverySalesValue),
                                subValue = "${metrics.allDeliveriesCount} delivered dispatches",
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
                                label = "Order Prod",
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

        // 2. Total Orders & Order Amount (Today / Month / Date to Date / Start to Till)
        item {
            ErpOrderSummaryCard(
                dashboard = dashboard,
                onAddOrderClick = onAddOrderClick,
                onNavigateOrders = onNavigateOrders
            )
        }

        // 3. Collected Amount Spotlight, Bank/Mobile & Recent Collections
        item {
            ErpCollectedAmountCard(
                metrics = metrics,
                dashboard = dashboard,
                onOpenDueList = onOpenDueList,
                onOpenBankMobile = onNavigateBankMobile,
                onOpenOrderById = { orderId ->
                    dashboard.allOrders.firstOrNull { it.id == orderId }?.let(onEditOrder)
                        ?: onOpenDueList()
                }
            )
        }

        // 4. Net Profit & Daily Expenses
        item {
            ErpProfitSummaryCard(
                metrics = metrics,
                dashboard = dashboard,
                onAddExpenseClick = onAddExpenseClick,
                onEditExpense = onEditExpense,
                onEditProfitSettingsClick = onEditProfitSettingsClick
            )
        }

        // 5. Operations Pipeline Flow (Orders -> Floor -> Transit -> Delivered)
        item {
            ErpPipelineFlowCard(
                metrics = metrics,
                onNavigateOrders = onNavigateOrders,
                onNavigateProduction = onNavigateProduction,
                onNavigateDelivery = onNavigateDelivery
            )
        }

        // Optional Alert: Pending Customer Production Dues
        if (metrics.prevDueCustomersCount > 0) {
            item {
                ErpPreviousDueAlertCard(
                    metrics = metrics,
                    onNavigateProduction = onNavigateProduction
                )
            }
        }

        // 6. Compact 2x2 Factory & Stock Pulse (Daily Prod, QC, Raw Material, Items & Clients)
        item {
            ErpCompactModulePulseGrid(
                metrics = metrics,
                dashboard = dashboard,
                onAddDailyProductionClick = onAddDailyProductionClick,
                onNavigateDailyProduction = onNavigateDailyProduction,
                onAddQcClick = onAddQcClick,
                onNavigateQc = onNavigateQc,
                onAddRawMaterialInClick = onAddRawMaterialInClick,
                onAddRawMaterialOutClick = onAddRawMaterialOutClick,
                onNavigateRawMaterial = onNavigateRawMaterial,
                onNavigateItems = onNavigateItems,
                onNavigateCustomers = onNavigateCustomers
            )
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
            // 7. Active Customer Orders Queue (Top 3)
            item {
                SectionHeaderRow(
                    title = if (showingGlobalOrdersFallback) "Recent Orders" else "Customer Orders",
                    countText = if (showingGlobalOrdersFallback) {
                        "No orders on ${dashboard.selectedDateKey} • Latest ${ordersPreview.size} of ${metrics.allOrdersCount}"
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
                        contentPadding = PaddingValues(13.dp)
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
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (order.urgentDelivery) {
                                        StatusBadge("URGENT", StatusDangerBg, StatusDangerFg)
                                    }
                                    if (order.hasGiftItem) {
                                        StatusBadge(
                                            if (order.giftItemsCount == order.effectiveItems.size) "GIFT" else "GIFT (${order.giftItemsCount})",
                                            PrestigeGold.copy(alpha = 0.2f),
                                            PrestigeGold
                                        )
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
                                        text = "Adv ${DateKeyUtils.formatCurrency(order.effectivePaidAmount)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = NeonEmerald
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 8. Active Deliveries & Dispatch Queue (Top 3)
            item {
                SectionHeaderRow(
                    title = if (showingGlobalDelivsFallback) "Recent Deliveries" else "Deliveries & Dispatch",
                    countText = if (showingGlobalDelivsFallback) {
                        "No dispatches on ${dashboard.selectedDateKey} • Latest ${deliveriesPreview.size} of ${metrics.allDeliveriesCount}"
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
                        contentPadding = PaddingValues(13.dp)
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
                                val paySummary = when {
                                    delivery.effectiveDueAmount > 0.009 ->
                                        "Due ${DateKeyUtils.formatCurrency(delivery.effectiveDueAmount)}"
                                    delivery.hasGiftItem && delivery.effectiveDeliveryAmount <= 0.0 && delivery.codAmount <= 0.0 ->
                                        "Free Gift (৳0)"
                                    delivery.paymentTermType == DeliveryPaymentTerm.PAID ->
                                        "Paid ${DateKeyUtils.formatCurrency(delivery.effectivePaidAmount)}"
                                    else -> "COD ${DateKeyUtils.formatCurrency(delivery.codAmount)}"
                                }
                                Text(
                                    text = "${DateKeyUtils.formatCurrency(delivery.effectiveDeliveryAmount)} • $paySummary",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = if (delivery.effectiveDueAmount > 0.009) NeonRose else PrestigeGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusBadge(delivery.deliveryStatus.label, bg, fg)
                                    val term = delivery.paymentTermType
                                    if (term != DeliveryPaymentTerm.COD) {
                                        val tc = when (term) {
                                            DeliveryPaymentTerm.PAID -> NeonEmerald
                                            DeliveryPaymentTerm.DUE -> NeonRose
                                            DeliveryPaymentTerm.PARTIAL -> PrestigeGold
                                            DeliveryPaymentTerm.COD -> NeonCyan
                                        }
                                        StatusBadge(term.shortLabel, tc.copy(alpha = 0.2f), tc)
                                    }
                                    if (delivery.hasGiftItem) {
                                        StatusBadge(
                                            if (delivery.items.isNotEmpty() && delivery.giftItemsCount == delivery.items.size) {
                                                "GIFT"
                                            } else {
                                                "GIFT (${delivery.giftItemsCount})"
                                            },
                                            PrestigeGold.copy(alpha = 0.2f),
                                            PrestigeGold
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (delivery.deliveryStatus != DeliveryStatus.DELIVERED) {
                                FilledTonalButton(
                                    onClick = { onMarkDelivered(delivery) },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = NeonEmerald.copy(alpha = 0.22f),
                                        contentColor = NeonEmerald
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = "Mark Delivered",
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
        TextButton(
            onClick = onViewAll,
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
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
