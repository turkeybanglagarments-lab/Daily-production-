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
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.Fingerprint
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
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.OrderStatus
import com.example.data.model.ProductionBatch
import com.example.data.model.ProductionStatus
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.Floating3DIconBadge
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
import com.example.ui.theme.PrestigeGold
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted
import com.example.ui.viewmodel.DailyOpsDashboardUi

@Composable
fun OverviewScreen(
    dashboard: DailyOpsDashboardUi,
    onAddOrderClick: () -> Unit,
    onAddProductionClick: () -> Unit,
    onAddCustomerClick: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenAiHub: () -> Unit,
    onOpenSecurityVault: () -> Unit,
    onNavigateOrders: () -> Unit,
    onNavigateProduction: () -> Unit,
    onNavigateDelivery: () -> Unit,
    onSubmitProductionToDelivery: (ProductionBatch) -> Unit,
    onStepProduction: (ProductionBatch, Double) -> Unit,
    onMarkDelivered: (DeliveryRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = dashboard.summary
    val isCompletelyEmpty = dashboard.orders.isEmpty() &&
        dashboard.productions.isEmpty() &&
        dashboard.deliveries.isEmpty()

    val activeOrdersPreview = dashboard.orders
        .filter { it.orderStatus != OrderStatus.CANCELLED }
        .take(3)
    val activeBatchesPreview = dashboard.productions
        .filter { it.productionStatus != ProductionStatus.COMPLETED || !it.isSubmittedToDelivery }
        .take(3)
    val activeDeliveriesPreview = dashboard.deliveries
        .filter { it.deliveryStatus != DeliveryStatus.DELIVERED }
        .take(3)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Futuristic Cyber Hero Telemetry Card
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
                                    CosmicNavySurface.copy(alpha = 0.72f),
                                    Color(0xFF070F28).copy(alpha = 0.90f)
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (dashboard.showAllDates) "All Recorded Operations"
                                else DateKeyUtils.formatDisplay(dashboard.selectedDateKey),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextIcePrimary
                            )
                            Text(
                                text = "Orders -> Production -> Delivery Pipeline",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonCyan.copy(alpha = 0.85f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = NeonCyan.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, NeonCyan.copy(0.6f))
                        ) {
                            Text(
                                text = "${summary.productionPercent}% Output",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMonoFamily,
                                color = NeonCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroMetricTile(
                            label = "Orders",
                            value = "${summary.totalOrders}",
                            subValue = DateKeyUtils.formatCurrency(summary.totalOrderValue),
                            accent = NeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                        HeroMetricTile(
                            label = "Produced",
                            value = DateKeyUtils.formatQty(summary.totalProducedQty),
                            subValue = "of ${DateKeyUtils.formatQty(summary.totalTargetQty)}",
                            accent = CyberPurple,
                            modifier = Modifier.weight(1f)
                        )
                        HeroMetricTile(
                            label = "Delivered",
                            value = "${summary.deliveredCount}/${summary.totalDeliveries}",
                            subValue = "COD ${DateKeyUtils.formatCurrency(summary.pendingCodAmount)}",
                            accent = PrestigeGold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Futuristic 3D AI Hub + 3D Security Vault Showcase Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassNeonCard(
                    cornerRadius = 20.dp,
                    borderStart = NeonCyan.copy(0.75f),
                    borderEnd = CyberPurple.copy(0.75f),
                    onClick = onOpenAiHub,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier
                        .weight(1.15f)
                        .testTag("overview_ai_hub_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_robot_mascot_1797676447046),
                            contentDescription = "AI Robot Mascot",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .border(
                                    1.2.dp,
                                    Brush.linearGradient(listOf(NeonCyan, CyberPurple)),
                                    RoundedCornerShape(13.dp)
                                )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AI Tools & Pro",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextIcePrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Robot Copilot • Gold Tier",
                                style = MaterialTheme.typography.bodySmall,
                                color = PrestigeGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                GlassNeonCard(
                    cornerRadius = 20.dp,
                    borderStart = NeonBlue.copy(0.75f),
                    borderEnd = CyberPurple.copy(0.75f),
                    onClick = onOpenSecurityVault,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("overview_security_vault_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Floating3DIconBadge(
                            icon = Icons.Outlined.Fingerprint,
                            size = 46.dp,
                            primaryGlow = NeonBlue,
                            secondaryGlow = CyberPurple,
                            animateFloat = false
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "3D Vault",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextIcePrimary,
                                maxLines = 1
                            )
                            Text(
                                text = "Face ID • PIN",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Reports & Multi-Format Export Banner Card
        item {
            GlassNeonCard(
                cornerRadius = 18.dp,
                borderStart = PrestigeGold.copy(0.75f),
                borderEnd = NeonCyan.copy(0.75f),
                onClick = onOpenReports,
                contentPadding = PaddingValues(13.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("overview_reports_hub_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Floating3DIconBadge(
                            icon = Icons.Outlined.Assessment,
                            size = 44.dp,
                            primaryGlow = PrestigeGold,
                            secondaryGlow = NeonCyan,
                            animateFloat = false
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reports & Export Hub",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextIcePrimary,
                                maxLines = 1
                            )
                            Text(
                                text = "Daily • Date • Customer • Product (PDF, Excel, Print, Email, WhatsApp)",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = "Open Reports",
                        tint = PrestigeGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Quick Create Action Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickCreateButton(
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    label = "+ Order",
                    accent = NeonCyan,
                    onClick = onAddOrderClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_order_button")
                )
                QuickCreateButton(
                    icon = Icons.Outlined.Factory,
                    label = "+ Batch",
                    accent = CyberPurple,
                    onClick = onAddProductionClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_production_button")
                )
                QuickCreateButton(
                    icon = Icons.Outlined.People,
                    label = "+ Customer",
                    accent = PrestigeGold,
                    onClick = onAddCustomerClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_add_customer_button")
                )
            }
        }

        if (isCompletelyEmpty) {
            item {
                EmptyLedgerCard(
                    title = "No operations logged for this view",
                    subtitle = "Start by adding a customer order. It flows automatically into Production, and submitted production flows into Delivery.",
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

            if (activeOrdersPreview.isEmpty()) {
                item {
                    CompactInfoStrip(
                        text = if (dashboard.orders.isEmpty()) "No orders recorded for this date."
                        else "No active orders for this period."
                    )
                }
            } else {
                items(activeOrdersPreview, key = { "ov_ord_${it.id}" }) { order ->
                    val (bg, fg) = orderStatusColors(order.orderStatus)
                    val (payBg, payFg) = paymentStatusColors(order.paymentState)
                    GlassNeonCard(
                        cornerRadius = 18.dp,
                        borderStart = NeonCyan.copy(0.45f),
                        borderEnd = NeonBlue.copy(0.45f),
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
                                    text = "${order.effectiveItems.size} item(s) • ${order.itemName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextNebulaMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                        else "All production batches are completed and submitted!"
                    )
                }
            } else {
                items(activeBatchesPreview, key = { "ov_prod_${it.id}" }) { batch ->
                    val (bg, fg) = productionStatusColors(batch.productionStatus)
                    GlassNeonCard(
                        cornerRadius = 18.dp,
                        borderStart = CyberPurple.copy(0.5f),
                        borderEnd = NeonBlue.copy(0.5f),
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
                                        text = "${DateKeyUtils.formatQty(batch.producedQty)} / ${DateKeyUtils.formatQty(batch.targetQty)} ${batch.unit}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = NeonCyan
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
                                    text = "To Delivery",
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
                        text = if (dashboard.deliveries.isEmpty()) "Submit produced quantities in Production to create deliveries."
                        else "All deliveries are completed!"
                    )
                }
            } else {
                items(activeDeliveriesPreview, key = { "ov_del_${it.id}" }) { delivery ->
                    val (bg, fg) = deliveryStatusColors(delivery.deliveryStatus)
                    GlassNeonCard(
                        cornerRadius = 18.dp,
                        borderStart = PrestigeGold.copy(0.45f),
                        borderEnd = NeonCyan.copy(0.45f),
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
                                    text = delivery.itemsSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextNebulaMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                StatusBadge(delivery.deliveryStatus.label, bg, fg)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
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
        color = GlassNavyElevated.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                color = TextIcePrimary,
                maxLines = 1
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
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextIcePrimary
            )
            Text(
                text = countText,
                style = MaterialTheme.typography.bodySmall,
                color = TextNebulaMuted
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
