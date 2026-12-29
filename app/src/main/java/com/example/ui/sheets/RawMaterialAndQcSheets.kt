package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomerProfile
import com.example.data.model.DateKeyUtils
import com.example.data.model.ItemCatalogUtils
import com.example.data.model.QcBatchItemInput
import com.example.data.model.QcItemReadySummary
import com.example.data.model.QcRecord
import com.example.data.model.RawMaterialBalanceSummary
import com.example.data.model.RawMaterialCategories
import com.example.data.model.RawMaterialClassificationHelper
import com.example.data.model.RawMaterialEntry
import com.example.data.model.RawMaterialEntryType
import com.example.data.model.RawMaterialLedgerCalculator
import com.example.data.model.RawMaterialLinkSpec
import com.example.data.model.RawMaterialNature
import com.example.data.model.RawMaterialUnitConverter
import com.example.data.model.RegularPriceItem
import com.example.data.model.SavedItem
import com.example.ui.theme.CosmicNavySurface
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.DeepNavyBg
import com.example.ui.theme.GlassNavyElevated
import com.example.ui.theme.GlassNavySurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.PrestigeGold
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RawMaterialEditorSheet(
    existingEntry: RawMaterialEntry?,
    initialEntryType: RawMaterialEntryType,
    prefillBalance: RawMaterialBalanceSummary?,
    existingBalances: List<RawMaterialBalanceSummary>,
    defaultDateKey: String,
    isSaving: Boolean,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onSave: (
        dateKey: String,
        entryType: RawMaterialEntryType,
        materialName: String,
        materialCategory: String,
        materialSize: String,
        materialNature: RawMaterialNature,
        lowStockThreshold: Double,
        quantity: Double,
        unit: String,
        unitCost: Double,
        totalCost: Double,
        paidAmount: Double,
        supplierName: String,
        referenceNo: String,
        usedFor: String,
        notes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )

    var dateKey by remember(existingEntry, defaultDateKey) {
        mutableStateOf(existingEntry?.dateKey?.ifBlank { defaultDateKey } ?: defaultDateKey)
    }
    var entryType by remember(existingEntry, initialEntryType) {
        mutableStateOf(existingEntry?.type ?: initialEntryType)
    }
    var materialName by remember(existingEntry, prefillBalance) {
        mutableStateOf(existingEntry?.materialName ?: prefillBalance?.materialName.orEmpty())
    }
    var materialCategory by remember(existingEntry, prefillBalance) {
        mutableStateOf(
            existingEntry?.materialCategory?.ifBlank { RawMaterialCategories.ALL.first() }
                ?: prefillBalance?.materialCategory?.ifBlank { RawMaterialCategories.ALL.first() }
                ?: RawMaterialCategories.ALL.first()
        )
    }
    var materialSize by remember(existingEntry, prefillBalance) {
        mutableStateOf(existingEntry?.materialSize ?: prefillBalance?.materialSize.orEmpty())
    }
    var unit by remember(existingEntry, prefillBalance) {
        mutableStateOf(existingEntry?.unit?.ifBlank { "kg" } ?: prefillBalance?.unit?.ifBlank { "kg" } ?: "kg")
    }
    var materialNature by remember(existingEntry, prefillBalance) {
        mutableStateOf(
            existingEntry?.resolvedNature
                ?: prefillBalance?.materialNature
                ?: RawMaterialClassificationHelper.inferNature(
                    name = prefillBalance?.materialName.orEmpty(),
                    category = prefillBalance?.materialCategory.orEmpty(),
                    unit = prefillBalance?.unit ?: "kg"
                )
        )
    }
    var natureManuallySelected by remember(existingEntry, prefillBalance) {
        mutableStateOf(existingEntry != null || prefillBalance != null)
    }
    var lowStockThresholdText by remember(existingEntry, prefillBalance) {
        val initThresh = existingEntry?.lowStockThreshold?.takeIf { it > 0.0 }
            ?: prefillBalance?.lowStockThreshold?.takeIf { it > 0.0 }
        mutableStateOf(initThresh?.let { DateKeyUtils.formatQty(it) } ?: "")
    }
    var quantityText by remember(existingEntry) {
        mutableStateOf(existingEntry?.quantity?.takeIf { it > 0.0 }?.let { DateKeyUtils.formatQty(it) } ?: "")
    }
    var unitCostText by remember(existingEntry, prefillBalance) {
        val initRate = existingEntry?.unitCost?.takeIf { it > 0.0 }
            ?: prefillBalance?.avgUnitCost?.takeIf { it > 0.0 }
        mutableStateOf(initRate?.let { DateKeyUtils.formatQty(it) } ?: "")
    }
    var totalCostOverrideText by remember(existingEntry) {
        mutableStateOf(
            existingEntry?.totalCost?.takeIf { it > 0.0 && existingEntry.unitCost <= 0.0 }
                ?.let { DateKeyUtils.formatQty(it) } ?: ""
        )
    }
    var paidAmountText by remember(existingEntry) {
        mutableStateOf(existingEntry?.paidAmount?.takeIf { it > 0.0 }?.let { DateKeyUtils.formatQty(it) } ?: "")
    }
    var supplierName by remember(existingEntry, prefillBalance) {
        mutableStateOf(existingEntry?.supplierName ?: prefillBalance?.lastSupplierName.orEmpty())
    }
    var referenceNo by remember(existingEntry) {
        mutableStateOf(existingEntry?.referenceNo.orEmpty())
    }
    var usedFor by remember(existingEntry) {
        mutableStateOf(existingEntry?.usedFor.orEmpty())
    }
    var notes by remember(existingEntry) {
        mutableStateOf(existingEntry?.notes.orEmpty())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val parsedQty = (DateKeyUtils.parseNumber(quantityText) ?: 0.0).coerceAtLeast(0.0)
    val parsedUnitCost = (DateKeyUtils.parseNumber(unitCostText) ?: 0.0).coerceAtLeast(0.0)
    val computedTotalCost = remember(parsedQty, parsedUnitCost, totalCostOverrideText) {
        val overrideVal = DateKeyUtils.parseNumber(totalCostOverrideText)
        when {
            parsedQty > 0.0 && parsedUnitCost > 0.0 -> parsedQty * parsedUnitCost
            overrideVal != null && overrideVal > 0.0 -> overrideVal
            else -> 0.0
        }
    }
    val parsedPaid = (DateKeyUtils.parseNumber(paidAmountText) ?: 0.0).coerceAtLeast(0.0)
    val computedDue = if (entryType == RawMaterialEntryType.IN) {
        (computedTotalCost - parsedPaid).coerceAtLeast(0.0)
    } else 0.0

    // Live stock balance projection
    val matchedBalance = remember(materialName, unit, existingBalances) {
        val key = RawMaterialLedgerCalculator.normalizeMaterialKey(materialName, unit)
        existingBalances.firstOrNull { it.balanceKey == key }
    }
    val currentNetBalance = remember(matchedBalance, existingEntry) {
        val base = matchedBalance?.balanceQty ?: 0.0
        if (existingEntry != null && matchedBalance != null &&
            RawMaterialLedgerCalculator.normalizeMaterialKey(existingEntry.materialName, existingEntry.unit) == matchedBalance.balanceKey
        ) {
            if (existingEntry.isStockIn) base - existingEntry.quantity else base + existingEntry.quantity
        } else base
    }
    val projectedNewBalance = if (entryType == RawMaterialEntryType.IN) {
        currentNetBalance + parsedQty
    } else {
        currentNetBalance - parsedQty
    }

    val displayedError = validationError?.takeIf { it.isNotBlank() } ?: saveError?.takeIf { it.isNotBlank() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = null,
                        tint = if (entryType == RawMaterialEntryType.IN) NeonEmerald else NeonRose
                    )
                    Column {
                        Text(
                            text = if (existingEntry == null) "Raw Material Entry" else "Edit Raw Material",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextIcePrimary
                        )
                        Text(
                            text = "Track raw material IN (buy), OUT (use) & stock balance",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextNebulaMuted
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_raw_material_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close raw material editor"
                    )
                }
            }

            // IN vs OUT toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isIn = entryType == RawMaterialEntryType.IN
                FilterChip(
                    selected = isIn,
                    onClick = { entryType = RawMaterialEntryType.IN; validationError = null },
                    leadingIcon = {
                        Icon(Icons.Outlined.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Material IN (Buy)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonEmerald.copy(alpha = 0.22f),
                        selectedLabelColor = NeonEmerald,
                        selectedLeadingIconColor = NeonEmerald,
                        containerColor = GlassNavySurface,
                        labelColor = TextNebulaMuted
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("raw_mat_type_in_chip")
                )
                FilterChip(
                    selected = !isIn,
                    onClick = { entryType = RawMaterialEntryType.OUT; validationError = null },
                    leadingIcon = {
                        Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text("Material OUT (Use)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonRose.copy(alpha = 0.22f),
                        selectedLabelColor = NeonRose,
                        selectedLeadingIconColor = NeonRose,
                        containerColor = GlassNavySurface,
                        labelColor = TextNebulaMuted
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("raw_mat_type_out_chip")
                )
            }

            // Quick pick from existing materials
            if (existingBalances.isNotEmpty() && existingEntry == null) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Saved Raw Materials (Tap to fill)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextNebulaMuted
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        existingBalances.take(12).forEach { bal ->
                            FilterChip(
                                selected = materialName.equals(bal.materialName, ignoreCase = true) &&
                                    unit.equals(bal.unit, ignoreCase = true),
                                onClick = {
                                    materialName = bal.materialName
                                    if (bal.materialCategory.isNotBlank()) materialCategory = bal.materialCategory
                                    if (bal.materialSize.isNotBlank()) materialSize = bal.materialSize
                                    unit = bal.unit
                                    materialNature = bal.materialNature
                                    natureManuallySelected = true
                                    if (bal.lowStockThreshold > 0.0 && lowStockThresholdText.isBlank()) {
                                        lowStockThresholdText = DateKeyUtils.formatQty(bal.lowStockThreshold)
                                    }
                                    if (bal.avgUnitCost > 0.0 && unitCostText.isBlank()) {
                                        unitCostText = DateKeyUtils.formatQty(bal.avgUnitCost)
                                    }
                                    if (entryType == RawMaterialEntryType.IN && bal.lastSupplierName.isNotBlank() && supplierName.isBlank()) {
                                        supplierName = bal.lastSupplierName
                                    }
                                    validationError = null
                                },
                                label = {
                                    Text("${bal.materialName} (${DateKeyUtils.formatQty(bal.balanceQty)} ${bal.unit})")
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }

            if (existingEntry?.isAutoDeducted == true) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PrestigeGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${existingEntry.resolvedSourceType.label} • Auto-deducted entry. Prefer editing or deleting from the linked Daily Production / QC record.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PrestigeGold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("raw_mat_date_btn")
            ) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Date: ${DateKeyUtils.formatDisplay(dateKey)} ($dateKey)")
            }

            OutlinedTextField(
                value = materialName,
                onValueChange = { next ->
                    materialName = next.take(100)
                    if (!natureManuallySelected) {
                        materialNature = RawMaterialClassificationHelper.inferNature(
                            name = next,
                            category = materialCategory,
                            unit = unit
                        )
                    }
                    validationError = null
                },
                label = { Text("Raw Material Name *") },
                placeholder = { Text("e.g., White Sugar, Coffee, Straw, Paper Cup") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("raw_mat_name_input")
            )

            // Material Nature: Uncountable (Prod) vs Countable (QC)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Material Type & Linked Section",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextNebulaMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isUncountable = materialNature == RawMaterialNature.UNCOUNTABLE
                    FilterChip(
                        selected = isUncountable,
                        onClick = {
                            materialNature = RawMaterialNature.UNCOUNTABLE
                            natureManuallySelected = true
                        },
                        label = { Text("Uncountable (Prod)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                            selectedLabelColor = NeonCyan,
                            containerColor = GlassNavySurface,
                            labelColor = TextNebulaMuted
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("raw_mat_nature_uncountable_chip")
                    )
                    FilterChip(
                        selected = !isUncountable,
                        onClick = {
                            materialNature = RawMaterialNature.COUNTABLE
                            natureManuallySelected = true
                        },
                        label = { Text("Countable (QC)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyberPurple.copy(alpha = 0.22f),
                            selectedLabelColor = CyberPurple,
                            containerColor = GlassNavySurface,
                            labelColor = TextNebulaMuted
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("raw_mat_nature_countable_chip")
                    )
                }
                Text(
                    text = "Linked to: ${materialNature.linkedSectionLabel} • e.g., ${materialNature.examplesHint}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (materialNature == RawMaterialNature.UNCOUNTABLE) NeonCyan else CyberPurple
                )
            }

            // Category chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RawMaterialCategories.ALL.forEach { cat ->
                    FilterChip(
                        selected = materialCategory.equals(cat, ignoreCase = true),
                        onClick = { materialCategory = cat },
                        label = { Text(cat) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = materialSize,
                    onValueChange = { materialSize = it.take(60) },
                    label = { Text("Grade / Size") },
                    placeholder = { Text("120 GSM, 50mm") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { next ->
                        unit = next.take(20)
                        if (!natureManuallySelected) {
                            materialNature = RawMaterialClassificationHelper.inferNature(
                                name = materialName,
                                category = materialCategory,
                                unit = next
                            )
                        }
                    },
                    label = { Text("Unit *") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.75f)
                        .testTag("raw_mat_unit_input")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RawMaterialCategories.UNITS.forEach { presetUnit ->
                    FilterChip(
                        selected = unit.equals(presetUnit, ignoreCase = true),
                        onClick = {
                            unit = presetUnit
                            if (!natureManuallySelected) {
                                materialNature = RawMaterialClassificationHelper.inferNature(
                                    name = materialName,
                                    category = materialCategory,
                                    unit = presetUnit
                                )
                            }
                        },
                        label = { Text(presetUnit) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            OutlinedTextField(
                value = lowStockThresholdText,
                onValueChange = { lowStockThresholdText = it.take(12); validationError = null },
                label = { Text("Low Stock Warning Alert at ($unit) — Optional") },
                placeholder = { Text("e.g., 5 $unit (auto alert if left blank)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("raw_mat_threshold_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it.take(12); validationError = null },
                    label = { Text(if (entryType == RawMaterialEntryType.IN) "IN Qty *" else "OUT Qty *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("raw_mat_qty_input")
                )
                OutlinedTextField(
                    value = unitCostText,
                    onValueChange = { unitCostText = it.take(12); validationError = null },
                    label = { Text("Rate / $unit (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("raw_mat_rate_input")
                )
            }

            if (parsedQty <= 0.0 || parsedUnitCost <= 0.0) {
                OutlinedTextField(
                    value = totalCostOverrideText,
                    onValueChange = { totalCostOverrideText = it.take(14); validationError = null },
                    label = { Text("Total Cost (৳) — Optional") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (entryType == RawMaterialEntryType.IN) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = paidAmountText,
                        onValueChange = { paidAmountText = it.take(14); validationError = null },
                        label = { Text("Paid Amount (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("raw_mat_paid_input")
                    )
                    OutlinedButton(
                        onClick = {
                            if (computedTotalCost > 0.0) {
                                paidAmountText = DateKeyUtils.formatQty(computedTotalCost)
                            }
                        },
                        enabled = computedTotalCost > 0.0,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Full Paid")
                    }
                }
                OutlinedTextField(
                    value = supplierName,
                    onValueChange = { supplierName = it.take(80) },
                    label = { Text("Supplier / Vendor Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("raw_mat_supplier_input")
                )
            } else {
                OutlinedTextField(
                    value = usedFor,
                    onValueChange = { usedFor = it.take(100) },
                    label = { Text("Used For (Production Line / Product / Batch)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("raw_mat_used_for_input")
                )
            }

            OutlinedTextField(
                value = referenceNo,
                onValueChange = { referenceNo = it.take(60) },
                label = { Text(if (entryType == RawMaterialEntryType.IN) "Bill / Challan No" else "Issue Slip / Lot No") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Notes / Details") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            // Live Balance & Cost Summary Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DeepNavyBg.copy(alpha = 0.78f),
                border = BorderStroke(
                    1.dp,
                    (if (projectedNewBalance >= 0.0) NeonCyan else NeonRose).copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Current Stock Balance", style = MaterialTheme.typography.labelSmall, color = TextNebulaMuted)
                        Text(
                            text = "${DateKeyUtils.formatQty(currentNetBalance)} $unit",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFamily,
                            color = TextIcePrimary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("New Stock Balance", style = MaterialTheme.typography.labelSmall, color = TextNebulaMuted)
                        Text(
                            text = "${DateKeyUtils.formatQty(projectedNewBalance)} $unit",
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (projectedNewBalance >= 0.0) NeonEmerald else NeonRose
                        )
                    }
                    if (computedTotalCost > 0.0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (entryType == RawMaterialEntryType.IN) "Total Bill / Supplier Due" else "Issue Valuation",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextNebulaMuted
                            )
                            Text(
                                text = if (entryType == RawMaterialEntryType.IN) {
                                    "${DateKeyUtils.formatCurrency(computedTotalCost)} (Due ${DateKeyUtils.formatCurrency(computedDue)})"
                                } else {
                                    DateKeyUtils.formatCurrency(computedTotalCost)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMonoFamily,
                                color = PrestigeGold
                            )
                        }
                    }
                    if (entryType == RawMaterialEntryType.OUT && projectedNewBalance < -0.001) {
                        Text(
                            text = "Note: OUT qty exceeds current recorded stock (${DateKeyUtils.formatQty(currentNetBalance)} $unit).",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrestigeGold
                        )
                    }
                }
            }

            if (!displayedError.isNullOrBlank()) {
                Text(
                    text = displayedError,
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonRose
                )
            }

            Button(
                onClick = {
                    val cleanName = RawMaterialLedgerCalculator.normalizeMaterialName(materialName)
                    val qty = DateKeyUtils.parseNumber(quantityText)
                    val rate = if (unitCostText.isBlank()) 0.0 else DateKeyUtils.parseNumber(unitCostText)
                    val paid = if (paidAmountText.isBlank()) 0.0 else DateKeyUtils.parseNumber(paidAmountText)
                    val thresholdVal = if (lowStockThresholdText.isBlank()) 0.0 else DateKeyUtils.parseNumber(lowStockThresholdText)
                    when {
                        cleanName.isBlank() -> validationError = "Enter raw material name."
                        qty == null || qty <= 0.0 -> validationError = "Enter a valid quantity > 0."
                        rate == null || rate < 0.0 -> validationError = "Enter a valid unit rate >= 0."
                        paid == null || paid < 0.0 -> validationError = "Enter a valid paid amount >= 0."
                        thresholdVal == null || thresholdVal < 0.0 -> validationError = "Enter a valid low-stock alert >= 0."
                        else -> {
                            validationError = null
                            onSave(
                                dateKey,
                                entryType,
                                cleanName,
                                materialCategory,
                                materialSize,
                                materialNature,
                                thresholdVal,
                                qty,
                                unit.trim().ifBlank { "kg" },
                                rate,
                                computedTotalCost,
                                if (entryType == RawMaterialEntryType.IN) paid else 0.0,
                                supplierName,
                                referenceNo,
                                usedFor,
                                notes
                            )
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("save_raw_material_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    if (existingEntry == null) "Save ${entryType.label}" else "Update Raw Material"
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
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

data class DraftMaterialLinkRow(
    val linkId: Long,
    val materialName: String = "",
    val materialUnit: String = "kg",
    val materialNature: RawMaterialNature = RawMaterialNature.UNCOUNTABLE,
    val qtyPerPieceText: String = "",
    val inputUnit: String = "g",
    val outEntryId: String = ""
)

fun draftLinksToSpecs(
    links: List<DraftMaterialLinkRow>,
    baseQty: Double,
    expectedNature: RawMaterialNature
): List<RawMaterialLinkSpec> = links.mapNotNull { row ->
    val cleanName = RawMaterialLedgerCalculator.normalizeMaterialName(row.materialName)
    val perPc = DateKeyUtils.parseNumber(row.qtyPerPieceText) ?: 0.0
    if (cleanName.isBlank() || perPc <= 0.0) {
        null
    } else {
        val matUnit = row.materialUnit.ifBlank { if (expectedNature == RawMaterialNature.COUNTABLE) "pcs" else "kg" }
        val inUnit = row.inputUnit.ifBlank { matUnit }
        val deducted = RawMaterialUnitConverter.calculateDeductedQty(
            producedOrPassedQty = baseQty.coerceAtLeast(0.0),
            qtyPerPiece = perPc,
            inputUnit = inUnit,
            materialUnit = matUnit
        )
        RawMaterialLinkSpec(
            materialName = cleanName,
            materialUnit = matUnit,
            materialNature = expectedNature.name,
            qtyPerPiece = perPc,
            inputUnit = inUnit,
            deductedQty = deducted,
            outEntryId = row.outEntryId
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RawMaterialLinksEditorSection(
    expectedNature: RawMaterialNature,
    links: List<DraftMaterialLinkRow>,
    availableBalances: List<RawMaterialBalanceSummary>,
    baseQty: Double,
    baseUnitLabel: String,
    sectionTitle: String,
    onAddLink: (RawMaterialBalanceSummary?) -> Unit,
    onUpdateLink: (Int, DraftMaterialLinkRow) -> Unit,
    onRemoveLink: (Int) -> Unit
) {
    val filteredBalances = remember(availableBalances, expectedNature) {
        availableBalances.filter { it.materialNature == expectedNature }
    }
    val accentColor = if (expectedNature == RawMaterialNature.UNCOUNTABLE) NeonCyan else CyberPurple

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DeepNavyBg.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    Text(
                        text = "${expectedNature.label} only (${expectedNature.examplesHint})",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextNebulaMuted
                    )
                }
                OutlinedButton(
                    onClick = { onAddLink(filteredBalances.firstOrNull()) },
                    enabled = filteredBalances.isNotEmpty() && links.size < 10,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("add_material_link_${expectedNature.name.lowercase()}_btn")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Link")
                }
            }

            if (filteredBalances.isEmpty()) {
                Text(
                    text = "No ${expectedNature.label.lowercase()} raw materials in stock yet. Add them in the Raw tab first.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextNebulaMuted
                )
            } else {
                // Quick-add chips when no links added yet
                if (links.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        filteredBalances.take(10).forEach { bal ->
                            FilterChip(
                                selected = false,
                                onClick = { onAddLink(bal) },
                                label = {
                                    Text("+ ${bal.materialName} (${DateKeyUtils.formatQty(bal.balanceQty)} ${bal.unit})")
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                links.forEachIndexed { linkIdx, link ->
                    val matchedBal = filteredBalances.firstOrNull {
                        it.materialName.equals(link.materialName, ignoreCase = true) &&
                            it.unit.equals(link.materialUnit, ignoreCase = true)
                    } ?: filteredBalances.firstOrNull {
                        it.materialName.equals(link.materialName, ignoreCase = true)
                    }
                    val compatibleUnits = remember(link.materialUnit, expectedNature) {
                        RawMaterialUnitConverter.compatibleInputUnits(link.materialUnit, expectedNature)
                    }
                    val perPcVal = (DateKeyUtils.parseNumber(link.qtyPerPieceText) ?: 0.0).coerceAtLeast(0.0)
                    val totalDeducted = RawMaterialUnitConverter.calculateDeductedQty(
                        producedOrPassedQty = baseQty.coerceAtLeast(0.0),
                        qtyPerPiece = perPcVal,
                        inputUnit = link.inputUnit,
                        materialUnit = link.materialUnit
                    )
                    val currentStock = matchedBal?.balanceQty ?: 0.0
                    val remainingStock = currentStock - totalDeducted
                    val effThreshold = matchedBal?.effectiveThreshold ?: 0.0
                    val willOut = matchedBal != null && totalDeducted > 0.0 && remainingStock <= 0.001
                    val willLow = matchedBal != null && !willOut && totalDeducted > 0.0 &&
                        effThreshold > 0.0 && remainingStock <= effThreshold + 0.0001

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GlassNavySurface.copy(alpha = 0.85f),
                        border = BorderStroke(
                            1.dp,
                            when {
                                willOut -> NeonRose.copy(alpha = 0.7f)
                                willLow -> PrestigeGold.copy(alpha = 0.7f)
                                else -> accentColor.copy(alpha = 0.35f)
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (link.materialName.isNotBlank()) {
                                        "${link.materialName} (Stock: ${DateKeyUtils.formatQty(currentStock)} ${link.materialUnit})"
                                    } else {
                                        "Select ${expectedNature.label} Material"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (willOut) NeonRose else if (willLow) PrestigeGold else TextIcePrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onRemoveLink(linkIdx) },
                                    modifier = Modifier.testTag("remove_mat_link_$linkIdx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Remove material link",
                                        tint = NeonRose
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                filteredBalances.forEach { bal ->
                                    val selected = link.materialName.equals(bal.materialName, ignoreCase = true) &&
                                        link.materialUnit.equals(bal.unit, ignoreCase = true)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            val defaultIn = RawMaterialUnitConverter.defaultInputUnit(bal.unit, expectedNature)
                                            onUpdateLink(
                                                linkIdx,
                                                link.copy(
                                                    materialName = bal.materialName,
                                                    materialUnit = bal.unit,
                                                    materialNature = expectedNature,
                                                    inputUnit = defaultIn
                                                )
                                            )
                                        },
                                        label = {
                                            Text("${bal.materialName} (${DateKeyUtils.formatQty(bal.balanceQty)} ${bal.unit})")
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = link.qtyPerPieceText,
                                    onValueChange = { raw ->
                                        onUpdateLink(linkIdx, link.copy(qtyPerPieceText = raw.take(12)))
                                    },
                                    label = { Text("Per 1 $baseUnitLabel (${link.inputUnit})") },
                                    placeholder = {
                                        Text(if (expectedNature == RawMaterialNature.UNCOUNTABLE) "e.g., 5" else "e.g., 1")
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mat_link_qty_per_pc_$linkIdx")
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    compatibleUnits.forEach { u ->
                                        FilterChip(
                                            selected = link.inputUnit.equals(u, ignoreCase = true),
                                            onClick = {
                                                onUpdateLink(linkIdx, link.copy(inputUnit = u))
                                            },
                                            label = { Text(u) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }

                            if (totalDeducted > 0.0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Auto OUT: -${DateKeyUtils.formatQty(totalDeducted)} ${link.materialUnit}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = PrestigeGold
                                    )
                                    if (matchedBal != null) {
                                        Text(
                                            text = "Left: ${DateKeyUtils.formatQty(remainingStock)} ${link.materialUnit}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                willOut -> NeonRose
                                                willLow -> PrestigeGold
                                                else -> NeonEmerald
                                            }
                                        )
                                    }
                                }
                                if (willOut) {
                                    Text(
                                        text = "⚠ Stock Warning: ${link.materialName} will hit ${DateKeyUtils.formatQty(remainingStock)} ${link.materialUnit} (Out of Stock)!",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonRose
                                    )
                                } else if (willLow) {
                                    Text(
                                        text = "⚠ Low Stock Warning: ${link.materialName} will drop below ${DateKeyUtils.formatQty(effThreshold)} ${link.materialUnit}.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PrestigeGold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class QcDraftRow(
    val rowId: Long,
    val brandType: String = ItemCatalogUtils.BRANDED,
    val customerName: String = "",
    val itemName: String = "",
    val itemSize: String = "",
    val qcPassedText: String = "",
    val packedText: String = "",
    val packedCustomEdited: Boolean = false,
    val rejectedText: String = "",
    val unit: String = "pcs",
    val materialLinks: List<DraftMaterialLinkRow> = emptyList(),
    val linksManuallyEdited: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QcEditorSheet(
    existingRecord: QcRecord?,
    prefillSummary: QcItemReadySummary?,
    savedCustomers: List<CustomerProfile>,
    savedItems: List<SavedItem>,
    allRegularPrices: List<RegularPriceItem>,
    rawMaterialBalances: List<RawMaterialBalanceSummary> = emptyList(),
    historicalQcRecords: List<QcRecord> = emptyList(),
    defaultDateKey: String,
    isSaving: Boolean,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onSaveSingle: (
        dateKey: String,
        customerName: String,
        itemName: String,
        itemSize: String,
        brandType: String,
        qcPassedQty: Double,
        packedQty: Double,
        rejectedQty: Double,
        dispatchedQty: Double,
        unit: String,
        inspectorName: String,
        packBatchNo: String,
        notes: String,
        rawMaterialLinks: List<RawMaterialLinkSpec>
    ) -> Unit,
    onSaveBatch: (
        dateKey: String,
        items: List<QcBatchItemInput>,
        inspectorName: String,
        packBatchNo: String,
        notes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )
    var dateKey by remember(existingRecord, defaultDateKey) {
        mutableStateOf(existingRecord?.dateKey?.ifBlank { defaultDateKey } ?: defaultDateKey)
    }
    var inspectorName by remember(existingRecord) { mutableStateOf(existingRecord?.inspectorName.orEmpty()) }
    var packBatchNo by remember(existingRecord) { mutableStateOf(existingRecord?.packBatchNo.orEmpty()) }
    var notes by remember(existingRecord) { mutableStateOf(existingRecord?.notes.orEmpty()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Single edit state
    var singleBrand by remember(existingRecord, prefillSummary) {
        mutableStateOf(
            existingRecord?.normalizedBrandType
                ?: prefillSummary?.brandType
                ?: ItemCatalogUtils.BRANDED
        )
    }
    var singleCustomer by remember(existingRecord, prefillSummary) {
        mutableStateOf(existingRecord?.customerName ?: prefillSummary?.customerName.orEmpty())
    }
    var showSingleCustMenu by remember { mutableStateOf(false) }
    var singleItem by remember(existingRecord, prefillSummary) {
        mutableStateOf(existingRecord?.itemName ?: prefillSummary?.itemName.orEmpty())
    }
    var singleSize by remember(existingRecord, prefillSummary) {
        mutableStateOf(existingRecord?.itemSize ?: prefillSummary?.itemSize.orEmpty())
    }
    var singleQcText by remember(existingRecord) {
        mutableStateOf(existingRecord?.qcPassedQty?.let { DateKeyUtils.formatQty(it) } ?: "")
    }
    var singlePackedText by remember(existingRecord) {
        mutableStateOf(existingRecord?.packedQty?.let { DateKeyUtils.formatQty(it) } ?: "")
    }
    var singlePackedEdited by remember(existingRecord) { mutableStateOf(existingRecord != null) }
    var singleRejectedText by remember(existingRecord) {
        mutableStateOf(existingRecord?.rejectedQty?.takeIf { it > 0.0 }?.let { DateKeyUtils.formatQty(it) } ?: "")
    }
    var singleDispatchedText by remember(existingRecord) {
        mutableStateOf(existingRecord?.dispatchedQty?.takeIf { it > 0.0 }?.let { DateKeyUtils.formatQty(it) } ?: "")
    }
    var singleUnit by remember(existingRecord, prefillSummary) {
        mutableStateOf(existingRecord?.unit?.ifBlank { "pcs" } ?: prefillSummary?.unit?.ifBlank { "pcs" } ?: "pcs")
    }
    var nextLinkRowId by remember { mutableStateOf(1000L) }
    val singleLinks = remember(existingRecord) {
        mutableStateListOf<DraftMaterialLinkRow>().apply {
            existingRecord?.rawMaterialLinks?.forEach { link ->
                add(
                    DraftMaterialLinkRow(
                        linkId = nextLinkRowId++,
                        materialName = link.materialName,
                        materialUnit = link.materialUnit,
                        materialNature = RawMaterialNature.COUNTABLE,
                        qtyPerPieceText = if (link.qtyPerPiece > 0.0) DateKeyUtils.formatQty(link.qtyPerPiece) else "",
                        inputUnit = link.inputUnit.ifBlank { link.materialUnit },
                        outEntryId = link.outEntryId
                    )
                )
            }
        }
    }

    val historicalQcLinksByItem = remember(historicalQcRecords) {
        historicalQcRecords
            .filter { it.rawMaterialLinks.isNotEmpty() && it.itemName.isNotBlank() }
            .sortedByDescending { it.dateKey }
            .groupBy { it.itemName.trim().lowercase() }
            .mapValues { (_, list) -> list.first().rawMaterialLinks }
    }

    // Multi-add rows when existingRecord == null
    var nextRowId by remember { mutableStateOf(2L) }
    val draftRows = remember(existingRecord, prefillSummary) {
        val prefillItem = prefillSummary?.itemName.orEmpty()
        val prefillLinks = if (prefillItem.isNotBlank()) {
            historicalQcLinksByItem[prefillItem.trim().lowercase()].orEmpty().map { l ->
                DraftMaterialLinkRow(
                    linkId = nextLinkRowId++,
                    materialName = l.materialName,
                    materialUnit = l.materialUnit,
                    materialNature = RawMaterialNature.COUNTABLE,
                    qtyPerPieceText = DateKeyUtils.formatQty(l.qtyPerPiece),
                    inputUnit = l.inputUnit.ifBlank { l.materialUnit }
                )
            }
        } else emptyList()
        mutableStateListOf(
            QcDraftRow(
                rowId = 1L,
                brandType = prefillSummary?.brandType ?: ItemCatalogUtils.BRANDED,
                customerName = prefillSummary?.customerName.orEmpty(),
                itemName = prefillItem,
                itemSize = prefillSummary?.itemSize.orEmpty(),
                unit = prefillSummary?.unit?.ifBlank { "pcs" } ?: "pcs",
                materialLinks = prefillLinks
            )
        )
    }

    val customerOptions = remember(savedCustomers) {
        savedCustomers.map { it.name.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }.sortedBy { it.lowercase() }
    }
    val itemSuggestions = remember(savedItems, allRegularPrices) {
        (savedItems.map { Triple(it.name, it.defaultSize, it.unit) } +
            allRegularPrices.map { Triple(it.itemName, it.itemSize, it.unit) })
            .distinctBy { it.first.trim().lowercase() }
            .take(16)
    }

    val isMultiAddMode = existingRecord == null
    val displayedError = validationError?.takeIf { it.isNotBlank() } ?: saveError?.takeIf { it.isNotBlank() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Verified,
                        contentDescription = null,
                        tint = NeonEmerald
                    )
                    Column {
                        Text(
                            text = if (isMultiAddMode) "Log Daily QC & Pack" else "Edit QC Record",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextIcePrimary
                        )
                        Text(
                            text = "Track daily QC passed, packed & ready stock by item",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextNebulaMuted
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_qc_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close QC editor"
                    )
                }
            }

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("qc_date_btn")
            ) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("QC Date: ${DateKeyUtils.formatDisplay(dateKey)} ($dateKey)")
            }

            if (isMultiAddMode) {
                draftRows.forEachIndexed { idx, row ->
                    var showCustMenu by remember(row.rowId) { mutableStateOf(false) }
                    val isNonBrandedRow = row.brandType == ItemCatalogUtils.NON_BRANDED
                    val rowAccent = if (isNonBrandedRow) CyberPurple else NeonCyan

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = GlassNavySurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, rowAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "QC Item #${idx + 1}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = rowAccent
                                )
                                if (draftRows.size > 1) {
                                    IconButton(
                                        onClick = { draftRows.removeAt(idx) },
                                        modifier = Modifier.testTag("remove_qc_row_$idx")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Remove QC item row",
                                            tint = NeonRose
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = !isNonBrandedRow,
                                    onClick = {
                                        draftRows[idx] = row.copy(brandType = ItemCatalogUtils.BRANDED)
                                        validationError = null
                                    },
                                    label = { Text("Branded") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                )
                                FilterChip(
                                    selected = isNonBrandedRow,
                                    onClick = {
                                        draftRows[idx] = row.copy(brandType = ItemCatalogUtils.NON_BRANDED)
                                        validationError = null
                                    },
                                    label = { Text("Non Branded") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = row.customerName,
                                    onValueChange = {
                                        draftRows[idx] = row.copy(customerName = it.take(80))
                                        validationError = null
                                    },
                                    label = {
                                        Text(if (isNonBrandedRow) "Customer (Optional)" else "Customer Name *")
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("qc_customer_input_$idx")
                                )
                                if (customerOptions.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { showCustMenu = true },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Pick")
                                    }
                                    DropdownMenu(
                                        expanded = showCustMenu,
                                        onDismissRequest = { showCustMenu = false }
                                    ) {
                                        customerOptions.forEach { name ->
                                            DropdownMenuItem(
                                                text = { Text(name) },
                                                onClick = {
                                                    draftRows[idx] = row.copy(customerName = name)
                                                    showCustMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            if (itemSuggestions.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    itemSuggestions.forEach { (name, sz, u) ->
                                        FilterChip(
                                            selected = row.itemName.equals(name, ignoreCase = true),
                                            onClick = {
                                                val presetLinks = if (!row.linksManuallyEdited) {
                                                    historicalQcLinksByItem[name.trim().lowercase()].orEmpty().map { l ->
                                                        DraftMaterialLinkRow(
                                                            linkId = nextLinkRowId++,
                                                            materialName = l.materialName,
                                                            materialUnit = l.materialUnit,
                                                            materialNature = RawMaterialNature.COUNTABLE,
                                                            qtyPerPieceText = DateKeyUtils.formatQty(l.qtyPerPiece),
                                                            inputUnit = l.inputUnit.ifBlank { l.materialUnit }
                                                        )
                                                    }
                                                } else row.materialLinks
                                                draftRows[idx] = row.copy(
                                                    itemName = name,
                                                    itemSize = sz.ifBlank { row.itemSize },
                                                    unit = u.ifBlank { row.unit },
                                                    materialLinks = presetLinks
                                                )
                                                validationError = null
                                            },
                                            label = { Text(if (sz.isNotBlank()) "$name ($sz)" else name) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = row.itemName,
                                    onValueChange = { nextName ->
                                        val autoLinks = if (!row.linksManuallyEdited) {
                                            historicalQcLinksByItem[nextName.trim().lowercase()]?.map { l ->
                                                DraftMaterialLinkRow(
                                                    linkId = nextLinkRowId++,
                                                    materialName = l.materialName,
                                                    materialUnit = l.materialUnit,
                                                    materialNature = RawMaterialNature.COUNTABLE,
                                                    qtyPerPieceText = DateKeyUtils.formatQty(l.qtyPerPiece),
                                                    inputUnit = l.inputUnit.ifBlank { l.materialUnit }
                                                )
                                            } ?: row.materialLinks
                                        } else row.materialLinks
                                        draftRows[idx] = row.copy(
                                            itemName = nextName.take(100),
                                            materialLinks = autoLinks
                                        )
                                        validationError = null
                                    },
                                    label = { Text("Item Name *") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .testTag("qc_item_name_input_$idx")
                                )
                                OutlinedTextField(
                                    value = row.itemSize,
                                    onValueChange = { draftRows[idx] = row.copy(itemSize = it.take(60)) },
                                    label = { Text("Size") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.8f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = row.qcPassedText,
                                    onValueChange = { raw ->
                                        val nextQc = raw.take(10)
                                        draftRows[idx] = if (!row.packedCustomEdited) {
                                            row.copy(qcPassedText = nextQc, packedText = nextQc)
                                        } else {
                                            row.copy(qcPassedText = nextQc)
                                        }
                                        validationError = null
                                    },
                                    label = { Text("QC Qty *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("qc_passed_input_$idx")
                                )
                                OutlinedTextField(
                                    value = row.packedText,
                                    onValueChange = { raw ->
                                        draftRows[idx] = row.copy(
                                            packedText = raw.take(10),
                                            packedCustomEdited = true
                                        )
                                        validationError = null
                                    },
                                    label = { Text("Packed Qty") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("qc_packed_input_$idx")
                                )
                                OutlinedTextField(
                                    value = row.rejectedText,
                                    onValueChange = { raw ->
                                        draftRows[idx] = row.copy(rejectedText = raw.take(10))
                                    },
                                    label = { Text("Rej.") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(0.75f)
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Unit:", style = MaterialTheme.typography.labelSmall, color = TextNebulaMuted)
                                listOf("pcs", "box", "pack", "kg", "dozen").forEach { presetUnit ->
                                    FilterChip(
                                        selected = row.unit.equals(presetUnit, ignoreCase = true),
                                        onClick = { draftRows[idx] = row.copy(unit = presetUnit) },
                                        label = { Text(presetUnit) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }

                            RawMaterialLinksEditorSection(
                                expectedNature = RawMaterialNature.COUNTABLE,
                                links = row.materialLinks,
                                availableBalances = rawMaterialBalances,
                                baseQty = DateKeyUtils.parseNumber(row.qcPassedText) ?: 0.0,
                                baseUnitLabel = row.unit.ifBlank { "pcs" },
                                sectionTitle = "Link Countable Raw Materials (Auto OUT)",
                                onAddLink = { bal ->
                                    val defaultName = bal?.materialName.orEmpty()
                                    val defaultUnit = bal?.unit?.ifBlank { "pcs" } ?: "pcs"
                                    val defaultInUnit = RawMaterialUnitConverter.defaultInputUnit(
                                        defaultUnit,
                                        RawMaterialNature.COUNTABLE
                                    )
                                    draftRows[idx] = row.copy(
                                        materialLinks = row.materialLinks + DraftMaterialLinkRow(
                                            linkId = nextLinkRowId++,
                                            materialName = defaultName,
                                            materialUnit = defaultUnit,
                                            materialNature = RawMaterialNature.COUNTABLE,
                                            qtyPerPieceText = "1",
                                            inputUnit = defaultInUnit
                                        ),
                                        linksManuallyEdited = true
                                    )
                                },
                                onUpdateLink = { linkIdx, updated ->
                                    val nextList = row.materialLinks.toMutableList()
                                    if (linkIdx in nextList.indices) nextList[linkIdx] = updated
                                    draftRows[idx] = row.copy(materialLinks = nextList, linksManuallyEdited = true)
                                },
                                onRemoveLink = { linkIdx ->
                                    val nextList = row.materialLinks.toMutableList()
                                    if (linkIdx in nextList.indices) nextList.removeAt(linkIdx)
                                    draftRows[idx] = row.copy(materialLinks = nextList, linksManuallyEdited = true)
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (draftRows.size < 50) {
                                draftRows.add(
                                    QcDraftRow(rowId = nextRowId++, brandType = ItemCatalogUtils.BRANDED)
                                )
                            }
                        },
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("add_qc_branded_row_btn")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Branded")
                    }
                    OutlinedButton(
                        onClick = {
                            if (draftRows.size < 50) {
                                draftRows.add(
                                    QcDraftRow(rowId = nextRowId++, brandType = ItemCatalogUtils.NON_BRANDED)
                                )
                            }
                        },
                        border = BorderStroke(1.dp, CyberPurple.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("add_qc_non_branded_row_btn")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Non Branded")
                    }
                }
            } else {
                // Single edit mode
                val isNonBranded = singleBrand == ItemCatalogUtils.NON_BRANDED
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !isNonBranded,
                        onClick = { singleBrand = ItemCatalogUtils.BRANDED; validationError = null },
                        label = { Text("Branded") },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = isNonBranded,
                        onClick = { singleBrand = ItemCatalogUtils.NON_BRANDED; validationError = null },
                        label = { Text("Non Branded") },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = singleCustomer,
                        onValueChange = { singleCustomer = it.take(80); validationError = null },
                        label = { Text(if (isNonBranded) "Customer Name (Optional)" else "Customer Name *") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qc_edit_customer_input")
                    )
                    if (customerOptions.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showSingleCustMenu = true },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Pick")
                        }
                        DropdownMenu(
                            expanded = showSingleCustMenu,
                            onDismissRequest = { showSingleCustMenu = false }
                        ) {
                            customerOptions.forEach { name ->
                                DropdownMenuItem(
                                    text = { Text(name) },
                                    onClick = {
                                        singleCustomer = name
                                        showSingleCustMenu = false
                                        validationError = null
                                    }
                                )
                            }
                        }
                    }
                }
                if (itemSuggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemSuggestions.forEach { (name, sz, u) ->
                            FilterChip(
                                selected = singleItem.equals(name, ignoreCase = true),
                                onClick = {
                                    singleItem = name
                                    if (sz.isNotBlank()) singleSize = sz
                                    if (u.isNotBlank()) singleUnit = u
                                    validationError = null
                                },
                                label = { Text(if (sz.isNotBlank()) "$name ($sz)" else name) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = singleItem,
                        onValueChange = { singleItem = it.take(100); validationError = null },
                        label = { Text("Item Name *") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("qc_edit_item_input")
                    )
                    OutlinedTextField(
                        value = singleSize,
                        onValueChange = { singleSize = it.take(60) },
                        label = { Text("Size") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = singleQcText,
                        onValueChange = {
                            singleQcText = it.take(10)
                            if (!singlePackedEdited) singlePackedText = it.take(10)
                            validationError = null
                        },
                        label = { Text("QC Qty *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qc_edit_passed_input")
                    )
                    OutlinedTextField(
                        value = singlePackedText,
                        onValueChange = {
                            singlePackedText = it.take(10)
                            singlePackedEdited = true
                            validationError = null
                        },
                        label = { Text("Packed Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qc_edit_packed_input")
                    )
                    OutlinedTextField(
                        value = singleRejectedText,
                        onValueChange = { singleRejectedText = it.take(10); validationError = null },
                        label = { Text("Rej.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(0.75f)
                            .testTag("qc_edit_rejected_input")
                    )
                }
                val parsedQcPreview = DateKeyUtils.parseNumber(singleQcText) ?: 0.0
                val parsedPackPreview = if (singlePackedText.isBlank()) parsedQcPreview else (DateKeyUtils.parseNumber(singlePackedText) ?: 0.0)
                val parsedDispPreview = if (singleDispatchedText.isBlank()) 0.0 else (DateKeyUtils.parseNumber(singleDispatchedText) ?: 0.0)
                val previewReadyLeft = (parsedPackPreview - parsedDispPreview).coerceAtLeast(0.0)
                val previewUnpackedLeft = (parsedQcPreview - parsedPackPreview).coerceAtLeast(0.0)
                val unitLabelPreview = singleUnit.ifBlank { "pcs" }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = singleDispatchedText,
                        onValueChange = { singleDispatchedText = it.take(10); validationError = null },
                        label = { Text("Dispatched / Issued Qty") },
                        placeholder = { Text("0") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qc_edit_dispatched_input")
                    )
                    if (parsedDispPreview > parsedPackPreview + 0.001) {
                        OutlinedButton(
                            onClick = {
                                singleDispatchedText = DateKeyUtils.formatQty(parsedPackPreview)
                                validationError = null
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Match Pack")
                        }
                    } else if (parsedDispPreview > 0.001) {
                        OutlinedButton(
                            onClick = {
                                singleDispatchedText = ""
                                validationError = null
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Reset 0")
                        }
                    }
                }
                Text(
                    text = "Ready Stock Left: ${DateKeyUtils.formatQty(previewReadyLeft)} $unitLabelPreview" +
                        if (previewUnpackedLeft > 0.001) " • Unpacked: ${DateKeyUtils.formatQty(previewUnpackedLeft)} $unitLabelPreview" else "",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = if (parsedDispPreview > parsedPackPreview + 0.001) NeonRose else NeonEmerald
                )

                OutlinedTextField(
                    value = singleUnit,
                    onValueChange = { singleUnit = it.take(20) },
                    label = { Text("Unit") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Unit:", style = MaterialTheme.typography.labelSmall, color = TextNebulaMuted)
                    listOf("pcs", "box", "pack", "kg", "dozen").forEach { presetUnit ->
                        FilterChip(
                            selected = singleUnit.equals(presetUnit, ignoreCase = true),
                            onClick = { singleUnit = presetUnit },
                            label = { Text(presetUnit) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                RawMaterialLinksEditorSection(
                    expectedNature = RawMaterialNature.COUNTABLE,
                    links = singleLinks,
                    availableBalances = rawMaterialBalances,
                    baseQty = DateKeyUtils.parseNumber(singleQcText) ?: 0.0,
                    baseUnitLabel = singleUnit.ifBlank { "pcs" },
                    sectionTitle = "Link Countable Raw Materials (Auto OUT)",
                    onAddLink = { bal ->
                        val defaultName = bal?.materialName.orEmpty()
                        val defaultUnit = bal?.unit?.ifBlank { "pcs" } ?: "pcs"
                        singleLinks.add(
                            DraftMaterialLinkRow(
                                linkId = nextLinkRowId++,
                                materialName = defaultName,
                                materialUnit = defaultUnit,
                                materialNature = RawMaterialNature.COUNTABLE,
                                qtyPerPieceText = "1",
                                inputUnit = RawMaterialUnitConverter.defaultInputUnit(
                                    defaultUnit,
                                    RawMaterialNature.COUNTABLE
                                )
                            )
                        )
                    },
                    onUpdateLink = { linkIdx, updated ->
                        if (linkIdx in singleLinks.indices) singleLinks[linkIdx] = updated
                    },
                    onRemoveLink = { linkIdx ->
                        if (linkIdx in singleLinks.indices) singleLinks.removeAt(linkIdx)
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inspectorName,
                    onValueChange = { inspectorName = it.take(60) },
                    label = { Text("QC Inspector") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = packBatchNo,
                    onValueChange = { packBatchNo = it.take(60) },
                    label = { Text("Pack Lot / Batch") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("QC & Packing Notes") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (!displayedError.isNullOrBlank()) {
                Text(
                    text = displayedError,
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonRose
                )
            }

            Button(
                onClick = {
                    if (isMultiAddMode) {
                        val parsedList = mutableListOf<QcBatchItemInput>()
                        for (i in draftRows.indices) {
                            val r = draftRows[i]
                            val cleanBrand = ItemCatalogUtils.normalizeBrandType(r.brandType).ifBlank { ItemCatalogUtils.BRANDED }
                            val cleanCust = r.customerName.trim()
                            val cleanItem = ItemCatalogUtils.normalizeItemName(r.itemName)
                            val qcVal = DateKeyUtils.parseNumber(r.qcPassedText)
                            val packVal = if (r.packedText.isBlank()) (qcVal ?: 0.0) else DateKeyUtils.parseNumber(r.packedText)
                            val rejVal = if (r.rejectedText.isBlank()) 0.0 else DateKeyUtils.parseNumber(r.rejectedText)
                            when {
                                cleanBrand == ItemCatalogUtils.BRANDED && cleanCust.isBlank() -> {
                                    validationError = "Item #${i + 1}: Customer Name is required for Branded."
                                    return@Button
                                }
                                cleanItem.isBlank() -> {
                                    validationError = "Item #${i + 1}: Item Name is required."
                                    return@Button
                                }
                                qcVal == null || qcVal <= 0.0 -> {
                                    validationError = "Item #${i + 1}: Enter a valid QC Qty > 0."
                                    return@Button
                                }
                                packVal == null || packVal < 0.0 -> {
                                    validationError = "Item #${i + 1}: Enter a valid Packed Qty >= 0."
                                    return@Button
                                }
                                rejVal == null || rejVal < 0.0 -> {
                                    validationError = "Item #${i + 1}: Enter a valid Rejected Qty >= 0."
                                    return@Button
                                }
                                else -> parsedList.add(
                                    QcBatchItemInput(
                                        customerName = cleanCust,
                                        itemName = cleanItem,
                                        itemSize = r.itemSize.trim(),
                                        brandType = cleanBrand,
                                        qcPassedQty = qcVal,
                                        packedQty = packVal,
                                        rejectedQty = rejVal,
                                        unit = r.unit.trim().ifBlank { "pcs" },
                                        rawMaterialLinks = draftLinksToSpecs(
                                            links = r.materialLinks,
                                            baseQty = qcVal,
                                            expectedNature = RawMaterialNature.COUNTABLE
                                        )
                                    )
                                )
                            }
                        }
                        validationError = null
                        onSaveBatch(dateKey, parsedList, inspectorName, packBatchNo, notes)
                    } else {
                        val qcVal = DateKeyUtils.parseNumber(singleQcText)
                        val packVal = if (singlePackedText.isBlank()) (qcVal ?: 0.0) else DateKeyUtils.parseNumber(singlePackedText)
                        val rejVal = if (singleRejectedText.isBlank()) 0.0 else DateKeyUtils.parseNumber(singleRejectedText)
                        val dispVal = if (singleDispatchedText.isBlank()) 0.0 else DateKeyUtils.parseNumber(singleDispatchedText)
                        val cleanItem = ItemCatalogUtils.normalizeItemName(singleItem)
                        when {
                            singleBrand == ItemCatalogUtils.BRANDED && singleCustomer.isBlank() ->
                                validationError = "Customer Name is required for Branded."
                            cleanItem.isBlank() ->
                                validationError = "Item Name is required."
                            qcVal == null || qcVal <= 0.0 ->
                                validationError = "Enter a valid QC Qty > 0."
                            packVal == null || packVal < 0.0 ->
                                validationError = "Enter a valid Packed Qty >= 0."
                            rejVal == null || rejVal < 0.0 ->
                                validationError = "Enter a valid Rejected Qty >= 0."
                            dispVal == null || dispVal < 0.0 ->
                                validationError = "Enter a valid Dispatched Qty >= 0."
                            dispVal > packVal + 0.001 ->
                                validationError = "Dispatched qty (${DateKeyUtils.formatQty(dispVal)}) cannot exceed packed qty (${DateKeyUtils.formatQty(packVal)}). Adjust Dispatched Qty or increase Packed Qty."
                            else -> {
                                validationError = null
                                val specs = draftLinksToSpecs(
                                    links = singleLinks,
                                    baseQty = qcVal,
                                    expectedNature = RawMaterialNature.COUNTABLE
                                )
                                onSaveSingle(
                                    dateKey,
                                    singleCustomer,
                                    cleanItem,
                                    singleSize,
                                    singleBrand,
                                    qcVal,
                                    packVal,
                                    rejVal,
                                    dispVal.coerceIn(0.0, packVal),
                                    singleUnit.trim().ifBlank { "pcs" },
                                    inspectorName,
                                    packBatchNo,
                                    notes,
                                    specs
                                )
                            }
                        }
                    }
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("save_qc_record_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    if (isMultiAddMode) "Save ${draftRows.size} QC & Pack Item(s)" else "Update QC Record"
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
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

@Composable
fun QcDispatchReadyDialog(
    record: QcRecord,
    onDismiss: () -> Unit,
    onConfirmDispatchedQty: (newDispatchedQty: Double) -> Unit
) {
    var dispatchedText by remember(record) {
        mutableStateOf(
            if (record.dispatchedQty > 0.0) DateKeyUtils.formatQty(record.dispatchedQty) else ""
        )
    }
    var errorText by remember { mutableStateOf<String?>(null) }
    val parsedDispatched = if (dispatchedText.isBlank()) 0.0 else DateKeyUtils.parseNumber(dispatchedText)
    val previewRemaining = ((record.packedQty) - (parsedDispatched ?: record.dispatchedQty)).coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CosmicNavySurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocalShipping,
                    contentDescription = null,
                    tint = PrestigeGold
                )
                Text(
                    text = "Update QC Ready Dispatch",
                    color = TextIcePrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${record.itemName} • Packed: ${DateKeyUtils.formatQty(record.packedQty)} ${record.unit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonCyan
                )
                OutlinedTextField(
                    value = dispatchedText,
                    onValueChange = { dispatchedText = it.take(12); errorText = null },
                    label = { Text("Total Dispatched / Issued Qty (${record.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qc_dispatched_qty_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            dispatchedText = DateKeyUtils.formatQty(record.packedQty)
                            errorText = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("All Out")
                    }
                    OutlinedButton(
                        onClick = {
                            dispatchedText = "0"
                            errorText = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Reset 0")
                    }
                }
                Text(
                    text = "Remaining QC Ready: ${DateKeyUtils.formatQty(previewRemaining)} ${record.unit}",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = JetBrainsMonoFamily,
                    color = NeonEmerald
                )
                if (!errorText.isNullOrBlank()) {
                    Text(text = errorText.orEmpty(), style = MaterialTheme.typography.bodySmall, color = NeonRose)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = if (dispatchedText.isBlank()) 0.0 else DateKeyUtils.parseNumber(dispatchedText)
                    when {
                        value == null || value < 0.0 ->
                            errorText = "Enter a valid quantity >= 0."
                        value > record.packedQty + 0.001 ->
                            errorText = "Cannot exceed packed qty (${DateKeyUtils.formatQty(record.packedQty)})."
                        else -> onConfirmDispatchedQty(value.coerceIn(0.0, record.packedQty))
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_qc_dispatch_btn")
            ) {
                Text("Update Ready")
            }
        }
    )
}
