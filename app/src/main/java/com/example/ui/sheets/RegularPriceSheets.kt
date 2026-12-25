package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.DateKeyUtils
import com.example.data.model.ItemCatalogUtils
import com.example.data.model.RegularPriceDraftEntry
import com.example.data.model.RegularPriceItem
import com.example.data.model.SavedItem
import com.example.ui.theme.CosmicNavySurface
import com.example.ui.theme.GlassNavyElevated
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.PrestigeGold
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted
import kotlinx.coroutines.launch

private const val MAX_BATCH_PRICE_ITEMS = 50

private val QUICK_COLOUR_CHIPS = listOf(
    "White",
    "Black",
    "Kraft",
    "Red",
    "Blue",
    "Green",
    "Yellow",
    "Clear"
)

private val QUICK_SIZE_CHIPS = listOf(
    "Small",
    "Medium",
    "Large",
    "XL",
    "10x10",
    "12x12",
    "500g",
    "1kg"
)

private data class RegularPriceDraftUi(
    val rowId: Int,
    val brandType: String = ItemCatalogUtils.BRANDED,
    val itemName: String = "",
    val itemSize: String = "",
    val itemColor: String = "",
    val unit: String = "pcs",
    val unitPriceText: String = "",
    val costPriceText: String = "",
    val profitPercentText: String = "",
    val notes: String = ""
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RegularPriceEditorSheet(
    existingPrice: RegularPriceItem?,
    defaultBrandType: String,
    savedItems: List<SavedItem>,
    allRegularPrices: List<RegularPriceItem>,
    isSaving: Boolean,
    saveError: String?,
    onDismiss: () -> Unit,
    onSave: (
        brandType: String,
        itemName: String,
        itemSize: String,
        itemColor: String,
        unit: String,
        unitPrice: Double,
        costPrice: Double,
        profitPercent: Double,
        notes: String
    ) -> Unit,
    onSaveBatch: (List<RegularPriceDraftEntry>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val isBatchCreateMode = existingPrice == null

    val initialBrand = remember(existingPrice, defaultBrandType) {
        existingPrice?.brandType?.takeIf { it in ItemCatalogUtils.BRAND_TYPES }
            ?: defaultBrandType.takeIf { it in ItemCatalogUtils.BRAND_TYPES }
            ?: ItemCatalogUtils.BRANDED
    }

    var activeBrandPart by remember(existingPrice, defaultBrandType) {
        mutableStateOf(initialBrand)
    }
    var nextRowId by remember(existingPrice, defaultBrandType) { mutableIntStateOf(2) }
    val draftRows = remember(existingPrice, defaultBrandType) {
        mutableStateListOf(
            if (existingPrice != null) {
                RegularPriceDraftUi(
                    rowId = 1,
                    brandType = initialBrand,
                    itemName = existingPrice.itemName,
                    itemSize = existingPrice.itemSize,
                    itemColor = existingPrice.itemColor,
                    unit = existingPrice.unit.ifBlank { "pcs" },
                    unitPriceText = if (existingPrice.unitPrice > 0.0) {
                        DateKeyUtils.formatQty(existingPrice.unitPrice)
                    } else {
                        "0"
                    },
                    costPriceText = if (existingPrice.costPrice > 0.0) {
                        DateKeyUtils.formatQty(existingPrice.costPrice)
                    } else {
                        ""
                    },
                    profitPercentText = if (existingPrice.profitPercent > 0.0) {
                        DateKeyUtils.formatQty(existingPrice.profitPercent)
                    } else {
                        ""
                    },
                    notes = existingPrice.notes
                )
            } else {
                RegularPriceDraftUi(
                    rowId = 1,
                    brandType = initialBrand
                )
            }
        )
    }
    var activeRowId by remember(existingPrice, defaultBrandType) { mutableIntStateOf(1) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val knownItemNames = remember(savedItems, allRegularPrices) {
        val distinct = linkedMapOf<String, String>()
        savedItems.forEach { saved ->
            val clean = ItemCatalogUtils.normalizeItemName(saved.name)
            if (clean.isNotEmpty()) distinct.putIfAbsent(clean.lowercase(), clean)
        }
        allRegularPrices.forEach { reg ->
            val clean = ItemCatalogUtils.normalizeItemName(reg.itemName)
            if (clean.isNotEmpty()) distinct.putIfAbsent(clean.lowercase(), clean)
        }
        distinct.values.sortedBy { it.lowercase() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(start = 20.dp, end = 20.dp, top = 16.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBatchCreateMode) "Add Regular Prices" else "Edit Regular Price",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextIcePrimary
                    )
                    Text(
                        text = if (isBatchCreateMode) {
                            "Add 1 or multiple Branded & Non Branded items at once"
                        } else {
                            "Update item name, size, colour & unit price"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextNebulaMuted
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_regular_price_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close regular price editor"
                    )
                }
            }

            // Default Branded / Non Branded Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBatchCreateMode && draftRows.size > 1) {
                            "Default Part for New Items"
                        } else {
                            "Category Part *"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = TextNebulaMuted
                    )
                    if (isBatchCreateMode && draftRows.size > 1) {
                        TextButton(
                            onClick = {
                                for (i in draftRows.indices) {
                                    draftRows[i] = draftRows[i].copy(brandType = activeBrandPart)
                                }
                                validationError = null
                            },
                            modifier = Modifier.testTag("apply_brand_part_to_all_button")
                        ) {
                            Text("Set All to $activeBrandPart")
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ItemCatalogUtils.BRAND_TYPES.forEach { option ->
                        val isSelected = activeBrandPart == option
                        val accent = if (option == ItemCatalogUtils.BRANDED) NeonCyan else PrestigeGold
                        Surface(
                            onClick = {
                                activeBrandPart = option
                                if (draftRows.size == 1) {
                                    draftRows[0] = draftRows[0].copy(brandType = option)
                                }
                                validationError = null
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) accent.copy(alpha = 0.16f) else CosmicNavySurface.copy(alpha = 0.6f),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) accent else GlassNavyElevated
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag(
                                    if (option == ItemCatalogUtils.BRANDED) {
                                        "regular_price_brand_branded"
                                    } else {
                                        "regular_price_brand_non_branded"
                                    }
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (option == ItemCatalogUtils.BRANDED) {
                                        Icons.Outlined.Verified
                                    } else {
                                        Icons.Outlined.Category
                                    },
                                    contentDescription = null,
                                    tint = if (isSelected) accent else TextNebulaMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) accent else TextNebulaMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Item Cards (1 card in Edit mode, 1..50 cards in Multi-Item Add mode)
            draftRows.forEachIndexed { index, row ->
                val isRowActive = activeRowId == row.rowId || !isBatchCreateMode
                val rowAccent = if (row.brandType == ItemCatalogUtils.BRANDED) NeonCyan else PrestigeGold
                val suggestions = remember(row.itemName, isRowActive, knownItemNames) {
                    if (!isRowActive) {
                        emptyList()
                    } else {
                        val q = row.itemName.trim().lowercase()
                        if (q.isEmpty()) {
                            emptyList()
                        } else {
                            knownItemNames.filter { candidate ->
                                val lower = candidate.lowercase()
                                if (lower == q) return@filter false
                                val firstWord = lower.split(' ').firstOrNull().orEmpty()
                                firstWord.startsWith(q) || lower.startsWith(q)
                            }.take(5)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CosmicNavySurface.copy(alpha = if (isRowActive) 0.78f else 0.5f),
                    border = BorderStroke(
                        width = if (isRowActive && isBatchCreateMode && draftRows.size > 1) 1.5.dp else 1.dp,
                        color = if (isRowActive) rowAccent.copy(alpha = 0.55f) else GlassNavyElevated
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("regular_price_item_card_$index")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Row Header in Batch Mode (or multi-row view)
                        if (isBatchCreateMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Item #${index + 1}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TextIcePrimary
                                    )
                                    FilterChip(
                                        selected = true,
                                        onClick = {
                                            val nextBrand = if (row.brandType == ItemCatalogUtils.BRANDED) {
                                                ItemCatalogUtils.NON_BRANDED
                                            } else {
                                                ItemCatalogUtils.BRANDED
                                            }
                                            draftRows[index] = row.copy(brandType = nextBrand)
                                            activeRowId = row.rowId
                                            validationError = null
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (row.brandType == ItemCatalogUtils.BRANDED) {
                                                    Icons.Outlined.Verified
                                                } else {
                                                    Icons.Outlined.Category
                                                },
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        },
                                        label = { Text(row.brandType) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = rowAccent.copy(alpha = 0.16f),
                                            selectedLabelColor = rowAccent,
                                            selectedLeadingIconColor = rowAccent
                                        ),
                                        modifier = Modifier.testTag("regular_price_row_brand_toggle_$index")
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = {
                                            if (draftRows.size < MAX_BATCH_PRICE_ITEMS) {
                                                val createdId = nextRowId++
                                                val copyRow = row.copy(rowId = createdId)
                                                draftRows.add(index + 1, copyRow)
                                                activeRowId = createdId
                                                validationError = null
                                            }
                                        },
                                        enabled = draftRows.size < MAX_BATCH_PRICE_ITEMS && !isSaving,
                                        modifier = Modifier.testTag("duplicate_regular_price_row_$index")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Duplicate item ${index + 1}",
                                            tint = NeonCyan
                                        )
                                    }

                                    if (draftRows.size > 1) {
                                        IconButton(
                                            onClick = {
                                                val removedId = row.rowId
                                                draftRows.removeAt(index)
                                                if (activeRowId == removedId) {
                                                    activeRowId = draftRows.getOrNull(
                                                        (index - 1).coerceAtLeast(0)
                                                    )?.rowId ?: -1
                                                }
                                                validationError = null
                                            },
                                            enabled = !isSaving,
                                            modifier = Modifier.testTag("remove_regular_price_row_$index")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Remove item ${index + 1}",
                                                tint = NeonRose
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Item Name
                        OutlinedTextField(
                            value = row.itemName,
                            onValueChange = { updated ->
                                draftRows[index] = row.copy(itemName = updated.take(100))
                                activeRowId = row.rowId
                                validationError = null
                            },
                            label = { Text("Item Name *") },
                            placeholder = { Text("e.g., Artisan Bakery Box") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (it.isFocused) activeRowId = row.rowId }
                                .testTag(
                                    if (index == 0) {
                                        "regular_price_item_name_input"
                                    } else {
                                        "regular_price_item_name_input_$index"
                                    }
                                )
                        )

                        if (suggestions.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CosmicNavySurface.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    Text(
                                        text = "Saved item suggestions",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                    suggestions.forEach { suggestion ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clickable {
                                                    draftRows[index] = row.copy(itemName = suggestion)
                                                    validationError = null
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = suggestion,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextIcePrimary
                                            )
                                        }
                                        HorizontalDivider(color = GlassNavyElevated.copy(alpha = 0.5f))
                                    }
                                }
                            }
                        }

                        // Size & Colour
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = row.itemSize,
                                onValueChange = { updated ->
                                    draftRows[index] = row.copy(itemSize = updated.take(60))
                                    activeRowId = row.rowId
                                    validationError = null
                                },
                                label = { Text("Size") },
                                placeholder = { Text("12x12, XL, 500g") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .onFocusChanged { if (it.isFocused) activeRowId = row.rowId }
                                    .testTag(
                                        if (index == 0) {
                                            "regular_price_size_input"
                                        } else {
                                            "regular_price_size_input_$index"
                                        }
                                    )
                            )
                            OutlinedTextField(
                                value = row.itemColor,
                                onValueChange = { updated ->
                                    draftRows[index] = row.copy(itemColor = updated.take(40))
                                    activeRowId = row.rowId
                                    validationError = null
                                },
                                label = { Text("Colour") },
                                placeholder = { Text("White, Black, Kraft") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .onFocusChanged { if (it.isFocused) activeRowId = row.rowId }
                                    .testTag(
                                        if (index == 0) {
                                            "regular_price_color_input"
                                        } else {
                                            "regular_price_color_input_$index"
                                        }
                                    )
                            )
                        }

                        // Unit & Price
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Unit",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextNebulaMuted
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                COMMON_UNITS.forEach { unitOption ->
                                    val selected = row.unit.equals(unitOption, ignoreCase = true)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            draftRows[index] = row.copy(unit = unitOption)
                                            activeRowId = row.rowId
                                        },
                                        label = { Text(unitOption) },
                                        modifier = Modifier.testTag("regular_price_unit_${index}_$unitOption")
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = row.unitPriceText,
                            onValueChange = { updated ->
                                draftRows[index] = row.copy(unitPriceText = updated)
                                activeRowId = row.rowId
                                validationError = null
                            },
                            label = { Text("Unit Price (৳) *") },
                            placeholder = { Text("0.00") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            suffix = {
                                Text(
                                    text = "/ ${row.unit.ifBlank { "pcs" }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextNebulaMuted
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (it.isFocused) activeRowId = row.rowId }
                                .testTag(
                                    if (index == 0) {
                                        "regular_price_unit_price_input"
                                    } else {
                                        "regular_price_unit_price_input_$index"
                                    }
                                )
                        )

                        val parsedSellRow = DateKeyUtils.parseNumber(row.unitPriceText)
                        val parsedCostRow = DateKeyUtils.parseNumber(row.costPriceText)
                        val parsedPctRow = DateKeyUtils.parseNumber(row.profitPercentText)
                        OutlinedTextField(
                            value = row.costPriceText,
                            onValueChange = { updated ->
                                draftRows[index] = row.copy(costPriceText = updated)
                                activeRowId = row.rowId
                                validationError = null
                            },
                            label = { Text("Cost Price (৳) (Optional)") },
                            placeholder = { Text("Making / buying cost per ${row.unit.ifBlank { "pcs" }}") },
                            supportingText = if (parsedSellRow != null && parsedCostRow != null && parsedCostRow > 0.0) {
                                {
                                    val margin = parsedSellRow - parsedCostRow
                                    val pct = if (parsedSellRow > 0.0) ((margin / parsedSellRow) * 100.0).toInt() else 0
                                    Text(
                                        text = "Unit Margin: ${DateKeyUtils.formatCurrency(margin)} ($pct%)",
                                        fontFamily = JetBrainsMonoFamily,
                                        color = if (margin >= 0.0) NeonEmerald else NeonRose
                                    )
                                }
                            } else null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            suffix = {
                                Text(
                                    text = "/ ${row.unit.ifBlank { "pcs" }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextNebulaMuted
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (it.isFocused) activeRowId = row.rowId }
                                .testTag(
                                    if (index == 0) {
                                        "regular_price_cost_price_input"
                                    } else {
                                        "regular_price_cost_price_input_$index"
                                    }
                                )
                        )

                        OutlinedTextField(
                            value = row.profitPercentText,
                            onValueChange = { updated ->
                                draftRows[index] = row.copy(profitPercentText = updated.take(8))
                                activeRowId = row.rowId
                                validationError = null
                            },
                            label = { Text("Profit % on Sell (Optional)") },
                            placeholder = { Text("0 to 100% profit on selling price") },
                            supportingText = if (parsedSellRow != null && parsedSellRow > 0.0 && parsedPctRow != null && parsedPctRow in 0.001..100.0) {
                                {
                                    val unitProfit = parsedSellRow * (parsedPctRow / 100.0)
                                    Text(
                                        text = "Sell Profit: ${DateKeyUtils.formatCurrency(unitProfit)} / ${row.unit.ifBlank { "pcs" }}",
                                        fontFamily = JetBrainsMonoFamily,
                                        color = NeonEmerald
                                    )
                                }
                            } else null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            suffix = {
                                Text(
                                    text = "%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextNebulaMuted
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { if (it.isFocused) activeRowId = row.rowId }
                                .testTag(
                                    if (index == 0) {
                                        "regular_price_profit_percent_input"
                                    } else {
                                        "regular_price_profit_percent_input_$index"
                                    }
                                )
                        )

                        // Quick Size, Quick Colour & Notes shown on active row (or if note exists)
                        if (isRowActive) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Quick Colour Select",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextNebulaMuted
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    QUICK_COLOUR_CHIPS.forEach { colour ->
                                        val selected = row.itemColor.trim().equals(colour, ignoreCase = true)
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                draftRows[index] = row.copy(
                                                    itemColor = if (selected) "" else colour
                                                )
                                            },
                                            label = { Text(colour) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                                                selectedLabelColor = NeonCyan
                                            ),
                                            modifier = Modifier.testTag(
                                                "regular_price_color_chip_${index}_${colour.lowercase()}"
                                            )
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Quick Size Select",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextNebulaMuted
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    QUICK_SIZE_CHIPS.forEach { presetSize ->
                                        val selected = row.itemSize.trim().equals(presetSize, ignoreCase = true)
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                draftRows[index] = row.copy(
                                                    itemSize = if (selected) "" else presetSize
                                                )
                                            },
                                            label = { Text(presetSize) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = PrestigeGold.copy(alpha = 0.2f),
                                                selectedLabelColor = PrestigeGold
                                            ),
                                            modifier = Modifier.testTag(
                                                "regular_price_size_chip_${index}_${presetSize.lowercase()}"
                                            )
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = row.notes,
                                onValueChange = { updated ->
                                    draftRows[index] = row.copy(notes = updated.take(200))
                                    validationError = null
                                },
                                label = { Text("Other Details / Note (Optional)") },
                                placeholder = { Text("e.g., Laminated finish, MOQ 50 pcs") },
                                maxLines = 2,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag(
                                        if (index == 0) {
                                            "regular_price_notes_input"
                                        } else {
                                            "regular_price_notes_input_$index"
                                        }
                                    )
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { activeRowId = row.rowId },
                                    modifier = Modifier.testTag("expand_regular_price_row_$index")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Tune,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (row.notes.isNotBlank()) "Quick Chips & Note (Added)" else "Quick Chips & Note"
                                    )
                                }
                                val parsed = DateKeyUtils.parseNumber(row.unitPriceText)
                                if (parsed != null && parsed >= 0.0) {
                                    Text(
                                        text = "${DateKeyUtils.formatCurrency(parsed)} / ${row.unit.ifBlank { "pcs" }}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = NeonEmerald
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Multi-Item Action Controls (Only in Create Mode)
            if (isBatchCreateMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (draftRows.size < MAX_BATCH_PRICE_ITEMS) {
                                val createdId = nextRowId++
                                draftRows.add(
                                    RegularPriceDraftUi(
                                        rowId = createdId,
                                        brandType = activeBrandPart
                                    )
                                )
                                activeRowId = createdId
                                validationError = null
                                coroutineScope.launch {
                                    scrollState.animateScrollTo(scrollState.maxValue)
                                }
                            }
                        },
                        enabled = !isSaving && draftRows.size < MAX_BATCH_PRICE_ITEMS,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_more_regular_price_row_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Item (${draftRows.size}/$MAX_BATCH_PRICE_ITEMS)")
                    }

                    val lastRow = draftRows.lastOrNull()
                    if (lastRow != null && lastRow.itemName.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                if (draftRows.size < MAX_BATCH_PRICE_ITEMS) {
                                    val createdId = nextRowId++
                                    draftRows.add(
                                        lastRow.copy(
                                            rowId = createdId,
                                            brandType = lastRow.brandType
                                        )
                                    )
                                    activeRowId = createdId
                                    validationError = null
                                    coroutineScope.launch {
                                        scrollState.animateScrollTo(scrollState.maxValue)
                                    }
                                }
                            },
                            enabled = !isSaving && draftRows.size < MAX_BATCH_PRICE_ITEMS,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("copy_last_regular_price_row_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Same Item Variant")
                        }
                    }
                }
            }

            // Live Batch / Single Rate Summary
            if (isBatchCreateMode) {
                val brandedCount = draftRows.count { it.brandType == ItemCatalogUtils.BRANDED }
                val nonBrandedCount = draftRows.count { it.brandType == ItemCatalogUtils.NON_BRANDED }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NeonEmerald.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Queued: ${draftRows.size} item${if (draftRows.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = NeonEmerald
                        )
                        Text(
                            text = "$brandedCount Branded • $nonBrandedCount Non Branded",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextIcePrimary
                        )
                    }
                }
            } else {
                val firstRow = draftRows.firstOrNull()
                val parsedPreview = firstRow?.let { DateKeyUtils.parseNumber(it.unitPriceText) }
                if (firstRow != null && parsedPreview != null && parsedPreview >= 0.0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NeonEmerald.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${firstRow.brandType} Regular Rate",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextNebulaMuted
                            )
                            Text(
                                text = "${DateKeyUtils.formatCurrency(parsedPreview)} / ${firstRow.unit.ifBlank { "pcs" }}",
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = NeonEmerald
                            )
                        }
                    }
                }
            }

            val errorToShow = validationError ?: saveError
            if (!errorToShow.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorToShow,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cancel_regular_price_button")
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        if (!isBatchCreateMode) {
                            val row = draftRows.first()
                            val cleanName = ItemCatalogUtils.normalizeItemName(row.itemName)
                            val parsedPrice = DateKeyUtils.parseNumber(row.unitPriceText)
                            val parsedCost = if (row.costPriceText.isBlank()) 0.0 else DateKeyUtils.parseNumber(row.costPriceText)
                            val parsedPct = if (row.profitPercentText.isBlank()) 0.0 else DateKeyUtils.parseNumber(row.profitPercentText)
                            when {
                                cleanName.isEmpty() -> {
                                    validationError = "Please enter an item name."
                                }
                                parsedPrice == null || parsedPrice < 0.0 || parsedPrice > 10_000_000.0 -> {
                                    validationError = "Please enter a valid unit price (0 or higher)."
                                }
                                parsedCost == null || parsedCost < 0.0 || parsedCost > 10_000_000.0 -> {
                                    validationError = "Please enter a valid cost price (0 or higher)."
                                }
                                parsedPct == null || parsedPct < 0.0 || parsedPct > 100.0 -> {
                                    validationError = "Profit % must be between 0 and 100."
                                }
                                else -> {
                                    onSave(
                                        row.brandType,
                                        cleanName,
                                        ItemCatalogUtils.normalizeItemSize(row.itemSize),
                                        ItemCatalogUtils.normalizeItemColor(row.itemColor),
                                        row.unit.trim().ifBlank { "pcs" }.take(20),
                                        parsedPrice,
                                        parsedCost,
                                        parsedPct,
                                        row.notes.trim().take(200)
                                    )
                                }
                            }
                        } else {
                            val entries = mutableListOf<RegularPriceDraftEntry>()
                            var firstError: String? = null
                            var errorRowId: Int? = null
                            for ((idx, row) in draftRows.withIndex()) {
                                val cleanName = ItemCatalogUtils.normalizeItemName(row.itemName)
                                val parsedPrice = DateKeyUtils.parseNumber(row.unitPriceText)
                                val parsedCost = if (row.costPriceText.isBlank()) 0.0 else DateKeyUtils.parseNumber(row.costPriceText)
                                val parsedPct = if (row.profitPercentText.isBlank()) 0.0 else DateKeyUtils.parseNumber(row.profitPercentText)
                                val prefix = if (draftRows.size > 1) "Item #${idx + 1}: " else ""
                                when {
                                    cleanName.isEmpty() -> {
                                        firstError = "${prefix}Please enter an item name."
                                        errorRowId = row.rowId
                                        break
                                    }
                                    parsedPrice == null || parsedPrice < 0.0 || parsedPrice > 10_000_000.0 -> {
                                        firstError = "${prefix}Please enter a valid unit price (0 or higher)."
                                        errorRowId = row.rowId
                                        break
                                    }
                                    parsedCost == null || parsedCost < 0.0 || parsedCost > 10_000_000.0 -> {
                                        firstError = "${prefix}Please enter a valid cost price (0 or higher)."
                                        errorRowId = row.rowId
                                        break
                                    }
                                    parsedPct == null || parsedPct < 0.0 || parsedPct > 100.0 -> {
                                        firstError = "${prefix}Profit % must be between 0 and 100."
                                        errorRowId = row.rowId
                                        break
                                    }
                                    else -> {
                                        entries.add(
                                            RegularPriceDraftEntry(
                                                brandType = row.brandType,
                                                itemName = cleanName,
                                                itemSize = ItemCatalogUtils.normalizeItemSize(row.itemSize),
                                                itemColor = ItemCatalogUtils.normalizeItemColor(row.itemColor),
                                                unit = row.unit.trim().ifBlank { "pcs" }.take(20),
                                                unitPrice = parsedPrice,
                                                costPrice = parsedCost,
                                                profitPercent = parsedPct,
                                                notes = row.notes.trim().take(200)
                                            )
                                        )
                                    }
                                }
                            }

                            if (firstError != null) {
                                if (errorRowId != null) activeRowId = errorRowId
                                validationError = firstError
                            } else if (entries.isNotEmpty()) {
                                onSaveBatch(entries)
                            }
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("save_regular_price_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val label = when {
                            !isBatchCreateMode -> "Update Price"
                            draftRows.size == 1 -> "Save Price"
                            else -> "Save ${draftRows.size} Items"
                        }
                        Text(label)
                    }
                }
            }
        }
    }
}
