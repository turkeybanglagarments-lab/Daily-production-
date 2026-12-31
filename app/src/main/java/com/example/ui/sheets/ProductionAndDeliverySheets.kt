package com.example.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Sync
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
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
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
import com.example.data.model.CourierChargePayer
import com.example.data.model.CustomerItemPreset
import com.example.data.model.CustomerProductionDueSummary
import com.example.data.model.CustomerProfile
import com.example.data.model.CustomerSuggestionLookup
import com.example.data.model.DailyProductionBatchItemInput
import com.example.data.model.DailyProductionConsumption
import com.example.data.model.DailyProductionLog
import com.example.data.model.DailyProductionPoolCalculator
import com.example.data.model.DailyProductionPoolSummary
import com.example.data.model.DateKeyUtils
import com.example.data.model.Dec2026ProductionRawMaterialSync
import com.example.data.model.Dec2026SyncOverview
import com.example.data.model.DeliveryLineItem
import com.example.data.model.DeliveryMedia
import com.example.data.model.DeliveryPaymentTerm
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.ExcessProductionCarryoverCalculator
import com.example.data.model.ItemCatalogSuggestionBuilder
import com.example.data.model.ItemCatalogUtils
import com.example.data.model.PaymentChannels
import com.example.data.model.MultiCustomerProductionGroupInput
import com.example.data.model.ProductionBatch
import com.example.data.model.ProductionLineItem
import com.example.data.model.ProductionPriceCalculator
import com.example.data.model.ProductionQcLineInput
import com.example.data.model.ProductionQcSyncHelper
import com.example.data.model.ProductionRunEntry
import com.example.data.model.ProductionStatus
import com.example.data.model.QcRecord
import com.example.data.model.RawMaterialBalanceSummary
import com.example.data.model.RawMaterialLinkSpec
import com.example.data.model.RawMaterialNature
import com.example.data.model.RawMaterialUnitConverter
import com.example.data.model.RegularPriceItem
import com.example.data.model.SavedItem
import com.example.ui.components.BarcodeQrScannerDialog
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

private val COURIER_PRESETS = listOf(
    "Sundarban",
    "SA Paribahan",
    "Steadfast",
    "Pathao",
    "RedX",
    "Karatoa"
)

data class ProductionDeliveryDraft(
    val dispatchDateKey: String,
    val dispatchedQty: Double,
    val dispatchedItems: List<DeliveryLineItem>,
    val targetDeliveryId: String?,
    val customerName: String,
    val customerPhone: String,
    val deliveryAddress: String,
    val deliveryMedia: DeliveryMedia,
    val driverName: String,
    val vehicleNote: String,
    val courierName: String,
    val courierBranch: String,
    val courierSlipNo: String,
    val companyChallanNo: String = "",
    val conditionEnabled: Boolean,
    val conditionAmount: Double,
    val conditionReceived: Boolean,
    val conditionReceivedDate: String,
    val deliveryAmount: Double,
    val codAmount: Double,
    val deliveryFee: Double,
    val courierChargePayer: CourierChargePayer,
    val paymentTerm: com.example.data.model.DeliveryPaymentTerm = com.example.data.model.DeliveryPaymentTerm.COD,
    val paidAmount: Double = 0.0,
    val dueAmount: Double = 0.0,
    val paymentMethod: String = "",
    val collectedBy: String = "",
    val chequeNumber: String = "",
    val chequePersonName: String = "",
    val notes: String
)

@Composable
private fun ExtraProductComposerPanel(
    customerName: String,
    savedItems: List<SavedItem>,
    customerItemPresets: List<CustomerItemPreset>,
    allRegularPrices: List<RegularPriceItem>,
    defaultUnit: String = "pcs",
    qtyLabel: String = "Qty *",
    confirmLabel: String = "Add Extra Product",
    onCancel: () -> Unit,
    onAdd: (
        itemName: String,
        itemSize: String,
        brandType: String,
        qty: Double,
        unit: String,
        unitPrice: Double,
        gift: Boolean
    ) -> Unit
) {
    var nameText by remember { mutableStateOf("") }
    var sizeText by remember { mutableStateOf("") }
    var brandType by remember { mutableStateOf(ItemCatalogUtils.BRANDED) }
    var qtyText by remember { mutableStateOf("1") }
    var unitText by remember { mutableStateOf(defaultUnit.ifBlank { "pcs" }) }
    var priceText by remember { mutableStateOf("0") }
    var isGift by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val custSuggestions = remember(customerItemPresets, customerName, nameText) {
        ItemCatalogSuggestionBuilder.buildCustomerSuggestions(
            customerItemPresets = customerItemPresets,
            customerName = customerName,
            customerPhone = "",
            query = nameText
        ).take(5)
    }
    val catalogSuggestions = remember(allRegularPrices, savedItems, nameText, brandType) {
        ItemCatalogSuggestionBuilder.buildBrandedCatalogSuggestions(
            regularPrices = allRegularPrices,
            savedItems = savedItems,
            selectedBrandFilter = "",
            query = nameText
        ).take(6)
    }

    val parsedQty = (DateKeyUtils.parseNumber(qtyText) ?: 0.0).coerceAtLeast(0.0)
    val parsedPrice = if (isGift) 0.0 else (DateKeyUtils.parseNumber(priceText) ?: 0.0).coerceAtLeast(0.0)
    val lineTotal = parsedQty * parsedPrice

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = NeonCyan.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("extra_product_composer_panel")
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
                    text = "Add Extra Product",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan
                )
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.testTag("extra_product_cancel_icon")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Cancel extra product"
                    )
                }
            }

            OutlinedTextField(
                value = nameText,
                onValueChange = { nameText = it.take(100); errorMsg = null },
                label = { Text("Extra Product Name *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("extra_product_name_input")
            )

            if (custSuggestions.isNotEmpty() || catalogSuggestions.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    (custSuggestions + catalogSuggestions)
                        .distinctBy { it.itemName.trim().lowercase() }
                        .take(8)
                        .forEach { sugg ->
                            FilterChip(
                                selected = nameText.equals(sugg.itemName, ignoreCase = true),
                                onClick = {
                                    nameText = sugg.itemName
                                    unitText = sugg.unit.ifBlank { "pcs" }
                                    priceText = DateKeyUtils.formatQty(sugg.unitPrice)
                                    if (sugg.brandType.isNotBlank()) brandType = sugg.brandType
                                    if (sugg.itemSize.isNotBlank()) sizeText = sugg.itemSize
                                    errorMsg = null
                                },
                                label = {
                                    val pTxt = if (sugg.unitPrice > 0.0) " • ${DateKeyUtils.formatCurrency(sugg.unitPrice)}" else ""
                                    Text("${sugg.itemName}$pTxt")
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it; errorMsg = null },
                    label = { Text(qtyLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("extra_product_qty_input")
                )
                OutlinedTextField(
                    value = unitText,
                    onValueChange = { unitText = it.take(20) },
                    label = { Text("Unit") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.75f)
                        .testTag("extra_product_unit_input")
                )
                OutlinedTextField(
                    value = if (isGift) "0" else priceText,
                    onValueChange = { if (!isGift) priceText = it; errorMsg = null },
                    enabled = !isGift,
                    label = { Text("Price (৳)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("extra_product_price_input")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = isGift,
                    onClick = { isGift = !isGift },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.CardGiftcard,
                            contentDescription = "Mark extra product as gift",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(if (isGift) "Gift (৳0)" else "Gift?") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PrestigeGold.copy(alpha = 0.22f),
                        selectedLabelColor = PrestigeGold,
                        selectedLeadingIconColor = PrestigeGold
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("extra_product_gift_chip")
                )
                Text(
                    text = if (isGift) "Total: ৳0 (Gift)" else "Total: ${DateKeyUtils.formatCurrency(lineTotal)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    color = if (isGift) PrestigeGold else NeonEmerald
                )
            }

            if (!errorMsg.isNullOrBlank()) {
                Text(
                    text = errorMsg!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onCancel) {
                    Text("Cancel")
                }
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                    onClick = {
                        val q = DateKeyUtils.parseNumber(qtyText)
                        val p = if (isGift) 0.0 else DateKeyUtils.parseNumber(priceText)
                        when {
                            nameText.isBlank() -> errorMsg = "Enter extra product name."
                            q == null || q <= 0.0 -> errorMsg = "Quantity must be greater than 0."
                            p == null || p < 0.0 -> errorMsg = "Price cannot be negative."
                            else -> onAdd(
                                nameText.trim(),
                                sizeText.trim(),
                                brandType,
                                q,
                                unitText.trim().ifBlank { "pcs" },
                                p,
                                isGift
                            )
                        }
                    },
                    modifier = Modifier.testTag("extra_product_confirm_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(confirmLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductionEditorSheet(
    existingBatch: ProductionBatch?,
    existingDeliveries: List<DeliveryRecord> = emptyList(),
    orderRemainingDue: Double? = null,
    savedCustomers: List<CustomerProfile> = emptyList(),
    allCustomerProfiles: List<CustomerProfile> = savedCustomers,
    activeDateKey: String = DateKeyUtils.todayKey(),
    prevDueSummary: CustomerProductionDueSummary? = null,
    savedItems: List<SavedItem> = emptyList(),
    customerItemPresets: List<CustomerItemPreset> = emptyList(),
    allRegularPrices: List<RegularPriceItem> = emptyList(),
    dailyProductionPools: List<DailyProductionPoolSummary> = emptyList(),
    rawMaterialBalances: List<RawMaterialBalanceSummary> = emptyList(),
    historicalDailyProductions: List<DailyProductionLog> = emptyList(),
    historicalQcRecords: List<QcRecord> = emptyList(),
    defaultDateKey: String,
    initialMultiCustomerMode: Boolean = false,
    isSaving: Boolean,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onOpenLogRun: (() -> Unit)? = null,
    onSaveMultiCustomer: (
        dateKey: String,
        groups: List<MultiCustomerProductionGroupInput>
    ) -> Unit = { _, _ -> },
    onSave: (
        dateKey: String,
        productName: String,
        batchCode: String,
        targetQty: Double,
        producedQty: Double,
        unit: String,
        unitPrice: Double,
        shiftOrLine: String,
        supervisor: String,
        rawMaterialNotes: String,
        status: ProductionStatus,
        items: List<ProductionLineItem>,
        customerName: String,
        dailyProdConsumptions: List<DailyProductionConsumption>,
        rawMaterialLinks: List<RawMaterialLinkSpec>,
        qcLines: List<ProductionQcLineInput>
    ) -> Unit,
    onSubmitToDelivery: (
        dateKey: String,
        productName: String,
        batchCode: String,
        targetQty: Double,
        producedQty: Double,
        unit: String,
        unitPrice: Double,
        shiftOrLine: String,
        supervisor: String,
        rawMaterialNotes: String,
        items: List<ProductionLineItem>,
        customerName: String,
        dailyProdConsumptions: List<DailyProductionConsumption>,
        deliveryDraft: ProductionDeliveryDraft?,
        rawMaterialLinks: List<RawMaterialLinkSpec>,
        qcLines: List<ProductionQcLineInput>
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )
    var isMultiCustomerMode by remember(existingBatch?.id, initialMultiCustomerMode) {
        mutableStateOf(existingBatch == null && initialMultiCustomerMode)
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
                Text(
                    text = when {
                        existingBatch == null && isMultiCustomerMode -> "Multi-Customer Production & QC"
                        existingBatch == null -> "New Production & QC Batch"
                        existingBatch.isLinkedToOrder -> "Order Production & QC"
                        else -> "Edit Production & QC Batch"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_production_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close production editor"
                    )
                }
            }

            if (existingBatch == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !isMultiCustomerMode,
                        onClick = { isMultiCustomerMode = false },
                        label = { Text("Single Customer Batch") },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("prod_mode_single_chip")
                    )
                    FilterChip(
                        selected = isMultiCustomerMode,
                        onClick = { isMultiCustomerMode = true },
                        label = { Text("Multi-Customer (Same Date)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyberPurple.copy(alpha = 0.24f),
                            selectedLabelColor = CyberPurple
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("prod_mode_multi_cust_chip")
                    )
                }
            }

            if (existingBatch == null && isMultiCustomerMode) {
                MultiCustomerProductionSection(
                    defaultDateKey = defaultDateKey,
                    allCustomerProfiles = allCustomerProfiles,
                    savedItems = savedItems,
                    customerItemPresets = customerItemPresets,
                    allRegularPrices = allRegularPrices,
                    dailyProductionPools = dailyProductionPools,
                    rawMaterialBalances = rawMaterialBalances,
                    historicalQcRecords = historicalQcRecords,
                    isSaving = isSaving,
                    externalError = saveError,
                    onCancel = onDismiss,
                    onSaveAll = onSaveMultiCustomer
                )
            } else {
                SingleProductionBatchEditorBody(
                    existingBatch = existingBatch,
                    existingDeliveries = existingDeliveries,
                    orderRemainingDue = orderRemainingDue,
                    savedCustomers = savedCustomers,
                    allCustomerProfiles = allCustomerProfiles,
                    activeDateKey = activeDateKey,
                    prevDueSummary = prevDueSummary,
                    savedItems = savedItems,
                    customerItemPresets = customerItemPresets,
                    allRegularPrices = allRegularPrices,
                    dailyProductionPools = dailyProductionPools,
                    rawMaterialBalances = rawMaterialBalances,
                    historicalDailyProductions = historicalDailyProductions,
                    historicalQcRecords = historicalQcRecords,
                    defaultDateKey = defaultDateKey,
                    isSaving = isSaving,
                    saveError = saveError,
                    onDismiss = onDismiss,
                    onOpenLogRun = onOpenLogRun,
                    onSave = onSave,
                    onSubmitToDelivery = onSubmitToDelivery
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SingleProductionBatchEditorBody(
    existingBatch: ProductionBatch?,
    existingDeliveries: List<DeliveryRecord>,
    orderRemainingDue: Double?,
    savedCustomers: List<CustomerProfile>,
    allCustomerProfiles: List<CustomerProfile>,
    activeDateKey: String,
    prevDueSummary: CustomerProductionDueSummary?,
    savedItems: List<SavedItem>,
    customerItemPresets: List<CustomerItemPreset>,
    allRegularPrices: List<RegularPriceItem>,
    dailyProductionPools: List<DailyProductionPoolSummary>,
    rawMaterialBalances: List<RawMaterialBalanceSummary>,
    historicalDailyProductions: List<DailyProductionLog>,
    historicalQcRecords: List<QcRecord>,
    defaultDateKey: String,
    isSaving: Boolean,
    saveError: String?,
    onDismiss: () -> Unit,
    onOpenLogRun: (() -> Unit)?,
    onSave: (
        dateKey: String,
        productName: String,
        batchCode: String,
        targetQty: Double,
        producedQty: Double,
        unit: String,
        unitPrice: Double,
        shiftOrLine: String,
        supervisor: String,
        rawMaterialNotes: String,
        status: ProductionStatus,
        items: List<ProductionLineItem>,
        customerName: String,
        dailyProdConsumptions: List<DailyProductionConsumption>,
        rawMaterialLinks: List<RawMaterialLinkSpec>,
        qcLines: List<ProductionQcLineInput>
    ) -> Unit,
    onSubmitToDelivery: (
        dateKey: String,
        productName: String,
        batchCode: String,
        targetQty: Double,
        producedQty: Double,
        unit: String,
        unitPrice: Double,
        shiftOrLine: String,
        supervisor: String,
        rawMaterialNotes: String,
        items: List<ProductionLineItem>,
        customerName: String,
        dailyProdConsumptions: List<DailyProductionConsumption>,
        deliveryDraft: ProductionDeliveryDraft?,
        rawMaterialLinks: List<RawMaterialLinkSpec>,
        qcLines: List<ProductionQcLineInput>
    ) -> Unit
) {
    var dateKey by remember(existingBatch, defaultDateKey) {
        mutableStateOf(existingBatch?.dateKey ?: defaultDateKey)
    }
    var batchCustomerName by remember(existingBatch) {
        mutableStateOf(existingBatch?.customerName ?: "")
    }
    var productName by remember(existingBatch) { mutableStateOf(existingBatch?.productName ?: "") }
    var batchCode by remember(existingBatch) { mutableStateOf(existingBatch?.batchCode ?: "") }
    var targetQtyText by remember(existingBatch) {
        mutableStateOf(existingBatch?.let { DateKeyUtils.formatQty(it.targetQty) } ?: "50")
    }
    var producedQtyText by remember(existingBatch) {
        mutableStateOf(existingBatch?.let { DateKeyUtils.formatQty(it.producedQty) } ?: "0")
    }
    var prevDueQtyText by remember(existingBatch, prevDueSummary) {
        mutableStateOf(DateKeyUtils.formatQty(prevDueSummary?.matchingItemPrevDueQty ?: 0.0))
    }
    var unit by remember(existingBatch) { mutableStateOf(existingBatch?.unit ?: "pcs") }
    var unitPriceText by remember(existingBatch) {
        mutableStateOf(
            existingBatch?.let {
                val derivedPrice = when {
                    it.unitPrice > 0.0 -> it.unitPrice
                    it.orderTotalAmount > 0.0 && it.targetQty > 0.0 -> it.orderTotalAmount / it.targetQty
                    else -> 0.0
                }
                if (derivedPrice > 0.0) DateKeyUtils.formatQty(derivedPrice) else "0"
            } ?: "0"
        )
    }
    var shiftOrLine by remember(existingBatch) { mutableStateOf(existingBatch?.shiftOrLine ?: "") }
    var supervisor by remember(existingBatch) { mutableStateOf(existingBatch?.supervisor ?: "") }
    var rawMaterialNotes by remember(existingBatch) { mutableStateOf(existingBatch?.rawMaterialNotes ?: "") }
    var status by remember(existingBatch) { mutableStateOf(existingBatch?.productionStatus ?: ProductionStatus.PLANNED) }

    val lineItems = remember(existingBatch) {
        mutableStateListOf<ProductionLineItem>().apply {
            existingBatch?.items?.let { addAll(it) }
        }
    }
    val itemProducedTexts = remember(existingBatch) {
        mutableStateListOf<String>().apply {
            existingBatch?.items?.forEach { line ->
                add(DateKeyUtils.formatQty(line.producedQty))
            }
        }
    }
    // Linked QC state (side-by-side QC Qty + Countable QC raw materials)
    val linkedQcRecords = remember(existingBatch?.id, historicalQcRecords) {
        if (existingBatch != null) {
            ProductionQcSyncHelper.findLinkedQcRecordsForBatch(existingBatch, historicalQcRecords)
        } else emptyList()
    }
    val linkedQcByIndex = remember(existingBatch?.id, linkedQcRecords) {
        val bId = existingBatch?.id.orEmpty()
        linkedQcRecords.mapNotNull { rec ->
            ProductionQcSyncHelper.extractLineIndex(rec.id, bId)?.let { idx -> idx to rec }
        }.toMap()
    }
    var singleQcQtyText by remember(existingBatch?.id, linkedQcRecords) {
        val initQty = if (existingBatch != null && existingBatch.items.isEmpty()) {
            (linkedQcByIndex[0] ?: linkedQcRecords.firstOrNull())?.qcPassedQty
        } else null
        mutableStateOf(initQty?.takeIf { it > 0.0 }?.let { DateKeyUtils.formatQty(it) } ?: "")
    }
    var nextQcMatLinkId by remember(existingBatch?.id) { mutableStateOf(5000L) }
    val singleQcMaterialLinks = remember(existingBatch?.id, linkedQcRecords) {
        mutableStateListOf<DraftMaterialLinkRow>().apply {
            if (existingBatch != null && existingBatch.items.isEmpty()) {
                val initSpecs = (linkedQcByIndex[0] ?: linkedQcRecords.firstOrNull())?.rawMaterialLinks.orEmpty()
                if (initSpecs.isNotEmpty()) {
                    val (rows, nextId) = specsToDraftLinks(initSpecs, 5000L)
                    addAll(rows)
                    nextQcMatLinkId = nextId
                }
            }
        }
    }
    var singleQcLinksManuallyEdited by remember(existingBatch?.id, linkedQcRecords) {
        val hasSaved = (linkedQcByIndex[0] ?: linkedQcRecords.firstOrNull())?.rawMaterialLinks?.isNotEmpty() == true
        mutableStateOf(hasSaved)
    }
    var expandSingleQcLinks by remember(existingBatch?.id) { mutableStateOf(false) }

    val itemQcTexts = remember(existingBatch?.id, linkedQcRecords) {
        mutableStateListOf<String>().apply {
            existingBatch?.items?.forEachIndexed { idx, line ->
                val matched = linkedQcByIndex[idx] ?: linkedQcRecords.firstOrNull {
                    ItemCatalogUtils.normalizeItemName(it.itemName).equals(
                        ItemCatalogUtils.normalizeItemName(line.itemName),
                        ignoreCase = true
                    )
                }
                add(matched?.qcPassedQty?.takeIf { it > 0.0 }?.let { DateKeyUtils.formatQty(it) } ?: "")
            }
        }
    }
    val itemQcLinksMap = remember(existingBatch?.id, linkedQcRecords) {
        mutableStateMapOf<Int, List<DraftMaterialLinkRow>>().apply {
            existingBatch?.items?.forEachIndexed { idx, line ->
                val matched = linkedQcByIndex[idx] ?: linkedQcRecords.firstOrNull {
                    ItemCatalogUtils.normalizeItemName(it.itemName).equals(
                        ItemCatalogUtils.normalizeItemName(line.itemName),
                        ignoreCase = true
                    )
                }
                val specs = matched?.rawMaterialLinks.orEmpty().ifEmpty {
                    ProductionQcSyncHelper.resolveCountableQcLinksForItem(
                        itemName = line.itemName,
                        historicalQcRecords = historicalQcRecords,
                        savedItems = savedItems
                    )
                }
                if (specs.isNotEmpty()) {
                    val (rows, _) = specsToDraftLinks(specs, (idx + 1) * 1000L)
                    put(idx, rows)
                }
            }
        }
    }
    var expandedLineQcIdx by remember(existingBatch?.id) { mutableStateOf<Int?>(null) }

    val countableBalances = remember(rawMaterialBalances) {
        rawMaterialBalances.filter { it.materialNature == RawMaterialNature.COUNTABLE }
    }

    var pickerTargetItemIdx by remember { mutableStateOf<Int?>(null) }
    var showAddExtraInProd by remember(existingBatch?.id) { mutableStateOf(false) }
    var suppressAutoPickerOnTap by remember(existingBatch) { mutableStateOf(false) }
    val pendingDailyConsumptions = remember(existingBatch) {
        mutableStateMapOf<String, DailyProductionConsumption>()
    }
    val isDec26Date = Dec2026ProductionRawMaterialSync.isDecember2026DateKey(
        DateKeyUtils.normalizeDateKey(dateKey) ?: dateKey
    )
    var nextProdMatLinkId by remember(existingBatch) { mutableStateOf(1L) }
    val batchRawMaterialLinks = remember(existingBatch) {
        mutableStateListOf<DraftMaterialLinkRow>().apply {
            val initialSpecs = existingBatch?.rawMaterialLinks.orEmpty()
            if (initialSpecs.isNotEmpty()) {
                val (rows, nextId) = specsToDraftLinks(initialSpecs, 1L)
                addAll(rows)
                nextProdMatLinkId = nextId
            }
        }
    }
    var batchRawLinksManuallyEdited by remember(existingBatch) {
        mutableStateOf(existingBatch?.rawMaterialLinks?.isNotEmpty() == true)
    }
    var expandBatchRawLinks by remember(existingBatch) { mutableStateOf(false) }
    var expandedLineMatIdx by remember(existingBatch) { mutableStateOf<Int?>(null) }
    val savedItemsByLower = remember(savedItems) {
        savedItems.associateBy { ItemCatalogUtils.normalizeItemName(it.name).lowercase() }
    }
    val histRecipesByLower = remember(historicalDailyProductions, historicalQcRecords) {
        Dec2026ProductionRawMaterialSync.buildHistoricalRecipeIndex(
            dailyProductions = historicalDailyProductions,
            qcRecords = historicalQcRecords
        )
    }
    LaunchedEffect(isDec26Date, productName, lineItems.size, batchRawLinksManuallyEdited) {
        if (isDec26Date && lineItems.isEmpty() && !batchRawLinksManuallyEdited && productName.isNotBlank()) {
            val resolved = Dec2026ProductionRawMaterialSync.resolveLinksForItem(
                itemName = productName,
                savedItemsByLower = savedItemsByLower,
                historicalRecipesByLower = histRecipesByLower
            )
            if (resolved.isNotEmpty()) {
                val (rows, nextId) = specsToDraftLinks(resolved, nextProdMatLinkId)
                batchRawMaterialLinks.clear()
                batchRawMaterialLinks.addAll(rows)
                nextProdMatLinkId = nextId
            }
        }
    }
    LaunchedEffect(productName, lineItems.size, singleQcLinksManuallyEdited) {
        if (lineItems.isEmpty() && !singleQcLinksManuallyEdited && productName.isNotBlank()) {
            val resolvedCountable = ProductionQcSyncHelper.resolveCountableQcLinksForItem(
                itemName = productName,
                historicalQcRecords = historicalQcRecords,
                savedItems = savedItems
            )
            if (resolvedCountable.isNotEmpty()) {
                val (rows, nextId) = specsToDraftLinks(resolvedCountable, nextQcMatLinkId)
                singleQcMaterialLinks.clear()
                singleQcMaterialLinks.addAll(rows)
                nextQcMatLinkId = nextId
            }
        }
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var suppressProdSuggestionsForName by remember(existingBatch) {
        mutableStateOf(existingBatch?.productName?.takeIf { it.isNotBlank() })
    }
    var prodBrandFilter by remember { mutableStateOf("") }
    var showProdItemPicker by remember { mutableStateOf(false) }
    val prodNameInteraction = remember { MutableInteractionSource() }
    LaunchedEffect(prodNameInteraction, lineItems.isEmpty()) {
        if (lineItems.isEmpty()) {
            prodNameInteraction.interactions.collect { interaction ->
                if (interaction is PressInteraction.Release) {
                    showProdItemPicker = true
                    suppressProdSuggestionsForName = null
                }
            }
        }
    }
    val prodCustomerSuggestions = remember(customerItemPresets, batchCustomerName, productName) {
        ItemCatalogSuggestionBuilder.buildCustomerSuggestions(
            customerItemPresets = customerItemPresets,
            customerName = batchCustomerName,
            customerPhone = "",
            query = productName
        )
    }
    val prodCatalogSuggestions = remember(allRegularPrices, savedItems, prodBrandFilter, productName) {
        ItemCatalogSuggestionBuilder.buildBrandedCatalogSuggestions(
            regularPrices = allRegularPrices,
            savedItems = savedItems,
            selectedBrandFilter = prodBrandFilter,
            query = productName
        )
    }
    val allCustomerNameOptions = remember(savedCustomers, dailyProductionPools) {
        (savedCustomers.map { it.name.trim() } +
            dailyProductionPools.filter { !it.isNonBranded && it.customerName.isNotBlank() }.map { it.customerName })
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    val displayedError = validationError?.takeIf { it.isNotBlank() } ?: saveError?.takeIf { it.isNotBlank() }

    val parsedTarget = DateKeyUtils.parseNumber(targetQtyText) ?: (existingBatch?.targetQty ?: 0.0)
    val parsedUnitPrice = DateKeyUtils.parseNumber(unitPriceText) ?: 0.0
    val parsedPrevDueQty = (DateKeyUtils.parseNumber(prevDueQtyText) ?: 0.0).coerceAtLeast(0.0)
    val effectiveLineItems = if (lineItems.isNotEmpty()) {
        lineItems.mapIndexed { idx, line ->
            val q = DateKeyUtils.parseNumber(itemProducedTexts.getOrNull(idx) ?: "")?.coerceAtLeast(0.0) ?: 0.0
            line.copy(producedQty = q)
        }
    } else {
        emptyList()
    }
    val effectiveProducedQty = if (effectiveLineItems.isNotEmpty()) {
        effectiveLineItems.sumOf { it.producedQty }
    } else {
        (DateKeyUtils.parseNumber(producedQtyText) ?: 0.0).coerceAtLeast(0.0)
    }

    val previewBatch = (existingBatch ?: ProductionBatch()).copy(
        targetQty = parsedTarget.coerceAtLeast(0.01),
        producedQty = effectiveProducedQty,
        unitPrice = parsedUnitPrice,
        items = effectiveLineItems
    )
    val priceBreakdown = ProductionPriceCalculator.calculate(previewBatch, effectiveProducedQty, effectiveLineItems)
    val newOrderTargetPrice = if (effectiveLineItems.isNotEmpty()) {
        effectiveLineItems.sumOf { it.targetQty * it.unitPrice }.let {
            if (it > 0.0) it else (existingBatch?.orderTotalAmount ?: 0.0)
        }
    } else {
        (parsedTarget * parsedUnitPrice).let {
            if (it > 0.0) it else (existingBatch?.orderTotalAmount ?: 0.0)
        }
    }
    val prevDuePrice = if (prevDueSummary != null && kotlin.math.abs(parsedPrevDueQty - prevDueSummary.matchingItemPrevDueQty) < 0.001 && prevDueSummary.matchingItemPrevDuePrice > 0.0) {
        prevDueSummary.matchingItemPrevDuePrice
    } else {
        parsedPrevDueQty * parsedUnitPrice
    }
    val combinedTotalTargetQty = (parsedTarget.coerceAtLeast(0.0) + parsedPrevDueQty)
    val combinedTotalTargetPrice = newOrderTargetPrice + prevDuePrice

    // Inline Delivery Option state (inside Order Production Details)
    val sortedDispatches = remember(existingDeliveries) {
        existingDeliveries.sortedWith(
            compareBy<DeliveryRecord> { it.dispatchNumber }
                .thenBy { it.dateKey }
                .thenBy { it.id }
        )
    }
    var enableDeliveryOption by remember(existingBatch?.id) { mutableStateOf(false) }
    var selectedTargetDeliveryId by remember(existingBatch?.id) { mutableStateOf<String?>(null) }
    val selectedExistingDeliv = sortedDispatches.firstOrNull { it.id == selectedTargetDeliveryId }
    val nextDispatchNumber = (sortedDispatches.maxOfOrNull { it.dispatchNumber } ?: sortedDispatches.size) + 1
    var dispatchDateKey by remember(existingBatch?.id, selectedTargetDeliveryId, dateKey, defaultDateKey) {
        mutableStateOf(
            selectedExistingDeliv?.dateKey?.ifBlank { null }
                ?: DateKeyUtils.normalizeDateKey(dateKey)
                ?: DateKeyUtils.normalizeDateKey(defaultDateKey)
                ?: activeDateKey
        )
    }
    var showDispatchDatePicker by remember { mutableStateOf(false) }

    val dispatchItemQtyTexts = remember(existingBatch?.id, selectedTargetDeliveryId) {
        mutableStateListOf<String>().apply {
            val baseItems = existingBatch?.items.orEmpty()
            if (selectedExistingDeliv != null && selectedExistingDeliv.items.isNotEmpty()) {
                val byName = selectedExistingDeliv.items.associateBy { it.itemName.trim().lowercase() }
                baseItems.forEachIndexed { idx, line ->
                    val prev = byName[line.itemName.trim().lowercase()] ?: selectedExistingDeliv.items.getOrNull(idx)
                    add(DateKeyUtils.formatQty(prev?.qty ?: 0.0))
                }
            } else {
                baseItems.forEach { line ->
                    val initial = when {
                        line.readyToDeliverQty > 0.0 -> line.readyToDeliverQty
                        line.remainingToProduceQty > 0.0 -> line.remainingToProduceQty
                        else -> 0.0
                    }
                    add(DateKeyUtils.formatQty(initial))
                }
            }
        }
    }
    val dispatchItemGiftFlags = remember(existingBatch?.id, selectedTargetDeliveryId) {
        mutableStateListOf<Boolean>().apply {
            val baseItems = existingBatch?.items.orEmpty()
            if (selectedExistingDeliv != null && selectedExistingDeliv.items.isNotEmpty()) {
                val byName = selectedExistingDeliv.items.associateBy { it.itemName.trim().lowercase() }
                baseItems.forEachIndexed { idx, line ->
                    val prev = byName[line.itemName.trim().lowercase()] ?: selectedExistingDeliv.items.getOrNull(idx)
                    add(prev?.gift ?: line.gift)
                }
            } else {
                baseItems.forEach { line -> add(line.gift) }
            }
        }
    }
    var singleDispatchText by remember(existingBatch?.id, selectedTargetDeliveryId) {
        val initial = if (selectedExistingDeliv != null) {
            selectedExistingDeliv.totalDispatchedQty.takeIf { it > 0.0 } ?: (existingBatch?.producedQty ?: 0.0)
        } else if (existingBatch != null) {
            when {
                existingBatch.readyToDeliverQty > 0.0 -> existingBatch.readyToDeliverQty
                (existingBatch.targetQty - existingBatch.deliveredQty) > 0.0 ->
                    (existingBatch.targetQty - existingBatch.deliveredQty).coerceAtLeast(0.0)
                else -> existingBatch.targetQty
            }
        } else {
            0.0
        }
        mutableStateOf(DateKeyUtils.formatQty(initial))
    }
    var singleDispatchIsGift by remember(existingBatch?.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.hasGiftItem == true)
    }

    val dispatchLineItems = if (effectiveLineItems.isNotEmpty()) {
        effectiveLineItems.mapIndexed { idx, line ->
            val q = DateKeyUtils.parseNumber(dispatchItemQtyTexts.getOrNull(idx) ?: "")?.coerceAtLeast(0.0) ?: 0.0
            val isGift = dispatchItemGiftFlags.getOrNull(idx) ?: line.gift
            DeliveryLineItem(
                itemName = line.itemName,
                itemSize = line.itemSize,
                brandType = line.brandType,
                qty = q,
                unit = line.unit,
                unitPrice = if (isGift) 0.0 else line.unitPrice,
                gift = isGift
            )
        }
    } else if (singleDispatchIsGift) {
        val singleQ = (DateKeyUtils.parseNumber(singleDispatchText) ?: 0.0).coerceAtLeast(0.0)
        listOf(
            DeliveryLineItem(
                itemName = productName.ifBlank { existingBatch?.productName ?: "Gift Item" },
                qty = singleQ,
                unit = unit.ifBlank { "pcs" },
                unitPrice = 0.0,
                gift = true
            )
        )
    } else emptyList()

    val currentDispatchTotal = if (dispatchLineItems.isNotEmpty()) {
        dispatchLineItems.sumOf { it.qty }
    } else {
        (DateKeyUtils.parseNumber(singleDispatchText) ?: 0.0).coerceAtLeast(0.0)
    }

    val priorDeliveredValue = sortedDispatches
        .filter { it.id != selectedTargetDeliveryId }
        .sumOf { it.effectiveDeliveryAmount }
    val dispatchBreakdown = ProductionPriceCalculator.calculateDispatch(
        batch = previewBatch,
        dispatchQty = currentDispatchTotal,
        dispatchItems = dispatchLineItems,
        alreadyDeliveredValue = priorDeliveredValue,
        orderRemainingDue = orderRemainingDue
    )

    var delivCustomerName by remember(existingBatch?.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.customerName?.ifBlank { existingBatch?.customerName.orEmpty() } ?: existingBatch?.customerName.orEmpty())
    }
    var delivCustomerPhone by remember(existingBatch?.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.customerPhone?.ifBlank { existingBatch?.customerPhone.orEmpty() } ?: existingBatch?.customerPhone.orEmpty())
    }
    var delivAddress by remember(existingBatch?.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.deliveryAddress?.ifBlank { existingBatch?.deliveryAddress.orEmpty() } ?: existingBatch?.deliveryAddress.orEmpty())
    }
    var delivCustomerPickerExpanded by remember { mutableStateOf(false) }
    var deliveryMedia by remember(existingBatch?.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.mediaType ?: DeliveryMedia.RIDER)
    }
    var conditionEnabled by remember(existingBatch?.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.conditionEnabled ?: false)
    }
    var companyChallanNo by remember(existingBatch?.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.companyChallanNo.orEmpty())
    }
    var deliveryNotes by remember(existingBatch?.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.notes ?: existingBatch?.rawMaterialNotes.orEmpty())
    }

    fun syncDispatchQtysFromLiveProduced() {
        if (selectedTargetDeliveryId != null || existingBatch == null) return
        if (effectiveLineItems.isNotEmpty()) {
            effectiveLineItems.forEachIndexed { idx, line ->
                val readyNow = (line.producedQty - line.deliveredQty).coerceAtLeast(0.0)
                val fallbackQty = if (readyNow > 0.0) readyNow else line.remainingToProduceQty
                if (idx < dispatchItemQtyTexts.size) {
                    dispatchItemQtyTexts[idx] = DateKeyUtils.formatQty(fallbackQty)
                }
            }
        } else {
            val readyNow = (effectiveProducedQty - existingBatch.deliveredQty).coerceAtLeast(0.0)
            val fallbackQty = if (readyNow > 0.0) readyNow else (parsedTarget - existingBatch.deliveredQty).coerceAtLeast(0.0)
            singleDispatchText = DateKeyUtils.formatQty(fallbackQty)
        }
    }

    fun applyProducedPreset(fraction: Float) {
        if (lineItems.isNotEmpty()) {
            lineItems.forEachIndexed { idx, line ->
                val qty = (line.targetQty * fraction).coerceAtLeast(0.0)
                if (idx < itemProducedTexts.size) {
                    itemProducedTexts[idx] = DateKeyUtils.formatQty(qty)
                }
            }
            val totalSum = lineItems.sumOf { (it.targetQty * fraction).coerceAtLeast(0.0) }
            producedQtyText = DateKeyUtils.formatQty(totalSum)
        } else {
            val qty = (parsedTarget * fraction).coerceAtLeast(0.0)
            producedQtyText = DateKeyUtils.formatQty(qty)
        }
        status = when {
            fraction >= 1f -> ProductionStatus.COMPLETED
            fraction > 0f -> ProductionStatus.IN_PROGRESS
            else -> ProductionStatus.PLANNED
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (existingBatch != null && (existingBatch.customerName.isNotBlank() || existingBatch.urgentDelivery || existingBatch.deliveryDeadlineSummary.isNotBlank() || existingBatch.deliveredQty > 0.0 || existingBatch.productionRuns.isNotEmpty())) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (existingBatch.urgentDelivery) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (existingBatch.urgentDelivery) MaterialTheme.colorScheme.error.copy(alpha = 0.65f) else NeonCyan.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (existingBatch.customerName.isNotBlank()) {
                            Text(
                                text = "Order Customer: ${existingBatch.customerName}" +
                                    if (existingBatch.customerPhone.isNotBlank()) " • ${existingBatch.customerPhone}" else "",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        if (existingBatch.deliveryAddress.isNotBlank()) {
                            Text(
                                text = existingBatch.deliveryAddress,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val deadlineText = existingBatch.deliveryDeadlineSummary
                        if (existingBatch.urgentDelivery || deadlineText.isNotBlank()) {
                            val prefix = if (existingBatch.urgentDelivery) "URGENT • " else ""
                            Text(
                                text = "$prefix${deadlineText.ifBlank { "Priority Delivery" }}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (existingBatch.urgentDelivery) MaterialTheme.colorScheme.error else PrestigeGold
                            )
                        }
                        val sortedDelivs = existingDeliveries.sortedWith(
                            compareBy<DeliveryRecord> { it.dispatchNumber }.thenBy { it.dateKey }
                        )
                        val todayProdVal = existingBatch.producedQtyOnDate(activeDateKey)
                        Text(
                            text = "Total Order: ${DateKeyUtils.formatQty(existingBatch.targetQty)} • Today Prod: ${DateKeyUtils.formatQty(todayProdVal)} • Prev Deliv: ${DateKeyUtils.formatQty(existingBatch.deliveredQty)} • Due: ${DateKeyUtils.formatQty(existingBatch.orderRemainingDueQty)} ${existingBatch.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = NeonCyan
                        )
                        if (sortedDelivs.isNotEmpty()) {
                            val datesSummary = sortedDelivs.joinToString(", ") { d ->
                                val q = if (d.totalDispatchedQty > 0.0) d.totalDispatchedQty else d.items.sumOf { it.qty }
                                "${DateKeyUtils.formatDisplay(d.dateKey)}: ${DateKeyUtils.formatQty(q)}"
                            }
                            Text(
                                text = "Prev Deliveries: $datesSummary",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = NeonEmerald
                            )
                        }
                        if (existingBatch.deliveredQty > 0.0 || existingBatch.isSubmittedToDelivery || existingBatch.productionRuns.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Runs: ${existingBatch.productionRuns.size} • Dispatched: ${DateKeyUtils.formatQty(existingBatch.deliveredQty)} ${existingBatch.unit} (${existingBatch.deliveryCount}x) • Ready: ${DateKeyUtils.formatQty(existingBatch.readyToDeliverQty)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                                if (onOpenLogRun != null) {
                                    TextButton(
                                        onClick = onOpenLogRun,
                                        modifier = Modifier.testTag("editor_open_log_run_button")
                                    ) {
                                        Text("+ Add Run")
                                    }
                                }
                            }
                        } else if (onOpenLogRun != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = onOpenLogRun,
                                    modifier = Modifier.testTag("editor_open_log_run_button")
                                ) {
                                    Text("+ Log Today's Run")
                                }
                            }
                        }
                    }
                }
            }

            if (!displayedError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = displayedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (existingBatch == null || !existingBatch.isLinkedToOrder) {
                CustomerFirstLetterFieldWithSuggestions(
                    customerName = batchCustomerName,
                    onCustomerNameChange = { next ->
                        val clean = next.take(80)
                        if (delivCustomerName.isBlank() || delivCustomerName == batchCustomerName) {
                            delivCustomerName = clean
                        }
                        batchCustomerName = clean
                    },
                    onCustomerSelected = { prof ->
                        if (delivCustomerName.isBlank() || delivCustomerName == batchCustomerName) {
                            delivCustomerName = prof.name
                        }
                        batchCustomerName = prof.name
                        if (delivCustomerPhone.isBlank() && prof.phone.isNotBlank()) {
                            delivCustomerPhone = prof.phone
                        }
                        if (delivAddress.isBlank() && prof.address.isNotBlank()) {
                            delivAddress = prof.address
                        }
                    },
                    allCustomerProfiles = allCustomerProfiles,
                    dailyProductionPools = dailyProductionPools,
                    labelText = "Customer Name (Type 1st letter for all matching)",
                    fieldTestTag = "prod_batch_customer_input",
                    cardTestTag = "prod_batch_customer_suggestions"
                )
            }

            if (lineItems.isEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = prodBrandFilter.isBlank(),
                        onClick = {
                            prodBrandFilter = ""
                            if (allRegularPrices.isNotEmpty() || savedItems.isNotEmpty()) {
                                showProdItemPicker = true
                                suppressProdSuggestionsForName = null
                            }
                        },
                        label = { Text("All Items") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    ItemCatalogUtils.BRAND_TYPES.forEach { option ->
                        val isSel = prodBrandFilter == option
                        FilterChip(
                            selected = isSel,
                            onClick = {
                                prodBrandFilter = if (isSel) "" else option
                                showProdItemPicker = true
                                suppressProdSuggestionsForName = null
                            },
                            label = { Text(option) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = productName,
                onValueChange = {
                    val next = it.take(100)
                    productName = next
                    if (suppressProdSuggestionsForName != next) {
                        suppressProdSuggestionsForName = null
                    }
                    if (next.isNotBlank()) {
                        showProdItemPicker = true
                    }
                },
                label = { Text("Product Name *") },
                supportingText = if ((allRegularPrices.isNotEmpty() || savedItems.isNotEmpty() || prodCustomerSuggestions.isNotEmpty()) && productName.isBlank()) {
                    { Text("Tap or type to pick from Customer, Branded & Non Branded items") }
                } else {
                    null
                },
                interactionSource = prodNameInteraction,
                trailingIcon = if (lineItems.isEmpty() && (allRegularPrices.isNotEmpty() || savedItems.isNotEmpty() || customerItemPresets.isNotEmpty())) {
                    {
                        IconButton(
                            onClick = {
                                val nextOpen = !showProdItemPicker
                                showProdItemPicker = nextOpen
                                suppressProdSuggestionsForName = if (nextOpen) null else productName
                            },
                            modifier = Modifier.testTag("prod_item_picker_toggle_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ArrowDropDown,
                                contentDescription = "Browse saved products"
                            )
                        }
                    }
                } else null,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("prod_product_name_input")
            )

            val shouldShowProdSuggestions = lineItems.isEmpty() &&
                (showProdItemPicker ||
                    (productName.trim().isNotEmpty() &&
                        productName != suppressProdSuggestionsForName &&
                        (prodCustomerSuggestions.isNotEmpty() || prodCatalogSuggestions.isNotEmpty())))

            if (shouldShowProdSuggestions) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                    border = BorderStroke(
                        1.dp,
                        when (prodBrandFilter) {
                            ItemCatalogUtils.BRANDED -> NeonCyan.copy(alpha = 0.65f)
                            ItemCatalogUtils.NON_BRANDED -> PrestigeGold.copy(alpha = 0.65f)
                            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prod_item_suggestions_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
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
                                text = when (prodBrandFilter) {
                                    ItemCatalogUtils.BRANDED -> "Customer + Branded Saved Items"
                                    ItemCatalogUtils.NON_BRANDED -> "Customer + Non Branded Items"
                                    else -> "Saved Customer & Catalog Items"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = when (prodBrandFilter) {
                                    ItemCatalogUtils.BRANDED -> NeonCyan
                                    ItemCatalogUtils.NON_BRANDED -> PrestigeGold
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    showProdItemPicker = false
                                    suppressProdSuggestionsForName = productName
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Close item suggestions",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (prodCustomerSuggestions.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "Saved for ${batchCustomerName.trim()} (${prodCustomerSuggestions.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                            prodCustomerSuggestions.forEachIndexed { idx, suggestion ->
                                CatalogSuggestionRow(
                                    suggestion = suggestion,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    subtitlePrefix = "Customer Saved • ",
                                    onClick = {
                                        productName = suggestion.itemName
                                        unit = suggestion.unit.ifBlank { "pcs" }
                                        unitPriceText = DateKeyUtils.formatQty(suggestion.unitPrice)
                                        suppressProdSuggestionsForName = suggestion.itemName
                                        showProdItemPicker = false
                                        validationError = null
                                    }
                                )
                                if (idx < prodCustomerSuggestions.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = when (prodBrandFilter) {
                                ItemCatalogUtils.BRANDED -> "Saved Branded Items & Prices (${prodCatalogSuggestions.size})"
                                ItemCatalogUtils.NON_BRANDED -> "Saved Non Branded Items & Prices (${prodCatalogSuggestions.size})"
                                else -> "Saved Catalog & Regular Prices (${prodCatalogSuggestions.size})"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = when (prodBrandFilter) {
                                ItemCatalogUtils.BRANDED -> NeonCyan
                                ItemCatalogUtils.NON_BRANDED -> PrestigeGold
                                else -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                        if (prodCatalogSuggestions.isEmpty()) {
                            Text(
                                text = "No matching saved items found.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        } else {
                            prodCatalogSuggestions.forEachIndexed { idx, suggestion ->
                                val rowAccent = when (suggestion.brandType) {
                                    ItemCatalogUtils.BRANDED -> NeonCyan
                                    ItemCatalogUtils.NON_BRANDED -> PrestigeGold
                                    else -> MaterialTheme.colorScheme.primary
                                }
                                CatalogSuggestionRow(
                                    suggestion = suggestion,
                                    accentColor = rowAccent,
                                    subtitlePrefix = if (suggestion.isFromRegularPrice) "Regular Price • " else "",
                                    onClick = {
                                        productName = suggestion.itemName
                                        unit = suggestion.unit.ifBlank { "pcs" }
                                        unitPriceText = DateKeyUtils.formatQty(suggestion.unitPrice)
                                        suppressProdSuggestionsForName = suggestion.itemName
                                        showProdItemPicker = false
                                        validationError = null
                                    }
                                )
                                if (idx < prodCatalogSuggestions.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                }
                            }
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = batchCode,
                    onValueChange = { batchCode = it.take(40) },
                    label = { Text("Batch Code") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dateKey,
                    onValueChange = { dateKey = it.take(10) },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = "Pick production date"
                            )
                        }
                    },
                    modifier = Modifier.weight(1.15f)
                )
            }

            val singleMatchingPools = remember(batchCustomerName, productName, dailyProductionPools) {
                val filtered = DailyProductionPoolCalculator.matchingPoolsForSelection(
                    pools = dailyProductionPools,
                    customerName = batchCustomerName,
                    itemName = productName,
                    brandType = ""
                )
                if (filtered.isNotEmpty()) filtered else dailyProductionPools.filter { it.totalAvailableQty > 0.001 }
            }
            val singlePoolAvailTotal = remember(singleMatchingPools, batchCustomerName, productName, dailyProductionPools) {
                val exactPool = DailyProductionPoolCalculator.findMatchingPool(
                    pools = dailyProductionPools,
                    customerName = batchCustomerName,
                    itemName = productName,
                    brandType = ""
                )
                exactPool?.totalAvailableQty ?: singleMatchingPools.sumOf { it.totalAvailableQty }
            }
            val singleProdInteractionSource = remember { MutableInteractionSource() }
            LaunchedEffect(singleProdInteractionSource, lineItems.isEmpty(), singleMatchingPools.isNotEmpty(), suppressAutoPickerOnTap) {
                if (lineItems.isEmpty() && singleMatchingPools.isNotEmpty() && !suppressAutoPickerOnTap) {
                    singleProdInteractionSource.interactions.collect { interaction ->
                        if (interaction is PressInteraction.Release) {
                            pickerTargetItemIdx = -1
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = targetQtyText,
                    onValueChange = { targetQtyText = it },
                    label = { Text("Target Qty *") },
                    enabled = lineItems.isEmpty(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("prod_target_qty_input")
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it.take(20) },
                    label = { Text("Unit") },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
            }

            // Produced Qty right beside QC Qty (independent — can be same, less, or greater)
            val parsedSingleQcQty = (DateKeyUtils.parseNumber(singleQcQtyText) ?: 0.0).coerceAtLeast(0.0)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = if (lineItems.isNotEmpty()) DateKeyUtils.formatQty(effectiveProducedQty) else producedQtyText,
                    onValueChange = {
                        if (lineItems.isEmpty()) {
                            producedQtyText = it
                            val p = DateKeyUtils.parseNumber(it) ?: 0.0
                            status = when {
                                p >= parsedTarget && parsedTarget > 0 -> ProductionStatus.COMPLETED
                                p > 0.0 -> ProductionStatus.IN_PROGRESS
                                else -> ProductionStatus.PLANNED
                            }
                        }
                    },
                    enabled = lineItems.isEmpty(),
                    interactionSource = singleProdInteractionSource,
                    label = { Text("Produced Qty (${unit.ifBlank { "pcs" }})") },
                    trailingIcon = if (lineItems.isEmpty() && dailyProductionPools.any { it.totalAvailableQty > 0.001 }) {
                        {
                            IconButton(
                                onClick = { pickerTargetItemIdx = -1 },
                                modifier = Modifier.testTag("prod_single_daily_picker_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Inventory2,
                                    contentDescription = "Pick from Daily Production",
                                    tint = if (singlePoolAvailTotal > 0.001) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("prod_produced_qty_input")
                )

                if (lineItems.isEmpty()) {
                    OutlinedTextField(
                        value = singleQcQtyText,
                        onValueChange = { singleQcQtyText = it.take(12) },
                        label = { Text("QC Qty (${unit.ifBlank { "pcs" }})") },
                        trailingIcon = if (effectiveProducedQty > 0.0) {
                            {
                                TextButton(
                                    onClick = { singleQcQtyText = DateKeyUtils.formatQty(effectiveProducedQty) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("=Prod", style = MaterialTheme.typography.labelSmall, color = CyberPurple)
                                }
                            }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("prod_single_qc_qty_input")
                    )
                } else {
                    val totalLineQc = itemQcTexts.sumOf { (DateKeyUtils.parseNumber(it) ?: 0.0).coerceAtLeast(0.0) }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = CyberPurple.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, CyberPurple.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Total QC Qty",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyberPurple
                            )
                            Text(
                                text = "${DateKeyUtils.formatQty(totalLineQc)} ${unit.ifBlank { "pcs" }}",
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = TextIcePrimary
                            )
                        }
                    }
                }
            }

            // Inline Countable QC Raw Materials balancing for Single-Item mode
            if (lineItems.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = CyberPurple.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, CyberPurple.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { expandSingleQcLinks = !expandSingleQcLinks },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "QC Raw Materials (${singleQcMaterialLinks.size} Countable)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CyberPurple
                                )
                                Text(
                                    text = if (parsedSingleQcQty > 0.0) {
                                        "Auto-balances OUT against QC Qty (${DateKeyUtils.formatQty(parsedSingleQcQty)} ${unit.ifBlank { "pcs" }})"
                                    } else {
                                        "Enter QC Qty above to auto-balance Countable materials (Straw, Cup, Spoon...)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (expandSingleQcLinks) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (expandSingleQcLinks) "Hide QC raw materials" else "Show QC raw materials",
                                tint = CyberPurple
                            )
                        }
                        AnimatedVisibility(visible = expandSingleQcLinks) {
                            RawMaterialLinksEditorSection(
                                expectedNature = RawMaterialNature.COUNTABLE,
                                links = singleQcMaterialLinks,
                                availableBalances = countableBalances,
                                baseQty = parsedSingleQcQty,
                                baseUnitLabel = unit.ifBlank { "pcs" },
                                sectionTitle = "Countable Materials per 1 ${unit.ifBlank { "pcs" }} (QC Balance)",
                                onAddLink = { bal ->
                                    val matUnit = bal?.unit?.ifBlank { "pcs" } ?: "pcs"
                                    val inUnit = RawMaterialUnitConverter.defaultInputUnit(matUnit, RawMaterialNature.COUNTABLE)
                                    singleQcLinksManuallyEdited = true
                                    singleQcMaterialLinks.add(
                                        DraftMaterialLinkRow(
                                            linkId = nextQcMatLinkId++,
                                            materialName = bal?.materialName.orEmpty(),
                                            materialUnit = matUnit,
                                            materialNature = RawMaterialNature.COUNTABLE,
                                            qtyPerPieceText = "1",
                                            inputUnit = inUnit
                                        )
                                    )
                                },
                                onUpdateLink = { linkIdx, updated ->
                                    if (linkIdx in singleQcMaterialLinks.indices) {
                                        singleQcLinksManuallyEdited = true
                                        singleQcMaterialLinks[linkIdx] = updated
                                    }
                                },
                                onRemoveLink = { linkIdx ->
                                    if (linkIdx in singleQcMaterialLinks.indices) {
                                        singleQcLinksManuallyEdited = true
                                        singleQcMaterialLinks.removeAt(linkIdx)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            if (lineItems.isEmpty() && singlePoolAvailTotal > 0.001) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = NeonCyan.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { pickerTargetItemIdx = -1 }
                        .testTag("prod_single_daily_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily Production Stock Ready",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan
                            )
                            Text(
                                text = if (batchCustomerName.isNotBlank()) {
                                    "${DateKeyUtils.formatQty(singlePoolAvailTotal)} avail for $batchCustomerName / Non Branded • Tap to pick"
                                } else {
                                    "${DateKeyUtils.formatQty(singlePoolAvailTotal)} avail across pools • Tap Produced Qty or here"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Pick Qty",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (lineItems.isEmpty()) {
                OutlinedTextField(
                    value = unitPriceText,
                    onValueChange = { unitPriceText = it },
                    label = { Text("Unit Price (৳)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Quick Produced Qty Selection Chips
            Text("Select Produced Quantity", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                listOf(
                    "0" to 0f,
                    "25%" to 0.25f,
                    "50%" to 0.50f,
                    "75%" to 0.75f,
                    "Full 100%" to 1f
                ).forEach { (label, frac) ->
                    val approxMatch = parsedTarget > 0 &&
                        kotlin.math.abs(effectiveProducedQty - (parsedTarget * frac)) < 0.01
                    FilterChip(
                        selected = approxMatch,
                        onClick = { applyProducedPreset(frac) },
                        label = { Text(label) }
                    )
                }
            }

            // Dedicated Previous Item Due Qty & Separate Combined Total Target Qty & Price Fields
            if (existingBatch != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = PrestigeGold.copy(alpha = 0.11f),
                    border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prod_editor_prev_due_panel")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Previous Production Due & Combined Target",
                            style = MaterialTheme.typography.labelLarge,
                            color = PrestigeGold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = prevDueQtyText,
                                onValueChange = { prevDueQtyText = it },
                                label = { Text("Prev Due Qty (${unit.ifBlank { "pcs" }})") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("prod_prev_due_qty_input")
                            )
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                                modifier = Modifier.weight(1.2f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Total Target Qty & Price",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${DateKeyUtils.formatQty(combinedTotalTargetQty)} ${unit.ifBlank { "pcs" }}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = NeonCyan
                                    )
                                    Text(
                                        text = "Total Price: ${DateKeyUtils.formatCurrency(combinedTotalTargetPrice)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = PrestigeGold
                                    )
                                }
                            }
                        }
                        if (parsedPrevDueQty > 0.0) {
                            Text(
                                text = "New Order (${DateKeyUtils.formatQty(parsedTarget)} • ${DateKeyUtils.formatCurrency(newOrderTargetPrice)}) + Prev Due (${DateKeyUtils.formatQty(parsedPrevDueQty)} • ${DateKeyUtils.formatCurrency(prevDuePrice)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (lineItems.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Items Produced Quantity (${lineItems.size})",
                            style = MaterialTheme.typography.labelLarge
                        )
                        HorizontalDivider()
                                        lineItems.forEachIndexed { idx, item ->
                                            val itemProd = DateKeyUtils.parseNumber(itemProducedTexts.getOrNull(idx) ?: "")?.coerceAtLeast(0.0) ?: 0.0
                                            val linePrice = itemProd * item.unitPrice
                                            val itemDueInfo = prevDueSummary?.itemDueDetails?.firstOrNull {
                                                it.itemName.trim().equals(item.itemName.trim(), ignoreCase = true)
                                            }
                                            val itemMatchingPool = remember(batchCustomerName, item.itemName, item.brandType, dailyProductionPools) {
                                                DailyProductionPoolCalculator.findMatchingPool(
                                                    pools = dailyProductionPools,
                                                    customerName = batchCustomerName,
                                                    itemName = item.itemName,
                                                    brandType = item.brandType
                                                )
                                            }
                                            val itemPoolAvail = itemMatchingPool?.totalAvailableQty ?: 0.0
                                            val itemInteractionSource = remember(idx) { MutableInteractionSource() }
                                            LaunchedEffect(itemInteractionSource, itemPoolAvail, suppressAutoPickerOnTap) {
                                                if (itemPoolAvail > 0.001 && !suppressAutoPickerOnTap) {
                                                    itemInteractionSource.interactions.collect { interaction ->
                                                        if (interaction is PressInteraction.Release) {
                                                            pickerTargetItemIdx = idx
                                                        }
                                                    }
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1.25f)) {
                                                    val itemMeta = listOfNotNull(
                                                        item.itemSize.takeIf { it.isNotBlank() },
                                                        item.brandType.takeIf { it.isNotBlank() }
                                                    ).joinToString(" • ")
                                                    val metaSuffix = if (itemMeta.isNotBlank()) " ($itemMeta)" else ""
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = "${idx + 1}. ${item.itemName}$metaSuffix",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.Medium,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f, fill = false)
                                                        )
                                                        if (item.gift) {
                                                            Surface(
                                                                shape = MaterialTheme.shapes.extraSmall,
                                                                color = PrestigeGold.copy(alpha = 0.22f),
                                                                border = BorderStroke(0.8.dp, PrestigeGold.copy(alpha = 0.6f))
                                                            ) {
                                                                Text(
                                                                    text = "GIFT",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = PrestigeGold,
                                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    val itemTodayProd = existingBatch?.producedQtyForItemOnDate(item.itemName, activeDateKey) ?: 0.0
                                                    Text(
                                                        text = "Order: ${DateKeyUtils.formatQty(item.targetQty)} • Today: ${DateKeyUtils.formatQty(itemTodayProd)} • Deliv: ${DateKeyUtils.formatQty(item.deliveredQty)} • Due: ${DateKeyUtils.formatQty(item.orderRemainingDueQty)} ${item.unit}" +
                                                            when {
                                                                item.gift -> " • Gift (৳0)"
                                                                item.unitPrice > 0.0 -> " • ${DateKeyUtils.formatCurrency(item.unitPrice)}/${item.unit}"
                                                                else -> ""
                                                            },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    if (itemPoolAvail > 0.001) {
                                                        val poolLabel = if (itemMatchingPool?.isNonBranded == true) {
                                                            "Daily Pool (Non Branded)"
                                                        } else {
                                                            "Daily Pool"
                                                        }
                                                        Text(
                                                            text = "$poolLabel: ${DateKeyUtils.formatQty(itemPoolAvail)} ${itemMatchingPool?.unit ?: item.unit} avail (tap to pick)",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontFamily = JetBrainsMonoFamily,
                                                            color = NeonEmerald,
                                                            modifier = Modifier.clickable { pickerTargetItemIdx = idx }
                                                        )
                                                    }
                                                    if (itemDueInfo != null && itemDueInfo.prevDueProdQty > 0.0) {
                                                        Text(
                                                            text = "Prev Due: ${DateKeyUtils.formatQty(itemDueInfo.prevDueProdQty)} • Total Target: ${DateKeyUtils.formatQty(itemDueInfo.totalTargetQty)} ${item.unit} (${DateKeyUtils.formatCurrency(itemDueInfo.totalCombinedPrice)})",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontFamily = JetBrainsMonoFamily,
                                                            color = PrestigeGold
                                                        )
                                                    }
                                                    if (item.gift) {
                                                        Text(
                                                            text = "Free Gift Item (৳0)",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontFamily = JetBrainsMonoFamily,
                                                            color = PrestigeGold
                                                        )
                                                    } else if (item.unitPrice > 0.0) {
                                                        Text(
                                                            text = "Produced Amt: ${DateKeyUtils.formatCurrency(linePrice)}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontFamily = JetBrainsMonoFamily,
                                                            color = NeonCyan
                                                        )
                                                    }
                                                }
                                                OutlinedTextField(
                                                    value = itemProducedTexts.getOrElse(idx) { "0" },
                                                    onValueChange = { nextVal ->
                                                        if (idx < itemProducedTexts.size) {
                                                            itemProducedTexts[idx] = nextVal
                                                        }
                                                    },
                                                    interactionSource = itemInteractionSource,
                                                    label = { Text("Prod (${item.unit})") },
                                                    trailingIcon = if (dailyProductionPools.any { it.totalAvailableQty > 0.001 }) {
                                                        {
                                                            IconButton(
                                                                onClick = { pickerTargetItemIdx = idx },
                                                                modifier = Modifier.testTag("prod_item_daily_picker_btn_$idx")
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Outlined.Inventory2,
                                                                    contentDescription = "Pick ${item.itemName} from Daily Production",
                                                                    tint = if (itemPoolAvail > 0.001) NeonEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                        }
                                                    } else null,
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    modifier = Modifier
                                                        .weight(0.9f)
                                                        .testTag("prod_item_qty_input_$idx")
                                                )
                                            }
                                            // QC Qty right beside/under each item's Produced Qty + Countable QC materials
                                            val itemQcVal = (DateKeyUtils.parseNumber(itemQcTexts.getOrNull(idx) ?: "") ?: 0.0).coerceAtLeast(0.0)
                                            val itemQcDraftRows = itemQcLinksMap[idx].orEmpty()
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                OutlinedTextField(
                                                    value = itemQcTexts.getOrElse(idx) { "" },
                                                    onValueChange = { nextQc ->
                                                        while (itemQcTexts.size <= idx) itemQcTexts.add("")
                                                        itemQcTexts[idx] = nextQc.take(12)
                                                    },
                                                    label = { Text("QC Qty (${item.unit})") },
                                                    trailingIcon = if (itemProd > 0.0) {
                                                        {
                                                            TextButton(
                                                                onClick = {
                                                                    while (itemQcTexts.size <= idx) itemQcTexts.add("")
                                                                    itemQcTexts[idx] = DateKeyUtils.formatQty(itemProd)
                                                                },
                                                                modifier = Modifier.heightIn(min = 48.dp)
                                                            ) {
                                                                Text("=Prod", style = MaterialTheme.typography.labelSmall, color = CyberPurple)
                                                            }
                                                        }
                                                    } else null,
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("prod_item_qc_qty_input_$idx")
                                                )
                                                OutlinedButton(
                                                    onClick = {
                                                        expandedLineQcIdx = if (expandedLineQcIdx == idx) null else idx
                                                    },
                                                    border = BorderStroke(1.dp, CyberPurple.copy(alpha = 0.55f)),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                ) {
                                                    Text(
                                                        text = "QC RM (${itemQcDraftRows.size})",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = CyberPurple
                                                    )
                                                }
                                            }
                                            AnimatedVisibility(visible = expandedLineQcIdx == idx) {
                                                RawMaterialLinksEditorSection(
                                                    expectedNature = RawMaterialNature.COUNTABLE,
                                                    links = itemQcDraftRows,
                                                    availableBalances = countableBalances,
                                                    baseQty = itemQcVal,
                                                    baseUnitLabel = item.unit.ifBlank { "pcs" },
                                                    sectionTitle = "QC Countable RM for ${item.itemName}",
                                                    onAddLink = { bal ->
                                                        val matUnit = bal?.unit?.ifBlank { "pcs" } ?: "pcs"
                                                        val inUnit = RawMaterialUnitConverter.defaultInputUnit(matUnit, RawMaterialNature.COUNTABLE)
                                                        itemQcLinksMap[idx] = itemQcDraftRows + DraftMaterialLinkRow(
                                                            linkId = nextQcMatLinkId++,
                                                            materialName = bal?.materialName.orEmpty(),
                                                            materialUnit = matUnit,
                                                            materialNature = RawMaterialNature.COUNTABLE,
                                                            qtyPerPieceText = "1",
                                                            inputUnit = inUnit
                                                        )
                                                    },
                                                    onUpdateLink = { linkIdx, updated ->
                                                        val mutable = itemQcDraftRows.toMutableList()
                                                        if (linkIdx in mutable.indices) {
                                                            mutable[linkIdx] = updated
                                                            itemQcLinksMap[idx] = mutable
                                                        }
                                                    },
                                                    onRemoveLink = { linkIdx ->
                                                        val mutable = itemQcDraftRows.toMutableList()
                                                        if (linkIdx in mutable.indices) {
                                                            mutable.removeAt(linkIdx)
                                                            itemQcLinksMap[idx] = mutable
                                                        }
                                                    }
                                                )
                                            }
                                            if (isDec26Date) {
                                                val isExpanded = expandedLineMatIdx == idx
                                                val currentSpecs = remember(item.rawMaterialLinks, item.itemName, savedItemsByLower, histRecipesByLower) {
                                                    if (item.rawMaterialLinks.isNotEmpty()) item.rawMaterialLinks
                                                    else Dec2026ProductionRawMaterialSync.resolveLinksForItem(
                                                        itemName = item.itemName,
                                                        savedItemsByLower = savedItemsByLower,
                                                        historicalRecipesByLower = histRecipesByLower
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .clickable {
                                                            if (!isExpanded && item.rawMaterialLinks.isEmpty() && currentSpecs.isNotEmpty()) {
                                                                lineItems[idx] = lineItems[idx].copy(rawMaterialLinks = currentSpecs)
                                                            }
                                                            expandedLineMatIdx = if (isExpanded) null else idx
                                                        },
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = if (currentSpecs.isEmpty()) {
                                                            "Dec 26 RM: Add materials for ${item.itemName}"
                                                        } else {
                                                            "Dec 26 RM (${currentSpecs.size}): ${
                                                                currentSpecs.joinToString(", ") {
                                                                    "${it.materialName} ${DateKeyUtils.formatQty(it.qtyPerPiece)} ${it.inputUnit}"
                                                                }
                                                            }"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (currentSpecs.isEmpty()) PrestigeGold else NeonEmerald,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Icon(
                                                        imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                                        contentDescription = if (isExpanded) "Hide item raw materials" else "Edit item raw materials",
                                                        tint = if (currentSpecs.isEmpty()) PrestigeGold else NeonEmerald
                                                    )
                                                }
                                                AnimatedVisibility(visible = isExpanded) {
                                                    val lineDraftRows = remember(idx, item.rawMaterialLinks, nextProdMatLinkId) {
                                                        specsToDraftLinks(item.rawMaterialLinks, (idx + 1) * 100L).first
                                                    }
                                                    RawMaterialLinksEditorSection(
                                                        expectedNature = null,
                                                        links = lineDraftRows,
                                                        availableBalances = rawMaterialBalances,
                                                        baseQty = itemProd,
                                                        baseUnitLabel = item.unit.ifBlank { "pcs" },
                                                        sectionTitle = "Dec 2026 Materials for ${item.itemName}",
                                                        onAddLink = { bal ->
                                                            val targetNature = bal?.materialNature ?: RawMaterialNature.UNCOUNTABLE
                                                            val matUnit = bal?.unit?.ifBlank { if (targetNature == RawMaterialNature.COUNTABLE) "pcs" else "kg" }
                                                                ?: if (targetNature == RawMaterialNature.COUNTABLE) "pcs" else "kg"
                                                            val inUnit = RawMaterialUnitConverter.defaultInputUnit(matUnit, targetNature)
                                                            val updatedRows = lineDraftRows + DraftMaterialLinkRow(
                                                                linkId = nextProdMatLinkId++,
                                                                materialName = bal?.materialName.orEmpty(),
                                                                materialUnit = matUnit,
                                                                materialNature = targetNature,
                                                                qtyPerPieceText = "1",
                                                                inputUnit = inUnit
                                                            )
                                                            lineItems[idx] = lineItems[idx].copy(
                                                                rawMaterialLinks = draftLinksToSpecs(updatedRows, itemProd, expectedNature = null)
                                                            )
                                                        },
                                                        onUpdateLink = { linkIdx, updated ->
                                                            val mutable = lineDraftRows.toMutableList()
                                                            if (linkIdx in mutable.indices) {
                                                                mutable[linkIdx] = updated
                                                                lineItems[idx] = lineItems[idx].copy(
                                                                    rawMaterialLinks = draftLinksToSpecs(mutable, itemProd, expectedNature = null)
                                                                )
                                                            }
                                                        },
                                                        onRemoveLink = { linkIdx ->
                                                            val mutable = lineDraftRows.toMutableList()
                                                            if (linkIdx in mutable.indices) {
                                                                mutable.removeAt(linkIdx)
                                                                lineItems[idx] = lineItems[idx].copy(
                                                                    rawMaterialLinks = draftLinksToSpecs(mutable, itemProd, expectedNature = null)
                                                                )
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

            if (showAddExtraInProd) {
                ExtraProductComposerPanel(
                    customerName = batchCustomerName,
                    savedItems = savedItems,
                    customerItemPresets = customerItemPresets,
                    allRegularPrices = allRegularPrices,
                    defaultUnit = unit.ifBlank { "pcs" },
                    qtyLabel = "Extra Qty *",
                    confirmLabel = "Add to Batch",
                    onCancel = { showAddExtraInProd = false },
                    onAdd = { eName, eSize, eBrand, eQty, eUnit, ePrice, eGift ->
                        if (lineItems.isEmpty()) {
                            val baseQty = parsedTarget.coerceAtLeast(0.0).let { if (it > 0.0) it else effectiveProducedQty }
                            val baseProd = effectiveProducedQty.coerceAtLeast(0.0)
                            val carriedSpecs = if (isDec26Date) {
                                draftLinksToSpecs(batchRawMaterialLinks, baseProd, expectedNature = null)
                            } else {
                                existingBatch?.rawMaterialLinks.orEmpty()
                            }
                            val baseLine = ProductionLineItem(
                                itemName = productName.ifBlank { "Main Product" },
                                targetQty = baseQty.coerceAtLeast(0.01),
                                producedQty = baseProd,
                                deliveredQty = existingBatch?.deliveredQty ?: 0.0,
                                unit = unit.ifBlank { "pcs" },
                                unitPrice = parsedUnitPrice.coerceAtLeast(0.0),
                                gift = singleDispatchIsGift,
                                rawMaterialLinks = carriedSpecs
                            )
                            lineItems.add(baseLine)
                            itemProducedTexts.add(DateKeyUtils.formatQty(baseProd))
                            itemQcTexts.add(singleQcQtyText)
                            if (singleQcMaterialLinks.isNotEmpty()) {
                                itemQcLinksMap[0] = singleQcMaterialLinks.toList()
                            }
                            dispatchItemQtyTexts.add(singleDispatchText.ifBlank { DateKeyUtils.formatQty(baseProd) })
                            dispatchItemGiftFlags.add(singleDispatchIsGift)
                        }
                        val extraIdx = lineItems.size
                        val extraLine = ProductionLineItem(
                            itemName = eName,
                            itemSize = eSize,
                            brandType = eBrand,
                            targetQty = eQty,
                            producedQty = eQty,
                            deliveredQty = 0.0,
                            unit = eUnit,
                            unitPrice = if (eGift) 0.0 else ePrice,
                            gift = eGift
                        )
                        lineItems.add(extraLine)
                        itemProducedTexts.add(DateKeyUtils.formatQty(eQty))
                        itemQcTexts.add("")
                        val extraQcSpecs = ProductionQcSyncHelper.resolveCountableQcLinksForItem(
                            itemName = eName,
                            historicalQcRecords = historicalQcRecords,
                            savedItems = savedItems
                        )
                        if (extraQcSpecs.isNotEmpty()) {
                            val (rows, nextId) = specsToDraftLinks(extraQcSpecs, nextQcMatLinkId)
                            nextQcMatLinkId = nextId
                            itemQcLinksMap[extraIdx] = rows
                        }
                        dispatchItemQtyTexts.add(DateKeyUtils.formatQty(eQty))
                        dispatchItemGiftFlags.add(eGift)
                        targetQtyText = DateKeyUtils.formatQty(lineItems.sumOf { it.targetQty })
                        producedQtyText = DateKeyUtils.formatQty(
                            itemProducedTexts.sumOf { (DateKeyUtils.parseNumber(it) ?: 0.0).coerceAtLeast(0.0) }
                        )
                        productName = lineItems.joinToString(", ") { it.itemName }.take(100)
                        showAddExtraInProd = false
                        validationError = null
                    }
                )
            } else {
                OutlinedButton(
                    onClick = { showAddExtraInProd = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("prod_add_extra_product_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("+ Add Another Item for Customer")
                }
            }

                            if (pendingDailyConsumptions.isNotEmpty()) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = NeonEmerald.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "Using from Daily Production (will deduct on save):",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = NeonEmerald
                                        )
                                        pendingDailyConsumptions.values.forEach { cons ->
                                            Text(
                                                text = "• ${cons.itemName}: ${DateKeyUtils.formatQty(cons.qtyToUse)} (${cons.brandType.ifBlank { "Pool" }})",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMonoFamily,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            val liveExcessEntries = ExcessProductionCarryoverCalculator.calculateEntries(
                                batchId = existingBatch?.id.orEmpty(),
                                productName = productName,
                                customerName = batchCustomerName,
                                targetQty = parsedTarget.coerceAtLeast(0.0),
                                producedQty = effectiveProducedQty,
                                deliveredQty = existingBatch?.deliveredQty ?: 0.0,
                                unit = unit.ifBlank { "pcs" },
                                items = effectiveLineItems
                            )
                            if (liveExcessEntries.isNotEmpty()) {
                                val totalExcess = liveExcessEntries.sumOf { it.excessQty }
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = CyberPurple.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, CyberPurple.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("prod_editor_excess_carryover_banner")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "Extra Production -> Daily Stock (+${DateKeyUtils.formatQty(totalExcess)} ${unit.ifBlank { "pcs" }})",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = CyberPurple
                                        )
                                        liveExcessEntries.forEach { entry ->
                                            val dest = if (entry.isNonBranded) {
                                                "Non Branded Pool"
                                            } else {
                                                "${entry.customerName} (Branded)"
                                            }
                                            Text(
                                                text = "• ${entry.itemName}: +${DateKeyUtils.formatQty(entry.excessQty)} ${entry.unit} -> $dest",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMonoFamily,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

            // Live Calculated Produced & Delivery Price Summary
            if (priceBreakdown.producedValue > 0.0 || priceBreakdown.advancePaid > 0.0) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = PrestigeGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Produced Price Amount", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = DateKeyUtils.formatCurrency(priceBreakdown.producedValue),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = PrestigeGold
                            )
                        }
                        if (priceBreakdown.advancePaid > 0.0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Order Advance Paid: ${DateKeyUtils.formatCurrency(priceBreakdown.advancePaid)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonEmerald
                                )
                                Text(
                                    text = "Net COD: ${DateKeyUtils.formatCurrency(priceBreakdown.payableCod)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonCyan
                                )
                            }
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                COMMON_UNITS.forEach { preset ->
                    FilterChip(
                        selected = unit.equals(preset, ignoreCase = true),
                        onClick = { unit = preset },
                        label = { Text(preset) }
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = shiftOrLine,
                    onValueChange = { shiftOrLine = it.take(60) },
                    label = { Text("Shift / Line") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = supervisor,
                    onValueChange = { supervisor = it.take(60) },
                    label = { Text("Supervisor") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Batch Status", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ProductionStatus.entries.forEach { option ->
                    FilterChip(
                        selected = status == option,
                        onClick = { status = option },
                        label = { Text(option.label) }
                    )
                }
            }

            if (isDec26Date && lineItems.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = NeonEmerald.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { expandBatchRawLinks = !expandBatchRawLinks },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Inventory2,
                                    contentDescription = null,
                                    tint = NeonEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "Dec 2026 Raw Material Balance (${batchRawMaterialLinks.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NeonEmerald
                                    )
                                    Text(
                                        text = "Auto-deducts from Raw Materials when produced in Dec 2026",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (expandBatchRawLinks) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (expandBatchRawLinks) "Collapse raw material links" else "Expand raw material links",
                                tint = NeonEmerald
                            )
                        }
                        AnimatedVisibility(visible = expandBatchRawLinks) {
                            RawMaterialLinksEditorSection(
                                expectedNature = null,
                                links = batchRawMaterialLinks,
                                availableBalances = rawMaterialBalances,
                                baseQty = effectiveProducedQty,
                                baseUnitLabel = unit.ifBlank { "pcs" },
                                sectionTitle = "Materials per 1 ${unit.ifBlank { "pcs" }} (Dec 2026 Auto Balance)",
                                onAddLink = { bal ->
                                    val targetNature = bal?.materialNature ?: RawMaterialNature.UNCOUNTABLE
                                    val matUnit = bal?.unit?.ifBlank { if (targetNature == RawMaterialNature.COUNTABLE) "pcs" else "kg" }
                                        ?: if (targetNature == RawMaterialNature.COUNTABLE) "pcs" else "kg"
                                    val inUnit = RawMaterialUnitConverter.defaultInputUnit(matUnit, targetNature)
                                    batchRawLinksManuallyEdited = true
                                    batchRawMaterialLinks.add(
                                        DraftMaterialLinkRow(
                                            linkId = nextProdMatLinkId++,
                                            materialName = bal?.materialName.orEmpty(),
                                            materialUnit = matUnit,
                                            materialNature = targetNature,
                                            qtyPerPieceText = if (targetNature == RawMaterialNature.COUNTABLE) "1" else "",
                                            inputUnit = inUnit
                                        )
                                    )
                                },
                                onUpdateLink = { linkIdx, updated ->
                                    if (linkIdx in batchRawMaterialLinks.indices) {
                                        batchRawLinksManuallyEdited = true
                                        batchRawMaterialLinks[linkIdx] = updated
                                    }
                                },
                                onRemoveLink = { linkIdx ->
                                    if (linkIdx in batchRawMaterialLinks.indices) {
                                        batchRawLinksManuallyEdited = true
                                        batchRawMaterialLinks.removeAt(linkIdx)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = rawMaterialNotes,
                onValueChange = { rawMaterialNotes = it.take(300) },
                label = { Text("Raw Material & Quality Notes") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            // Delivery Option Section directly inside Order Production Details
            if (existingBatch != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (enableDeliveryOption) {
                        NeonCyan.copy(alpha = 0.08f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    },
                    border = BorderStroke(
                        width = if (enableDeliveryOption) 1.2.dp else 1.dp,
                        color = if (enableDeliveryOption) NeonCyan.copy(alpha = 0.7f) else NeonCyan.copy(alpha = 0.32f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prod_editor_delivery_option_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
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
                                    imageVector = Icons.Outlined.LocalShipping,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Delivery Option",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = NeonCyan
                                    )
                                    Text(
                                        text = if (enableDeliveryOption) {
                                            if (selectedExistingDeliv != null) {
                                                "Updating Dispatch #${selectedExistingDeliv.dispatchNumber} • ${deliveryMedia.label}" +
                                                    if (conditionEnabled) " + Condition" else ""
                                            } else {
                                                "New Dispatch #$nextDispatchNumber • ${deliveryMedia.label}" +
                                                    if (conditionEnabled) " + Condition" else ""
                                            }
                                        } else {
                                            "Select Rider / Courier / Condition option (full details added in Delivery)"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Switch(
                                checked = enableDeliveryOption,
                                onCheckedChange = { enabled ->
                                    if (enabled && !enableDeliveryOption) {
                                        syncDispatchQtysFromLiveProduced()
                                    }
                                    enableDeliveryOption = enabled
                                },
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = NeonCyan
                                ),
                                modifier = Modifier.testTag("prod_editor_delivery_option_switch")
                            )
                        }

                        // Quick Delivery Option Chips (always visible for instant 1-tap selection)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            FilterChip(
                                selected = enableDeliveryOption && deliveryMedia == DeliveryMedia.RIDER && !conditionEnabled,
                                onClick = {
                                    if (!enableDeliveryOption) syncDispatchQtysFromLiveProduced()
                                    enableDeliveryOption = true
                                    deliveryMedia = DeliveryMedia.RIDER
                                    conditionEnabled = false
                                },
                                label = { Text("Rider Delivery") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("prod_editor_quick_rider_chip")
                            )
                            FilterChip(
                                selected = enableDeliveryOption && deliveryMedia == DeliveryMedia.COURIER && !conditionEnabled,
                                onClick = {
                                    if (!enableDeliveryOption) syncDispatchQtysFromLiveProduced()
                                    enableDeliveryOption = true
                                    deliveryMedia = DeliveryMedia.COURIER
                                    conditionEnabled = false
                                },
                                label = { Text("Courier Delivery") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("prod_editor_quick_courier_chip")
                            )
                            FilterChip(
                                selected = enableDeliveryOption && conditionEnabled,
                                onClick = {
                                    if (!enableDeliveryOption) syncDispatchQtysFromLiveProduced()
                                    enableDeliveryOption = true
                                    deliveryMedia = DeliveryMedia.COURIER
                                    conditionEnabled = true
                                },
                                label = { Text("Condition Courier") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("prod_editor_quick_condition_chip")
                            )
                        }

                        AnimatedVisibility(visible = enableDeliveryOption) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HorizontalDivider(color = NeonCyan.copy(alpha = 0.25f))

                                if (sortedDispatches.isNotEmpty()) {
                                    Text(
                                        text = "Dispatch Round (${sortedDispatches.size} Previous)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NeonCyan
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                    ) {
                                        FilterChip(
                                            selected = selectedTargetDeliveryId == null,
                                            onClick = { selectedTargetDeliveryId = null },
                                            label = { Text("+ New Dispatch (#$nextDispatchNumber)") },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("prod_editor_dispatch_new_chip")
                                        )
                                        sortedDispatches.forEach { prevDeliv ->
                                            FilterChip(
                                                selected = selectedTargetDeliveryId == prevDeliv.id,
                                                onClick = { selectedTargetDeliveryId = prevDeliv.id },
                                                label = {
                                                    val qTxt = if (prevDeliv.totalDispatchedQty > 0.0) {
                                                        " (${DateKeyUtils.formatQty(prevDeliv.totalDispatchedQty)})"
                                                    } else ""
                                                    Text("Edit #${prevDeliv.dispatchNumber}$qTxt")
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = dispatchDateKey,
                                    onValueChange = { dispatchDateKey = it.take(10) },
                                    label = { Text("Dispatch Date (YYYY-MM-DD) *") },
                                    singleLine = true,
                                    trailingIcon = {
                                        IconButton(onClick = { showDispatchDatePicker = true }) {
                                            Icon(
                                                imageVector = Icons.Outlined.CalendarMonth,
                                                contentDescription = "Pick dispatch date"
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("prod_editor_dispatch_date_input")
                                )

                                if (effectiveLineItems.isNotEmpty()) {
                                    Text("Dispatch Quantity per Item", style = MaterialTheme.typography.labelLarge)
                                    effectiveLineItems.forEachIndexed { idx, line ->
                                        val itemDisp = DateKeyUtils.parseNumber(dispatchItemQtyTexts.getOrNull(idx) ?: "")
                                            ?.coerceAtLeast(0.0) ?: 0.0
                                        val itemIsGift = dispatchItemGiftFlags.getOrNull(idx) ?: line.gift
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1.3f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = line.itemName,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.Medium,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f, fill = false)
                                                        )
                                                        if (itemIsGift) {
                                                            Surface(
                                                                shape = MaterialTheme.shapes.extraSmall,
                                                                color = PrestigeGold.copy(alpha = 0.22f),
                                                                border = BorderStroke(0.8.dp, PrestigeGold.copy(alpha = 0.6f))
                                                            ) {
                                                                Text(
                                                                    text = "GIFT",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = PrestigeGold,
                                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Text(
                                                        text = "Ready ${DateKeyUtils.formatQty(line.readyToDeliverQty)} • Deliv ${DateKeyUtils.formatQty(line.deliveredQty)}/${DateKeyUtils.formatQty(line.targetQty)}" +
                                                            when {
                                                                itemIsGift -> " • Gift (৳0)"
                                                                line.unitPrice > 0.0 -> " • ${DateKeyUtils.formatCurrency(itemDisp * line.unitPrice)}"
                                                                else -> ""
                                                            },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontFamily = JetBrainsMonoFamily,
                                                        color = if (itemIsGift) PrestigeGold else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                OutlinedTextField(
                                                    value = dispatchItemQtyTexts.getOrElse(idx) { "0" },
                                                    onValueChange = { if (idx < dispatchItemQtyTexts.size) dispatchItemQtyTexts[idx] = it },
                                                    label = { Text("Dispatch (${line.unit})") },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("prod_editor_dispatch_item_qty_$idx")
                                                )
                                            }
                                            FilterChip(
                                                selected = itemIsGift,
                                                onClick = {
                                                    if (idx < dispatchItemGiftFlags.size) {
                                                        dispatchItemGiftFlags[idx] = !dispatchItemGiftFlags[idx]
                                                    }
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Outlined.CardGiftcard,
                                                        contentDescription = "Mark ${line.itemName} as gift",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                },
                                                label = { Text(if (itemIsGift) "Gift (Free • ৳0)" else "Mark as Gift") },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = PrestigeGold.copy(alpha = 0.22f),
                                                    selectedLabelColor = PrestigeGold,
                                                    selectedLeadingIconColor = PrestigeGold
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("prod_editor_dispatch_item_gift_$idx")
                                            )
                                        }
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = singleDispatchText,
                                        onValueChange = { singleDispatchText = it },
                                        label = { Text("Dispatch Quantity (${unit.ifBlank { "pcs" }}) *") },
                                        supportingText = {
                                            val readyNow = (effectiveProducedQty - existingBatch.deliveredQty).coerceAtLeast(0.0)
                                            Text("Produced: ${DateKeyUtils.formatQty(effectiveProducedQty)} • Prev Deliv: ${DateKeyUtils.formatQty(existingBatch.deliveredQty)} • Ready: ${DateKeyUtils.formatQty(readyNow)}")
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("prod_editor_dispatch_single_qty_input")
                                    )
                                    FilterChip(
                                        selected = singleDispatchIsGift,
                                        onClick = { singleDispatchIsGift = !singleDispatchIsGift },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.CardGiftcard,
                                                contentDescription = "Mark dispatch as free gift",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text(if (singleDispatchIsGift) "Gift Dispatch (Free • ৳0)" else "Mark as Gift (Free)") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PrestigeGold.copy(alpha = 0.22f),
                                            selectedLabelColor = PrestigeGold,
                                            selectedLeadingIconColor = PrestigeGold
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("prod_editor_dispatch_single_gift_chip")
                                    )
                                }

                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = PrestigeGold.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("This Dispatch Amount", style = MaterialTheme.typography.labelLarge)
                                            Text(
                                                text = DateKeyUtils.formatCurrency(dispatchBreakdown.producedValue),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = PrestigeGold
                                            )
                                        }
                                        if (dispatchBreakdown.advancePaid > 0.0 || priorDeliveredValue > 0.0) {
                                            Text(
                                                text = "Advance: ${DateKeyUtils.formatCurrency(dispatchBreakdown.advancePaid)} • Prior Deliv: ${DateKeyUtils.formatCurrency(priorDeliveredValue)} • Payable COD: ${DateKeyUtils.formatCurrency(dispatchBreakdown.payableCod)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                if (savedCustomers.isNotEmpty() && !existingBatch.isLinkedToOrder) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = { delivCustomerPickerExpanded = true },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.PersonSearch,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = delivCustomerName.ifBlank { "Pick Saved Customer" },
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(imageVector = Icons.Outlined.ArrowDropDown, contentDescription = null)
                                        }
                                        DropdownMenu(
                                            expanded = delivCustomerPickerExpanded,
                                            onDismissRequest = { delivCustomerPickerExpanded = false }
                                        ) {
                                            savedCustomers.forEach { c ->
                                                DropdownMenuItem(
                                                    text = { Text("${c.name} • ${c.phone}") },
                                                    onClick = {
                                                        delivCustomerName = c.name
                                                        delivCustomerPhone = c.phone
                                                        delivAddress = c.address
                                                        delivCustomerPickerExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = delivCustomerName,
                                    onValueChange = { delivCustomerName = it.take(80) },
                                    label = { Text("Customer / Recipient Name *") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("prod_editor_deliv_customer_input")
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = delivCustomerPhone,
                                        onValueChange = { delivCustomerPhone = it.take(30) },
                                        label = { Text("Phone") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = delivAddress,
                                        onValueChange = { delivAddress = it.take(200) },
                                        label = { Text("Delivery Address") },
                                        maxLines = 2,
                                        modifier = Modifier.weight(1.3f)
                                    )
                                }

                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(0.8.dp, NeonCyan.copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.LocalShipping,
                                            contentDescription = null,
                                            tint = NeonCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (selectedExistingDeliv != null && (selectedExistingDeliv.courierName.isNotBlank() || selectedExistingDeliv.driverName.isNotBlank())) {
                                                "Full details saved in Delivery section (${selectedExistingDeliv.courierName.ifBlank { selectedExistingDeliv.driverName }}). Edit full courier, branch, challan, charge & condition details in the Delivery tab."
                                            } else {
                                                "Normal delivery option selected. Add full details (courier name, branch, challan/QR scan, delivery charge & condition settlement) in the Delivery section."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = companyChallanNo,
                                    onValueChange = { companyChallanNo = it.take(60) },
                                    label = { Text("Company Challan No (Optional)") },
                                    placeholder = { Text("e.g., CH-2026-001") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Receipt,
                                            contentDescription = null,
                                            tint = NeonCyan
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("prod_editor_company_challan_input")
                                )

                                OutlinedTextField(
                                    value = deliveryNotes,
                                    onValueChange = { deliveryNotes = it.take(300) },
                                    label = { Text("Delivery Notes (optional)") },
                                    maxLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            if (!displayedError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("production_error_banner")
                ) {
                    Text(
                        text = displayedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                OutlinedButton(
                    enabled = !isSaving,
                    onClick = {
                        val target = DateKeyUtils.parseNumber(targetQtyText)
                        val prod = effectiveProducedQty
                        val uPrice = DateKeyUtils.parseNumber(unitPriceText) ?: 0.0
                        val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey)
                        val rawSingleQc = singleQcQtyText.trim()
                        val parsedSingleQc = if (rawSingleQc.isEmpty()) 0.0 else DateKeyUtils.parseNumber(rawSingleQc)
                        val invalidItemQcIdx = if (effectiveLineItems.isNotEmpty()) {
                            effectiveLineItems.indices.firstOrNull { idx ->
                                val raw = itemQcTexts.getOrNull(idx)?.trim().orEmpty()
                                val parsed = if (raw.isEmpty()) 0.0 else DateKeyUtils.parseNumber(raw)
                                parsed == null || parsed < 0.0 || parsed > 1_000_000.0
                            }
                        } else null
                        when {
                            productName.isBlank() -> validationError = "Please enter product name."
                            target == null || target <= 0.0 || target > 1_000_000.0 ->
                                validationError = "Target quantity must be greater than 0."
                            prod < 0.0 || prod > 1_000_000.0 ->
                                validationError = "Produced quantity cannot be negative."
                            effectiveLineItems.isEmpty() && (parsedSingleQc == null || parsedSingleQc < 0.0 || parsedSingleQc > 1_000_000.0) ->
                                validationError = "QC quantity must be a valid non-negative number."
                            invalidItemQcIdx != null ->
                                validationError = "Enter a valid non-negative QC quantity for ${effectiveLineItems[invalidItemQcIdx].itemName}."
                            uPrice < 0.0 ->
                                validationError = "Unit price cannot be negative."
                            normalizedDate == null ->
                                validationError = "Date must match YYYY-MM-DD."
                            else -> {
                                validationError = null
                                dateKey = normalizedDate
                                val finalItems = if (effectiveLineItems.isNotEmpty()) {
                                    effectiveLineItems
                                } else {
                                    emptyList()
                                }
                                val finalName = if (finalItems.isNotEmpty()) {
                                    finalItems.joinToString(", ") { it.itemName }.take(100)
                                } else {
                                    productName
                                }
                                val resolvedBatchLinks = if (isDec26Date && finalItems.isEmpty()) {
                                    draftLinksToSpecs(
                                        links = batchRawMaterialLinks,
                                        baseQty = prod,
                                        expectedNature = null
                                    )
                                } else {
                                    existingBatch?.rawMaterialLinks.orEmpty()
                                }
                                val resolvedBrand = ProductionQcSyncHelper.resolveBrandType("", batchCustomerName)
                                val builtQcLines = if (finalItems.isNotEmpty()) {
                                    finalItems.mapIndexed { idx, line ->
                                        val qQty = (DateKeyUtils.parseNumber(itemQcTexts.getOrNull(idx) ?: "") ?: 0.0)
                                            .coerceAtLeast(0.0)
                                        ProductionQcLineInput(
                                            lineIndex = idx,
                                            itemName = line.itemName,
                                            itemSize = line.itemSize,
                                            brandType = line.brandType.ifBlank { resolvedBrand },
                                            unit = line.unit.ifBlank { "pcs" },
                                            producedQty = line.producedQty,
                                            qcQty = qQty,
                                            rawMaterialLinks = draftLinksToSpecs(
                                                links = itemQcLinksMap[idx].orEmpty(),
                                                baseQty = qQty,
                                                expectedNature = RawMaterialNature.COUNTABLE
                                            )
                                        )
                                    }
                                } else {
                                    val qQty = (parsedSingleQc ?: 0.0).coerceAtLeast(0.0)
                                    listOf(
                                        ProductionQcLineInput(
                                            lineIndex = 0,
                                            itemName = finalName,
                                            itemSize = "",
                                            brandType = resolvedBrand,
                                            unit = unit.ifBlank { "pcs" },
                                            producedQty = prod,
                                            qcQty = qQty,
                                            rawMaterialLinks = draftLinksToSpecs(
                                                links = singleQcMaterialLinks,
                                                baseQty = qQty,
                                                expectedNature = RawMaterialNature.COUNTABLE
                                            )
                                        )
                                    )
                                }
                                onSave(
                                    normalizedDate,
                                    finalName,
                                    batchCode,
                                    target,
                                    prod,
                                    unit.ifBlank { "pcs" },
                                    uPrice,
                                    shiftOrLine,
                                    supervisor,
                                    rawMaterialNotes,
                                    status,
                                    finalItems,
                                    batchCustomerName,
                                    pendingDailyConsumptions.values.toList(),
                                    resolvedBatchLinks,
                                    builtQcLines
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_production_button")
                ) {
                    Text(if (existingBatch == null) "Save Batch" else "Save Only")
                }

                if (existingBatch != null) {
                    Button(
                        enabled = !isSaving && (enableDeliveryOption || effectiveProducedQty > 0.0),
                        onClick = {
                            val target = DateKeyUtils.parseNumber(targetQtyText)
                            val prod = effectiveProducedQty
                            val uPrice = DateKeyUtils.parseNumber(unitPriceText) ?: 0.0
                            val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey)
                            when {
                                productName.isBlank() -> validationError = "Please enter product name."
                                target == null || target <= 0.0 || target > 1_000_000.0 ->
                                    validationError = "Target quantity must be greater than 0."
                                prod < 0.0 || prod > 1_000_000.0 ->
                                    validationError = "Produced quantity cannot be negative."
                                uPrice < 0.0 ->
                                    validationError = "Unit price cannot be negative."
                                normalizedDate == null ->
                                    validationError = "Date must match YYYY-MM-DD."
                                !enableDeliveryOption -> {
                                    if (prod <= 0.0) {
                                        validationError = "Select produced quantity > 0 or turn on Delivery Option."
                                    } else {
                                        validationError = null
                                        dateKey = normalizedDate
                                        val resolvedBatchLinks = if (isDec26Date && effectiveLineItems.isEmpty()) {
                                            draftLinksToSpecs(
                                                links = batchRawMaterialLinks,
                                                baseQty = prod,
                                                expectedNature = null
                                            )
                                        } else {
                                            existingBatch.rawMaterialLinks
                                        }
                                        val resolvedBrand = ProductionQcSyncHelper.resolveBrandType("", batchCustomerName)
                                        val builtQcLines = if (effectiveLineItems.isNotEmpty()) {
                                            effectiveLineItems.mapIndexed { idx, line ->
                                                val qQty = (DateKeyUtils.parseNumber(itemQcTexts.getOrNull(idx) ?: "") ?: 0.0)
                                                    .coerceAtLeast(0.0)
                                                ProductionQcLineInput(
                                                    lineIndex = idx,
                                                    itemName = line.itemName,
                                                    itemSize = line.itemSize,
                                                    brandType = line.brandType.ifBlank { resolvedBrand },
                                                    unit = line.unit.ifBlank { "pcs" },
                                                    producedQty = line.producedQty,
                                                    qcQty = qQty,
                                                    rawMaterialLinks = draftLinksToSpecs(
                                                        links = itemQcLinksMap[idx].orEmpty(),
                                                        baseQty = qQty,
                                                        expectedNature = RawMaterialNature.COUNTABLE
                                                    )
                                                )
                                            }
                                        } else {
                                            val qQty = (DateKeyUtils.parseNumber(singleQcQtyText) ?: 0.0).coerceAtLeast(0.0)
                                            listOf(
                                                ProductionQcLineInput(
                                                    lineIndex = 0,
                                                    itemName = productName,
                                                    itemSize = "",
                                                    brandType = resolvedBrand,
                                                    unit = unit.ifBlank { "pcs" },
                                                    producedQty = prod,
                                                    qcQty = qQty,
                                                    rawMaterialLinks = draftLinksToSpecs(
                                                        links = singleQcMaterialLinks,
                                                        baseQty = qQty,
                                                        expectedNature = RawMaterialNature.COUNTABLE
                                                    )
                                                )
                                            )
                                        }
                                        onSubmitToDelivery(
                                            normalizedDate,
                                            productName,
                                            batchCode,
                                            target,
                                            prod,
                                            unit.ifBlank { "pcs" },
                                            uPrice,
                                            shiftOrLine,
                                            supervisor,
                                            rawMaterialNotes,
                                            effectiveLineItems,
                                            batchCustomerName,
                                            pendingDailyConsumptions.values.toList(),
                                            null,
                                            resolvedBatchLinks,
                                            builtQcLines
                                        )
                                    }
                                }
                                else -> {
                                    val normalizedDispatchDate = DateKeyUtils.normalizeDateKey(dispatchDateKey)
                                    val parsedDispatchItems = if (effectiveLineItems.isNotEmpty()) {
                                        effectiveLineItems.mapIndexed { idx, line ->
                                            val q = DateKeyUtils.parseNumber(dispatchItemQtyTexts.getOrNull(idx) ?: "") ?: -1.0
                                            if (q < 0.0) {
                                                validationError = "Enter valid dispatch quantity for ${line.itemName}."
                                                return@Button
                                            }
                                            val isGift = dispatchItemGiftFlags.getOrNull(idx) ?: line.gift
                                            DeliveryLineItem(
                                                itemName = line.itemName,
                                                itemSize = line.itemSize,
                                                brandType = line.brandType,
                                                qty = q,
                                                unit = line.unit,
                                                unitPrice = if (isGift) 0.0 else line.unitPrice,
                                                gift = isGift
                                            )
                                        }
                                    } else if (singleDispatchIsGift) {
                                        val singleQ = DateKeyUtils.parseNumber(singleDispatchText) ?: -1.0
                                        if (singleQ < 0.0) {
                                            validationError = "Enter valid dispatch quantity."
                                            return@Button
                                        }
                                        listOf(
                                            DeliveryLineItem(
                                                itemName = productName.ifBlank { existingBatch.productName },
                                                qty = singleQ,
                                                unit = unit.ifBlank { "pcs" },
                                                unitPrice = 0.0,
                                                gift = true
                                            )
                                        )
                                    } else emptyList()

                                    val totalDispatched = if (parsedDispatchItems.isNotEmpty()) {
                                        parsedDispatchItems.sumOf { it.qty }
                                    } else {
                                        DateKeyUtils.parseNumber(singleDispatchText) ?: -1.0
                                    }

                                    val calcBreakdown = ProductionPriceCalculator.calculateDispatch(
                                        batch = previewBatch,
                                        dispatchQty = totalDispatched.coerceAtLeast(0.0),
                                        dispatchItems = parsedDispatchItems,
                                        alreadyDeliveredValue = priorDeliveredValue,
                                        orderRemainingDue = orderRemainingDue
                                    )
                                    val preservedCod = selectedExistingDeliv?.codAmount ?: calcBreakdown.payableCod.coerceAtLeast(0.0)
                                    val preservedCondAmt = if (conditionEnabled) {
                                        selectedExistingDeliv?.conditionAmount?.takeIf { it > 0.0 }
                                            ?: calcBreakdown.payableCod.coerceAtLeast(0.0)
                                    } else 0.0
                                    val preservedCondReceived = conditionEnabled && (selectedExistingDeliv?.conditionReceived == true)
                                    val preservedCondReceivedDate = if (preservedCondReceived) {
                                        selectedExistingDeliv?.conditionReceivedDate.orEmpty()
                                    } else ""

                                    when {
                                        normalizedDispatchDate == null ->
                                            validationError = "Dispatch date must match YYYY-MM-DD."
                                        totalDispatched <= 0.0 || totalDispatched > 1_000_000.0 ->
                                            validationError = "Dispatch quantity must be greater than 0."
                                        delivCustomerName.isBlank() ->
                                            validationError = "Customer / Recipient name is required for delivery."
                                        else -> {
                                            validationError = null
                                            dateKey = normalizedDate
                                            val effProd = maxOf(prod, totalDispatched)
                                            val resolvedBatchLinks = if (isDec26Date && effectiveLineItems.isEmpty()) {
                                                draftLinksToSpecs(
                                                    links = batchRawMaterialLinks,
                                                    baseQty = effProd,
                                                    expectedNature = null
                                                )
                                            } else {
                                                existingBatch.rawMaterialLinks
                                            }
                                            val resolvedBrand = ProductionQcSyncHelper.resolveBrandType("", batchCustomerName)
                                            val builtQcLines = if (effectiveLineItems.isNotEmpty()) {
                                                effectiveLineItems.mapIndexed { idx, line ->
                                                    val qQty = (DateKeyUtils.parseNumber(itemQcTexts.getOrNull(idx) ?: "") ?: 0.0)
                                                        .coerceAtLeast(0.0)
                                                    ProductionQcLineInput(
                                                        lineIndex = idx,
                                                        itemName = line.itemName,
                                                        itemSize = line.itemSize,
                                                        brandType = line.brandType.ifBlank { resolvedBrand },
                                                        unit = line.unit.ifBlank { "pcs" },
                                                        producedQty = line.producedQty,
                                                        qcQty = qQty,
                                                        rawMaterialLinks = draftLinksToSpecs(
                                                            links = itemQcLinksMap[idx].orEmpty(),
                                                            baseQty = qQty,
                                                            expectedNature = RawMaterialNature.COUNTABLE
                                                        )
                                                    )
                                                }
                                            } else {
                                                val qQty = (DateKeyUtils.parseNumber(singleQcQtyText) ?: 0.0).coerceAtLeast(0.0)
                                                listOf(
                                                    ProductionQcLineInput(
                                                        lineIndex = 0,
                                                        itemName = productName,
                                                        itemSize = "",
                                                        brandType = resolvedBrand,
                                                        unit = unit.ifBlank { "pcs" },
                                                        producedQty = effProd,
                                                        qcQty = qQty,
                                                        rawMaterialLinks = draftLinksToSpecs(
                                                            links = singleQcMaterialLinks,
                                                            baseQty = qQty,
                                                            expectedNature = RawMaterialNature.COUNTABLE
                                                        )
                                                    )
                                                )
                                            }
                                            onSubmitToDelivery(
                                                normalizedDate,
                                                productName,
                                                batchCode,
                                                target,
                                                effProd,
                                                unit.ifBlank { "pcs" },
                                                uPrice,
                                                shiftOrLine,
                                                supervisor,
                                                rawMaterialNotes,
                                                effectiveLineItems,
                                                batchCustomerName,
                                                pendingDailyConsumptions.values.toList(),
                                                ProductionDeliveryDraft(
                                                    dispatchDateKey = normalizedDispatchDate,
                                                    dispatchedQty = totalDispatched,
                                                    dispatchedItems = parsedDispatchItems.filter { it.qty > 0.0 },
                                                    targetDeliveryId = selectedTargetDeliveryId,
                                                    customerName = delivCustomerName,
                                                    customerPhone = delivCustomerPhone,
                                                    deliveryAddress = delivAddress,
                                                    deliveryMedia = deliveryMedia,
                                                    driverName = selectedExistingDeliv?.driverName.orEmpty(),
                                                    vehicleNote = selectedExistingDeliv?.vehicleNote.orEmpty(),
                                                    courierName = selectedExistingDeliv?.courierName.orEmpty(),
                                                    courierBranch = selectedExistingDeliv?.courierBranch.orEmpty(),
                                                    courierSlipNo = selectedExistingDeliv?.courierSlipNo.orEmpty(),
                                                    companyChallanNo = companyChallanNo,
                                                    conditionEnabled = conditionEnabled,
                                                    conditionAmount = preservedCondAmt.coerceAtLeast(0.0),
                                                    conditionReceived = preservedCondReceived,
                                                    conditionReceivedDate = preservedCondReceivedDate,
                                                    deliveryAmount = calcBreakdown.producedValue,
                                                    codAmount = preservedCod.coerceAtLeast(0.0),
                                                    deliveryFee = selectedExistingDeliv?.deliveryFee ?: 0.0,
                                                    courierChargePayer = selectedExistingDeliv?.chargePayer ?: CourierChargePayer.COMPANY,
                                                    notes = deliveryNotes
                                                ),
                                                resolvedBatchLinks,
                                                builtQcLines
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("editor_submit_delivery_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.LocalShipping,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = when {
                                enableDeliveryOption && selectedExistingDeliv != null ->
                                    "Update #${selectedExistingDeliv.dispatchNumber}"
                                enableDeliveryOption ->
                                    "Dispatch #$nextDispatchNumber"
                                existingBatch.readyToDeliverQty > 0.0 -> "Dispatch Ready"
                                existingBatch.isSubmittedToDelivery -> "New / Edit Deliv"
                                else -> "Delivery Option"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toUtcMillis(dateKey)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            dateKey = DateKeyUtils.fromUtcMillis(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDispatchDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toUtcMillis(dispatchDateKey)
        )
        DatePickerDialog(
            onDismissRequest = { showDispatchDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            dispatchDateKey = DateKeyUtils.fromUtcMillis(millis)
                        }
                        showDispatchDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDispatchDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
    if (pickerTargetItemIdx != null) {
        val targetIdx = pickerTargetItemIdx!!
        val targetLine = if (targetIdx >= 0) lineItems.getOrNull(targetIdx) else null
        val initItem = targetLine?.itemName ?: productName
        val initBrand = targetLine?.brandType.orEmpty()
        val initUnit = targetLine?.unit ?: unit
        val neededQty = if (targetLine != null) {
            val curEntered = DateKeyUtils.parseNumber(itemProducedTexts.getOrNull(targetIdx) ?: "") ?: 0.0
            (targetLine.targetQty - curEntered).coerceAtLeast(0.0)
        } else {
            val curEntered = DateKeyUtils.parseNumber(producedQtyText) ?: 0.0
            (parsedTarget - curEntered).coerceAtLeast(0.0)
        }
        DailyProductionPickerDialog(
            customerName = batchCustomerName,
            initialItemName = initItem,
            initialBrandType = initBrand,
            targetNeededQty = neededQty,
            unit = initUnit,
            pools = dailyProductionPools,
            allowManualFallback = true,
            onDismiss = { pickerTargetItemIdx = null },
            onSwitchToManual = {
                suppressAutoPickerOnTap = true
                pickerTargetItemIdx = null
            },
            onApply = { chosenPool, chosenQty, preferredLogId ->
                if (targetIdx >= 0 && targetIdx < itemProducedTexts.size && targetLine != null) {
                    val prev = DateKeyUtils.parseNumber(itemProducedTexts[targetIdx]) ?: 0.0
                    val nextQty = prev + chosenQty
                    itemProducedTexts[targetIdx] = DateKeyUtils.formatQty(nextQty)
                    val key = "${chosenPool.poolKey}::${targetLine.itemName.trim().lowercase()}"
                    val existingCons = pendingDailyConsumptions[key]
                    pendingDailyConsumptions[key] = DailyProductionConsumption(
                        itemName = chosenPool.itemName,
                        brandType = chosenPool.brandType,
                        customerName = chosenPool.customerName,
                        qtyToUse = ((existingCons?.qtyToUse ?: 0.0) + chosenQty).coerceAtMost(chosenPool.totalAvailableQty),
                        preferredLogId = preferredLogId ?: existingCons?.preferredLogId
                    )
                } else {
                    if (productName.isBlank()) {
                        productName = chosenPool.itemName
                        suppressProdSuggestionsForName = chosenPool.itemName
                        if (unit.isBlank() || unit == "pcs") unit = chosenPool.unit
                    }
                    val prev = DateKeyUtils.parseNumber(producedQtyText) ?: 0.0
                    val nextQty = prev + chosenQty
                    producedQtyText = DateKeyUtils.formatQty(nextQty)
                    status = when {
                        nextQty >= parsedTarget && parsedTarget > 0 -> ProductionStatus.COMPLETED
                        nextQty > 0.0 -> ProductionStatus.IN_PROGRESS
                        else -> ProductionStatus.PLANNED
                    }
                    val key = chosenPool.poolKey
                    val existingCons = pendingDailyConsumptions[key]
                    pendingDailyConsumptions[key] = DailyProductionConsumption(
                        itemName = chosenPool.itemName,
                        brandType = chosenPool.brandType,
                        customerName = chosenPool.customerName,
                        qtyToUse = ((existingCons?.qtyToUse ?: 0.0) + chosenQty).coerceAtMost(chosenPool.totalAvailableQty),
                        preferredLogId = preferredLogId ?: existingCons?.preferredLogId
                    )
                }
                pickerTargetItemIdx = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogProductionRunSheet(
    batch: ProductionBatch,
    existingDeliveries: List<DeliveryRecord> = emptyList(),
    dailyProductionPools: List<DailyProductionPoolSummary> = emptyList(),
    defaultDateKey: String,
    isSaving: Boolean,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onSaveRun: (
        runDate: String,
        runLines: List<ProductionRunEntry>,
        shiftOrLine: String,
        supervisor: String,
        notes: String,
        dailyProdConsumptions: List<DailyProductionConsumption>,
        dispatchAfterSave: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )
    var runDate by remember(batch, defaultDateKey) {
        mutableStateOf(DateKeyUtils.normalizeDateKey(defaultDateKey) ?: DateKeyUtils.todayKey())
    }
    var showDatePicker by remember { mutableStateOf(false) }

    val itemRunTexts = remember(batch) {
        mutableStateListOf<String>().apply {
            batch.items.forEach { line ->
                val rem = line.remainingToProduceQty
                add(if (rem > 0.0) DateKeyUtils.formatQty(rem) else "0")
            }
        }
    }
    var singleRunQtyText by remember(batch) {
        val rem = (batch.targetQty - batch.producedQty).coerceAtLeast(0.0)
        mutableStateOf(if (rem > 0.0) DateKeyUtils.formatQty(rem) else "0")
    }
    var shiftOrLine by remember(batch) { mutableStateOf(batch.shiftOrLine) }
    var supervisor by remember(batch) { mutableStateOf(batch.supervisor) }
    var notes by remember { mutableStateOf("") }
    var pickerTargetIdx by remember { mutableStateOf<Int?>(null) }
    var suppressAutoPickerOnTap by remember(batch) { mutableStateOf(false) }
    val pendingDailyConsumptions = remember(batch) {
        mutableStateMapOf<String, DailyProductionConsumption>()
    }
    var validationError by remember { mutableStateOf<String?>(null) }
    val displayedError = validationError?.takeIf { it.isNotBlank() } ?: saveError?.takeIf { it.isNotBlank() }

    val runQtyThisRound = if (batch.items.isNotEmpty()) {
        batch.items.indices.sumOf { idx ->
            (DateKeyUtils.parseNumber(itemRunTexts.getOrNull(idx) ?: "") ?: 0.0).coerceAtLeast(0.0)
        }
    } else {
        (DateKeyUtils.parseNumber(singleRunQtyText) ?: 0.0).coerceAtLeast(0.0)
    }
    val projectedProduced = batch.producedQty + runQtyThisRound
    val projectedReady = (projectedProduced - batch.deliveredQty).coerceAtLeast(0.0)

    fun fillRemainingFraction(fraction: Float) {
        if (batch.items.isNotEmpty()) {
            batch.items.forEachIndexed { idx, line ->
                val q = (line.remainingToProduceQty * fraction).coerceAtLeast(0.0)
                if (idx < itemRunTexts.size) {
                    itemRunTexts[idx] = DateKeyUtils.formatQty(q)
                }
            }
        } else {
            val rem = (batch.targetQty - batch.producedQty).coerceAtLeast(0.0)
            singleRunQtyText = DateKeyUtils.formatQty((rem * fraction).coerceAtLeast(0.0))
        }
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
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 16.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val sortedDelivs = remember(existingDeliveries) {
                existingDeliveries.sortedWith(
                    compareBy<DeliveryRecord> { it.dispatchNumber }.thenBy { it.dateKey }
                )
            }
            val alreadyProducedOnRunDate = remember(batch, runDate) {
                batch.producedQtyOnDate(runDate)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Log Production Run #${batch.productionRuns.size + 1}",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_log_run_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close log run editor"
                    )
                }
            }
            Text(
                text = "${batch.productName}${if (batch.customerName.isNotBlank()) " • ${batch.customerName}" else ""}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Same-Invoice Order, Previous Deliveries (Qty & Date), Due & Already Produced on Run Date
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Total Order: ${DateKeyUtils.formatQty(batch.targetQty)} ${batch.unit}",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFamily
                        )
                        Text(
                            text = "Order Due: ${DateKeyUtils.formatQty(batch.orderRemainingDueQty)} ${batch.unit}",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFamily,
                            color = if (batch.orderRemainingDueQty > 0.0) PrestigeGold else NeonEmerald
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Prev Delivered: ${DateKeyUtils.formatQty(batch.deliveredQty)} ${batch.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = NeonEmerald
                        )
                        Text(
                            text = "Prod on ${DateKeyUtils.formatDisplay(runDate)}: ${DateKeyUtils.formatQty(alreadyProducedOnRunDate)} ${batch.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = NeonCyan
                        )
                    }
                    if (sortedDelivs.isNotEmpty()) {
                        val timeline = sortedDelivs.joinToString(", ") { d ->
                            val q = if (d.totalDispatchedQty > 0.0) d.totalDispatchedQty else d.items.sumOf { it.qty }
                            "${DateKeyUtils.formatDisplay(d.dateKey)}: ${DateKeyUtils.formatQty(q)} ${batch.unit}"
                        }
                        Text(
                            text = "Delivery Dates: $timeline",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = runDate,
                onValueChange = { runDate = it.take(10) },
                label = { Text("Production Date (YYYY-MM-DD) *") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = "Pick run date"
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("log_run_date_input")
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                FilterChip(
                    selected = false,
                    onClick = { fillRemainingFraction(1f) },
                    label = { Text("All Remaining") }
                )
                FilterChip(
                    selected = false,
                    onClick = { fillRemainingFraction(0.5f) },
                    label = { Text("50% Remaining") }
                )
                FilterChip(
                    selected = false,
                    onClick = { fillRemainingFraction(0.25f) },
                    label = { Text("25%") }
                )
                FilterChip(
                    selected = false,
                    onClick = { fillRemainingFraction(0f) },
                    label = { Text("Clear") }
                )
            }

            if (batch.items.isNotEmpty()) {
                Text("Produced Qty for This Run", style = MaterialTheme.typography.labelLarge)
                batch.items.forEachIndexed { idx, line ->
                    val metaParts = listOfNotNull(
                        line.itemSize.takeIf { it.isNotBlank() },
                        line.brandType.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    val metaSuffix = if (metaParts.isNotBlank()) " ($metaParts)" else ""
                    val itemOnDate = batch.producedQtyForItemOnDate(line.itemName, runDate)
                    val itemPoolMatch = remember(batch.customerName, line.itemName, line.brandType, dailyProductionPools) {
                        DailyProductionPoolCalculator.findMatchingPool(
                            pools = dailyProductionPools,
                            customerName = batch.customerName,
                            itemName = line.itemName,
                            brandType = line.brandType
                        )
                    }
                    val itemPoolAvail = itemPoolMatch?.totalAvailableQty ?: 0.0
                    val itemRunInteraction = remember(idx) { MutableInteractionSource() }
                    LaunchedEffect(itemRunInteraction, itemPoolAvail, suppressAutoPickerOnTap) {
                        if (itemPoolAvail > 0.001 && !suppressAutoPickerOnTap) {
                            itemRunInteraction.interactions.collect { interaction ->
                                if (interaction is PressInteraction.Release) {
                                    pickerTargetIdx = idx
                                }
                            }
                        }
                    }
                    val itemDelivTimeline = sortedDelivs.mapNotNull { deliv ->
                        val matched = deliv.items
                            .filter { it.itemName.trim().equals(line.itemName.trim(), ignoreCase = true) }
                            .sumOf { it.qty }
                        val q = when {
                            matched > 0.0 -> matched
                            deliv.items.isEmpty() && batch.items.size == 1 && deliv.totalDispatchedQty > 0.0 ->
                                deliv.totalDispatchedQty
                            else -> 0.0
                        }
                        if (q > 0.0) "${DateKeyUtils.formatDisplay(deliv.dateKey)}: ${DateKeyUtils.formatQty(q)}" else null
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1.35f)) {
                            Text(
                                text = "${idx + 1}. ${line.itemName}$metaSuffix",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Order ${DateKeyUtils.formatQty(line.targetQty)} • Due ${DateKeyUtils.formatQty(line.orderRemainingDueQty)} • Unprod ${DateKeyUtils.formatQty(line.remainingToProduceQty)} ${line.unit}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = PrestigeGold
                            )
                            Text(
                                text = "Total Prod ${DateKeyUtils.formatQty(line.producedQty)} • On ${DateKeyUtils.formatDisplay(runDate)}: ${DateKeyUtils.formatQty(itemOnDate)} ${line.unit}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = NeonCyan
                            )
                            if (itemPoolAvail > 0.001) {
                                Text(
                                    text = "Daily Prod Ready: ${DateKeyUtils.formatQty(itemPoolAvail)} ${itemPoolMatch?.unit ?: line.unit} (tap to pick)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonEmerald,
                                    modifier = Modifier.clickable { pickerTargetIdx = idx }
                                )
                            }
                            if (line.deliveredQty > 0.0 || itemDelivTimeline.isNotEmpty()) {
                                val datesPart = if (itemDelivTimeline.isNotEmpty()) " (${itemDelivTimeline.joinToString(", ")})" else ""
                                Text(
                                    text = "Prev Deliv: ${DateKeyUtils.formatQty(line.deliveredQty)} ${line.unit}$datesPart",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonEmerald
                                )
                            }
                        }
                        OutlinedTextField(
                            value = itemRunTexts.getOrElse(idx) { "0" },
                            onValueChange = { if (idx < itemRunTexts.size) itemRunTexts[idx] = it },
                            interactionSource = itemRunInteraction,
                            label = { Text("+Prod (${line.unit})") },
                            trailingIcon = if (dailyProductionPools.any { it.totalAvailableQty > 0.001 }) {
                                {
                                    IconButton(
                                        onClick = { pickerTargetIdx = idx },
                                        modifier = Modifier.testTag("log_run_daily_picker_btn_$idx")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Inventory2,
                                            contentDescription = "Pick ${line.itemName} from Daily Production",
                                            tint = if (itemPoolAvail > 0.001) NeonEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1.0f)
                                .testTag("log_run_item_qty_$idx")
                        )
                    }
                }
            } else {
                val singleRunPoolMatch = remember(batch.customerName, batch.productName, dailyProductionPools) {
                    DailyProductionPoolCalculator.findMatchingPool(
                        pools = dailyProductionPools,
                        customerName = batch.customerName,
                        itemName = batch.productName,
                        brandType = ""
                    )
                }
                val singleRunPoolAvail = singleRunPoolMatch?.totalAvailableQty ?: 0.0
                val singleRunInteraction = remember { MutableInteractionSource() }
                LaunchedEffect(singleRunInteraction, singleRunPoolAvail, suppressAutoPickerOnTap) {
                    if (singleRunPoolAvail > 0.001 && !suppressAutoPickerOnTap) {
                        singleRunInteraction.interactions.collect { interaction ->
                            if (interaction is PressInteraction.Release) {
                                pickerTargetIdx = -1
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = singleRunQtyText,
                    onValueChange = { singleRunQtyText = it },
                    interactionSource = singleRunInteraction,
                    label = { Text("Add Produced Qty (${batch.unit}) *") },
                    trailingIcon = if (dailyProductionPools.any { it.totalAvailableQty > 0.001 }) {
                        {
                            IconButton(
                                onClick = { pickerTargetIdx = -1 },
                                modifier = Modifier.testTag("log_run_single_daily_picker_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Inventory2,
                                    contentDescription = "Pick from Daily Production",
                                    tint = if (singleRunPoolAvail > 0.001) NeonEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else null,
                    supportingText = {
                        val remProd = (batch.targetQty - batch.producedQty).coerceAtLeast(0.0)
                        val poolNote = if (singleRunPoolAvail > 0.001) {
                            " • Daily Prod Ready: ${DateKeyUtils.formatQty(singleRunPoolAvail)} ${singleRunPoolMatch?.unit ?: batch.unit}"
                        } else ""
                        Text("Order: ${DateKeyUtils.formatQty(batch.targetQty)} • Prev Deliv: ${DateKeyUtils.formatQty(batch.deliveredQty)} • Order Due: ${DateKeyUtils.formatQty(batch.orderRemainingDueQty)} • Unproduced: ${DateKeyUtils.formatQty(remProd)}$poolNote")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("log_run_single_qty_input")
                )
            }

            if (pendingDailyConsumptions.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = NeonEmerald.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Pulling from Daily Production Pool:",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonEmerald
                        )
                        pendingDailyConsumptions.values.forEach { cons ->
                            Text(
                                text = "• ${cons.itemName}: ${DateKeyUtils.formatQty(cons.qtyToUse)} (${cons.brandType.ifBlank { "Pool" }})",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = NeonCyan.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("This Run Qty", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "+${DateKeyUtils.formatQty(runQtyThisRound)} ${batch.unit}",
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Total Produced: ${DateKeyUtils.formatQty(projectedProduced)} / ${DateKeyUtils.formatQty(batch.targetQty)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily
                        )
                        Text(
                            text = "Ready to Dispatch: ${DateKeyUtils.formatQty(projectedReady)} ${batch.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = NeonEmerald
                        )
                    }
                }
            }

            val projectedExcessItems = if (batch.items.isNotEmpty()) {
                batch.items.mapIndexed { idx, line ->
                    val add = DateKeyUtils.parseNumber(itemRunTexts.getOrNull(idx) ?: "")?.coerceAtLeast(0.0) ?: 0.0
                    line.copy(producedQty = (line.producedQty + add).coerceAtLeast(0.0))
                }
            } else {
                emptyList()
            }
            val projectedExcessEntries = ExcessProductionCarryoverCalculator.calculateEntries(
                batchId = batch.id,
                productName = batch.productName,
                customerName = batch.customerName,
                targetQty = batch.targetQty,
                producedQty = projectedProduced,
                deliveredQty = batch.deliveredQty,
                unit = batch.unit,
                items = projectedExcessItems
            )
            if (projectedExcessEntries.isNotEmpty()) {
                val totalExcess = projectedExcessEntries.sumOf { it.excessQty }
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = CyberPurple.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CyberPurple.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("log_run_excess_carryover_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Extra Above Order -> Auto Daily Production (+${DateKeyUtils.formatQty(totalExcess)} ${batch.unit})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = CyberPurple
                        )
                        projectedExcessEntries.forEach { entry ->
                            val dest = if (entry.isNonBranded) {
                                "Non Branded Pool"
                            } else {
                                "${entry.customerName} (Branded)"
                            }
                            Text(
                                text = "• ${entry.itemName}: +${DateKeyUtils.formatQty(entry.excessQty)} ${entry.unit} -> $dest",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = shiftOrLine,
                    onValueChange = { shiftOrLine = it.take(60) },
                    label = { Text("Shift / Line") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = supervisor,
                    onValueChange = { supervisor = it.take(60) },
                    label = { Text("Supervisor") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(200) },
                label = { Text("Run Notes (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (!displayedError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = displayedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            fun validateAndSubmit(dispatchAfterSave: Boolean) {
                val normalizedDate = DateKeyUtils.normalizeDateKey(runDate)
                if (normalizedDate == null) {
                    validationError = "Date must match YYYY-MM-DD."
                    return
                }
                val entries = if (batch.items.isNotEmpty()) {
                    batch.items.mapIndexedNotNull { idx, line ->
                        val q = DateKeyUtils.parseNumber(itemRunTexts.getOrNull(idx) ?: "") ?: -1.0
                        if (q < 0.0) {
                            validationError = "Enter a valid quantity for ${line.itemName}."
                            return
                        }
                        if (q > 0.0) {
                            ProductionRunEntry(
                                runDate = normalizedDate,
                                itemName = line.itemName,
                                itemSize = line.itemSize,
                                brandType = line.brandType,
                                qty = q,
                                unit = line.unit,
                                shiftOrLine = shiftOrLine,
                                supervisor = supervisor,
                                notes = notes
                            )
                        } else null
                    }
                } else {
                    val q = DateKeyUtils.parseNumber(singleRunQtyText) ?: -1.0
                    if (q <= 0.0 || q > 1_000_000.0) {
                        validationError = "Enter a run quantity greater than 0."
                        return
                    }
                    listOf(
                        ProductionRunEntry(
                            runDate = normalizedDate,
                            itemName = batch.productName,
                            qty = q,
                            unit = batch.unit,
                            shiftOrLine = shiftOrLine,
                            supervisor = supervisor,
                            notes = notes
                        )
                    )
                }
                if (entries.isEmpty()) {
                    validationError = "Enter at least one quantity greater than 0."
                    return
                }
                validationError = null
                onSaveRun(
                    normalizedDate,
                    entries,
                    shiftOrLine,
                    supervisor,
                    notes,
                    pendingDailyConsumptions.values.toList(),
                    dispatchAfterSave
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                OutlinedButton(
                    enabled = !isSaving && runQtyThisRound > 0.0,
                    onClick = { validateAndSubmit(false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_production_run_button")
                ) {
                    Text("Save Run")
                }
                Button(
                    enabled = !isSaving && runQtyThisRound > 0.0,
                    onClick = { validateAndSubmit(true) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonCyan,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("save_and_dispatch_run_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.LocalShipping,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("Save & Dispatch", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toUtcMillis(runDate)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            runDate = DateKeyUtils.fromUtcMillis(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (pickerTargetIdx != null) {
        val targetIdx = pickerTargetIdx!!
        val targetLine = if (targetIdx >= 0) batch.items.getOrNull(targetIdx) else null
        val initItem = targetLine?.itemName ?: batch.productName
        val initBrand = targetLine?.brandType.orEmpty()
        val initUnit = targetLine?.unit ?: batch.unit
        val neededQty = targetLine?.remainingToProduceQty ?: (batch.targetQty - batch.producedQty).coerceAtLeast(0.0)
        DailyProductionPickerDialog(
            customerName = batch.customerName,
            initialItemName = initItem,
            initialBrandType = initBrand,
            targetNeededQty = neededQty,
            unit = initUnit,
            pools = dailyProductionPools,
            allowManualFallback = true,
            onDismiss = { pickerTargetIdx = null },
            onSwitchToManual = {
                suppressAutoPickerOnTap = true
                pickerTargetIdx = null
            },
            onApply = { chosenPool, chosenQty, preferredLogId ->
                if (targetIdx >= 0 && targetIdx < itemRunTexts.size && targetLine != null) {
                    itemRunTexts[targetIdx] = DateKeyUtils.formatQty(chosenQty)
                    val key = "${chosenPool.poolKey}::${targetLine.itemName.trim().lowercase()}"
                    pendingDailyConsumptions[key] = DailyProductionConsumption(
                        itemName = chosenPool.itemName,
                        brandType = chosenPool.brandType,
                        customerName = chosenPool.customerName,
                        qtyToUse = chosenQty.coerceAtMost(chosenPool.totalAvailableQty),
                        preferredLogId = preferredLogId
                    )
                } else {
                    singleRunQtyText = DateKeyUtils.formatQty(chosenQty)
                    pendingDailyConsumptions[chosenPool.poolKey] = DailyProductionConsumption(
                        itemName = chosenPool.itemName,
                        brandType = chosenPool.brandType,
                        customerName = chosenPool.customerName,
                        qtyToUse = chosenQty.coerceAtMost(chosenPool.totalAvailableQty),
                        preferredLogId = preferredLogId
                    )
                }
                pickerTargetIdx = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubmitProductionToDeliverySheet(
    batch: ProductionBatch,
    existingDeliveries: List<DeliveryRecord> = emptyList(),
    orderRemainingDue: Double? = null,
    savedCustomers: List<CustomerProfile>,
    savedItems: List<SavedItem> = emptyList(),
    customerItemPresets: List<CustomerItemPreset> = emptyList(),
    allRegularPrices: List<RegularPriceItem> = emptyList(),
    defaultDateKey: String = DateKeyUtils.todayKey(),
    isSaving: Boolean,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onSubmit: (
        dispatchDateKey: String,
        dispatchedQty: Double,
        dispatchedItems: List<DeliveryLineItem>,
        targetDeliveryId: String?,
        producedQtyOverride: Double?,
        updatedProductionItems: List<ProductionLineItem>?,
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        deliveryMedia: DeliveryMedia,
        driverName: String,
        vehicleNote: String,
        courierName: String,
        courierBranch: String,
        courierSlipNo: String,
        companyChallanNo: String,
        conditionEnabled: Boolean,
        conditionAmount: Double,
        conditionReceived: Boolean,
        conditionReceivedDate: String,
        deliveryAmount: Double,
        codAmount: Double,
        deliveryFee: Double,
        courierChargePayer: CourierChargePayer,
        paymentTerm: DeliveryPaymentTerm,
        paidAmount: Double,
        dueAmount: Double,
        paymentMethod: String,
        collectedBy: String,
        chequeNumber: String,
        chequePersonName: String,
        notes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )
    val sortedDispatches = remember(existingDeliveries) {
        existingDeliveries.sortedWith(
            compareBy<DeliveryRecord> { it.dispatchNumber }
                .thenBy { it.dateKey }
                .thenBy { it.id }
        )
    }

    var selectedTargetDeliveryId by remember(batch.id) { mutableStateOf<String?>(null) }
    val selectedExistingDeliv = sortedDispatches.firstOrNull { it.id == selectedTargetDeliveryId }
    val nextDispatchNumber = (sortedDispatches.maxOfOrNull { it.dispatchNumber } ?: sortedDispatches.size) + 1

    var dispatchDateKey by remember(batch.id, selectedTargetDeliveryId, defaultDateKey) {
        mutableStateOf(
            selectedExistingDeliv?.dateKey?.ifBlank { null }
                ?: DateKeyUtils.normalizeDateKey(defaultDateKey)
                ?: DateKeyUtils.normalizeDateKey(batch.dateKey)
                ?: DateKeyUtils.todayKey()
        )
    }
    var showDispatchDatePicker by remember { mutableStateOf(false) }

    val itemQtyTexts = remember(batch.id, selectedTargetDeliveryId) {
        mutableStateListOf<String>().apply {
            if (selectedExistingDeliv != null && selectedExistingDeliv.items.isNotEmpty()) {
                val byName = selectedExistingDeliv.items.associateBy { it.itemName.trim().lowercase() }
                batch.items.forEachIndexed { idx, line ->
                    val prev = byName[line.itemName.trim().lowercase()] ?: selectedExistingDeliv.items.getOrNull(idx)
                    add(DateKeyUtils.formatQty(prev?.qty ?: 0.0))
                }
            } else {
                batch.items.forEach { line ->
                    val initial = when {
                        line.readyToDeliverQty > 0.0 -> line.readyToDeliverQty
                        line.remainingToProduceQty > 0.0 -> line.remainingToProduceQty
                        else -> 0.0
                    }
                    add(DateKeyUtils.formatQty(initial))
                }
            }
        }
    }
    val itemGiftFlags = remember(batch.id, selectedTargetDeliveryId) {
        mutableStateListOf<Boolean>().apply {
            if (selectedExistingDeliv != null && selectedExistingDeliv.items.isNotEmpty()) {
                val byName = selectedExistingDeliv.items.associateBy { it.itemName.trim().lowercase() }
                batch.items.forEachIndexed { idx, line ->
                    val prev = byName[line.itemName.trim().lowercase()] ?: selectedExistingDeliv.items.getOrNull(idx)
                    add(prev?.gift ?: line.gift)
                }
            } else {
                batch.items.forEach { line -> add(line.gift) }
            }
        }
    }
    var singleDispatchText by remember(batch.id, selectedTargetDeliveryId) {
        val initial = if (selectedExistingDeliv != null) {
            selectedExistingDeliv.totalDispatchedQty.takeIf { it > 0.0 } ?: batch.producedQty
        } else {
            when {
                batch.readyToDeliverQty > 0.0 -> batch.readyToDeliverQty
                (batch.targetQty - batch.deliveredQty) > 0.0 -> (batch.targetQty - batch.deliveredQty).coerceAtLeast(0.0)
                else -> batch.targetQty
            }
        }
        mutableStateOf(DateKeyUtils.formatQty(initial))
    }
    var singleDispatchIsGift by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.hasGiftItem == true && batch.items.isEmpty() && (selectedExistingDeliv?.items?.size ?: 0) <= 1)
    }

    val extraDeliveryItems = remember(batch.id, selectedTargetDeliveryId) {
        mutableStateListOf<DeliveryLineItem>().apply {
            if (selectedExistingDeliv != null && selectedExistingDeliv.items.isNotEmpty()) {
                val baseNamesLower = if (batch.items.isNotEmpty()) {
                    batch.items.map { it.itemName.trim().lowercase() }.toSet()
                } else {
                    setOf(batch.productName.trim().lowercase())
                }
                selectedExistingDeliv.items.forEach { dItem ->
                    if (dItem.itemName.trim().lowercase() !in baseNamesLower) {
                        add(dItem)
                    }
                }
            }
        }
    }
    var showAddExtraInDispatch by remember(batch.id, selectedTargetDeliveryId) { mutableStateOf(false) }

    val baseDerivedUnitPrice = remember(batch) {
        when {
            batch.unitPrice > 0.0 -> batch.unitPrice
            batch.orderTotalAmount > 0.0 && batch.targetQty > 0.0 -> batch.orderTotalAmount / batch.targetQty
            batch.codAmount > 0.0 && batch.targetQty > 0.0 -> (batch.codAmount + batch.orderPaidAmount) / batch.targetQty
            else -> 0.0
        }
    }

    val dispatchLineItems = if (batch.items.isNotEmpty()) {
        batch.items.mapIndexed { idx, line ->
            val q = DateKeyUtils.parseNumber(itemQtyTexts.getOrNull(idx) ?: "")?.coerceAtLeast(0.0) ?: 0.0
            val isGift = itemGiftFlags.getOrNull(idx) ?: line.gift
            DeliveryLineItem(
                itemName = line.itemName,
                itemSize = line.itemSize,
                brandType = line.brandType,
                qty = q,
                unit = line.unit,
                unitPrice = if (isGift) 0.0 else line.unitPrice,
                gift = isGift
            )
        } + extraDeliveryItems
    } else if (extraDeliveryItems.isNotEmpty()) {
        val singleQ = (DateKeyUtils.parseNumber(singleDispatchText) ?: 0.0).coerceAtLeast(0.0)
        listOf(
            DeliveryLineItem(
                itemName = batch.productName,
                qty = singleQ,
                unit = batch.unit,
                unitPrice = if (singleDispatchIsGift) 0.0 else baseDerivedUnitPrice,
                gift = singleDispatchIsGift
            )
        ) + extraDeliveryItems
    } else if (singleDispatchIsGift) {
        val singleQ = (DateKeyUtils.parseNumber(singleDispatchText) ?: 0.0).coerceAtLeast(0.0)
        listOf(
            DeliveryLineItem(
                itemName = batch.productName,
                qty = singleQ,
                unit = batch.unit,
                unitPrice = 0.0,
                gift = true
            )
        )
    } else emptyList()

    val currentDispatchTotal = if (dispatchLineItems.isNotEmpty()) {
        dispatchLineItems.sumOf { it.qty }
    } else {
        (DateKeyUtils.parseNumber(singleDispatchText) ?: 0.0).coerceAtLeast(0.0)
    }

    val priorDeliveredValue = sortedDispatches
        .filter { it.id != selectedTargetDeliveryId }
        .sumOf { it.effectiveDeliveryAmount }
    val liveBreakdown = ProductionPriceCalculator.calculateDispatch(
        batch = batch,
        dispatchQty = currentDispatchTotal,
        dispatchItems = dispatchLineItems,
        alreadyDeliveredValue = priorDeliveredValue,
        orderRemainingDue = orderRemainingDue
    )

    var customerName by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.customerName?.ifBlank { batch.customerName } ?: batch.customerName)
    }
    var customerPhone by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.customerPhone?.ifBlank { batch.customerPhone } ?: batch.customerPhone)
    }
    var deliveryAddress by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.deliveryAddress?.ifBlank { batch.deliveryAddress } ?: batch.deliveryAddress)
    }
    var deliveryMedia by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.mediaType ?: DeliveryMedia.RIDER)
    }
    var conditionEnabled by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.conditionEnabled ?: false)
    }
    var companyChallanNo by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.companyChallanNo.orEmpty())
    }
    var paymentTerm by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.paymentTermType ?: DeliveryPaymentTerm.COD)
    }
    var initialPaidText by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(
            selectedExistingDeliv?.paidAmount?.takeIf { it > 0.0 }?.let { DateKeyUtils.formatQty(it) } ?: ""
        )
    }
    var paymentChannel by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.lastPaymentMethod?.ifBlank { "Cash" } ?: "Cash")
    }
    var collectedBy by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.lastCollectedBy.orEmpty().take(80))
    }
    var chequeNumber by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.lastChequeNumber.orEmpty().take(60))
    }
    var chequePersonName by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.lastChequePersonName.orEmpty().take(80))
    }
    var notes by remember(batch.id, selectedTargetDeliveryId) {
        mutableStateOf(selectedExistingDeliv?.notes ?: batch.rawMaterialNotes)
    }
    var customerPickerExpanded by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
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
                Text(
                    text = if (selectedExistingDeliv != null) {
                        "Update Dispatch #${selectedExistingDeliv.dispatchNumber}"
                    } else {
                        "New Delivery Dispatch #$nextDispatchNumber"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_dispatch_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close dispatch editor"
                    )
                }
            }
            Text(
                text = "Order: ${DateKeyUtils.formatQty(batch.targetQty)} • Produced: ${DateKeyUtils.formatQty(batch.producedQty)} • Prev Deliv: ${DateKeyUtils.formatQty(batch.deliveredQty)} • Due: ${DateKeyUtils.formatQty(batch.orderRemainingDueQty)} ${batch.unit}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (sortedDispatches.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Dispatch Round (${sortedDispatches.size} Previous)",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            FilterChip(
                                selected = selectedTargetDeliveryId == null,
                                onClick = { selectedTargetDeliveryId = null },
                                label = { Text("+ New Dispatch (#$nextDispatchNumber)") },
                                modifier = Modifier.testTag("dispatch_mode_new_chip")
                            )
                            sortedDispatches.forEach { prevDeliv ->
                                FilterChip(
                                    selected = selectedTargetDeliveryId == prevDeliv.id,
                                    onClick = { selectedTargetDeliveryId = prevDeliv.id },
                                    label = {
                                        val qTxt = if (prevDeliv.totalDispatchedQty > 0.0) {
                                            " (${DateKeyUtils.formatQty(prevDeliv.totalDispatchedQty)})"
                                        } else ""
                                        Text("Edit #${prevDeliv.dispatchNumber}$qTxt")
                                    }
                                )
                            }
                        }
                        sortedDispatches.forEach { prevDeliv ->
                            Text(
                                text = "#${prevDeliv.dispatchNumber} • ${prevDeliv.dateKey} • ${prevDeliv.itemsSummary} • ${prevDeliv.deliveryStatus.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = dispatchDateKey,
                onValueChange = { dispatchDateKey = it.take(10) },
                label = { Text("Dispatch Date (YYYY-MM-DD) *") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { showDispatchDatePicker = true }) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = "Pick dispatch date"
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_delivery_date_input")
            )

            val batchDeadline = batch.deliveryDeadlineSummary
            if (batch.urgentDelivery || batchDeadline.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (batch.urgentDelivery) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                    } else {
                        PrestigeGold.copy(alpha = 0.14f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (batch.urgentDelivery) MaterialTheme.colorScheme.error.copy(alpha = 0.7f) else PrestigeGold.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val prefix = if (batch.urgentDelivery) "URGENT DELIVERY • " else ""
                    Text(
                        text = "$prefix${batchDeadline.ifBlank { "Priority Dispatch" }}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (batch.urgentDelivery) MaterialTheme.colorScheme.error else PrestigeGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (!displayedError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = displayedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (batch.items.isNotEmpty()) {
                Text("Dispatch Quantity per Item", style = MaterialTheme.typography.labelLarge)
                batch.items.forEachIndexed { index, item ->
                    val itemDisp = DateKeyUtils.parseNumber(itemQtyTexts.getOrNull(index) ?: "")?.coerceAtLeast(0.0) ?: 0.0
                    val itemIsGift = itemGiftFlags.getOrNull(index) ?: item.gift
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1.3f)) {
                                val itemMeta = listOfNotNull(
                                    item.itemSize.takeIf { it.isNotBlank() },
                                    item.brandType.takeIf { it.isNotBlank() }
                                ).joinToString(" • ")
                                val metaSuffix = if (itemMeta.isNotBlank()) " ($itemMeta)" else ""
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${item.itemName}$metaSuffix",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (itemIsGift) {
                                        Surface(
                                            shape = MaterialTheme.shapes.extraSmall,
                                            color = PrestigeGold.copy(alpha = 0.22f),
                                            border = BorderStroke(0.8.dp, PrestigeGold.copy(alpha = 0.6f))
                                        ) {
                                            Text(
                                                text = "GIFT",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = PrestigeGold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "Order ${DateKeyUtils.formatQty(item.targetQty)} • Prev Deliv ${DateKeyUtils.formatQty(item.deliveredQty)} • Due ${DateKeyUtils.formatQty(item.orderRemainingDueQty)} • Ready ${DateKeyUtils.formatQty(item.readyToDeliverQty)}" +
                                        when {
                                            itemIsGift -> " • Gift (৳0)"
                                            item.unitPrice > 0.0 -> " • ${DateKeyUtils.formatCurrency(itemDisp * item.unitPrice)}"
                                            else -> ""
                                        },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = if (itemIsGift) PrestigeGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedTextField(
                                value = itemQtyTexts.getOrElse(index) { "0" },
                                onValueChange = { if (index < itemQtyTexts.size) itemQtyTexts[index] = it },
                                label = { Text("Dispatch (${item.unit})") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dispatch_item_qty_$index")
                            )
                        }
                        FilterChip(
                            selected = itemIsGift,
                            onClick = {
                                if (index < itemGiftFlags.size) {
                                    itemGiftFlags[index] = !itemGiftFlags[index]
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.CardGiftcard,
                                    contentDescription = "Mark ${item.itemName} as gift",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(if (itemIsGift) "Gift (Free • ৳0)" else "Mark as Gift") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrestigeGold.copy(alpha = 0.22f),
                                selectedLabelColor = PrestigeGold,
                                selectedLeadingIconColor = PrestigeGold
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dispatch_item_gift_$index")
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = singleDispatchText,
                    onValueChange = { singleDispatchText = it },
                    label = { Text("Dispatch Quantity (${batch.unit}) *") },
                    supportingText = {
                        Text("Target: ${DateKeyUtils.formatQty(batch.targetQty)} • Prod: ${DateKeyUtils.formatQty(batch.producedQty)} • Prev Deliv: ${DateKeyUtils.formatQty(batch.deliveredQty)}")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_delivery_produced_input")
                )
                FilterChip(
                    selected = singleDispatchIsGift,
                    onClick = { singleDispatchIsGift = !singleDispatchIsGift },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.CardGiftcard,
                            contentDescription = "Mark dispatch as free gift",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(if (singleDispatchIsGift) "Gift Dispatch (Free • ৳0)" else "Mark Dispatch as Gift (Free)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PrestigeGold.copy(alpha = 0.22f),
                        selectedLabelColor = PrestigeGold,
                        selectedLeadingIconColor = PrestigeGold
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dispatch_single_gift_chip")
                )
            }

            if (extraDeliveryItems.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = NeonEmerald.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Extra Products Added (${extraDeliveryItems.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonEmerald,
                            fontWeight = FontWeight.Bold
                        )
                        extraDeliveryItems.forEachIndexed { eIdx, eItem ->
                            val eAmt = if (eItem.gift) 0.0 else eItem.qty * eItem.unitPrice
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = eItem.itemName + if (eItem.gift) " (GIFT)" else "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${DateKeyUtils.formatQty(eItem.qty)} ${eItem.unit}" +
                                            if (eItem.gift) " • Free ৳0"
                                            else " × ${DateKeyUtils.formatCurrency(eItem.unitPrice)} = ${DateKeyUtils.formatCurrency(eAmt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = if (eItem.gift) PrestigeGold else NeonEmerald
                                    )
                                }
                                IconButton(
                                    onClick = { extraDeliveryItems.removeAt(eIdx) },
                                    modifier = Modifier.testTag("dispatch_remove_extra_$eIdx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Remove extra product ${eItem.itemName}"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showAddExtraInDispatch) {
                ExtraProductComposerPanel(
                    customerName = customerName,
                    savedItems = savedItems,
                    customerItemPresets = customerItemPresets,
                    allRegularPrices = allRegularPrices,
                    defaultUnit = batch.unit.ifBlank { "pcs" },
                    qtyLabel = "Dispatch Qty *",
                    confirmLabel = "Add to Dispatch",
                    onCancel = { showAddExtraInDispatch = false },
                    onAdd = { eName, eSize, eBrand, eQty, eUnit, ePrice, eGift ->
                        extraDeliveryItems.add(
                            DeliveryLineItem(
                                itemName = eName,
                                itemSize = eSize,
                                brandType = eBrand,
                                qty = eQty,
                                unit = eUnit,
                                unitPrice = if (eGift) 0.0 else ePrice,
                                gift = eGift
                            )
                        )
                        showAddExtraInDispatch = false
                        validationError = null
                    }
                )
            } else {
                OutlinedButton(
                    onClick = { showAddExtraInDispatch = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dispatch_add_extra_product_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("+ Add Extra Product (with Price)")
                }
            }

            // Live Delivery Price Banner
            Surface(
                shape = MaterialTheme.shapes.small,
                color = PrestigeGold.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("This Dispatch Amount", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = DateKeyUtils.formatCurrency(liveBreakdown.producedValue),
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = PrestigeGold
                        )
                    }
                    if (liveBreakdown.advancePaid > 0.0 || priorDeliveredValue > 0.0) {
                        Text(
                            text = "Advance Paid: ${DateKeyUtils.formatCurrency(liveBreakdown.advancePaid)} • Prior Dispatched: ${DateKeyUtils.formatCurrency(priorDeliveredValue)} • Payable COD: ${DateKeyUtils.formatCurrency(liveBreakdown.payableCod)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (savedCustomers.isNotEmpty() && !batch.isLinkedToOrder) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { customerPickerExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PersonSearch,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = customerName.ifBlank { "Pick Saved Customer" },
                            modifier = Modifier.weight(1f)
                        )
                        Icon(imageVector = Icons.Outlined.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = customerPickerExpanded,
                        onDismissRequest = { customerPickerExpanded = false }
                    ) {
                        savedCustomers.forEach { c ->
                            DropdownMenuItem(
                                text = { Text("${c.name} • ${c.phone}") },
                                onClick = {
                                    customerName = c.name
                                    customerPhone = c.phone
                                    deliveryAddress = c.address
                                    customerPickerExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = customerName,
                onValueChange = { customerName = it.take(80) },
                label = { Text("Customer / Recipient Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = customerPhone,
                onValueChange = { customerPhone = it.take(30) },
                label = { Text("Phone") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = deliveryAddress,
                onValueChange = { deliveryAddress = it.take(200) },
                label = { Text("Delivery Address") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Delivery Option", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                FilterChip(
                    selected = deliveryMedia == DeliveryMedia.RIDER && !conditionEnabled,
                    onClick = {
                        deliveryMedia = DeliveryMedia.RIDER
                        conditionEnabled = false
                    },
                    label = { Text("Rider Delivery") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("delivery_media_rider")
                )
                FilterChip(
                    selected = deliveryMedia == DeliveryMedia.COURIER && !conditionEnabled,
                    onClick = {
                        deliveryMedia = DeliveryMedia.COURIER
                        conditionEnabled = false
                    },
                    label = { Text("Courier Delivery") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("delivery_media_courier")
                )
                FilterChip(
                    selected = conditionEnabled,
                    onClick = {
                        deliveryMedia = DeliveryMedia.COURIER
                        conditionEnabled = true
                    },
                    label = { Text("Condition Courier") },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("delivery_condition_chip")
                )
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(0.8.dp, NeonCyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocalShipping,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (selectedExistingDeliv != null && (selectedExistingDeliv.courierName.isNotBlank() || selectedExistingDeliv.driverName.isNotBlank())) {
                            "Saved full details (${selectedExistingDeliv.courierName.ifBlank { selectedExistingDeliv.driverName }}) will be kept. Edit full details in the Delivery section."
                        } else {
                            "Normal delivery option selected. Add courier name, branch, challan/QR scan, delivery charge & condition details in the Delivery section."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = companyChallanNo,
                onValueChange = { companyChallanNo = it.take(60) },
                label = { Text("Company Challan No (Optional)") },
                placeholder = { Text("e.g., CH-2026-001") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Receipt,
                        contentDescription = null,
                        tint = NeonCyan
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("submit_delivery_company_challan_input")
            )

            Text("Payment Term (COD vs Due / Paid)", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                listOf(
                    DeliveryPaymentTerm.COD to "COD (Cash on Deliv)",
                    DeliveryPaymentTerm.DUE to "Due / Baki (Later)",
                    DeliveryPaymentTerm.PAID to "Paid Now"
                ).forEach { (term, label) ->
                    FilterChip(
                        selected = paymentTerm == term || (term == DeliveryPaymentTerm.DUE && paymentTerm == DeliveryPaymentTerm.PARTIAL),
                        onClick = {
                            paymentTerm = term
                            validationError = null
                        },
                        label = { Text(label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("submit_deliv_term_${term.name.lowercase()}")
                    )
                }
            }

            if (paymentTerm != DeliveryPaymentTerm.COD) {
                val billAmt = liveBreakdown.producedValue.coerceAtLeast(0.0)
                if (paymentTerm == DeliveryPaymentTerm.DUE || paymentTerm == DeliveryPaymentTerm.PARTIAL) {
                    val paidInit = (DateKeyUtils.parseNumber(initialPaidText) ?: 0.0).coerceAtLeast(0.0)
                    val dueCalc = (billAmt - paidInit).coerceAtLeast(0.0)
                    OutlinedTextField(
                        value = initialPaidText,
                        onValueChange = { initialPaidText = it; validationError = null },
                        label = { Text("Advance / Paid at Dispatch (৳) — Optional") },
                        supportingText = {
                            Text("Remaining Due Balance: ${DateKeyUtils.formatCurrency(dueCalc)} (collected later via Cash / Bank / Mobile)")
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_deliv_initial_paid_input")
                    )
                }
                Text("Payment Channel (Cash / Bank / Mobile Banking)", style = MaterialTheme.typography.labelMedium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    PaymentChannels.DELIVERY_COLLECTION_METHODS.forEach { method ->
                        FilterChip(
                            selected = paymentChannel == method,
                            onClick = { paymentChannel = method },
                            label = { Text(method) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("submit_deliv_channel_${method.lowercase().replace(" ", "_")}")
                        )
                    }
                }
                if (PaymentChannels.isChequeMethod(paymentChannel)) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = NeonCyan.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_deliv_cheque_section")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Cheque Details (জমা / Deposit)",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan
                            )
                            OutlinedTextField(
                                value = chequeNumber,
                                onValueChange = { chequeNumber = it.take(60) },
                                label = { Text("Cheque Number (চেক নম্বর)") },
                                placeholder = { Text("e.g., CHQ-458921") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("submit_deliv_cheque_number_input")
                            )
                            OutlinedTextField(
                                value = chequePersonName,
                                onValueChange = { chequePersonName = it.take(80) },
                                label = { Text("Deposited / Submitted By (জমাকারীর নাম)") },
                                placeholder = { Text("Name of person depositing/handing over cheque") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("submit_deliv_cheque_person_input")
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = collectedBy,
                    onValueChange = { collectedBy = it.take(80) },
                    label = { Text("Collected By (Optional)") },
                    placeholder = { Text("e.g., Owner, Manager, Rider") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_deliv_collected_by_input")
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Delivery Notes") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (!displayedError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("submit_delivery_error_banner")
                ) {
                    Text(
                        text = displayedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp)
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    enabled = !isSaving,
                    onClick = {
                        val normalizedDispatchDate = DateKeyUtils.normalizeDateKey(dispatchDateKey)
                        val parsedItems = if (batch.items.isNotEmpty()) {
                            batch.items.mapIndexed { idx, line ->
                                val qty = DateKeyUtils.parseNumber(itemQtyTexts.getOrNull(idx) ?: "") ?: -1.0
                                if (qty < 0.0) {
                                    validationError = "Enter valid dispatch quantity for ${line.itemName}."
                                    return@Button
                                }
                                val isGift = itemGiftFlags.getOrNull(idx) ?: line.gift
                                DeliveryLineItem(
                                    itemName = line.itemName,
                                    itemSize = line.itemSize,
                                    brandType = line.brandType,
                                    qty = qty,
                                    unit = line.unit,
                                    unitPrice = if (isGift) 0.0 else line.unitPrice,
                                    gift = isGift
                                )
                            } + extraDeliveryItems
                        } else if (extraDeliveryItems.isNotEmpty()) {
                            val singleQ = DateKeyUtils.parseNumber(singleDispatchText) ?: -1.0
                            if (singleQ < 0.0) {
                                validationError = "Enter valid dispatch quantity."
                                return@Button
                            }
                            listOf(
                                DeliveryLineItem(
                                    itemName = batch.productName,
                                    qty = singleQ,
                                    unit = batch.unit,
                                    unitPrice = if (singleDispatchIsGift) 0.0 else baseDerivedUnitPrice,
                                    gift = singleDispatchIsGift
                                )
                            ) + extraDeliveryItems
                        } else if (singleDispatchIsGift) {
                            val singleQ = DateKeyUtils.parseNumber(singleDispatchText) ?: -1.0
                            if (singleQ < 0.0) {
                                validationError = "Enter valid dispatch quantity."
                                return@Button
                            }
                            listOf(
                                DeliveryLineItem(
                                    itemName = batch.productName,
                                    qty = singleQ,
                                    unit = batch.unit,
                                    unitPrice = 0.0,
                                    gift = true
                                )
                            )
                        } else emptyList()

                        val totalDispatched = if (parsedItems.isNotEmpty()) {
                            parsedItems.sumOf { it.qty }
                        } else {
                            DateKeyUtils.parseNumber(singleDispatchText) ?: -1.0
                        }

                        val breakdown = ProductionPriceCalculator.calculateDispatch(
                            batch = batch,
                            dispatchQty = totalDispatched,
                            dispatchItems = parsedItems,
                            alreadyDeliveredValue = priorDeliveredValue,
                            orderRemainingDue = orderRemainingDue
                        )
                        val preservedCod = selectedExistingDeliv?.codAmount ?: breakdown.payableCod.coerceAtLeast(0.0)
                        val preservedCondAmt = if (conditionEnabled) {
                            selectedExistingDeliv?.conditionAmount?.takeIf { it > 0.0 }
                                ?: breakdown.payableCod.coerceAtLeast(0.0)
                        } else 0.0
                        val preservedCondReceived = conditionEnabled && (selectedExistingDeliv?.conditionReceived == true)
                        val preservedCondReceivedDate = if (preservedCondReceived) {
                            selectedExistingDeliv?.conditionReceivedDate.orEmpty()
                        } else ""

                        when {
                            normalizedDispatchDate == null ->
                                validationError = "Dispatch date must match YYYY-MM-DD."
                            totalDispatched <= 0.0 || totalDispatched > 1_000_000.0 ->
                                validationError = "Dispatch quantity must be greater than 0."
                            customerName.isBlank() ->
                                validationError = "Customer / Recipient name is required for delivery."
                            else -> {
                                validationError = null
                                val billAmt = breakdown.producedValue.coerceAtLeast(0.0)
                                val parsedPaidInit = (DateKeyUtils.parseNumber(initialPaidText) ?: 0.0).coerceAtLeast(0.0)
                                val resolvedPaid: Double
                                val resolvedDue: Double
                                val resolvedTerm: DeliveryPaymentTerm
                                val resolvedCod: Double
                                when (paymentTerm) {
                                    DeliveryPaymentTerm.COD -> {
                                        resolvedTerm = DeliveryPaymentTerm.COD
                                        resolvedPaid = 0.0
                                        resolvedDue = 0.0
                                        resolvedCod = preservedCod.coerceAtLeast(0.0)
                                    }
                                    DeliveryPaymentTerm.PAID -> {
                                        resolvedTerm = DeliveryPaymentTerm.PAID
                                        resolvedPaid = if (billAmt > 0.0) billAmt else parsedPaidInit
                                        resolvedDue = 0.0
                                        resolvedCod = 0.0
                                    }
                                    DeliveryPaymentTerm.DUE, DeliveryPaymentTerm.PARTIAL -> {
                                        val baseDue = (billAmt - parsedPaidInit).coerceAtLeast(0.0)
                                        resolvedPaid = parsedPaidInit
                                        resolvedDue = baseDue
                                        resolvedTerm = when {
                                            baseDue <= 0.009 && parsedPaidInit > 0.0 -> DeliveryPaymentTerm.PAID
                                            parsedPaidInit > 0.0 -> DeliveryPaymentTerm.PARTIAL
                                            else -> DeliveryPaymentTerm.DUE
                                        }
                                        resolvedCod = 0.0
                                    }
                                }
                                val isCheque = paymentTerm != DeliveryPaymentTerm.COD && PaymentChannels.isChequeMethod(paymentChannel)
                                val hasChequeMeta = isCheque && (chequeNumber.isNotBlank() || chequePersonName.isNotBlank())
                                val includePaymentMeta = resolvedPaid > 0.0 || hasChequeMeta
                                onSubmit(
                                    normalizedDispatchDate,
                                    totalDispatched,
                                    parsedItems.filter { it.qty > 0.0 },
                                    selectedTargetDeliveryId,
                                    null,
                                    null,
                                    customerName,
                                    customerPhone,
                                    deliveryAddress,
                                    deliveryMedia,
                                    selectedExistingDeliv?.driverName.orEmpty(),
                                    selectedExistingDeliv?.vehicleNote.orEmpty(),
                                    selectedExistingDeliv?.courierName.orEmpty(),
                                    selectedExistingDeliv?.courierBranch.orEmpty(),
                                    selectedExistingDeliv?.courierSlipNo.orEmpty(),
                                    companyChallanNo,
                                    conditionEnabled,
                                    preservedCondAmt.coerceAtLeast(0.0),
                                    preservedCondReceived,
                                    preservedCondReceivedDate,
                                    billAmt,
                                    resolvedCod,
                                    selectedExistingDeliv?.deliveryFee ?: 0.0,
                                    selectedExistingDeliv?.chargePayer ?: CourierChargePayer.COMPANY,
                                    resolvedTerm,
                                    resolvedPaid,
                                    resolvedDue,
                                    if (includePaymentMeta) paymentChannel else "",
                                    if (includePaymentMeta) collectedBy.trim().take(80) else "",
                                    if (isCheque) chequeNumber.trim().take(60) else "",
                                    if (isCheque) chequePersonName.trim().take(80) else "",
                                    notes
                                )
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_submit_to_delivery_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.LocalShipping,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        if (selectedExistingDeliv != null) {
                            "Update Dispatch #${selectedExistingDeliv.dispatchNumber}"
                        } else {
                            "Create Dispatch #$nextDispatchNumber"
                        }
                    )
                }
            }
        }
    }

    if (showDispatchDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toUtcMillis(dispatchDateKey)
        )
        DatePickerDialog(
            onDismissRequest = { showDispatchDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            dispatchDateKey = DateKeyUtils.fromUtcMillis(millis)
                        }
                        showDispatchDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDispatchDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryEditorSheet(
    existingDelivery: DeliveryRecord,
    isSaving: Boolean,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onSave: (
        dateKey: String,
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        itemsSummary: String,
        deliveryMedia: DeliveryMedia,
        driverName: String,
        vehicleNote: String,
        courierName: String,
        courierBranch: String,
        courierSlipNo: String,
        companyChallanNo: String,
        conditionEnabled: Boolean,
        conditionAmount: Double,
        conditionReceived: Boolean,
        conditionReceivedDate: String,
        deliveryAmount: Double,
        paymentTerm: DeliveryPaymentTerm,
        paidAmount: Double,
        dueAmount: Double,
        codAmount: Double,
        deliveryFee: Double,
        courierChargePayer: CourierChargePayer,
        notes: String,
        status: DeliveryStatus,
        paymentMethod: String,
        collectedBy: String,
        chequeNumber: String,
        chequePersonName: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )
    var dispatchDateKey by remember(existingDelivery) {
        mutableStateOf(DateKeyUtils.normalizeDateKey(existingDelivery.dateKey) ?: DateKeyUtils.todayKey())
    }
    var showDispatchDatePicker by remember { mutableStateOf(false) }
    var customerName by remember(existingDelivery) { mutableStateOf(existingDelivery.customerName) }
    var customerPhone by remember(existingDelivery) { mutableStateOf(existingDelivery.customerPhone) }
    var deliveryAddress by remember(existingDelivery) { mutableStateOf(existingDelivery.deliveryAddress) }
    var itemsSummary by remember(existingDelivery) { mutableStateOf(existingDelivery.itemsSummary) }
    var deliveryMedia by remember(existingDelivery) { mutableStateOf(existingDelivery.mediaType) }
    var driverName by remember(existingDelivery) { mutableStateOf(existingDelivery.driverName) }
    var vehicleNote by remember(existingDelivery) { mutableStateOf(existingDelivery.vehicleNote) }
    var courierName by remember(existingDelivery) { mutableStateOf(existingDelivery.courierName) }
    var courierBranch by remember(existingDelivery) { mutableStateOf(existingDelivery.courierBranch) }
    var courierSlipNo by remember(existingDelivery) { mutableStateOf(existingDelivery.courierSlipNo) }
    var companyChallanNo by remember(existingDelivery) { mutableStateOf(existingDelivery.companyChallanNo) }
    var conditionEnabled by remember(existingDelivery) { mutableStateOf(existingDelivery.conditionEnabled) }
    var conditionAmountText by remember(existingDelivery) {
        val initCond = if (existingDelivery.conditionAmount > 0.0) existingDelivery.conditionAmount else existingDelivery.codAmount
        mutableStateOf(DateKeyUtils.formatQty(initCond))
    }
    var conditionReceived by remember(existingDelivery) { mutableStateOf(existingDelivery.conditionReceived) }
    var conditionReceivedDate by remember(existingDelivery) {
        mutableStateOf(
            existingDelivery.conditionReceivedDate.ifBlank {
                DateKeyUtils.normalizeDateKey(existingDelivery.dateKey) ?: DateKeyUtils.todayKey()
            }
        )
    }
    var deliveryAmountText by remember(existingDelivery) {
        mutableStateOf(DateKeyUtils.formatQty(existingDelivery.effectiveDeliveryAmount))
    }
    var paymentTerm by remember(existingDelivery) {
        mutableStateOf(existingDelivery.paymentTermType)
    }
    var paidAmountText by remember(existingDelivery) {
        mutableStateOf(
            existingDelivery.effectivePaidAmount.takeIf { it > 0.0 }?.let { DateKeyUtils.formatQty(it) } ?: ""
        )
    }
    var dueAmountOverrideText by remember(existingDelivery) {
        mutableStateOf(
            existingDelivery.effectiveDueAmount.takeIf { it > 0.0 }?.let { DateKeyUtils.formatQty(it) } ?: ""
        )
    }
    var paymentMethod by remember(existingDelivery) {
        mutableStateOf(existingDelivery.lastPaymentMethod.ifBlank { "Cash" })
    }
    var collectedBy by remember(existingDelivery) {
        mutableStateOf(existingDelivery.lastCollectedBy.take(80))
    }
    var chequeNumber by remember(existingDelivery) {
        mutableStateOf(existingDelivery.lastChequeNumber.take(60))
    }
    var chequePersonName by remember(existingDelivery) {
        mutableStateOf(existingDelivery.lastChequePersonName.take(80))
    }
    var codAmountText by remember(existingDelivery) {
        mutableStateOf(DateKeyUtils.formatQty(existingDelivery.codAmount))
    }
    var deliveryFeeText by remember(existingDelivery) {
        mutableStateOf(DateKeyUtils.formatQty(existingDelivery.deliveryFee))
    }
    var courierChargePayer by remember(existingDelivery) {
        mutableStateOf(existingDelivery.chargePayer)
    }
    var notes by remember(existingDelivery) { mutableStateOf(existingDelivery.notes) }
    var status by remember(existingDelivery) { mutableStateOf(existingDelivery.deliveryStatus) }
    var validationError by remember { mutableStateOf<String?>(null) }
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
                Text(
                    text = "Full Delivery Details",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_delivery_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close delivery details editor"
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = PrestigeGold.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.48f)),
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
                        text = buildString {
                            if (existingDelivery.dispatchNumber > 0) append("Dispatch #${existingDelivery.dispatchNumber}")
                            else append("Dispatch Record")
                            if (existingDelivery.totalDispatchedQty > 0.0) {
                                append(" • ${DateKeyUtils.formatQty(existingDelivery.totalDispatchedQty)} qty")
                            }
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCyan
                    )
                    if (existingDelivery.effectiveDeliveryAmount > 0.0) {
                        Text(
                            text = "Value: ${DateKeyUtils.formatCurrency(existingDelivery.effectiveDeliveryAmount)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = PrestigeGold
                        )
                    }
                }
            }

            if (!displayedError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = displayedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            OutlinedTextField(
                value = dispatchDateKey,
                onValueChange = { dispatchDateKey = it.take(10) },
                label = { Text("Dispatch Date (YYYY-MM-DD) *") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { showDispatchDatePicker = true }) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = "Pick dispatch date"
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("delivery_editor_date_input")
            )

            OutlinedTextField(
                value = customerName,
                onValueChange = { customerName = it.take(80) },
                label = { Text("Recipient / Customer Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = customerPhone,
                onValueChange = { customerPhone = it.take(30) },
                label = { Text("Phone") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = deliveryAddress,
                onValueChange = { deliveryAddress = it.take(200) },
                label = { Text("Delivery Address") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (existingDelivery.items.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(0.8.dp, NeonCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Dispatched Items (${existingDelivery.items.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                        existingDelivery.items.forEachIndexed { idx, dItem ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${dItem.itemName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (dItem.gift) {
                                        Surface(
                                            shape = MaterialTheme.shapes.extraSmall,
                                            color = PrestigeGold.copy(alpha = 0.22f),
                                            border = BorderStroke(0.8.dp, PrestigeGold.copy(alpha = 0.6f))
                                        ) {
                                            Text(
                                                text = "GIFT",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = PrestigeGold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (dItem.gift) {
                                        "${DateKeyUtils.formatQty(dItem.qty)} ${dItem.unit} • Free Gift"
                                    } else {
                                        "${DateKeyUtils.formatQty(dItem.qty)} ${dItem.unit} • ${DateKeyUtils.formatCurrency(dItem.qty * dItem.unitPrice)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = if (dItem.gift) PrestigeGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = itemsSummary,
                onValueChange = { itemsSummary = it.take(200) },
                label = { Text("Produced Items Summary *") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            DeliveryMediaDetailsSection(
                deliveryMedia = deliveryMedia,
                onMediaChange = { deliveryMedia = it },
                driverName = driverName,
                onDriverNameChange = { driverName = it.take(60) },
                vehicleNote = vehicleNote,
                onVehicleNoteChange = { vehicleNote = it.take(60) },
                courierName = courierName,
                onCourierNameChange = { courierName = it.take(80) },
                courierBranch = courierBranch,
                onCourierBranchChange = { courierBranch = it.take(80) },
                courierSlipNo = courierSlipNo,
                onCourierSlipNoChange = { courierSlipNo = it.take(60) },
                companyChallanNo = companyChallanNo,
                onCompanyChallanNoChange = { companyChallanNo = it.take(60) },
                conditionEnabled = conditionEnabled,
                onConditionEnabledChange = { enabled ->
                    conditionEnabled = enabled
                    if (!enabled) {
                        conditionReceived = false
                    }
                },
                conditionAmountText = conditionAmountText,
                onConditionAmountChange = { conditionAmountText = it },
                conditionReceived = conditionReceived,
                onConditionReceivedChange = { rec ->
                    conditionReceived = rec
                    if (rec && conditionReceivedDate.isBlank()) {
                        conditionReceivedDate = DateKeyUtils.normalizeDateKey(dispatchDateKey)
                            ?: DateKeyUtils.todayKey()
                    }
                },
                conditionReceivedDate = conditionReceivedDate,
                onConditionReceivedDateChange = { conditionReceivedDate = it.take(10) },
                codAmountText = codAmountText,
                onCodAmountChange = { codAmountText = it },
                deliveryFeeText = deliveryFeeText,
                onDeliveryFeeChange = { deliveryFeeText = it },
                courierChargePayer = courierChargePayer,
                onCourierChargePayerChange = { courierChargePayer = it },
                onAddFeeToPayable = { feeAmt ->
                    if (conditionEnabled) {
                        val base = DateKeyUtils.parseNumber(conditionAmountText) ?: 0.0
                        conditionAmountText = DateKeyUtils.formatQty(base + feeAmt)
                    } else {
                        val base = DateKeyUtils.parseNumber(codAmountText) ?: 0.0
                        codAmountText = DateKeyUtils.formatQty(base + feeAmt)
                    }
                }
            )

            Text("Delivery Payment Type (COD / Due / Paid)", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                listOf(
                    DeliveryPaymentTerm.COD to "COD",
                    DeliveryPaymentTerm.DUE to "Due / Baki",
                    DeliveryPaymentTerm.PARTIAL to "Partial",
                    DeliveryPaymentTerm.PAID to "Paid"
                ).forEach { (term, label) ->
                    FilterChip(
                        selected = paymentTerm == term,
                        onClick = {
                            paymentTerm = term
                            if (term == DeliveryPaymentTerm.DUE && dueAmountOverrideText.isBlank()) {
                                val bill = DateKeyUtils.parseNumber(deliveryAmountText) ?: 0.0
                                val paid = DateKeyUtils.parseNumber(paidAmountText) ?: 0.0
                                if (bill > paid) {
                                    dueAmountOverrideText = DateKeyUtils.formatQty(bill - paid)
                                }
                            }
                            validationError = null
                        },
                        label = { Text(label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("delivery_edit_term_${term.name.lowercase()}")
                    )
                }
            }

            if (paymentTerm != DeliveryPaymentTerm.COD) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = deliveryAmountText,
                        onValueChange = { next ->
                            deliveryAmountText = next
                            val b = DateKeyUtils.parseNumber(next) ?: 0.0
                            val p = DateKeyUtils.parseNumber(paidAmountText) ?: 0.0
                            if (paymentTerm != DeliveryPaymentTerm.PAID) {
                                dueAmountOverrideText = DateKeyUtils.formatQty((b - p).coerceAtLeast(0.0))
                            }
                        },
                        label = { Text("Delivery Bill (৳)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = paidAmountText,
                        onValueChange = { next ->
                            paidAmountText = next
                            val b = DateKeyUtils.parseNumber(deliveryAmountText) ?: 0.0
                            val p = DateKeyUtils.parseNumber(next) ?: 0.0
                            if (paymentTerm != DeliveryPaymentTerm.PAID && b > 0.0) {
                                dueAmountOverrideText = DateKeyUtils.formatQty((b - p).coerceAtLeast(0.0))
                            }
                        },
                        label = { Text("Paid (৳)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    if (paymentTerm != DeliveryPaymentTerm.PAID) {
                        OutlinedTextField(
                            value = dueAmountOverrideText,
                            onValueChange = { dueAmountOverrideText = it },
                            label = { Text("Due (৳)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Text("Payment Channel (Cash / Bank / Mobile Banking)", style = MaterialTheme.typography.labelMedium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    PaymentChannels.DELIVERY_COLLECTION_METHODS.forEach { method ->
                        FilterChip(
                            selected = paymentMethod.equals(method, ignoreCase = true),
                            onClick = { paymentMethod = method },
                            label = { Text(method) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("delivery_edit_channel_${method.lowercase().replace(" ", "_")}")
                        )
                    }
                }
                if (PaymentChannels.isChequeMethod(paymentMethod)) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = NeonCyan.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delivery_edit_cheque_section")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Cheque Details (জমা / Deposit)",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan
                            )
                            OutlinedTextField(
                                value = chequeNumber,
                                onValueChange = { chequeNumber = it.take(60) },
                                label = { Text("Cheque Number (চেক নম্বর)") },
                                placeholder = { Text("e.g., CHQ-458921") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("delivery_edit_cheque_number_input")
                            )
                            OutlinedTextField(
                                value = chequePersonName,
                                onValueChange = { chequePersonName = it.take(80) },
                                label = { Text("Deposited / Submitted By (জমাকারীর নাম)") },
                                placeholder = { Text("Name of person depositing/handing over cheque") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("delivery_edit_cheque_person_input")
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = collectedBy,
                    onValueChange = { collectedBy = it.take(80) },
                    label = { Text("Collected By (Optional)") },
                    placeholder = { Text("e.g., Owner, Manager, Rider") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delivery_edit_collected_by_input")
                )
            }

            Text("Dispatch Status", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                DeliveryStatus.entries.forEach { option ->
                    FilterChip(
                        selected = status == option,
                        onClick = { status = option },
                        label = { Text(option.label) }
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Delivery Instructions / Outcome Notes") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            if (!displayedError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delivery_error_banner")
                ) {
                    Text(
                        text = displayedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp)
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    enabled = !isSaving,
                    onClick = {
                        val normalizedDispatchDate = DateKeyUtils.normalizeDateKey(dispatchDateKey)
                        val billAmt = DateKeyUtils.parseNumber(deliveryAmountText) ?: 0.0
                        val paidVal = DateKeyUtils.parseNumber(paidAmountText) ?: 0.0
                        val dueVal = DateKeyUtils.parseNumber(dueAmountOverrideText) ?: (billAmt - paidVal).coerceAtLeast(0.0)
                        val cod = if (paymentTerm == DeliveryPaymentTerm.COD) {
                            DateKeyUtils.parseNumber(codAmountText) ?: 0.0
                        } else {
                            0.0
                        }
                        val condAmt = if (conditionEnabled) (DateKeyUtils.parseNumber(conditionAmountText) ?: -1.0) else 0.0
                        val fee = DateKeyUtils.parseNumber(deliveryFeeText) ?: 0.0
                        val normalizedCondReceivedDate = if (conditionEnabled && conditionReceived) {
                            DateKeyUtils.normalizeDateKey(conditionReceivedDate)
                        } else {
                            ""
                        }
                        when {
                            normalizedDispatchDate == null ->
                                validationError = "Dispatch date must match YYYY-MM-DD."
                            customerName.isBlank() -> validationError = "Please enter recipient name."
                            itemsSummary.isBlank() -> validationError = "Please enter items summary."
                            (deliveryMedia == DeliveryMedia.COURIER || conditionEnabled) && courierName.isBlank() ->
                                validationError = "Please enter Courier Name."
                            conditionEnabled && condAmt <= 0.0 ->
                                validationError = "Please enter Condition Amount greater than 0."
                            conditionEnabled && conditionReceived && normalizedCondReceivedDate == null ->
                                validationError = "Condition received date must match YYYY-MM-DD."
                            cod < 0.0 || fee < 0.0 || billAmt < 0.0 || paidVal < 0.0 || dueVal < 0.0 ->
                                validationError = "Amounts cannot be negative."
                            else -> {
                                validationError = null
                                val finalPaid = when (paymentTerm) {
                                    DeliveryPaymentTerm.PAID -> if (paidVal > 0.0) paidVal else billAmt
                                    DeliveryPaymentTerm.COD -> paidVal
                                    else -> paidVal
                                }
                                val finalDue = when (paymentTerm) {
                                    DeliveryPaymentTerm.COD, DeliveryPaymentTerm.PAID -> 0.0
                                    else -> dueVal.coerceAtLeast(0.0)
                                }
                                val isCheque = paymentTerm != DeliveryPaymentTerm.COD && PaymentChannels.isChequeMethod(paymentMethod)
                                val hasChequeMeta = isCheque && (chequeNumber.isNotBlank() || chequePersonName.isNotBlank())
                                val includePaymentMeta = paymentTerm != DeliveryPaymentTerm.COD && (finalPaid > 0.0 || hasChequeMeta)
                                onSave(
                                    normalizedDispatchDate,
                                    customerName,
                                    customerPhone,
                                    deliveryAddress,
                                    itemsSummary,
                                    deliveryMedia,
                                    driverName,
                                    vehicleNote,
                                    courierName,
                                    courierBranch,
                                    courierSlipNo,
                                    companyChallanNo,
                                    conditionEnabled,
                                    condAmt.coerceAtLeast(0.0),
                                    conditionEnabled && conditionReceived,
                                    normalizedCondReceivedDate.orEmpty(),
                                    billAmt,
                                    paymentTerm,
                                    finalPaid,
                                    finalDue,
                                    cod,
                                    fee,
                                    courierChargePayer,
                                    notes,
                                    status,
                                    if (includePaymentMeta) paymentMethod.trim().take(40) else "",
                                    if (includePaymentMeta) collectedBy.trim().take(80) else "",
                                    if (isCheque) chequeNumber.trim().take(60) else "",
                                    if (isCheque) chequePersonName.trim().take(80) else ""
                                )
                            }
                        }
                    },
                    modifier = Modifier.testTag("save_delivery_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Save Full Details")
                }
            }
        }
    }

    if (showDispatchDatePicker) {
        val initKey = DateKeyUtils.normalizeDateKey(dispatchDateKey) ?: DateKeyUtils.todayKey()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toUtcMillis(initKey)
        )
        DatePickerDialog(
            onDismissRequest = { showDispatchDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            dispatchDateKey = DateKeyUtils.fromUtcMillis(millis)
                        }
                        showDispatchDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDispatchDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeliveryMediaDetailsSection(
    deliveryMedia: DeliveryMedia,
    onMediaChange: (DeliveryMedia) -> Unit,
    driverName: String,
    onDriverNameChange: (String) -> Unit,
    vehicleNote: String,
    onVehicleNoteChange: (String) -> Unit,
    courierName: String,
    onCourierNameChange: (String) -> Unit,
    courierBranch: String,
    onCourierBranchChange: (String) -> Unit,
    courierSlipNo: String,
    onCourierSlipNoChange: (String) -> Unit,
    companyChallanNo: String = "",
    onCompanyChallanNoChange: (String) -> Unit = {},
    conditionEnabled: Boolean,
    onConditionEnabledChange: (Boolean) -> Unit,
    conditionAmountText: String,
    onConditionAmountChange: (String) -> Unit,
    conditionReceived: Boolean,
    onConditionReceivedChange: (Boolean) -> Unit,
    conditionReceivedDate: String,
    onConditionReceivedDateChange: (String) -> Unit,
    codAmountText: String,
    onCodAmountChange: (String) -> Unit,
    deliveryFeeText: String,
    onDeliveryFeeChange: (String) -> Unit,
    courierChargePayer: CourierChargePayer = CourierChargePayer.COMPANY,
    onCourierChargePayerChange: (CourierChargePayer) -> Unit = {},
    onAddFeeToPayable: ((Double) -> Unit)? = null
) {
    var showCondReceivedDatePicker by remember { mutableStateOf(false) }
    var showBarcodeScanner by remember { mutableStateOf(false) }
    val parsedFee = (DateKeyUtils.parseNumber(deliveryFeeText) ?: 0.0).coerceAtLeast(0.0)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Delivery Media", style = MaterialTheme.typography.labelLarge)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            DeliveryMedia.entries.forEach { media ->
                FilterChip(
                    selected = deliveryMedia == media,
                    onClick = { onMediaChange(media) },
                    label = { Text(media.label) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("delivery_media_${media.name.lowercase()}")
                )
            }
        }

        if (deliveryMedia == DeliveryMedia.RIDER) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = driverName,
                    onValueChange = onDriverNameChange,
                    label = { Text("Driver / Rider Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = vehicleNote,
                    onValueChange = onVehicleNoteChange,
                    label = { Text("Vehicle / Contact") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        } else if (!conditionEnabled) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Courier Details", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        COURIER_PRESETS.forEach { preset ->
                            FilterChip(
                                selected = courierName.equals(preset, ignoreCase = true),
                                onClick = { onCourierNameChange(preset) },
                                label = { Text(preset) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = courierName,
                        onValueChange = onCourierNameChange,
                        label = { Text("Courier Name *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("courier_name_input")
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = courierBranch,
                            onValueChange = onCourierBranchChange,
                            label = { Text("Branch") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.95f)
                                .testTag("courier_branch_input")
                        )
                        OutlinedTextField(
                            value = courierSlipNo,
                            onValueChange = onCourierSlipNoChange,
                            label = { Text("Challan / Inv No") },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(
                                    onClick = { showBarcodeScanner = true },
                                    modifier = Modifier.testTag("scan_courier_invoice_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.QrCodeScanner,
                                        contentDescription = "Scan barcode or QR code for Challan/Invoice No",
                                        tint = NeonCyan
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("courier_slip_input")
                        )
                    }
                }
            }
        } else {
            Text(
                text = "Courier Name, Branch & Challan/Invoice No are managed in the Condition section below.",
                style = MaterialTheme.typography.bodySmall,
                color = NeonCyan
            )
        }

        OutlinedTextField(
            value = companyChallanNo,
            onValueChange = onCompanyChallanNoChange,
            label = { Text("Company Challan No (Optional)") },
            placeholder = { Text("e.g., CH-2026-001") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Receipt,
                    contentDescription = null,
                    tint = NeonCyan
                )
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("delivery_company_challan_input")
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = codAmountText,
                onValueChange = onCodAmountChange,
                label = { Text("COD Amount (৳)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = deliveryFeeText,
                onValueChange = onDeliveryFeeChange,
                label = { Text(if (deliveryMedia == DeliveryMedia.COURIER || conditionEnabled) "Courier Charge (৳)" else "Delivery Fee (৳)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .weight(1f)
                    .testTag("delivery_fee_input")
            )
        }

        // Who Pays Courier / Delivery Charge -> Controls Account Balance Deduction
        Text("Courier / Delivery Charge Paid By", style = MaterialTheme.typography.labelLarge)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            CourierChargePayer.entries.forEach { payer ->
                FilterChip(
                    selected = courierChargePayer == payer,
                    onClick = { onCourierChargePayerChange(payer) },
                    label = { Text(payer.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("courier_payer_${payer.name.lowercase()}")
                )
            }
        }
        if (parsedFee > 0.0) {
            val isOwn = courierChargePayer == CourierChargePayer.COMPANY
            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (isOwn) NeonRose.copy(alpha = 0.11f) else NeonEmerald.copy(alpha = 0.11f),
                border = BorderStroke(
                    0.8.dp,
                    if (isOwn) NeonRose.copy(alpha = 0.45f) else NeonEmerald.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isOwn) {
                            "Account Balance: -${DateKeyUtils.formatCurrency(parsedFee)} (Own expense)"
                        } else {
                            "Account Balance: ৳0 deduction (Customer pays ${DateKeyUtils.formatCurrency(parsedFee)})"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOwn) NeonRose else NeonEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    if (!isOwn && onAddFeeToPayable != null) {
                        TextButton(onClick = { onAddFeeToPayable(parsedFee) }) {
                            Text(
                                text = "+Add to ${if (conditionEnabled) "Cond" else "COD"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                        }
                    }
                }
            }
        }

        // Condition / Payment Option
        Text("Condition Option", style = MaterialTheme.typography.labelLarge)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = !conditionEnabled,
                onClick = { onConditionEnabledChange(false) },
                label = { Text("Normal / No Condition") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = conditionEnabled,
                onClick = { onConditionEnabledChange(true) },
                label = { Text("Condition") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("delivery_condition_chip")
            )
        }

        if (conditionEnabled) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = PrestigeGold.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Condition Courier & Challan Details",
                        style = MaterialTheme.typography.labelLarge,
                        color = PrestigeGold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        COURIER_PRESETS.forEach { preset ->
                            FilterChip(
                                selected = courierName.equals(preset, ignoreCase = true),
                                onClick = { onCourierNameChange(preset) },
                                label = { Text(preset) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = courierName,
                        onValueChange = onCourierNameChange,
                        label = { Text("Condition Courier Name *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("courier_name_input")
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = courierBranch,
                            onValueChange = onCourierBranchChange,
                            label = { Text("Courier Branch") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.95f)
                                .testTag("courier_branch_input")
                        )
                        OutlinedTextField(
                            value = courierSlipNo,
                            onValueChange = onCourierSlipNoChange,
                            label = { Text("Challan / Inv No") },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(
                                    onClick = { showBarcodeScanner = true },
                                    modifier = Modifier.testTag("scan_courier_invoice_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.QrCodeScanner,
                                        contentDescription = "Scan barcode or QR code for Challan/Invoice No",
                                        tint = NeonCyan
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("courier_slip_input")
                        )
                    }
                    OutlinedTextField(
                        value = conditionAmountText,
                        onValueChange = onConditionAmountChange,
                        label = { Text("Condition Amount (৳) *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delivery_condition_amount_input")
                    )
                    Text(
                        text = "Condition Money Status",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = !conditionReceived,
                            onClick = { onConditionReceivedChange(false) },
                            label = { Text("Pending") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("condition_pending_chip")
                        )
                        FilterChip(
                            selected = conditionReceived,
                            onClick = { onConditionReceivedChange(true) },
                            label = { Text("Money Received") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("condition_received_chip")
                        )
                    }
                    if (conditionReceived) {
                        OutlinedTextField(
                            value = conditionReceivedDate,
                            onValueChange = onConditionReceivedDateChange,
                            label = { Text("Condition Received Date (YYYY-MM-DD) *") },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(onClick = { showCondReceivedDatePicker = true }) {
                                    Icon(
                                        imageVector = Icons.Outlined.CalendarMonth,
                                        contentDescription = "Pick condition received date"
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("condition_received_date_input")
                        )
                    }
                }
            }
        }
    }

    if (showCondReceivedDatePicker) {
        val initKey = DateKeyUtils.normalizeDateKey(conditionReceivedDate) ?: DateKeyUtils.todayKey()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toUtcMillis(initKey)
        )
        DatePickerDialog(
            onDismissRequest = { showCondReceivedDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onConditionReceivedDateChange(DateKeyUtils.fromUtcMillis(millis))
                        }
                        showCondReceivedDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCondReceivedDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showBarcodeScanner) {
        BarcodeQrScannerDialog(
            title = "Scan Courier Invoice / Challan",
            onCodeScanned = { scanned ->
                onCourierSlipNoChange(scanned.trim().take(60))
                showBarcodeScanner = false
            },
            onDismiss = { showBarcodeScanner = false }
        )
    }
}

@Composable
fun DailyProductionPickerDialog(
    customerName: String,
    initialItemName: String,
    initialBrandType: String,
    targetNeededQty: Double,
    unit: String,
    pools: List<DailyProductionPoolSummary>,
    allowManualFallback: Boolean = true,
    onDismiss: () -> Unit,
    onSwitchToManual: () -> Unit = onDismiss,
    onApply: (pool: DailyProductionPoolSummary, qtyToConsume: Double, preferredLogId: String?) -> Unit
) {
    var showAllAvailablePools by remember(initialItemName, pools) {
        val exactMatches = DailyProductionPoolCalculator.matchingPoolsForSelection(
            pools = pools,
            customerName = customerName,
            itemName = initialItemName,
            brandType = initialBrandType
        )
        mutableStateOf(exactMatches.isEmpty())
    }

    val visiblePools = remember(customerName, initialItemName, initialBrandType, pools, showAllAvailablePools) {
        val base = if (showAllAvailablePools) {
            val custLower = DailyProductionPoolCalculator.normalizeCustomerKey(customerName)
            val forCustomerOrNb = pools.filter { pool ->
                pool.totalAvailableQty > 0.001 && (
                    pool.isNonBranded ||
                        custLower.isEmpty() ||
                        pool.customerNameLower == custLower
                    )
            }
            if (forCustomerOrNb.isNotEmpty()) forCustomerOrNb else pools.filter { it.totalAvailableQty > 0.001 }
        } else {
            DailyProductionPoolCalculator.matchingPoolsForSelection(
                pools = pools,
                customerName = customerName,
                itemName = initialItemName,
                brandType = initialBrandType
            )
        }
        base.sortedWith(
            compareBy<DailyProductionPoolSummary> { it.isNonBranded }
                .thenBy { it.itemNameLower }
        )
    }

    var selectedPoolKey by remember(visiblePools) {
        mutableStateOf(visiblePools.firstOrNull()?.poolKey.orEmpty())
    }
    val selectedPool = visiblePools.firstOrNull { it.poolKey == selectedPoolKey } ?: visiblePools.firstOrNull()
    var preferredLogId by remember(selectedPool?.poolKey) {
        mutableStateOf<String?>(selectedPool?.entries?.firstOrNull()?.id)
    }
    var qtyText by remember(selectedPool?.poolKey, targetNeededQty) {
        val avail = selectedPool?.totalAvailableQty ?: 0.0
        val defaultTake = if (targetNeededQty > 0.0) minOf(targetNeededQty, avail) else avail
        mutableStateOf(if (defaultTake > 0.0) DateKeyUtils.formatQty(defaultTake) else "")
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    val parsedTake = (DateKeyUtils.parseNumber(qtyText) ?: 0.0).coerceAtLeast(0.0)
    val availMax = selectedPool?.totalAvailableQty ?: 0.0
    val effectiveTake = parsedTake.coerceAtMost(availMax)
    val remainingDueAfter = (availMax - effectiveTake).coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Pick Daily Production Stock",
                    style = MaterialTheme.typography.titleLarge
                )
                if (customerName.isNotBlank()) {
                    Text(
                        text = "Customer: $customerName • + Non Branded Pools",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan
                    )
                } else {
                    Text(
                        text = "Non Branded Total Stock & Available Pools",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyberPurple
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (visiblePools.isEmpty()) "No matching stock available" else "Available Items (${visiblePools.size})",
                        style = MaterialTheme.typography.labelLarge
                    )
                    if (initialItemName.isNotBlank() && pools.any { it.totalAvailableQty > 0.001 }) {
                        TextButton(onClick = { showAllAvailablePools = !showAllAvailablePools }) {
                            Text(if (showAllAvailablePools) "Match Item Only" else "Show All Pools")
                        }
                    }
                }

                if (visiblePools.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No unused Daily Production stock found for this selection. Add stock in the Daily Production tab or enter produced quantity manually.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    visiblePools.forEach { pool ->
                        val isSelected = selectedPool?.poolKey == pool.poolKey
                        val scopeBadge = if (pool.isNonBranded) {
                            "Non Branded Total"
                        } else {
                            "Customer: ${pool.customerName}"
                        }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (isSelected) {
                                NeonCyan.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) NeonCyan else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedPoolKey = pool.poolKey }
                                .testTag("daily_picker_pool_${pool.poolKey}")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val sz = if (pool.itemSize.isNotBlank()) " (${pool.itemSize})" else ""
                                    Text(
                                        text = "${pool.itemName}$sz",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${DateKeyUtils.formatQty(pool.totalAvailableQty)} ${pool.unit}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = PrestigeGold
                                    )
                                }
                                Text(
                                    text = scopeBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (pool.isNonBranded) CyberPurple else NeonCyan
                                )
                                if (pool.previousRemainingQty > 0.001 && pool.entries.size > 1) {
                                    Text(
                                        text = "Prev Due ${DateKeyUtils.formatQty(pool.previousRemainingQty)} + Latest ${DateKeyUtils.formatQty(pool.latestAddedQty)} = ${DateKeyUtils.formatQty(pool.totalAvailableQty)} ${pool.unit}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (selectedPool != null) {
                    HorizontalDivider()
                    Text(
                        text = "Choose Quantity (Max ${DateKeyUtils.formatQty(selectedPool.totalAvailableQty)} ${selectedPool.unit})",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        if (targetNeededQty > 0.0) {
                            val neededTake = minOf(targetNeededQty, availMax)
                            FilterChip(
                                selected = kotlin.math.abs(parsedTake - neededTake) < 0.01,
                                onClick = {
                                    qtyText = DateKeyUtils.formatQty(neededTake)
                                    errorText = null
                                },
                                label = { Text("Needed (${DateKeyUtils.formatQty(neededTake)})") }
                            )
                        }
                        FilterChip(
                            selected = availMax > 0.0 && kotlin.math.abs(parsedTake - (availMax * 0.5)) < 0.01,
                            onClick = {
                                qtyText = DateKeyUtils.formatQty(availMax * 0.5)
                                errorText = null
                            },
                            label = { Text("50%") }
                        )
                        FilterChip(
                            selected = availMax > 0.0 && kotlin.math.abs(parsedTake - availMax) < 0.01,
                            onClick = {
                                qtyText = DateKeyUtils.formatQty(availMax)
                                errorText = null
                            },
                            label = { Text("All (${DateKeyUtils.formatQty(availMax)})") }
                        )
                    }

                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = {
                            qtyText = it
                            errorText = null
                        },
                        label = { Text("Quantity to Use (${selectedPool.unit}) *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_picker_qty_input")
                    )

                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = PrestigeGold.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Due Kept for Future Use:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${DateKeyUtils.formatQty(remainingDueAfter)} ${selectedPool.unit}",
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (remainingDueAfter > 0.0) PrestigeGold else NeonEmerald
                            )
                        }
                    }

                    if (selectedPool.entries.size > 1) {
                        Text(
                            text = "Entries in Pool (Tap to prioritize):",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        selectedPool.entries.forEach { entry ->
                            val picked = preferredLogId == entry.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { preferredLogId = entry.id }
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${if (picked) "• " else ""}${entry.dateKey} • Prod ${DateKeyUtils.formatQty(entry.producedQty)} • Used ${DateKeyUtils.formatQty(entry.usedQty)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = if (picked) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Rem ${DateKeyUtils.formatQty(entry.remainingQty)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = PrestigeGold
                                )
                            }
                        }
                    }
                }

                if (!errorText.isNullOrBlank()) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            if (selectedPool != null) {
                Button(
                    onClick = {
                        val q = DateKeyUtils.parseNumber(qtyText) ?: -1.0
                        when {
                            q <= 0.0 -> errorText = "Enter quantity greater than 0."
                            q > selectedPool.totalAvailableQty + 0.001 ->
                                errorText = "Cannot exceed available pool (${DateKeyUtils.formatQty(selectedPool.totalAvailableQty)})."
                            else -> onApply(selectedPool, q.coerceAtMost(selectedPool.totalAvailableQty), preferredLogId)
                        }
                    },
                    modifier = Modifier.testTag("daily_picker_apply_button")
                ) {
                    Text("Use ${DateKeyUtils.formatQty(effectiveTake)} ${selectedPool.unit.ifBlank { unit }}")
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (allowManualFallback) {
                    TextButton(
                        onClick = onSwitchToManual,
                        modifier = Modifier.testTag("daily_picker_manual_button")
                    ) {
                        Text("Type Manually")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

private data class DailyProdDraftRow(
    val rowId: Long,
    val brandType: String = ItemCatalogUtils.BRANDED,
    val customerName: String = "",
    val itemName: String = "",
    val itemSize: String = "",
    val producedQtyText: String = "",
    val qcQtyText: String = "",
    val qcQtyManuallyEdited: Boolean = false,
    val unit: String = "pcs",
    val materialLinks: List<DraftMaterialLinkRow> = emptyList(),
    val linksManuallyEdited: Boolean = false,
    val qcMaterialLinks: List<DraftMaterialLinkRow> = emptyList(),
    val showCustomerDropdown: Boolean = false,
    val suppressCustomerSuggestionsForName: String? = null,
    val showItemSuggestions: Boolean = false,
    val suppressSuggestionsForName: String? = null
)

@Composable
private fun DailyProdCustomerSuggestionCard(
    query: String,
    customers: List<CustomerProfile>,
    onPickCustomer: (CustomerProfile) -> Unit,
    onDismiss: () -> Unit,
    testTagPrefix: String
) {
    val matches = remember(customers, query) {
        if (query.trim().isEmpty()) emptyList()
        else CustomerSuggestionLookup.filterByNamePrefix(customers, query)
    }
    if (matches.isEmpty()) return

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.58f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_customer_suggestions_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 180.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Matching Customers (${matches.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close customer suggestions",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            matches.forEachIndexed { cIdx, cust ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { onPickCustomer(cust) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("${testTagPrefix}_customer_suggestion_$cIdx"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = cust.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = TextIcePrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (cust.phone.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = cust.phone,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = TextNebulaMuted
                        )
                    }
                }
                if (cIdx < matches.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyProductionEditorSheet(
    existingLog: DailyProductionLog?,
    prefillCustomerName: String = "",
    prefillItemName: String = "",
    prefillItemSize: String = "",
    prefillBrandType: String = "",
    prefillUnit: String = "pcs",
    savedCustomers: List<CustomerProfile> = emptyList(),
    savedItems: List<SavedItem> = emptyList(),
    customerItemPresets: List<CustomerItemPreset> = emptyList(),
    allRegularPrices: List<RegularPriceItem> = emptyList(),
    existingPools: List<DailyProductionPoolSummary> = emptyList(),
    rawMaterialBalances: List<RawMaterialBalanceSummary> = emptyList(),
    historicalDailyProductions: List<DailyProductionLog> = emptyList(),
    existingQcRecords: List<QcRecord> = emptyList(),
    defaultDateKey: String,
    isSaving: Boolean,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onSave: (
        dateKey: String,
        customerName: String,
        itemName: String,
        itemSize: String,
        brandType: String,
        producedQty: Double,
        qcPassedQty: Double,
        packedQty: Double?,
        rejectedQty: Double?,
        unit: String,
        shiftOrLine: String,
        supervisor: String,
        packBatchNo: String,
        notes: String,
        rawMaterialLinks: List<RawMaterialLinkSpec>,
        qcRawMaterialLinks: List<RawMaterialLinkSpec>
    ) -> Unit,
    onSaveBatch: ((
        dateKey: String,
        items: List<DailyProductionBatchItemInput>,
        shiftOrLine: String,
        supervisor: String,
        packBatchNo: String,
        notes: String
    ) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )
    val existingLinkedQc = remember(existingLog, existingQcRecords) {
        existingLog?.let { ProductionQcSyncHelper.findLinkedQcRecordForDailyLog(it.id, existingQcRecords) }
    }

    var dateKey by remember(existingLog, defaultDateKey) {
        mutableStateOf(existingLog?.dateKey ?: defaultDateKey)
    }
    var shiftOrLine by remember(existingLog) { mutableStateOf(existingLog?.shiftOrLine ?: "") }
    var supervisor by remember(existingLog) { mutableStateOf(existingLog?.supervisor ?: "") }
    val internalPackBatchNo = remember(existingLog, existingLinkedQc) {
        existingLinkedQc?.packBatchNo.orEmpty()
    }
    var notes by remember(existingLog) { mutableStateOf(existingLog?.notes ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    // Single-entry state when editing an existing DailyProductionLog
    var brandType by remember(existingLog, prefillBrandType) {
        mutableStateOf(
            existingLog?.normalizedBrandType
                ?: ItemCatalogUtils.normalizeBrandType(prefillBrandType).ifBlank { ItemCatalogUtils.BRANDED }
        )
    }
    var customerName by remember(existingLog, prefillCustomerName) {
        mutableStateOf(existingLog?.customerName ?: prefillCustomerName)
    }
    var showCustomerNameDropdown by remember { mutableStateOf(false) }
    var suppressCustomerSuggestionsForName by remember(existingLog, prefillCustomerName) {
        mutableStateOf((existingLog?.customerName ?: prefillCustomerName).takeIf { it.isNotBlank() })
    }

    var itemName by remember(existingLog, prefillItemName) {
        mutableStateOf(existingLog?.itemName ?: prefillItemName)
    }
    var itemSize by remember(existingLog, prefillItemSize) {
        mutableStateOf(existingLog?.itemSize ?: prefillItemSize)
    }
    var producedQtyText by remember(existingLog) {
        mutableStateOf(existingLog?.let { DateKeyUtils.formatQty(it.producedQty) } ?: "")
    }
    var qcQtyText by remember(existingLog, existingLinkedQc) {
        mutableStateOf(
            when {
                existingLinkedQc != null -> DateKeyUtils.formatQty(existingLinkedQc.qcPassedQty)
                existingLog != null -> DateKeyUtils.formatQty(existingLog.producedQty)
                else -> ""
            }
        )
    }
    var qcQtyManuallyEdited by remember(existingLog, existingLinkedQc) {
        mutableStateOf(
            existingLog != null &&
                existingLinkedQc != null &&
                kotlin.math.abs(existingLinkedQc.qcPassedQty - existingLog.producedQty) > 0.001
        )
    }
    var unit by remember(existingLog, prefillUnit) {
        mutableStateOf(existingLog?.unit?.ifBlank { "pcs" } ?: prefillUnit.ifBlank { "pcs" })
    }
    var nextLinkRowId by remember { mutableStateOf(5000L) }
    val historicalProdLinksByItem = remember(historicalDailyProductions) {
        historicalDailyProductions
            .filter { it.rawMaterialLinks.isNotEmpty() && it.itemName.isNotBlank() }
            .sortedByDescending { it.dateKey }
            .groupBy { it.itemName.trim().lowercase() }
            .mapValues { (_, list) -> list.first().rawMaterialLinks }
    }
    fun buildDefaultQcDraftLinksForItem(name: String): List<DraftMaterialLinkRow> =
        ProductionQcSyncHelper.resolveCountableQcLinksForItem(
            itemName = name,
            historicalQcRecords = existingQcRecords,
            savedItems = savedItems
        ).map { l ->
            DraftMaterialLinkRow(
                linkId = nextLinkRowId++,
                materialName = l.materialName,
                materialUnit = l.materialUnit,
                materialNature = RawMaterialNature.COUNTABLE,
                qtyPerPieceText = if (l.qtyPerPiece > 0.0) DateKeyUtils.formatQty(l.qtyPerPiece) else "",
                inputUnit = l.inputUnit.ifBlank { l.materialUnit }
            )
        }

    val singleLinks = remember(existingLog) {
        mutableStateListOf<DraftMaterialLinkRow>().apply {
            existingLog?.rawMaterialLinks?.forEach { l ->
                add(
                    DraftMaterialLinkRow(
                        linkId = nextLinkRowId++,
                        materialName = l.materialName,
                        materialUnit = l.materialUnit,
                        materialNature = RawMaterialNature.UNCOUNTABLE,
                        qtyPerPieceText = if (l.qtyPerPiece > 0.0) DateKeyUtils.formatQty(l.qtyPerPiece) else "",
                        inputUnit = l.inputUnit.ifBlank { l.materialUnit },
                        outEntryId = l.outEntryId
                    )
                )
            }
        }
    }
    val singleQcLinks = remember(existingLog, existingLinkedQc) {
        mutableStateListOf<DraftMaterialLinkRow>().apply {
            val initialSpecs = existingLinkedQc?.rawMaterialLinks?.takeIf { it.isNotEmpty() }
                ?: existingLog?.itemName?.let {
                    ProductionQcSyncHelper.resolveCountableQcLinksForItem(
                        itemName = it,
                        historicalQcRecords = existingQcRecords,
                        savedItems = savedItems
                    )
                }.orEmpty()
            initialSpecs.forEach { l ->
                add(
                    DraftMaterialLinkRow(
                        linkId = nextLinkRowId++,
                        materialName = l.materialName,
                        materialUnit = l.materialUnit,
                        materialNature = RawMaterialNature.COUNTABLE,
                        qtyPerPieceText = if (l.qtyPerPiece > 0.0) DateKeyUtils.formatQty(l.qtyPerPiece) else "",
                        inputUnit = l.inputUnit.ifBlank { l.materialUnit },
                        outEntryId = l.outEntryId
                    )
                )
            }
        }
    }

    // Multi-item draft rows when adding new daily production entries
    var nextRowId by remember { mutableStateOf(2L) }
    val draftRows = remember(
        existingLog,
        prefillCustomerName,
        prefillItemName,
        prefillItemSize,
        prefillBrandType,
        prefillUnit
    ) {
        val prefillLinks = if (prefillItemName.isNotBlank()) {
            historicalProdLinksByItem[prefillItemName.trim().lowercase()].orEmpty().map { l ->
                DraftMaterialLinkRow(
                    linkId = nextLinkRowId++,
                    materialName = l.materialName,
                    materialUnit = l.materialUnit,
                    materialNature = RawMaterialNature.UNCOUNTABLE,
                    qtyPerPieceText = DateKeyUtils.formatQty(l.qtyPerPiece),
                    inputUnit = l.inputUnit.ifBlank { l.materialUnit }
                )
            }
        } else emptyList()
        val prefillQcLinks = if (prefillItemName.isNotBlank()) {
            buildDefaultQcDraftLinksForItem(prefillItemName)
        } else emptyList()
        mutableStateListOf(
            DailyProdDraftRow(
                rowId = 1L,
                brandType = ItemCatalogUtils.normalizeBrandType(prefillBrandType).ifBlank { ItemCatalogUtils.BRANDED },
                customerName = prefillCustomerName,
                itemName = prefillItemName,
                itemSize = prefillItemSize,
                producedQtyText = "",
                unit = prefillUnit.ifBlank { "pcs" },
                materialLinks = prefillLinks,
                qcMaterialLinks = prefillQcLinks,
                suppressCustomerSuggestionsForName = prefillCustomerName.takeIf { it.isNotBlank() },
                suppressSuggestionsForName = prefillItemName.takeIf { it.isNotBlank() }
            )
        )
    }

    var suppressSuggestionsForName by remember(existingLog, prefillItemName) {
        mutableStateOf((existingLog?.itemName ?: prefillItemName).takeIf { it.isNotBlank() })
    }
    var showItemSuggestionsPicker by remember { mutableStateOf(false) }
    val dailyItemInteraction = remember { MutableInteractionSource() }
    LaunchedEffect(dailyItemInteraction) {
        dailyItemInteraction.interactions.collect { interaction ->
            if (interaction is PressInteraction.Release) {
                showItemSuggestionsPicker = true
                suppressSuggestionsForName = null
            }
        }
    }
    val customerItemSuggestions = remember(customerItemPresets, customerName, itemName) {
        ItemCatalogSuggestionBuilder.buildCustomerSuggestions(
            customerItemPresets = customerItemPresets,
            customerName = customerName,
            customerPhone = "",
            query = itemName
        )
    }
    val catalogItemSuggestions = remember(allRegularPrices, savedItems, brandType, itemName) {
        ItemCatalogSuggestionBuilder.buildBrandedCatalogSuggestions(
            regularPrices = allRegularPrices,
            savedItems = savedItems,
            selectedBrandFilter = brandType,
            query = itemName
        )
    }
    // Strictly Customer Name only options + CustomerProfile list for prefix lookup
    val customerProfilesForLookup = remember(savedCustomers, existingPools) {
        val byLower = linkedMapOf<String, CustomerProfile>()
        savedCustomers.forEach { c ->
            val clean = c.name.trim()
            if (clean.isNotEmpty() && !clean.equals("Non Branded", ignoreCase = true)) {
                byLower.putIfAbsent(clean.lowercase(), c.copy(name = clean))
            }
        }
        existingPools.filter { !it.isNonBranded && it.customerName.isNotBlank() }.forEach { pool ->
            val clean = pool.customerName.trim()
            byLower.putIfAbsent(clean.lowercase(), CustomerProfile(name = clean))
        }
        byLower.values.sortedBy { it.name.lowercase() }
    }
    val customerNameOptions = remember(customerProfilesForLookup) {
        customerProfilesForLookup.map { it.name }
    }

    var validationError by remember { mutableStateOf<String?>(null) }
    val displayedError = validationError?.takeIf { it.isNotBlank() } ?: saveError?.takeIf { it.isNotBlank() }

    val isMultiAddMode = existingLog == null && onSaveBatch != null

    val isNonBranded = brandType == ItemCatalogUtils.NON_BRANDED
    val parsedNewProduced = (DateKeyUtils.parseNumber(producedQtyText) ?: 0.0).coerceAtLeast(0.0)

    // Carry-forward calculation (single edit mode)
    val matchingPool = remember(customerName, itemName, brandType, existingPools) {
        DailyProductionPoolCalculator.findMatchingPool(
            pools = existingPools,
            customerName = customerName,
            itemName = itemName,
            brandType = brandType
        )
    }
    val existingDueBeforeThisEntry = remember(matchingPool, existingLog) {
        val poolAvail = matchingPool?.totalAvailableQty ?: 0.0
        val selfRemaining = existingLog?.remainingQty ?: 0.0
        val samePool = existingLog != null && matchingPool != null &&
            existingLog.isNonBranded == matchingPool.isNonBranded &&
            ItemCatalogUtils.normalizeItemName(existingLog.itemName).equals(matchingPool.itemName, ignoreCase = true) &&
            (existingLog.isNonBranded ||
                DailyProductionPoolCalculator.normalizeCustomerKey(existingLog.customerName) == matchingPool.customerNameLower)
        if (samePool) (poolAvail - selfRemaining).coerceAtLeast(0.0) else poolAvail
    }
    val newEntryRemaining = (parsedNewProduced - (existingLog?.usedQty ?: 0.0)).coerceAtLeast(0.0)
    val projectedTotalAvailable = existingDueBeforeThisEntry + newEntryRemaining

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (existingLog == null) "Add Daily Production" else "Edit Daily Production",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = if (isMultiAddMode) {
                            "Add multiple Branded & Non Branded items • Separate Daily Ledger"
                        } else {
                            "Separate Daily Production Ledger"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_daily_prod_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close daily production editor"
                    )
                }
            }

            if (isMultiAddMode) {
                val brandedRowsCount = draftRows.count { it.brandType != ItemCatalogUtils.NON_BRANDED }
                val nonBrandedRowsCount = draftRows.count { it.brandType == ItemCatalogUtils.NON_BRANDED }
                val brandedTotalQty = draftRows
                    .filter { it.brandType != ItemCatalogUtils.NON_BRANDED }
                    .sumOf { (DateKeyUtils.parseNumber(it.producedQtyText) ?: 0.0).coerceAtLeast(0.0) }
                val nonBrandedTotalQty = draftRows
                    .filter { it.brandType == ItemCatalogUtils.NON_BRANDED }
                    .sumOf { (DateKeyUtils.parseNumber(it.producedQtyText) ?: 0.0).coerceAtLeast(0.0) }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = NeonCyan.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_prod_multi_summary_strip")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${draftRows.size} item(s)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Branded ($brandedRowsCount): ${DateKeyUtils.formatQty(brandedTotalQty)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFamily,
                            color = NeonCyan
                        )
                        Text(
                            text = "Non-Brand ($nonBrandedRowsCount): ${DateKeyUtils.formatQty(nonBrandedTotalQty)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFamily,
                            color = CyberPurple
                        )
                    }
                }

                draftRows.forEachIndexed { idx, row ->
                    val rowIsNonBranded = row.brandType == ItemCatalogUtils.NON_BRANDED
                    val rowAccent = if (rowIsNonBranded) CyberPurple else NeonCyan
                    val rowCustomerSuggestions = remember(customerItemPresets, row.customerName, row.itemName) {
                        ItemCatalogSuggestionBuilder.buildCustomerSuggestions(
                            customerItemPresets = customerItemPresets,
                            customerName = row.customerName,
                            customerPhone = "",
                            query = row.itemName
                        )
                    }
                    val rowCatalogSuggestions = remember(allRegularPrices, savedItems, row.brandType, row.itemName) {
                        ItemCatalogSuggestionBuilder.buildBrandedCatalogSuggestions(
                            regularPrices = allRegularPrices,
                            savedItems = savedItems,
                            selectedBrandFilter = row.brandType,
                            query = row.itemName
                        )
                    }
                    val rowMatchingPool = remember(row.customerName, row.itemName, row.brandType, existingPools) {
                        DailyProductionPoolCalculator.findMatchingPool(
                            pools = existingPools,
                            customerName = row.customerName,
                            itemName = row.itemName,
                            brandType = row.brandType
                        )
                    }
                    val rowParsedQty = (DateKeyUtils.parseNumber(row.producedQtyText) ?: 0.0).coerceAtLeast(0.0)
                    val rowPrevDue = rowMatchingPool?.totalAvailableQty ?: 0.0
                    val rowProjectedTotal = rowPrevDue + rowParsedQty

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                        border = BorderStroke(1.2.dp, rowAccent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_prod_row_card_$idx")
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Item #${idx + 1}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = rowAccent
                                    )
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = rowAccent.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, rowAccent.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = row.brandType,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = rowAccent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (draftRows.size > 1) {
                                    IconButton(
                                        onClick = {
                                            draftRows.removeAt(idx)
                                            validationError = null
                                        },
                                        modifier = Modifier.testTag("remove_daily_prod_row_$idx")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Remove item #${idx + 1}",
                                            tint = NeonRose,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ItemCatalogUtils.BRAND_TYPES.forEach { option ->
                                    val isSel = row.brandType == option
                                    FilterChip(
                                        selected = isSel,
                                        onClick = {
                                            draftRows[idx] = draftRows[idx].copy(brandType = option)
                                            validationError = null
                                        },
                                        label = { Text(option) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = if (option == ItemCatalogUtils.NON_BRANDED) {
                                                CyberPurple.copy(alpha = 0.24f)
                                            } else {
                                                NeonCyan.copy(alpha = 0.24f)
                                            },
                                            selectedLabelColor = if (option == ItemCatalogUtils.NON_BRANDED) {
                                                CyberPurple
                                            } else {
                                                NeonCyan
                                            }
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("daily_prod_row_${idx}_brand_${option.lowercase().replace(" ", "_")}")
                                    )
                                }
                            }

                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = row.customerName,
                                    onValueChange = { next ->
                                        val clipped = next.take(80)
                                        draftRows[idx] = draftRows[idx].copy(
                                            customerName = clipped,
                                            suppressCustomerSuggestionsForName = if (draftRows[idx].suppressCustomerSuggestionsForName != clipped) null else draftRows[idx].suppressCustomerSuggestionsForName
                                        )
                                        validationError = null
                                    },
                                    label = {
                                        Text(
                                            if (rowIsNonBranded) {
                                                "Customer Name (Optional for Non Branded)"
                                            } else {
                                                "Customer Name *"
                                            }
                                        )
                                    },
                                    singleLine = true,
                                    trailingIcon = if (customerNameOptions.isNotEmpty()) {
                                        {
                                            IconButton(
                                                onClick = {
                                                    draftRows[idx] = draftRows[idx].copy(showCustomerDropdown = true)
                                                },
                                                modifier = Modifier.testTag("daily_prod_row_${idx}_customer_dropdown_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.ArrowDropDown,
                                                    contentDescription = "Choose customer name for item #${idx + 1}"
                                                )
                                            }
                                        }
                                    } else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("daily_prod_row_${idx}_customer_input")
                                )
                                DropdownMenu(
                                    expanded = row.showCustomerDropdown,
                                    onDismissRequest = {
                                        draftRows[idx] = draftRows[idx].copy(showCustomerDropdown = false)
                                    }
                                ) {
                                    customerNameOptions.forEach { nameOpt ->
                                        DropdownMenuItem(
                                            text = { Text(nameOpt) },
                                            onClick = {
                                                draftRows[idx] = draftRows[idx].copy(
                                                    customerName = nameOpt,
                                                    suppressCustomerSuggestionsForName = nameOpt,
                                                    showCustomerDropdown = false
                                                )
                                                validationError = null
                                            }
                                        )
                                    }
                                }
                            }

                            if (!rowIsNonBranded &&
                                row.customerName.trim().isNotEmpty() &&
                                row.customerName != row.suppressCustomerSuggestionsForName
                            ) {
                                DailyProdCustomerSuggestionCard(
                                    query = row.customerName,
                                    customers = customerProfilesForLookup,
                                    onPickCustomer = { picked ->
                                        draftRows[idx] = draftRows[idx].copy(
                                            customerName = picked.name,
                                            suppressCustomerSuggestionsForName = picked.name
                                        )
                                        validationError = null
                                    },
                                    onDismiss = {
                                        draftRows[idx] = draftRows[idx].copy(
                                            suppressCustomerSuggestionsForName = draftRows[idx].customerName
                                        )
                                    },
                                    testTagPrefix = "daily_prod_row_$idx"
                                )
                            }

                            val rowItemInteraction = remember(row.rowId) { MutableInteractionSource() }
                            LaunchedEffect(rowItemInteraction, row.rowId) {
                                rowItemInteraction.interactions.collect { interaction ->
                                    if (interaction is PressInteraction.Release) {
                                        val curIndex = draftRows.indexOfFirst { it.rowId == row.rowId }
                                        if (curIndex >= 0) {
                                            draftRows[curIndex] = draftRows[curIndex].copy(
                                                showItemSuggestions = true,
                                                suppressSuggestionsForName = null
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = row.itemName,
                                onValueChange = { rawVal ->
                                    val next = rawVal.take(100)
                                    val cur = draftRows[idx]
                                    val autoLinks = if (!cur.linksManuallyEdited) {
                                        historicalProdLinksByItem[next.trim().lowercase()]?.map { l ->
                                            DraftMaterialLinkRow(
                                                linkId = nextLinkRowId++,
                                                materialName = l.materialName,
                                                materialUnit = l.materialUnit,
                                                materialNature = RawMaterialNature.UNCOUNTABLE,
                                                qtyPerPieceText = DateKeyUtils.formatQty(l.qtyPerPiece),
                                                inputUnit = l.inputUnit.ifBlank { l.materialUnit }
                                            )
                                        } ?: cur.materialLinks
                                    } else cur.materialLinks
                                    val autoQcLinks = buildDefaultQcDraftLinksForItem(next)
                                        .takeIf { it.isNotEmpty() } ?: cur.qcMaterialLinks
                                    draftRows[idx] = cur.copy(
                                        itemName = next,
                                        materialLinks = autoLinks,
                                        qcMaterialLinks = autoQcLinks,
                                        suppressSuggestionsForName = if (cur.suppressSuggestionsForName != next) null else cur.suppressSuggestionsForName,
                                        showItemSuggestions = if (next.isNotBlank()) true else cur.showItemSuggestions
                                    )
                                    validationError = null
                                },
                                label = { Text("Item Name *") },
                                supportingText = if ((allRegularPrices.isNotEmpty() || savedItems.isNotEmpty() || rowCustomerSuggestions.isNotEmpty()) && row.itemName.isBlank()) {
                                    { Text("Tap or type to pick from Customer & ${row.brandType} saved items") }
                                } else null,
                                interactionSource = rowItemInteraction,
                                trailingIcon = if (allRegularPrices.isNotEmpty() || savedItems.isNotEmpty() || customerItemPresets.isNotEmpty()) {
                                    {
                                        IconButton(
                                            onClick = {
                                                val cur = draftRows[idx]
                                                val nextOpen = !cur.showItemSuggestions
                                                draftRows[idx] = cur.copy(
                                                    showItemSuggestions = nextOpen,
                                                    suppressSuggestionsForName = if (nextOpen) null else cur.itemName
                                                )
                                            },
                                            modifier = Modifier.testTag("daily_prod_row_${idx}_item_picker_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ArrowDropDown,
                                                contentDescription = "Browse saved items for item #${idx + 1}"
                                            )
                                        }
                                    }
                                } else null,
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("daily_prod_row_${idx}_item_input")
                            )

                            val shouldShowRowSuggestions = row.showItemSuggestions ||
                                (row.itemName.trim().isNotEmpty() &&
                                    row.itemName != row.suppressSuggestionsForName &&
                                    (rowCustomerSuggestions.isNotEmpty() || rowCatalogSuggestions.isNotEmpty()))

                            if (shouldShowRowSuggestions) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (rowIsNonBranded) PrestigeGold.copy(alpha = 0.65f) else NeonCyan.copy(alpha = 0.65f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("daily_prod_row_${idx}_suggestions_card")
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
                                                text = "Saved Items (${row.brandType})",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (rowIsNonBranded) PrestigeGold else NeonCyan,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = {
                                                    val cur = draftRows[idx]
                                                    draftRows[idx] = cur.copy(
                                                        showItemSuggestions = false,
                                                        suppressSuggestionsForName = cur.itemName
                                                    )
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = "Close item suggestions",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        if (rowCustomerSuggestions.isNotEmpty()) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                            Text(
                                                text = "Saved for ${row.customerName.trim()} (${rowCustomerSuggestions.size})",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                            rowCustomerSuggestions.forEachIndexed { sIdx, suggestion ->
                                                CatalogSuggestionRow(
                                                    suggestion = suggestion,
                                                    accentColor = MaterialTheme.colorScheme.primary,
                                                    subtitlePrefix = "Customer Saved • ",
                                                    onClick = {
                                                        val cur = draftRows[idx]
                                                        val presetLinks = if (!cur.linksManuallyEdited) {
                                                            historicalProdLinksByItem[suggestion.itemName.trim().lowercase()]?.map { l ->
                                                                DraftMaterialLinkRow(
                                                                    linkId = nextLinkRowId++,
                                                                    materialName = l.materialName,
                                                                    materialUnit = l.materialUnit,
                                                                    materialNature = RawMaterialNature.UNCOUNTABLE,
                                                                    qtyPerPieceText = DateKeyUtils.formatQty(l.qtyPerPiece),
                                                                    inputUnit = l.inputUnit.ifBlank { l.materialUnit }
                                                                )
                                                            } ?: cur.materialLinks
                                                        } else cur.materialLinks
                                                        val presetQcLinks = buildDefaultQcDraftLinksForItem(suggestion.itemName)
                                                            .takeIf { it.isNotEmpty() } ?: cur.qcMaterialLinks
                                                        draftRows[idx] = cur.copy(
                                                            itemName = suggestion.itemName,
                                                            itemSize = suggestion.itemSize.ifBlank { cur.itemSize },
                                                            brandType = if (suggestion.brandType.isNotBlank()) {
                                                                ItemCatalogUtils.normalizeBrandType(suggestion.brandType)
                                                            } else cur.brandType,
                                                            unit = suggestion.unit.ifBlank { cur.unit },
                                                            materialLinks = presetLinks,
                                                            qcMaterialLinks = presetQcLinks,
                                                            suppressSuggestionsForName = suggestion.itemName,
                                                            showItemSuggestions = false
                                                        )
                                                    }
                                                )
                                                if (sIdx < rowCustomerSuggestions.lastIndex) {
                                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Text(
                                            text = "Saved ${row.brandType} Items (${rowCatalogSuggestions.size})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (rowIsNonBranded) PrestigeGold else NeonCyan,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                        if (rowCatalogSuggestions.isEmpty()) {
                                            Text(
                                                text = "No saved ${row.brandType} items matching.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        } else {
                                            rowCatalogSuggestions.forEachIndexed { sIdx, suggestion ->
                                                CatalogSuggestionRow(
                                                    suggestion = suggestion,
                                                    accentColor = if (rowIsNonBranded) PrestigeGold else NeonCyan,
                                                    subtitlePrefix = if (suggestion.isFromRegularPrice) "Regular Price • " else "",
                                                    onClick = {
                                                        val cur = draftRows[idx]
                                                        val presetLinks = if (!cur.linksManuallyEdited) {
                                                            historicalProdLinksByItem[suggestion.itemName.trim().lowercase()]?.map { l ->
                                                                DraftMaterialLinkRow(
                                                                    linkId = nextLinkRowId++,
                                                                    materialName = l.materialName,
                                                                    materialUnit = l.materialUnit,
                                                                    materialNature = RawMaterialNature.UNCOUNTABLE,
                                                                    qtyPerPieceText = DateKeyUtils.formatQty(l.qtyPerPiece),
                                                                    inputUnit = l.inputUnit.ifBlank { l.materialUnit }
                                                                )
                                                            } ?: cur.materialLinks
                                                        } else cur.materialLinks
                                                        val presetQcLinks = buildDefaultQcDraftLinksForItem(suggestion.itemName)
                                                            .takeIf { it.isNotEmpty() } ?: cur.qcMaterialLinks
                                                        draftRows[idx] = cur.copy(
                                                            itemName = suggestion.itemName,
                                                            itemSize = suggestion.itemSize.ifBlank { cur.itemSize },
                                                            brandType = if (suggestion.brandType.isNotBlank()) {
                                                                ItemCatalogUtils.normalizeBrandType(suggestion.brandType)
                                                            } else cur.brandType,
                                                            unit = suggestion.unit.ifBlank { cur.unit },
                                                            materialLinks = presetLinks,
                                                            qcMaterialLinks = presetQcLinks,
                                                            suppressSuggestionsForName = suggestion.itemName,
                                                            showItemSuggestions = false
                                                        )
                                                    }
                                                )
                                                if (sIdx < rowCatalogSuggestions.lastIndex) {
                                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = row.producedQtyText,
                                    onValueChange = { next ->
                                        val cur = draftRows[idx]
                                        draftRows[idx] = cur.copy(
                                            producedQtyText = next,
                                            qcQtyText = if (!cur.qcQtyManuallyEdited) next else cur.qcQtyText
                                        )
                                        validationError = null
                                    },
                                    label = { Text("Produced Qty *") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("daily_prod_row_${idx}_qty_input")
                                )
                                OutlinedTextField(
                                    value = row.qcQtyText,
                                    onValueChange = { nextQc ->
                                        draftRows[idx] = draftRows[idx].copy(
                                            qcQtyText = nextQc,
                                            qcQtyManuallyEdited = true
                                        )
                                        validationError = null
                                    },
                                    label = { Text("QC Qty") },
                                    trailingIcon = if (rowParsedQty > 0.0 && (row.qcQtyManuallyEdited || row.qcQtyText != row.producedQtyText)) {
                                        {
                                            TextButton(
                                                onClick = {
                                                    draftRows[idx] = draftRows[idx].copy(
                                                        qcQtyText = row.producedQtyText.ifBlank { DateKeyUtils.formatQty(rowParsedQty) },
                                                        qcQtyManuallyEdited = false
                                                    )
                                                    validationError = null
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("=Prod", style = MaterialTheme.typography.labelSmall, color = NeonEmerald)
                                            }
                                        }
                                    } else null,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .weight(1.05f)
                                        .testTag("daily_prod_row_${idx}_qc_qty_input")
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = row.itemSize,
                                    onValueChange = { next ->
                                        draftRows[idx] = draftRows[idx].copy(itemSize = next.take(40))
                                    },
                                    label = { Text("Size") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = row.unit,
                                    onValueChange = { next ->
                                        draftRows[idx] = draftRows[idx].copy(unit = next.take(20))
                                    },
                                    label = { Text("Unit") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.8f)
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                COMMON_UNITS.forEach { preset ->
                                    FilterChip(
                                        selected = row.unit.equals(preset, ignoreCase = true),
                                        onClick = { draftRows[idx] = draftRows[idx].copy(unit = preset) },
                                        label = { Text(preset) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }

                            if (row.itemName.isNotBlank() && (rowPrevDue > 0.001 || rowParsedQty > 0.0)) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = PrestigeGold.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Prev Due: ${DateKeyUtils.formatQty(rowPrevDue)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "+ New: ${DateKeyUtils.formatQty(rowParsedQty)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = NeonCyan
                                        )
                                        Text(
                                            text = "Pool: ${DateKeyUtils.formatQty(rowProjectedTotal)} ${row.unit.ifBlank { "pcs" }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = NeonEmerald
                                        )
                                    }
                                }
                            }

                            RawMaterialLinksEditorSection(
                                expectedNature = RawMaterialNature.UNCOUNTABLE,
                                links = row.materialLinks,
                                availableBalances = rawMaterialBalances,
                                baseQty = rowParsedQty,
                                baseUnitLabel = row.unit.ifBlank { "pcs" },
                                sectionTitle = "Link Uncountable Raw Materials (Auto OUT)",
                                onAddLink = { bal ->
                                    val defaultName = bal?.materialName.orEmpty()
                                    val defaultUnit = bal?.unit?.ifBlank { "kg" } ?: "kg"
                                    val defaultInUnit = RawMaterialUnitConverter.defaultInputUnit(
                                        defaultUnit,
                                        RawMaterialNature.UNCOUNTABLE
                                    )
                                    draftRows[idx] = draftRows[idx].copy(
                                        materialLinks = draftRows[idx].materialLinks + DraftMaterialLinkRow(
                                            linkId = nextLinkRowId++,
                                            materialName = defaultName,
                                            materialUnit = defaultUnit,
                                            materialNature = RawMaterialNature.UNCOUNTABLE,
                                            qtyPerPieceText = "",
                                            inputUnit = defaultInUnit
                                        ),
                                        linksManuallyEdited = true
                                    )
                                },
                                onUpdateLink = { linkIdx, updated ->
                                    val nextList = draftRows[idx].materialLinks.toMutableList()
                                    if (linkIdx in nextList.indices) nextList[linkIdx] = updated
                                    draftRows[idx] = draftRows[idx].copy(materialLinks = nextList, linksManuallyEdited = true)
                                },
                                onRemoveLink = { linkIdx ->
                                    val nextList = draftRows[idx].materialLinks.toMutableList()
                                    if (linkIdx in nextList.indices) nextList.removeAt(linkIdx)
                                    draftRows[idx] = draftRows[idx].copy(materialLinks = nextList, linksManuallyEdited = true)
                                }
                            )
                        }
                    }
                }

                // Quick add more items (Branded or Non Branded)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        enabled = !isSaving && draftRows.size < 50,
                        onClick = {
                            val lastBrandedCustomer = draftRows.lastOrNull {
                                it.brandType != ItemCatalogUtils.NON_BRANDED && it.customerName.isNotBlank()
                            }?.customerName.orEmpty()
                            draftRows.add(
                                DailyProdDraftRow(
                                    rowId = nextRowId++,
                                    brandType = ItemCatalogUtils.BRANDED,
                                    customerName = lastBrandedCustomer,
                                    unit = "pcs"
                                )
                            )
                            validationError = null
                        },
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("add_daily_prod_branded_row_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Branded", color = NeonCyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        enabled = !isSaving && draftRows.size < 50,
                        onClick = {
                            draftRows.add(
                                DailyProdDraftRow(
                                    rowId = nextRowId++,
                                    brandType = ItemCatalogUtils.NON_BRANDED,
                                    customerName = "",
                                    unit = "pcs"
                                )
                            )
                            validationError = null
                        },
                        border = BorderStroke(1.dp, CyberPurple.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("add_daily_prod_non_branded_row_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = CyberPurple,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Non Branded", color = CyberPurple, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                OutlinedTextField(
                    value = dateKey,
                    onValueChange = { dateKey = it.take(10) },
                    label = { Text("Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = "Pick daily production date"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_prod_date_input")
                )
            } else {
                Text(
                    text = "Production Type *",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ItemCatalogUtils.BRAND_TYPES.forEach { option ->
                        FilterChip(
                            selected = brandType == option,
                            onClick = { brandType = option },
                            label = { Text(option) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("daily_prod_brand_${option.lowercase().replace(" ", "_")}")
                        )
                    }
                }

                // ONLY Customer Name field in Daily Production customer section
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { next ->
                            val clipped = next.take(80)
                            customerName = clipped
                            if (suppressCustomerSuggestionsForName != clipped) {
                                suppressCustomerSuggestionsForName = null
                            }
                        },
                        label = {
                            Text(
                                if (isNonBranded) {
                                    "Customer Name (Optional for Non Branded)"
                                } else {
                                    "Customer Name *"
                                }
                            )
                        },
                        singleLine = true,
                        trailingIcon = if (customerNameOptions.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { showCustomerNameDropdown = true },
                                    modifier = Modifier.testTag("daily_prod_customer_dropdown_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ArrowDropDown,
                                        contentDescription = "Choose customer name"
                                    )
                                }
                            }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_prod_customer_input")
                    )
                    DropdownMenu(
                        expanded = showCustomerNameDropdown,
                        onDismissRequest = { showCustomerNameDropdown = false }
                    ) {
                        customerNameOptions.forEach { nameOpt ->
                            DropdownMenuItem(
                                text = { Text(nameOpt) },
                                onClick = {
                                    customerName = nameOpt
                                    suppressCustomerSuggestionsForName = nameOpt
                                    showCustomerNameDropdown = false
                                }
                            )
                        }
                    }
                }

                if (!isNonBranded &&
                    customerName.trim().isNotEmpty() &&
                    customerName != suppressCustomerSuggestionsForName
                ) {
                    DailyProdCustomerSuggestionCard(
                        query = customerName,
                        customers = customerProfilesForLookup,
                        onPickCustomer = { picked ->
                            customerName = picked.name
                            suppressCustomerSuggestionsForName = picked.name
                        },
                        onDismiss = {
                            suppressCustomerSuggestionsForName = customerName
                        },
                        testTagPrefix = "daily_prod_single"
                    )
                }

                OutlinedTextField(
                    value = itemName,
                    onValueChange = {
                        val next = it.take(100)
                        itemName = next
                        val resolved = buildDefaultQcDraftLinksForItem(next)
                        if (resolved.isNotEmpty()) {
                            singleQcLinks.clear()
                            singleQcLinks.addAll(resolved)
                        }
                        if (suppressSuggestionsForName != next) {
                            suppressSuggestionsForName = null
                        }
                        if (next.isNotBlank()) {
                            showItemSuggestionsPicker = true
                        }
                    },
                    label = { Text("Item Name *") },
                    supportingText = if ((allRegularPrices.isNotEmpty() || savedItems.isNotEmpty() || customerItemSuggestions.isNotEmpty()) && itemName.isBlank()) {
                        { Text("Tap or type to pick from Customer & $brandType saved items") }
                    } else null,
                    interactionSource = dailyItemInteraction,
                    trailingIcon = if (allRegularPrices.isNotEmpty() || savedItems.isNotEmpty() || customerItemPresets.isNotEmpty()) {
                        {
                            IconButton(
                                onClick = {
                                    val nextOpen = !showItemSuggestionsPicker
                                    showItemSuggestionsPicker = nextOpen
                                    suppressSuggestionsForName = if (nextOpen) null else itemName
                                },
                                modifier = Modifier.testTag("daily_prod_item_picker_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowDropDown,
                                    contentDescription = "Browse saved items"
                                )
                            }
                        }
                    } else null,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daily_prod_item_input")
                )

                val shouldShowDailySuggestions = showItemSuggestionsPicker ||
                    (itemName.trim().isNotEmpty() &&
                        itemName != suppressSuggestionsForName &&
                        (customerItemSuggestions.isNotEmpty() || catalogItemSuggestions.isNotEmpty()))

                if (shouldShowDailySuggestions) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                        border = BorderStroke(
                            1.dp,
                            if (isNonBranded) PrestigeGold.copy(alpha = 0.65f) else NeonCyan.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_prod_item_suggestions_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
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
                                    text = "Saved Items ($brandType)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isNonBranded) PrestigeGold else NeonCyan,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        showItemSuggestionsPicker = false
                                        suppressSuggestionsForName = itemName
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Close item suggestions",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            if (customerItemSuggestions.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(
                                    text = "Saved for ${customerName.trim()} (${customerItemSuggestions.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                                customerItemSuggestions.forEachIndexed { idx, suggestion ->
                                    CatalogSuggestionRow(
                                        suggestion = suggestion,
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        subtitlePrefix = "Customer Saved • ",
                                        onClick = {
                                            itemName = suggestion.itemName
                                            if (suggestion.itemSize.isNotBlank()) itemSize = suggestion.itemSize
                                            if (suggestion.brandType.isNotBlank()) {
                                                brandType = ItemCatalogUtils.normalizeBrandType(suggestion.brandType)
                                            }
                                            if (suggestion.unit.isNotBlank()) unit = suggestion.unit
                                            val resolved = buildDefaultQcDraftLinksForItem(suggestion.itemName)
                                            if (resolved.isNotEmpty()) {
                                                singleQcLinks.clear()
                                                singleQcLinks.addAll(resolved)
                                            }
                                            suppressSuggestionsForName = suggestion.itemName
                                            showItemSuggestionsPicker = false
                                        }
                                    )
                                    if (idx < customerItemSuggestions.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "Saved $brandType Items & Prices (${catalogItemSuggestions.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isNonBranded) PrestigeGold else NeonCyan,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                            if (catalogItemSuggestions.isEmpty()) {
                                Text(
                                    text = "No saved $brandType items matching.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            } else {
                                catalogItemSuggestions.forEachIndexed { idx, suggestion ->
                                    CatalogSuggestionRow(
                                        suggestion = suggestion,
                                        accentColor = if (isNonBranded) PrestigeGold else NeonCyan,
                                        subtitlePrefix = if (suggestion.isFromRegularPrice) "Regular Price • " else "",
                                        onClick = {
                                            itemName = suggestion.itemName
                                            if (suggestion.itemSize.isNotBlank()) itemSize = suggestion.itemSize
                                            if (suggestion.brandType.isNotBlank()) {
                                                brandType = ItemCatalogUtils.normalizeBrandType(suggestion.brandType)
                                            }
                                            if (suggestion.unit.isNotBlank()) unit = suggestion.unit
                                            val resolved = buildDefaultQcDraftLinksForItem(suggestion.itemName)
                                            if (resolved.isNotEmpty()) {
                                                singleQcLinks.clear()
                                                singleQcLinks.addAll(resolved)
                                            }
                                            suppressSuggestionsForName = suggestion.itemName
                                            showItemSuggestionsPicker = false
                                        }
                                    )
                                    if (idx < catalogItemSuggestions.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = itemSize,
                        onValueChange = { itemSize = it.take(40) },
                        label = { Text("Size (optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dateKey,
                        onValueChange = { dateKey = it.take(10) },
                        label = { Text("Date (YYYY-MM-DD) *") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = { showDatePicker = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = "Pick daily production date"
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1.25f)
                            .testTag("daily_prod_date_input")
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = producedQtyText,
                        onValueChange = { next ->
                            producedQtyText = next
                            if (!qcQtyManuallyEdited) {
                                qcQtyText = next
                            }
                            validationError = null
                        },
                        label = { Text("Produced Qty *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("daily_prod_qty_input")
                    )
                    OutlinedTextField(
                        value = qcQtyText,
                        onValueChange = { nextQc ->
                            qcQtyText = nextQc
                            qcQtyManuallyEdited = true
                            validationError = null
                        },
                        label = { Text("QC Qty") },
                        trailingIcon = if (parsedNewProduced > 0.0 && (qcQtyManuallyEdited || qcQtyText != producedQtyText)) {
                            {
                                TextButton(
                                    onClick = {
                                        qcQtyText = producedQtyText.ifBlank { DateKeyUtils.formatQty(parsedNewProduced) }
                                        qcQtyManuallyEdited = false
                                        validationError = null
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("=Prod", style = MaterialTheme.typography.labelSmall, color = NeonEmerald)
                                }
                            }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1.05f)
                            .testTag("daily_prod_qc_qty_input")
                    )
                }

                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it.take(20) },
                    label = { Text("Unit") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    COMMON_UNITS.forEach { preset ->
                        FilterChip(
                            selected = unit.equals(preset, ignoreCase = true),
                            onClick = { unit = preset },
                            label = { Text(preset) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                if (itemName.isNotBlank() && (existingDueBeforeThisEntry > 0.001 || parsedNewProduced > 0.0)) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = PrestigeGold.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_prod_carry_forward_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (isNonBranded) {
                                    "Non Branded Stock Pool Summary"
                                } else {
                                    "Customer Due & Total Available Summary"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = PrestigeGold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Previous Due: ${DateKeyUtils.formatQty(existingDueBeforeThisEntry)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "+ New: ${DateKeyUtils.formatQty(newEntryRemaining)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonCyan
                                )
                                Text(
                                    text = "Total: ${DateKeyUtils.formatQty(projectedTotalAvailable)} ${unit.ifBlank { "pcs" }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonEmerald
                                )
                            }
                        }
                    }
                }

                RawMaterialLinksEditorSection(
                    expectedNature = RawMaterialNature.UNCOUNTABLE,
                    links = singleLinks,
                    availableBalances = rawMaterialBalances,
                    baseQty = parsedNewProduced,
                    baseUnitLabel = unit.ifBlank { "pcs" },
                    sectionTitle = "Link Uncountable Raw Materials (Auto OUT)",
                    onAddLink = { bal ->
                        val defaultName = bal?.materialName.orEmpty()
                        val defaultUnit = bal?.unit?.ifBlank { "kg" } ?: "kg"
                        singleLinks.add(
                            DraftMaterialLinkRow(
                                linkId = nextLinkRowId++,
                                materialName = defaultName,
                                materialUnit = defaultUnit,
                                materialNature = RawMaterialNature.UNCOUNTABLE,
                                qtyPerPieceText = "",
                                inputUnit = RawMaterialUnitConverter.defaultInputUnit(
                                    defaultUnit,
                                    RawMaterialNature.UNCOUNTABLE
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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = shiftOrLine,
                    onValueChange = { shiftOrLine = it.take(60) },
                    label = { Text("Shift / Line") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = supervisor,
                    onValueChange = { supervisor = it.take(60) },
                    label = { Text("Supervisor / QC") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Notes (optional)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (!displayedError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = displayedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    enabled = !isSaving,
                    onClick = {
                        val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey)
                        if (normalizedDate == null) {
                            validationError = "Date must match YYYY-MM-DD."
                            return@Button
                        }
                        val batchSaver = onSaveBatch
                        if (existingLog == null && batchSaver != null) {
                            if (draftRows.isEmpty()) {
                                validationError = "Add at least 1 daily production item."
                                return@Button
                            }
                            val parsedBatchItems = mutableListOf<DailyProductionBatchItemInput>()
                            for (i in draftRows.indices) {
                                val r = draftRows[i]
                                val rowNonBranded = r.brandType == ItemCatalogUtils.NON_BRANDED
                                val cleanCustomer = DailyProductionPoolCalculator.normalizeCustomerName(r.customerName)
                                val cleanItem = ItemCatalogUtils.normalizeItemName(r.itemName)
                                val qty = DateKeyUtils.parseNumber(r.producedQtyText)
                                val qcQty = when {
                                    r.qcQtyText.isBlank() && !r.qcQtyManuallyEdited -> qty
                                    r.qcQtyText.isBlank() -> 0.0
                                    else -> DateKeyUtils.parseNumber(r.qcQtyText)
                                }
                                when {
                                    !rowNonBranded && cleanCustomer.isEmpty() -> {
                                        validationError = "Item #${i + 1}: Customer Name is required for Branded production."
                                        return@Button
                                    }
                                    cleanItem.isEmpty() -> {
                                        validationError = "Item #${i + 1}: Please enter an item name."
                                        return@Button
                                    }
                                    qty == null || qty <= 0.0 || qty > 1_000_000.0 -> {
                                        validationError = "Item #${i + 1}: Produced quantity must be greater than 0."
                                        return@Button
                                    }
                                    qcQty == null || qcQty < 0.0 || qcQty > 1_000_000.0 -> {
                                        validationError = "Item #${i + 1}: QC quantity must be 0 or more."
                                        return@Button
                                    }
                                    else -> {
                                        val qcLinks = if (qcQty > 0.0) {
                                            draftLinksToSpecs(
                                                links = r.qcMaterialLinks,
                                                baseQty = qcQty,
                                                expectedNature = RawMaterialNature.COUNTABLE
                                            )
                                        } else emptyList()
                                        val internalPacked = if (qcQty > 0.0) qcQty else null
                                        val internalRejected = if (qcQty > 0.0) (qty - qcQty).coerceAtLeast(0.0) else null
                                        parsedBatchItems.add(
                                            DailyProductionBatchItemInput(
                                                customerName = cleanCustomer,
                                                itemName = cleanItem,
                                                itemSize = ItemCatalogUtils.normalizeItemSize(r.itemSize),
                                                brandType = r.brandType,
                                                producedQty = qty,
                                                qcPassedQty = qcQty,
                                                packedQty = internalPacked,
                                                rejectedQty = internalRejected,
                                                unit = r.unit.trim().ifBlank { "pcs" },
                                                rawMaterialLinks = draftLinksToSpecs(
                                                    links = r.materialLinks,
                                                    baseQty = qty,
                                                    expectedNature = RawMaterialNature.UNCOUNTABLE
                                                ),
                                                qcRawMaterialLinks = qcLinks
                                            )
                                        )
                                    }
                                }
                            }
                            validationError = null
                            batchSaver(
                                normalizedDate,
                                parsedBatchItems,
                                shiftOrLine,
                                supervisor,
                                internalPackBatchNo,
                                notes
                            )
                        } else {
                            val cleanCustomer = DailyProductionPoolCalculator.normalizeCustomerName(customerName)
                            val cleanItem = ItemCatalogUtils.normalizeItemName(itemName)
                            val qty = DateKeyUtils.parseNumber(producedQtyText)
                            val qcQty = when {
                                qcQtyText.isBlank() && !qcQtyManuallyEdited -> qty
                                qcQtyText.isBlank() -> 0.0
                                else -> DateKeyUtils.parseNumber(qcQtyText)
                            }
                            val existingDispatched = existingLinkedQc?.dispatchedQty ?: 0.0
                            when {
                                !isNonBranded && cleanCustomer.isEmpty() ->
                                    validationError = "Customer Name is required for Branded production."
                                cleanItem.isEmpty() ->
                                    validationError = "Please enter an item name."
                                qty == null || qty <= 0.0 || qty > 1_000_000.0 ->
                                    validationError = "Produced quantity must be greater than 0."
                                existingLog != null && qty < existingLog.usedQty - 0.001 ->
                                    validationError = "Produced qty cannot be less than already used (${DateKeyUtils.formatQty(existingLog.usedQty)})."
                                qcQty == null || qcQty < 0.0 || qcQty > 1_000_000.0 ->
                                    validationError = "QC quantity must be 0 or more."
                                qcQty == 0.0 && existingDispatched > 0.001 ->
                                    validationError = "Cannot clear QC because ${DateKeyUtils.formatQty(existingDispatched)} $unit was already dispatched."
                                existingLinkedQc != null && qcQty > 0.0 && qcQty < existingDispatched - 0.001 ->
                                    validationError = "QC qty cannot be less than already dispatched (${DateKeyUtils.formatQty(existingDispatched)})."
                                else -> {
                                    validationError = null
                                    val specs = draftLinksToSpecs(
                                        links = singleLinks,
                                        baseQty = qty,
                                        expectedNature = RawMaterialNature.UNCOUNTABLE
                                    )
                                    val qcSpecs = if (qcQty > 0.0) {
                                        draftLinksToSpecs(
                                            links = singleQcLinks,
                                            baseQty = qcQty,
                                            expectedNature = RawMaterialNature.COUNTABLE
                                        )
                                    } else emptyList()
                                    val internalPacked = if (qcQty > 0.0) qcQty.coerceAtLeast(existingDispatched) else null
                                    val internalRejected = if (qcQty > 0.0) (qty - qcQty).coerceAtLeast(0.0) else null
                                    onSave(
                                        normalizedDate,
                                        cleanCustomer,
                                        cleanItem,
                                        ItemCatalogUtils.normalizeItemSize(itemSize),
                                        brandType,
                                        qty,
                                        qcQty,
                                        internalPacked,
                                        internalRejected,
                                        unit.trim().ifBlank { "pcs" },
                                        shiftOrLine,
                                        supervisor,
                                        internalPackBatchNo,
                                        notes,
                                        specs,
                                        qcSpecs
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("save_daily_production_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        when {
                            existingLog != null -> "Update Entry"
                            isMultiAddMode && draftRows.size > 1 -> "Save ${draftRows.size} Items"
                            else -> "Save Daily Production"
                        }
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toUtcMillis(dateKey)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            dateKey = DateKeyUtils.fromUtcMillis(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Dec2026RawMaterialSyncSheet(
    overview: Dec2026SyncOverview,
    rawMaterialBalances: List<RawMaterialBalanceSummary>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSyncNow: (Map<String, List<RawMaterialLinkSpec>>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )
    var nextRowId by remember(overview) { mutableStateOf(1L) }
    val draftLinksByItemKey = remember(overview) {
        mutableStateMapOf<String, List<DraftMaterialLinkRow>>().apply {
            overview.itemStatuses.forEach { status ->
                val itemKey = ItemCatalogUtils.normalizeItemName(status.itemName).lowercase()
                val (rows, nextId) = specsToDraftLinks(status.resolvedLinks, nextRowId)
                nextRowId = nextId
                this[itemKey] = rows
            }
        }
    }
    var expandedItemKey by remember(overview) {
        val firstNeeds = overview.itemStatuses.firstOrNull { !it.hasRecipe }
        mutableStateOf(firstNeeds?.let { ItemCatalogUtils.normalizeItemName(it.itemName).lowercase() })
    }
    val totalOrderedQty = remember(overview) {
        overview.itemStatuses.sumOf { it.totalOrderedQty }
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Dec 2026 Production ↔ Raw Material",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextIcePrimary
                    )
                    Text(
                        text = "Auto-balances Dec 2026 produced quantities against Raw Materials. Jan 2027+ stays manual.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextNebulaMuted
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_dec26_sync_sheet_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close December 2026 sync sheet"
                    )
                }
            }

            // Summary KPI Strip
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = DeepNavyBg.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Dec Orders", style = MaterialTheme.typography.labelSmall, color = TextNebulaMuted)
                            Text(
                                text = "${overview.dec26OrdersCount} (${DateKeyUtils.formatQty(totalOrderedQty)})",
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Produced Batches", style = MaterialTheme.typography.labelSmall, color = TextNebulaMuted)
                            Text(
                                text = "${overview.syncedBatchesCount}/${overview.producedBatchesCount} Synced",
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = NeonEmerald
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pending Sync", style = MaterialTheme.typography.labelSmall, color = TextNebulaMuted)
                            Text(
                                text = "${overview.pendingSyncBatchesCount} batches",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (overview.pendingSyncBatchesCount > 0) PrestigeGold else NeonEmerald
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Needs Recipe", style = MaterialTheme.typography.labelSmall, color = TextNebulaMuted)
                            Text(
                                text = "${overview.missingRecipeBatchesCount} batches",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (overview.missingRecipeBatchesCount > 0) NeonRose else NeonEmerald
                            )
                        }
                    }
                }
            }

            if (overview.itemStatuses.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = GlassNavySurface,
                    border = BorderStroke(1.dp, GlassNavyElevated),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No December 2026 orders or production batches found yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextNebulaMuted,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                overview.itemStatuses.forEachIndexed { idx, status ->
                    val itemKey = ItemCatalogUtils.normalizeItemName(status.itemName).lowercase()
                    val currentDraftRows = draftLinksByItemKey[itemKey].orEmpty()
                    val currentSpecs = draftLinksToSpecs(
                        links = currentDraftRows,
                        baseQty = status.totalProducedQty.coerceAtLeast(1.0),
                        expectedNature = null
                    )
                    val isExpanded = expandedItemKey == itemKey
                    val statusLabel = when {
                        currentSpecs.isEmpty() -> "Needs Recipe"
                        status.needsSync -> "Pending Sync"
                        else -> "Balanced"
                    }
                    val statusColor = when {
                        currentSpecs.isEmpty() -> NeonRose
                        status.needsSync -> PrestigeGold
                        else -> NeonEmerald
                    }

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = GlassNavySurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = status.itemName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TextIcePrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Ordered: ${DateKeyUtils.formatQty(status.totalOrderedQty)} • Produced: ${DateKeyUtils.formatQty(status.totalProducedQty)} • Batches: ${status.syncedBatchesCount}/${status.producedBatchesCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = TextNebulaMuted
                                    )
                                }
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = statusColor.copy(alpha = 0.16f),
                                    border = BorderStroke(0.8.dp, statusColor.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            if (currentSpecs.isNotEmpty() && !isExpanded) {
                                Text(
                                    text = currentSpecs.joinToString(" • ") {
                                        "${it.materialName}: ${DateKeyUtils.formatQty(it.qtyPerPiece)} ${it.inputUnit}/u"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonCyan
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    expandedItemKey = if (isExpanded) null else itemKey
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("dec26_edit_recipe_btn_$idx")
                            ) {
                                Icon(
                                    imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = if (isExpanded) "Hide materials for ${status.itemName}" else "Assign materials for ${status.itemName}",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    when {
                                        isExpanded -> "Hide Materials (${currentSpecs.size})"
                                        currentSpecs.isEmpty() -> "Assign Materials (Recipe)"
                                        else -> "Edit Materials (${currentSpecs.size})"
                                    }
                                )
                            }

                            AnimatedVisibility(visible = isExpanded) {
                                RawMaterialLinksEditorSection(
                                    expectedNature = null,
                                    links = currentDraftRows,
                                    availableBalances = rawMaterialBalances,
                                    baseQty = status.totalProducedQty.coerceAtLeast(1.0),
                                    baseUnitLabel = "unit",
                                    sectionTitle = "Materials per 1 unit of ${status.itemName}",
                                    onAddLink = { bal ->
                                        val targetNature = bal?.materialNature ?: RawMaterialNature.UNCOUNTABLE
                                        val matUnit = bal?.unit?.ifBlank { if (targetNature == RawMaterialNature.COUNTABLE) "pcs" else "kg" }
                                            ?: if (targetNature == RawMaterialNature.COUNTABLE) "pcs" else "kg"
                                        val inUnit = RawMaterialUnitConverter.defaultInputUnit(matUnit, targetNature)
                                        val nextList = currentDraftRows + DraftMaterialLinkRow(
                                            linkId = nextRowId++,
                                            materialName = bal?.materialName.orEmpty(),
                                            materialUnit = matUnit,
                                            materialNature = targetNature,
                                            qtyPerPieceText = if (targetNature == RawMaterialNature.COUNTABLE) "1" else "",
                                            inputUnit = inUnit
                                        )
                                        draftLinksByItemKey[itemKey] = nextList
                                    },
                                    onUpdateLink = { linkIdx, updated ->
                                        val mutable = currentDraftRows.toMutableList()
                                        if (linkIdx in mutable.indices) {
                                            mutable[linkIdx] = updated
                                            draftLinksByItemKey[itemKey] = mutable
                                        }
                                    },
                                    onRemoveLink = { linkIdx ->
                                        val mutable = currentDraftRows.toMutableList()
                                        if (linkIdx in mutable.indices) {
                                            mutable.removeAt(linkIdx)
                                            draftLinksByItemKey[itemKey] = mutable
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close")
                }
                Button(
                    enabled = !isSaving && overview.hasAnyDec26Activity,
                    onClick = {
                        val recipes = buildMap<String, List<RawMaterialLinkSpec>> {
                            overview.itemStatuses.forEach { st ->
                                val k = ItemCatalogUtils.normalizeItemName(st.itemName).lowercase()
                                val rows = draftLinksByItemKey[k].orEmpty()
                                val specs = draftLinksToSpecs(
                                    links = rows,
                                    baseQty = 1.0,
                                    expectedNature = null
                                )
                                if (specs.isNotEmpty()) {
                                    put(k, specs)
                                }
                            }
                        }
                        onSyncNow(recipes)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonEmerald,
                        contentColor = DeepNavyBg
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("sync_dec26_balance_btn")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = DeepNavyBg
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("Balance Dec 2026 Stock")
                }
            }
        }
    }
}


