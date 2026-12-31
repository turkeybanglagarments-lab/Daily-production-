package com.example.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomerItemPreset
import com.example.data.model.CustomerProfile
import com.example.data.model.DailyProductionPoolCalculator
import com.example.data.model.DailyProductionPoolSummary
import com.example.data.model.DateKeyUtils
import com.example.data.model.ItemCatalogSuggestionBuilder
import com.example.data.model.ItemCatalogUtils
import com.example.data.model.MultiCustomerProductionGroupInput
import com.example.data.model.MultiCustomerProductionItemInput
import com.example.data.model.ProductionQcSyncHelper
import com.example.data.model.QcRecord
import com.example.data.model.RawMaterialBalanceSummary
import com.example.data.model.RawMaterialNature
import com.example.data.model.RawMaterialUnitConverter
import com.example.data.model.RegularPriceItem
import com.example.data.model.SavedItem
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.GlassNavySurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.PrestigeGold
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted

@Composable
internal fun CustomerFirstLetterFieldWithSuggestions(
    customerName: String,
    onCustomerNameChange: (String) -> Unit,
    onCustomerSelected: (CustomerProfile) -> Unit,
    allCustomerProfiles: List<CustomerProfile>,
    dailyProductionPools: List<DailyProductionPoolSummary> = emptyList(),
    labelText: String = "Customer Name",
    enabled: Boolean = true,
    fieldTestTag: String = "prod_customer_prefix_input",
    cardTestTag: String = "prod_customer_prefix_suggestions_card"
) {
    var showSuggestions by remember { mutableStateOf(false) }
    var suppressedForText by remember { mutableStateOf<String?>(null) }

    val matchingCustomers = remember(allCustomerProfiles, customerName) {
        ProductionQcSyncHelper.filterCustomersByFirstLetterOrPrefix(
            customers = allCustomerProfiles,
            query = customerName
        )
    }

    val shouldShowCard = enabled &&
        matchingCustomers.isNotEmpty() &&
        (showSuggestions || (customerName.trim().isNotEmpty() && customerName != suppressedForText))

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OutlinedTextField(
            value = customerName,
            onValueChange = { raw ->
                val clean = raw.take(80)
                onCustomerNameChange(clean)
                if (suppressedForText != clean) {
                    suppressedForText = null
                }
                showSuggestions = clean.trim().isNotEmpty()
            },
            label = { Text(labelText) },
            supportingText = if (enabled && allCustomerProfiles.isNotEmpty() && customerName.isBlank()) {
                { Text("Type first letter (e.g. A, R) to see all matching customers") }
            } else null,
            trailingIcon = if (enabled && allCustomerProfiles.isNotEmpty()) {
                {
                    IconButton(
                        onClick = {
                            val nextOpen = !showSuggestions
                            showSuggestions = nextOpen
                            suppressedForText = if (nextOpen) null else customerName
                        },
                        modifier = Modifier.testTag("${fieldTestTag}_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ArrowDropDown,
                            contentDescription = "Browse matching customers"
                        )
                    }
                }
            } else null,
            enabled = enabled,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(fieldTestTag)
        )

        if (shouldShowCard) {
            val trimmed = customerName.trim()
            val headerTitle = when {
                trimmed.length == 1 ->
                    "Customers starting with '${trimmed.uppercase()}' (${matchingCustomers.size})"
                trimmed.isNotEmpty() ->
                    "Matching Customers '$trimmed' (${matchingCustomers.size})"
                else ->
                    "All Customers (${matchingCustomers.size})"
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(cardTestTag)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = headerTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                showSuggestions = false
                                suppressedForText = customerName
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close customer suggestions",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    matchingCustomers.forEachIndexed { idx, cust ->
                        val custKey = DailyProductionPoolCalculator.normalizeCustomerKey(cust.name)
                        val poolAvail = remember(custKey, dailyProductionPools) {
                            dailyProductionPools
                                .filter { !it.isNonBranded && it.customerNameLower == custKey && it.totalAvailableQty > 0.001 }
                                .sumOf { it.totalAvailableQty }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable {
                                    suppressedForText = cust.name
                                    showSuggestions = false
                                    onCustomerSelected(cust)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cust.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextIcePrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val sub = listOfNotNull(
                                    cust.phone.takeIf { it.isNotBlank() },
                                    cust.address.takeIf { it.isNotBlank() },
                                    poolAvail.takeIf { it > 0.001 }?.let { "Daily Pool: ${DateKeyUtils.formatQty(it)}" }
                                ).joinToString(" • ")
                                if (sub.isNotBlank()) {
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextNebulaMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = "Select",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCyan
                            )
                        }
                        if (idx < matchingCustomers.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        }
                    }
                }
            }
        }
    }
}

private data class DraftMultiCustItem(
    val key: Long,
    val itemName: String = "",
    val itemSize: String = "",
    val unit: String = "pcs",
    val unitPriceText: String = "",
    val producedQtyText: String = "",
    val qcQtyText: String = "",
    val qcRawLinks: List<DraftMaterialLinkRow> = emptyList(),
    val qcLinksManuallyEdited: Boolean = false,
    val expandQcLinks: Boolean = false,
    val showItemSuggestions: Boolean = false,
    val suppressSuggestionsForName: String? = null
)

private data class DraftMultiCustGroup(
    val key: Long,
    val customerName: String = "",
    val brandType: String = ItemCatalogUtils.BRANDED,
    val shiftOrLine: String = "",
    val supervisor: String = "",
    val items: List<DraftMultiCustItem> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MultiCustomerProductionSection(
    defaultDateKey: String,
    allCustomerProfiles: List<CustomerProfile>,
    savedItems: List<SavedItem>,
    customerItemPresets: List<CustomerItemPreset>,
    allRegularPrices: List<RegularPriceItem>,
    dailyProductionPools: List<DailyProductionPoolSummary>,
    rawMaterialBalances: List<RawMaterialBalanceSummary>,
    historicalQcRecords: List<QcRecord>,
    isSaving: Boolean,
    externalError: String?,
    onCancel: () -> Unit,
    onSaveAll: (dateKey: String, groups: List<MultiCustomerProductionGroupInput>) -> Unit
) {
    var dateKey by remember(defaultDateKey) { mutableStateOf(defaultDateKey) }
    var showDatePicker by remember { mutableStateOf(false) }
    var nextId by remember { mutableLongStateOf(100L) }
    var nextLinkId by remember { mutableLongStateOf(500L) }
    var localError by remember { mutableStateOf<String?>(null) }

    val groups = remember {
        mutableStateListOf(
            DraftMultiCustGroup(
                key = 1L,
                items = listOf(DraftMultiCustItem(key = 10L))
            )
        )
    }

    val countableBalances = remember(rawMaterialBalances) {
        rawMaterialBalances.filter { it.materialNature == RawMaterialNature.COUNTABLE }
    }

    val displayError = localError?.takeIf { it.isNotBlank() } ?: externalError?.takeIf { it.isNotBlank() }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CyberPurple.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, CyberPurple.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Same-Date Multi-Customer & Multi-Item + QC Entry",
                    style = MaterialTheme.typography.labelLarge,
                    color = CyberPurple
                )
                Text(
                    text = "Add multiple customers on one date and multiple items per customer. Produced Qty & QC Qty sit side-by-side (QC can be same, less, or more) and Countable QC materials auto-balance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextNebulaMuted
                )
            }
        }

        OutlinedButton(
            onClick = { showDatePicker = true },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("multi_cust_prod_date_btn")
        ) {
            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Production Date: ${DateKeyUtils.formatDisplay(dateKey)} ($dateKey)")
        }

        groups.forEachIndexed { gIdx, group ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = GlassNavySurface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("multi_cust_group_card_$gIdx")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PersonOutline,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Customer #${gIdx + 1}" +
                                    (group.customerName.trim().takeIf { it.isNotEmpty() }?.let { " • $it" } ?: ""),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (groups.size > 1) {
                            IconButton(
                                onClick = { groups.removeAt(gIdx) },
                                modifier = Modifier.testTag("multi_cust_remove_group_$gIdx")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Remove customer #${gIdx + 1}",
                                    tint = NeonRose
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(ItemCatalogUtils.BRANDED, ItemCatalogUtils.NON_BRANDED).forEach { brand ->
                            val isSel = group.brandType == brand
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    groups[gIdx] = group.copy(
                                        brandType = brand,
                                        customerName = if (brand == ItemCatalogUtils.NON_BRANDED) "" else group.customerName
                                    )
                                },
                                label = { Text(brand) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    if (group.brandType == ItemCatalogUtils.BRANDED) {
                        CustomerFirstLetterFieldWithSuggestions(
                            customerName = group.customerName,
                            onCustomerNameChange = { nextName ->
                                groups[gIdx] = groups[gIdx].copy(customerName = nextName)
                                localError = null
                            },
                            onCustomerSelected = { cust ->
                                groups[gIdx] = groups[gIdx].copy(customerName = cust.name)
                                localError = null
                            },
                            allCustomerProfiles = allCustomerProfiles,
                            dailyProductionPools = dailyProductionPools,
                            labelText = "Customer Name * (Type 1st letter)",
                            fieldTestTag = "multi_cust_name_input_$gIdx",
                            cardTestTag = "multi_cust_suggestions_$gIdx"
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = group.shiftOrLine,
                            onValueChange = { groups[gIdx] = groups[gIdx].copy(shiftOrLine = it.take(60)) },
                            label = { Text("Shift / Line") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = group.supervisor,
                            onValueChange = { groups[gIdx] = groups[gIdx].copy(supervisor = it.take(60)) },
                            label = { Text("Supervisor") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    group.items.forEachIndexed { iIdx, item ->
                        val custSugg = remember(customerItemPresets, group.customerName, item.itemName) {
                            ItemCatalogSuggestionBuilder.buildCustomerSuggestions(
                                customerItemPresets = customerItemPresets,
                                customerName = group.customerName,
                                customerPhone = "",
                                query = item.itemName
                            )
                        }
                        val catalogSugg = remember(allRegularPrices, savedItems, group.brandType, item.itemName) {
                            ItemCatalogSuggestionBuilder.buildBrandedCatalogSuggestions(
                                regularPrices = allRegularPrices,
                                savedItems = savedItems,
                                selectedBrandFilter = group.brandType,
                                query = item.itemName
                            )
                        }
                        val showItemBox = item.showItemSuggestions ||
                            (item.itemName.trim().isNotEmpty() &&
                                item.itemName != item.suppressSuggestionsForName &&
                                (custSugg.isNotEmpty() || catalogSugg.isNotEmpty()))

                        val parsedProd = (DateKeyUtils.parseNumber(item.producedQtyText) ?: 0.0).coerceAtLeast(0.0)
                        val parsedQc = (DateKeyUtils.parseNumber(item.qcQtyText) ?: 0.0).coerceAtLeast(0.0)

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("multi_cust_item_card_${gIdx}_$iIdx")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Item #${iIdx + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = PrestigeGold
                                    )
                                    if (group.items.size > 1) {
                                        IconButton(
                                            onClick = {
                                                val updatedList = group.items.toMutableList().apply { removeAt(iIdx) }
                                                groups[gIdx] = group.copy(items = updatedList)
                                            },
                                            modifier = Modifier.testTag("multi_cust_remove_item_${gIdx}_$iIdx")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Remove item #${iIdx + 1}",
                                                tint = NeonRose
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = item.itemName,
                                    onValueChange = { raw ->
                                        val nextName = raw.take(100)
                                        val autoLinks = if (!item.qcLinksManuallyEdited && nextName.isNotBlank()) {
                                            val specs = ProductionQcSyncHelper.resolveCountableQcLinksForItem(
                                                itemName = nextName,
                                                historicalQcRecords = historicalQcRecords,
                                                savedItems = savedItems
                                            )
                                            if (specs.isNotEmpty()) {
                                                val (rows, nextL) = specsToDraftLinks(specs, nextLinkId)
                                                nextLinkId = nextL
                                                rows
                                            } else item.qcRawLinks
                                        } else item.qcRawLinks
                                        val updatedList = group.items.toMutableList()
                                        updatedList[iIdx] = item.copy(
                                            itemName = nextName,
                                            qcRawLinks = autoLinks,
                                            showItemSuggestions = nextName.isNotBlank(),
                                            suppressSuggestionsForName = if (item.suppressSuggestionsForName == nextName) nextName else null
                                        )
                                        groups[gIdx] = group.copy(items = updatedList)
                                        localError = null
                                    },
                                    label = { Text("Item Name *") },
                                    trailingIcon = if (allRegularPrices.isNotEmpty() || savedItems.isNotEmpty() || custSugg.isNotEmpty()) {
                                        {
                                            IconButton(
                                                onClick = {
                                                    val updatedList = group.items.toMutableList()
                                                    updatedList[iIdx] = item.copy(
                                                        showItemSuggestions = !item.showItemSuggestions,
                                                        suppressSuggestionsForName = if (!item.showItemSuggestions) null else item.itemName
                                                    )
                                                    groups[gIdx] = group.copy(items = updatedList)
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.ArrowDropDown,
                                                    contentDescription = "Pick saved item"
                                                )
                                            }
                                        }
                                    } else null,
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("multi_cust_item_name_${gIdx}_$iIdx")
                                )

                                if (showItemBox && (custSugg.isNotEmpty() || catalogSugg.isNotEmpty())) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                                        border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.6f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 180.dp)
                                                .verticalScroll(rememberScrollState())
                                        ) {
                                            (custSugg + catalogSugg).take(12).forEach { sugg ->
                                                CatalogSuggestionRow(
                                                    suggestion = sugg,
                                                    accentColor = NeonCyan,
                                                    subtitlePrefix = if (sugg.isFromRegularPrice) "Regular • " else "",
                                                    onClick = {
                                                        val specs = ProductionQcSyncHelper.resolveCountableQcLinksForItem(
                                                            itemName = sugg.itemName,
                                                            historicalQcRecords = historicalQcRecords,
                                                            savedItems = savedItems
                                                        )
                                                        val autoRows = if (!item.qcLinksManuallyEdited && specs.isNotEmpty()) {
                                                            val (rows, nextL) = specsToDraftLinks(specs, nextLinkId)
                                                            nextLinkId = nextL
                                                            rows
                                                        } else item.qcRawLinks
                                                        val updatedList = group.items.toMutableList()
                                                        updatedList[iIdx] = item.copy(
                                                            itemName = sugg.itemName,
                                                            itemSize = sugg.itemSize,
                                                            unit = sugg.unit.ifBlank { "pcs" },
                                                            unitPriceText = if (sugg.unitPrice > 0.0) DateKeyUtils.formatQty(sugg.unitPrice) else item.unitPriceText,
                                                            qcRawLinks = autoRows,
                                                            showItemSuggestions = false,
                                                            suppressSuggestionsForName = sugg.itemName
                                                        )
                                                        groups[gIdx] = group.copy(items = updatedList)
                                                    }
                                                )
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = item.itemSize,
                                        onValueChange = { nextSize ->
                                            val updatedList = group.items.toMutableList()
                                            updatedList[iIdx] = item.copy(itemSize = nextSize.take(60))
                                            groups[gIdx] = group.copy(items = updatedList)
                                        },
                                        label = { Text("Size") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = item.unit,
                                        onValueChange = { nextUnit ->
                                            val updatedList = group.items.toMutableList()
                                            updatedList[iIdx] = item.copy(unit = nextUnit.take(20))
                                            groups[gIdx] = group.copy(items = updatedList)
                                        },
                                        label = { Text("Unit") },
                                        singleLine = true,
                                        modifier = Modifier.weight(0.75f)
                                    )
                                    OutlinedTextField(
                                        value = item.unitPriceText,
                                        onValueChange = { nextPrice ->
                                            val updatedList = group.items.toMutableList()
                                            updatedList[iIdx] = item.copy(unitPriceText = nextPrice.take(12))
                                            groups[gIdx] = group.copy(items = updatedList)
                                        },
                                        label = { Text("Price (৳)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.95f)
                                    )
                                }

                                // Produced Qty beside QC Qty
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = item.producedQtyText,
                                        onValueChange = { nextProd ->
                                            val updatedList = group.items.toMutableList()
                                            updatedList[iIdx] = item.copy(producedQtyText = nextProd.take(12))
                                            groups[gIdx] = group.copy(items = updatedList)
                                            localError = null
                                        },
                                        label = { Text("Produced Qty *") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("multi_cust_prod_qty_${gIdx}_$iIdx")
                                    )
                                    OutlinedTextField(
                                        value = item.qcQtyText,
                                        onValueChange = { nextQc ->
                                            val updatedList = group.items.toMutableList()
                                            updatedList[iIdx] = item.copy(qcQtyText = nextQc.take(12))
                                            groups[gIdx] = group.copy(items = updatedList)
                                            localError = null
                                        },
                                        label = { Text("QC Qty") },
                                        trailingIcon = if (parsedProd > 0.0) {
                                            {
                                                TextButton(
                                                    onClick = {
                                                        val updatedList = group.items.toMutableList()
                                                        updatedList[iIdx] = item.copy(qcQtyText = DateKeyUtils.formatQty(parsedProd))
                                                        groups[gIdx] = group.copy(items = updatedList)
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Text("=Prod", style = MaterialTheme.typography.labelSmall, color = CyberPurple)
                                                }
                                            }
                                        } else null,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1.05f)
                                            .testTag("multi_cust_qc_qty_${gIdx}_$iIdx")
                                    )
                                }

                                // QC Countable Raw Materials (auto-balances on QC Qty)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            val updatedList = group.items.toMutableList()
                                            updatedList[iIdx] = item.copy(expandQcLinks = !item.expandQcLinks)
                                            groups[gIdx] = group.copy(items = updatedList)
                                        },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Verified,
                                            contentDescription = null,
                                            tint = CyberPurple,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (item.qcRawLinks.isEmpty()) {
                                                "QC Countable Raw Materials (Tap to link)"
                                            } else {
                                                "QC Countable RM (${item.qcRawLinks.size}): auto OUT for QC ${DateKeyUtils.formatQty(parsedQc)}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyberPurple,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = if (item.expandQcLinks) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                        contentDescription = "Toggle QC raw material links",
                                        tint = CyberPurple
                                    )
                                }

                                AnimatedVisibility(visible = item.expandQcLinks) {
                                    RawMaterialLinksEditorSection(
                                        expectedNature = RawMaterialNature.COUNTABLE,
                                        links = item.qcRawLinks,
                                        availableBalances = countableBalances,
                                        baseQty = parsedQc,
                                        baseUnitLabel = item.unit.ifBlank { "pcs" },
                                        sectionTitle = "Countable Materials per 1 ${item.unit.ifBlank { "pcs" }} (QC Balance)",
                                        onAddLink = { bal ->
                                            val matUnit = bal?.unit?.ifBlank { "pcs" } ?: "pcs"
                                            val newLink = DraftMaterialLinkRow(
                                                linkId = nextLinkId++,
                                                materialName = bal?.materialName.orEmpty(),
                                                materialUnit = matUnit,
                                                materialNature = RawMaterialNature.COUNTABLE,
                                                qtyPerPieceText = "1",
                                                inputUnit = RawMaterialUnitConverter.defaultInputUnit(matUnit, RawMaterialNature.COUNTABLE)
                                            )
                                            val updatedList = group.items.toMutableList()
                                            updatedList[iIdx] = item.copy(
                                                qcRawLinks = item.qcRawLinks + newLink,
                                                qcLinksManuallyEdited = true
                                            )
                                            groups[gIdx] = group.copy(items = updatedList)
                                        },
                                        onUpdateLink = { lIdx, updatedRow ->
                                            val linksMut = item.qcRawLinks.toMutableList()
                                            if (lIdx in linksMut.indices) {
                                                linksMut[lIdx] = updatedRow
                                                val updatedList = group.items.toMutableList()
                                                updatedList[iIdx] = item.copy(
                                                    qcRawLinks = linksMut,
                                                    qcLinksManuallyEdited = true
                                                )
                                                groups[gIdx] = group.copy(items = updatedList)
                                            }
                                        },
                                        onRemoveLink = { lIdx ->
                                            val linksMut = item.qcRawLinks.toMutableList()
                                            if (lIdx in linksMut.indices) {
                                                linksMut.removeAt(lIdx)
                                                val updatedList = group.items.toMutableList()
                                                updatedList[iIdx] = item.copy(
                                                    qcRawLinks = linksMut,
                                                    qcLinksManuallyEdited = true
                                                )
                                                groups[gIdx] = group.copy(items = updatedList)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val updatedItems = group.items + DraftMultiCustItem(key = nextId++)
                            groups[gIdx] = group.copy(items = updatedItems)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("multi_cust_add_item_btn_$gIdx")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Another Item for ${group.customerName.trim().ifBlank { "Customer #${gIdx + 1}" }}")
                    }
                }
            }
        }

        OutlinedButton(
            onClick = {
                groups.add(
                    DraftMultiCustGroup(
                        key = nextId++,
                        items = listOf(DraftMultiCustItem(key = nextId++))
                    )
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("multi_cust_add_customer_btn")
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("+ Add Another Customer (Same Date)")
        }

        if (!displayError.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = displayError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
            Button(
                enabled = !isSaving,
                onClick = {
                    val normDate = DateKeyUtils.normalizeDateKey(dateKey)
                    if (normDate == null) {
                        localError = "Date must match YYYY-MM-DD."
                        return@Button
                    }
                    val builtGroups = mutableListOf<MultiCustomerProductionGroupInput>()
                    groups.forEachIndexed { gIdx, grp ->
                        val cleanCust = DailyProductionPoolCalculator.normalizeCustomerName(grp.customerName)
                        if (grp.brandType == ItemCatalogUtils.BRANDED && cleanCust.isEmpty()) {
                            localError = "Customer #${gIdx + 1}: Enter Customer Name (or select Non Branded)."
                            return@Button
                        }
                        val itemInputs = mutableListOf<MultiCustomerProductionItemInput>()
                        grp.items.forEachIndexed { iIdx, it ->
                            val cleanItem = ItemCatalogUtils.normalizeItemName(it.itemName)
                            if (cleanItem.isEmpty()) {
                                localError = "Customer #${gIdx + 1}, Item #${iIdx + 1}: Enter Item Name."
                                return@Button
                            }
                            val prod = DateKeyUtils.parseNumber(it.producedQtyText) ?: -1.0
                            val qc = if (it.qcQtyText.isBlank()) 0.0 else (DateKeyUtils.parseNumber(it.qcQtyText) ?: -1.0)
                            if (prod < 0.0) {
                                localError = "Customer #${gIdx + 1}, ${cleanItem}: Enter valid Produced Qty >= 0."
                                return@Button
                            }
                            if (qc < 0.0) {
                                localError = "Customer #${gIdx + 1}, ${cleanItem}: Enter valid QC Qty >= 0."
                                return@Button
                            }
                            if (prod <= 0.0 && qc <= 0.0) {
                                localError = "Customer #${gIdx + 1}, ${cleanItem}: Enter Produced Qty or QC Qty > 0."
                                return@Button
                            }
                            val uPrice = if (it.unitPriceText.isBlank()) 0.0 else (DateKeyUtils.parseNumber(it.unitPriceText) ?: 0.0).coerceAtLeast(0.0)
                            val qcSpecs = if (qc > 0.0) {
                                draftLinksToSpecs(
                                    links = it.qcRawLinks,
                                    baseQty = qc,
                                    expectedNature = RawMaterialNature.COUNTABLE
                                )
                            } else emptyList()
                            itemInputs.add(
                                MultiCustomerProductionItemInput(
                                    itemName = cleanItem,
                                    itemSize = ItemCatalogUtils.normalizeItemSize(it.itemSize),
                                    brandType = grp.brandType,
                                    targetQty = maxOf(prod, qc, 1.0),
                                    producedQty = prod,
                                    qcQty = qc,
                                    unit = it.unit.trim().ifBlank { "pcs" },
                                    unitPrice = uPrice,
                                    qcRawMaterialLinks = qcSpecs
                                )
                            )
                        }
                        builtGroups.add(
                            MultiCustomerProductionGroupInput(
                                customerName = cleanCust,
                                brandType = grp.brandType,
                                shiftOrLine = grp.shiftOrLine.trim(),
                                supervisor = grp.supervisor.trim(),
                                items = itemInputs
                            )
                        )
                    }
                    localError = null
                    onSaveAll(normDate, builtGroups)
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("save_multi_cust_prod_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Save All (${groups.size} Customer${if (groups.size > 1) "s" else ""})")
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = DateKeyUtils.toUtcMillis(dateKey))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { dateKey = DateKeyUtils.fromUtcMillis(it) }
                        showDatePicker = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePicker = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
