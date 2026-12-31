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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.PriorityHigh
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CatalogItemSuggestion
import com.example.data.model.CustomerIdentityUtils
import com.example.data.model.CustomerItemPreset
import com.example.data.model.CustomerItemPresetLookup
import com.example.data.model.CustomerOrder
import com.example.data.model.CustomerProfile
import com.example.data.model.CustomerSuggestionLookup
import com.example.data.model.DailyProductionLog
import com.example.data.model.DateKeyUtils
import com.example.data.model.Dec2026ProductionRawMaterialSync
import com.example.data.model.ItemCatalogSuggestionBuilder
import com.example.data.model.ItemCatalogUtils
import com.example.data.model.OrderDuplicateLookup
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderPricingCalculator
import com.example.data.model.OrderProfitResolver
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentChannels
import com.example.data.model.PaymentStatus
import com.example.data.model.ProfitSettings
import com.example.data.model.QcRecord
import com.example.data.model.RawMaterialBalanceSummary
import com.example.data.model.RawMaterialLinkSpec
import com.example.data.model.RawMaterialNature
import com.example.data.model.RawMaterialUnitConverter
import com.example.data.model.RegularPriceItem
import com.example.data.model.SavedItem
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.PrestigeGold

val COMMON_UNITS = listOf("pcs", "kg", "box", "pack", "L", "dozen")
val BUSINESS_TYPES = listOf(
    "Retail",
    "Wholesale",
    "Factory",
    "Distributor",
    "Restaurant",
    "Corporate",
    "Dealer",
    "Online Shop"
)

private enum class OrderDatePickerTarget {
    ORDER_DATE,
    EST_DELIVERY_DATE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderEditorSheet(
    existingOrder: CustomerOrder?,
    prefillCustomer: CustomerProfile?,
    savedCustomers: List<CustomerProfile>,
    savedItems: List<SavedItem>,
    customerItemPresets: List<CustomerItemPreset> = emptyList(),
    allRegularPrices: List<RegularPriceItem> = emptyList(),
    existingOrders: List<CustomerOrder> = emptyList(),
    collectorSuggestions: List<String> = emptyList(),
    globalSellProfitPercent: Double = 0.0,
    rawMaterialBalances: List<RawMaterialBalanceSummary> = emptyList(),
    historicalDailyProductions: List<DailyProductionLog> = emptyList(),
    historicalQcRecords: List<QcRecord> = emptyList(),
    defaultDateKey: String,
    isSaving: Boolean,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onSaveItemToCatalog: (
        name: String,
        defaultSize: String,
        defaultBrandType: String,
        unit: String,
        unitPrice: Double,
        defaultCostPrice: Double,
        defaultProfitPercent: Double
    ) -> Unit,
    onSaveCustomerItemPreset: (
        customerName: String,
        customerPhone: String,
        itemName: String,
        itemSize: String,
        brandType: String,
        unit: String,
        unitPrice: Double,
        costPrice: Double,
        profitPercent: Double
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onSave: (
        targetExistingOrder: CustomerOrder?,
        dateKey: String,
        customerId: String,
        customerName: String,
        customerPhone: String,
        items: List<OrderLineItem>,
        subtotalAmount: Double,
        vatPercent: Double,
        vatAmount: Double,
        taxPercent: Double,
        taxAmount: Double,
        totalAmount: Double,
        totalCostAmount: Double,
        profitPercent: Double,
        paidAmount: Double,
        deliveryAddress: String,
        estimatedDeliveryDate: String,
        urgentDelivery: Boolean,
        deliveryWithinDays: Int,
        notes: String,
        status: OrderStatus,
        paymentStatus: PaymentStatus,
        paymentMethod: String,
        collectedBy: String,
        chequeNumber: String,
        chequePersonName: String,
        saveCustomerToDirectory: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )
    var activeTargetOrder by remember(existingOrder) { mutableStateOf(existingOrder) }
    val isCancelled = activeTargetOrder?.orderStatus == OrderStatus.CANCELLED

    var dateKey by remember(existingOrder, defaultDateKey) {
        mutableStateOf(existingOrder?.dateKey ?: defaultDateKey)
    }
    var selectedCustomerId by remember(existingOrder, prefillCustomer) {
        mutableStateOf(existingOrder?.customerId ?: prefillCustomer?.id ?: "")
    }
    var customerName by remember(existingOrder, prefillCustomer) {
        mutableStateOf(existingOrder?.customerName ?: prefillCustomer?.name ?: "")
    }
    var customerPhone by remember(existingOrder, prefillCustomer) {
        mutableStateOf(existingOrder?.customerPhone ?: prefillCustomer?.phone ?: "")
    }
    var deliveryAddress by remember(existingOrder, prefillCustomer) {
        mutableStateOf(existingOrder?.deliveryAddress ?: prefillCustomer?.address ?: "")
    }
    var saveCustomerChecked by remember(existingOrder, prefillCustomer) {
        mutableStateOf(existingOrder == null && prefillCustomer == null)
    }
    var customerPickerExpanded by remember { mutableStateOf(false) }
    var suppressCustomerSuggestionsForName by remember(existingOrder, prefillCustomer) {
        mutableStateOf((existingOrder?.customerName ?: prefillCustomer?.name)?.takeIf { it.isNotBlank() })
    }
    var showCustomerSuggestionsBox by remember { mutableStateOf(false) }
    var allowDuplicateOverrideSig by remember(existingOrder) { mutableStateOf<String?>(null) }
    var selectedOrderLoadedBanner by remember(existingOrder) { mutableStateOf<String?>(null) }

    val orderItems = remember(existingOrder) {
        mutableStateListOf<OrderLineItem>().apply {
            if (existingOrder != null) {
                addAll(existingOrder.effectiveItems)
            }
        }
    }

    // Current draft item inputs
    var draftItemName by remember { mutableStateOf("") }
    var draftItemSize by remember { mutableStateOf("") }
    var draftBrandType by remember { mutableStateOf("") }
    var draftQtyText by remember { mutableStateOf("1") }
    var draftUnit by remember { mutableStateOf("pcs") }
    var draftUnitPriceText by remember { mutableStateOf("0") }
    var draftIsGift by remember { mutableStateOf(false) }
    var draftPriceBeforeGift by remember { mutableStateOf("") }
    var draftCostPriceText by remember { mutableStateOf("") }
    var draftProfitPercentText by remember { mutableStateOf("") }
    var orderProfitPercentText by remember(existingOrder) {
        mutableStateOf(
            existingOrder?.profitPercent?.takeIf { it > 0.0 }?.let { DateKeyUtils.formatQty(it) } ?: ""
        )
    }
    var editingItemIndex by remember { mutableStateOf<Int?>(null) }
    var suppressSuggestionsForName by remember { mutableStateOf<String?>(null) }
    var showItemPicker by remember { mutableStateOf(false) }
    var presetBannerText by remember { mutableStateOf<String?>(null) }
    var lastAutoFilledPair by remember { mutableStateOf<String?>(null) }
    val draftRawMaterialLinks = remember(existingOrder) { mutableStateListOf<DraftMaterialLinkRow>() }
    var nextOrderMatLinkId by remember(existingOrder) { mutableStateOf(1L) }
    var expandOrderMatLinks by remember(existingOrder) { mutableStateOf(false) }
    val isDec26Date = Dec2026ProductionRawMaterialSync.isDecember2026DateKey(
        DateKeyUtils.normalizeDateKey(dateKey) ?: dateKey
    )

    val itemFieldInteraction = remember { MutableInteractionSource() }
    LaunchedEffect(itemFieldInteraction, isCancelled) {
        if (!isCancelled) {
            itemFieldInteraction.interactions.collect { interaction ->
                if (interaction is PressInteraction.Release) {
                    showItemPicker = true
                    suppressSuggestionsForName = null
                }
            }
        }
    }

    val customerSavedPresets = remember(customerItemPresets, customerName, customerPhone) {
        CustomerItemPresetLookup.forCustomer(
            presets = customerItemPresets,
            customerName = customerName,
            customerPhone = customerPhone
        )
    }

    val customerSuggestionRows = remember(
        customerItemPresets,
        customerName,
        customerPhone,
        draftItemName
    ) {
        ItemCatalogSuggestionBuilder.buildCustomerSuggestions(
            customerItemPresets = customerItemPresets,
            customerName = customerName,
            customerPhone = customerPhone,
            query = draftItemName
        )
    }

    val catalogSuggestionRows = remember(
        allRegularPrices,
        savedItems,
        draftBrandType,
        draftItemName
    ) {
        ItemCatalogSuggestionBuilder.buildBrandedCatalogSuggestions(
            regularPrices = allRegularPrices,
            savedItems = savedItems,
            selectedBrandFilter = draftBrandType,
            query = draftItemName
        )
    }

    val totalBrowseableCount = remember(allRegularPrices, savedItems, customerSavedPresets) {
        (allRegularPrices.size + savedItems.size + customerSavedPresets.size).coerceAtLeast(0)
    }

    var taxInputModeIsPercent by remember(existingOrder) {
        val useFixedInit = existingOrder != null &&
            ((existingOrder.vatPercent <= 0.0 && existingOrder.vatAmount > 0.0) ||
                (existingOrder.taxPercent <= 0.0 && existingOrder.taxAmount > 0.0))
        mutableStateOf(!useFixedInit)
    }
    var vatInputText by remember(existingOrder) {
        val useFixedInit = existingOrder != null &&
            ((existingOrder.vatPercent <= 0.0 && existingOrder.vatAmount > 0.0) ||
                (existingOrder.taxPercent <= 0.0 && existingOrder.taxAmount > 0.0))
        val initialVat = existingOrder?.let {
            val v = if (useFixedInit) it.vatAmount else it.vatPercent
            if (v > 0.0) DateKeyUtils.formatQty(v) else ""
        } ?: ""
        mutableStateOf(initialVat)
    }
    var taxInputText by remember(existingOrder) {
        val useFixedInit = existingOrder != null &&
            ((existingOrder.vatPercent <= 0.0 && existingOrder.vatAmount > 0.0) ||
                (existingOrder.taxPercent <= 0.0 && existingOrder.taxAmount > 0.0))
        val initialTax = existingOrder?.let {
            val t = if (useFixedInit) it.taxAmount else it.taxPercent
            if (t > 0.0) DateKeyUtils.formatQty(t) else ""
        } ?: ""
        mutableStateOf(initialTax)
    }
    var paymentStatus by remember(existingOrder) {
        mutableStateOf(existingOrder?.paymentState ?: PaymentStatus.UNPAID)
    }
    var paidAmountText by remember(existingOrder) {
        mutableStateOf(
            existingOrder?.let {
                if (it.paymentState == PaymentStatus.PARTIAL) DateKeyUtils.formatQty(it.effectivePaidAmount)
                else ""
            } ?: ""
        )
    }
    var collectedBy by remember(existingOrder) {
        mutableStateOf(existingOrder?.lastCollectedBy?.trim()?.take(80) ?: "")
    }
    var paymentMethod by remember(existingOrder) {
        mutableStateOf(existingOrder?.lastPaymentMethod?.trim()?.ifBlank { "Cash" } ?: "Cash")
    }
    val lastChequeEntry = remember(existingOrder) {
        existingOrder?.paymentHistory?.lastOrNull {
            it.chequeNumber.isNotBlank() || it.chequePersonName.isNotBlank()
        }
    }
    var chequeNumber by remember(existingOrder) {
        mutableStateOf(
            (existingOrder?.lastChequeNumber?.takeIf { it.isNotBlank() }
                ?: lastChequeEntry?.chequeNumber.orEmpty()).trim().take(60)
        )
    }
    var chequePersonName by remember(existingOrder) {
        mutableStateOf(
            (existingOrder?.lastChequePersonName?.takeIf { it.isNotBlank() }
                ?: lastChequeEntry?.chequePersonName.orEmpty()).trim().take(80)
        )
    }
    val quickCollectors = remember(collectorSuggestions) {
        val defaults = listOf("Owner", "Manager", "Rider", "Cashier")
        val seen = linkedSetOf<String>()
        buildList {
            (collectorSuggestions + defaults).forEach { raw ->
                val clean = raw.trim().take(80)
                if (clean.isNotEmpty() && seen.add(clean.lowercase())) {
                    add(clean)
                }
            }
        }
    }
    var status by remember(existingOrder) {
        mutableStateOf(existingOrder?.orderStatus ?: OrderStatus.PENDING)
    }
    var notes by remember(existingOrder) { mutableStateOf(existingOrder?.notes ?: "") }
    var estimatedDeliveryDate by remember(existingOrder) {
        mutableStateOf(existingOrder?.estimatedDeliveryDate ?: "")
    }
    var urgentDelivery by remember(existingOrder) {
        mutableStateOf(existingOrder?.urgentDelivery ?: false)
    }
    var deliveryWithinDaysText by remember(existingOrder, defaultDateKey) {
        val initialDays = when {
            (existingOrder?.deliveryWithinDays ?: 0) > 0 -> existingOrder?.deliveryWithinDays.toString()
            existingOrder != null && existingOrder.estimatedDeliveryDate.isNotBlank() -> {
                val diff = DateKeyUtils.daysBetween(existingOrder.dateKey, existingOrder.estimatedDeliveryDate)
                if (diff != null && diff >= 0) diff.toString() else ""
            }
            else -> ""
        }
        mutableStateOf(initialDays)
    }
    var activeDatePicker by remember { mutableStateOf<OrderDatePickerTarget?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val displayedError = validationError?.takeIf { it.isNotBlank() } ?: saveError?.takeIf { it.isNotBlank() }

    val matchingSavedCustomers = remember(savedCustomers, customerName, showCustomerSuggestionsBox) {
        val cleanQuery = customerName.trim()
        if (cleanQuery.isNotEmpty()) {
            CustomerSuggestionLookup.filterByNamePrefix(savedCustomers, cleanQuery)
        } else if (showCustomerSuggestionsBox) {
            savedCustomers.sortedBy { it.name.lowercase() }
        } else {
            emptyList()
        }
    }
    val normalizedDateForDup = remember(dateKey) {
        DateKeyUtils.normalizeDateKey(dateKey) ?: dateKey.trim()
    }
    val currentDupSignature = remember(
        normalizedDateForDup,
        selectedCustomerId,
        customerName,
        customerPhone
    ) {
        OrderDuplicateLookup.buildMatchSignature(
            dateKey = normalizedDateForDup,
            customerId = selectedCustomerId,
            customerName = customerName,
            customerPhone = customerPhone
        )
    }
    val sameDateMatches = remember(
        existingOrders,
        normalizedDateForDup,
        selectedCustomerId,
        customerName,
        customerPhone,
        activeTargetOrder?.id
    ) {
        OrderDuplicateLookup.findSameDateCustomerOrders(
            existingOrders = existingOrders,
            dateKey = normalizedDateForDup,
            customerId = selectedCustomerId,
            customerName = customerName,
            customerPhone = customerPhone,
            excludeOrderId = activeTargetOrder?.id
        )
    }
    val isDuplicateUnlocked = allowDuplicateOverrideSig != null && allowDuplicateOverrideSig == currentDupSignature
    val isDuplicateBlocked = !isCancelled && sameDateMatches.isNotEmpty() && !isDuplicateUnlocked

    fun applyPickedSavedCustomer(customer: CustomerProfile) {
        selectedCustomerId = customer.id
        customerName = customer.name
        customerPhone = customer.phone
        deliveryAddress = customer.address
        saveCustomerChecked = false
        suppressCustomerSuggestionsForName = customer.name
        showCustomerSuggestionsBox = false
        customerPickerExpanded = false
        validationError = null
    }

    fun loadMatchedOrderForEditing(matched: CustomerOrder) {
        val extraDraftItems = orderItems.toList()
        activeTargetOrder = matched
        dateKey = matched.dateKey
        selectedCustomerId = matched.customerId
        customerName = matched.customerName
        customerPhone = matched.customerPhone
        deliveryAddress = matched.deliveryAddress
        saveCustomerChecked = false
        suppressCustomerSuggestionsForName = matched.customerName
        showCustomerSuggestionsBox = false
        customerPickerExpanded = false

        orderItems.clear()
        orderItems.addAll(matched.effectiveItems)
        if (extraDraftItems.isNotEmpty()) {
            orderItems.addAll(extraDraftItems)
        }

        val useFixedMatched = (matched.vatPercent <= 0.0 && matched.vatAmount > 0.0) ||
            (matched.taxPercent <= 0.0 && matched.taxAmount > 0.0)
        taxInputModeIsPercent = !useFixedMatched
        vatInputText = (if (useFixedMatched) matched.vatAmount else matched.vatPercent)
            .takeIf { it > 0.0 }?.let { DateKeyUtils.formatQty(it) } ?: ""
        taxInputText = (if (useFixedMatched) matched.taxAmount else matched.taxPercent)
            .takeIf { it > 0.0 }?.let { DateKeyUtils.formatQty(it) } ?: ""
        if (extraDraftItems.isNotEmpty() && matched.paymentState == PaymentStatus.PAID && matched.effectivePaidAmount > 0.0) {
            paymentStatus = PaymentStatus.PARTIAL
            paidAmountText = DateKeyUtils.formatQty(matched.effectivePaidAmount)
        } else {
            paymentStatus = matched.paymentState
            paidAmountText = if (matched.paymentState == PaymentStatus.PARTIAL) {
                DateKeyUtils.formatQty(matched.effectivePaidAmount)
            } else {
                ""
            }
        }
        collectedBy = matched.lastCollectedBy.trim().take(80)
        orderProfitPercentText = matched.profitPercent.takeIf { it > 0.0 }?.let { DateKeyUtils.formatQty(it) } ?: ""
        status = matched.orderStatus
        notes = matched.notes
        estimatedDeliveryDate = matched.estimatedDeliveryDate
        urgentDelivery = matched.urgentDelivery
        deliveryWithinDaysText = when {
            matched.deliveryWithinDays > 0 -> matched.deliveryWithinDays.toString()
            matched.estimatedDeliveryDate.isNotBlank() -> {
                val diff = DateKeyUtils.daysBetween(matched.dateKey, matched.estimatedDeliveryDate)
                if (diff != null && diff >= 0) diff.toString() else ""
            }
            else -> ""
        }
        allowDuplicateOverrideSig = null
        validationError = null
        selectedOrderLoadedBanner = buildString {
            append("Selected ${matched.customerName}'s ${DateKeyUtils.formatDisplay(matched.dateKey)} order (${matched.effectiveItems.size} existing item(s)")
            if (extraDraftItems.isNotEmpty()) {
                append(" + ${extraDraftItems.size} new item(s)")
            }
            append("). Update details & tap Update Order.")
        }
    }

    fun selectCustomerDetailsForDuplicateEntry(matched: CustomerOrder) {
        val nextCustomerId = matched.customerId.ifBlank { selectedCustomerId }
        val nextCustomerName = matched.customerName.ifBlank { customerName }
        val nextCustomerPhone = matched.customerPhone.ifBlank { customerPhone }
        val nextAddress = matched.deliveryAddress.ifBlank { deliveryAddress }
        selectedCustomerId = nextCustomerId
        customerName = nextCustomerName
        customerPhone = nextCustomerPhone
        deliveryAddress = nextAddress
        saveCustomerChecked = false
        suppressCustomerSuggestionsForName = nextCustomerName
        showCustomerSuggestionsBox = false
        customerPickerExpanded = false
        allowDuplicateOverrideSig = OrderDuplicateLookup.buildMatchSignature(
            dateKey = normalizedDateForDup,
            customerId = nextCustomerId,
            customerName = nextCustomerName,
            customerPhone = nextCustomerPhone
        )
        validationError = null
    }

    // Auto-fill size & price whenever customer + item match a saved customer preset
    LaunchedEffect(
        selectedCustomerId,
        customerName,
        customerPhone,
        draftItemName,
        customerItemPresets,
        editingItemIndex
    ) {
        if (isCancelled || editingItemIndex != null) return@LaunchedEffect
        val cleanItem = ItemCatalogUtils.normalizeItemName(draftItemName)
        val cleanCustomer = customerName.trim()
        if (cleanItem.isEmpty() || cleanCustomer.isEmpty()) {
            if (cleanItem.isEmpty()) {
                presetBannerText = null
                lastAutoFilledPair = null
            }
            return@LaunchedEffect
        }
        val custKey = CustomerIdentityUtils.normalizeKey(cleanCustomer, customerPhone)
        val pairKey = "$custKey||${cleanItem.lowercase()}"
        val customerMatch = CustomerItemPresetLookup.findMatch(
            presets = customerItemPresets,
            customerName = cleanCustomer,
            customerPhone = customerPhone,
            itemName = cleanItem
        )
        if (customerMatch != null && lastAutoFilledPair != pairKey) {
            val matchedBrand = ItemCatalogUtils.normalizeBrandType(customerMatch.brandType)
            val currentBrand = ItemCatalogUtils.normalizeBrandType(draftBrandType)
            if (currentBrand.isBlank() || matchedBrand.isBlank() || currentBrand == matchedBrand) {
                draftItemSize = customerMatch.itemSize
                if (matchedBrand.isNotBlank()) {
                    draftBrandType = matchedBrand
                }
                draftUnit = customerMatch.unit.ifBlank { "pcs" }
                val autoPriceTxt = DateKeyUtils.formatQty(customerMatch.unitPrice)
                if (draftIsGift) {
                    draftPriceBeforeGift = autoPriceTxt
                    draftUnitPriceText = "0"
                    draftProfitPercentText = ""
                } else {
                    draftUnitPriceText = autoPriceTxt
                    draftProfitPercentText = if (customerMatch.profitPercent > 0.0) {
                        DateKeyUtils.formatQty(customerMatch.profitPercent)
                    } else {
                        ""
                    }
                }
                draftCostPriceText = if (customerMatch.costPrice > 0.0) {
                    DateKeyUtils.formatQty(customerMatch.costPrice)
                } else {
                    ""
                }
                lastAutoFilledPair = pairKey
                val metaParts = listOfNotNull(
                    customerMatch.itemSize.takeIf { it.isNotBlank() }?.let { "Size: $it" },
                    matchedBrand.takeIf { it.isNotBlank() }
                )
                val metaPrefix = if (metaParts.isNotEmpty()) "${metaParts.joinToString(" • ")} • " else ""
                presetBannerText = "Auto-filled for $cleanCustomer: $metaPrefix${DateKeyUtils.formatCurrency(customerMatch.unitPrice)}/${draftUnit} (editable)"
            }
        } else if (customerMatch == null) {
            presetBannerText = null
        }
    }

    val savedItemsByLower = remember(savedItems) {
        savedItems.associateBy { ItemCatalogUtils.normalizeItemName(it.name).lowercase() }
    }
    val histRecipesByLower = remember(historicalDailyProductions, historicalQcRecords) {
        Dec2026ProductionRawMaterialSync.buildHistoricalRecipeIndex(
            dailyProductions = historicalDailyProductions,
            qcRecords = historicalQcRecords
        )
    }

    fun prefillDraftMaterialsForItem(
        itemName: String,
        explicitLinks: List<RawMaterialLinkSpec> = emptyList()
    ) {
        if (!isDec26Date) return
        val resolved = if (explicitLinks.isNotEmpty()) {
            explicitLinks
        } else {
            Dec2026ProductionRawMaterialSync.resolveLinksForItem(
                itemName = itemName,
                savedItemsByLower = savedItemsByLower,
                historicalRecipesByLower = histRecipesByLower
            )
        }
        val (rows, nextId) = specsToDraftLinks(resolved, nextOrderMatLinkId)
        draftRawMaterialLinks.clear()
        draftRawMaterialLinks.addAll(rows)
        nextOrderMatLinkId = nextId
    }

    fun applyExactCatalogSelection(suggestion: CatalogItemSuggestion) {
        val cleanName = ItemCatalogUtils.normalizeItemName(suggestion.itemName)
        val resolvedBrand = ItemCatalogUtils.normalizeBrandType(suggestion.brandType)
            .ifBlank { ItemCatalogUtils.normalizeBrandType(draftBrandType) }
        val resolvedUnit = suggestion.unit.ifBlank { "pcs" }

        draftItemName = cleanName
        draftItemSize = suggestion.itemSize
        draftBrandType = resolvedBrand
        draftUnit = resolvedUnit
        val sugPriceTxt = DateKeyUtils.formatQty(suggestion.unitPrice)
        if (draftIsGift) {
            draftPriceBeforeGift = sugPriceTxt
            draftUnitPriceText = "0"
            draftProfitPercentText = ""
        } else {
            draftUnitPriceText = sugPriceTxt
            draftProfitPercentText = if (suggestion.profitPercent > 0.0) {
                DateKeyUtils.formatQty(suggestion.profitPercent)
            } else {
                ""
            }
        }
        draftCostPriceText = if (suggestion.costPrice > 0.0) {
            DateKeyUtils.formatQty(suggestion.costPrice)
        } else {
            ""
        }
        suppressSuggestionsForName = cleanName
        showItemPicker = false
        validationError = null
        prefillDraftMaterialsForItem(cleanName)

        val custKey = CustomerIdentityUtils.normalizeKey(customerName, customerPhone)
        lastAutoFilledPair = "$custKey||${cleanName.lowercase()}"
        val metaParts = listOfNotNull(
            suggestion.itemSize.takeIf { it.isNotBlank() }?.let { "Size: $it" },
            suggestion.itemColor.takeIf { it.isNotBlank() },
            resolvedBrand.takeIf { it.isNotBlank() }
        )
        val metaPrefix = if (metaParts.isNotEmpty()) "${metaParts.joinToString(" • ")} • " else ""
        presetBannerText = when {
            suggestion.isFromCustomerPreset ->
                "Saved for ${customerName.trim()}: $metaPrefix${DateKeyUtils.formatCurrency(suggestion.unitPrice)}/$resolvedUnit (editable)"
            suggestion.isFromRegularPrice ->
                "Regular Price (${resolvedBrand.ifBlank { "Catalog" }}): $metaPrefix${DateKeyUtils.formatCurrency(suggestion.unitPrice)}/$resolvedUnit (editable)"
            else ->
                if (suggestion.unitPrice > 0.0) {
                    "Catalog Item: $metaPrefix${DateKeyUtils.formatCurrency(suggestion.unitPrice)}/$resolvedUnit (editable)"
                } else null
        }
    }

    fun applyItemSelection(
        itemName: String,
        fallbackSize: String,
        fallbackBrandType: String,
        fallbackUnit: String,
        fallbackPrice: Double
    ) {
        val cleanName = ItemCatalogUtils.normalizeItemName(itemName)
        val customerMatch = CustomerItemPresetLookup.findMatch(
            presets = customerItemPresets,
            customerName = customerName,
            customerPhone = customerPhone,
            itemName = cleanName
        )
        val resolvedSize = customerMatch?.itemSize ?: fallbackSize
        val resolvedBrandType = ItemCatalogUtils.normalizeBrandType(
            customerMatch?.brandType?.takeIf { it.isNotBlank() } ?: fallbackBrandType
        )
        val resolvedUnit = (customerMatch?.unit ?: fallbackUnit).ifBlank { "pcs" }
        val resolvedPrice = customerMatch?.unitPrice ?: fallbackPrice
        val resolvedCost = customerMatch?.costPrice?.takeIf { it > 0.0 }
            ?: allRegularPrices.firstOrNull {
                it.itemName.equals(cleanName, ignoreCase = true) && it.costPrice > 0.0
            }?.costPrice
            ?: savedItems.firstOrNull {
                it.name.equals(cleanName, ignoreCase = true) && it.defaultCostPrice > 0.0
            }?.defaultCostPrice
            ?: 0.0
        val resolvedProfitPct = customerMatch?.profitPercent?.takeIf { it > 0.0 }
            ?: allRegularPrices.firstOrNull {
                it.itemName.equals(cleanName, ignoreCase = true) && it.profitPercent > 0.0
            }?.profitPercent
            ?: savedItems.firstOrNull {
                it.name.equals(cleanName, ignoreCase = true) && it.defaultProfitPercent > 0.0
            }?.defaultProfitPercent
            ?: 0.0

        draftItemName = cleanName
        draftItemSize = resolvedSize
        draftBrandType = resolvedBrandType
        draftUnit = resolvedUnit
        val resPriceTxt = DateKeyUtils.formatQty(resolvedPrice)
        if (draftIsGift) {
            draftPriceBeforeGift = resPriceTxt
            draftUnitPriceText = "0"
            draftProfitPercentText = ""
        } else {
            draftUnitPriceText = resPriceTxt
            draftProfitPercentText = if (resolvedProfitPct > 0.0) DateKeyUtils.formatQty(resolvedProfitPct) else ""
        }
        draftCostPriceText = if (resolvedCost > 0.0) DateKeyUtils.formatQty(resolvedCost) else ""
        suppressSuggestionsForName = cleanName
        showItemPicker = false
        validationError = null
        prefillDraftMaterialsForItem(cleanName)

        val custKey = CustomerIdentityUtils.normalizeKey(customerName, customerPhone)
        lastAutoFilledPair = "$custKey||${cleanName.lowercase()}"
        presetBannerText = if (customerMatch != null) {
            val metaParts = listOfNotNull(
                resolvedSize.takeIf { it.isNotBlank() }?.let { "Size: $it" },
                resolvedBrandType.takeIf { it.isNotBlank() }
            )
            val metaPrefix = if (metaParts.isNotEmpty()) "${metaParts.joinToString(" • ")} • " else ""
            "Saved for ${customerName.trim()}: $metaPrefix${DateKeyUtils.formatCurrency(resolvedPrice)}/$resolvedUnit (editable)"
        } else {
            null
        }
    }

    val draftQty = DateKeyUtils.parseNumber(draftQtyText) ?: 0.0
    val draftPrice = DateKeyUtils.parseNumber(draftUnitPriceText) ?: 0.0
    val draftCostPrice = (DateKeyUtils.parseNumber(draftCostPriceText) ?: 0.0).coerceAtLeast(0.0)
    val draftProfitPct = (DateKeyUtils.parseNumber(draftProfitPercentText) ?: 0.0).coerceIn(0.0, 100.0)
    val parsedOrderProfitPct = (DateKeyUtils.parseNumber(orderProfitPercentText) ?: 0.0).coerceIn(0.0, 100.0)
    val activeEditIdx = editingItemIndex?.takeIf { it in orderItems.indices }
    val committedOrderItemsSnapshot = orderItems.toList()
    val previewLineItems = remember(
        committedOrderItemsSnapshot,
        activeEditIdx,
        draftItemName,
        draftItemSize,
        draftBrandType,
        draftQty,
        draftUnit,
        draftPrice,
        draftIsGift,
        draftCostPrice,
        draftProfitPct
    ) {
        buildList {
            committedOrderItemsSnapshot.forEachIndexed { idx, line ->
                if (idx == activeEditIdx && draftItemName.isNotBlank() && draftQty > 0.0) {
                    val effPrice = if (draftIsGift) 0.0 else draftPrice
                    val effPct = if (draftIsGift) 0.0 else draftProfitPct
                    add(
                        line.copy(
                            itemName = ItemCatalogUtils.normalizeItemName(draftItemName),
                            itemSize = ItemCatalogUtils.normalizeItemSize(draftItemSize),
                            brandType = ItemCatalogUtils.normalizeBrandType(draftBrandType),
                            quantity = draftQty,
                            unit = draftUnit.trim().ifBlank { "pcs" }.take(20),
                            unitPrice = effPrice,
                            costPrice = draftCostPrice,
                            profitPercent = effPct,
                            lineTotal = if (draftIsGift) 0.0 else draftQty * effPrice,
                            gift = draftIsGift
                        )
                    )
                } else {
                    add(line)
                }
            }
            if (activeEditIdx == null && draftItemName.isNotBlank() && draftQty > 0.0) {
                val effPrice = if (draftIsGift) 0.0 else draftPrice
                val effPct = if (draftIsGift) 0.0 else draftProfitPct
                add(
                    OrderLineItem(
                        itemName = ItemCatalogUtils.normalizeItemName(draftItemName),
                        itemSize = ItemCatalogUtils.normalizeItemSize(draftItemSize),
                        brandType = ItemCatalogUtils.normalizeBrandType(draftBrandType),
                        quantity = draftQty,
                        unit = draftUnit.trim().ifBlank { "pcs" }.take(20),
                        unitPrice = effPrice,
                        costPrice = draftCostPrice,
                        profitPercent = effPct,
                        lineTotal = if (draftIsGift) 0.0 else draftQty * effPrice,
                        gift = draftIsGift
                    )
                )
            }
        }
    }
    val itemsTotal = remember(committedOrderItemsSnapshot) {
        committedOrderItemsSnapshot.sumOf { it.lineTotal }
    }
    val previewSubtotal = remember(previewLineItems) {
        previewLineItems.sumOf { it.lineTotal }.coerceAtLeast(0.0)
    }
    val previewTotalCost = remember(previewLineItems) {
        previewLineItems.sumOf { it.costTotal }.coerceAtLeast(0.0)
    }
    val parsedVatInput = (DateKeyUtils.parseNumber(vatInputText) ?: 0.0).coerceAtLeast(0.0)
    val parsedTaxInput = (DateKeyUtils.parseNumber(taxInputText) ?: 0.0).coerceAtLeast(0.0)
    val previewBreakdown = remember(taxInputModeIsPercent, previewSubtotal, parsedVatInput, parsedTaxInput) {
        if (taxInputModeIsPercent) {
            OrderPricingCalculator.calculate(
                itemsSubtotal = previewSubtotal,
                vatPercent = parsedVatInput,
                taxPercent = parsedTaxInput
            )
        } else {
            OrderPricingCalculator.calculateFromAmounts(
                itemsSubtotal = previewSubtotal,
                vatAmount = parsedVatInput,
                taxAmount = parsedTaxInput
            )
        }
    }
    val previewTotal = previewBreakdown.grandTotal
    val parsedPaid = when (paymentStatus) {
        PaymentStatus.PAID -> previewTotal
        PaymentStatus.UNPAID -> 0.0
        PaymentStatus.PARTIAL -> (DateKeyUtils.parseNumber(paidAmountText) ?: 0.0).coerceIn(0.0, previewTotal)
    }
    val previewProfitIndex = remember(
        savedCustomers,
        savedItems,
        allRegularPrices,
        customerItemPresets,
        globalSellProfitPercent
    ) {
        OrderProfitResolver.LookupIndex(
            allCustomers = savedCustomers,
            savedItems = savedItems,
            regularPrices = allRegularPrices,
            customerItemPresets = customerItemPresets,
            profitSettings = ProfitSettings(defaultSellProfitPercent = globalSellProfitPercent)
        )
    }
    val previewProfitResolution = remember(
        activeTargetOrder?.id,
        selectedCustomerId,
        customerName,
        customerPhone,
        previewLineItems,
        previewBreakdown,
        previewTotalCost,
        parsedOrderProfitPct,
        previewProfitIndex
    ) {
        val previewOrderForProfit = CustomerOrder(
            id = activeTargetOrder?.id ?: "__preview__",
            customerId = selectedCustomerId,
            customerName = customerName,
            customerPhone = customerPhone,
            items = previewLineItems,
            subtotalAmount = previewBreakdown.subtotalAmount,
            vatPercent = previewBreakdown.vatPercent,
            vatAmount = previewBreakdown.vatAmount,
            taxPercent = previewBreakdown.taxPercent,
            taxAmount = previewBreakdown.taxAmount,
            totalAmount = previewBreakdown.grandTotal,
            totalCostAmount = previewTotalCost,
            profitPercent = parsedOrderProfitPct
        )
        OrderProfitResolver.resolveOrderWithIndex(
            order = previewOrderForProfit,
            index = previewProfitIndex
        )
    }
    val previewDue = (previewTotal - parsedPaid).coerceAtLeast(0.0)

    fun resetDraftInputs() {
        draftItemName = ""
        draftItemSize = ""
        draftBrandType = ""
        draftQtyText = "1"
        draftUnitPriceText = "0"
        draftIsGift = false
        draftPriceBeforeGift = ""
        draftCostPriceText = ""
        draftProfitPercentText = ""
        editingItemIndex = null
        suppressSuggestionsForName = null
        showItemPicker = false
        presetBannerText = null
        lastAutoFilledPair = null
        draftRawMaterialLinks.clear()
        expandOrderMatLinks = false
    }

    fun addOrUpdateDraftItemInList(): Boolean {
        val cleanName = draftItemName.trim()
        val qty = DateKeyUtils.parseNumber(draftQtyText)
        val price = if (draftIsGift) 0.0 else (DateKeyUtils.parseNumber(draftUnitPriceText) ?: 0.0)
        val costPrice = if (draftCostPriceText.isBlank()) 0.0 else DateKeyUtils.parseNumber(draftCostPriceText)
        val lineProfitPct = if (draftIsGift || draftProfitPercentText.isBlank()) 0.0 else DateKeyUtils.parseNumber(draftProfitPercentText)
        val currentEditIdx = editingItemIndex?.takeIf { it in orderItems.indices }
        return when {
            cleanName.isEmpty() -> {
                validationError = "Enter item name before adding to list."
                false
            }
            qty == null || qty <= 0.0 || qty > 1_000_000.0 -> {
                validationError = "Item quantity must be greater than 0."
                false
            }
            price < 0.0 || price > 10_000_000.0 -> {
                validationError = "Unit price cannot be negative."
                false
            }
            costPrice == null || costPrice < 0.0 || costPrice > 10_000_000.0 -> {
                validationError = "Cost price cannot be negative."
                false
            }
            lineProfitPct == null || lineProfitPct < 0.0 || lineProfitPct > 100.0 -> {
                validationError = "Item profit % must be between 0 and 100."
                false
            }
            currentEditIdx == null && orderItems.size >= 50 -> {
                validationError = "Maximum 50 items per order."
                false
            }
            else -> {
                validationError = null
                val finalName = ItemCatalogUtils.normalizeItemName(cleanName)
                val finalSize = ItemCatalogUtils.normalizeItemSize(draftItemSize)
                val finalBrandType = ItemCatalogUtils.normalizeBrandType(draftBrandType)
                val finalUnit = draftUnit.trim().ifBlank { "pcs" }.take(20)
                val resolvedMatLinks = if (isDec26Date) {
                    draftLinksToSpecs(
                        links = draftRawMaterialLinks,
                        baseQty = qty,
                        expectedNature = null
                    )
                } else {
                    currentEditIdx?.let { orderItems.getOrNull(it)?.rawMaterialLinks }.orEmpty()
                }
                val lineItem = OrderLineItem(
                    itemName = finalName,
                    itemSize = finalSize,
                    brandType = finalBrandType,
                    quantity = qty,
                    unit = finalUnit,
                    unitPrice = price,
                    costPrice = costPrice,
                    profitPercent = lineProfitPct,
                    lineTotal = if (draftIsGift) 0.0 else qty * price,
                    gift = draftIsGift,
                    rawMaterialLinks = resolvedMatLinks
                )
                if (currentEditIdx != null) {
                    orderItems[currentEditIdx] = lineItem
                } else {
                    orderItems.add(lineItem)
                }
                if (!lineItem.gift) {
                    onSaveItemToCatalog(finalName, finalSize, finalBrandType, finalUnit, price, costPrice, lineProfitPct)
                    if (customerName.isNotBlank()) {
                        onSaveCustomerItemPreset(
                            customerName,
                            customerPhone,
                            finalName,
                            finalSize,
                            finalBrandType,
                            finalUnit,
                            price,
                            costPrice,
                            lineProfitPct
                        )
                    }
                }
                resetDraftInputs()
                true
            }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (activeTargetOrder == null) "New Customer Order" else "Edit Customer Order",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_order_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close order editor"
                    )
                }
            }

            if (activeTargetOrder == null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "New orders automatically go to the Production section once saved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else if (!selectedOrderLoadedBanner.isNullOrBlank()) {
                Surface(
                    color = NeonEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.6f)),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("loaded_existing_order_banner")
                ) {
                    Text(
                        text = selectedOrderLoadedBanner.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonEmerald,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (isCancelled) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Cancelled orders are locked from edits.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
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

            // Saved Customer Selector
            if (savedCustomers.isNotEmpty() && !isCancelled) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { customerPickerExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("select_saved_customer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PersonSearch,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (selectedCustomerId.isNotBlank() && customerName.isNotBlank()) {
                                "Saved Customer: $customerName"
                            } else {
                                "Select Saved Customer (${savedCustomers.size})"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Outlined.ArrowDropDown,
                            contentDescription = null
                        )
                    }

                    DropdownMenu(
                        expanded = customerPickerExpanded,
                        onDismissRequest = { customerPickerExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.85f)
                    ) {
                        savedCustomers.forEach { customer ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(customer.name, fontWeight = FontWeight.SemiBold)
                                            if (customer.businessType.isNotBlank()) {
                                                Text(
                                                    text = "• ${customer.businessType}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        val detail = listOfNotNull(
                                            customer.phone.takeIf { it.isNotBlank() },
                                            customer.address.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ")
                                        if (detail.isNotBlank()) {
                                            Text(
                                                text = detail,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                },
                                onClick = { applyPickedSavedCustomer(customer) }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = customerName,
                onValueChange = { raw ->
                    val nextName = raw.take(80)
                    customerName = nextName
                    if (selectedCustomerId.isNotBlank()) {
                        selectedCustomerId = ""
                    }
                    if (suppressCustomerSuggestionsForName != nextName) {
                        suppressCustomerSuggestionsForName = null
                    }
                    if (nextName.trim().isNotEmpty()) {
                        showCustomerSuggestionsBox = true
                    } else {
                        showCustomerSuggestionsBox = false
                    }
                },
                label = { Text("Customer Name *") },
                supportingText = if (!isCancelled && savedCustomers.isNotEmpty() && customerName.isBlank()) {
                    { Text("Type first letter (e.g. A, R) to see matching saved customers") }
                } else null,
                trailingIcon = if (!isCancelled && savedCustomers.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = {
                                val nextOpen = !showCustomerSuggestionsBox
                                showCustomerSuggestionsBox = nextOpen
                                suppressCustomerSuggestionsForName = if (nextOpen) null else customerName
                            },
                            modifier = Modifier.testTag("toggle_customer_prefix_suggestions_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ArrowDropDown,
                                contentDescription = "Browse matching saved customers"
                            )
                        }
                    }
                } else null,
                enabled = !isCancelled,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_customer_name_input")
            )

            val shouldShowCustomerPrefixCard = !isCancelled &&
                matchingSavedCustomers.isNotEmpty() &&
                (showCustomerSuggestionsBox ||
                    (customerName.trim().isNotEmpty() && customerName != suppressCustomerSuggestionsForName))

            if (shouldShowCustomerPrefixCard) {
                val queryPreview = customerName.trim()
                val headerTitle = when {
                    queryPreview.length == 1 ->
                        "Customers starting with '${queryPreview.uppercase()}' (${matchingSavedCustomers.size})"
                    queryPreview.isNotEmpty() ->
                        "Saved Customers matching '$queryPreview' (${matchingSavedCustomers.size})"
                    else ->
                        "All Saved Customers (${matchingSavedCustomers.size})"
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_customer_suggestions_card")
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = headerTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NeonCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Tap a customer to fill name, phone & address",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    showCustomerSuggestionsBox = false
                                    suppressCustomerSuggestionsForName = customerName
                                },
                                modifier = Modifier.testTag("close_customer_suggestions_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Close customer suggestions",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        matchingSavedCustomers.forEachIndexed { idx, customer ->
                            val hasOrderSameDate = OrderDuplicateLookup.findSameDateCustomerOrders(
                                existingOrders = existingOrders,
                                dateKey = normalizedDateForDup,
                                customerId = customer.id,
                                customerName = customer.name,
                                customerPhone = customer.phone,
                                excludeOrderId = activeTargetOrder?.id
                            ).isNotEmpty()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { applyPickedSavedCustomer(customer) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("customer_prefix_suggestion_row_$idx"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = customer.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (customer.businessType.isNotBlank()) {
                                            Text(
                                                text = "• ${customer.businessType}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    val detailLine = listOfNotNull(
                                        customer.phone.takeIf { it.isNotBlank() },
                                        customer.address.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")
                                    if (detailLine.isNotBlank()) {
                                        Text(
                                            text = detailLine,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (hasOrderSameDate) {
                                    Surface(
                                        shape = MaterialTheme.shapes.extraSmall,
                                        color = PrestigeGold.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.6f))
                                    ) {
                                        Text(
                                            text = "Has order today",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PrestigeGold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            if (idx < matchingSavedCustomers.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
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
                    value = customerPhone,
                    onValueChange = { customerPhone = it.take(30) },
                    label = { Text("Phone") },
                    enabled = !isCancelled,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dateKey,
                    onValueChange = { dateKey = it.take(10) },
                    label = { Text("Date (YYYY-MM-DD)") },
                    enabled = !isCancelled,
                    singleLine = true,
                    trailingIcon = {
                        if (!isCancelled) {
                            IconButton(onClick = { activeDatePicker = OrderDatePickerTarget.ORDER_DATE }) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = "Pick order date"
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1.15f)
                        .testTag("order_date_input")
                )
            }

            OutlinedTextField(
                value = deliveryAddress,
                onValueChange = { deliveryAddress = it.take(200) },
                label = { Text("Customer Address") },
                enabled = !isCancelled,
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            // Same-Date Duplicate Customer Guard & Previous Order Details Card
            if (!isCancelled && sameDateMatches.isNotEmpty()) {
                val cardBorder = if (isDuplicateUnlocked) NeonEmerald else MaterialTheme.colorScheme.error
                val cardBg = if (isDuplicateUnlocked) {
                    NeonEmerald.copy(alpha = 0.12f)
                } else {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.52f)
                }
                val accentColor = if (isDuplicateUnlocked) NeonEmerald else MaterialTheme.colorScheme.error

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = cardBg,
                    border = BorderStroke(1.2.dp, cardBorder.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("same_date_duplicate_order_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isDuplicateUnlocked) Icons.Outlined.CheckCircle else Icons.Outlined.PriorityHigh,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isDuplicateUnlocked) {
                                        "Customer Details Selected — Duplicate Entry Unlocked"
                                    } else {
                                        "Duplicate Order Blocked on ${DateKeyUtils.formatDisplay(normalizedDateForDup)}"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                                Text(
                                    text = if (isDuplicateUnlocked) {
                                        "${customerName.trim()} details selected for a separate entry on this date."
                                    } else {
                                        "${customerName.trim()} already has ${sameDateMatches.size} order(s) on this date. Review previous details below and select to edit or unlock a new entry."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (isDuplicateUnlocked) {
                                TextButton(
                                    onClick = { allowDuplicateOverrideSig = null },
                                    modifier = Modifier.testTag("relock_duplicate_entry_btn")
                                ) {
                                    Text("Lock")
                                }
                            }
                        }

                        sameDateMatches.forEachIndexed { idx, matched ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("duplicate_previous_order_item_$idx")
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
                                            text = "Previous Order #${idx + 1} • ${matched.customerName}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${matched.orderStatus.label} • ${matched.paymentState.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PrestigeGold
                                        )
                                    }

                                    val contactInfo = listOfNotNull(
                                        matched.customerPhone.takeIf { it.isNotBlank() },
                                        matched.deliveryAddress.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")
                                    if (contactInfo.isNotBlank()) {
                                        Text(
                                            text = contactInfo,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        matched.effectiveItems.forEach { line ->
                                            val meta = listOfNotNull(
                                                line.itemSize.takeIf { it.isNotBlank() },
                                                line.brandType.takeIf { it.isNotBlank() }
                                            ).joinToString(" • ")
                                            val metaSuffix = if (meta.isNotBlank()) " ($meta)" else ""
                                            Text(
                                                text = "• ${line.itemName}$metaSuffix — ${DateKeyUtils.formatQty(line.quantity)} ${line.unit} × ${DateKeyUtils.formatCurrency(line.unitPrice)} = ${DateKeyUtils.formatCurrency(line.lineTotal)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = JetBrainsMonoFamily
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Total: ${DateKeyUtils.formatCurrency(matched.totalAmount)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Paid: ${DateKeyUtils.formatCurrency(matched.effectivePaidAmount)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = NeonEmerald
                                        )
                                        Text(
                                            text = "Due: ${DateKeyUtils.formatCurrency(matched.dueAmount)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = if (matched.dueAmount > 0.0) MaterialTheme.colorScheme.error else NeonCyan
                                        )
                                    }
                                    if (matched.hasVatOrTax) {
                                        val taxDetails = listOfNotNull(
                                            matched.vatAmount.takeIf { it > 0.0 }?.let {
                                                "VAT ${DateKeyUtils.formatQty(matched.vatPercent)}% (${DateKeyUtils.formatCurrency(it)})"
                                            },
                                            matched.taxAmount.takeIf { it > 0.0 }?.let {
                                                "Tax ${DateKeyUtils.formatQty(matched.taxPercent)}% (${DateKeyUtils.formatCurrency(it)})"
                                            }
                                        ).joinToString(" • ")
                                        if (taxDetails.isNotBlank()) {
                                            Text(
                                                text = "Subtotal ${DateKeyUtils.formatCurrency(matched.effectiveSubtotalAmount)} • $taxDetails",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMonoFamily,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    if (matched.notes.isNotBlank() || matched.estimatedDeliveryDate.isNotBlank()) {
                                        val extra = listOfNotNull(
                                            matched.estimatedDeliveryDate.takeIf { it.isNotBlank() }?.let { "Est. Deliv: ${DateKeyUtils.formatDisplay(it)}" },
                                            matched.notes.takeIf { it.isNotBlank() }?.let { "Note: $it" }
                                        ).joinToString(" • ")
                                        Text(
                                            text = extra,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = { loadMatchedOrderForEditing(matched) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("duplicate_select_edit_order_$idx")
                                        ) {
                                            Text(
                                                text = "Edit This Order",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { selectCustomerDetailsForDuplicateEntry(matched) },
                                            enabled = !isDuplicateUnlocked,
                                            modifier = Modifier
                                                .weight(1.1f)
                                                .testTag("duplicate_select_new_entry_$idx")
                                        ) {
                                            Text(
                                                text = if (isDuplicateUnlocked) "Details Selected" else "Select & New Entry",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (activeTargetOrder == null && selectedCustomerId.isBlank() && customerName.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = saveCustomerChecked,
                        onCheckedChange = { saveCustomerChecked = it }
                    )
                    Text(
                        text = "Save customer to Customers list for future orders",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Multi-item Entry Builder
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingItemIndex != null) "Edit Order Item #${editingItemIndex!! + 1}" else "Add Order Items",
                    style = MaterialTheme.typography.titleSmall
                )
                if (editingItemIndex != null) {
                    TextButton(onClick = { resetDraftInputs() }) {
                        Text("Cancel Edit")
                    }
                }
            }

            if (!isCancelled && customerSavedPresets.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Saved Items for ${customerName.trim()} (${customerSavedPresets.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("customer_saved_items_strip")
                    ) {
                        customerSavedPresets.forEachIndexed { idx, preset ->
                            val chipMeta = listOfNotNull(
                                preset.itemSize.takeIf { it.isNotBlank() },
                                preset.brandType.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            val metaPart = if (chipMeta.isNotBlank()) " ($chipMeta)" else ""
                            FilterChip(
                                selected = draftItemName.equals(preset.itemName, ignoreCase = true),
                                onClick = {
                                    editingItemIndex = null
                                    applyItemSelection(
                                        itemName = preset.itemName,
                                        fallbackSize = preset.itemSize,
                                        fallbackBrandType = preset.brandType,
                                        fallbackUnit = preset.unit,
                                        fallbackPrice = preset.unitPrice
                                    )
                                },
                                label = {
                                    Text(
                                        text = "${preset.itemName}$metaPart • ${DateKeyUtils.formatCurrency(preset.unitPrice)}",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("customer_preset_chip_$idx")
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Item Brand Category",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(
                        selected = draftBrandType.isBlank(),
                        onClick = {
                            if (!isCancelled) {
                                draftBrandType = ""
                                if (editingItemIndex == null && totalBrowseableCount > 0) {
                                    showItemPicker = true
                                    suppressSuggestionsForName = null
                                }
                            }
                        },
                        label = { Text("All") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("order_item_all_brand_chip")
                    )
                    ItemCatalogUtils.BRAND_TYPES.forEach { option ->
                        val selected = draftBrandType.equals(option, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (!isCancelled) {
                                    val nextBrand = if (selected) "" else option
                                    draftBrandType = nextBrand
                                    if (nextBrand.isNotBlank() && editingItemIndex == null) {
                                        showItemPicker = true
                                        suppressSuggestionsForName = null
                                    }
                                }
                            },
                            label = { Text(option) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(
                                    if (option == ItemCatalogUtils.BRANDED) {
                                        "order_item_branded_chip"
                                    } else {
                                        "order_item_non_branded_chip"
                                    }
                                )
                        )
                    }
                }
            }

            OutlinedTextField(
                value = draftItemName,
                onValueChange = {
                    val next = it.take(100)
                    draftItemName = next
                    if (suppressSuggestionsForName != next) {
                        suppressSuggestionsForName = null
                    }
                    if (next.isNotBlank()) {
                        showItemPicker = true
                    }
                },
                label = { Text("Item / Product Name *") },
                supportingText = if (!isCancelled && totalBrowseableCount > 0 && draftItemName.isBlank()) {
                    {
                        val brandHint = when (draftBrandType) {
                            ItemCatalogUtils.BRANDED -> "Branded items & prices"
                            ItemCatalogUtils.NON_BRANDED -> "Non Branded items & prices"
                            else -> "Customer & Branded/Non-Branded saved items"
                        }
                        Text("Tap or type to pick from $brandHint")
                    }
                } else {
                    null
                },
                interactionSource = itemFieldInteraction,
                trailingIcon = if (!isCancelled && totalBrowseableCount > 0) {
                    {
                        IconButton(
                            onClick = {
                                val nextOpen = !showItemPicker
                                showItemPicker = nextOpen
                                suppressSuggestionsForName = if (nextOpen) null else draftItemName
                            },
                            modifier = Modifier.testTag("order_item_picker_toggle_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ArrowDropDown,
                                contentDescription = "Browse saved items"
                            )
                        }
                    }
                } else null,
                enabled = !isCancelled,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_item_name_input")
            )

            val shouldShowSuggestions = !isCancelled &&
                (showItemPicker ||
                    (draftItemName.trim().isNotEmpty() &&
                        draftItemName != suppressSuggestionsForName &&
                        (customerSuggestionRows.isNotEmpty() || catalogSuggestionRows.isNotEmpty())))

            if (shouldShowSuggestions) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
                    border = BorderStroke(
                        1.dp,
                        when (draftBrandType) {
                            ItemCatalogUtils.BRANDED -> NeonCyan.copy(alpha = 0.65f)
                            ItemCatalogUtils.NON_BRANDED -> PrestigeGold.copy(alpha = 0.65f)
                            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_item_suggestions_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when (draftBrandType) {
                                        ItemCatalogUtils.BRANDED -> "Customer + Branded Saved Items"
                                        ItemCatalogUtils.NON_BRANDED -> "Customer + Non Branded Items"
                                        else -> "Saved Customer & Catalog Items"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = when (draftBrandType) {
                                        ItemCatalogUtils.BRANDED -> NeonCyan
                                        ItemCatalogUtils.NON_BRANDED -> PrestigeGold
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Tap an item to fill name, size & price",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    showItemPicker = false
                                    suppressSuggestionsForName = draftItemName
                                },
                                modifier = Modifier.testTag("close_item_suggestions_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Close item suggestions",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (customerSuggestionRows.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "Saved for ${customerName.trim()} (${customerSuggestionRows.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                            customerSuggestionRows.forEachIndexed { idx, suggestion ->
                                CatalogSuggestionRow(
                                    suggestion = suggestion,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    subtitlePrefix = "Customer Saved • ",
                                    onClick = { applyExactCatalogSelection(suggestion) },
                                    modifier = Modifier.testTag("customer_suggestion_row_$idx")
                                )
                                if (idx < customerSuggestionRows.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        val catalogHeaderText = when (draftBrandType) {
                            ItemCatalogUtils.BRANDED -> "Saved Branded Items & Prices (${catalogSuggestionRows.size})"
                            ItemCatalogUtils.NON_BRANDED -> "Saved Non Branded Items & Prices (${catalogSuggestionRows.size})"
                            else -> "Saved Branded & Non Branded Items (${catalogSuggestionRows.size})"
                        }
                        val catalogAccent = when (draftBrandType) {
                            ItemCatalogUtils.BRANDED -> NeonCyan
                            ItemCatalogUtils.NON_BRANDED -> PrestigeGold
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Text(
                            text = catalogHeaderText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = catalogAccent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                        if (catalogSuggestionRows.isEmpty()) {
                            Text(
                                text = if (draftBrandType.isNotBlank()) {
                                    "No saved $draftBrandType items found${if (draftItemName.isNotBlank()) " matching '${draftItemName.trim()}'" else ""}."
                                } else {
                                    "No saved catalog items found."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        } else {
                            catalogSuggestionRows.forEachIndexed { idx, suggestion ->
                                val rowAccent = when (suggestion.brandType) {
                                    ItemCatalogUtils.BRANDED -> NeonCyan
                                    ItemCatalogUtils.NON_BRANDED -> PrestigeGold
                                    else -> MaterialTheme.colorScheme.primary
                                }
                                CatalogSuggestionRow(
                                    suggestion = suggestion,
                                    accentColor = rowAccent,
                                    subtitlePrefix = if (suggestion.isFromRegularPrice) "Regular Price • " else "",
                                    onClick = { applyExactCatalogSelection(suggestion) },
                                    modifier = Modifier.testTag("item_suggestion_row_$idx")
                                )
                                if (idx < catalogSuggestionRows.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                }
                            }
                        }
                    }
                }
            }

            if (!presetBannerText.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_preset_autofill_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = presetBannerText.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = draftItemSize,
                    onValueChange = { draftItemSize = it.take(60) },
                    label = { Text("Item Size") },
                    placeholder = { Text("e.g. 12x12, L, 500ml") },
                    enabled = !isCancelled,
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("order_item_size_input")
                )
                OutlinedTextField(
                    value = draftUnit,
                    onValueChange = { draftUnit = it.take(20) },
                    label = { Text("Unit") },
                    enabled = !isCancelled,
                    singleLine = true,
                    modifier = Modifier.weight(0.75f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = draftQtyText,
                    onValueChange = { draftQtyText = it },
                    label = { Text("Qty *") },
                    enabled = !isCancelled,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("order_quantity_input")
                )
                OutlinedTextField(
                    value = if (draftIsGift) "0" else draftUnitPriceText,
                    onValueChange = { if (!draftIsGift) draftUnitPriceText = it },
                    label = { Text(if (draftIsGift) "Unit Price (Free Gift)" else "Unit Price (৳)") },
                    supportingText = if (draftIsGift) {
                        {
                            Text(
                                text = "Free Gift — Customer pays ৳0",
                                color = PrestigeGold
                            )
                        }
                    } else null,
                    enabled = !isCancelled && !draftIsGift,
                    readOnly = draftIsGift,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("order_unit_price_input")
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = draftIsGift,
                    onClick = {
                        if (!isCancelled) {
                            if (!draftIsGift) {
                                val currentNum = DateKeyUtils.parseNumber(draftUnitPriceText) ?: 0.0
                                if (currentNum > 0.0) {
                                    draftPriceBeforeGift = draftUnitPriceText
                                }
                                draftUnitPriceText = "0"
                                draftProfitPercentText = ""
                                draftIsGift = true
                            } else {
                                draftIsGift = false
                                if (draftPriceBeforeGift.isNotBlank()) {
                                    draftUnitPriceText = draftPriceBeforeGift
                                }
                            }
                        }
                    },
                    enabled = !isCancelled,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.CardGiftcard,
                            contentDescription = "Mark item as free gift",
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = {
                        Text(if (draftIsGift) "Gift Item (Free • ৳0)" else "Mark as Gift (Free)")
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PrestigeGold.copy(alpha = 0.22f),
                        selectedLabelColor = PrestigeGold,
                        selectedLeadingIconColor = PrestigeGold
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("order_item_gift_toggle")
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = draftCostPriceText,
                    onValueChange = { draftCostPriceText = it },
                    label = { Text(if (draftIsGift) "Gift Cost / Unit (৳)" else "Cost / Unit (৳)") },
                    placeholder = { Text("Optional cost") },
                    supportingText = if (draftCostPrice > 0.0 && !draftIsGift && draftPrice > 0.0) {
                        {
                            val unitMargin = draftPrice - draftCostPrice
                            val marginPct = ((unitMargin / draftPrice) * 100.0).toInt()
                            Text(
                                text = "Profit: ${DateKeyUtils.formatCurrency(unitMargin)} ($marginPct%)",
                                fontFamily = JetBrainsMonoFamily,
                                color = if (unitMargin >= 0.0) NeonEmerald else NeonRose
                            )
                        }
                    } else if (draftIsGift && draftCostPrice > 0.0) {
                        {
                            Text(
                                text = "Gift cost tracked internally",
                                fontFamily = JetBrainsMonoFamily,
                                color = PrestigeGold
                            )
                        }
                    } else null,
                    enabled = !isCancelled,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("order_cost_price_input")
                )

                OutlinedTextField(
                    value = if (draftIsGift) "" else draftProfitPercentText,
                    onValueChange = { if (!draftIsGift) draftProfitPercentText = it.take(8) },
                    label = { Text("Item Profit %") },
                    placeholder = { Text(if (draftIsGift) "Free Gift" else "0-100%") },
                    suffix = { if (!draftIsGift) Text("%") },
                    supportingText = if (!draftIsGift && draftProfitPct > 0.0 && draftPrice > 0.0) {
                        {
                            val unitPctProfit = draftPrice * (draftProfitPct / 100.0)
                            Text(
                                text = "+${DateKeyUtils.formatCurrency(unitPctProfit)}/u",
                                fontFamily = JetBrainsMonoFamily,
                                color = NeonEmerald
                            )
                        }
                    } else null,
                    enabled = !isCancelled && !draftIsGift,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("order_profit_percent_input")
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
                        selected = draftUnit.equals(preset, ignoreCase = true),
                        onClick = { if (!isCancelled) draftUnit = preset },
                        label = { Text(preset) }
                    )
                }
            }

            if (isDec26Date && !isCancelled) {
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
                                .clickable { expandOrderMatLinks = !expandOrderMatLinks },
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
                                        text = "Dec 2026 Raw Material Requirements (${draftRawMaterialLinks.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NeonEmerald
                                    )
                                    Text(
                                        text = "Auto-balances stock when produced in Dec 2026",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (expandOrderMatLinks) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (expandOrderMatLinks) "Collapse raw material requirements" else "Expand raw material requirements",
                                tint = NeonEmerald
                            )
                        }
                        AnimatedVisibility(visible = expandOrderMatLinks) {
                            RawMaterialLinksEditorSection(
                                expectedNature = null,
                                links = draftRawMaterialLinks,
                                availableBalances = rawMaterialBalances,
                                baseQty = draftQty,
                                baseUnitLabel = draftUnit.ifBlank { "pcs" },
                                sectionTitle = "Materials per 1 ${draftUnit.ifBlank { "pcs" }} (Dec 2026 Auto Balance)",
                                onAddLink = { bal ->
                                    val targetNature = bal?.materialNature ?: RawMaterialNature.UNCOUNTABLE
                                    val matUnit = bal?.unit?.ifBlank { if (targetNature == RawMaterialNature.COUNTABLE) "pcs" else "kg" }
                                        ?: if (targetNature == RawMaterialNature.COUNTABLE) "pcs" else "kg"
                                    val inUnit = RawMaterialUnitConverter.defaultInputUnit(matUnit, targetNature)
                                    draftRawMaterialLinks.add(
                                        DraftMaterialLinkRow(
                                            linkId = nextOrderMatLinkId++,
                                            materialName = bal?.materialName.orEmpty(),
                                            materialUnit = matUnit,
                                            materialNature = targetNature,
                                            qtyPerPieceText = if (targetNature == RawMaterialNature.COUNTABLE) "1" else "",
                                            inputUnit = inUnit
                                        )
                                    )
                                },
                                onUpdateLink = { linkIdx, updated ->
                                    if (linkIdx in draftRawMaterialLinks.indices) {
                                        draftRawMaterialLinks[linkIdx] = updated
                                    }
                                },
                                onRemoveLink = { linkIdx ->
                                    if (linkIdx in draftRawMaterialLinks.indices) {
                                        draftRawMaterialLinks.removeAt(linkIdx)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            FilledTonalButton(
                onClick = { addOrUpdateDraftItemInList() },
                enabled = !isCancelled,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_item_to_order_button")
            ) {
                Icon(
                    imageVector = if (editingItemIndex != null) Icons.Outlined.Edit else Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    when {
                        editingItemIndex != null && draftIsGift -> "Update Gift Item"
                        editingItemIndex != null -> "Update Item & Save Preset"
                        draftIsGift -> "Add Gift Item to List"
                        else -> "Add Item to List"
                    }
                )
            }

            // Item List Shown Directly Below
            if (orderItems.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_items_list_container")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Order Items List (${orderItems.size})",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "Subtotal: ${DateKeyUtils.formatCurrency(itemsTotal)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        orderItems.forEachIndexed { index, item ->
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
                                            text = "${index + 1}. ${item.itemName}",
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
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    val itemMetaParts = listOfNotNull(
                                        item.itemSize.takeIf { it.isNotBlank() }?.let { "Size: $it" },
                                        item.brandType.takeIf { it.isNotBlank() }
                                    )
                                    if (itemMetaParts.isNotEmpty()) {
                                        Text(
                                            text = itemMetaParts.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = if (item.gift) {
                                            "${DateKeyUtils.formatQty(item.quantity)} ${item.unit} • Free Gift (৳0)"
                                        } else {
                                            "${DateKeyUtils.formatQty(item.quantity)} ${item.unit} × ${DateKeyUtils.formatCurrency(item.unitPrice)} = ${DateKeyUtils.formatCurrency(item.lineTotal)}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = if (item.gift) PrestigeGold else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (item.gift) {
                                        if (item.costPrice > 0.0) {
                                            Text(
                                                text = "Gift Cost ${DateKeyUtils.formatCurrency(item.costPrice)}/u (Total ${DateKeyUtils.formatCurrency(item.costTotal)})",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMonoFamily,
                                                color = NeonRose
                                            )
                                        }
                                    } else if (item.profitPercent > 0.0) {
                                        val linePctProfit = item.lineTotal * (item.profitPercent / 100.0)
                                        Text(
                                            text = "Item Profit ${DateKeyUtils.formatQty(item.profitPercent)}% • +${DateKeyUtils.formatCurrency(linePctProfit)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = NeonEmerald
                                        )
                                    } else if (item.costPrice > 0.0) {
                                        val lineProfit = item.lineTotal - item.costTotal
                                        Text(
                                            text = "Cost ${DateKeyUtils.formatCurrency(item.costPrice)}/u (Total ${DateKeyUtils.formatCurrency(item.costTotal)}) • Profit ${DateKeyUtils.formatCurrency(lineProfit)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = if (lineProfit >= 0.0) NeonEmerald else NeonRose
                                        )
                                    }
                                    if (item.rawMaterialLinks.isNotEmpty()) {
                                        Text(
                                            text = "Dec 26 RM (${item.rawMaterialLinks.size}): ${
                                                item.rawMaterialLinks.joinToString(", ") {
                                                    "${it.materialName} ${DateKeyUtils.formatQty(it.qtyPerPiece)} ${it.inputUnit}"
                                                }
                                            }",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = NeonEmerald
                                        )
                                    }
                                }
                                if (!isCancelled) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                editingItemIndex = index
                                                draftItemName = item.itemName
                                                draftItemSize = item.itemSize
                                                draftBrandType = ItemCatalogUtils.normalizeBrandType(item.brandType)
                                                draftQtyText = DateKeyUtils.formatQty(item.quantity)
                                                draftUnit = item.unit.ifBlank { "pcs" }
                                                draftIsGift = item.gift
                                                draftPriceBeforeGift = ""
                                                draftUnitPriceText = if (item.gift) "0" else DateKeyUtils.formatQty(item.unitPrice)
                                                draftCostPriceText = if (item.costPrice > 0.0) DateKeyUtils.formatQty(item.costPrice) else ""
                                                draftProfitPercentText = if (!item.gift && item.profitPercent > 0.0) DateKeyUtils.formatQty(item.profitPercent) else ""
                                                suppressSuggestionsForName = item.itemName
                                                prefillDraftMaterialsForItem(item.itemName, item.rawMaterialLinks)
                                                expandOrderMatLinks = item.rawMaterialLinks.isNotEmpty()
                                                presetBannerText = "Editing item #${index + 1} — updated details will be saved"
                                                validationError = null
                                            },
                                            modifier = Modifier.testTag("edit_order_item_$index")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = "Edit ${item.itemName}",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (editingItemIndex == index) {
                                                    resetDraftInputs()
                                                } else if (editingItemIndex != null && editingItemIndex!! > index) {
                                                    editingItemIndex = editingItemIndex!! - 1
                                                }
                                                orderItems.removeAt(index)
                                            },
                                            modifier = Modifier.testTag("remove_order_item_$index")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Remove ${item.itemName}",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // VAT & Tax Section
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_vat_tax_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "VAT & Tax",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = taxInputModeIsPercent,
                                onClick = {
                                    if (!isCancelled && !taxInputModeIsPercent) {
                                        val convertedVat = previewBreakdown.vatPercent
                                        val convertedTax = previewBreakdown.taxPercent
                                        taxInputModeIsPercent = true
                                        vatInputText = if (convertedVat > 0.0) DateKeyUtils.formatQty(convertedVat) else ""
                                        taxInputText = if (convertedTax > 0.0) DateKeyUtils.formatQty(convertedTax) else ""
                                    }
                                },
                                label = { Text("% Rate") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("order_vat_tax_mode_percent")
                            )
                            FilterChip(
                                selected = !taxInputModeIsPercent,
                                onClick = {
                                    if (!isCancelled && taxInputModeIsPercent) {
                                        val convertedVat = previewBreakdown.vatAmount
                                        val convertedTax = previewBreakdown.taxAmount
                                        taxInputModeIsPercent = false
                                        vatInputText = if (convertedVat > 0.0) DateKeyUtils.formatQty(convertedVat) else ""
                                        taxInputText = if (convertedTax > 0.0) DateKeyUtils.formatQty(convertedTax) else ""
                                    }
                                },
                                label = { Text("৳ Fixed") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("order_vat_tax_mode_fixed")
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = vatInputText,
                            onValueChange = { raw ->
                                vatInputText = raw.take(12)
                                validationError = null
                            },
                            label = { Text(if (taxInputModeIsPercent) "VAT (%)" else "VAT (৳)") },
                            placeholder = { Text("0") },
                            suffix = { Text(if (taxInputModeIsPercent) "%" else "৳") },
                            supportingText = {
                                val text = if (taxInputModeIsPercent) {
                                    "VAT: ${DateKeyUtils.formatCurrency(previewBreakdown.vatAmount)}"
                                } else {
                                    "≈ ${DateKeyUtils.formatQty(previewBreakdown.vatPercent)}%"
                                }
                                Text(text, fontFamily = JetBrainsMonoFamily)
                            },
                            enabled = !isCancelled,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("order_vat_input")
                        )
                        OutlinedTextField(
                            value = taxInputText,
                            onValueChange = { raw ->
                                taxInputText = raw.take(12)
                                validationError = null
                            },
                            label = { Text(if (taxInputModeIsPercent) "Tax (%)" else "Tax (৳)") },
                            placeholder = { Text("0") },
                            suffix = { Text(if (taxInputModeIsPercent) "%" else "৳") },
                            supportingText = {
                                val text = if (taxInputModeIsPercent) {
                                    "Tax: ${DateKeyUtils.formatCurrency(previewBreakdown.taxAmount)}"
                                } else {
                                    "≈ ${DateKeyUtils.formatQty(previewBreakdown.taxPercent)}%"
                                }
                                Text(text, fontFamily = JetBrainsMonoFamily)
                            },
                            enabled = !isCancelled,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("order_tax_input")
                        )
                    }

                    if (!isCancelled && taxInputModeIsPercent) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            listOf(5, 10, 15).forEach { rate ->
                                val isSelected = previewBreakdown.vatPercent == rate.toDouble()
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        vatInputText = if (isSelected) "" else rate.toString()
                                        validationError = null
                                    },
                                    label = { Text("VAT $rate%") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("order_vat_preset_${rate}")
                                )
                            }
                            listOf(5, 10).forEach { rate ->
                                val isSelected = previewBreakdown.taxPercent == rate.toDouble()
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        taxInputText = if (isSelected) "" else rate.toString()
                                        validationError = null
                                    },
                                    label = { Text("Tax $rate%") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("order_tax_preset_${rate}")
                                )
                            }
                            if (vatInputText.isNotBlank() || taxInputText.isNotBlank()) {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        vatInputText = ""
                                        taxInputText = ""
                                        validationError = null
                                    },
                                    label = { Text("Clear") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("order_clear_vat_tax_chip")
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = orderProfitPercentText,
                onValueChange = { raw ->
                    orderProfitPercentText = raw.take(8)
                    validationError = null
                },
                label = { Text("Order Profit % Override (Optional)") },
                placeholder = {
                    Text(
                        if (globalSellProfitPercent > 0.0) {
                            "Leave blank to use item / customer / global (${DateKeyUtils.formatQty(globalSellProfitPercent)}%)"
                        } else {
                            "Optional % profit on this whole order's sell amount"
                        }
                    )
                },
                suffix = { Text("%") },
                supportingText = if (previewProfitResolution.hasProfitBasis) {
                    {
                        Text(
                            text = "Active profit basis: ${previewProfitResolution.primarySource.label} (${DateKeyUtils.formatQty(previewProfitResolution.effectiveProfitPercent)}%)",
                            fontFamily = JetBrainsMonoFamily,
                            color = NeonCyan
                        )
                    }
                } else null,
                enabled = !isCancelled,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_level_profit_percent_input")
            )

            // Summary + Payment Status & Partial Paid Input
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_total_summary_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (previewBreakdown.vatAmount > 0.0 || previewBreakdown.taxAmount > 0.0 ||
                        previewBreakdown.vatPercent > 0.0 || previewBreakdown.taxPercent > 0.0
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Subtotal",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = DateKeyUtils.formatCurrency(previewBreakdown.subtotalAmount),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMonoFamily
                            )
                        }
                        if (previewBreakdown.vatAmount > 0.0 || previewBreakdown.vatPercent > 0.0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "VAT (${DateKeyUtils.formatQty(previewBreakdown.vatPercent)}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "+ ${DateKeyUtils.formatCurrency(previewBreakdown.vatAmount)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = PrestigeGold
                                )
                            }
                        }
                        if (previewBreakdown.taxAmount > 0.0 || previewBreakdown.taxPercent > 0.0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tax (${DateKeyUtils.formatQty(previewBreakdown.taxPercent)}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "+ ${DateKeyUtils.formatCurrency(previewBreakdown.taxAmount)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = PrestigeGold
                                )
                            }
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                    val giftCount = remember(previewLineItems) { previewLineItems.count { it.gift } }
                    if (giftCount > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Gift Items Included (Free)",
                                style = MaterialTheme.typography.bodySmall,
                                color = PrestigeGold
                            )
                            Text(
                                text = "$giftCount item(s) • ৳0",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMonoFamily,
                                color = PrestigeGold
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Order Total", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = DateKeyUtils.formatCurrency(previewTotal),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (previewProfitResolution.hasProfitBasis || previewTotalCost > 0.0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                        if (previewProfitResolution.explicitCostAmount > 0.0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Est. Item Cost",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "- ${DateKeyUtils.formatCurrency(previewProfitResolution.explicitCostAmount)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonRose
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Est. Gross Profit (${previewProfitResolution.primarySource.label})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (previewProfitResolution.grossProfitAmount >= 0.0) NeonEmerald else NeonRose
                            )
                            Text(
                                text = DateKeyUtils.formatCurrency(previewProfitResolution.grossProfitAmount),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (previewProfitResolution.grossProfitAmount >= 0.0) NeonEmerald else NeonRose
                            )
                        }
                    }
                }
            }

            Text("Payment Status", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                PaymentStatus.entries.forEach { option ->
                    FilterChip(
                        selected = paymentStatus == option,
                        onClick = {
                            if (!isCancelled) {
                                paymentStatus = option
                                if (option == PaymentStatus.PARTIAL && paidAmountText.isBlank()) {
                                    paidAmountText = ""
                                }
                            }
                        },
                        label = { Text(option.label) }
                    )
                }
            }

            if (paymentStatus == PaymentStatus.PARTIAL) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = paidAmountText,
                        onValueChange = { paidAmountText = it },
                        label = { Text("Paid Amount (৳) *") },
                        enabled = !isCancelled,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("order_partial_paid_input")
                    )
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                        modifier = Modifier.weight(0.9f)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(
                                text = "Due Amount",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = DateKeyUtils.formatCurrency(previewDue),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            if (paymentStatus == PaymentStatus.PAID || paymentStatus == PaymentStatus.PARTIAL) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Payment Channel (Cash / Bank / Mobile Banking) • ${PaymentChannels.channelGroup(paymentMethod)}",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        PaymentChannels.DELIVERY_COLLECTION_METHODS.forEach { method ->
                            val selected = paymentMethod.equals(method, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                enabled = !isCancelled,
                                onClick = { paymentMethod = method },
                                label = { Text(method) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("order_payment_channel_${method.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                    if (PaymentChannels.isChequeMethod(paymentMethod)) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("order_editor_cheque_section")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Cheque Details (জমা / Deposit)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                OutlinedTextField(
                                    value = chequeNumber,
                                    onValueChange = { chequeNumber = it.take(60) },
                                    label = { Text("Cheque Number (চেক নম্বর)") },
                                    placeholder = { Text("e.g., CHQ-458921") },
                                    enabled = !isCancelled,
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("order_cheque_number_input")
                                )
                                OutlinedTextField(
                                    value = chequePersonName,
                                    onValueChange = { chequePersonName = it.take(80) },
                                    label = { Text("Deposited / Submitted By (জমাকারীর নাম)") },
                                    placeholder = { Text("Name of person depositing/handing over cheque") },
                                    enabled = !isCancelled,
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("order_cheque_person_input")
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = collectedBy,
                        onValueChange = { collectedBy = it.take(80) },
                        label = { Text("Collected By (Optional)") },
                        placeholder = { Text("Who collected the payment?") },
                        enabled = !isCancelled,
                        singleLine = true,
                        trailingIcon = {
                            if (!isCancelled && collectedBy.isNotEmpty()) {
                                IconButton(onClick = { collectedBy = "" }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear collector name"
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("order_collected_by_input")
                    )
                    if (!isCancelled && quickCollectors.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            quickCollectors.forEach { person ->
                                val selected = collectedBy.trim().equals(person, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        collectedBy = if (selected) "" else person
                                    },
                                    label = { Text(person) }
                                )
                            }
                        }
                    }
                }
            }

            if (!isCancelled && existingOrder != null) {
                Text("Order Status", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    OrderStatus.entries.forEach { option ->
                        FilterChip(
                            selected = status == option,
                            onClick = { status = option },
                            label = { Text(option.label) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Order Notes") },
                enabled = !isCancelled,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            val baseDateKey = DateKeyUtils.normalizeDateKey(dateKey) ?: defaultDateKey
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (urgentDelivery) {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                },
                border = BorderStroke(
                    width = if (urgentDelivery) 1.4.dp else 1.dp,
                    color = if (urgentDelivery) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.78f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier.fillMaxWidth()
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
                        Text(
                            text = "Delivery Schedule & Priority",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (urgentDelivery) {
                            Surface(
                                shape = MaterialTheme.shapes.extraSmall,
                                color = MaterialTheme.colorScheme.error
                            ) {
                                Text(
                                    text = "URGENT",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onError,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    // Urgent Delivery Option Toggle
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = if (urgentDelivery) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (urgentDelivery) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isCancelled) { urgentDelivery = !urgentDelivery }
                            .testTag("order_urgent_delivery_row")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PriorityHigh,
                                    contentDescription = "Urgent delivery priority",
                                    tint = if (urgentDelivery) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Urgent Delivery",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (urgentDelivery) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (urgentDelivery) {
                                            "Marked Urgent — highlighted in Orders, Production & Alerts"
                                        } else {
                                            "Tap to prioritize this order as Urgent"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (urgentDelivery) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = urgentDelivery,
                                onCheckedChange = { if (!isCancelled) urgentDelivery = it },
                                enabled = !isCancelled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onError,
                                    checkedTrackColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier.testTag("order_urgent_delivery_switch")
                            )
                        }
                    }

                    // Deliver Within (Days) numeric field
                    OutlinedTextField(
                        value = deliveryWithinDaysText,
                        onValueChange = { raw ->
                            val digitsOnly = buildString {
                                raw.forEach { ch ->
                                    when (ch) {
                                        in '0'..'9' -> append(ch)
                                        in '০'..'৯' -> append(('0'.code + (ch.code - '০'.code)).toChar())
                                    }
                                }
                            }.take(4)
                            deliveryWithinDaysText = digitsOnly
                            val parsedDays = digitsOnly.toIntOrNull()
                            if (digitsOnly.isEmpty()) {
                                estimatedDeliveryDate = ""
                            } else if (parsedDays != null && parsedDays in 0..3650) {
                                estimatedDeliveryDate = DateKeyUtils.shiftDays(baseDateKey, parsedDays)
                            }
                        },
                        label = { Text("Deliver Within (Days)") },
                        placeholder = { Text("How many days? e.g. 2, 5, 7") },
                        suffix = {
                            if (deliveryWithinDaysText.isNotBlank()) {
                                val d = deliveryWithinDaysText.toIntOrNull() ?: 0
                                Text(if (d == 1) "day" else "days")
                            }
                        },
                        supportingText = {
                            val d = deliveryWithinDaysText.toIntOrNull()
                            val estNorm = DateKeyUtils.normalizeDateKey(estimatedDeliveryDate)
                            if (d != null && d in 0..3650 && estNorm != null) {
                                Text("Target: ${DateKeyUtils.formatDisplay(estNorm)}")
                            } else {
                                Text("Auto-sets Estimate Delivery Date from order date")
                            }
                        },
                        enabled = !isCancelled,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailingIcon = {
                            if (!isCancelled && deliveryWithinDaysText.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        deliveryWithinDaysText = ""
                                        estimatedDeliveryDate = ""
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear delivery days"
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("order_delivery_within_days_input")
                    )

                    if (!isCancelled) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            listOf(
                                "Same Day (0d)" to 0,
                                "1 Day" to 1,
                                "2 Days" to 2,
                                "3 Days" to 3,
                                "5 Days" to 5,
                                "7 Days" to 7,
                                "14 Days" to 14
                            ).forEach { (label, offset) ->
                                val targetKey = DateKeyUtils.shiftDays(baseDateKey, offset)
                                val isSelected = DateKeyUtils.normalizeDateKey(estimatedDeliveryDate) == targetKey &&
                                    (deliveryWithinDaysText.toIntOrNull() == offset || deliveryWithinDaysText.isBlank())
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        if (isSelected) {
                                            deliveryWithinDaysText = ""
                                            estimatedDeliveryDate = ""
                                        } else {
                                            deliveryWithinDaysText = offset.toString()
                                            estimatedDeliveryDate = targetKey
                                        }
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    val estPreviewFormatted = DateKeyUtils.normalizeDateKey(estimatedDeliveryDate)
                        ?.let { DateKeyUtils.formatDisplay(it) }
                    OutlinedTextField(
                        value = estimatedDeliveryDate,
                        onValueChange = { raw ->
                            val nextVal = raw.take(10)
                            estimatedDeliveryDate = nextVal
                            if (nextVal.isBlank()) {
                                deliveryWithinDaysText = ""
                            } else {
                                DateKeyUtils.normalizeDateKey(nextVal)?.let { normalized ->
                                    val diff = DateKeyUtils.daysBetween(baseDateKey, normalized)
                                    deliveryWithinDaysText = if (diff != null && diff >= 0) diff.toString() else ""
                                }
                            }
                        },
                        label = { Text("Estimate Delivery Date (YYYY-MM-DD)") },
                        placeholder = { Text("Optional • Select from calendar") },
                        supportingText = if (!estPreviewFormatted.isNullOrBlank()) {
                            { Text(estPreviewFormatted) }
                        } else {
                            null
                        },
                        enabled = !isCancelled,
                        singleLine = true,
                        trailingIcon = {
                            if (!isCancelled) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (estimatedDeliveryDate.isNotBlank()) {
                                        IconButton(
                                            onClick = {
                                                estimatedDeliveryDate = ""
                                                deliveryWithinDaysText = ""
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Clear estimate delivery date"
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { activeDatePicker = OrderDatePickerTarget.EST_DELIVERY_DATE },
                                        modifier = Modifier.testTag("order_est_delivery_date_picker_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CalendarMonth,
                                            contentDescription = "Pick estimate delivery date"
                                        )
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("order_est_delivery_date_input")
                    )
                }
            }

            if (!displayedError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_error_banner")
                ) {
                    Text(
                        text = displayedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (isDuplicateBlocked) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("duplicate_save_blocked_notice")
                ) {
                    Text(
                        text = "Duplicate blocked: ${customerName.trim()} already has an order on ${DateKeyUtils.formatDisplay(normalizedDateForDup)}. Select their previous details above to edit that order or unlock a new entry.",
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
                    enabled = !isSaving && !isCancelled,
                    onClick = {
                        val finalItems = orderItems.toMutableList()
                        if (draftItemName.isNotBlank()) {
                            val qty = DateKeyUtils.parseNumber(draftQtyText)
                            val price = if (draftIsGift) 0.0 else (DateKeyUtils.parseNumber(draftUnitPriceText) ?: 0.0)
                            val costPrice = if (draftCostPriceText.isBlank()) 0.0 else DateKeyUtils.parseNumber(draftCostPriceText)
                            val linePct = if (draftIsGift || draftProfitPercentText.isBlank()) 0.0 else DateKeyUtils.parseNumber(draftProfitPercentText)
                            if (qty == null || qty <= 0.0 || qty > 1_000_000.0 || price < 0.0 ||
                                costPrice == null || costPrice < 0.0 || costPrice > 10_000_000.0 ||
                                linePct == null || linePct < 0.0 || linePct > 100.0
                            ) {
                                validationError = "Check your pending item quantity, unit price, cost price, and profit %."
                                return@Button
                            }
                            val editIdx = editingItemIndex?.takeIf { it in finalItems.indices }
                            val pendingMatLinks = if (isDec26Date) {
                                draftLinksToSpecs(
                                    links = draftRawMaterialLinks,
                                    baseQty = qty,
                                    expectedNature = null
                                )
                            } else {
                                editIdx?.let { finalItems.getOrNull(it)?.rawMaterialLinks }.orEmpty()
                            }
                            val pendingLine = OrderLineItem(
                                itemName = ItemCatalogUtils.normalizeItemName(draftItemName),
                                itemSize = ItemCatalogUtils.normalizeItemSize(draftItemSize),
                                brandType = ItemCatalogUtils.normalizeBrandType(draftBrandType),
                                quantity = qty,
                                unit = draftUnit.trim().ifBlank { "pcs" }.take(20),
                                unitPrice = price,
                                costPrice = costPrice,
                                profitPercent = linePct,
                                lineTotal = if (draftIsGift) 0.0 else qty * price,
                                gift = draftIsGift,
                                rawMaterialLinks = pendingMatLinks
                            )
                            if (editIdx != null) {
                                finalItems[editIdx] = pendingLine
                            } else {
                                finalItems.add(pendingLine)
                            }
                        }
                        val parsedOrderPct = if (orderProfitPercentText.isBlank()) 0.0 else DateKeyUtils.parseNumber(orderProfitPercentText)
                        val invalidOrderPct = parsedOrderPct == null || parsedOrderPct < 0.0 || parsedOrderPct > 100.0
                        val rawVatParsed = if (vatInputText.isBlank()) 0.0 else DateKeyUtils.parseNumber(vatInputText)
                        val rawTaxParsed = if (taxInputText.isBlank()) 0.0 else DateKeyUtils.parseNumber(taxInputText)
                        val invalidVat = rawVatParsed == null || rawVatParsed < 0.0 ||
                            (taxInputModeIsPercent && rawVatParsed > 100.0) ||
                            (!taxInputModeIsPercent && rawVatParsed > OrderPricingCalculator.MAX_ORDER_AMOUNT)
                        val invalidTax = rawTaxParsed == null || rawTaxParsed < 0.0 ||
                            (taxInputModeIsPercent && rawTaxParsed > 100.0) ||
                            (!taxInputModeIsPercent && rawTaxParsed > OrderPricingCalculator.MAX_ORDER_AMOUNT)

                        val finalSubtotal = finalItems.sumOf { it.lineTotal }
                        val finalTotalCost = finalItems.sumOf { it.costTotal }
                        val finalBreakdown = if (taxInputModeIsPercent) {
                            OrderPricingCalculator.calculate(
                                itemsSubtotal = finalSubtotal,
                                vatPercent = (rawVatParsed ?: 0.0).coerceAtLeast(0.0),
                                taxPercent = (rawTaxParsed ?: 0.0).coerceAtLeast(0.0)
                            )
                        } else {
                            OrderPricingCalculator.calculateFromAmounts(
                                itemsSubtotal = finalSubtotal,
                                vatAmount = (rawVatParsed ?: 0.0).coerceAtLeast(0.0),
                                taxAmount = (rawTaxParsed ?: 0.0).coerceAtLeast(0.0)
                            )
                        }
                        val finalTotal = finalBreakdown.grandTotal
                        val partialPaid = DateKeyUtils.parseNumber(paidAmountText)
                        val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey)
                        val parsedWithinDays = if (deliveryWithinDaysText.isBlank()) {
                            null
                        } else {
                            deliveryWithinDaysText.toIntOrNull()
                        }
                        val invalidDays = deliveryWithinDaysText.isNotBlank() &&
                            (parsedWithinDays == null || parsedWithinDays !in 0..3650)

                        val normalizedEstDelivery = when {
                            estimatedDeliveryDate.isNotBlank() -> DateKeyUtils.normalizeDateKey(estimatedDeliveryDate)
                            normalizedDate != null && parsedWithinDays != null && parsedWithinDays in 0..3650 ->
                                DateKeyUtils.shiftDays(normalizedDate, parsedWithinDays)
                            else -> ""
                        }

                        val sameDateMatchesOnSave = if (normalizedDate != null) {
                            OrderDuplicateLookup.findSameDateCustomerOrders(
                                existingOrders = existingOrders,
                                dateKey = normalizedDate,
                                customerId = selectedCustomerId,
                                customerName = customerName,
                                customerPhone = customerPhone,
                                excludeOrderId = activeTargetOrder?.id
                            )
                        } else emptyList()
                        val saveDupSig = if (normalizedDate != null) {
                            OrderDuplicateLookup.buildMatchSignature(
                                dateKey = normalizedDate,
                                customerId = selectedCustomerId,
                                customerName = customerName,
                                customerPhone = customerPhone
                            )
                        } else ""

                        when {
                            customerName.isBlank() -> validationError = "Please enter or select a customer name."
                            finalItems.isEmpty() -> validationError = "Please add at least one item to the order."
                            invalidOrderPct -> validationError = "Order profit % must be between 0 and 100."
                            invalidVat -> validationError = if (taxInputModeIsPercent) {
                                "VAT (%) must be between 0 and 100."
                            } else {
                                "Enter a valid VAT amount."
                            }
                            invalidTax -> validationError = if (taxInputModeIsPercent) {
                                "Tax (%) must be between 0 and 100."
                            } else {
                                "Enter a valid Tax amount."
                            }
                            normalizedDate == null ->
                                validationError = "Date must match YYYY-MM-DD."
                            sameDateMatchesOnSave.isNotEmpty() && allowDuplicateOverrideSig != saveDupSig ->
                                validationError = "Duplicate blocked: ${customerName.trim()} already has an order on $normalizedDate. Select their previous order details above to edit or allow a new entry."
                            invalidDays ->
                                validationError = "Deliver Within (Days) must be between 0 and 3650."
                            normalizedEstDelivery == null ->
                                validationError = "Estimate Delivery Date must match YYYY-MM-DD."
                            paymentStatus == PaymentStatus.PARTIAL && (partialPaid == null || partialPaid <= 0.0 || partialPaid > finalTotal) ->
                                validationError = "Enter a valid partial paid amount between 1 and ${DateKeyUtils.formatCurrency(finalTotal)}."
                            else -> {
                                validationError = null
                                dateKey = normalizedDate
                                estimatedDeliveryDate = normalizedEstDelivery
                                val resolvedWithinDays = when {
                                    parsedWithinDays != null -> parsedWithinDays.coerceIn(0, 3650)
                                    normalizedEstDelivery.isNotBlank() ->
                                        (DateKeyUtils.daysBetween(normalizedDate, normalizedEstDelivery) ?: 0).coerceIn(0, 3650)
                                    else -> 0
                                }
                                val resolvedPaid = when (paymentStatus) {
                                    PaymentStatus.PAID -> finalTotal
                                    PaymentStatus.UNPAID -> 0.0
                                    PaymentStatus.PARTIAL -> partialPaid ?: 0.0
                                }
                                val resolvedChannel = if (paymentStatus == PaymentStatus.UNPAID) "" else paymentMethod.trim().ifBlank { "Cash" }
                                val isCheque = paymentStatus != PaymentStatus.UNPAID && PaymentChannels.isChequeMethod(resolvedChannel)
                                onSave(
                                    activeTargetOrder,
                                    normalizedDate,
                                    selectedCustomerId,
                                    customerName,
                                    customerPhone,
                                    finalItems,
                                    finalBreakdown.subtotalAmount,
                                    finalBreakdown.vatPercent,
                                    finalBreakdown.vatAmount,
                                    finalBreakdown.taxPercent,
                                    finalBreakdown.taxAmount,
                                    finalTotal,
                                    finalTotalCost,
                                    parsedOrderPct ?: 0.0,
                                    resolvedPaid,
                                    deliveryAddress,
                                    normalizedEstDelivery,
                                    urgentDelivery,
                                    resolvedWithinDays,
                                    notes,
                                    status,
                                    paymentStatus,
                                    resolvedChannel,
                                    if (paymentStatus == PaymentStatus.UNPAID) "" else collectedBy.trim(),
                                    if (isCheque) chequeNumber.trim().take(60) else "",
                                    if (isCheque) chequePersonName.trim().take(80) else "",
                                    saveCustomerChecked
                                )
                            }
                        }
                    },
                    modifier = Modifier.testTag("save_order_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (activeTargetOrder == null) "Save Order" else "Update Order")
                }
            }
        }
    }

    val pickerTarget = activeDatePicker
    if (pickerTarget != null) {
        val initialKey = when (pickerTarget) {
            OrderDatePickerTarget.ORDER_DATE -> dateKey
            OrderDatePickerTarget.EST_DELIVERY_DATE -> estimatedDeliveryDate.ifBlank { dateKey }
        }
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toUtcMillis(initialKey)
        )
        DatePickerDialog(
            onDismissRequest = { activeDatePicker = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = DateKeyUtils.fromUtcMillis(millis)
                            when (pickerTarget) {
                                OrderDatePickerTarget.ORDER_DATE -> {
                                    dateKey = picked
                                    val daysVal = deliveryWithinDaysText.toIntOrNull()
                                    if (daysVal != null && daysVal in 0..3650) {
                                        estimatedDeliveryDate = DateKeyUtils.shiftDays(picked, daysVal)
                                    }
                                }
                                OrderDatePickerTarget.EST_DELIVERY_DATE -> {
                                    estimatedDeliveryDate = picked
                                    val base = DateKeyUtils.normalizeDateKey(dateKey) ?: defaultDateKey
                                    val diff = DateKeyUtils.daysBetween(base, picked)
                                    deliveryWithinDaysText = if (diff != null && diff >= 0) diff.toString() else ""
                                }
                            }
                        }
                        activeDatePicker = null
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDatePicker = null }) {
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
fun CustomerEditorSheet(
    existingCustomer: CustomerProfile?,
    isSaving: Boolean,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        businessType: String,
        phone: String,
        address: String,
        notes: String,
        defaultProfitPercent: Double
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )
    var name by remember(existingCustomer) { mutableStateOf(existingCustomer?.name ?: "") }
    var businessType by remember(existingCustomer) { mutableStateOf(existingCustomer?.businessType ?: "") }
    var phone by remember(existingCustomer) { mutableStateOf(existingCustomer?.phone ?: "") }
    var address by remember(existingCustomer) { mutableStateOf(existingCustomer?.address ?: "") }
    var notes by remember(existingCustomer) { mutableStateOf(existingCustomer?.notes ?: "") }
    var defaultProfitPercentText by remember(existingCustomer) {
        mutableStateOf(
            existingCustomer?.defaultProfitPercent?.takeIf { it > 0.0 }?.let { DateKeyUtils.formatQty(it) } ?: ""
        )
    }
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
                    text = if (existingCustomer == null) "New Customer Details" else "Edit Customer Details",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_customer_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close customer editor"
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

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(80) },
                label = { Text("Customer Name *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_dir_name_input")
            )

            Text("Business Type", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                BUSINESS_TYPES.forEach { preset ->
                    FilterChip(
                        selected = businessType.equals(preset, ignoreCase = true),
                        onClick = {
                            businessType = if (businessType.equals(preset, ignoreCase = true)) "" else preset
                        },
                        label = { Text(preset) }
                    )
                }
            }
            OutlinedTextField(
                value = businessType,
                onValueChange = { businessType = it.take(60) },
                label = { Text("Business Type (select above or type)") },
                placeholder = { Text("e.g. Retail, Wholesale, Factory...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_dir_business_type_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.take(30) },
                label = { Text("Phone Number") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = address,
                onValueChange = { address = it.take(200) },
                label = { Text("Customer Address") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = defaultProfitPercentText,
                onValueChange = {
                    defaultProfitPercentText = it.take(8)
                    validationError = null
                },
                label = { Text("Default Profit % on Sell (Optional)") },
                placeholder = { Text("0 to 100% applied when item has no cost/item %") },
                suffix = { Text("%") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_dir_profit_percent_input")
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it.take(300) },
                label = { Text("Customer Notes") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            if (!displayedError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_error_banner")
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
                        val parsedPct = if (defaultProfitPercentText.isBlank()) 0.0 else DateKeyUtils.parseNumber(defaultProfitPercentText)
                        when {
                            name.isBlank() -> {
                                validationError = "Please enter customer name."
                            }
                            parsedPct == null || parsedPct < 0.0 || parsedPct > 100.0 -> {
                                validationError = "Default profit % must be between 0 and 100."
                            }
                            else -> {
                                validationError = null
                                onSave(name, businessType, phone, address, notes, parsedPct)
                            }
                        }
                    },
                    modifier = Modifier.testTag("save_customer_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (existingCustomer == null) "Save Customer" else "Update Customer")
                }
            }
        }
    }
}

@Composable
internal fun CatalogSuggestionRow(
    suggestion: CatalogItemSuggestion,
    accentColor: Color,
    subtitlePrefix: String = "",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val detailParts = buildList {
        if (suggestion.itemSize.isNotBlank()) add("Size: ${suggestion.itemSize}")
        if (suggestion.itemColor.isNotBlank()) add(suggestion.itemColor)
        if (suggestion.brandType.isNotBlank()) add(suggestion.brandType)
        add(suggestion.unit.ifBlank { "pcs" })
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = suggestion.itemName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$subtitlePrefix${detailParts.joinToString(" • ")}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (suggestion.unitPrice > 0.0 || suggestion.isFromRegularPrice || suggestion.isFromCustomerPreset) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = DateKeyUtils.formatCurrency(suggestion.unitPrice),
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                    if (suggestion.costPrice > 0.0) {
                        Text(
                            text = "Cost ${DateKeyUtils.formatCurrency(suggestion.costPrice)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = "Select ${suggestion.itemName}",
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

