package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CustomerOrder
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.OrderStatus
import com.example.data.model.ProductionBatch
import com.example.data.model.ProductionStatus
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.deliveryStatusColors
import com.example.ui.components.orderStatusColors
import com.example.ui.components.productionStatusColors
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.DailyOpsDashboardUi

@Composable
fun OverviewScreen(
    dashboard: DailyOpsDashboardUi,
    onAddOrderClick: () -> Unit,
    onAddProductionClick: () -> Unit,
    onAddDeliveryClick: () -> Unit,
    onNavigateOrders: () -> Unit,
    onNavigateProduction: () -> Unit,
    onNavigateDelivery: () -> Unit,
    onDispatchOrder: (CustomerOrder) -> Unit,
    onStepProduction: (ProductionBatch, Double) -> Unit,
    onMarkDelivered: (DeliveryRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = dashboard.summary
    val isCompletelyEmpty = dashboard.orders.isEmpty() &&
        dashboard.productions.isEmpty() &&
        dashboard.deliveries.isEmpty()

    val pendingOrdersPreview = dashboard.orders
        .filter { it.orderStatus != OrderStatus.DELIVERED && it.orderStatus != OrderStatus.CANCELLED }
        .take(3)
    val activeBatchesPreview = dashboard.productions
        .filter { it.productionStatus != ProductionStatus.COMPLETED }
        .take(3)
    val activeDeliveriesPreview = dashboard.deliveries
        .filter { it.deliveryStatus != DeliveryStatus.DELIVERED }
        .take(3)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ops_hero),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.16f,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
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
                            Column {
                                Text(
                                    text = if (dashboard.showAllDates) "All Recorded Operations"
                                    else DateKeyUtils.formatDisplay(dashboard.selectedDateKey),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = "Orders • Production • Delivery Pulse",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f),
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ) {
                                Text(
                                    text = "${summary.productionPercent}% Output",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = JetBrainsMonoFamily,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HeroMetricTile(
                                label = "Orders",
                                value = "${summary.totalOrders}",
                                subValue = DateKeyUtils.formatCurrency(summary.totalOrderValue),
                                modifier = Modifier.weight(1f)
                            )
                            HeroMetricTile(
                                label = "Produced",
                                value = DateKeyUtils.formatQty(summary.totalProducedQty),
                                subValue = "of ${DateKeyUtils.formatQty(summary.totalTargetQty)} target",
                                modifier = Modifier.weight(1f)
                            )
                            HeroMetricTile(
                                label = "Delivered",
                                value = "${summary.deliveredCount}/${summary.totalDeliveries}",
                                subValue = "COD ${DateKeyUtils.formatCurrency(summary.pendingCodAmount)}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickCreateButton(
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    label = "+ Order",
                    onClick = onAddOrderClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_order_button")
                )
                QuickCreateButton(
                    icon = Icons.Outlined.Factory,
                    label = "+ Batch",
                    onClick = onAddProductionClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_production_button")
                )
                QuickCreateButton(
                    icon = Icons.Outlined.LocalShipping,
                    label = "+ Delivery",
                    onClick = onAddDeliveryClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_delivery_button")
                )
            }
        }

        if (isCompletelyEmpty) {
            item {
                EmptyLedgerCard(
                    title = "No operations logged for this view",
                    subtitle = "Start by adding today's customer orders, planning a production batch, or scheduling a delivery.",
                    actionLabel = "Add First Order",
                    onActionClick = onAddOrderClick
                )
            }
        } else {
            item {
                SectionHeaderRow(
                    title = "Customer Orders",
                    countText = "${dashboard.orders.size} total • ${summary.readyOrders} ready",
                    onViewAll = onNavigateOrders
                )
            }

            if (pendingOrdersPreview.isEmpty()) {
                item {
                    CompactInfoStrip(
                        text = if (dashboard.orders.isEmpty()) "No orders recorded for this date."
                        else "All orders for this period are delivered or closed."
                    )
                }
            } else {
                items(pendingOrdersPreview, key = { "ov_ord_${it.id}" }) { order ->
                    val (bg, fg) = orderStatusColors(order.orderStatus)
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = order.customerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${DateKeyUtils.formatQty(order.quantity)} ${order.unit} • ${order.itemName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                StatusBadge(order.orderStatus.label, bg, fg)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = { onDispatchOrder(order) },
                                modifier = Modifier.testTag("overview_dispatch_order_${order.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocalShipping,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Dispatch")
                            }
                        }
                    }
                }
            }

            item {
                SectionHeaderRow(
                    title = "Daily Production",
                    countText = "${summary.completedBatches}/${summary.totalBatches} batches done",
                    onViewAll = onNavigateProduction
                )
            }

            if (activeBatchesPreview.isEmpty()) {
                item {
                    CompactInfoStrip(
                        text = if (dashboard.productions.isEmpty()) "No production batches logged yet."
                        else "All production batches for this period are completed!"
                    )
                }
            } else {
                items(activeBatchesPreview, key = { "ov_prod_${it.id}" }) { batch ->
                    val (bg, fg) = productionStatusColors(batch.productionStatus)
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = batch.productName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${DateKeyUtils.formatQty(batch.producedQty)} / ${DateKeyUtils.formatQty(batch.targetQty)} ${batch.unit}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                StatusBadge(batch.productionStatus.label, bg, fg)
                            }
                            LinearProgressIndicator(
                                progress = { batch.progressFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(100.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = { onStepProduction(batch, 1.0) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("+1 ${batch.unit}")
                                }
                                FilledTonalButton(
                                    onClick = { onStepProduction(batch, 5.0) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("+5 ${batch.unit}")
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeaderRow(
                    title = "Daily Deliveries",
                    countText = "${summary.outForDeliveryCount} in transit • ${summary.deliveredCount} delivered",
                    onViewAll = onNavigateDelivery
                )
            }

            if (activeDeliveriesPreview.isEmpty()) {
                item {
                    CompactInfoStrip(
                        text = if (dashboard.deliveries.isEmpty()) "No deliveries scheduled for this date."
                        else "All scheduled deliveries are completed!"
                    )
                }
            } else {
                items(activeDeliveriesPreview, key = { "ov_del_${it.id}" }) { delivery ->
                    val (bg, fg) = deliveryStatusColors(delivery.deliveryStatus)
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = delivery.customerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = delivery.deliveryAddress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                StatusBadge(delivery.deliveryStatus.label, bg, fg)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onMarkDelivered(delivery) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Done")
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
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = subValue,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
        modifier = modifier
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1
        )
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
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = countText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onViewAll) {
            Text("View all")
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun CompactInfoStrip(text: String) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        )
    }
}
