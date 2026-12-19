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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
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
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryMedia
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.deliveryStatusColors
import com.example.ui.theme.CosmicNavySurface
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
    showDateBadge: Boolean,
    onGoToProduction: () -> Unit,
    onEditDelivery: (DeliveryRecord) -> Unit,
    onUpdateStatus: (DeliveryRecord, DeliveryStatus) -> Unit,
    onDeleteDelivery: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var statusFilter by remember { mutableStateOf<DeliveryStatus?>(null) }
    var deliveryPendingDelete by remember { mutableStateOf<DeliveryRecord?>(null) }

    val filtered = remember(deliveries, statusFilter) {
        if (statusFilter == null) deliveries else deliveries.filter { it.deliveryStatus == statusFilter }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DelivFilterChip(
                selected = statusFilter == null,
                onClick = { statusFilter = null },
                label = "All (${deliveries.size})"
            )
            DeliveryStatus.entries.forEach { st ->
                val count = deliveries.count { it.deliveryStatus == st }
                DelivFilterChip(
                    selected = statusFilter == st,
                    onClick = { statusFilter = if (statusFilter == st) null else st },
                    label = "${st.label} ($count)"
                )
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
                        onUpdateStatus = { newStatus -> onUpdateStatus(delivery, newStatus) },
                        onDeleteRequest = { deliveryPendingDelete = delivery }
                    )
                }
            }
        }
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

@Composable
private fun DeliveryRecordCard(
    delivery: DeliveryRecord,
    showDateBadge: Boolean,
    onEdit: () -> Unit,
    onUpdateStatus: (DeliveryStatus) -> Unit,
    onDeleteRequest: () -> Unit
) {
    val (bg, fg) = deliveryStatusColors(delivery.deliveryStatus)
    var statusMenuExpanded by remember { mutableStateOf(false) }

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
                        if (showDateBadge) {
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
                    if (delivery.effectiveDeliveryAmount > 0.0 || delivery.codAmount > 0.0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Amt ${DateKeyUtils.formatCurrency(delivery.effectiveDeliveryAmount)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = PrestigeGold
                            )
                            if (delivery.codAmount > 0.0 && delivery.codAmount != delivery.effectiveDeliveryAmount) {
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

            if (delivery.mediaType == DeliveryMedia.COURIER) {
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
                                text = "Courier: ${delivery.courierName.ifBlank { "Courier Service" }}",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextIcePrimary
                            )
                        }
                        val branchSlipParts = buildList {
                            if (delivery.courierBranch.isNotBlank()) add("Branch: ${delivery.courierBranch}")
                            if (delivery.courierSlipNo.isNotBlank()) add("Slip: ${delivery.courierSlipNo}")
                            if (delivery.deliveryFee > 0.0) add("Charge: ${DateKeyUtils.formatCurrency(delivery.deliveryFee)}")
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
            } else if (delivery.driverName.isNotBlank() || delivery.vehicleNote.isNotBlank() || delivery.deliveryFee > 0.0) {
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
                    if (delivery.deliveryFee > 0.0) {
                        Text(
                            text = "Fee: ${DateKeyUtils.formatCurrency(delivery.deliveryFee)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = TextNebulaMuted
                        )
                    }
                }
            }

            if (delivery.conditionEnabled) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = PrestigeGold.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, PrestigeGold.copy(0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Condition Amount",
                            style = MaterialTheme.typography.labelMedium,
                            color = PrestigeGold
                        )
                        Text(
                            text = DateKeyUtils.formatCurrency(delivery.conditionAmount),
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = PrestigeGold
                        )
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
