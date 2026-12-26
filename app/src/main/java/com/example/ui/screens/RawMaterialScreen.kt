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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.WarningAmber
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
import com.example.data.model.RawMaterialBalanceSummary
import com.example.data.model.RawMaterialEntry
import com.example.data.model.RawMaterialEntryType
import com.example.data.model.RawMaterialLedgerSummary
import com.example.data.model.RawMaterialNature
import com.example.data.model.RawMaterialSourceType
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

private enum class RawMaterialFilter(val label: String) {
    ALL("All"),
    IN_ONLY("Material IN"),
    OUT_ONLY("Material OUT"),
    DUE_ONLY("Supplier Due")
}

@Composable
fun RawMaterialScreen(
    entries: List<RawMaterialEntry>,
    summary: RawMaterialLedgerSummary,
    searchQuery: String = "",
    showDateBadge: Boolean,
    onAddIn: (prefillBalance: RawMaterialBalanceSummary?) -> Unit,
    onAddOut: (prefillBalance: RawMaterialBalanceSummary?) -> Unit,
    onEditEntry: (RawMaterialEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf(RawMaterialFilter.ALL) }
    var expandBalances by remember { mutableStateOf(true) }
    var entryPendingDelete by remember { mutableStateOf<RawMaterialEntry?>(null) }

    val filteredBalances = remember(summary.balances, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) summary.balances
        else summary.balances.filter { bal ->
            bal.materialNameLower.contains(q) ||
                bal.materialCategory.lowercase().contains(q) ||
                bal.materialSize.lowercase().contains(q) ||
                bal.lastSupplierName.lowercase().contains(q)
        }
    }

    val filteredEntries = remember(entries, activeFilter) {
        entries.filter { entry ->
            when (activeFilter) {
                RawMaterialFilter.ALL -> true
                RawMaterialFilter.IN_ONLY -> entry.isStockIn
                RawMaterialFilter.OUT_ONLY -> entry.isStockOut
                RawMaterialFilter.DUE_ONLY -> entry.isStockIn && entry.dueAmount > 0.01
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Row 1: Physical Stock IN / OUT / Total Balance
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RawMaterialMetricPill(
                label = "Stock Balance",
                value = DateKeyUtils.formatQty(summary.allTimeBalanceQty),
                accent = if (summary.allTimeBalanceQty > 0.0) NeonEmerald else PrestigeGold,
                modifier = Modifier.weight(1f)
            )
            RawMaterialMetricPill(
                label = "Period IN",
                value = "+${DateKeyUtils.formatQty(summary.periodInQty)}",
                accent = NeonCyan,
                modifier = Modifier.weight(1f)
            )
            RawMaterialMetricPill(
                label = "Period OUT",
                value = "-${DateKeyUtils.formatQty(summary.periodOutQty)}",
                accent = NeonRose,
                modifier = Modifier.weight(1f)
            )
        }

        // Row 2: Purchase Accounting (Bought / Paid / Due / Items)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RawMaterialMetricPill(
                label = "Bought (${summary.totalMaterialsCount})",
                value = DateKeyUtils.formatCurrency(summary.allTimePurchaseCost),
                accent = PrestigeGold,
                modifier = Modifier.weight(1f)
            )
            RawMaterialMetricPill(
                label = "Paid",
                value = DateKeyUtils.formatCurrency(summary.allTimePaidAmount),
                accent = NeonEmerald,
                modifier = Modifier.weight(1f)
            )
            RawMaterialMetricPill(
                label = "Supplier Due",
                value = DateKeyUtils.formatCurrency(summary.allTimeSupplierDue),
                accent = if (summary.allTimeSupplierDue > 0.01) NeonRose else NeonEmerald,
                modifier = Modifier.weight(1f)
            )
        }

        // Action Bar: Material IN & Material OUT
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { onAddIn(null) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonEmerald.copy(alpha = 0.22f),
                    contentColor = NeonEmerald
                ),
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("add_raw_material_in_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ArrowDownward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Material IN",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            OutlinedButton(
                onClick = { onAddOut(null) },
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = NeonRose.copy(alpha = 0.14f),
                    contentColor = NeonRose
                ),
                border = BorderStroke(1.dp, NeonRose.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("add_raw_material_out_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ArrowUpward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Material OUT",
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
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RawMaterialFilter.entries.forEach { filter ->
                val count = when (filter) {
                    RawMaterialFilter.ALL -> entries.size
                    RawMaterialFilter.IN_ONLY -> entries.count { it.isStockIn }
                    RawMaterialFilter.OUT_ONLY -> entries.count { it.isStockOut }
                    RawMaterialFilter.DUE_ONLY -> entries.count { it.isStockIn && it.dueAmount > 0.01 }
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
                        .testTag("raw_mat_filter_${filter.name.lowercase()}")
                )
            }
        }

        if (filteredEntries.isEmpty() && filteredBalances.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                EmptyLedgerCard(
                    title = if (entries.isEmpty()) "No raw materials recorded" else "No matching raw material entries",
                    subtitle = "Record purchased raw materials with Material IN and issue stock to production with Material OUT for automatic stock and payment balance.",
                    actionLabel = "Add Material IN",
                    onActionClick = { onAddIn(null) }
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (summary.warningBalances.isNotEmpty()) {
                    item(key = "raw_material_stock_warning_banner") {
                        RawMaterialStockWarningBanner(
                            warnings = summary.warningBalances,
                            onQuickRestockIn = { bal -> onAddIn(bal) }
                        )
                    }
                }

                if (filteredBalances.isNotEmpty()) {
                    item(key = "raw_material_balances_card") {
                        RawMaterialBalancesCard(
                            balances = filteredBalances,
                            expanded = expandBalances,
                            onToggleExpand = { expandBalances = !expandBalances },
                            onQuickIn = { bal -> onAddIn(bal) },
                            onQuickOut = { bal -> onAddOut(bal) }
                        )
                    }
                }

                if (filteredEntries.isEmpty()) {
                    item(key = "empty_filtered_raw_entries") {
                        EmptyLedgerCard(
                            title = "No entries on this date/filter",
                            subtitle = "All-time stock balances remain tracked above. Record a new Material IN purchase or Material OUT issue anytime.",
                            actionLabel = "Add Material IN",
                            onActionClick = { onAddIn(null) }
                        )
                    }
                } else {
                    items(filteredEntries, key = { it.id }) { entry ->
                        val matchingBalance = remember(entry, summary.balances) {
                            val key = "${entry.materialName.trim().lowercase()}::${entry.unit.trim().ifBlank { "kg" }.lowercase()}"
                            summary.balances.firstOrNull { it.balanceKey == key }
                        }
                        RawMaterialEntryCard(
                            entry = entry,
                            currentBalance = matchingBalance?.balanceQty,
                            showDateBadge = showDateBadge,
                            onEdit = { onEditEntry(entry) },
                            onDeleteRequest = { entryPendingDelete = entry }
                        )
                    }
                }
            }
        }
    }

    entryPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { entryPendingDelete = null },
            containerColor = CosmicNavySurface,
            title = { Text("Delete raw material entry?", color = TextIcePrimary) },
            text = {
                Text(
                    text = "Remove ${target.type.label}: ${DateKeyUtils.formatQty(target.quantity)} ${target.unit} ${target.materialName}?",
                    color = TextNebulaMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEntry(target.id)
                        entryPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonRose),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { entryPendingDelete = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun RawMaterialBalancesCard(
    balances: List<RawMaterialBalanceSummary>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onQuickIn: (RawMaterialBalanceSummary) -> Unit,
    onQuickOut: (RawMaterialBalanceSummary) -> Unit
) {
    GlassNeonCard(
        cornerRadius = 20.dp,
        borderStart = PrestigeGold.copy(alpha = 0.72f),
        borderEnd = NeonEmerald.copy(alpha = 0.65f),
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("raw_material_balances_card")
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
                    imageVector = Icons.Outlined.Inventory2,
                    contentDescription = null,
                    tint = PrestigeGold,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Raw Material Stock Balances (${balances.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextIcePrimary
                    )
                    Text(
                        text = "Total IN - OUT = Live Balance per material",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextNebulaMuted
                    )
                }
            }
            IconButton(
                onClick = onToggleExpand,
                modifier = Modifier.testTag("toggle_raw_balances_btn")
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse raw material balances" else "Expand raw material balances",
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
                balances.forEach { bal ->
                    val balAccent = when {
                        bal.balanceQty > 0.001 -> NeonEmerald
                        bal.balanceQty < -0.001 -> NeonRose
                        else -> PrestigeGold
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GlassNavySurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, balAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                            text = buildString {
                                                append(bal.materialName)
                                                if (bal.materialSize.isNotBlank()) append(" (${bal.materialSize})")
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = TextIcePrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        val isUncountable = bal.materialNature == RawMaterialNature.UNCOUNTABLE
                                        StatusBadge(
                                            label = if (isUncountable) "Uncountable • Prod" else "Countable • QC",
                                            bgColor = (if (isUncountable) NeonCyan else CyberPurple).copy(alpha = 0.18f),
                                            fgColor = if (isUncountable) NeonCyan else CyberPurple
                                        )
                                    }
                                    val subMeta = listOfNotNull(
                                        bal.materialCategory.takeIf { it.isNotBlank() },
                                        bal.lastSupplierName.takeIf { it.isNotBlank() }?.let { "Sup: $it" }
                                    ).joinToString(" • ")
                                    if (subMeta.isNotBlank()) {
                                        Text(
                                            text = subMeta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextNebulaMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Bal: ${DateKeyUtils.formatQty(bal.balanceQty)} ${bal.unit}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = balAccent
                                    )
                                    if (bal.isOutOfStock) {
                                        StatusBadge(
                                            label = "OUT OF STOCK",
                                            bgColor = NeonRose.copy(alpha = 0.2f),
                                            fgColor = NeonRose
                                        )
                                    } else if (bal.isLowStock) {
                                        StatusBadge(
                                            label = "LOW (Alert <= ${DateKeyUtils.formatQty(bal.effectiveThreshold)})",
                                            bgColor = PrestigeGold.copy(alpha = 0.2f),
                                            fgColor = PrestigeGold
                                        )
                                    } else if (bal.estimatedStockValue > 0.0) {
                                        Text(
                                            text = "Val ${DateKeyUtils.formatCurrency(bal.estimatedStockValue)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = PrestigeGold
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "IN ${DateKeyUtils.formatQty(bal.totalInQty)} • OUT ${DateKeyUtils.formatQty(bal.totalOutQty)} ${bal.unit}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonCyan
                                )
                                if (bal.supplierDueAmount > 0.01) {
                                    Text(
                                        text = "Due ${DateKeyUtils.formatCurrency(bal.supplierDueAmount)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = NeonRose
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onQuickIn(bal) },
                                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.6f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        tint = NeonEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("IN", color = NeonEmerald, style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { onQuickOut(bal) },
                                    border = BorderStroke(1.dp, NeonRose.copy(alpha = 0.6f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Remove,
                                        contentDescription = null,
                                        tint = NeonRose,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("OUT", color = NeonRose, style = MaterialTheme.typography.labelMedium)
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
private fun RawMaterialEntryCard(
    entry: RawMaterialEntry,
    currentBalance: Double?,
    showDateBadge: Boolean,
    onEdit: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val accent = if (entry.isStockIn) NeonEmerald else NeonRose
    GlassNeonCard(
        cornerRadius = 18.dp,
        borderStart = accent.copy(alpha = 0.6f),
        borderEnd = NeonBlue.copy(alpha = 0.45f),
        onClick = onEdit,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.testTag("raw_mat_card_${entry.id}")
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
                            label = if (entry.isStockIn) "IN" else "OUT",
                            bgColor = accent.copy(alpha = 0.2f),
                            fgColor = accent
                        )
                        if (entry.resolvedSourceType != RawMaterialSourceType.MANUAL) {
                            val srcColor = if (entry.resolvedSourceType == RawMaterialSourceType.DAILY_PRODUCTION) {
                                NeonCyan
                            } else {
                                CyberPurple
                            }
                            StatusBadge(
                                label = entry.resolvedSourceType.label,
                                bgColor = srcColor.copy(alpha = 0.2f),
                                fgColor = srcColor
                            )
                        }
                        if (entry.materialCategory.isNotBlank()) {
                            StatusBadge(
                                label = entry.materialCategory,
                                bgColor = CyberPurple.copy(alpha = 0.18f),
                                fgColor = NeonCyan
                            )
                        }
                        if (showDateBadge) {
                            Text(
                                text = entry.dateKey,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextNebulaMuted
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            append(entry.materialName)
                            if (entry.materialSize.isNotBlank()) append(" (${entry.materialSize})")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextIcePrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = if (entry.isStockIn) {
                        listOfNotNull(
                            entry.supplierName.takeIf { it.isNotBlank() }?.let { "Supplier: $it" },
                            entry.referenceNo.takeIf { it.isNotBlank() }?.let { "Bill/Ref: $it" }
                        ).joinToString(" • ")
                    } else {
                        listOfNotNull(
                            entry.usedFor.takeIf { it.isNotBlank() }?.let { "Used for: $it" },
                            entry.referenceNo.takeIf { it.isNotBlank() }?.let { "Issue Ref: $it" }
                        ).joinToString(" • ")
                    }
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextNebulaMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${if (entry.isStockIn) "+" else "-"}${DateKeyUtils.formatQty(entry.quantity)} ${entry.unit}",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    if (entry.effectiveTotalCost > 0.0) {
                        Text(
                            text = DateKeyUtils.formatCurrency(entry.effectiveTotalCost),
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = PrestigeGold
                        )
                    }
                }
            }

            if (entry.isStockIn && (entry.paidAmount > 0.0 || entry.dueAmount > 0.01)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Paid: ${DateKeyUtils.formatCurrency(entry.paidAmount)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = NeonEmerald
                    )
                    if (entry.dueAmount > 0.01) {
                        Text(
                            text = "Due: ${DateKeyUtils.formatCurrency(entry.dueAmount)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = NeonRose
                        )
                    }
                }
            }

            if (entry.notes.isNotBlank()) {
                Text(
                    text = entry.notes,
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
                Text(
                    text = currentBalance?.let {
                        "Material Stock Bal: ${DateKeyUtils.formatQty(it)} ${entry.unit}"
                    } ?: "Date: ${entry.dateKey}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = NeonCyan
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_raw_mat_${entry.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit raw material entry",
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDeleteRequest,
                        modifier = Modifier.testTag("delete_raw_mat_${entry.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete raw material entry",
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
private fun RawMaterialStockWarningBanner(
    warnings: List<RawMaterialBalanceSummary>,
    onQuickRestockIn: (RawMaterialBalanceSummary) -> Unit
) {
    val outCount = warnings.count { it.isOutOfStock }
    val lowCount = warnings.count { !it.isOutOfStock && it.isLowStock }
    val borderColor = if (outCount > 0) NeonRose else PrestigeGold

    GlassNeonCard(
        cornerRadius = 18.dp,
        borderStart = borderColor.copy(alpha = 0.85f),
        borderEnd = PrestigeGold.copy(alpha = 0.6f),
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("raw_material_stock_warning_banner")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = "Raw material stock warning",
                    tint = borderColor,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Raw Material Stock Warning (${warnings.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = borderColor
                    )
                    Text(
                        text = buildList {
                            if (outCount > 0) add("$outCount Out of Stock")
                            if (lowCount > 0) add("$lowCount Low Stock")
                        }.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextNebulaMuted
                    )
                }
            }

            warnings.forEach { bal ->
                val itemColor = if (bal.isOutOfStock) NeonRose else PrestigeGold
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = itemColor.copy(alpha = 0.1f),
                    border = BorderStroke(0.9.dp, itemColor.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${bal.materialName} (${bal.materialNature.label})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = TextIcePrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (bal.isOutOfStock) {
                                    "OUT OF STOCK • Remaining: ${DateKeyUtils.formatQty(bal.balanceQty)} ${bal.unit}"
                                } else {
                                    "LOW STOCK • Remaining: ${DateKeyUtils.formatQty(bal.balanceQty)} / Alert <= ${DateKeyUtils.formatQty(bal.effectiveThreshold)} ${bal.unit}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = itemColor
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { onQuickRestockIn(bal) },
                            border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.65f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("warning_restock_btn_${bal.balanceKey}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Restock ${bal.materialName}",
                                tint = NeonEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Restock IN", color = NeonEmerald, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RawMaterialMetricPill(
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
