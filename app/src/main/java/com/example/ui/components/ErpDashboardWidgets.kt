package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryMedia
import com.example.data.model.DeliveryStatus
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductionStatus
import com.example.reports.ReportDataBuilder
import com.example.reports.ReportItemOption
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
    val totalItemsDeliveredQty: Double
) {
    companion object {
        fun fromDashboard(dashboard: DailyOpsDashboardUi): ErpEnterpriseMetrics {
            val orders = dashboard.allOrders
            val nonCancelled = orders.filter { it.orderStatus != OrderStatus.CANCELLED }
            val totalVal = nonCancelled.sumOf { it.totalAmount }
            val paidVal = nonCancelled.sumOf { it.effectivePaidAmount }
            val dueVal = (totalVal - paidVal).coerceAtLeast(0.0)
            val collectionPct = if (totalVal <= 0.0) 0 else ((paidVal / totalVal) * 100.0).toInt().coerceIn(0, 100)

            val prods = dashboard.allProductions
            val targetQty = prods.sumOf { it.targetQty }
            val producedQty = prods.sumOf { it.producedQty }
            val prodPct = if (targetQty <= 0.0) 0 else ((producedQty / targetQty) * 100.0).toInt().coerceIn(0, 100)

            val delivs = dashboard.allDeliveries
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
                allDeliveries = delivs
            )

            return ErpEnterpriseMetrics(
                allOrdersCount = orders.size,
                activeOrdersCount = orders.count {
                    it.orderStatus == OrderStatus.PENDING || it.orderStatus == OrderStatus.IN_PRODUCTION
                },
                readyOrdersCount = orders.count { it.orderStatus == OrderStatus.READY },
                allOrderValue = totalVal,
                allPaidValue = paidVal,
                allDueValue = dueVal,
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
                allDeliveriesCount = delivs.size,
                activeDeliveriesCount = openDelivs.size,
                deliveredCount = delivs.count { it.deliveryStatus == DeliveryStatus.DELIVERED },
                pendingCodAmount = openDelivs.sumOf { it.codAmount },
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
                totalItemsDeliveredQty = itemOptions.sumOf { it.totalDeliveredQty }
            )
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
    val periodOrdersVal = dashboard.summary.totalOrderValue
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
                title = "Total Sales / Orders",
                value = DateKeyUtils.formatCurrency(metrics.allOrderValue),
                subtitle = "${metrics.allOrdersCount} orders • Selected: ${DateKeyUtils.formatCurrency(periodOrdersVal)}",
                icon = Icons.Outlined.TrendingUp,
                accent = NeonCyan,
                onClick = onNavigateOrders,
                modifier = Modifier.weight(1f)
            )
            val periodCollectedLabel = if (dashboard.showAllDates) "All" else "On ${dashboard.selectedDateKey.takeLast(5)}"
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
                value = DateKeyUtils.formatCurrency(metrics.allDueValue),
                subtitle = if (metrics.allDueValue > 0.009) {
                    "${metrics.dueOrdersCount} due/partial • Tap to collect"
                } else {
                    "All dues settled • Collected ${DateKeyUtils.formatCurrency(metrics.allPaidValue)}"
                },
                icon = Icons.Outlined.Payments,
                accent = if (metrics.allDueValue > 0.009) PrestigeGold else NeonEmerald,
                onClick = onOpenDueList,
                modifier = Modifier.weight(1f)
            )
            ErpKpiTile(
                title = "Production Output",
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
                subtitle = if (metrics.totalCourierCharge > 0.0) {
                    "Fee ${DateKeyUtils.formatCurrency(metrics.totalCourierCharge)} (Own ${DateKeyUtils.formatCurrency(metrics.companyCourierCharge)})"
                } else {
                    "COD ${DateKeyUtils.formatCurrency(metrics.pendingCodAmount)} • R:${metrics.riderCount} C:${metrics.courierCount}"
                },
                icon = Icons.Outlined.LocalShipping,
                accent = NeonBlue,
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
                                text = "Total Items",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextIcePrimary
                            )
                            Text(
                                text = "${metrics.trackedItemsCount} tracked item(s) • Tap for item details",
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

        // Segmented Financial Progress Bar (Paid vs Due)
        val total = metrics.allOrderValue.coerceAtLeast(1.0)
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
            if (dueWidth > 0f && metrics.allOrderValue > 0.0) {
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
            FinancialMiniStat("Gross Collected", DateKeyUtils.formatCurrency(metrics.allPaidValue), NeonCyan)
            FinancialMiniStat("Courier (Own)", "-${DateKeyUtils.formatCurrency(metrics.companyCourierCharge)}", NeonRose)
            FinancialMiniStat(
                "Net Account Bal",
                DateKeyUtils.formatCurrency(metrics.netAccountBalance),
                if (metrics.netAccountBalance >= 0.0) NeonEmerald else NeonRose
            )
            FinancialMiniStat(
                "Due",
                DateKeyUtils.formatCurrency(metrics.allDueValue),
                if (metrics.allDueValue > 0.009) PrestigeGold else NeonEmerald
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
