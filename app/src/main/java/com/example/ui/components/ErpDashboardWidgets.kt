package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Percent
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CollectionMetricsSummary
import com.example.data.model.DailyExpense
import com.example.data.model.DailyProductionLedgerCalculator
import com.example.data.model.DailyProductionLedgerSummary
import com.example.data.model.DashboardCollectionCalculator
import com.example.data.model.DashboardOrderRange
import com.example.data.model.DashboardOrderSummaryCalculator
import com.example.data.model.DashboardProfitCalculator
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryMedia
import com.example.data.model.DeliveryStatus
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductionStatus
import com.example.data.model.ProfitMetricsSummary
import com.example.reports.ReportDataBuilder
import com.example.reports.ReportItemOption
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
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted
import com.example.ui.viewmodel.DailyOpsDashboardUi

data class ErpEnterpriseMetrics(
    val allOrdersCount: Int,
    val activeOrdersCount: Int,
    val readyOrdersCount: Int,
    val allOrderValue: Double,
    val allDeliverySalesValue: Double,
    val allDeliveryDueValue: Double,
    val allPaidValue: Double,
    val allDueValue: Double,
    val dueOrdersCount: Int,
    val collectionPercent: Int,
    val allBatchesCount: Int,
    val pendingBatchesCount: Int,
    val completedBatchesCount: Int,
    val allTargetQty: Double,
    val allProducedQty: Double,
    val productionPercent: Int,
    val allDeliveriesCount: Int,
    val activeDeliveriesCount: Int,
    val deliveredCount: Int,
    val pendingCodAmount: Double,
    val deferredDeliveryDueAmount: Double,
    val dueDeliveriesCount: Int,
    val conditionTotalAmount: Double,
    val totalCourierCharge: Double,
    val companyCourierCharge: Double,
    val customerCourierCharge: Double,
    val netAccountBalance: Double,
    val riderCount: Int,
    val courierCount: Int,
    val customersCount: Int,
    val prevDueCustomersCount: Int,
    val prevDueTotalQty: Double,
    val itemOptions: List<ReportItemOption>,
    val trackedItemsCount: Int,
    val totalItemsOrderedQty: Double,
    val totalItemsProducedQty: Double,
    val totalItemsDeliveredQty: Double,
    val collectionMetrics: CollectionMetricsSummary,
    val profitMetrics: ProfitMetricsSummary,
    val dailyProductionSummary: DailyProductionLedgerSummary
) {
    companion object {
        fun fromDashboard(dashboard: DailyOpsDashboardUi): ErpEnterpriseMetrics {
            val orders = dashboard.allOrders
            val nonCancelled = orders.filter { it.orderStatus != OrderStatus.CANCELLED }
            val cancelledOrderIds = orders.filter { it.orderStatus == OrderStatus.CANCELLED }.map { it.id }.toSet()
            val totalVal = nonCancelled.sumOf { it.totalAmount }

            val prods = dashboard.allProductions
            val targetQty = prods.sumOf { it.targetQty }
            val producedQty = prods.sumOf { it.producedQty }
            val prodPct = if (targetQty <= 0.0) 0 else ((producedQty / targetQty) * 100.0).toInt().coerceIn(0, 100)

            val delivs = dashboard.allDeliveries
            val activeDelivs = delivs.filter { it.orderId !in cancelledOrderIds }
            val collectionMetrics = DashboardCollectionCalculator.compute(
                allOrders = orders,
                selectedDateKey = dashboard.selectedDateKey,
                allDeliveries = delivs
            )
            val paidVal = collectionMetrics.totalCollected
            val deliverySalesVal = activeDelivs.sumOf { it.effectiveDeliveryAmount.coerceAtLeast(0.0) }
            val deliveryDueVal = activeDelivs.sumOf { it.effectiveReceivableDue }
            val dueDelivsCount = activeDelivs.count { it.hasAnyReceivableDue }
            val collectionPct = collectionMetrics.collectionPercent

            val profitMetrics = DashboardProfitCalculator.compute(
                allOrders = orders,
                allDeliveries = delivs,
                allExpenses = dashboard.allExpenses,
                selectedDateKey = dashboard.selectedDateKey,
                allCustomers = dashboard.allCustomers,
                savedItems = dashboard.savedItems,
                regularPrices = dashboard.allRegularPrices,
                customerItemPresets = dashboard.customerItemPresets,
                profitSettings = dashboard.profitSettings
            )
            val openDelivs = delivs.filter {
                it.deliveryStatus == DeliveryStatus.PENDING || it.deliveryStatus == DeliveryStatus.OUT_FOR_DELIVERY
            }
            val companyCourierCost = delivs.sumOf { it.companyCourierCharge }
            val customerCourierCost = delivs.sumOf { it.customerCourierCharge }
            val totalCourierCost = companyCourierCost + customerCourierCost
            val netAccBalance = paidVal - companyCourierCost
            val uniquePrevDue = dashboard.customerPrevDueMap.values.distinctBy { it.customerKey }
            val itemOptions = ReportDataBuilder.collectItemOptions(
                allOrders = orders,
                allProductions = prods,
                allDeliveries = delivs,
                allCustomers = dashboard.allCustomers,
                savedItems = dashboard.savedItems,
                allRegularPrices = dashboard.allRegularPrices,
                customerItemPresets = dashboard.customerItemPresets,
                profitSettings = dashboard.profitSettings
            )

            val dailyProductionSummary = DailyProductionLedgerCalculator.compute(
                periodLogs = dashboard.dailyProductions,
                allLogs = dashboard.allDailyProductions,
                pools = dashboard.dailyProductionPools
            )

            return ErpEnterpriseMetrics(
                allOrdersCount = orders.size,
                activeOrdersCount = orders.count {
                    it.orderStatus == OrderStatus.PENDING || it.orderStatus == OrderStatus.IN_PRODUCTION
                },
                readyOrdersCount = orders.count { it.orderStatus == OrderStatus.READY },
                allOrderValue = totalVal,
                allDeliverySalesValue = deliverySalesVal,
                allDeliveryDueValue = deliveryDueVal,
                allPaidValue = paidVal,
                allDueValue = deliveryDueVal,
                dueOrdersCount = nonCancelled.count {
                    it.paymentState != PaymentStatus.PAID && it.dueAmount > 0.0
                },
                collectionPercent = collectionPct,
                allBatchesCount = prods.size,
                pendingBatchesCount = prods.count { it.productionStatus != ProductionStatus.COMPLETED },
                completedBatchesCount = prods.count { it.productionStatus == ProductionStatus.COMPLETED },
                allTargetQty = targetQty,
                allProducedQty = producedQty,
                productionPercent = prodPct,
                allDeliveriesCount = activeDelivs.size,
                activeDeliveriesCount = openDelivs.size,
                deliveredCount = delivs.count { it.deliveryStatus == DeliveryStatus.DELIVERED },
                pendingCodAmount = openDelivs.sumOf { it.codAmount },
                deferredDeliveryDueAmount = activeDelivs.sumOf { it.effectiveDueAmount },
                dueDeliveriesCount = dueDelivsCount,
                conditionTotalAmount = delivs.filter { it.conditionEnabled }.sumOf { it.conditionAmount },
                totalCourierCharge = totalCourierCost,
                companyCourierCharge = companyCourierCost,
                customerCourierCharge = customerCourierCost,
                netAccountBalance = netAccBalance,
                riderCount = delivs.count { it.mediaType == DeliveryMedia.RIDER },
                courierCount = delivs.count { it.mediaType == DeliveryMedia.COURIER },
                customersCount = dashboard.allCustomers.size,
                prevDueCustomersCount = uniquePrevDue.size,
                prevDueTotalQty = uniquePrevDue.sumOf { it.previousRemainingProductionQty },
                itemOptions = itemOptions,
                trackedItemsCount = itemOptions.size,
                totalItemsOrderedQty = itemOptions.sumOf { it.totalOrderedQty },
                totalItemsProducedQty = itemOptions.sumOf { it.totalProducedQty },
                totalItemsDeliveredQty = itemOptions.sumOf { it.totalDeliveredQty },
                collectionMetrics = collectionMetrics,
                profitMetrics = profitMetrics,
                dailyProductionSummary = dailyProductionSummary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ErpOrderSummaryCard(
    dashboard: DailyOpsDashboardUi,
    onAddOrderClick: () -> Unit,
    onNavigateOrders: () -> Unit
) {
    val todayKey = DateKeyUtils.todayKey()
    var selectedRange by rememberSaveable { mutableStateOf(DashboardOrderRange.TODAY) }
    var customStartDateKey by rememberSaveable {
        mutableStateOf(todayKey.take(8) + "01")
    }
    var customEndDateKey by rememberSaveable {
        mutableStateOf(todayKey)
    }
    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }

    val orderSummary = remember(
        dashboard.allOrders,
        selectedRange,
        todayKey,
        customStartDateKey,
        customEndDateKey
    ) {
        DashboardOrderSummaryCalculator.compute(
            allOrders = dashboard.allOrders,
            range = selectedRange,
            todayDateKey = todayKey,
            customStartDateKey = customStartDateKey,
            customEndDateKey = customEndDateKey
        )
    }

    if (pickingStartDate) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toUtcMillis(customStartDateKey)
        )
        DatePickerDialog(
            onDismissRequest = { pickingStartDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            customStartDateKey = DateKeyUtils.fromUtcMillis(millis)
                        }
                        pickingStartDate = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Set From")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pickingStartDate = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (pickingEndDate) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toUtcMillis(customEndDateKey)
        )
        DatePickerDialog(
            onDismissRequest = { pickingEndDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            customEndDateKey = DateKeyUtils.fromUtcMillis(millis)
                        }
                        pickingEndDate = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Set To")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pickingEndDate = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    GlassNeonCard(
        cornerRadius = 20.dp,
        borderStart = NeonCyan.copy(alpha = 0.8f),
        borderEnd = NeonBlue.copy(alpha = 0.65f),
        onClick = onNavigateOrders,
        contentPadding = PaddingValues(15.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("erp_order_summary_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Total Orders & Amount",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextIcePrimary
                        )
                        Text(
                            text = orderSummary.rangeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextNebulaMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onAddOrderClick,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = NeonCyan.copy(alpha = 0.2f),
                        contentColor = NeonCyan
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_add_order_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Create new order",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Order", fontWeight = FontWeight.Bold)
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                DashboardOrderRange.entries.forEach { range ->
                    val isSelected = selectedRange == range
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedRange = range },
                        label = {
                            Text(
                                text = range.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                            selectedLabelColor = NeonCyan,
                            containerColor = DeepNavyBg.copy(alpha = 0.68f),
                            labelColor = TextNebulaMuted
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = GlassNavyElevated,
                            selectedBorderColor = NeonCyan.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("order_range_chip_${range.name}")
                    )
                }
            }

            if (selectedRange == DashboardOrderRange.DATE_TO_DATE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { pickingStartDate = true },
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("order_range_from_date_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DateRange,
                            contentDescription = "Select start date",
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "From: $customStartDateKey",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = TextIcePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { pickingEndDate = true },
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("order_range_to_date_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DateRange,
                            contentDescription = "Select end date",
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "To: $customEndDateKey",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = TextIcePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DeepNavyBg.copy(alpha = 0.7f),
                    border = BorderStroke(0.9.dp, NeonCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Total Orders",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextNebulaMuted
                        )
                        Text(
                            text = "${orderSummary.ordersCount}",
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan,
                            modifier = Modifier.testTag("dashboard_order_summary_count")
                        )
                        Text(
                            text = "Pend ${orderSummary.pendingOrdersCount} • Prod ${orderSummary.inProdOrdersCount} • Ready ${orderSummary.readyOrdersCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextNebulaMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DeepNavyBg.copy(alpha = 0.7f),
                    border = BorderStroke(0.9.dp, PrestigeGold.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1.25f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Total Order Amount",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextNebulaMuted
                        )
                        Text(
                            text = DateKeyUtils.formatCurrency(orderSummary.totalOrderAmount),
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = PrestigeGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("dashboard_order_summary_amount")
                        )
                        Text(
                            text = if (kotlin.math.abs(orderSummary.totalOrderAmount - orderSummary.subtotalExclVatAmount) > 0.5) {
                                "Excl. VAT ${DateKeyUtils.formatCurrency(orderSummary.subtotalExclVatAmount)} • ${DateKeyUtils.formatQty(orderSummary.totalQuantity)} qty"
                            } else {
                                "Qty ${DateKeyUtils.formatQty(orderSummary.totalQuantity)} • Orders Value"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = TextNebulaMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (orderSummary.cancelledOrdersCount > 0) {
                        "${orderSummary.cancelledOrdersCount} cancelled excluded • Order amount ≠ Sell"
                    } else {
                        "Order amount only • Sell counts after Delivery"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextNebulaMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Orders",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = "Open Orders tab",
                        tint = NeonCyan,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ErpCompactModulePulseGrid(
    metrics: ErpEnterpriseMetrics,
    dashboard: DailyOpsDashboardUi,
    onAddDailyProductionClick: () -> Unit,
    onNavigateDailyProduction: () -> Unit,
    onAddQcClick: () -> Unit,
    onNavigateQc: () -> Unit,
    onAddRawMaterialInClick: () -> Unit,
    onAddRawMaterialOutClick: () -> Unit,
    onNavigateRawMaterial: () -> Unit,
    onNavigateItems: () -> Unit,
    onNavigateCustomers: () -> Unit
) {
    val dp = metrics.dailyProductionSummary
    val qc = dashboard.qcSummary
    val rm = dashboard.rawMaterialSummary
    val rmHasWarning = rm.warningBalances.isNotEmpty()
    val rmAccent = when {
        rm.warningBalances.any { it.isOutOfStock } -> NeonRose
        rmHasWarning || rm.allTimeSupplierDue > 0.01 -> PrestigeGold
        else -> NeonEmerald
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("erp_compact_pulse_grid"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassNeonCard(
                cornerRadius = 18.dp,
                borderStart = NeonCyan.copy(alpha = 0.68f),
                borderEnd = CyberPurple.copy(alpha = 0.55f),
                onClick = onNavigateDailyProduction,
                contentPadding = PaddingValues(13.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("erp_daily_production_dashboard_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Factory,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "Daily Prod",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = TextIcePrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = onAddDailyProductionClick,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = NeonCyan.copy(alpha = 0.18f),
                                contentColor = NeonCyan
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dashboard_add_daily_prod_btn")
                        ) {
                            Text("+ Add", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = DateKeyUtils.formatQty(dp.periodProducedQty),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan,
                        maxLines = 1
                    )
                    Text(
                        text = "Due Stock ${DateKeyUtils.formatQty(dp.allTimeRemainingQty)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextNebulaMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            GlassNeonCard(
                cornerRadius = 18.dp,
                borderStart = NeonEmerald.copy(alpha = 0.68f),
                borderEnd = NeonCyan.copy(alpha = 0.55f),
                onClick = onNavigateQc,
                contentPadding = PaddingValues(13.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("erp_qc_dashboard_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Verified,
                                contentDescription = null,
                                tint = NeonEmerald,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "QC & Pack",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = TextIcePrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FilledTonalButton(
                            onClick = onAddQcClick,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = NeonEmerald.copy(alpha = 0.18f),
                                contentColor = NeonEmerald
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dashboard_add_qc_btn")
                        ) {
                            Text("+ QC", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = "${DateKeyUtils.formatQty(qc.allTimeReadyAvailableQty)} Ready",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = NeonEmerald,
                        maxLines = 1
                    )
                    Text(
                        text = "Packed ${DateKeyUtils.formatQty(qc.periodPackedQty)} • ${qc.readyItemsCount} items",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextNebulaMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassNeonCard(
                cornerRadius = 18.dp,
                borderStart = rmAccent.copy(alpha = 0.68f),
                borderEnd = GlassNavyElevated,
                onClick = onNavigateRawMaterial,
                contentPadding = PaddingValues(13.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("erp_raw_material_dashboard_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (rmHasWarning) Icons.Outlined.WarningAmber else Icons.Outlined.Inventory2,
                            contentDescription = null,
                            tint = rmAccent,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Raw Material",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextIcePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = DateKeyUtils.formatQty(rm.allTimeBalanceQty),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = rmAccent,
                        maxLines = 1
                    )
                    Text(
                        text = if (rmHasWarning) {
                            "${rm.warningBalances.size} low/out alert"
                        } else {
                            "Due ${DateKeyUtils.formatCurrency(rm.allTimeSupplierDue)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (rmHasWarning) rmAccent else TextNebulaMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onAddRawMaterialInClick,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = NeonEmerald.copy(alpha = 0.18f),
                                contentColor = NeonEmerald
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("dashboard_add_raw_in_btn")
                        ) {
                            Text("IN", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        FilledTonalButton(
                            onClick = onAddRawMaterialOutClick,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = NeonRose.copy(alpha = 0.18f),
                                contentColor = NeonRose
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("dashboard_add_raw_out_btn")
                        ) {
                            Text("OUT", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            GlassNeonCard(
                cornerRadius = 18.dp,
                borderStart = CyberPurple.copy(alpha = 0.68f),
                borderEnd = PrestigeGold.copy(alpha = 0.55f),
                onClick = onNavigateItems,
                contentPadding = PaddingValues(13.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("erp_total_items_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.People,
                            contentDescription = null,
                            tint = PrestigeGold,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Items & Clients",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextIcePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${metrics.trackedItemsCount} Items",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = CyberPurple,
                        maxLines = 1
                    )
                    Text(
                        text = "Deliv ${DateKeyUtils.formatQty(metrics.totalItemsDeliveredQty)} • ${metrics.customersCount} Clients",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextNebulaMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    FilledTonalButton(
                        onClick = onNavigateCustomers,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = PrestigeGold.copy(alpha = 0.18f),
                            contentColor = PrestigeGold
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("dashboard_open_customers_btn")
                    ) {
                        Text(
                            text = "Clients (${metrics.customersCount})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ErpCollectedAmountCard(
    metrics: ErpEnterpriseMetrics,
    dashboard: DailyOpsDashboardUi,
    onOpenDueList: () -> Unit,
    onOpenBankMobile: () -> Unit = {},
    onOpenOrderById: (String) -> Unit
) {
    val cm = metrics.collectionMetrics
    val todayKey = DateKeyUtils.todayKey()
    val isNonTodayDateSelected = !dashboard.showAllDates && dashboard.selectedDateKey != todayKey
    val middleChipLabel = if (isNonTodayDateSelected) {
        "Date ${dashboard.selectedDateKey.takeLast(5)}"
    } else {
        "This Month"
    }
    val middleChipAmount = if (isNonTodayDateSelected) {
        cm.selectedDateCollected
    } else {
        cm.monthCollected
    }

    GlassNeonCard(
        cornerRadius = 20.dp,
        borderStart = NeonEmerald.copy(alpha = 0.8f),
        borderEnd = NeonCyan.copy(alpha = 0.65f),
        onClick = onOpenDueList,
        contentPadding = PaddingValues(15.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("erp_collected_amount_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null,
                        tint = NeonEmerald,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Collected Amount",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextIcePrimary
                        )
                        Text(
                            text = "${cm.fullPaidOrdersCount} settled • ${cm.partialPaidOrdersCount} partial • ${cm.collectionPercent}% of delivered sell",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextNebulaMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = DateKeyUtils.formatCurrency(cm.totalCollected),
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = NeonEmerald,
                        modifier = Modifier.testTag("erp_total_collected_value")
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (metrics.dueDeliveriesCount > 0) {
                                "Deliv Due (${metrics.dueDeliveriesCount})"
                            } else {
                                "All Settled"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (metrics.dueDeliveriesCount > 0) PrestigeGold else NeonCyan
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = "Open Due List",
                            tint = if (metrics.dueDeliveriesCount > 0) PrestigeGold else NeonCyan,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TotalItemQtyChip(
                    label = "Today",
                    value = DateKeyUtils.formatCurrency(cm.todayCollected),
                    accent = NeonEmerald,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("erp_collected_today_chip")
                )
                TotalItemQtyChip(
                    label = middleChipLabel,
                    value = DateKeyUtils.formatCurrency(middleChipAmount),
                    accent = NeonCyan,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("erp_collected_period_chip")
                )
                TotalItemQtyChip(
                    label = "Due Left",
                    value = DateKeyUtils.formatCurrency(cm.totalDue),
                    accent = if (cm.totalDue > 0.009) PrestigeGold else NeonEmerald,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("erp_collected_due_chip")
                )
            }

            val bmStmt = dashboard.bankMobileStatementSummary
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NeonBlue.copy(alpha = 0.1f),
                border = BorderStroke(0.9.dp, NeonCyan.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onOpenBankMobile)
                    .testTag("dashboard_bank_mobile_statement_strip")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Bank ${DateKeyUtils.formatCurrency(bmStmt.totalBankCredit)} • Mobile ${DateKeyUtils.formatCurrency(bmStmt.totalMobileCredit)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = NeonCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Statement (${bmStmt.totalTxCount})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PrestigeGold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = "Open Bank and Mobile Banking Statement",
                            tint = PrestigeGold,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            if (cm.recentCollections.isNotEmpty()) {
                HorizontalDivider(color = GlassNavyElevated.copy(alpha = 0.85f))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Recent Collections",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = NeonCyan
                    )
                    cm.recentCollections.take(3).forEachIndexed { idx, entry ->
                        val meta = buildString {
                            append(entry.paidDate)
                            if (entry.paymentMethod.isNotBlank()) {
                                append(" • ${entry.paymentMethod}")
                            }
                            if (entry.chequeNumber.isNotBlank()) {
                                append(" • Cheque #${entry.chequeNumber}")
                            }
                            val personSummary = when {
                                entry.chequePersonName.isNotBlank() &&
                                    (entry.collectedBy.isBlank() || entry.collectedBy.equals(entry.chequePersonName, ignoreCase = true)) ->
                                    "Deposited by ${entry.chequePersonName}"
                                entry.chequePersonName.isNotBlank() ->
                                    "${entry.collectedBy} • Dep: ${entry.chequePersonName}"
                                entry.collectedBy.isNotBlank() -> entry.collectedBy
                                else -> ""
                            }
                            if (personSummary.isNotBlank()) {
                                append(" • $personSummary")
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .clickable {
                                    if (entry.orderId.isNotBlank()) {
                                        onOpenOrderById(entry.orderId)
                                    } else {
                                        onOpenDueList()
                                    }
                                }
                                .padding(vertical = 4.dp)
                                .testTag("dashboard_recent_collection_$idx"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.customerName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = TextIcePrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextNebulaMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "+${DateKeyUtils.formatCurrency(entry.amount)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = NeonEmerald
                            )
                        }
                        if (idx < cm.recentCollections.take(3).lastIndex) {
                            HorizontalDivider(color = GlassNavyElevated.copy(alpha = 0.45f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ErpProfitSummaryCard(
    metrics: ErpEnterpriseMetrics,
    dashboard: DailyOpsDashboardUi,
    onAddExpenseClick: () -> Unit,
    onEditExpense: (DailyExpense) -> Unit,
    onEditProfitSettingsClick: () -> Unit = {}
) {
    val pm = metrics.profitMetrics
    val allTime = pm.allTime
    val netAccent = if (allTime.netProfit >= 0.0) NeonEmerald else NeonRose
    val todayKey = DateKeyUtils.todayKey()
    val isNonTodayDateSelected = !dashboard.showAllDates && dashboard.selectedDateKey != todayKey
    val middleChipLabel = if (isNonTodayDateSelected) {
        "Date ${dashboard.selectedDateKey.takeLast(5)} Net"
    } else {
        "This Month Net"
    }
    val middleChipNet = if (isNonTodayDateSelected) {
        pm.selectedDate.netProfit
    } else {
        pm.month.netProfit
    }

    GlassNeonCard(
        cornerRadius = 20.dp,
        borderStart = netAccent.copy(alpha = 0.8f),
        borderEnd = PrestigeGold.copy(alpha = 0.65f),
        contentPadding = PaddingValues(15.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("erp_profit_summary_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TrendingUp,
                        contentDescription = null,
                        tint = netAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Net Profit & Expenses",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextIcePrimary
                        )
                        Text(
                            text = "Cost ${pm.ordersWithCostCount} • % ${pm.ordersWithPercentProfitCount} / ${pm.ordersCount} deliv • ${pm.grossMarginPercent}% margin",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextNebulaMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = DateKeyUtils.formatCurrency(allTime.netProfit),
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = netAccent,
                        modifier = Modifier.testTag("erp_total_net_profit_value")
                    )
                    Text(
                        text = "Excl. VAT/Tax",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextNebulaMuted
                    )
                }
            }

            // Formula Breakdown Strip: Gross Profit -> Deductions -> Net Profit
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DeepNavyBg.copy(alpha = 0.68f),
                border = BorderStroke(0.8.dp, GlassNavyElevated),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (allTime.itemCost > 0.0) {
                                "Delivered Sales (Excl. VAT/Tax) − Cost"
                            } else {
                                "Delivered Sales (Excl. VAT/Tax)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextNebulaMuted
                        )
                        Text(
                            text = if (allTime.itemCost > 0.0) {
                                "${DateKeyUtils.formatCurrency(allTime.revenueExclTax)} − ${DateKeyUtils.formatCurrency(allTime.itemCost)}"
                            } else {
                                DateKeyUtils.formatCurrency(allTime.revenueExclTax)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = TextIcePrimary
                        )
                    }
                    if (allTime.percentBasedGrossProfit > 0.0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Sell % Profit Added",
                                style = MaterialTheme.typography.labelSmall,
                                color = PrestigeGold
                            )
                            Text(
                                text = "+ ${DateKeyUtils.formatCurrency(allTime.percentBasedGrossProfit)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = PrestigeGold
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Gross Profit",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = NeonCyan
                        )
                        Text(
                            text = DateKeyUtils.formatCurrency(allTime.grossProfit),
                            style = MaterialTheme.typography.labelMedium,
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
                            text = "Own Courier + Daily Expenses",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextNebulaMuted
                        )
                        Text(
                            text = "-${DateKeyUtils.formatCurrency(allTime.ownCourierExpense)} − ${DateKeyUtils.formatCurrency(allTime.dailyExpenses)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = NeonRose
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TotalItemQtyChip(
                    label = "Today Net",
                    value = DateKeyUtils.formatCurrency(pm.today.netProfit),
                    accent = if (pm.today.netProfit >= 0.0) NeonEmerald else NeonRose,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("erp_profit_today_chip")
                )
                TotalItemQtyChip(
                    label = middleChipLabel,
                    value = DateKeyUtils.formatCurrency(middleChipNet),
                    accent = if (middleChipNet >= 0.0) NeonCyan else NeonRose,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("erp_profit_period_chip")
                )
                TotalItemQtyChip(
                    label = "All Expenses",
                    value = DateKeyUtils.formatCurrency(allTime.dailyExpenses),
                    accent = PrestigeGold,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("erp_profit_expenses_chip")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onEditProfitSettingsClick,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (pm.globalDefaultProfitPercent > 0.0) {
                            NeonEmerald.copy(alpha = 0.2f)
                        } else {
                            NeonCyan.copy(alpha = 0.16f)
                        },
                        contentColor = if (pm.globalDefaultProfitPercent > 0.0) NeonEmerald else NeonCyan
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("erp_edit_sell_profit_percent_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Percent,
                        contentDescription = "Configure global sell profit percentage",
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (pm.globalDefaultProfitPercent > 0.0) {
                            "Sell Profit: ${DateKeyUtils.formatQty(pm.globalDefaultProfitPercent)}%"
                        } else {
                            "Set Sell Profit %"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalButton(
                    onClick = onAddExpenseClick,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = PrestigeGold.copy(alpha = 0.18f),
                        contentColor = PrestigeGold
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("erp_add_expense_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Add daily operating expense",
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Add Expense",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (pm.recentExpenses.isNotEmpty()) {
                HorizontalDivider(color = GlassNavyElevated.copy(alpha = 0.85f))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Recent Daily Expenses",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = PrestigeGold
                    )
                    pm.recentExpenses.take(3).forEachIndexed { idx, expense ->
                        val meta = buildString {
                            append(expense.dateKey)
                            if (expense.category.isNotBlank()) {
                                append(" • ${expense.category}")
                            }
                            if (expense.paymentMethod.isNotBlank()) {
                                append(" • ${expense.paymentMethod}")
                            }
                            if (expense.chequeNumber.isNotBlank()) {
                                append(" • Cheque #${expense.chequeNumber}")
                            }
                            if (expense.chequePersonName.isNotBlank()) {
                                append(" • Withdrawn by ${expense.chequePersonName}")
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .clickable { onEditExpense(expense) }
                                .padding(vertical = 4.dp)
                                .testTag("dashboard_recent_expense_$idx"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = expense.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = TextIcePrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextNebulaMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "-${DateKeyUtils.formatCurrency(expense.amount)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = NeonRose
                            )
                        }
                        if (idx < pm.recentExpenses.take(3).lastIndex) {
                            HorizontalDivider(color = GlassNavyElevated.copy(alpha = 0.45f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ErpExecutiveKpiGrid(
    metrics: ErpEnterpriseMetrics,
    dashboard: DailyOpsDashboardUi,
    onNavigateOrders: () -> Unit,
    onOpenDueList: () -> Unit,
    onNavigateProduction: () -> Unit,
    onNavigateDelivery: () -> Unit,
    onNavigateCustomers: () -> Unit,
    onNavigateItems: () -> Unit = {}
) {
    val periodDeliverySalesVal = dashboard.summary.totalDeliverySalesValue
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("erp_kpi_grid"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ErpKpiTile(
                title = "Total Sales",
                value = DateKeyUtils.formatCurrency(metrics.allDeliverySalesValue),
                subtitle = "${metrics.allDeliveriesCount} deliv • Selected: ${DateKeyUtils.formatCurrency(periodDeliverySalesVal)} • Ord ${DateKeyUtils.formatCurrency(metrics.allOrderValue)}",
                icon = Icons.Outlined.TrendingUp,
                accent = NeonCyan,
                onClick = onNavigateDelivery,
                modifier = Modifier.weight(1f)
            )
            ErpKpiTile(
                title = "Net Account Balance",
                value = DateKeyUtils.formatCurrency(metrics.netAccountBalance),
                subtitle = if (metrics.companyCourierCharge > 0.0) {
                    "Gross ${DateKeyUtils.formatCurrency(metrics.allPaidValue)} − Courier ${DateKeyUtils.formatCurrency(metrics.companyCourierCharge)}"
                } else {
                    "${metrics.collectionPercent}% • Period Net: ${DateKeyUtils.formatCurrency(dashboard.summary.netAccountBalance)}"
                },
                icon = Icons.Outlined.AccountBalanceWallet,
                accent = if (metrics.netAccountBalance >= 0.0) NeonEmerald else NeonRose,
                onClick = onOpenDueList,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ErpKpiTile(
                title = "Receivable / Due",
                value = DateKeyUtils.formatCurrency(metrics.allDeliveryDueValue),
                subtitle = if (metrics.allDeliveryDueValue > 0.009) {
                    "${metrics.dueDeliveriesCount} due deliv • Tap to collect"
                } else {
                    "All delivery dues settled • Collected ${DateKeyUtils.formatCurrency(metrics.allPaidValue)}"
                },
                icon = Icons.Outlined.Payments,
                accent = if (metrics.allDeliveryDueValue > 0.009) PrestigeGold else NeonEmerald,
                onClick = onOpenDueList,
                modifier = Modifier.weight(1f)
            )
            ErpKpiTile(
                title = "Order Prod Output",
                value = "${DateKeyUtils.formatQty(metrics.allProducedQty)} / ${DateKeyUtils.formatQty(metrics.allTargetQty)}",
                subtitle = "${metrics.productionPercent}% done • ${metrics.pendingBatchesCount} active",
                icon = Icons.Outlined.Factory,
                accent = CyberPurple,
                progress = metrics.productionPercent / 100f,
                onClick = onNavigateProduction,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ErpKpiTile(
                title = "Logistics & Courier",
                value = "${metrics.deliveredCount} / ${metrics.allDeliveriesCount}",
                subtitle = when {
                    metrics.deferredDeliveryDueAmount > 0.01 ->
                        "Deliv Due ${DateKeyUtils.formatCurrency(metrics.deferredDeliveryDueAmount)} • ${metrics.dueDeliveriesCount} due"
                    metrics.totalCourierCharge > 0.0 ->
                        "Fee ${DateKeyUtils.formatCurrency(metrics.totalCourierCharge)} (Own ${DateKeyUtils.formatCurrency(metrics.companyCourierCharge)})"
                    else ->
                        "COD ${DateKeyUtils.formatCurrency(metrics.pendingCodAmount)} • R:${metrics.riderCount} C:${metrics.courierCount}"
                },
                icon = Icons.Outlined.LocalShipping,
                accent = if (metrics.deferredDeliveryDueAmount > 0.01) PrestigeGold else NeonBlue,
                onClick = onNavigateDelivery,
                modifier = Modifier.weight(1f)
            )
            ErpKpiTile(
                title = "Customers & Dues",
                value = "${metrics.customersCount} Clients",
                subtitle = if (metrics.prevDueCustomersCount > 0) {
                    "${metrics.prevDueCustomersCount} prev due (${DateKeyUtils.formatQty(metrics.prevDueTotalQty)})"
                } else {
                    "Directory synced"
                },
                icon = Icons.Outlined.People,
                accent = if (metrics.prevDueCustomersCount > 0) PrestigeGold else NeonCyan,
                onClick = onNavigateCustomers,
                modifier = Modifier.weight(1f)
            )
        }

        // Featured Total Items Summary Card -> Tap opens full Items tab
        GlassNeonCard(
            cornerRadius = 18.dp,
            borderStart = NeonCyan.copy(alpha = 0.72f),
            borderEnd = CyberPurple.copy(alpha = 0.65f),
            onClick = onNavigateItems,
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("erp_total_items_card")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Inventory2,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Total Items (Product Section)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextIcePrimary
                            )
                            Text(
                                text = "${metrics.trackedItemsCount} product item(s) • Separate from Daily Prod",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextNebulaMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Details",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = "Open Total Items details",
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TotalItemQtyChip(
                        label = "Order",
                        value = DateKeyUtils.formatQty(metrics.totalItemsOrderedQty),
                        accent = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                    TotalItemQtyChip(
                        label = "Production",
                        value = DateKeyUtils.formatQty(metrics.totalItemsProducedQty),
                        accent = CyberPurple,
                        modifier = Modifier.weight(1f)
                    )
                    TotalItemQtyChip(
                        label = "Delivery",
                        value = DateKeyUtils.formatQty(metrics.totalItemsDeliveredQty),
                        accent = NeonEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
fun ErpDailyProductionDashboardCard(
    metrics: ErpEnterpriseMetrics,
    dashboard: DailyOpsDashboardUi,
    onAddDailyProductionClick: () -> Unit,
    onNavigateDailyProduction: () -> Unit
) {
    val dp = metrics.dailyProductionSummary
    val periodLabel = if (dashboard.showAllDates) {
        "All Dates (${dp.allTimeEntriesCount} entries)"
    } else {
        "${DateKeyUtils.formatDisplay(dashboard.selectedDateKey)} (${dp.periodEntriesCount} entries)"
    }

    GlassNeonCard(
        cornerRadius = 20.dp,
        borderStart = NeonCyan.copy(alpha = 0.78f),
        borderEnd = CyberPurple.copy(alpha = 0.72f),
        onClick = onNavigateDailyProduction,
        contentPadding = PaddingValues(15.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("erp_daily_production_dashboard_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Factory,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Daily Production",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextIcePrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = PrestigeGold.copy(alpha = 0.16f),
                                border = BorderStroke(0.9.dp, PrestigeGold.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "Separate Hishab",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrestigeGold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = periodLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextNebulaMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onAddDailyProductionClick,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = NeonEmerald.copy(alpha = 0.22f),
                        contentColor = NeonEmerald
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_add_daily_prod_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DailyProdDashboardStatTile(
                    label = if (dashboard.showAllDates) "Produced" else "Today Prod",
                    value = DateKeyUtils.formatQty(dp.periodProducedQty),
                    subValue = "${dp.periodEntriesCount} item(s)",
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                DailyProdDashboardStatTile(
                    label = "Branded",
                    value = DateKeyUtils.formatQty(dp.periodBrandedProducedQty),
                    subValue = "All ${DateKeyUtils.formatQty(dp.allTimeBrandedProducedQty)}",
                    accent = NeonEmerald,
                    modifier = Modifier.weight(1f)
                )
                DailyProdDashboardStatTile(
                    label = "Non Branded",
                    value = DateKeyUtils.formatQty(dp.periodNonBrandedProducedQty),
                    subValue = "All ${DateKeyUtils.formatQty(dp.allTimeNonBrandedProducedQty)}",
                    accent = CyberPurple,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "All-Time Prod: ${DateKeyUtils.formatQty(dp.allTimeProducedQty)} • Used: ${DateKeyUtils.formatQty(dp.allTimeUsedQty)} • Due Stock: ${DateKeyUtils.formatQty(dp.allTimeRemainingQty)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = PrestigeGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Open",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = "Open Daily Production",
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ErpRawMaterialDashboardCard(
    dashboard: DailyOpsDashboardUi,
    onAddRawMaterialInClick: () -> Unit,
    onAddRawMaterialOutClick: () -> Unit,
    onNavigateRawMaterial: () -> Unit
) {
    val rm = dashboard.rawMaterialSummary
    val periodLabel = if (dashboard.showAllDates) {
        "All Dates (${rm.allTimeEntriesCountText(dashboard.allRawMaterialEntries.size)} entries)"
    } else {
        "${DateKeyUtils.formatDisplay(dashboard.selectedDateKey)} (${rm.periodEntriesCount} entries)"
    }

    GlassNeonCard(
        cornerRadius = 20.dp,
        borderStart = PrestigeGold.copy(alpha = 0.78f),
        borderEnd = NeonEmerald.copy(alpha = 0.68f),
        onClick = onNavigateRawMaterial,
        contentPadding = PaddingValues(15.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("erp_raw_material_dashboard_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = null,
                        tint = PrestigeGold,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Raw Material Store",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextIcePrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = NeonEmerald.copy(alpha = 0.16f),
                                border = BorderStroke(0.9.dp, NeonEmerald.copy(alpha = 0.52f))
                            ) {
                                Text(
                                    text = "${rm.totalMaterialsCount} Items",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonEmerald,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = periodLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextNebulaMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(
                        onClick = onAddRawMaterialInClick,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = NeonEmerald.copy(alpha = 0.22f),
                            contentColor = NeonEmerald
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dashboard_add_raw_in_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ArrowDownward,
                            contentDescription = "Add raw material IN",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("IN", fontWeight = FontWeight.Bold)
                    }
                    FilledTonalButton(
                        onClick = onAddRawMaterialOutClick,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = NeonRose.copy(alpha = 0.22f),
                            contentColor = NeonRose
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dashboard_add_raw_out_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ArrowUpward,
                            contentDescription = "Issue raw material OUT",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("OUT", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DailyProdDashboardStatTile(
                    label = "Stock Balance",
                    value = DateKeyUtils.formatQty(rm.allTimeBalanceQty),
                    subValue = "Val ${DateKeyUtils.formatCurrency(rm.allTimeStockValue)}",
                    accent = if (rm.allTimeBalanceQty > 0.001) NeonCyan else PrestigeGold,
                    modifier = Modifier.weight(1f)
                )
                DailyProdDashboardStatTile(
                    label = if (dashboard.showAllDates) "Total IN" else "Period IN",
                    value = "+${DateKeyUtils.formatQty(rm.periodInQty)}",
                    subValue = "Bought ${DateKeyUtils.formatCurrency(rm.periodPurchaseCost)}",
                    accent = NeonEmerald,
                    modifier = Modifier.weight(1f)
                )
                DailyProdDashboardStatTile(
                    label = if (dashboard.showAllDates) "Total OUT" else "Period OUT",
                    value = "-${DateKeyUtils.formatQty(rm.periodOutQty)}",
                    subValue = "All OUT ${DateKeyUtils.formatQty(rm.allTimeOutQty)}",
                    accent = NeonRose,
                    modifier = Modifier.weight(1f)
                )
            }

            if (rm.warningBalances.isNotEmpty()) {
                val outCount = rm.warningBalances.count { it.isOutOfStock }
                val warnColor = if (outCount > 0) NeonRose else PrestigeGold
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = warnColor.copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, warnColor.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_raw_material_warning_strip")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = "Raw material low stock alert",
                                tint = warnColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Stock Warning (${rm.warningBalances.size}): ${rm.warningBalances.joinToString(", ") { "${it.materialName} (${DateKeyUtils.formatQty(it.balanceQty)} ${it.unit})" }}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = warnColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (rm.balances.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rm.balances.take(4).forEach { bal ->
                        val balAccent = when {
                            bal.isOutOfStock -> NeonRose
                            bal.isLowStock || bal.supplierDueAmount > 0.01 -> PrestigeGold
                            else -> NeonCyan
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = DeepNavyBg.copy(alpha = 0.68f),
                            border = BorderStroke(0.8.dp, balAccent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "${bal.materialName}: ${DateKeyUtils.formatQty(bal.balanceQty)} ${bal.unit}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = balAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bought: ${DateKeyUtils.formatCurrency(rm.allTimePurchaseCost)} • Paid: ${DateKeyUtils.formatCurrency(rm.allTimePaidAmount)} • Due: ${DateKeyUtils.formatCurrency(rm.allTimeSupplierDue)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = if (rm.allTimeSupplierDue > 0.01) PrestigeGold else NeonEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Open",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrestigeGold
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = "Open Raw Material ledger",
                        tint = PrestigeGold,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

private fun com.example.data.model.RawMaterialLedgerSummary.allTimeEntriesCountText(allSize: Int): Int =
    if (allSize > 0) allSize else balances.sumOf { it.entriesCount }

@Composable
fun ErpQcDashboardCard(
    dashboard: DailyOpsDashboardUi,
    onAddQcClick: () -> Unit,
    onNavigateQc: () -> Unit
) {
    val qc = dashboard.qcSummary
    val periodLabel = if (dashboard.showAllDates) {
        "All Dates (${qc.allTimeEntriesCount} entries)"
    } else {
        "${DateKeyUtils.formatDisplay(dashboard.selectedDateKey)} (${qc.periodEntriesCount} entries)"
    }

    GlassNeonCard(
        cornerRadius = 20.dp,
        borderStart = NeonEmerald.copy(alpha = 0.78f),
        borderEnd = NeonCyan.copy(alpha = 0.72f),
        onClick = onNavigateQc,
        contentPadding = PaddingValues(15.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("erp_qc_dashboard_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = null,
                        tint = NeonEmerald,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "QC & Pack Ready",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextIcePrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = NeonCyan.copy(alpha = 0.16f),
                                border = BorderStroke(0.9.dp, NeonCyan.copy(alpha = 0.52f))
                            ) {
                                Text(
                                    text = "${qc.readyItemsCount} Ready Items",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonCyan,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = periodLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextNebulaMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onAddQcClick,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = NeonEmerald.copy(alpha = 0.22f),
                        contentColor = NeonEmerald
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_add_qc_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Log daily QC and Pack",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Log QC", fontWeight = FontWeight.Bold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DailyProdDashboardStatTile(
                    label = if (dashboard.showAllDates) "QC Passed" else "Daily QC",
                    value = DateKeyUtils.formatQty(qc.periodQcPassedQty),
                    subValue = "All ${DateKeyUtils.formatQty(qc.allTimeQcPassedQty)}",
                    accent = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                DailyProdDashboardStatTile(
                    label = if (dashboard.showAllDates) "Packed" else "Daily Pack",
                    value = DateKeyUtils.formatQty(qc.periodPackedQty),
                    subValue = "Rej ${DateKeyUtils.formatQty(qc.periodRejectedQty)}",
                    accent = NeonEmerald,
                    modifier = Modifier.weight(1f)
                )
                DailyProdDashboardStatTile(
                    label = "Total Ready",
                    value = DateKeyUtils.formatQty(qc.allTimeReadyAvailableQty),
                    subValue = "Pend Pack ${DateKeyUtils.formatQty(qc.allTimePendingPackQty)}",
                    accent = PrestigeGold,
                    modifier = Modifier.weight(1f)
                )
            }

            if (qc.itemSummaries.isNotEmpty()) {
                HorizontalDivider(color = GlassNavyElevated.copy(alpha = 0.7f))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Item-Wise QC & Packed Ready Stock",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = NeonCyan
                    )
                    qc.itemSummaries.take(4).forEach { item ->
                        val sizePart = if (item.itemSize.isNotBlank()) " (${item.itemSize})" else ""
                        val ownerPart = if (item.isNonBranded) "Non Branded" else item.customerName
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${item.itemName}$sizePart • $ownerPart",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextIcePrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Ready ${DateKeyUtils.formatQty(item.readyAvailableQty)} ${item.unit}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (item.readyAvailableQty > 0.001) NeonEmerald else TextNebulaMuted
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "All-Time QC: ${DateKeyUtils.formatQty(qc.allTimeQcPassedQty)} • Packed: ${DateKeyUtils.formatQty(qc.allTimePackedQty)} • Out: ${DateKeyUtils.formatQty(qc.allTimeDispatchedQty)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = PrestigeGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Open",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonEmerald
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = "Open QC and Pack ledger",
                        tint = NeonEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyProdDashboardStatTile(
    label: String,
    value: String,
    subValue: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DeepNavyBg.copy(alpha = 0.65f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.44f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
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
                style = MaterialTheme.typography.titleSmall,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subValue,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFamily,
                color = TextNebulaMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TotalItemQtyChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DeepNavyBg.copy(alpha = 0.65f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.42f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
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
                style = MaterialTheme.typography.titleSmall,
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
private fun ErpKpiTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    progress: Float? = null
) {
    GlassNeonCard(
        cornerRadius = 18.dp,
        borderStart = accent.copy(alpha = 0.6f),
        borderEnd = GlassNavyElevated,
        onClick = onClick,
        contentPadding = PaddingValues(13.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = TextNebulaMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            color = TextIcePrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (progress != null) {
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(100.dp)),
                color = accent,
                trackColor = GlassNavyElevated
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = accent.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ErpPipelineFlowCard(
    metrics: ErpEnterpriseMetrics,
    onNavigateOrders: () -> Unit,
    onNavigateProduction: () -> Unit,
    onNavigateDelivery: () -> Unit
) {
    GlassNeonCard(
        cornerRadius = 20.dp,
        borderStart = NeonBlue.copy(alpha = 0.65f),
        borderEnd = CyberPurple.copy(alpha = 0.65f),
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("erp_pipeline_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ERP Operations Pipeline",
                style = MaterialTheme.typography.titleSmall,
                color = TextIcePrimary
            )
            Text(
                text = "Order -> Production -> Delivery",
                style = MaterialTheme.typography.labelSmall,
                color = NeonCyan
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PipelineStageNode(
                label = "Orders",
                count = metrics.activeOrdersCount,
                sub = "${metrics.allOrdersCount} all",
                accent = NeonCyan,
                onClick = onNavigateOrders,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                tint = TextNebulaMuted,
                modifier = Modifier.size(14.dp)
            )
            PipelineStageNode(
                label = "Floor",
                count = metrics.pendingBatchesCount,
                sub = "${metrics.completedBatchesCount} done",
                accent = CyberPurple,
                onClick = onNavigateProduction,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                tint = TextNebulaMuted,
                modifier = Modifier.size(14.dp)
            )
            PipelineStageNode(
                label = "Transit",
                count = metrics.activeDeliveriesCount,
                sub = "${metrics.courierCount} courier",
                accent = NeonBlue,
                onClick = onNavigateDelivery,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                tint = TextNebulaMuted,
                modifier = Modifier.size(14.dp)
            )
            PipelineStageNode(
                label = "Delivered",
                count = metrics.deliveredCount,
                sub = "Settled",
                accent = NeonEmerald,
                onClick = onNavigateDelivery,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PipelineStageNode(
    label: String,
    count: Int,
    sub: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(13.dp),
        color = GlassNavySurface.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextIcePrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = TextNebulaMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ErpFinancialHealthCard(
    metrics: ErpEnterpriseMetrics,
    onOpenReports: () -> Unit
) {
    GlassNeonCard(
        cornerRadius = 20.dp,
        borderStart = NeonEmerald.copy(alpha = 0.6f),
        borderEnd = PrestigeGold.copy(alpha = 0.6f),
        onClick = onOpenReports,
        contentPadding = PaddingValues(15.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("erp_financial_health_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Financial Collection & Settlement",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextIcePrimary
                )
                Text(
                    text = "Tap for PDF / Excel / WhatsApp reports",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextNebulaMuted
                )
            }
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = NeonEmerald.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.55f))
            ) {
                Text(
                    text = "${metrics.collectionPercent}% Paid",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = JetBrainsMonoFamily,
                    color = NeonEmerald,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Segmented Financial Progress Bar (Delivered Sell Paid vs Delivery Due)
        val total = metrics.allDeliverySalesValue.coerceAtLeast(1.0)
        val paidFrac = (metrics.allPaidValue / total).toFloat().coerceIn(0f, 1f)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = NeonRose.copy(alpha = 0.25f),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = radius
            )
            if (paidFrac > 0f) {
                drawRoundRect(
                    color = NeonEmerald,
                    topLeft = Offset.Zero,
                    size = Size(size.width * paidFrac, size.height),
                    cornerRadius = radius
                )
            }
            val dueWidth = (size.width * (1f - paidFrac)).coerceAtLeast(0f)
            if (dueWidth > 0f && metrics.allDeliverySalesValue > 0.0) {
                drawRoundRect(
                    color = PrestigeGold.copy(alpha = 0.85f),
                    topLeft = Offset(size.width * paidFrac, 0f),
                    size = Size(dueWidth, size.height),
                    cornerRadius = radius
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FinancialMiniStat("Deliv Sell", DateKeyUtils.formatCurrency(metrics.allDeliverySalesValue), NeonCyan)
            FinancialMiniStat("Courier (Own)", "-${DateKeyUtils.formatCurrency(metrics.companyCourierCharge)}", NeonRose)
            FinancialMiniStat(
                "Net Account Bal",
                DateKeyUtils.formatCurrency(metrics.netAccountBalance),
                if (metrics.netAccountBalance >= 0.0) NeonEmerald else NeonRose
            )
            FinancialMiniStat(
                "Deliv Due",
                DateKeyUtils.formatCurrency(metrics.allDeliveryDueValue),
                if (metrics.allDeliveryDueValue > 0.009) PrestigeGold else NeonEmerald
            )
        }
    }
}

@Composable
private fun FinancialMiniStat(label: String, value: String, color: Color) {
    Column {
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
fun ErpModuleLauncherGrid(
    metrics: ErpEnterpriseMetrics,
    onNavigateOrders: () -> Unit,
    onOpenDueList: () -> Unit,
    onNavigateProduction: () -> Unit,
    onNavigateDelivery: () -> Unit,
    onNavigateCustomers: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenAiHub: () -> Unit,
    onOpenSecurityVault: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("erp_module_launcher_grid"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "ERP Modules",
            style = MaterialTheme.typography.titleMedium,
            color = TextIcePrimary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ErpModuleTile(
                title = "Orders",
                badge = "${metrics.allOrdersCount}",
                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                accent = NeonCyan,
                onClick = onNavigateOrders,
                modifier = Modifier
                    .weight(1f)
                    .testTag("erp_mod_orders")
            )
            ErpModuleTile(
                title = "Production",
                badge = "${metrics.allBatchesCount}",
                icon = Icons.Outlined.Factory,
                accent = CyberPurple,
                onClick = onNavigateProduction,
                modifier = Modifier
                    .weight(1f)
                    .testTag("erp_mod_production")
            )
            ErpModuleTile(
                title = "Delivery",
                badge = "${metrics.allDeliveriesCount}",
                icon = Icons.Outlined.LocalShipping,
                accent = NeonBlue,
                onClick = onNavigateDelivery,
                modifier = Modifier
                    .weight(1f)
                    .testTag("erp_mod_delivery")
            )
            ErpModuleTile(
                title = "Clients",
                badge = "${metrics.customersCount}",
                icon = Icons.Outlined.People,
                accent = PrestigeGold,
                onClick = onNavigateCustomers,
                modifier = Modifier
                    .weight(1f)
                    .testTag("erp_mod_customers")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ErpModuleTile(
                title = "Reports",
                badge = "PDF/XLS",
                icon = Icons.Outlined.Assessment,
                accent = PrestigeGold,
                onClick = onOpenReports,
                modifier = Modifier
                    .weight(1f)
                    .testTag("erp_mod_reports")
            )
            ErpModuleTile(
                title = "AI Hub",
                badge = "Copilot",
                icon = Icons.Outlined.AutoAwesome,
                accent = NeonCyan,
                onClick = onOpenAiHub,
                modifier = Modifier
                    .weight(1f)
                    .testTag("erp_mod_ai")
            )
            ErpModuleTile(
                title = "3D Vault",
                badge = "Lock",
                icon = Icons.Outlined.Fingerprint,
                accent = CyberPurple,
                onClick = onOpenSecurityVault,
                modifier = Modifier
                    .weight(1f)
                    .testTag("erp_mod_vault")
            )
            ErpModuleTile(
                title = "Due List",
                badge = "${metrics.dueOrdersCount} Due",
                icon = Icons.Outlined.Payments,
                accent = if (metrics.allDueValue > 0.0) PrestigeGold else NeonEmerald,
                onClick = onOpenDueList,
                modifier = Modifier
                    .weight(1f)
                    .testTag("erp_mod_due_list")
            )
        }
    }
}

@Composable
private fun ErpModuleTile(
    title: String,
    badge: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassNeonCard(
        cornerRadius = 16.dp,
        borderStart = accent.copy(alpha = 0.55f),
        borderEnd = GlassNavyElevated,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 11.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Floating3DIconBadge(
                icon = icon,
                size = 36.dp,
                primaryGlow = accent,
                secondaryGlow = CyberPurple,
                animateFloat = false
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = TextIcePrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFamily,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ErpPreviousDueAlertCard(
    metrics: ErpEnterpriseMetrics,
    onNavigateProduction: () -> Unit
) {
    if (metrics.prevDueCustomersCount <= 0) return
    GlassNeonCard(
        cornerRadius = 18.dp,
        borderStart = PrestigeGold.copy(alpha = 0.8f),
        borderEnd = NeonRose.copy(alpha = 0.55f),
        onClick = onNavigateProduction,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("erp_prev_due_alert_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Floating3DIconBadge(
                icon = Icons.Outlined.WarningAmber,
                size = 42.dp,
                primaryGlow = PrestigeGold,
                secondaryGlow = NeonRose,
                animateFloat = false
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pending Customer Production Dues",
                    style = MaterialTheme.typography.titleSmall,
                    color = PrestigeGold
                )
                Text(
                    text = "${metrics.prevDueCustomersCount} customer(s) have ${DateKeyUtils.formatQty(metrics.prevDueTotalQty)} qty remaining from previous orders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextIcePrimary
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = "Review in Production",
                tint = PrestigeGold,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlobalProfitPercentDialog(
    currentPercent: Double,
    totalRevenueExclTax: Double,
    totalOperatingExpenses: Double,
    isSaving: Boolean,
    saveError: String?,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var percentText by remember(currentPercent) {
        mutableStateOf(
            if (currentPercent > 0.0) DateKeyUtils.formatQty(currentPercent) else ""
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    val parsedPct = if (percentText.isBlank()) 0.0 else DateKeyUtils.parseNumber(percentText)
    val validPct = parsedPct?.takeIf { it in 0.0..100.0 } ?: 0.0
    val estGlobalGross = totalRevenueExclTax * (validPct / 100.0)
    val estGlobalNet = estGlobalGross - totalOperatingExpenses
    val displayedError = validationError?.takeIf { it.isNotBlank() } ?: saveError?.takeIf { it.isNotBlank() }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = CosmicNavySurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Percent,
                    contentDescription = null,
                    tint = NeonEmerald
                )
                Text(
                    text = "Global Sell Profit %",
                    color = TextIcePrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Set a default profit % on Delivered Sell (Excl. VAT/Tax). Any item cost price, item %, customer %, or order % automatically takes priority when set.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextNebulaMuted
                )

                OutlinedTextField(
                    value = percentText,
                    onValueChange = { raw ->
                        percentText = raw.take(8)
                        validationError = null
                    },
                    label = { Text("Default Profit % on Delivered Sell") },
                    placeholder = { Text("0 to 100 (leave blank for 0%)") },
                    suffix = { Text("%") },
                    singleLine = true,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_profit_percent_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(0, 5, 10, 15, 20, 25, 30).forEach { preset ->
                        val isSelected = validPct == preset.toDouble() && (preset > 0 || percentText.isBlank() || percentText == "0")
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (!isSaving) {
                                    percentText = if (preset == 0) "" else preset.toString()
                                    validationError = null
                                }
                            },
                            label = { Text(if (preset == 0) "0% (Off)" else "$preset%") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonEmerald.copy(alpha = 0.22f),
                                selectedLabelColor = NeonEmerald,
                                containerColor = GlassNavySurface,
                                labelColor = TextIcePrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("global_profit_preset_$preset")
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DeepNavyBg.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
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
                                text = "Delivered Sell (Excl. VAT/Tax)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextNebulaMuted
                            )
                            Text(
                                text = DateKeyUtils.formatCurrency(totalRevenueExclTax),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = TextIcePrimary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "At ${DateKeyUtils.formatQty(validPct)}% Est. Gross",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                            Text(
                                text = DateKeyUtils.formatCurrency(estGlobalGross),
                                style = MaterialTheme.typography.labelSmall,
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
                                text = "Est. Net After Expenses",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (estGlobalNet >= 0.0) NeonEmerald else NeonRose
                            )
                            Text(
                                text = DateKeyUtils.formatCurrency(estGlobalNet),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (estGlobalNet >= 0.0) NeonEmerald else NeonRose
                            )
                        }
                    }
                }

                if (!displayedError.isNullOrBlank()) {
                    Text(
                        text = displayedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonRose
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    val value = if (percentText.isBlank()) 0.0 else DateKeyUtils.parseNumber(percentText)
                    if (value == null || value < 0.0 || value > 100.0) {
                        validationError = "Enter a valid profit percentage between 0 and 100."
                    } else {
                        validationError = null
                        onSave(value)
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_global_profit_percent_btn")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text("Save %")
            }
        }
    )
}

