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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.outlined.Schedule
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
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CosmicNavySurface
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.GlassNavyElevated
import com.example.ui.theme.GlassNavySurface
import com.example.ui.theme.JetBrainsMonoFamily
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
    USED_UP("Fully Used"),
    BRANDED("Branded"),
    NON_BRANDED("Non Branded")
}

@Composable
fun DailyProductionScreen(
    logs: List<DailyProductionLog>,
    allPools: List<DailyProductionPoolSummary>,
    searchQuery: String = "",
    showDateBadge: Boolean,
    onAddLog: () -> Unit,
    onAddToPool: (DailyProductionPoolSummary) -> Unit,
    onEditLog: (DailyProductionLog) -> Unit,
    onDeleteLog: (String) -> Unit,
    onOpenProductionTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf(DailyProdFilter.ALL) }
    var expandPools by remember { mutableStateOf(true) }
    var logPendingDelete by remember { mutableStateOf<DailyProductionLog?>(null) }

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

    val filteredLogs = remember(logs, activeFilter) {
        logs.filter { log ->
            when (activeFilter) {
                DailyProdFilter.ALL -> true
                DailyProdFilter.DUE_ONLY -> log.remainingQty > 0.001
                DailyProdFilter.USED_UP -> log.isDepleted
                DailyProdFilter.BRANDED -> !log.isNonBranded
                DailyProdFilter.NON_BRANDED -> log.isNonBranded
            }
        }
    }

    val periodProduced = remember(logs) { logs.sumOf { it.producedQty } }
    val periodBrandedProduced = remember(logs) { logs.filter { !it.isNonBranded }.sumOf { it.producedQty } }
    val periodNonBrandedProduced = remember(logs) { logs.filter { it.isNonBranded }.sumOf { it.producedQty } }
    val periodUsed = remember(logs) { logs.sumOf { it.usedQty } }
    val totalPoolAvailable = remember(allPools) { allPools.sumOf { it.totalAvailableQty } }

    Column(modifier = modifier.fillMaxSize()) {
        // Summary Strip (Separate Daily Production Ledger)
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DailyProdMetricPill(
                label = "Branded (${logs.count { !it.isNonBranded }})",
                value = DateKeyUtils.formatQty(periodBrandedProduced),
                accent = NeonCyan,
                modifier = Modifier.weight(1f)
            )
            DailyProdMetricPill(
                label = "Non Branded (${logs.count { it.isNonBranded }})",
                value = DateKeyUtils.formatQty(periodNonBrandedProduced),
                accent = CyberPurple,
                modifier = Modifier.weight(1f)
            )
        }
        Text(
            text = "Separate Daily Production Hishab • Does not affect Product/Order totals",
            style = MaterialTheme.typography.labelSmall,
            color = TextNebulaMuted,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
        )

        if (logs.isNotEmpty() || availablePools.isNotEmpty()) {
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
                    text = "Add Daily Production",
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
                    DailyProdFilter.ALL -> logs.size
                    DailyProdFilter.DUE_ONLY -> logs.count { it.remainingQty > 0.001 }
                    DailyProdFilter.USED_UP -> logs.count { it.isDepleted }
                    DailyProdFilter.BRANDED -> logs.count { !it.isNonBranded }
                    DailyProdFilter.NON_BRANDED -> logs.count { it.isNonBranded }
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

        if (filteredLogs.isEmpty() && availablePools.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyLedgerCard(
                    title = if (logs.isEmpty()) "No daily production logged" else "No matching entries",
                    subtitle = "Add daily produced items with Customer Name (or Non Branded). Unused stock stays due automatically and flows to Production.",
                    actionLabel = "Add Daily Production",
                    onActionClick = onAddLog
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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

                if (filteredLogs.isEmpty()) {
                    item(key = "empty_filtered_logs") {
                        EmptyLedgerCard(
                            title = "No entries on this date/filter",
                            subtitle = "Previous carry-forward due balances remain available in the pool above. Add a new Daily Production entry anytime.",
                            actionLabel = "Add Daily Production",
                            onActionClick = onAddLog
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
                        DailyProductionLogCard(
                            log = log,
                            poolSummary = matchingPool,
                            showDateBadge = showDateBadge,
                            onEdit = { onEditLog(log) },
                            onDeleteRequest = { logPendingDelete = log }
                        )
                    }
                }
            }
        }
    }

    logPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { logPendingDelete = null },
            containerColor = CosmicNavySurface,
            title = { Text("Delete daily production?", color = TextIcePrimary) },
            text = {
                val scopeLabel = if (target.isNonBranded) "Non Branded" else target.customerName
                Text(
                    text = "Remove ${DateKeyUtils.formatQty(target.producedQty)} ${target.unit} ${target.itemName} ($scopeLabel)?",
                    color = TextNebulaMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteLog(target.id)
                        logPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonRose)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { logPendingDelete = null }) {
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
                            modifier = Modifier.testTag("daily_prod_go_production_button")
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
    showDateBadge: Boolean,
    onEdit: () -> Unit,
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
                horizontalArrangement = Arrangement.End,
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
