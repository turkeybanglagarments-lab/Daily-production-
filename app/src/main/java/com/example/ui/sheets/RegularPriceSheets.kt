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
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.DateKeyUtils
import com.example.data.model.ItemCatalogUtils
import com.example.data.model.RegularPriceItem
import com.example.data.model.SavedItem
import com.example.ui.theme.CosmicNavySurface
import com.example.ui.theme.GlassNavyElevated
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.PrestigeGold
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted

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
        notes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var brandType by remember(existingPrice, defaultBrandType) {
        mutableStateOf(
            existingPrice?.brandType?.takeIf { it in ItemCatalogUtils.BRAND_TYPES }
                ?: defaultBrandType.takeIf { it in ItemCatalogUtils.BRAND_TYPES }
                ?: ItemCatalogUtils.BRANDED
        )
    }
    var itemName by remember(existingPrice) {
        mutableStateOf(existingPrice?.itemName ?: "")
    }
    var itemSize by remember(existingPrice) {
        mutableStateOf(existingPrice?.itemSize ?: "")
    }
    var itemColor by remember(existingPrice) {
        mutableStateOf(existingPrice?.itemColor ?: "")
    }
    var unit by remember(existingPrice) {
        mutableStateOf(existingPrice?.unit?.ifBlank { "pcs" } ?: "pcs")
    }
    var unitPriceText by remember(existingPrice) {
        mutableStateOf(
            existingPrice?.let {
                if (it.unitPrice > 0.0) DateKeyUtils.formatQty(it.unitPrice) else "0"
            } ?: ""
        )
    }
    var notes by remember(existingPrice) {
        mutableStateOf(existingPrice?.notes ?: "")
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val itemNameSuggestions = remember(itemName, savedItems, allRegularPrices) {
        val q = itemName.trim().lowercase()
        if (q.isEmpty()) {
            emptyList()
        } else {
            val combined = buildList {
                savedItems.forEach { add(it.name) }
                allRegularPrices.forEach { add(it.itemName) }
            }
            val distinct = linkedMapOf<String, String>()
            combined.forEach { name ->
                val clean = ItemCatalogUtils.normalizeItemName(name)
                if (clean.isNotEmpty()) {
                    distinct.putIfAbsent(clean.lowercase(), clean)
                }
            }
            distinct.values.filter { candidate ->
                val lower = candidate.lowercase()
                if (lower == q) return@filter false
                val firstWord = lower.split(' ').firstOrNull().orEmpty()
                firstWord.startsWith(q) || lower.startsWith(q)
            }.sortedBy { it.lowercase() }.take(6)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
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
                        text = if (existingPrice == null) "Add Regular Price" else "Edit Regular Price",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextIcePrimary
                    )
                    Text(
                        text = "Save item name, size, colour & unit price per brand part",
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

            // 1. Branded vs Non Branded Partition Selector
            Text(
                text = "Category Part *",
                style = MaterialTheme.typography.labelMedium,
                color = TextNebulaMuted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ItemCatalogUtils.BRAND_TYPES.forEach { option ->
                    val isSelected = brandType == option
                    val accent = if (option == ItemCatalogUtils.BRANDED) NeonCyan else PrestigeGold
                    Surface(
                        onClick = {
                            brandType = option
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

            // 2. Item Name + First-Letter Suggestions
            OutlinedTextField(
                value = itemName,
                onValueChange = {
                    itemName = it.take(100)
                    validationError = null
                },
                label = { Text("Item Name *") },
                placeholder = { Text("e.g., Artisan Bakery Box") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("regular_price_item_name_input")
            )

            if (itemNameSuggestions.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CosmicNavySurface.copy(alpha = 0.85f),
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
                        itemNameSuggestions.forEach { suggestion ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        itemName = suggestion
                                        validationError = null
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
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

            // 3. Size & Colour
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = itemSize,
                    onValueChange = {
                        itemSize = it.take(60)
                        validationError = null
                    },
                    label = { Text("Size") },
                    placeholder = { Text("12x12, XL, 500g") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("regular_price_size_input")
                )
                OutlinedTextField(
                    value = itemColor,
                    onValueChange = {
                        itemColor = it.take(40)
                        validationError = null
                    },
                    label = { Text("Colour") },
                    placeholder = { Text("White, Black, Kraft") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("regular_price_color_input")
                )
            }

            // Quick Colour Chips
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
                        val selected = itemColor.trim().equals(colour, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { itemColor = if (selected) "" else colour },
                            label = { Text(colour) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                                selectedLabelColor = NeonCyan
                            ),
                            modifier = Modifier.testTag("regular_price_color_chip_${colour.lowercase()}")
                        )
                    }
                }
            }

            // Quick Size Chips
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
                        val selected = itemSize.trim().equals(presetSize, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { itemSize = if (selected) "" else presetSize },
                            label = { Text(presetSize) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrestigeGold.copy(alpha = 0.2f),
                                selectedLabelColor = PrestigeGold
                            ),
                            modifier = Modifier.testTag("regular_price_size_chip_${presetSize.lowercase()}")
                        )
                    }
                }
            }

            // 4. Unit Chips & Unit Price
            Text(
                text = "Unit",
                style = MaterialTheme.typography.labelMedium,
                color = TextNebulaMuted
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                COMMON_UNITS.forEach { unitOption ->
                    val selected = unit.equals(unitOption, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { unit = unitOption },
                        label = { Text(unitOption) },
                        modifier = Modifier.testTag("regular_price_unit_$unitOption")
                    )
                }
            }

            OutlinedTextField(
                value = unitPriceText,
                onValueChange = {
                    unitPriceText = it
                    validationError = null
                },
                label = { Text("Unit Price (৳) *") },
                placeholder = { Text("0.00") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                suffix = {
                    Text(
                        text = "/ ${unit.ifBlank { "pcs" }}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextNebulaMuted
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("regular_price_unit_price_input")
            )

            val parsedPricePreview = DateKeyUtils.parseNumber(unitPriceText)
            if (parsedPricePreview != null && parsedPricePreview >= 0.0) {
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
                            text = "$brandType Regular Rate",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextNebulaMuted
                        )
                        Text(
                            text = "${DateKeyUtils.formatCurrency(parsedPricePreview)} / ${unit.ifBlank { "pcs" }}",
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = NeonEmerald
                        )
                    }
                }
            }

            // 5. Other Details / Note (optional "etc")
            OutlinedTextField(
                value = notes,
                onValueChange = {
                    notes = it.take(200)
                    validationError = null
                },
                label = { Text("Other Details / Note (Optional)") },
                placeholder = { Text("e.g., Laminated finish, MOQ 50 pcs") },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("regular_price_notes_input")
            )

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
                        val cleanName = ItemCatalogUtils.normalizeItemName(itemName)
                        val parsedPrice = DateKeyUtils.parseNumber(unitPriceText)
                        when {
                            cleanName.isEmpty() -> {
                                validationError = "Please enter an item name."
                            }
                            parsedPrice == null || parsedPrice < 0.0 || parsedPrice > 10_000_000.0 -> {
                                validationError = "Please enter a valid unit price (0 or higher)."
                            }
                            else -> {
                                onSave(
                                    brandType,
                                    cleanName,
                                    ItemCatalogUtils.normalizeItemSize(itemSize),
                                    ItemCatalogUtils.normalizeItemColor(itemColor),
                                    unit.trim().ifBlank { "pcs" }.take(20),
                                    parsedPrice,
                                    notes.trim().take(200)
                                )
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
                        Text(if (existingPrice == null) "Save Price" else "Update Price")
                    }
                }
            }
        }
    }
}
