package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DateKeyUtils
import com.example.data.model.QcItemReadySummary
import com.example.data.model.QcLedgerCalculator
import com.example.data.model.QcLedgerSummary
import com.example.data.model.QcRecord
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.StatusBadge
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
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted

private enum class QcFilter(val label: String) {
    ALL("All"),
    READY_ONLY("Ready Stock"),
    PENDING_PACK("Pending Pack"),
    BRANDED("Branded"),
    NON_BRANDED("Non Branded")
}

@Composable
fun QcScreen(
    records: List<QcRecord>,
    allRecords: List<QcRecord> = records,
    summary: QcLedgerSummary,
    searchQuery: String = "",
    showDateBadge: Boolean,
    onAddQc: (prefillSummary: QcItemReadySummary?) -> Unit,
    onEditRecord: (QcRecord) -> Unit,
    onDispatchFromRecord: (QcRecord) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onShowAllDates: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf(QcFilter.ALL) }
    var expandItemTotals by remember { mutableStateOf(true) }
    var recordPendingDelete by remember { mutableStateOf<QcRecord?>(null) }
    var itemPendingEditSelection by remember { mutableStateOf<Pair<QcItemReadySummary, List<QcRecord>>?>(null) }

    val filteredItemSummaries = remember(summary.itemSummaries, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) summary.itemSummaries
        else summary.itemSummaries.filter { item ->
            item.itemNameLower.contains(q) ||
                item.customerNameLower.contains(q) ||
                item.brandType.lowercase().contains(q) ||
                item.itemSize.lowercase().contains(q)
        }
    }

    val filteredRecords = remember(records, activeFilter) {
        records.filter { rec ->
            when (activeFilter) {
                QcFilter.ALL -> true
                QcFilter.READY_ONLY -> rec.readyAvailableQty > 0.001
                QcFilter.PENDING_PACK -> rec.pendingPackQty > 0.001
                QcFilter.BRANDED -> !rec.isNonBranded
                QcFilter.NON_BRANDED -> rec.isNonBranded
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Row 1: Daily / Period QC & Pack Summary
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QcMetricPill(
                label = "Daily QC",
                value = DateKeyUtils.formatQty(summary.periodQcPassedQty),
                accent = NeonCyan,
                modifier = Modifier.weight(1f)
            )
            QcMetricPill(
                label = "Daily Packed",
                value = DateKeyUtils.formatQty(summary.periodPackedQty),
                accent = NeonEmerald,
                modifier = Modifier.weight(1f)
            )
            QcMetricPill(
                label = "Rejected",
                value = DateKeyUtils.formatQty(summary.periodRejectedQty),
                accent = if (summary.periodRejectedQty > 0.0) NeonRose else TextNebulaMuted,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 2: Total Ready Stock Across All Items
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QcMetricPill(
                label = "Total QC Ready",
                value = DateKeyUtils.formatQty(summary.allTimeReadyAvailableQty),
                accent = PrestigeGold,
                modifier = Modifier.weight(1f)
            )
            QcMetricPill(
                label = "Ready Items",
                value = "${summary.readyItemsCount}",
                accent = NeonEmerald,
                modifier = Modifier.weight(1f)
            )
            QcMetricPill(
                label = "Pending Pack",
                value = DateKeyUtils.formatQty(summary.allTimePendingPackQty),
                accent = CyberPurple,
                modifier = Modifier.weight(1f)
            )
        }

        Button(
            onClick = { onAddQc(null) },
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonEmerald.copy(alpha = 0.22f),
                contentColor = NeonEmerald
            ),
            border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.65f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .heightIn(min = 48.dp)
                .testTag("add_qc_record_btn")
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Log Daily QC & Pack",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }

        // Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QcFilter.entries.forEach { filter ->
                val count = when (filter) {
                    QcFilter.ALL -> records.size
                    QcFilter.READY_ONLY -> records.count { it.readyAvailableQty > 0.001 }
                    QcFilter.PENDING_PACK -> records.count { it.pendingPackQty > 0.001 }
                    QcFilter.BRANDED -> records.count { !it.isNonBranded }
                    QcFilter.NON_BRANDED -> records.count { it.isNonBranded }
                }
                val isSelected = activeFilter == filter
                FilterChip(
                    selected = isSelected,
                    onClick = { activeFilter = filter },
                    label = { Text("${filter.label} ($count)") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = GlassNavySurface,
                        labelColor = TextNebulaMuted,
                        selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                        selectedLabelColor = NeonCyan
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = GlassNavyElevated,
                        selectedBorderColor = NeonCyan
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("qc_filter_${filter.name.lowercase()}")
                )
            }
        }

        if (filteredRecords.isEmpty() && filteredItemSummaries.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyLedgerCard(
                    title = if (records.isEmpty()) "No QC & Pack entries logged" else "No matching QC entries",
                    subtitle = "Log daily inspected and packed items here to track total QC passed, packed, and ready stock per item.",
                    actionLabel = "Log Daily QC & Pack",
                    onActionClick = { onAddQc(null) }
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filteredItemSummaries.isNotEmpty()) {
                    item(key = "qc_ready_by_item_card") {
                        QcItemReadyTotalsCard(
                            itemSummaries = filteredItemSummaries,
                            expanded = expandItemTotals,
                            onToggleExpand = { expandItemTotals = !expandItemTotals },
                            onAddMore = onAddQc,
                            onEditSummary = { itemSummary ->
                                val matching = QcLedgerCalculator.matchingRecordsForSummary(
                                    summary = itemSummary,
                                    allRecords = allRecords
                                )
                                when (matching.size) {
                                    0 -> onAddQc(itemSummary)
                                    1 -> onEditRecord(matching.first())
                                    else -> itemPendingEditSelection = itemSummary to matching
                                }
                            }
                        )
                    }
                }

                if (filteredRecords.isEmpty()) {
                    item(key = "empty_filtered_qc_records") {
                        EmptyLedgerCard(
                            title = if (records.isEmpty() && allRecords.isNotEmpty()) {
                                "No QC entries on selected date"
                            } else {
                                "No entries on this date/filter"
                            },
                            subtitle = if (records.isEmpty() && allRecords.isNotEmpty()) {
                                "Total QC ready quantities are summarized above, or tap below to view and edit all ${allRecords.size} QC entries."
                            } else {
                                "Total QC ready quantities per item remain summarized above. Log new daily QC & Pack items anytime."
                            },
                            actionLabel = if (records.isEmpty() && allRecords.isNotEmpty()) {
                                "Show All QC Entries (${allRecords.size})"
                            } else {
                                "Log Daily QC & Pack"
                            },
                            onActionClick = {
                                if (records.isEmpty() && allRecords.isNotEmpty()) {
                                    onShowAllDates()
                                } else {
                                    onAddQc(null)
                                }
                            }
                        )
                    }
                } else {
                    items(filteredRecords, key = { it.id }) { rec ->
                        QcRecordCard(
                            record = rec,
                            showDateBadge = showDateBadge,
                            onEdit = { onEditRecord(rec) },
                            onDispatchReady = { onDispatchFromRecord(rec) },
                            onDeleteRequest = { recordPendingDelete = rec }
                        )
                    }
                }
            }
        }
    }

    itemPendingEditSelection?.let { (itemSummary, matchingList) ->
        AlertDialog(
            onDismissRequest = { itemPendingEditSelection = null },
            containerColor = CosmicNavySurface,
            title = {
                Text(
                    text = "Select QC Entry to Edit",
                    color = TextIcePrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${itemSummary.itemName} • ${if (itemSummary.isNonBranded) "Non Branded" else itemSummary.customerName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCyan
                    )
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                    ) {
                        items(matchingList, key = { "pick_qc_${it.id}" }) { rec ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = GlassNavySurface,
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                                onClick = {
                                    itemPendingEditSelection = null
                                    onEditRecord(rec)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("pick_edit_qc_${rec.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "${DateKeyUtils.formatDisplay(rec.dateKey)} (${rec.dateKey})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = TextIcePrimary
                                        )
                                        Text(
                                            text = "QC ${DateKeyUtils.formatQty(rec.qcPassedQty)} • Pack ${DateKeyUtils.formatQty(rec.packedQty)} • Out ${DateKeyUtils.formatQty(rec.dispatchedQty)} ${rec.unit}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = NeonEmerald
                                        )
                                        if (rec.packBatchNo.isNotBlank() || rec.notes.isNotBlank()) {
                                            Text(
                                                text = listOfNotNull(
                                                    rec.packBatchNo.takeIf { it.isNotBlank() }?.let { "Lot: $it" },
                                                    rec.notes.takeIf { it.isNotBlank() }
                                                ).joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextNebulaMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Edit entry",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { itemPendingEditSelection = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close")
                }
            }
        )
    }

    recordPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { recordPendingDelete = null },
            containerColor = CosmicNavySurface,
            title = { Text("Delete QC record?", color = TextIcePrimary) },
            text = {
                val scopeLabel = if (target.isNonBranded) "Non Branded" else target.customerName
                Text(
                    text = "Remove QC entry for ${target.itemName} ($scopeLabel) — QC ${DateKeyUtils.formatQty(target.qcPassedQty)} / Packed ${DateKeyUtils.formatQty(target.packedQty)} ${target.unit}?",
                    color = TextNebulaMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRecord(target.id)
                        recordPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonRose),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { recordPendingDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun QcItemReadyTotalsCard(
    itemSummaries: List<QcItemReadySummary>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onAddMore: (QcItemReadySummary) -> Unit,
    onEditSummary: (QcItemReadySummary) -> Unit
) {
    GlassNeonCard(
        cornerRadius = 20.dp,
        borderStart = NeonEmerald.copy(alpha = 0.72f),
        borderEnd = PrestigeGold.copy(alpha = 0.65f),
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("qc_ready_by_item_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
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
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "QC & Packed Ready by Item (${itemSummaries.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextIcePrimary
                    )
                    Text(
                        text = "Tap Edit or Log on any item to update stock",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextNebulaMuted
                    )
                }
            }
            IconButton(
                onClick = onToggleExpand,
                modifier = Modifier.testTag("toggle_qc_item_totals_btn")
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse QC item totals" else "Expand QC item totals",
                    tint = NeonCyan
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemSummaries.forEach { item ->
                    val accent = if (item.isNonBranded) CyberPurple else NeonCyan
                    val sizeSuffix = if (item.itemSize.isNotBlank()) " (${item.itemSize})" else ""
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GlassNavySurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        onClick = { onEditSummary(item) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.itemName}$sizeSuffix",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TextIcePrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (item.isNonBranded) "Non Branded • ${item.entriesCount} log(s)" else "${item.customerName} • ${item.entriesCount} log(s)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Ready: ${DateKeyUtils.formatQty(item.readyAvailableQty)} ${item.unit}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = if (item.readyAvailableQty > 0.001) NeonEmerald else TextNebulaMuted
                                    )
                                    if (item.pendingPackQty > 0.001) {
                                        Text(
                                            text = "Unpacked: ${DateKeyUtils.formatQty(item.pendingPackQty)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = PrestigeGold
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "QC ${DateKeyUtils.formatQty(item.totalQcPassedQty)} • Pack ${DateKeyUtils.formatQty(item.totalPackedQty)} • Out ${DateKeyUtils.formatQty(item.totalDispatchedQty)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = TextNebulaMuted,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { onEditSummary(item) },
                                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.55f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = null,
                                            tint = NeonEmerald,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Edit", color = NeonEmerald, style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = { onAddMore(item) },
                                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Add,
                                            contentDescription = null,
                                            tint = NeonCyan,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Log", color = NeonCyan, style = MaterialTheme.typography.labelSmall)
                                    }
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
private fun QcRecordCard(
    record: QcRecord,
    showDateBadge: Boolean,
    onEdit: () -> Unit,
    onDispatchReady: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val accent = if (record.isNonBranded) CyberPurple else NeonCyan
    val sizeSuffix = if (record.itemSize.isNotBlank()) " (${record.itemSize})" else ""

    GlassNeonCard(
        cornerRadius = 18.dp,
        borderStart = accent.copy(alpha = 0.6f),
        borderEnd = NeonEmerald.copy(alpha = 0.45f),
        onClick = onEdit,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.testTag("qc_card_${record.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusBadge(
                            label = record.normalizedBrandType,
                            bgColor = accent.copy(alpha = 0.2f),
                            fgColor = accent
                        )
                        if (record.readyAvailableQty > 0.001) {
                            StatusBadge(
                                label = "READY",
                                bgColor = NeonEmerald.copy(alpha = 0.18f),
                                fgColor = NeonEmerald
                            )
                        } else if (record.isFullyDispatched) {
                            StatusBadge(
                                label = "DISPATCHED",
                                bgColor = NeonBlue.copy(alpha = 0.18f),
                                fgColor = NeonBlue
                            )
                        }
                        if (showDateBadge) {
                            Text(
                                text = record.dateKey,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextNebulaMuted
                            )
                        }
                    }
                    Text(
                        text = "${record.itemName}$sizeSuffix",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextIcePrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (record.isNonBranded) "Non Branded Stock" else record.customerName,
                        style = MaterialTheme.typography.bodySmall,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Ready: ${DateKeyUtils.formatQty(record.readyAvailableQty)} ${record.unit}",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (record.readyAvailableQty > 0.001) NeonEmerald else TextNebulaMuted
                    )
                    Text(
                        text = "QC ${DateKeyUtils.formatQty(record.qcPassedQty)} • Pack ${DateKeyUtils.formatQty(record.packedQty)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = NeonCyan
                    )
                    if (record.rejectedQty > 0.001) {
                        Text(
                            text = "Rej: ${DateKeyUtils.formatQty(record.rejectedQty)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = NeonRose
                        )
                    }
                }
            }

            val meta = listOfNotNull(
                record.packBatchNo.takeIf { it.isNotBlank() }?.let { "Lot: $it" },
                record.inspectorName.takeIf { it.isNotBlank() }?.let { "QC: $it" },
                record.dispatchedQty.takeIf { it > 0.001 }?.let { "Out: ${DateKeyUtils.formatQty(it)} ${record.unit}" }
            ).joinToString(" • ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextNebulaMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (record.rawMaterialLinks.isNotEmpty()) {
                val deductionSummary = record.rawMaterialLinks.joinToString(" • ") { link ->
                    "${link.materialName}: -${DateKeyUtils.formatQty(link.deductedQty)} ${link.materialUnit}"
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CyberPurple.copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, CyberPurple.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Raw Mat Auto OUT (Countable): $deductionSummary",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = NeonCyan,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }

            if (record.notes.isNotBlank()) {
                Text(
                    text = record.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextNebulaMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider(color = GlassNavyElevated.copy(alpha = 0.7f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDispatchReady,
                    enabled = record.packedQty > 0.001,
                    border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dispatch_qc_ready_${record.id}")
                ) {
                    Icon(
                        imageVector = if (record.readyAvailableQty > 0.001) {
                            Icons.Outlined.LocalShipping
                        } else {
                            Icons.Outlined.CheckCircle
                        },
                        contentDescription = null,
                        tint = PrestigeGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (record.readyAvailableQty > 0.001) "Dispatch" else "Adjust Out",
                        style = MaterialTheme.typography.labelMedium,
                        color = PrestigeGold
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onEdit,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("edit_qc_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit QC record",
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Edit",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                    }
                    IconButton(
                        onClick = onDeleteRequest,
                        modifier = Modifier.testTag("delete_qc_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete QC record",
                            tint = NeonRose,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QcMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = GlassNavySurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.48f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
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
