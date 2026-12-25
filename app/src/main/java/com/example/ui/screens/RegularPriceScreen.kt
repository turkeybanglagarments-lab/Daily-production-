package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.data.model.DateKeyUtils
import com.example.data.model.ItemCatalogUtils
import com.example.data.model.RegularPriceItem
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.GlassNeonCard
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

@Composable
fun RegularPriceScreen(
    items: List<RegularPriceItem>,
    allItems: List<RegularPriceItem>,
    activeBrandType: String,
    searchQuery: String,
    onSelectBrandType: (String) -> Unit,
    onAddPriceItem: (brandType: String) -> Unit,
    onEditPriceItem: (RegularPriceItem) -> Unit,
    onDeletePriceItem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDelete by remember { mutableStateOf<RegularPriceItem?>(null) }

    val brandedCount = remember(allItems) {
        allItems.count { it.brandType == ItemCatalogUtils.BRANDED }
    }
    val nonBrandedCount = remember(allItems) {
        allItems.count { it.brandType == ItemCatalogUtils.NON_BRANDED }
    }
    val visibleItems = remember(items, activeBrandType) {
        items.filter { it.brandType == activeBrandType }
    }

    val activeAccent = if (activeBrandType == ItemCatalogUtils.BRANDED) NeonCyan else PrestigeGold

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("regular_price_screen")
    ) {
        // 2-Part Branded & Non Branded Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BrandPartSelectorTile(
                title = ItemCatalogUtils.BRANDED,
                count = brandedCount,
                selected = activeBrandType == ItemCatalogUtils.BRANDED,
                accent = NeonCyan,
                onClick = { onSelectBrandType(ItemCatalogUtils.BRANDED) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("regular_price_tab_branded")
            )
            BrandPartSelectorTile(
                title = ItemCatalogUtils.NON_BRANDED,
                count = nonBrandedCount,
                selected = activeBrandType == ItemCatalogUtils.NON_BRANDED,
                accent = PrestigeGold,
                onClick = { onSelectBrandType(ItemCatalogUtils.NON_BRANDED) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("regular_price_tab_non_branded")
            )
        }

        // Active Part Status Banner (creation actions live in the 3-dot sidebar menu)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = GlassNavySurface.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$activeBrandType Regular Prices",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextIcePrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${visibleItems.size} item${if (visibleItems.size == 1) "" else "s"} • Item, Size, Colour & Unit Price",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextNebulaMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "⋮ Menu to Add",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = activeAccent
                )
            }
        }

        if (visibleItems.isEmpty()) {
            Box(modifier = Modifier.padding(16.dp)) {
                val emptyTitle = if (searchQuery.isNotBlank()) {
                    "No matching $activeBrandType items"
                } else {
                    "No $activeBrandType regular prices yet"
                }
                val emptySubtitle = if (searchQuery.isNotBlank()) {
                    "Try a different search keyword or switch between Branded and Non Branded."
                } else {
                    "Add $activeBrandType item name, size, colour, and unit price separately here for quick reference."
                }
                EmptyLedgerCard(
                    title = emptyTitle,
                    subtitle = emptySubtitle,
                    actionLabel = "Add $activeBrandType Item",
                    onActionClick = { onAddPriceItem(activeBrandType) }
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("regular_price_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(visibleItems, key = { it.id }) { priceItem ->
                    RegularPriceItemCard(
                        item = priceItem,
                        onEdit = { onEditPriceItem(priceItem) },
                        onDeleteRequest = { pendingDelete = priceItem }
                    )
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = CosmicNavySurface,
            title = { Text("Delete regular price?", color = TextIcePrimary) },
            text = {
                val details = listOfNotNull(
                    target.brandType,
                    target.itemSize.takeIf { it.isNotBlank() }?.let { "Size: $it" },
                    target.itemColor.takeIf { it.isNotBlank() }?.let { "Colour: $it" }
                ).joinToString(" • ")
                Text(
                    text = "Remove ${target.itemName} ($details) from Regular Price list?",
                    color = TextNebulaMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePriceItem(target.id)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonRose),
                    modifier = Modifier.testTag("confirm_delete_regular_price_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDelete = null },
                    modifier = Modifier.testTag("cancel_delete_regular_price_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun BrandPartSelectorTile(
    title: String,
    count: Int,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else GlassNavySurface.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else GlassNavyElevated
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (title == ItemCatalogUtils.BRANDED) Icons.Outlined.Verified else Icons.Outlined.Category,
                    contentDescription = null,
                    tint = if (selected) accent else TextNebulaMuted,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) TextIcePrimary else TextNebulaMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = if (selected) accent.copy(alpha = 0.22f) else GlassNavyElevated.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, if (selected) accent.copy(alpha = 0.6f) else GlassNavyElevated)
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) accent else TextNebulaMuted,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RegularPriceItemCard(
    item: RegularPriceItem,
    onEdit: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val isBranded = item.brandType == ItemCatalogUtils.BRANDED
    val accent = if (isBranded) NeonCyan else PrestigeGold
    val swatchColor = remember(item.itemColor) { resolveColorSwatch(item.itemColor) }

    GlassNeonCard(
        cornerRadius = 20.dp,
        borderStart = accent.copy(alpha = 0.62f),
        borderEnd = CyberPurple.copy(alpha = 0.35f),
        contentPadding = PaddingValues(15.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("regular_price_card_${item.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = item.brandType.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = item.itemName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextIcePrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NeonEmerald.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = DateKeyUtils.formatCurrency(item.unitPrice),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = NeonEmerald,
                            maxLines = 1
                        )
                        Text(
                            text = "per ${item.unit.ifBlank { "pcs" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextNebulaMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = GlassNavyElevated.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, NeonBlue.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Straighten,
                        contentDescription = null,
                        tint = NeonBlue,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Size: ${item.itemSize.ifBlank { "Standard" }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextIcePrimary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = GlassNavyElevated.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, CyberPurple.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (swatchColor != null) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = null,
                            tint = CyberPurple,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = "Colour: ${item.itemColor.ifBlank { "Any" }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextIcePrimary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = GlassNavyElevated.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, GlassNavyElevated)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Sell,
                        contentDescription = null,
                        tint = TextNebulaMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Unit: ${item.unit.ifBlank { "pcs" }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextNebulaMuted
                    )
                }
            }

            if (item.costPrice > 0.0) {
                val margin = item.unitPrice - item.costPrice
                val marginPct = if (item.unitPrice > 0.0) ((margin / item.unitPrice) * 100.0).toInt() else 0
                val marginAccent = if (margin >= 0.0) NeonEmerald else NeonRose
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = marginAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, marginAccent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "Cost ${DateKeyUtils.formatCurrency(item.costPrice)} • Margin ${DateKeyUtils.formatCurrency(margin)} ($marginPct%)",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Medium,
                        color = marginAccent,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }

            if (item.profitPercent > 0.0) {
                val unitProfit = item.unitPrice * (item.profitPercent / 100.0)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NeonEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "Sell Profit ${DateKeyUtils.formatQty(item.profitPercent)}% (${DateKeyUtils.formatCurrency(unitProfit)}/u)",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Medium,
                        color = NeonEmerald,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
        }

        if (item.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.notes,
                style = MaterialTheme.typography.bodySmall,
                color = TextNebulaMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        HorizontalDivider(
            color = GlassNavyElevated.copy(alpha = 0.7f),
            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("edit_regular_price_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit ${item.itemName} price",
                    tint = NeonCyan
                )
            }
            IconButton(
                onClick = onDeleteRequest,
                modifier = Modifier.testTag("delete_regular_price_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete ${item.itemName} price",
                    tint = NeonRose
                )
            }
        }
    }
}

private fun resolveColorSwatch(raw: String): Color? {
    val clean = raw.trim().lowercase()
    if (clean.isEmpty()) return null
    return when {
        clean.contains("white") -> Color(0xFFF8FAFC)
        clean.contains("black") -> Color(0xFF111827)
        clean.contains("kraft") || clean.contains("brown") -> Color(0xFFB08968)
        clean.contains("red") || clean.contains("maroon") -> Color(0xFFEF4444)
        clean.contains("blue") || clean.contains("navy") -> Color(0xFF3B82F6)
        clean.contains("cyan") || clean.contains("sky") -> Color(0xFF06B6D4)
        clean.contains("green") -> Color(0xFF10B981)
        clean.contains("yellow") -> Color(0xFFFACC15)
        clean.contains("gold") -> Color(0xFFF59E0B)
        clean.contains("orange") -> Color(0xFFF97316)
        clean.contains("pink") || clean.contains("rose") -> Color(0xFFEC4899)
        clean.contains("purple") || clean.contains("violet") -> Color(0xFF8B5CF6)
        clean.contains("grey") || clean.contains("gray") || clean.contains("silver") -> Color(0xFF94A3B8)
        clean.contains("clear") || clean.contains("transparent") -> Color(0xFFE0F2FE)
        else -> null
    }
}
