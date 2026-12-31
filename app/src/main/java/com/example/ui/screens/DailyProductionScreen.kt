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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyProductionLog
import com.example.data.model.DailyProductionPoolSummary
import com.example.data.model.DateKeyUtils
import com.example.data.model.ExcessProductionCarryoverCalculator
import com.example.data.model.ItemCatalogUtils
import com.example.data.model.ProductionQcSyncHelper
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
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted

private enum class DailyProdFilter(val label: String) {
    ALL("All"),
    DUE_ONLY("Due Available"),
    QC_READY("QC Ready"),
    PENDING_PACK("Pending Pack"),
    USED_UP("Fully Used"),
    BRANDED("Branded"),
    NON_BRANDED("Non Branded")
}

@Composable
fun DailyProductionScreen(
    logs: List<DailyProductionLog>,
    allLogs: List<DailyProductionLog> = logs,
    allPools: List<DailyProductionPoolSummary>,
    qcRecords: List<QcRecord> = emptyList(),
    allQcRecords: List<QcRecord> = qcRecords,
    qcSummary: QcLedgerSummary = QcLedgerSummary(),
    searchQuery: String = "",
    showDateBadge: Boolean,
    onAddLog: () -> Unit,
    onAddToPool: (DailyProductionPoolSummary) -> Unit,
    onAddQcForSummary: (QcItemReadySummary) -> Unit = {},
    onEditLog: (DailyProductionLog) -> Unit,
    onEditQcRecord: (QcRecord) -> Unit = {},
    onDispatchQcRecord: (QcRecord) -> Unit = {},
    onDeleteLog: (String) -> Unit,
    onDeleteQcRecord: (String) -> Unit = {},
    onShowAllDates: () -> Unit = {},
    onOpenProductionTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf(DailyProdFilter.ALL) }
    var expandPools by remember { mutableStateOf(true) }
    var expandQcTotals by remember { mutableStateOf(true) }
    var logPendingDelete by remember { mutableStateOf<DailyProductionLog?>(null) }
    var qcPendingDelete by remember { mutableStateOf<QcRecord?>(null) }
    var itemPendingEditSelection by remember { mutableStateOf<Pair<QcItemReadySummary, List<QcRecord>>?>(null) }

    val qcByDailyLogId = remember(allQcRecords) {
        ProductionQcSyncHelper.buildQcRecordByDailyLogId(allQcRecords)
    }

    val legacyQcRecords = remember(qcRecords) {
        qcRecords.filter { ProductionQcSyncHelper.isStandaloneLegacyQcRecord(it) }
    }

    val availablePools = remember(allPools, searchQuery) {
        val q = searchQuery.trim().lowercase()
        allPools.filter { pool ->
            pool.totalAvailableQty > 0.001 && (
                q.isEmpty() ||
                    pool.customerNameLower.contains(q) ||
                    pool.itemNameLower.contains(q) ||
                    pool.brandType.lowercase().contains(q)
                )
        }
    }

    val filteredItemSummaries = remember(qcSummary.itemSummaries, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) qcSummary.itemSummaries
        else qcSummary.itemSummaries.filter { item ->
            item.itemNameLower.contains(q) ||
                item.customerNameLower.contains(q) ||
                item.brandType.lowercase().contains(q) ||
                item.itemSize.lowercase().contains(q)
        }
    }

    val filteredLogs = remember(logs, activeFilter, qcByDailyLogId) {
        logs.filter { log ->
            val linkedQc = qcByDailyLogId[ProductionQcSyncHelper.sanitizeBatchIdForDoc(log.id)]
            when (activeFilter) {
                DailyProdFilter.ALL -> true
                DailyProdFilter.DUE_ONLY -> log.remainingQty > 0.001
                DailyProdFilter.QC_READY -> (linkedQc?.readyAvailableQty ?: 0.0) > 0.001
                DailyProdFilter.PENDING_PACK -> (linkedQc?.pendingPackQty ?: 0.0) > 0.001
                DailyProdFilter.USED_UP -> log.isDepleted
                DailyProdFilter.BRANDED -> !log.isNonBranded
                DailyProdFilter.NON_BRANDED -> log.isNonBranded
            }
        }
    }

    val filteredLegacyQcRecords = remember(legacyQcRecords, activeFilter) {
        legacyQcRecords.filter { rec ->
            when (activeFilter) {
                DailyProdFilter.ALL -> true
                DailyProdFilter.DUE_ONLY -> rec.readyAvailableQty > 0.001
                DailyProdFilter.QC_READY -> rec.readyAvailableQty > 0.001
                DailyProdFilter.PENDING_PACK -> rec.pendingPackQty > 0.001
                DailyProdFilter.USED_UP -> rec.isFullyDispatched
                DailyProdFilter.BRANDED -> !rec.isNonBranded
                DailyProdFilter.NON_BRANDED -> rec.isNonBranded
            }
        }
    }

    val periodProduced = remember(logs) { logs.sumOf { it.producedQty } }
    val periodUsed = remember(logs) { logs.sumOf { it.usedQty } }
    val totalPoolAvailable = remember(allPools) { allPools.sumOf { it.totalAvailableQty } }

    fun openSmartEditorForQcRecord(rec: QcRecord) {
        val logId = ProductionQcSyncHelper.extractDailyLogIdFromQcDoc(rec.id)
        val matchedLog = if (logId != null) {
            allLogs.firstOrNull { ProductionQcSyncHelper.sanitizeBatchIdForDoc(it.id) == logId || it.id == logId }
        } else null
        if (matchedLog != null) {
            onEditLog(matchedLog)
        } else {
            onEditQcRecord(rec)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Row 1: Daily Production Metrics
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DailyProdMetricPill(
                label = "Produced",
                value = DateKeyUtils.formatQty(periodProduced),
                accent = NeonCyan,
                modifier = Modifier.weight(1f)
            )
            DailyProdMetricPill(
                label = "Used",
                value = DateKeyUtils.formatQty(periodUsed),
                accent = NeonEmerald,
                modifier = Modifier.weight(1f)
            )
            DailyProdMetricPill(
                label = "Due Pool",
                value = DateKeyUtils.formatQty(totalPoolAvailable),
                accent = PrestigeGold,
                modifier = Modifier.weight(1f)
            )
        }
        // Row 2: Integrated QC & Pack Metrics
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DailyProdMetricPill(
                label = "QC Passed",
                value = DateKeyUtils.formatQty(qcSummary.periodQcPassedQty),
                accent = NeonCyan,
                modifier = Modifier.weight(1f)
            )
            DailyProdMetricPill(
                label = "Packed",
                value = DateKeyUtils.formatQty(qcSummary.periodPackedQty),
                accent = NeonEmerald,
                modifier = Modifier.weight(1f)
            )
            DailyProdMetricPill(
                label = "QC Ready",
                value = DateKeyUtils.formatQty(qcSummary.allTimeReadyAvailableQty),
                accent = PrestigeGold,
                modifier = Modifier.weight(1f)
            )
            DailyProdMetricPill(
                label = "Rejected",
                value = DateKeyUtils.formatQty(qcSummary.periodRejectedQty),
                accent = if (qcSummary.periodRejectedQty > 0.0) NeonRose else TextNebulaMuted,
                modifier = Modifier.weight(0.9f)
            )
        }
        Text(
            text = "Daily Production + QC & Pack • Countable Raw Mat auto-balances on QC Qty",
            style = MaterialTheme.typography.labelSmall,
            color = TextNebulaMuted,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
        )

        if (logs.isNotEmpty() || availablePools.isNotEmpty() || filteredItemSummaries.isNotEmpty() || legacyQcRecords.isNotEmpty()) {
            Button(
                onClick = onAddLog,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonEmerald.copy(alpha = 0.22f),
                    contentColor = NeonEmerald
                ),
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .heightIn(min = 48.dp)
                    .testTag("add_daily_production_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Add Daily Production & QC",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DailyProdFilter.entries.forEach { filter ->
                val count = when (filter) {
                    DailyProdFilter.ALL -> logs.size + legacyQcRecords.size
                    DailyProdFilter.DUE_ONLY -> logs.count { it.remainingQty > 0.001 }
                    DailyProdFilter.QC_READY -> logs.count {
                        (qcByDailyLogId[ProductionQcSyncHelper.sanitizeBatchIdForDoc(it.id)]?.readyAvailableQty ?: 0.0) > 0.001
                    } + legacyQcRecords.count { it.readyAvailableQty > 0.001 }
                    DailyProdFilter.PENDING_PACK -> logs.count {
                        (qcByDailyLogId[ProductionQcSyncHelper.sanitizeBatchIdForDoc(it.id)]?.pendingPackQty ?: 0.0) > 0.001
                    } + legacyQcRecords.count { it.pendingPackQty > 0.001 }
                    DailyProdFilter.USED_UP -> logs.count { it.isDepleted } + legacyQcRecords.count { it.isFullyDispatched }
                    DailyProdFilter.BRANDED -> logs.count { !it.isNonBranded } + legacyQcRecords.count { !it.isNonBranded }
                    DailyProdFilter.NON_BRANDED -> logs.count { it.isNonBranded } + legacyQcRecords.count { it.isNonBranded }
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
                        .testTag("daily_prod_filter_${filter.name.lowercase()}")
                )
            }
        }

        if (filteredLogs.isEmpty() && filteredLegacyQcRecords.isEmpty() && availablePools.isEmpty() && filteredItemSummaries.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyLedgerCard(
                    title = if (logs.isEmpty() && allQcRecords.isEmpty()) "No daily production & QC logged" else "No matching entries",
                    subtitle = "Add daily produced & QC inspected items together. Unused production stays due and QC ready stock tracks packed/dispatched quantities.",
                    actionLabel = "Add Daily Production & QC",
                    onActionClick = onAddLog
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
                        DailyProdQcReadyTotalsCard(
                            itemSummaries = filteredItemSummaries,
                            expanded = expandQcTotals,
                            onToggleExpand = { expandQcTotals = !expandQcTotals },
                            onAddMore = onAddQcForSummary,
                            onEditSummary = { itemSummary ->
                                val matching = QcLedgerCalculator.matchingRecordsForSummary(
                                    summary = itemSummary,
                                    allRecords = allQcRecords
                                )
                                when (matching.size) {
                                    0 -> onAddQcForSummary(itemSummary)
                                    1 -> openSmartEditorForQcRecord(matching.first())
                                    else -> itemPendingEditSelection = itemSummary to matching
                                }
                            }
                        )
                    }
                }

                if (availablePools.isNotEmpty()) {
                    item(key = "pool_balances_card") {
                        DailyProdPoolBalancesCard(
                            pools = availablePools,
                            expanded = expandPools,
                            onToggleExpand = { expandPools = !expandPools },
                            onAddToPool = onAddToPool,
                            onOpenProductionTab = onOpenProductionTab
                        )
                    }
                }

                if (filteredLogs.isEmpty() && filteredLegacyQcRecords.isEmpty()) {
                    item(key = "empty_filtered_logs") {
                        val hasAllDataOutsideDate = logs.isEmpty() && (allLogs.isNotEmpty() || allQcRecords.isNotEmpty())
                        EmptyLedgerCard(
                            title = if (hasAllDataOutsideDate) "No entries on selected date" else "No entries on this date/filter",
                            subtitle = if (hasAllDataOutsideDate) {
                                "Total QC ready and carry-forward due balances stay visible above, or show all recorded dates."
                            } else {
                                "Previous carry-forward due balances remain available above. Add a new Daily Production & QC entry anytime."
                            },
                            actionLabel = if (hasAllDataOutsideDate) {
                                "Show All Dates (${allLogs.size + allQcRecords.count { ProductionQcSyncHelper.isStandaloneLegacyQcRecord(it) }})"
                            } else {
                                "Add Daily Production & QC"
                            },
                            onActionClick = {
                                if (hasAllDataOutsideDate) onShowAllDates() else onAddLog()
                            }
                        )
                    }
                } else {
                    items(filteredLogs, key = { it.id }) { log ->
                        val matchingPool = remember(log, allPools) {
                            allPools.firstOrNull { pool ->
                                if (log.isNonBranded) {
                                    pool.isNonBranded &&
                                        pool.itemNameLower == ItemCatalogUtils.normalizeItemName(log.itemName).lowercase()
                                } else {
                                    !pool.isNonBranded &&
                                        pool.customerNameLower == log.customerName.trim().lowercase() &&
                                        pool.itemNameLower == ItemCatalogUtils.normalizeItemName(log.itemName).lowercase()
                                }
                            }
                        }
                        val linkedQc = qcByDailyLogId[ProductionQcSyncHelper.sanitizeBatchIdForDoc(log.id)]
                        DailyProductionLogCard(
                            log = log,
                            poolSummary = matchingPool,
                            linkedQc = linkedQc,
                            showDateBadge = showDateBadge,
                            onEdit = { onEditLog(log) },
                            onDispatchReady = { linkedQc?.let(onDispatchQcRecord) },
                            onDeleteRequest = { logPendingDelete = log }
                        )
                    }

                    if (filteredLegacyQcRecords.isNotEmpty()) {
                        item(key = "legacy_qc_section_header") {
                            Text(
                                text = "Previous Standalone QC Records (${filteredLegacyQcRecords.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PrestigeGold,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(filteredLegacyQcRecords, key = { "legacy_qc_${it.id}" }) { rec ->
                            LegacyQcRecordCard(
                                record = rec,
                                showDateBadge = showDateBadge,
                                onEdit = { openSmartEditorForQcRecord(rec) },
                                onDispatchReady = { onDispatchQcRecord(rec) },
                                onDeleteRequest = { qcPendingDelete = rec }
                            )
                        }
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
                    text = "Select Entry to Edit",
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
                                    openSmartEditorForQcRecord(rec)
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

    logPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { logPendingDelete = null },
            containerColor = CosmicNavySurface,
            title = { Text("Delete daily production?", color = TextIcePrimary) },
            text = {
                val scopeLabel = if (target.isNonBranded) "Non Branded" else target.customerName
                Text(
                    text = "Remove ${DateKeyUtils.formatQty(target.producedQty)} ${target.unit} ${target.itemName} ($scopeLabel) and any linked QC/Auto-OUT raw material entries?",
                    color = TextNebulaMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteLog(target.id)
                        logPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonRose),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { logPendingDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    qcPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { qcPendingDelete = null },
            containerColor = CosmicNavySurface,
            title = { Text("Delete legacy QC record?", color = TextIcePrimary) },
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
                        onDeleteQcRecord(target.id)
                        qcPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonRose),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { qcPendingDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DailyProdMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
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
private fun DailyProdQcReadyTotalsCard(
    itemSummaries: List<QcItemReadySummary>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onAddMore: (QcItemReadySummary) -> Unit,
    onEditSummary: (QcItemReadySummary) -> Unit
) {
    GlassNeonCard(
        cornerRadius = 18.dp,
        borderStart = NeonEmerald.copy(alpha = 0.72f),
        borderEnd = NeonCyan.copy(alpha = 0.55f),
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
                        text = "Tap Edit or Log on any item to update QC stock",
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
private fun DailyProdPoolBalancesCard(
    pools: List<DailyProductionPoolSummary>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onAddToPool: (DailyProductionPoolSummary) -> Unit,
    onOpenProductionTab: () -> Unit
) {
    val brandedGroups = remember(pools) {
        pools.filter { !it.isNonBranded }
            .groupBy { it.customerNameLower to it.customerName }
            .entries
            .toList()
    }
    val nonBrandedPools = remember(pools) {
        pools.filter { it.isNonBranded }
    }

    GlassNeonCard(
        cornerRadius = 18.dp,
        borderStart = PrestigeGold.copy(alpha = 0.72f),
        borderEnd = NeonCyan.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_prod_pools_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = null,
                        tint = PrestigeGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Carry-Forward Due Stock (${pools.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PrestigeGold
                        )
                        Text(
                            text = "Unused items stay due & add with new production automatically",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextNebulaMuted
                        )
                    }
                }
                IconButton(
                    onClick = onToggleExpand,
                    modifier = Modifier.testTag("daily_prod_pools_toggle")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "Collapse due stock" else "Expand due stock",
                        tint = PrestigeGold
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (brandedGroups.isNotEmpty()) {
                        Text(
                            text = "Customer-Wise Branded Pools",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan
                        )
                        brandedGroups.forEach { (_, items) ->
                            val custDisplay = items.firstOrNull()?.customerName.orEmpty()
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CosmicNavySurface.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PersonOutline,
                                            contentDescription = null,
                                            tint = NeonCyan,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = custDisplay,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextIcePrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "Due: ${DateKeyUtils.formatQty(items.sumOf { it.totalAvailableQty })}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = PrestigeGold
                                        )
                                    }
                                    HorizontalDivider(color = GlassNavyElevated)
                                    items.forEach { pool ->
                                        PoolRowItem(pool = pool, onAddToPool = onAddToPool)
                                    }
                                }
                            }
                        }
                    }

                    if (nonBrandedPools.isNotEmpty()) {
                        Text(
                            text = "Non Branded Shared Stock Pools",
                            style = MaterialTheme.typography.labelLarge,
                            color = CyberPurple
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CosmicNavySurface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, CyberPurple.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                nonBrandedPools.forEachIndexed { idx, pool ->
                                    PoolRowItem(pool = pool, onAddToPool = onAddToPool)
                                    if (idx < nonBrandedPools.lastIndex) {
                                        HorizontalDivider(color = GlassNavyElevated.copy(alpha = 0.6f))
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onOpenProductionTab,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("daily_prod_go_production_button")
                        ) {
                            Text("Use in Production", color = NeonCyan)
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
            }
        }
    }
}

@Composable
private fun PoolRowItem(
    pool: DailyProductionPoolSummary,
    onAddToPool: (DailyProductionPoolSummary) -> Unit
) {
    val sizeSuffix = if (pool.itemSize.isNotBlank()) " (${pool.itemSize})" else ""
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${pool.itemName}$sizeSuffix",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = TextIcePrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val breakdownText = if (pool.previousRemainingQty > 0.001 && pool.entries.size > 1) {
                "Prev ${DateKeyUtils.formatQty(pool.previousRemainingQty)} + Latest ${DateKeyUtils.formatQty(pool.latestAddedQty)} -> Avail ${DateKeyUtils.formatQty(pool.totalAvailableQty)} ${pool.unit}"
            } else {
                "Produced ${DateKeyUtils.formatQty(pool.totalProducedQty)} • Used ${DateKeyUtils.formatQty(pool.totalUsedQty)} • Due ${DateKeyUtils.formatQty(pool.totalAvailableQty)} ${pool.unit}"
            }
            Text(
                text = breakdownText,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFamily,
                color = TextNebulaMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        TextButton(
            onClick = { onAddToPool(pool) },
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = "Add more to ${pool.itemName}",
                tint = NeonCyan,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            Text("Add", color = NeonCyan)
        }
    }
}

@Composable
private fun DailyProductionLogCard(
    log: DailyProductionLog,
    poolSummary: DailyProductionPoolSummary?,
    linkedQc: QcRecord?,
    showDateBadge: Boolean,
    onEdit: () -> Unit,
    onDispatchReady: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val accent = if (log.isNonBranded) CyberPurple else NeonCyan
    val progress = if (log.producedQty <= 0.0) 0f else (log.usedQty / log.producedQty).toFloat().coerceIn(0f, 1f)

    val borderCol = if (log.isDepleted) NeonEmerald else accent
    GlassNeonCard(
        cornerRadius = 18.dp,
        borderStart = borderCol.copy(alpha = 0.72f),
        borderEnd = accent.copy(alpha = 0.45f),
        onClick = onEdit,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_prod_card_${log.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        StatusBadge(
                            label = log.normalizedBrandType,
                            bgColor = if (log.isNonBranded) CyberPurple.copy(alpha = 0.24f) else StatusInfoBg,
                            fgColor = if (log.isNonBranded) CyberPurple else StatusInfoFg
                        )
                        if (linkedQc != null && linkedQc.readyAvailableQty > 0.001) {
                            StatusBadge(
                                label = "QC READY",
                                bgColor = NeonEmerald.copy(alpha = 0.2f),
                                fgColor = NeonEmerald
                            )
                        }
                        if (ExcessProductionCarryoverCalculator.isAutoExcessLogId(log.id)) {
                            StatusBadge(
                                label = "Auto Excess",
                                bgColor = PrestigeGold.copy(alpha = 0.22f),
                                fgColor = PrestigeGold
                            )
                        }
                        if (showDateBadge) {
                            Text(
                                text = DateKeyUtils.formatDisplay(log.dateKey),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextNebulaMuted
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (log.customerName.isNotBlank()) {
                            log.customerName
                        } else {
                            "Non Branded Total Pool"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextIcePrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val sizePart = if (log.itemSize.isNotBlank()) " (${log.itemSize})" else ""
                    Text(
                        text = "${log.itemName}$sizePart",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NeonCyan,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                StatusBadge(
                    label = if (log.isDepleted) "Used Up" else "Due: ${DateKeyUtils.formatQty(log.remainingQty)} ${log.unit}",
                    bgColor = if (log.isDepleted) StatusSuccessBg else StatusWarningBg,
                    fgColor = if (log.isDepleted) StatusSuccessFg else StatusWarningFg
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CosmicNavySurface.copy(alpha = 0.8f),
                border = BorderStroke(0.9.dp, GlassNavyElevated),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Produced", style = MaterialTheme.typography.labelSmall, color = TextNebulaMuted)
                        Text(
                            text = "${DateKeyUtils.formatQty(log.producedQty)} ${log.unit}",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("QC Passed", style = MaterialTheme.typography.labelSmall, color = TextNebulaMuted)
                        Text(
                            text = if (linkedQc != null) "${DateKeyUtils.formatQty(linkedQc.qcPassedQty)} ${linkedQc.unit}" else "—",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (linkedQc != null) NeonEmerald else TextNebulaMuted
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Used", style = MaterialTheme.typography.labelSmall, color = TextNebulaMuted)
                        Text(
                            text = "${DateKeyUtils.formatQty(log.usedQty)} ${log.unit}",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = NeonEmerald
                        )
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("Due Left", style = MaterialTheme.typography.labelSmall, color = TextNebulaMuted)
                        Text(
                            text = "${DateKeyUtils.formatQty(log.remainingQty)} ${log.unit}",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (log.isDepleted) NeonEmerald else PrestigeGold
                        )
                    }
                }
            }

            if (linkedQc != null) {
                val qcSummaryParts = listOfNotNull(
                    "Pack ${DateKeyUtils.formatQty(linkedQc.packedQty)}",
                    "Ready ${DateKeyUtils.formatQty(linkedQc.readyAvailableQty)}",
                    linkedQc.dispatchedQty.takeIf { it > 0.001 }?.let { "Out ${DateKeyUtils.formatQty(it)}" },
                    linkedQc.rejectedQty.takeIf { it > 0.001 }?.let { "Rej ${DateKeyUtils.formatQty(it)}" },
                    linkedQc.packBatchNo.takeIf { it.isNotBlank() }?.let { "Lot $it" }
                ).joinToString(" • ")
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NeonEmerald.copy(alpha = 0.09f),
                    border = BorderStroke(0.8.dp, NeonEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = qcSummaryParts,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = NeonEmerald,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(100.dp)),
                color = if (log.isDepleted) NeonEmerald else NeonCyan,
                trackColor = GlassNavyElevated
            )

            if (poolSummary != null && poolSummary.totalAvailableQty > log.remainingQty + 0.001) {
                Text(
                    text = "Combined Pool Total Available: ${DateKeyUtils.formatQty(poolSummary.totalAvailableQty)} ${poolSummary.unit} (across ${poolSummary.entries.size} open entries)",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = PrestigeGold
                )
            }

            if (log.shiftOrLine.isNotBlank() || log.supervisor.isNotBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (log.shiftOrLine.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = log.shiftOrLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextNebulaMuted
                            )
                        }
                    }
                    if (log.supervisor.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.PrecisionManufacturing,
                                contentDescription = null,
                                tint = CyberPurple,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = log.supervisor,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextNebulaMuted
                            )
                        }
                    }
                }
            }

            if (log.rawMaterialLinks.isNotEmpty()) {
                val deductionSummary = log.rawMaterialLinks.joinToString(" • ") { link ->
                    "${link.materialName}: -${DateKeyUtils.formatQty(link.deductedQty)} ${link.materialUnit}"
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NeonCyan.copy(alpha = 0.08f),
                    border = BorderStroke(0.8.dp, NeonCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Raw Mat Auto OUT (Uncountable): $deductionSummary",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = NeonCyan,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }

            if (linkedQc != null && linkedQc.rawMaterialLinks.isNotEmpty()) {
                val qcDeductionSummary = linkedQc.rawMaterialLinks.joinToString(" • ") { link ->
                    "${link.materialName}: -${DateKeyUtils.formatQty(link.deductedQty)} ${link.materialUnit}"
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CyberPurple.copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, CyberPurple.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "QC Raw Mat Auto OUT (Countable): $qcDeductionSummary",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = NeonCyan,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }

            if (log.notes.isNotBlank()) {
                Text(
                    text = "Notes: ${log.notes}",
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
                if (linkedQc != null && linkedQc.packedQty > 0.001) {
                    OutlinedButton(
                        onClick = onDispatchReady,
                        border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("dispatch_daily_prod_qc_${log.id}")
                    ) {
                        Icon(
                            imageVector = if (linkedQc.readyAvailableQty > 0.001) {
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
                            text = if (linkedQc.readyAvailableQty > 0.001) "Dispatch QC" else "Adjust Out",
                            style = MaterialTheme.typography.labelMedium,
                            color = PrestigeGold
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_daily_prod_${log.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit daily production",
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onDeleteRequest,
                        modifier = Modifier.testTag("delete_daily_prod_${log.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete daily production",
                            tint = NeonRose,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegacyQcRecordCard(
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

