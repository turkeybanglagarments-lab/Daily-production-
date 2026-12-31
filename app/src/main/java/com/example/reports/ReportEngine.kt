package com.example.reports

import com.example.data.model.CourierChargePayer
import com.example.data.model.CustomerIdentityUtils
import com.example.data.model.CustomerItemPreset
import com.example.data.model.CustomerOrder
import com.example.data.model.CustomerProfile
import com.example.data.model.DailyExpense
import com.example.data.model.DashboardCollectionCalculator
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryMedia
import com.example.data.model.DeliveryPaymentTerm
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.ItemCatalogUtils
import com.example.data.model.OrderProfitResolver
import com.example.data.model.OrderStatus
import com.example.data.model.ProductionBatch
import com.example.data.model.ProfitSettings
import com.example.data.model.ProfitSource
import com.example.data.model.RegularPriceItem
import com.example.data.model.SavedItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ReportMode(val label: String, val shortSubtitle: String) {
    DAILY_WISE("Daily Wise", "Single day full report"),
    DATE_WISE("Date Wise", "Custom date range summary"),
    CUSTOMER_WISE("Customer Wise", "Orders, due & delivery by customer"),
    PRODUCT_WISE("Product Wise", "Ordered, produced & pending by item")
}

enum class ReportExportFormat(
    val label: String,
    val extension: String,
    val mimeType: String
) {
    PDF(
        label = "PDF",
        extension = "pdf",
        mimeType = "application/pdf"
    ),
    EXCEL(
        label = "Excel (.xlsx)",
        extension = "xlsx",
        mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    )
}

data class ReportMetricKpi(
    val label: String,
    val value: String
)

data class ReportTableRow(
    val cells: List<String>,
    val statusBadge: String = "",
    val highlightWarning: Boolean = false,
    val drillItemKey: String? = null
)

data class ReportDocument(
    val mode: ReportMode,
    val title: String,
    val scopeLabel: String,
    val generatedAtLabel: String,
    val kpis: List<ReportMetricKpi>,
    val columnHeaders: List<String>,
    val columnWeights: List<Float>,
    val rows: List<ReportTableRow>,
    val totalsRow: List<String>,
    val textSummary: String,
    val fileBaseName: String
)

data class ReportCustomerOption(
    val key: String,
    val name: String,
    val phone: String,
    val businessType: String,
    val address: String,
    val ordersCount: Int,
    val totalAmount: Double,
    val dueAmount: Double
)

data class ReportItemOption(
    val key: String,
    val itemName: String,
    val unit: String,
    val ordersCount: Int,
    val batchesCount: Int,
    val totalOrderedQty: Double,
    val totalProducedQty: Double,
    val totalDeliveredQty: Double,
    val totalBilledAmount: Double,
    val estCollectedAmount: Double,
    val companyCourierCharge: Double,
    val customerCourierCharge: Double,
    val customersCount: Int = 0,
    val brandTypes: List<String> = emptyList(),
    val sizes: List<String> = emptyList(),
    val totalCostAmount: Double = 0.0,
    val totalSubtotalAmount: Double = 0.0,
    val percentBasedGrossProfit: Double = 0.0,
    val resolvedGrossProfitAmount: Double? = null,
    val appliedProfitSourceLabel: String = ""
) {
    val netAccountBalance: Double get() = estCollectedAmount - companyCourierCharge
    val effectiveSubtotalForProfit: Double
        get() = if (totalSubtotalAmount > 0.0) totalSubtotalAmount else totalBilledAmount
    val grossProfitAmount: Double
        get() = resolvedGrossProfitAmount ?: (effectiveSubtotalForProfit - totalCostAmount)
    val netProfitAfterCourier: Double get() = grossProfitAmount - companyCourierCharge
    val hasProfitData: Boolean
        get() = totalCostAmount > 0.01 ||
            percentBasedGrossProfit > 0.009 ||
            appliedProfitSourceLabel.isNotBlank()
    val dueAmount: Double get() = (totalBilledAmount - estCollectedAmount).coerceAtLeast(0.0)
    val productionRemainingQty: Double get() = (totalOrderedQty - totalProducedQty).coerceAtLeast(0.0)
    val deliveryRemainingQty: Double get() = (totalOrderedQty - totalDeliveredQty).coerceAtLeast(0.0)
    val productionProgressFraction: Float
        get() = if (totalOrderedQty > 0.0) (totalProducedQty / totalOrderedQty).toFloat().coerceIn(0f, 1f) else 0f
    val deliveryProgressFraction: Float
        get() = if (totalOrderedQty > 0.0) (totalDeliveredQty / totalOrderedQty).toFloat().coerceIn(0f, 1f) else 0f
}

object ReportDataBuilder {

    fun normalizeItemKey(itemName: String, unit: String): String {
        val cleanName = ItemCatalogUtils.normalizeItemName(itemName).lowercase()
        val cleanUnit = unit.trim().lowercase().ifBlank { "pcs" }
        return if (cleanName.isBlank()) "" else "$cleanName|$cleanUnit"
    }

    private data class DeliveryItemAllocation(
        val itemKey: String,
        val qty: Double,
        val companyFeeShare: Double,
        val customerFeeShare: Double,
        val salesShare: Double = 0.0,
        val dueShare: Double = 0.0
    )

    private fun allocateDeliveryByItems(
        deliv: DeliveryRecord,
        ordersById: Map<String, CustomerOrder>,
        prodsById: Map<String, ProductionBatch>
    ): List<DeliveryItemAllocation> {
        data class RawLine(val key: String, val qty: Double, val value: Double)
        val rawLines = mutableListOf<RawLine>()

        if (deliv.items.isNotEmpty()) {
            deliv.items.forEach { dLine ->
                val k = normalizeItemKey(dLine.itemName, dLine.unit)
                if (k.isNotBlank()) {
                    val q = dLine.qty.coerceAtLeast(0.0)
                    val v = if (dLine.gift) 0.0 else q * dLine.unitPrice.coerceAtLeast(0.0)
                    rawLines.add(RawLine(k, q, v))
                }
            }
        } else {
            val batch = deliv.productionId.takeIf { it.isNotBlank() }?.let { prodsById[it] }
            val order = deliv.orderId.takeIf { it.isNotBlank() }?.let { ordersById[it] }
            when {
                batch != null && batch.items.isNotEmpty() -> {
                    val sumTarget = batch.items.sumOf { it.targetQty.coerceAtLeast(0.0) }
                    val dispTotal = deliv.totalDispatchedQty.coerceAtLeast(0.0)
                    batch.items.forEach { bLine ->
                        val k = normalizeItemKey(bLine.itemName, bLine.unit)
                        if (k.isNotBlank()) {
                            val q = when {
                                dispTotal > 0.0 && sumTarget > 0.0 -> dispTotal * (bLine.targetQty / sumTarget)
                                bLine.deliveredQty > 0.0 -> bLine.deliveredQty
                                else -> bLine.targetQty.coerceAtLeast(0.0)
                            }
                            val v = if (bLine.gift) 0.0 else q * bLine.unitPrice.coerceAtLeast(0.0)
                            rawLines.add(RawLine(k, q, v))
                        }
                    }
                }
                batch != null && batch.productName.isNotBlank() -> {
                    val k = normalizeItemKey(batch.productName, batch.unit)
                    if (k.isNotBlank()) {
                        val q = deliv.totalDispatchedQty.takeIf { it > 0.0 }
                            ?: batch.deliveredQty.takeIf { it > 0.0 }
                            ?: batch.targetQty.coerceAtLeast(0.0)
                        rawLines.add(RawLine(k, q, q * batch.unitPrice.coerceAtLeast(0.0)))
                    }
                }
                order != null && order.effectiveItems.isNotEmpty() -> {
                    val sumOrderQty = order.effectiveItems.sumOf { it.quantity.coerceAtLeast(0.0) }
                    val dispTotal = deliv.totalDispatchedQty.coerceAtLeast(0.0)
                    order.effectiveItems.forEach { oLine ->
                        val k = normalizeItemKey(oLine.itemName, oLine.unit)
                        if (k.isNotBlank()) {
                            val q = if (dispTotal > 0.0 && sumOrderQty > 0.0) {
                                dispTotal * (oLine.quantity / sumOrderQty)
                            } else {
                                oLine.quantity.coerceAtLeast(0.0)
                            }
                            val v = when {
                                oLine.gift -> 0.0
                                oLine.lineTotal > 0.0 && sumOrderQty > 0.0 -> {
                                    oLine.lineTotal * (q / oLine.quantity.coerceAtLeast(1.0))
                                }
                                else -> q * oLine.unitPrice.coerceAtLeast(0.0)
                            }
                            rawLines.add(RawLine(k, q, v))
                        }
                    }
                }
            }
        }

        if (rawLines.isEmpty()) return emptyList()

        val totalVal = rawLines.sumOf { it.value }
        val totalQty = rawLines.sumOf { it.qty }
        val ownFee = deliv.companyCourierCharge
        val custFee = deliv.customerCourierCharge
        val delivSales = deliv.effectiveDeliveryAmount
        val delivDue = deliv.effectiveReceivableDue

        return rawLines.map { line ->
            val ratio = when {
                totalVal > 0.0 -> (line.value / totalVal).coerceIn(0.0, 1.0)
                totalQty > 0.0 -> (line.qty / totalQty).coerceIn(0.0, 1.0)
                else -> 1.0 / rawLines.size
            }
            DeliveryItemAllocation(
                itemKey = line.key,
                qty = line.qty,
                companyFeeShare = ownFee * ratio,
                customerFeeShare = custFee * ratio,
                salesShare = delivSales * ratio,
                dueShare = delivDue * ratio
            )
        }
    }

    fun collectItemOptions(
        allOrders: List<CustomerOrder>,
        allProductions: List<ProductionBatch>,
        allDeliveries: List<DeliveryRecord>,
        allCustomers: List<CustomerProfile> = emptyList(),
        savedItems: List<SavedItem> = emptyList(),
        allRegularPrices: List<RegularPriceItem> = emptyList(),
        customerItemPresets: List<CustomerItemPreset> = emptyList(),
        profitSettings: ProfitSettings = ProfitSettings()
    ): List<ReportItemOption> {
        val activeOrders = allOrders.filter { it.orderStatus != OrderStatus.CANCELLED }
        val cancelledOrderIds = allOrders.filter { it.orderStatus == OrderStatus.CANCELLED }.map { it.id }.toSet()
        val ordersById = activeOrders.associateBy { it.id }
        val prodsById = allProductions.associateBy { it.id }
        val profitLookupIndex = OrderProfitResolver.LookupIndex(
            allCustomers = allCustomers,
            savedItems = savedItems,
            regularPrices = allRegularPrices,
            customerItemPresets = customerItemPresets,
            profitSettings = profitSettings
        )

        data class MutableItemOpt(
            val key: String,
            var itemName: String,
            var unit: String,
            val orderIds: MutableSet<String> = mutableSetOf(),
            val batchIds: MutableSet<String> = mutableSetOf(),
            val customerKeys: MutableSet<String> = mutableSetOf(),
            val brandTypes: MutableSet<String> = mutableSetOf(),
            val sizes: MutableSet<String> = mutableSetOf(),
            var orderedQty: Double = 0.0,
            var linkedTargetProdQty: Double = 0.0,
            var standaloneTargetProdQty: Double = 0.0,
            var producedQty: Double = 0.0,
            var deliveredQty: Double = 0.0,
            var billedAmount: Double = 0.0,
            var subtotalAmount: Double = 0.0,
            var costAmount: Double = 0.0,
            var resolvedGrossProfit: Double = 0.0,
            var percentBasedGrossProfit: Double = 0.0,
            val profitSources: MutableSet<ProfitSource> = mutableSetOf(),
            var estCollectedAmount: Double = 0.0,
            var companyCourierCharge: Double = 0.0,
            var customerCourierCharge: Double = 0.0
        )

        val map = linkedMapOf<String, MutableItemOpt>()

        activeOrders.forEach { order ->
            val items = order.effectiveItems
            val lineSum = items.filter { !it.gift }.sumOf {
                if (it.lineTotal > 0.0) it.lineTotal else it.quantity * it.unitPrice
            }.takeIf { it > 0.0 } ?: order.totalAmount
            val nonGiftCount = items.count { !it.gift }.coerceAtLeast(1)
            val custKey = CustomerIdentityUtils.normalizeKey(order.customerName, order.customerPhone)
            val orderProfitRes = OrderProfitResolver.resolveOrderWithIndex(order, profitLookupIndex)

            items.forEachIndexed { idx, line ->
                val cleanName = ItemCatalogUtils.normalizeItemName(line.itemName).ifBlank { "Unnamed Item" }
                val cleanUnit = line.unit.trim().ifBlank { "pcs" }
                val key = normalizeItemKey(cleanName, cleanUnit)
                if (key.isBlank()) return@forEachIndexed
                val opt = map.getOrPut(key) {
                    MutableItemOpt(key = key, itemName = cleanName, unit = cleanUnit)
                }
                val rawAmt = if (line.gift) 0.0 else if (line.lineTotal > 0.0) line.lineTotal else line.quantity * line.unitPrice
                val ratio = when {
                    line.gift -> 0.0
                    lineSum > 0.0 -> (rawAmt / lineSum).coerceIn(0.0, 1.0)
                    else -> 1.0 / nonGiftCount
                }
                val itemBilled = if (line.gift) 0.0 else if (order.totalAmount > 0.0) order.totalAmount * ratio else rawAmt
                val itemSub = if (line.gift) 0.0 else if (order.effectiveSubtotalAmount > 0.0) order.effectiveSubtotalAmount * ratio else rawAmt
                val lineRes = orderProfitRes.lines.getOrNull(idx)
                val itemCost = lineRes?.explicitCostAmount
                    ?: if (line.costTotal > 0.0) line.costTotal else order.effectiveCostAmount * ratio
                val itemGross = lineRes?.grossProfitAmount ?: 0.0
                val isPctSource = lineRes != null &&
                    lineRes.source != ProfitSource.NONE &&
                    lineRes.source != ProfitSource.LINE_COST &&
                    lineRes.source != ProfitSource.ORDER_COST
                val itemPctGross = if (isPctSource) itemGross else 0.0
                val itemPaid = if (line.gift) 0.0 else order.effectivePaidAmount * ratio

                opt.orderIds.add(order.id)
                if (custKey.isNotBlank()) opt.customerKeys.add(custKey)
                line.brandType.trim().takeIf { it.isNotBlank() }?.let { opt.brandTypes.add(it) }
                line.itemSize.trim().takeIf { it.isNotBlank() }?.let { opt.sizes.add(it) }
                opt.orderedQty += line.quantity.coerceAtLeast(0.0)
                opt.subtotalAmount += itemSub
                opt.costAmount += itemCost
                opt.resolvedGrossProfit += itemGross
                opt.percentBasedGrossProfit += itemPctGross
                if (lineRes != null && lineRes.source != ProfitSource.NONE) {
                    opt.profitSources.add(lineRes.source)
                }
                opt.estCollectedAmount += itemPaid
            }
        }

        allProductions.forEach { batch ->
            if (batch.orderId in cancelledOrderIds) return@forEach
            val isLinkedToActiveOrder = batch.orderId.isNotBlank() && batch.orderId in ordersById
            val custKey = CustomerIdentityUtils.normalizeKey(batch.customerName, batch.customerPhone)
            if (batch.items.isNotEmpty()) {
                batch.items.forEach { line ->
                    val cleanName = ItemCatalogUtils.normalizeItemName(line.itemName.ifBlank { batch.productName })
                        .ifBlank { "Unnamed Item" }
                    val cleanUnit = line.unit.trim().ifBlank { "pcs" }
                    val key = normalizeItemKey(cleanName, cleanUnit)
                    if (key.isBlank()) return@forEach
                    val opt = map.getOrPut(key) {
                        MutableItemOpt(key = key, itemName = cleanName, unit = cleanUnit)
                    }
                    opt.batchIds.add(batch.id)
                    if (custKey.isNotBlank()) opt.customerKeys.add(custKey)
                    line.brandType.trim().takeIf { it.isNotBlank() }?.let { opt.brandTypes.add(it) }
                    line.itemSize.trim().takeIf { it.isNotBlank() }?.let { opt.sizes.add(it) }
                    val tQty = line.targetQty.coerceAtLeast(0.0)
                    if (isLinkedToActiveOrder) {
                        opt.linkedTargetProdQty += tQty
                    } else {
                        opt.standaloneTargetProdQty += tQty
                        val amt = if (line.gift) 0.0 else tQty * line.unitPrice.coerceAtLeast(0.0)
                        opt.subtotalAmount += amt
                    }
                    opt.producedQty += line.producedQty.coerceAtLeast(0.0)
                    opt.deliveredQty += line.deliveredQty.coerceAtLeast(0.0)
                }
            } else if (batch.productName.isNotBlank()) {
                val cleanName = ItemCatalogUtils.normalizeItemName(batch.productName)
                val cleanUnit = batch.unit.trim().ifBlank { "pcs" }
                val key = normalizeItemKey(cleanName, cleanUnit)
                if (key.isBlank()) return@forEach
                val opt = map.getOrPut(key) {
                    MutableItemOpt(key = key, itemName = cleanName, unit = cleanUnit)
                }
                opt.batchIds.add(batch.id)
                if (custKey.isNotBlank()) opt.customerKeys.add(custKey)
                val tQty = batch.targetQty.coerceAtLeast(0.0)
                if (isLinkedToActiveOrder) {
                    opt.linkedTargetProdQty += tQty
                } else {
                    opt.standaloneTargetProdQty += tQty
                    val estVal = ((batch.targetQty * batch.unitPrice).takeIf { it > 0.0 } ?: batch.codAmount).coerceAtLeast(0.0)
                    opt.subtotalAmount += estVal
                }
                opt.producedQty += batch.producedQty.coerceAtLeast(0.0)
                opt.deliveredQty += batch.deliveredQty.coerceAtLeast(0.0)
            }
        }

        allDeliveries.forEach { deliv ->
            if (deliv.orderId in cancelledOrderIds) return@forEach
            val allocations = allocateDeliveryByItems(deliv, ordersById, prodsById)
            allocations.forEach { alloc ->
                map[alloc.itemKey]?.let { opt ->
                    opt.billedAmount += alloc.salesShare
                    opt.companyCourierCharge += alloc.companyFeeShare
                    opt.customerCourierCharge += alloc.customerFeeShare
                }
            }
        }

        return map.values
            .map { opt ->
                val sourceLabel = when {
                    opt.profitSources.isEmpty() -> ""
                    opt.profitSources.size == 1 -> opt.profitSources.first().label
                    else -> ProfitSource.MIXED.label
                }
                ReportItemOption(
                    key = opt.key,
                    itemName = opt.itemName,
                    unit = opt.unit,
                    ordersCount = opt.orderIds.size,
                    batchesCount = opt.batchIds.size,
                    totalOrderedQty = maxOf(opt.orderedQty, opt.linkedTargetProdQty) + opt.standaloneTargetProdQty,
                    totalProducedQty = opt.producedQty,
                    totalDeliveredQty = opt.deliveredQty,
                    totalBilledAmount = opt.billedAmount,
                    estCollectedAmount = opt.estCollectedAmount,
                    companyCourierCharge = opt.companyCourierCharge,
                    customerCourierCharge = opt.customerCourierCharge,
                    customersCount = opt.customerKeys.size,
                    brandTypes = opt.brandTypes.sorted(),
                    sizes = opt.sizes.sorted(),
                    totalCostAmount = opt.costAmount,
                    totalSubtotalAmount = opt.subtotalAmount,
                    percentBasedGrossProfit = opt.percentBasedGrossProfit,
                    resolvedGrossProfitAmount = opt.resolvedGrossProfit,
                    appliedProfitSourceLabel = sourceLabel
                )
            }
            .sortedWith(
                compareByDescending<ReportItemOption> { it.totalBilledAmount }
                    .thenByDescending { it.totalOrderedQty }
                    .thenBy { it.itemName.lowercase() }
            )
    }

    fun collectCustomerOptions(
        allCustomers: List<CustomerProfile>,
        allOrders: List<CustomerOrder>,
        allProductions: List<ProductionBatch>,
        allDeliveries: List<DeliveryRecord>
    ): List<ReportCustomerOption> {
        data class MutableOpt(
            val key: String,
            var name: String,
            var phone: String,
            var businessType: String,
            var address: String,
            var ordersCount: Int = 0,
            var totalAmount: Double = 0.0,
            var dueAmount: Double = 0.0
        )

        val map = linkedMapOf<String, MutableOpt>()

        allCustomers.forEach { c ->
            val key = CustomerIdentityUtils.normalizeKey(c.name, c.phone)
            if (key.isNotBlank()) {
                val existing = map[key]
                if (existing == null) {
                    map[key] = MutableOpt(
                        key = key,
                        name = c.name.trim().ifBlank { "Unnamed Customer" },
                        phone = c.phone.trim(),
                        businessType = c.businessType.trim(),
                        address = c.address.trim()
                    )
                } else {
                    if (existing.businessType.isBlank() && c.businessType.isNotBlank()) existing.businessType = c.businessType.trim()
                    if (existing.address.isBlank() && c.address.isNotBlank()) existing.address = c.address.trim()
                    if (existing.phone.isBlank() && c.phone.isNotBlank()) existing.phone = c.phone.trim()
                }
            }
        }

        val cancelledOrderIds = allOrders
            .filter { it.orderStatus == OrderStatus.CANCELLED }
            .map { it.id }
            .toSet()

        allOrders.filter { it.orderStatus != OrderStatus.CANCELLED }.forEach { o ->
            val key = CustomerIdentityUtils.normalizeKey(o.customerName, o.customerPhone)
            if (key.isNotBlank()) {
                val opt = map.getOrPut(key) {
                    MutableOpt(
                        key = key,
                        name = o.customerName.trim().ifBlank { "Unnamed Customer" },
                        phone = o.customerPhone.trim(),
                        businessType = "",
                        address = o.deliveryAddress.trim()
                    )
                }
                if (opt.name == "Unnamed Customer" && o.customerName.isNotBlank()) opt.name = o.customerName.trim()
                if (opt.phone.isBlank() && o.customerPhone.isNotBlank()) opt.phone = o.customerPhone.trim()
                if (opt.address.isBlank() && o.deliveryAddress.isNotBlank()) opt.address = o.deliveryAddress.trim()
                opt.ordersCount += 1
            }
        }

        allProductions.forEach { b ->
            val key = CustomerIdentityUtils.normalizeKey(b.customerName, b.customerPhone)
            if (key.isNotBlank()) {
                map.getOrPut(key) {
                    MutableOpt(
                        key = key,
                        name = b.customerName.trim().ifBlank { "Customer" },
                        phone = b.customerPhone.trim(),
                        businessType = "",
                        address = b.deliveryAddress.trim()
                    )
                }
            }
        }

        allDeliveries
            .filter { it.orderId !in cancelledOrderIds }
            .forEach { d ->
                val key = CustomerIdentityUtils.normalizeKey(d.customerName, d.customerPhone)
                if (key.isNotBlank()) {
                    val opt = map.getOrPut(key) {
                        MutableOpt(
                            key = key,
                            name = d.customerName.trim().ifBlank { "Customer" },
                            phone = d.customerPhone.trim(),
                            businessType = "",
                            address = d.deliveryAddress.trim()
                        )
                    }
                    opt.totalAmount += d.effectiveDeliveryAmount
                    opt.dueAmount += d.effectiveReceivableDue
                }
            }

        return map.values
            .map {
                ReportCustomerOption(
                    key = it.key,
                    name = it.name,
                    phone = it.phone,
                    businessType = it.businessType,
                    address = it.address,
                    ordersCount = it.ordersCount,
                    totalAmount = it.totalAmount,
                    dueAmount = it.dueAmount
                )
            }
            .sortedWith(
                compareByDescending<ReportCustomerOption> { it.dueAmount }
                    .thenByDescending { it.ordersCount }
                    .thenBy { it.name.lowercase() }
            )
    }

    private fun buildItemRunStepsText(
        batch: ProductionBatch?,
        itemName: String,
        targetQty: Double,
        producedQty: Double,
        unit: String,
        highlightDateKey: String? = null
    ): String {
        val normItem = itemName.trim()
        val matchedRuns = batch?.productionRuns
            ?.filter {
                it.qty > 0.0 && (
                    it.itemName.trim().equals(normItem, ignoreCase = true) ||
                        batch.items.size <= 1
                    )
            }
            .orEmpty()
            .sortedBy { DateKeyUtils.normalizeDateKey(it.runDate) ?: it.runDate }

        return buildString {
            if (highlightDateKey != null && batch != null) {
                val onDateQty = if (batch.items.size <= 1 && matchedRuns.isEmpty()) {
                    batch.producedQtyOnDate(highlightDateKey)
                } else {
                    batch.producedQtyForItemOnDate(itemName, highlightDateKey).let { q ->
                        if (q > 0.0 || batch.items.size > 1) q else batch.producedQtyOnDate(highlightDateKey)
                    }
                }
                append("Today (${DateKeyUtils.formatDisplay(highlightDateKey)}): ${DateKeyUtils.formatQty(onDateQty)} $unit\n")
            }
            append("Total: ${DateKeyUtils.formatQty(producedQty)}/${DateKeyUtils.formatQty(targetQty)} $unit")
            matchedRuns.forEachIndexed { idx, run ->
                append("\n• Run #${idx + 1} (${DateKeyUtils.formatDisplay(run.runDate)}): +${DateKeyUtils.formatQty(run.qty)} $unit")
            }
        }
    }

    private fun buildItemDeliveryStepsText(
        delivs: List<DeliveryRecord>,
        itemName: String,
        itemCount: Int,
        targetQty: Double,
        deliveredQty: Double,
        unit: String,
        includeMediaForSingle: Boolean = false
    ): String {
        val normItem = itemName.trim()
        val sorted = delivs.sortedWith(
            compareBy<DeliveryRecord> { it.dispatchNumber }
                .thenBy { it.dateKey }
                .thenBy { it.id }
        )
        val stepList = sorted.mapNotNull { d ->
            val itemSum = d.items
                .filter { it.itemName.trim().equals(normItem, ignoreCase = true) }
                .sumOf { it.qty }
            val q = when {
                itemSum > 0.0 -> itemSum
                d.items.isEmpty() && itemCount <= 1 && d.totalDispatchedQty > 0.0 -> d.totalDispatchedQty
                d.items.isEmpty() && itemCount <= 1 && deliveredQty > 0.0 && sorted.size == 1 -> deliveredQty
                else -> 0.0
            }
            if (q > 0.0 || sorted.size == 1) (d to q) else null
        }

        val totalDeliv = maxOf(deliveredQty, stepList.sumOf { it.second })
        val remainingDue = (targetQty - totalDeliv).coerceAtLeast(0.0)
        if (sorted.isEmpty()) {
            return "Not Sent\nOrder Due: ${DateKeyUtils.formatQty(remainingDue)} $unit"
        }

        return buildString {
            append("Deliv: ${DateKeyUtils.formatQty(totalDeliv)} $unit • Due: ${DateKeyUtils.formatQty(remainingDue)} $unit")
            var runningDelivered = 0.0
            stepList.forEach { (d, q) ->
                runningDelivered += q
                val stepDue = (targetQty - runningDelivered).coerceAtLeast(0.0)
                val qtyStr = if (q > 0.0) "${DateKeyUtils.formatQty(q)} $unit" else d.deliveryStatus.label
                append("\n• #${d.dispatchNumber} (${DateKeyUtils.formatDisplay(d.dateKey)}): $qtyStr → Due ${DateKeyUtils.formatQty(stepDue)} [${d.deliveryStatus.label}]")
                val stepMeta = buildList {
                    if (d.hasCourierDetails || d.conditionEnabled || d.deliveryFee > 0.0) {
                        add(d.courierName.ifBlank { if (d.mediaType == DeliveryMedia.RIDER) "Rider" else "Courier" })
                        d.courierBranch.trim().takeIf { it.isNotBlank() }?.let { add("Branch: $it") }
                        d.courierSlipNo.trim().takeIf { it.isNotBlank() }?.let { add("Challan/Inv: $it") }
                        d.companyChallanNo.trim().takeIf { it.isNotBlank() }?.let { add("Co. Challan: $it") }
                        if (d.deliveryFee > 0.0) {
                            add("Fee: ${DateKeyUtils.formatCurrency(d.deliveryFee)} (${d.chargePayer.shortLabel})")
                        }
                        if (d.conditionEnabled) {
                            val condAmt = if (d.conditionAmount > 0.0) d.conditionAmount else d.codAmount
                            val condState = if (d.conditionReceived) {
                                val rDate = d.conditionReceivedDate.trim()
                                if (rDate.isNotBlank()) "Received: ${DateKeyUtils.formatDisplay(rDate)} ($rDate)" else "Money Received"
                            } else {
                                "Condition Pending"
                            }
                            add("Cond: ${DateKeyUtils.formatCurrency(condAmt)} [$condState]")
                        }
                    } else {
                        if (includeMediaForSingle && sorted.size == 1) {
                            val drv = d.driverName.ifBlank { "Rider" }
                            add(if (d.vehicleNote.isNotBlank()) "$drv (${d.vehicleNote})" else drv)
                        }
                        d.companyChallanNo.trim().takeIf { it.isNotBlank() }?.let { add("Co. Challan: $it") }
                    }
                }.joinToString(" • ")
                if (stepMeta.isNotBlank()) {
                    append("\n  ↳ $stepMeta")
                }
            }
        }
    }

    private fun matchesDeliveryQuery(d: DeliveryRecord, query: String): Boolean {
        if (query.isEmpty()) return true
        return d.courierName.lowercase().contains(query) ||
            d.courierBranch.lowercase().contains(query) ||
            d.courierSlipNo.lowercase().contains(query) ||
            d.companyChallanNo.lowercase().contains(query) ||
            d.driverName.lowercase().contains(query) ||
            d.conditionReceivedDate.lowercase().contains(query) ||
            (d.conditionEnabled && "condition".contains(query)) ||
            (d.conditionEnabled && d.conditionReceived && "received".contains(query))
    }

    fun build(
        mode: ReportMode,
        selectedDateKey: String,
        startDateKey: String,
        endDateKey: String,
        filterQuery: String,
        allOrders: List<CustomerOrder>,
        allProductions: List<ProductionBatch>,
        allDeliveries: List<DeliveryRecord>,
        showAllDates: Boolean = false,
        selectedCustomerKey: String? = null,
        selectedCustomerOption: ReportCustomerOption? = null,
        customerUseDateRange: Boolean = false,
        selectedItemKey: String? = null,
        selectedItemOption: ReportItemOption? = null,
        itemUseDateRange: Boolean = false,
        allExpenses: List<DailyExpense> = emptyList(),
        allCustomers: List<CustomerProfile> = emptyList(),
        savedItems: List<SavedItem> = emptyList(),
        allRegularPrices: List<RegularPriceItem> = emptyList(),
        customerItemPresets: List<CustomerItemPreset> = emptyList(),
        profitSettings: ProfitSettings = ProfitSettings()
    ): ReportDocument {
        val generatedAt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val cleanQuery = filterQuery.trim().lowercase()
        val cleanCustomerKey = selectedCustomerKey?.trim()?.takeIf { it.isNotBlank() }
        val cleanItemKey = selectedItemKey?.trim()?.takeIf { it.isNotBlank() }
        val profitLookupIndex = OrderProfitResolver.LookupIndex(
            allCustomers = allCustomers,
            savedItems = savedItems,
            regularPrices = allRegularPrices,
            customerItemPresets = customerItemPresets,
            profitSettings = profitSettings
        )

        val (custOrders, custProds, custDelivs) = if (cleanCustomerKey == null) {
            Triple(allOrders, allProductions, allDeliveries)
        } else {
            val matchedOrders = allOrders.filter {
                CustomerIdentityUtils.normalizeKey(it.customerName, it.customerPhone) == cleanCustomerKey
            }
            val matchedOrderIds = matchedOrders.map { it.id }.toSet()
            val matchedProds = allProductions.filter { batch ->
                val batchKey = CustomerIdentityUtils.normalizeKey(batch.customerName, batch.customerPhone)
                batchKey == cleanCustomerKey || (batch.orderId.isNotBlank() && batch.orderId in matchedOrderIds)
            }
            val matchedProdIds = matchedProds.map { it.id }.toSet()
            val matchedDelivs = allDeliveries.filter { deliv ->
                val delivKey = CustomerIdentityUtils.normalizeKey(deliv.customerName, deliv.customerPhone)
                delivKey == cleanCustomerKey ||
                    (deliv.orderId.isNotBlank() && deliv.orderId in matchedOrderIds) ||
                    (deliv.productionId.isNotBlank() && deliv.productionId in matchedProdIds)
            }
            Triple(matchedOrders, matchedProds, matchedDelivs)
        }

        val (scopedOrders, scopedProds, scopedDelivs) = if (cleanItemKey == null) {
            Triple(custOrders, custProds, custDelivs)
        } else {
            val matchedOrders = custOrders.filter { order ->
                order.effectiveItems.any { normalizeItemKey(it.itemName, it.unit) == cleanItemKey }
            }
            val matchedOrderIds = matchedOrders.map { it.id }.toSet()
            val matchedProds = custProds.filter { batch ->
                (batch.orderId.isNotBlank() && batch.orderId in matchedOrderIds) ||
                    (batch.items.isNotEmpty() && batch.items.any { normalizeItemKey(it.itemName, it.unit) == cleanItemKey }) ||
                    (batch.items.isEmpty() && normalizeItemKey(batch.productName, batch.unit) == cleanItemKey)
            }
            val matchedProdIds = matchedProds.map { it.id }.toSet()
            val matchedDelivs = custDelivs.filter { deliv ->
                deliv.items.any { normalizeItemKey(it.itemName, it.unit) == cleanItemKey } ||
                    (deliv.orderId.isNotBlank() && deliv.orderId in matchedOrderIds) ||
                    (deliv.productionId.isNotBlank() && deliv.productionId in matchedProdIds)
            }
            Triple(matchedOrders, matchedProds, matchedDelivs)
        }

        val scopedExpenses = if (cleanCustomerKey == null && cleanItemKey == null) {
            allExpenses
        } else {
            emptyList()
        }

        val doc = when (mode) {
            ReportMode.DAILY_WISE -> buildDailyWise(
                dateKey = selectedDateKey,
                showAllDates = showAllDates,
                generatedAt = generatedAt,
                stamp = stamp,
                filterQuery = cleanQuery,
                allOrders = scopedOrders,
                allProductions = scopedProds,
                allDeliveries = scopedDelivs,
                allExpenses = scopedExpenses,
                profitLookupIndex = profitLookupIndex
            )

            ReportMode.DATE_WISE -> buildDateWise(
                rawStart = startDateKey,
                rawEnd = endDateKey,
                generatedAt = generatedAt,
                stamp = stamp,
                allOrders = scopedOrders,
                allProductions = scopedProds,
                allDeliveries = scopedDelivs,
                allExpenses = scopedExpenses,
                profitLookupIndex = profitLookupIndex
            )

            ReportMode.CUSTOMER_WISE -> if (cleanCustomerKey != null && selectedCustomerOption != null) {
                buildSingleCustomerReport(
                    customer = selectedCustomerOption,
                    useDateRange = customerUseDateRange,
                    rawStart = startDateKey,
                    rawEnd = endDateKey,
                    generatedAt = generatedAt,
                    stamp = stamp,
                    filterQuery = cleanQuery,
                    custOrders = scopedOrders,
                    custProds = scopedProds,
                    custDelivs = scopedDelivs,
                    profitLookupIndex = profitLookupIndex
                )
            } else {
                buildCustomerWise(
                    generatedAt = generatedAt,
                    stamp = stamp,
                    filterQuery = cleanQuery,
                    allOrders = scopedOrders,
                    allProductions = scopedProds,
                    allDeliveries = scopedDelivs,
                    profitLookupIndex = profitLookupIndex
                )
            }

            ReportMode.PRODUCT_WISE -> if (cleanItemKey != null && selectedItemOption != null) {
                buildSingleItemReport(
                    item = selectedItemOption,
                    useDateRange = itemUseDateRange,
                    rawStart = startDateKey,
                    rawEnd = endDateKey,
                    generatedAt = generatedAt,
                    stamp = stamp,
                    filterQuery = cleanQuery,
                    itemOrders = scopedOrders,
                    itemProds = scopedProds,
                    itemDelivs = scopedDelivs,
                    profitLookupIndex = profitLookupIndex
                )
            } else {
                buildProductWise(
                    generatedAt = generatedAt,
                    stamp = stamp,
                    filterQuery = cleanQuery,
                    allOrders = scopedOrders,
                    allProductions = scopedProds,
                    allDeliveries = scopedDelivs,
                    profitLookupIndex = profitLookupIndex
                )
            }
        }

        var updatedDoc = doc
        if (cleanCustomerKey != null && selectedCustomerOption != null && mode != ReportMode.CUSTOMER_WISE) {
            val safeFilePart = selectedCustomerOption.name
                .replace(Regex("[^a-zA-Z0-9]+"), "_")
                .trim('_')
                .ifBlank { "Client" }
                .take(24)
            updatedDoc = updatedDoc.copy(
                title = "${selectedCustomerOption.name} • ${updatedDoc.title}",
                scopeLabel = "Customer: ${selectedCustomerOption.name} • ${updatedDoc.scopeLabel}",
                textSummary = "Customer: ${selectedCustomerOption.name}" +
                    (if (selectedCustomerOption.phone.isNotBlank()) " (${selectedCustomerOption.phone})" else "") +
                    "\n" + updatedDoc.textSummary,
                fileBaseName = "${updatedDoc.fileBaseName}_$safeFilePart"
            )
        }
        if (cleanItemKey != null && selectedItemOption != null && mode != ReportMode.PRODUCT_WISE) {
            val safeItemPart = selectedItemOption.itemName
                .replace(Regex("[^a-zA-Z0-9]+"), "_")
                .trim('_')
                .ifBlank { "Item" }
                .take(24)
            updatedDoc = updatedDoc.copy(
                title = "${selectedItemOption.itemName} • ${updatedDoc.title}",
                scopeLabel = "Item: ${selectedItemOption.itemName} (${selectedItemOption.unit}) • ${updatedDoc.scopeLabel}",
                textSummary = "Item: ${selectedItemOption.itemName} (${selectedItemOption.unit})\n" + updatedDoc.textSummary,
                fileBaseName = "${updatedDoc.fileBaseName}_$safeItemPart"
            )
        }

        return updatedDoc
    }

    private data class ConsolidatedCustomerMetrics(
        val row: ReportTableRow,
        val itemsCount: Int,
        val totalTargetQty: Double,
        val totalProducedQty: Double,
        val totalDeliveredQty: Double,
        val totalBilled: Double,
        val totalPaid: Double,
        val totalDue: Double,
        val ownCourierCharge: Double,
        val customerCourierCharge: Double,
        val deliveredDispatchCount: Int,
        val totalDispatchCount: Int,
        val totalSubtotal: Double = 0.0,
        val totalCost: Double = 0.0,
        val grossProfit: Double = 0.0,
        val netProfit: Double = 0.0,
        val percentBasedGrossProfit: Double = 0.0,
        val hasProfitBasis: Boolean = false,
        val totalOrderAmount: Double = 0.0
    )

    private fun buildConsolidatedCustomerRow(
        customerName: String,
        customerPhone: String,
        customerBusinessType: String = "",
        orders: List<CustomerOrder>,
        standaloneBatches: List<ProductionBatch>,
        batchesByOrderId: Map<String, ProductionBatch>,
        delivsById: Map<String, DeliveryRecord>,
        delivsByOrderId: Map<String, List<DeliveryRecord>>,
        delivsByProdId: Map<String, List<DeliveryRecord>>,
        highlightDateKey: String? = null,
        itemFilterQuery: String = "",
        profitLookupIndex: OrderProfitResolver.LookupIndex = OrderProfitResolver.LookupIndex()
    ): ConsolidatedCustomerMetrics {
        fun resolveDelivs(batch: ProductionBatch?, orderId: String): List<DeliveryRecord> {
            val fromIds = batch?.effectiveDeliveryIds?.mapNotNull { delivsById[it] }.orEmpty()
            val fromProd = batch?.let { delivsByProdId[it.id] }.orEmpty()
            val fromOrder = orderId.takeIf { it.isNotBlank() }?.let { delivsByOrderId[it] }.orEmpty()
            return (fromIds + fromProd + fromOrder).distinctBy { it.id }
        }

        data class ItemEntry(
            val itemName: String,
            val orderTag: String?,
            val metaTag: String,
            val qty: Double,
            val unit: String,
            val unitPrice: Double,
            val lineTotal: Double,
            val producedQty: Double,
            val deliveredQty: Double,
            val prodSteps: String,
            val delivSteps: String,
            val isUrgent: Boolean
        )

        val entries = mutableListOf<ItemEntry>()
        val vatTaxNotes = mutableListOf<String>()
        val customerDelivs = mutableMapOf<String, DeliveryRecord>()

        var totalTargetQty = 0.0
        var totalProducedQty = 0.0
        var totalDeliveredQty = 0.0
        var totalOrderAmount = 0.0
        var totalOrderPaid = 0.0
        var totalSubtotal = 0.0
        var totalCost = 0.0
        var totalGrossProfit = 0.0
        var totalPercentGrossProfit = 0.0
        var hasAnyProfitBasis = false
        var totalVatTax = 0.0
        var anyUrgent = false
        var allDelivsDone = true

        val sortedOrders = orders.sortedWith(
            compareByDescending<CustomerOrder> { it.dateKey }.thenByDescending { it.createdAt }
        )

        sortedOrders.forEach { order ->
            val batch = batchesByOrderId[order.id]
            val delivs = resolveDelivs(batch, order.id)
            delivs.forEach { customerDelivs[it.id] = it }
            val orderProfitRes = OrderProfitResolver.resolveOrderWithIndex(order, profitLookupIndex)

            val delivDoneForOrder = delivs.isNotEmpty() &&
                delivs.all { it.deliveryStatus == DeliveryStatus.DELIVERED } &&
                (batch == null || batch.deliveredQty <= 0.0 || batch.deliveredQty >= batch.targetQty - 0.001)
            if (!delivDoneForOrder) allDelivsDone = false
            if (order.urgentDelivery) anyUrgent = true

            val orderFlags = buildList {
                if (sortedOrders.size > 1 || (highlightDateKey != null && order.dateKey != highlightDateKey)) {
                    add(DateKeyUtils.formatDisplay(order.dateKey))
                }
                if (order.urgentDelivery) add("URGENT")
                if (order.deliveryWithinDays > 0) add("Within ${order.deliveryWithinDays}d")
                if (order.estimatedDeliveryDate.isNotBlank()) add("Est: ${order.estimatedDeliveryDate}")
            }
            val orderTag = if (orderFlags.isNotEmpty()) "[${orderFlags.joinToString(" • ")}]" else null

            val orderItems = order.effectiveItems
            val orderLineSum = orderItems.filter { !it.gift }.sumOf {
                if (it.lineTotal > 0.0) it.lineTotal else it.quantity * it.unitPrice
            }.takeIf { it > 0.0 } ?: order.totalAmount
            val nonGiftOrderCount = orderItems.count { !it.gift }.coerceAtLeast(1)

            if (orderItems.isEmpty()) {
                val prodQty = batch?.producedQty ?: 0.0
                val delivQty = batch?.deliveredQty ?: 0.0
                val prodSteps = buildItemRunStepsText(
                    batch = batch,
                    itemName = order.itemName,
                    targetQty = order.quantity,
                    producedQty = prodQty,
                    unit = order.unit,
                    highlightDateKey = highlightDateKey
                )
                val delivSteps = buildItemDeliveryStepsText(
                    delivs = delivs,
                    itemName = order.itemName,
                    itemCount = 1,
                    targetQty = order.quantity,
                    deliveredQty = delivQty,
                    unit = order.unit,
                    includeMediaForSingle = true
                )
                val matchesFilter = itemFilterQuery.isEmpty() ||
                    order.itemName.lowercase().contains(itemFilterQuery) ||
                    order.dateKey.contains(itemFilterQuery) ||
                    order.lastPaymentMethod.lowercase().contains(itemFilterQuery) ||
                    order.lastCollectedBy.lowercase().contains(itemFilterQuery) ||
                    order.paymentHistory.any { it.collectedBy.lowercase().contains(itemFilterQuery) } ||
                    delivSteps.lowercase().contains(itemFilterQuery)
                if (matchesFilter) {
                    totalTargetQty += order.quantity
                    totalProducedQty += prodQty
                    totalDeliveredQty += delivQty
                    totalOrderAmount += order.totalAmount
                    totalSubtotal += order.effectiveSubtotalAmount
                    totalCost += orderProfitRes.explicitCostAmount
                    totalGrossProfit += orderProfitRes.grossProfitAmount
                    totalPercentGrossProfit += orderProfitRes.percentBasedGrossProfit
                    if (orderProfitRes.hasProfitBasis) hasAnyProfitBasis = true
                    totalVatTax += (order.vatAmount + order.taxAmount)
                    totalOrderPaid += order.effectivePaidAmount
                    entries.add(
                        ItemEntry(
                            itemName = order.itemName.ifBlank { "Order Item" },
                            orderTag = orderTag,
                            metaTag = "",
                            qty = order.quantity,
                            unit = order.unit,
                            unitPrice = if (order.quantity > 0.0) order.totalAmount / order.quantity else 0.0,
                            lineTotal = order.totalAmount,
                            producedQty = prodQty,
                            deliveredQty = delivQty,
                            prodSteps = prodSteps,
                            delivSteps = delivSteps,
                            isUrgent = order.urgentDelivery
                        )
                    )
                }
            } else {
                var matchedOrderLineCount = 0
                orderItems.forEachIndexed { idx, line ->
                    val matchedProdLine = batch?.items?.let { pItems ->
                        pItems.firstOrNull {
                            it.itemName.trim().equals(line.itemName.trim(), ignoreCase = true)
                        } ?: pItems.getOrNull(idx)
                    }
                    val itemProd = when {
                        matchedProdLine != null -> matchedProdLine.producedQty
                        orderItems.size == 1 && batch != null -> batch.producedQty
                        else -> 0.0
                    }
                    val itemDeliv = when {
                        matchedProdLine != null && matchedProdLine.deliveredQty > 0.0 -> matchedProdLine.deliveredQty
                        orderItems.size == 1 && batch != null && batch.deliveredQty > 0.0 -> batch.deliveredQty
                        else -> 0.0
                    }
                    val prodSteps = buildItemRunStepsText(
                        batch = batch,
                        itemName = line.itemName,
                        targetQty = line.quantity,
                        producedQty = itemProd,
                        unit = line.unit,
                        highlightDateKey = highlightDateKey
                    )
                    val delivSteps = buildItemDeliveryStepsText(
                        delivs = delivs,
                        itemName = line.itemName,
                        itemCount = orderItems.size,
                        targetQty = line.quantity,
                        deliveredQty = itemDeliv,
                        unit = line.unit,
                        includeMediaForSingle = true
                    )
                    val matchesFilter = itemFilterQuery.isEmpty() ||
                        line.itemName.lowercase().contains(itemFilterQuery) ||
                        line.itemSize.lowercase().contains(itemFilterQuery) ||
                        line.brandType.lowercase().contains(itemFilterQuery) ||
                        order.dateKey.contains(itemFilterQuery) ||
                        order.lastPaymentMethod.lowercase().contains(itemFilterQuery) ||
                        order.lastCollectedBy.lowercase().contains(itemFilterQuery) ||
                        (order.urgentDelivery && "urgent".contains(itemFilterQuery)) ||
                        order.paymentHistory.any { it.collectedBy.lowercase().contains(itemFilterQuery) } ||
                        delivSteps.lowercase().contains(itemFilterQuery)
                    if (!matchesFilter) return@forEachIndexed

                    matchedOrderLineCount++
                    val lineAmt = if (line.gift) 0.0 else if (line.lineTotal > 0.0) line.lineTotal else line.quantity * line.unitPrice
                    val ratio = when {
                        line.gift -> 0.0
                        orderLineSum > 0.0 -> (lineAmt / orderLineSum).coerceIn(0.0, 1.0)
                        else -> 1.0 / nonGiftOrderCount
                    }
                    val itemTotal = if (line.gift) 0.0 else if (order.totalAmount > 0.0) order.totalAmount * ratio else lineAmt
                    val itemSub = if (line.gift) 0.0 else order.effectiveSubtotalAmount * ratio
                    val lineProfitRes = orderProfitRes.lines.getOrNull(idx)
                    val itemCost = lineProfitRes?.explicitCostAmount
                        ?: if (line.costTotal > 0.0) line.costTotal else order.effectiveCostAmount * ratio
                    val itemGross = lineProfitRes?.grossProfitAmount ?: 0.0
                    val itemPctGross = if (
                        lineProfitRes != null &&
                        lineProfitRes.source != ProfitSource.NONE &&
                        lineProfitRes.source != ProfitSource.LINE_COST &&
                        lineProfitRes.source != ProfitSource.ORDER_COST
                    ) {
                        itemGross
                    } else 0.0
                    val itemVatTax = if (line.gift) 0.0 else (order.vatAmount + order.taxAmount) * ratio
                    val itemPaid = if (line.gift) 0.0 else order.effectivePaidAmount * ratio

                    totalTargetQty += line.quantity
                    totalProducedQty += itemProd
                    totalDeliveredQty += itemDeliv
                    totalOrderAmount += itemTotal
                    totalSubtotal += itemSub
                    totalCost += itemCost
                    totalGrossProfit += itemGross
                    totalPercentGrossProfit += itemPctGross
                    if (lineProfitRes != null && lineProfitRes.source != ProfitSource.NONE) {
                        hasAnyProfitBasis = true
                    }
                    totalVatTax += itemVatTax
                    totalOrderPaid += itemPaid

                    val metaParts = listOfNotNull(
                        line.itemSize.takeIf { it.isNotBlank() },
                        line.brandType.takeIf { it.isNotBlank() },
                        "GIFT • Free".takeIf { line.gift }
                    )
                    val metaTag = if (metaParts.isNotEmpty()) " [${metaParts.joinToString(" • ")}]" else ""
                    entries.add(
                        ItemEntry(
                            itemName = line.itemName.ifBlank { "Item" },
                            orderTag = if (matchedOrderLineCount == 1) orderTag else null,
                            metaTag = metaTag,
                            qty = line.quantity,
                            unit = line.unit,
                            unitPrice = if (line.gift) 0.0 else line.unitPrice,
                            lineTotal = lineAmt,
                            producedQty = itemProd,
                            deliveredQty = itemDeliv,
                            prodSteps = prodSteps,
                            delivSteps = delivSteps,
                            isUrgent = order.urgentDelivery
                        )
                    )
                }

                if (matchedOrderLineCount > 0 && order.hasVatOrTax) {
                    val vtParts = buildList {
                        add("Sub ${DateKeyUtils.formatCurrency(order.effectiveSubtotalAmount)}")
                        if (order.vatAmount > 0.0) {
                            val pct = if (order.vatPercent > 0.0) " ${DateKeyUtils.formatQty(order.vatPercent)}%" else ""
                            add("VAT$pct ${DateKeyUtils.formatCurrency(order.vatAmount)}")
                        }
                        if (order.taxAmount > 0.0) {
                            val pct = if (order.taxPercent > 0.0) " ${DateKeyUtils.formatQty(order.taxPercent)}%" else ""
                            add("Tax$pct ${DateKeyUtils.formatCurrency(order.taxAmount)}")
                        }
                    }.joinToString(" + ")
                    val datePrefix = if (sortedOrders.size > 1) "${DateKeyUtils.formatDisplay(order.dateKey)}: " else ""
                    vatTaxNotes.add("$datePrefix$vtParts = ${DateKeyUtils.formatCurrency(order.totalAmount)}")
                }
            }
        }

        // Standalone production batches (not linked to an order)
        standaloneBatches.sortedByDescending { it.dateKey }.forEach { batch ->
            val batchDelivs = resolveDelivs(batch, batch.orderId)
            batchDelivs.forEach { customerDelivs[it.id] = it }
            val delivDone = batchDelivs.isNotEmpty() &&
                batchDelivs.all { it.deliveryStatus == DeliveryStatus.DELIVERED } &&
                (batch.deliveredQty <= 0.0 || batch.deliveredQty >= batch.targetQty - 0.001)
            if (!delivDone) allDelivsDone = false
            val batchTag = "[Batch • ${DateKeyUtils.formatDisplay(batch.dateKey)}]"

            if (batch.items.isNotEmpty()) {
                var addedBatchLine = false
                batch.items.forEach { pLine ->
                    val prodSteps = buildItemRunStepsText(
                        batch = batch,
                        itemName = pLine.itemName,
                        targetQty = pLine.targetQty,
                        producedQty = pLine.producedQty,
                        unit = pLine.unit,
                        highlightDateKey = highlightDateKey
                    )
                    val delivSteps = buildItemDeliveryStepsText(
                        delivs = batchDelivs,
                        itemName = pLine.itemName,
                        itemCount = batch.items.size,
                        targetQty = pLine.targetQty,
                        deliveredQty = pLine.deliveredQty,
                        unit = pLine.unit,
                        includeMediaForSingle = true
                    )
                    val matchesFilter = itemFilterQuery.isEmpty() ||
                        pLine.itemName.lowercase().contains(itemFilterQuery) ||
                        pLine.brandType.lowercase().contains(itemFilterQuery) ||
                        batch.dateKey.contains(itemFilterQuery) ||
                        delivSteps.lowercase().contains(itemFilterQuery)
                    if (!matchesFilter) return@forEach

                    val amt = if (pLine.gift) 0.0 else pLine.targetQty * pLine.unitPrice
                    totalTargetQty += pLine.targetQty
                    totalProducedQty += pLine.producedQty
                    totalDeliveredQty += pLine.deliveredQty
                    totalSubtotal += amt

                    val metaParts = listOfNotNull(
                        pLine.itemSize.takeIf { it.isNotBlank() },
                        pLine.brandType.takeIf { it.isNotBlank() },
                        "GIFT • Free".takeIf { pLine.gift }
                    )
                    val metaTag = if (metaParts.isNotEmpty()) " [${metaParts.joinToString(" • ")}]" else ""
                    entries.add(
                        ItemEntry(
                            itemName = pLine.itemName.ifBlank { "Batch Item" },
                            orderTag = if (!addedBatchLine) batchTag else null,
                            metaTag = metaTag,
                            qty = pLine.targetQty,
                            unit = pLine.unit,
                            unitPrice = if (pLine.gift) 0.0 else pLine.unitPrice,
                            lineTotal = amt,
                            producedQty = pLine.producedQty,
                            deliveredQty = pLine.deliveredQty,
                            prodSteps = prodSteps,
                            delivSteps = delivSteps,
                            isUrgent = batch.urgentDelivery
                        )
                    )
                    addedBatchLine = true
                }
            } else {
                val prodSteps = buildItemRunStepsText(
                    batch = batch,
                    itemName = batch.productName,
                    targetQty = batch.targetQty,
                    producedQty = batch.producedQty,
                    unit = batch.unit,
                    highlightDateKey = highlightDateKey
                )
                val delivSteps = buildItemDeliveryStepsText(
                    delivs = batchDelivs,
                    itemName = batch.productName,
                    itemCount = 1,
                    targetQty = batch.targetQty,
                    deliveredQty = batch.deliveredQty,
                    unit = batch.unit,
                    includeMediaForSingle = true
                )
                val matchesFilter = itemFilterQuery.isEmpty() ||
                    batch.productName.lowercase().contains(itemFilterQuery) ||
                    batch.dateKey.contains(itemFilterQuery) ||
                    delivSteps.lowercase().contains(itemFilterQuery)
                if (matchesFilter) {
                    val amt = (batch.targetQty * batch.unitPrice).takeIf { it > 0.0 } ?: batch.codAmount
                    totalTargetQty += batch.targetQty
                    totalProducedQty += batch.producedQty
                    totalDeliveredQty += batch.deliveredQty
                    totalSubtotal += amt
                    entries.add(
                        ItemEntry(
                            itemName = batch.productName.ifBlank { "Stock Batch" },
                            orderTag = batchTag,
                            metaTag = "",
                            qty = batch.targetQty,
                            unit = batch.unit,
                            unitPrice = batch.unitPrice,
                            lineTotal = amt,
                            producedQty = batch.producedQty,
                            deliveredQty = batch.deliveredQty,
                            prodSteps = prodSteps,
                            delivSteps = delivSteps,
                            isUrgent = batch.urgentDelivery
                        )
                    )
                }
            }
        }

        val custDelivList = customerDelivs.values.toList()
        val totalBilled = custDelivList.sumOf { it.effectiveDeliveryAmount }
        val totalDue = custDelivList.sumOf { it.effectiveReceivableDue }
        val delivCollectedTotal = custDelivList.sumOf { d ->
            val condAmt = if (d.effectivePaidAmount <= 0.009 &&
                d.paymentTermType == DeliveryPaymentTerm.COD &&
                d.conditionEnabled &&
                d.conditionReceived
            ) {
                if (d.conditionAmount > 0.0) d.conditionAmount else d.codAmount
            } else 0.0
            d.effectivePaidAmount + condAmt
        }
        val totalPaid = totalOrderPaid + (delivCollectedTotal - totalOrderPaid).coerceAtLeast(0.0)
        val ownCourier = custDelivList.sumOf { it.companyCourierCharge }
        val custCourier = custDelivList.sumOf { it.customerCourierCharge }
        val deliveredDispCount = custDelivList.count { it.deliveryStatus == DeliveryStatus.DELIVERED }
        val qtyDue = (totalTargetQty - totalDeliveredQty).coerceAtLeast(0.0)
        val grossProfit = totalGrossProfit
        val netProfit = grossProfit - ownCourier

        val customerCell = buildString {
            append(customerName.ifBlank { "Unnamed Customer" })
            if (customerPhone.isNotBlank()) append("\n$customerPhone")
            if (customerBusinessType.isNotBlank()) append("\n$customerBusinessType")
            val counts = buildList {
                if (orders.isNotEmpty()) add("${orders.size} ord")
                add("${entries.size} item(s)")
                if (standaloneBatches.isNotEmpty()) add("${standaloneBatches.size} batch")
            }.joinToString(" • ")
            append("\n$counts")
        }

        val itemsAndOrdersCell = if (entries.isEmpty()) {
            "No matching items"
        } else {
            buildString {
                entries.forEachIndexed { idx, e ->
                    if (idx > 0) append("\n")
                    if (e.orderTag != null) {
                        append(e.orderTag)
                        append("\n")
                    }
                    append("${idx + 1}. ${e.itemName}${e.metaTag}")
                    if (e.metaTag.contains("GIFT")) {
                        append("\n   ${DateKeyUtils.formatQty(e.qty)} ${e.unit} • Free Gift (৳0)")
                    } else {
                        val rateTxt = if (e.unitPrice > 0.0) " × ${DateKeyUtils.formatCurrency(e.unitPrice)}" else ""
                        val totalTxt = if (e.lineTotal > 0.0) " = ${DateKeyUtils.formatCurrency(e.lineTotal)}" else ""
                        append("\n   ${DateKeyUtils.formatQty(e.qty)} ${e.unit}$rateTxt$totalTxt")
                    }
                }
                if (vatTaxNotes.isNotEmpty()) {
                    append("\nVAT/Tax Summary:")
                    vatTaxNotes.forEach { note ->
                        append("\n• $note")
                    }
                }
            }
        }

        val qtyCell = if (entries.isEmpty()) {
            "0"
        } else {
            val unitTotals = entries.groupBy { it.unit.ifBlank { "pcs" } }
                .entries
                .joinToString(", ") { (u, list) -> "${DateKeyUtils.formatQty(list.sumOf { it.qty })} $u" }
            buildString {
                entries.forEachIndexed { idx, e ->
                    if (idx > 0) append("\n")
                    append("${idx + 1}. ${DateKeyUtils.formatQty(e.qty)} ${e.unit}")
                }
                append("\nTotal: $unitTotals")
                append("\nDeliv: ${DateKeyUtils.formatQty(totalDeliveredQty)} • Due: ${DateKeyUtils.formatQty(qtyDue)}")
            }
        }

        val billedCell = buildString {
            append(DateKeyUtils.formatCurrency(totalBilled))
            if (totalOrderAmount > 0.0) {
                append("\nOrd: ${DateKeyUtils.formatCurrency(totalOrderAmount)}")
            }
            if (totalVatTax > 0.01) {
                append("\nSub: ${DateKeyUtils.formatCurrency(totalSubtotal)}")
                append("\nVAT/Tax: ${DateKeyUtils.formatCurrency(totalVatTax)}")
            }
            if (totalCost > 0.01) {
                append("\nCost: ${DateKeyUtils.formatCurrency(totalCost)}")
            }
            if (totalCost > 0.01 || totalPercentGrossProfit > 0.009 || hasAnyProfitBasis) {
                val pctTag = if (totalPercentGrossProfit > 0.009) " (+%)" else ""
                append("\nGross$pctTag: ${DateKeyUtils.formatCurrency(grossProfit)}")
            }
            if (sortedOrders.size > 1) {
                sortedOrders.take(5).forEach { o ->
                    append("\n• Ord ${DateKeyUtils.formatDisplay(o.dateKey)}: ${DateKeyUtils.formatCurrency(o.totalAmount)}")
                }
                if (sortedOrders.size > 5) {
                    append("\n• +${sortedOrders.size - 5} more orders")
                }
            }
        }

        val paymentLines = sortedOrders.flatMap { o ->
            if (o.paymentHistory.isNotEmpty()) {
                o.paymentHistory.map { p ->
                    val chqNumPart = if (p.chequeNumber.isNotBlank()) " • Cheque #${p.chequeNumber}" else ""
                    val byPart = if (p.collectedBy.isNotBlank()) " • by ${p.collectedBy}" else ""
                    val chqPersonPart = if (p.chequePersonName.isNotBlank() &&
                        !p.chequePersonName.equals(p.collectedBy, ignoreCase = true)
                    ) {
                        " • Dep: ${p.chequePersonName}"
                    } else {
                        ""
                    }
                    val dateLabel = DateKeyUtils.formatDisplay(p.paidDate.ifBlank { o.dateKey })
                    p.paidDate to "• $dateLabel: ${DateKeyUtils.formatCurrency(p.amount)} (${p.paymentMethod}$chqNumPart$byPart$chqPersonPart)"
                }
            } else if (o.effectivePaidAmount > 0.0) {
                val pDate = o.lastPaidDate.ifBlank { o.dateKey }
                val chqNumPart = if (o.lastChequeNumber.isNotBlank()) " • Cheque #${o.lastChequeNumber}" else ""
                val byPart = if (o.lastCollectedBy.isNotBlank()) " • by ${o.lastCollectedBy}" else ""
                val chqPersonPart = if (o.lastChequePersonName.isNotBlank() &&
                    !o.lastChequePersonName.equals(o.lastCollectedBy, ignoreCase = true)
                ) {
                    " • Dep: ${o.lastChequePersonName}"
                } else {
                    ""
                }
                val method = o.lastPaymentMethod.ifBlank { "Paid" }
                listOf(pDate to "• ${DateKeyUtils.formatDisplay(pDate)}: ${DateKeyUtils.formatCurrency(o.effectivePaidAmount)} ($method$chqNumPart$byPart$chqPersonPart)")
            } else {
                emptyList()
            }
        }.sortedByDescending { it.first }.map { it.second }

        val paidCell = buildString {
            append(DateKeyUtils.formatCurrency(totalPaid))
            paymentLines.take(6).forEach { line ->
                append("\n$line")
            }
            if (paymentLines.size > 6) {
                append("\n• +${paymentLines.size - 6} more payments")
            }
        }

        val dueAndCourierCell = buildString {
            append(DateKeyUtils.formatCurrency(totalDue))
            if (ownCourier > 0.0) append("\nOwn Cour: ${DateKeyUtils.formatCurrency(ownCourier)}")
            if (custCourier > 0.0) append("\nCust Cour: ${DateKeyUtils.formatCurrency(custCourier)}")
            if (ownCourier > 0.0 || totalPaid > 0.0) {
                append("\nNet Bal: ${DateKeyUtils.formatCurrency(totalPaid - ownCourier)}")
            }
            if (totalCost > 0.01 || totalPercentGrossProfit > 0.009 || hasAnyProfitBasis) {
                append("\nProfit: ${DateKeyUtils.formatCurrency(netProfit)}")
            }
        }

        val prodDelivCell = if (entries.isEmpty()) {
            "No production or delivery records"
        } else {
            buildString {
                entries.forEachIndexed { idx, e ->
                    if (idx > 0) append("\n")
                    append("${idx + 1}. ${e.itemName}:")
                    e.prodSteps.lines().forEach { line ->
                        append("\n   Prod: $line")
                    }
                    e.delivSteps.lines().forEachIndexed { dIdx, line ->
                        append(if (dIdx == 0) "\n   Deliv: $line" else "\n   $line")
                    }
                }
            }
        }

        val hasPending = totalDue > 0.009 || qtyDue > 0.001 || !allDelivsDone || anyUrgent
        val statusBadge = when {
            totalDue > 0.009 -> "Due"
            qtyDue > 0.001 || !allDelivsDone -> "Pending"
            else -> "Clear"
        }

        return ConsolidatedCustomerMetrics(
            row = ReportTableRow(
                cells = listOf(
                    customerCell,
                    itemsAndOrdersCell,
                    qtyCell,
                    billedCell,
                    paidCell,
                    dueAndCourierCell,
                    prodDelivCell
                ),
                statusBadge = statusBadge,
                highlightWarning = hasPending
            ),
            itemsCount = entries.size,
            totalTargetQty = totalTargetQty,
            totalProducedQty = totalProducedQty,
            totalDeliveredQty = totalDeliveredQty,
            totalBilled = totalBilled,
            totalPaid = totalPaid,
            totalDue = totalDue,
            ownCourierCharge = ownCourier,
            customerCourierCharge = custCourier,
            deliveredDispatchCount = deliveredDispCount,
            totalDispatchCount = custDelivList.size,
            totalSubtotal = totalSubtotal,
            totalCost = totalCost,
            grossProfit = grossProfit,
            netProfit = netProfit,
            percentBasedGrossProfit = totalPercentGrossProfit,
            hasProfitBasis = hasAnyProfitBasis,
            totalOrderAmount = totalOrderAmount
        )
    }

    private fun buildDailyWise(
        dateKey: String,
        showAllDates: Boolean = false,
        generatedAt: String,
        stamp: String,
        filterQuery: String,
        allOrders: List<CustomerOrder>,
        allProductions: List<ProductionBatch>,
        allDeliveries: List<DeliveryRecord>,
        allExpenses: List<DailyExpense> = emptyList(),
        profitLookupIndex: OrderProfitResolver.LookupIndex = OrderProfitResolver.LookupIndex()
    ): ReportDocument {
        val delivsById = allDeliveries.associateBy { it.id }
        val delivsByOrderId = allDeliveries.filter { it.orderId.isNotBlank() }.groupBy { it.orderId }
        val delivsByProdId = allDeliveries.filter { it.productionId.isNotBlank() }.groupBy { it.productionId }
        val ordersById = allOrders.filter { it.orderStatus != OrderStatus.CANCELLED }.associateBy { it.id }

        val dayOrders = allOrders.filter { o ->
            o.orderStatus != OrderStatus.CANCELLED &&
                (showAllDates || (DateKeyUtils.normalizeDateKey(o.dateKey) ?: o.dateKey) == dateKey)
        }.filter { o ->
            val linkedDelivs = delivsByOrderId[o.id].orEmpty()
            filterQuery.isEmpty() ||
                o.customerName.lowercase().contains(filterQuery) ||
                o.itemName.lowercase().contains(filterQuery) ||
                o.items.any {
                    it.itemName.lowercase().contains(filterQuery) ||
                        it.brandType.lowercase().contains(filterQuery)
                } ||
                o.customerPhone.lowercase().contains(filterQuery) ||
                (o.urgentDelivery && "urgent".contains(filterQuery)) ||
                linkedDelivs.any { matchesDeliveryQuery(it, filterQuery) }
        }

        val dayDelivs = if (showAllDates) {
            allDeliveries
        } else {
            allDeliveries.filter { (DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey) == dateKey }
        }
        val dayConditionReceipts = allDeliveries.filter {
            it.conditionEnabled &&
                it.conditionReceived &&
                (showAllDates || (DateKeyUtils.normalizeDateKey(it.conditionReceivedDate) ?: it.conditionReceivedDate) == dateKey)
        }
        val activityDelivs = (dayDelivs + dayConditionReceipts).distinctBy { it.id }
        val dayDelivProdIds = activityDelivs.mapNotNull { it.productionId.takeIf { id -> id.isNotBlank() } }.toSet()
        val dayDelivOrderIds = activityDelivs.mapNotNull { it.orderId.takeIf { id -> id.isNotBlank() } }.toSet()

        val dayProds = allProductions.filter { batch ->
            showAllDates ||
                (DateKeyUtils.normalizeDateKey(batch.dateKey) ?: batch.dateKey) == dateKey ||
                batch.productionRuns.any { (DateKeyUtils.normalizeDateKey(it.runDate) ?: it.runDate) == dateKey } ||
                batch.id in dayDelivProdIds ||
                (batch.orderId.isNotBlank() && batch.orderId in dayDelivOrderIds)
        }.filter { b ->
            val linkedDelivs = (
                b.effectiveDeliveryIds.mapNotNull { delivsById[it] } +
                    delivsByProdId[b.id].orEmpty() +
                    b.orderId.takeIf { it.isNotBlank() }?.let { delivsByOrderId[it] }.orEmpty()
                ).distinctBy { it.id }
            filterQuery.isEmpty() ||
                b.customerName.lowercase().contains(filterQuery) ||
                b.productName.lowercase().contains(filterQuery) ||
                b.items.any {
                    it.itemName.lowercase().contains(filterQuery) ||
                        it.brandType.lowercase().contains(filterQuery)
                } ||
                b.batchCode.lowercase().contains(filterQuery) ||
                (b.urgentDelivery && "urgent".contains(filterQuery)) ||
                linkedDelivs.any { matchesDeliveryQuery(it, filterQuery) }
        }

        val prodsByOrderId = allProductions.filter { it.orderId.isNotBlank() }.associateBy { it.orderId }

        data class DailyCustBucket(
            val key: String,
            var name: String,
            var phone: String,
            val orders: MutableList<CustomerOrder> = mutableListOf(),
            val standaloneBatches: MutableList<ProductionBatch> = mutableListOf()
        )

        val buckets = linkedMapOf<String, DailyCustBucket>()
        val includedOrderIds = mutableSetOf<String>()
        val linkedBatchIds = mutableSetOf<String>()

        dayOrders.forEach { order ->
            includedOrderIds.add(order.id)
            prodsByOrderId[order.id]?.let { linkedBatchIds.add(it.id) }
            val key = CustomerIdentityUtils.normalizeKey(order.customerName, order.customerPhone)
                .ifBlank { "ord:${order.id}" }
            val bucket = buckets.getOrPut(key) {
                DailyCustBucket(
                    key = key,
                    name = order.customerName.ifBlank { "Walk-in" },
                    phone = order.customerPhone
                )
            }
            if (bucket.name == "Walk-in" && order.customerName.isNotBlank()) bucket.name = order.customerName
            if (bucket.phone.isBlank() && order.customerPhone.isNotBlank()) bucket.phone = order.customerPhone
            bucket.orders.add(order)
        }

        dayProds.filter { it.id !in linkedBatchIds }.forEach { batch ->
            val linkedOrder = batch.orderId.takeIf { it.isNotBlank() }?.let { ordersById[it] }
            if (linkedOrder != null) {
                if (linkedOrder.id !in includedOrderIds) {
                    includedOrderIds.add(linkedOrder.id)
                    linkedBatchIds.add(batch.id)
                    val key = CustomerIdentityUtils.normalizeKey(linkedOrder.customerName, linkedOrder.customerPhone)
                        .ifBlank { "ord:${linkedOrder.id}" }
                    val bucket = buckets.getOrPut(key) {
                        DailyCustBucket(
                            key = key,
                            name = linkedOrder.customerName.ifBlank { "Walk-in" },
                            phone = linkedOrder.customerPhone
                        )
                    }
                    bucket.orders.add(linkedOrder)
                }
            } else {
                val key = CustomerIdentityUtils.normalizeKey(batch.customerName, batch.customerPhone)
                    .ifBlank { "batch:${batch.id}" }
                val bucket = buckets.getOrPut(key) {
                    DailyCustBucket(
                        key = key,
                        name = batch.customerName.ifBlank { "Stock Batch" },
                        phone = batch.customerPhone
                    )
                }
                bucket.standaloneBatches.add(batch)
            }
        }

        val rows = buckets.values.map { b ->
            buildConsolidatedCustomerRow(
                customerName = b.name,
                customerPhone = b.phone,
                orders = b.orders,
                standaloneBatches = b.standaloneBatches,
                batchesByOrderId = prodsByOrderId,
                delivsById = delivsById,
                delivsByOrderId = delivsByOrderId,
                delivsByProdId = delivsByProdId,
                highlightDateKey = if (showAllDates) null else dateKey,
                profitLookupIndex = profitLookupIndex
            ).row
        }

        val allActiveOrders = allOrders.filter { it.orderStatus != OrderStatus.CANCELLED }
        val allActiveOrdersById = allActiveOrders.associateBy { it.id }
        val activeOrderIds = allActiveOrdersById.keys
        val cancelledOrderIds = allOrders.filter { it.orderStatus == OrderStatus.CANCELLED }.map { it.id }.toSet()
        val dayActiveDelivs = dayDelivs.filter { it.orderId !in cancelledOrderIds }
        val totalOrderAmt = dayOrders.sumOf { it.totalAmount }
        val dayDelivSell = dayActiveDelivs.sumOf { it.effectiveDeliveryAmount }
        val dayDelivDue = dayActiveDelivs.sumOf { it.effectiveReceivableDue }
        val dayProfitResolutions = dayActiveDelivs.map { delivery ->
            OrderProfitResolver.resolveDeliveryWithIndex(
                delivery = delivery,
                linkedOrder = allActiveOrdersById[delivery.orderId],
                index = profitLookupIndex
            )
        }
        val dayRevenueExclTax = dayProfitResolutions.sumOf { it.revenueExclTax }
        val dayItemCost = dayProfitResolutions.sumOf { it.explicitCostAmount }
        val dayGrossProfit = dayProfitResolutions.sumOf { it.grossProfitAmount }
        val dayPercentProfit = dayProfitResolutions.sumOf { it.percentBasedGrossProfit }
        val orderAdvancePaid = dayOrders.sumOf { it.effectivePaidAmount }
        val dayDelivPaid = dayActiveDelivs.sumOf { d ->
            val condAmt = if (d.effectivePaidAmount <= 0.009 &&
                d.paymentTermType == DeliveryPaymentTerm.COD &&
                d.conditionEnabled &&
                d.conditionReceived
            ) {
                if (d.conditionAmount > 0.0) d.conditionAmount else d.codAmount
            } else 0.0
            d.effectivePaidAmount + condAmt
        }
        val totalPaid = orderAdvancePaid + (dayDelivPaid - orderAdvancePaid).coerceAtLeast(0.0)
        val orderCollectedOnDate = if (showAllDates) {
            allActiveOrders.sumOf { it.effectivePaidAmount }
        } else {
            allActiveOrders.sumOf { it.collectedAmountOnDate(dateKey) }
        }
        val unlinkedDelivCollectedOnDate = allDeliveries
            .filter { it.orderId !in cancelledOrderIds && (it.orderId.isBlank() || it.orderId !in activeOrderIds) }
            .sumOf { d ->
                if (showAllDates) {
                    val paid = d.effectivePaidAmount
                    val codCond = if (paid <= 0.009 &&
                        d.paymentTermType == DeliveryPaymentTerm.COD &&
                        d.conditionEnabled &&
                        d.conditionReceived
                    ) {
                        (if (d.conditionAmount > 0.0) d.conditionAmount else d.codAmount)
                    } else 0.0
                    paid + codCond
                } else {
                    val paidOnDate = DashboardCollectionCalculator.deliveryCollectedOnDate(d, dateKey)
                    val codCond = if (d.effectivePaidAmount <= 0.009 &&
                        d.paymentTermType == DeliveryPaymentTerm.COD &&
                        d.conditionEnabled &&
                        d.conditionReceived &&
                        (DateKeyUtils.normalizeDateKey(d.conditionReceivedDate) ?: d.conditionReceivedDate) == dateKey
                    ) {
                        (if (d.conditionAmount > 0.0) d.conditionAmount else d.codAmount)
                    } else 0.0
                    paidOnDate + codCond
                }
            }
        val collectedOnDate = orderCollectedOnDate + unlinkedDelivCollectedOnDate
        val totalTarget = dayProds.sumOf { it.targetQty }
        val totalProducedToday = if (showAllDates) {
            dayProds.sumOf { it.producedQty }
        } else {
            dayProds.sumOf { it.producedQtyOnDate(dateKey) }
        }
        val deliveredCount = dayDelivs.count { it.deliveryStatus == DeliveryStatus.DELIVERED }
        val dispatchedTodayQty = dayDelivs.sumOf { it.totalDispatchedQty }
        val conditionReceivedAmtOnDate = dayConditionReceipts.sumOf {
            if (it.conditionAmount > 0.0) it.conditionAmount else it.codAmount
        }
        val dayCompanyCourier = dayDelivs.sumOf { it.companyCourierCharge }
        val dayProfitCompanyCourier = dayActiveDelivs.sumOf { it.companyCourierCharge.coerceAtLeast(0.0) }
        val dayCustomerCourier = dayDelivs.sumOf { it.customerCourierCharge }
        val netDayAccountBalance = collectedOnDate - dayCompanyCourier
        val dayExpenses = if (showAllDates) {
            allExpenses
        } else {
            allExpenses.filter { (DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey) == dateKey }
        }
        val dayDailyExpensesTotal = dayExpenses.sumOf { it.amount.coerceAtLeast(0.0) }
        val dayNetProfit = dayGrossProfit - dayProfitCompanyCourier - dayDailyExpensesTotal
        val periodTag = if (showAllDates) "All Dates" else dateKey

        val summaryText = buildString {
            appendLine(if (showAllDates) "*DailyOps - All Dates Operations Report*" else "*DailyOps - Daily Report*")
            appendLine(if (showAllDates) "Scope: All Dates (Complete Ledger)" else "Date: ${DateKeyUtils.formatDisplay(dateKey)} ($dateKey)")
            appendLine("Customers: ${rows.size} | Orders: ${dayOrders.size} (Ord Value: ${DateKeyUtils.formatCurrency(totalOrderAmt)}) | Delivered Sell: ${DateKeyUtils.formatCurrency(dayDelivSell)}")
            val pctNote = if (dayPercentProfit > 0.009) " (incl. Sell %: ${DateKeyUtils.formatCurrency(dayPercentProfit)})" else ""
            appendLine("Delivered Sell (Excl. Tax): ${DateKeyUtils.formatCurrency(dayRevenueExclTax)} | Item Cost: ${DateKeyUtils.formatCurrency(dayItemCost)} | Gross Profit: ${DateKeyUtils.formatCurrency(dayGrossProfit)}$pctNote")
            appendLine("Paid: ${DateKeyUtils.formatCurrency(totalPaid)} | Deliv Due: ${DateKeyUtils.formatCurrency(dayDelivDue)}")
            appendLine("Cash Collected ($periodTag): ${DateKeyUtils.formatCurrency(collectedOnDate)}")
            appendLine("Courier Charge — Own Paid: ${DateKeyUtils.formatCurrency(dayCompanyCourier)} | Customer Pays: ${DateKeyUtils.formatCurrency(dayCustomerCourier)}")
            appendLine("Operating Expenses (${dayExpenses.size}): ${DateKeyUtils.formatCurrency(dayDailyExpensesTotal)}")
            appendLine("Net Profit ($periodTag): ${DateKeyUtils.formatCurrency(dayNetProfit)} | Net Cash Balance: ${DateKeyUtils.formatCurrency(netDayAccountBalance)}")
            if (dayExpenses.isNotEmpty()) {
                appendLine("Expense Breakdown:")
                dayExpenses.take(10).forEach { exp ->
                    val methodTag = if (exp.paymentMethod.isNotBlank()) " via ${exp.paymentMethod}" else ""
                    val chqNumTag = if (exp.chequeNumber.isNotBlank()) " • Cheque #${exp.chequeNumber}" else ""
                    val chqPersonTag = if (exp.chequePersonName.isNotBlank()) " • Withdrawn by ${exp.chequePersonName}" else ""
                    appendLine("• ${exp.title.ifBlank { exp.category }} (${exp.category})$methodTag$chqNumTag$chqPersonTag: ${DateKeyUtils.formatCurrency(exp.amount)}")
                }
            }
            if (dayConditionReceipts.isNotEmpty()) {
                appendLine("Condition Received ($periodTag): ${dayConditionReceipts.size} dispatch(es) • ${DateKeyUtils.formatCurrency(conditionReceivedAmtOnDate)}")
            }
            appendLine("${if (showAllDates) "Total Produced" else "Today Produced"}: ${DateKeyUtils.formatQty(totalProducedToday)} qty (Target Pool: ${DateKeyUtils.formatQty(totalTarget)})")
            appendLine("${if (showAllDates) "Dispatched (All)" else "Dispatched Today"}: ${DateKeyUtils.formatQty(dispatchedTodayQty)} qty • Delivered: $deliveredCount / ${dayDelivs.size}")
            if (rows.isNotEmpty()) {
                appendLine()
                appendLine("Customer Breakdown (${rows.size}):")
                rows.take(40).forEachIndexed { i, r ->
                    appendLine("${i + 1}. ${r.cells[0].replace("\n", " | ")}")
                    appendLine("   Items: ${r.cells[1].replace("\n", " | ")}")
                    appendLine("   Deliv Sell ${r.cells[3].replace("\n", " ")} | Paid ${r.cells[4].replace("\n", " ")} | Deliv Due ${r.cells[5].replace("\n", " ")}")
                }
            }
        }.trim()

        return ReportDocument(
            mode = ReportMode.DAILY_WISE,
            title = if (showAllDates) "All-Dates Operations Report" else "Daily Operations Report",
            scopeLabel = if (showAllDates) "All Dates (Complete Ledger)" else "Date: ${DateKeyUtils.formatDisplay(dateKey)} ($dateKey)",
            generatedAtLabel = "Generated $generatedAt",
            kpis = listOf(
                ReportMetricKpi("Orders", "${dayOrders.size}"),
                ReportMetricKpi("Order Value", DateKeyUtils.formatCurrency(totalOrderAmt)),
                ReportMetricKpi("Deliv Sell", DateKeyUtils.formatCurrency(dayDelivSell)),
                ReportMetricKpi("Item Cost", DateKeyUtils.formatCurrency(dayItemCost)),
                ReportMetricKpi("Gross Profit", DateKeyUtils.formatCurrency(dayGrossProfit)),
                ReportMetricKpi(if (showAllDates) "Total Exp" else "Daily Exp", DateKeyUtils.formatCurrency(dayDailyExpensesTotal)),
                ReportMetricKpi("Courier (Own)", DateKeyUtils.formatCurrency(dayCompanyCourier)),
                ReportMetricKpi("Net Profit", DateKeyUtils.formatCurrency(dayNetProfit)),
                ReportMetricKpi("Collected ($periodTag)", DateKeyUtils.formatCurrency(collectedOnDate)),
                ReportMetricKpi("Deliv Due", DateKeyUtils.formatCurrency(dayDelivDue)),
                ReportMetricKpi(if (showAllDates) "Total Prod" else "Today Prod", DateKeyUtils.formatQty(totalProducedToday)),
                ReportMetricKpi("Delivered", "$deliveredCount / ${dayDelivs.size}")
            ),
            columnHeaders = listOf("Customer", "All Items & Orders", "Order Qty", "Deliv Sell", "Paid (Details)", "Deliv Due", "Prod & Delivery Details"),
            columnWeights = listOf(1.2f, 1.85f, 0.85f, 0.9f, 1.0f, 0.9f, 1.9f),
            rows = rows,
            totalsRow = listOf(
                "TOTAL (${rows.size} cust)",
                "${dayOrders.size} orders (Ord ${DateKeyUtils.formatCurrency(totalOrderAmt)})",
                "Prod: ${DateKeyUtils.formatQty(totalProducedToday)}",
                DateKeyUtils.formatCurrency(dayDelivSell),
                DateKeyUtils.formatCurrency(totalPaid),
                DateKeyUtils.formatCurrency(dayDelivDue),
                "Profit ${DateKeyUtils.formatCurrency(dayNetProfit)} • Net ${DateKeyUtils.formatCurrency(netDayAccountBalance)}"
            ),
            textSummary = summaryText,
            fileBaseName = if (showAllDates) "DailyOps_AllDates_$stamp" else "DailyOps_Daily_${dateKey}_$stamp"
        )
    }

    private fun buildDateWise(
        rawStart: String,
        rawEnd: String,
        generatedAt: String,
        stamp: String,
        allOrders: List<CustomerOrder>,
        allProductions: List<ProductionBatch>,
        allDeliveries: List<DeliveryRecord>,
        allExpenses: List<DailyExpense> = emptyList(),
        profitLookupIndex: OrderProfitResolver.LookupIndex = OrderProfitResolver.LookupIndex()
    ): ReportDocument {
        val (fromDate, toDate) = if (rawStart <= rawEnd) rawStart to rawEnd else rawEnd to rawStart

        val allActiveOrders = allOrders.filter { it.orderStatus != OrderStatus.CANCELLED }
        val allActiveOrdersById = allActiveOrders.associateBy { it.id }
        val activeOrderIds = allActiveOrdersById.keys
        val rangeOrders = allActiveOrders.filter { (DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey) in fromDate..toDate }
        val rangeProds = allProductions.filter { (DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey) in fromDate..toDate }
        val rangeDelivs = allDeliveries.filter { (DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey) in fromDate..toDate }
        val rangeExpenses = allExpenses.filter {
            val dk = DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey
            dk in fromDate..toDate
        }
        val runDates = allProductions
            .flatMap { it.productionRuns.mapNotNull { r -> DateKeyUtils.normalizeDateKey(r.runDate) } }
            .filter { it in fromDate..toDate }
        val collectionDates = allActiveOrders.flatMap { o ->
            if (o.paymentHistory.isNotEmpty()) {
                o.paymentHistory.mapNotNull { DateKeyUtils.normalizeDateKey(it.paidDate) }
            } else if (o.effectivePaidAmount > 0.0) {
                listOfNotNull(DateKeyUtils.normalizeDateKey(o.lastPaidDate.ifBlank { o.dateKey }))
            } else {
                emptyList()
            }
        }.filter { it in fromDate..toDate }

        val conditionReceiptDates = allDeliveries
            .filter { it.conditionEnabled && it.conditionReceived && it.conditionReceivedDate.isNotBlank() }
            .mapNotNull { DateKeyUtils.normalizeDateKey(it.conditionReceivedDate) }
            .filter { it in fromDate..toDate }

        val expenseDates = rangeExpenses.mapNotNull { DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey.takeIf { d -> d.isNotBlank() } }

        val dateKeys = (
            rangeOrders.map { DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey } +
                rangeProds.map { DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey } +
                rangeDelivs.map { DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey } +
                runDates +
                collectionDates +
                conditionReceiptDates +
                expenseDates
            )
            .filter { it.isNotBlank() }
            .distinct()
            .sortedDescending()

        fun producedOnDay(batch: ProductionBatch, dk: String): Double {
            val batchDate = DateKeyUtils.normalizeDateKey(batch.dateKey) ?: batch.dateKey
            if (batch.productionRuns.isEmpty()) {
                return if (batchDate == dk) batch.producedQty else 0.0
            }
            val runsQty = batch.productionRuns
                .filter { (DateKeyUtils.normalizeDateKey(it.runDate) ?: it.runDate) == dk }
                .sumOf { it.qty }
            val loggedTotal = batch.productionRuns.sumOf { it.qty }
            val unloggedDelta = if (batchDate == dk) (batch.producedQty - loggedTotal).coerceAtLeast(0.0) else 0.0
            return runsQty + unloggedDelta
        }

        val ordersByDate = rangeOrders.groupBy { DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey }
        val prodsByDate = rangeProds.groupBy { DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey }
        val delivsByDate = rangeDelivs.groupBy { DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey }
        val expensesByDate = rangeExpenses.groupBy { DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey }

        val cancelledOrderIds = allOrders.filter { it.orderStatus == OrderStatus.CANCELLED }.map { it.id }.toSet()
        val resolutionsByDeliveryId = rangeDelivs
            .filter { it.orderId !in cancelledOrderIds }
            .associate { delivery ->
                delivery.id to OrderProfitResolver.resolveDeliveryWithIndex(
                    delivery = delivery,
                    linkedOrder = allActiveOrdersById[delivery.orderId],
                    index = profitLookupIndex
                )
            }
        var grandCollected = 0.0
        var grandProduced = 0.0
        val rows = dateKeys.map { dk ->
            val dOrders = ordersByDate[dk].orEmpty()
            val dProds = prodsByDate[dk].orEmpty()
            val dDelivs = delivsByDate[dk].orEmpty()
            val dActiveDelivs = dDelivs.filter { it.orderId !in cancelledOrderIds }
            val dExpenses = expensesByDate[dk].orEmpty()
            val orderAmt = dOrders.sumOf { it.totalAmount }
            val delivSell = dActiveDelivs.sumOf { it.effectiveDeliveryAmount }
            val dResolutions = dActiveDelivs.mapNotNull { resolutionsByDeliveryId[it.id] }
            val dayCost = dResolutions.sumOf { it.explicitCostAmount }
            val dayGross = dResolutions.sumOf { it.grossProfitAmount }
            val dayPercentGross = dResolutions.sumOf { it.percentBasedGrossProfit }
            val dayHasBasis = dResolutions.any { it.hasProfitBasis }
            val dayOwnCourier = dDelivs.sumOf { it.companyCourierCharge }
            val dayProfitOwnCourier = dActiveDelivs.sumOf { it.companyCourierCharge.coerceAtLeast(0.0) }
            val dayExpAmt = dExpenses.sumOf { it.amount.coerceAtLeast(0.0) }
            val dayNetProfit = dayGross - dayProfitOwnCourier - dayExpAmt
            val orderCollectedOnDay = allActiveOrders.sumOf { it.collectedAmountOnDate(dk) }
            val unlinkedDelivCollectedOnDay = allDeliveries
                .filter { it.orderId !in cancelledOrderIds && (it.orderId.isBlank() || it.orderId !in activeOrderIds) }
                .sumOf { d ->
                    val paidOnDay = DashboardCollectionCalculator.deliveryCollectedOnDate(d, dk)
                    val codCond = if (d.effectivePaidAmount <= 0.009 &&
                        d.paymentTermType == DeliveryPaymentTerm.COD &&
                        d.conditionEnabled &&
                        d.conditionReceived &&
                        (DateKeyUtils.normalizeDateKey(d.conditionReceivedDate) ?: d.conditionReceivedDate) == dk
                    ) {
                        (if (d.conditionAmount > 0.0) d.conditionAmount else d.codAmount)
                    } else 0.0
                    paidOnDay + codCond
                }
            val collectedOnDay = orderCollectedOnDay + unlinkedDelivCollectedOnDay
            grandCollected += collectedOnDay
            val due = dActiveDelivs.sumOf { it.effectiveReceivableDue }
            val target = dProds.sumOf { it.targetQty }
            val produced = allProductions.sumOf { producedOnDay(it, dk) }
            grandProduced += produced
            val delivDone = dDelivs.count { it.deliveryStatus == DeliveryStatus.DELIVERED }
            val delivQtyOnDay = dDelivs.sumOf { it.totalDispatchedQty }
            val prodDisplay = if (target > 0.0) {
                "${DateKeyUtils.formatQty(produced)}/${DateKeyUtils.formatQty(target)}"
            } else {
                "${DateKeyUtils.formatQty(produced)} qty"
            }
            val delivDisplay = buildString {
                append("$delivDone/${dDelivs.size}")
                if (delivQtyOnDay > 0.0) append(" (${DateKeyUtils.formatQty(delivQtyOnDay)})")
            }
            val amtCell = buildString {
                append(DateKeyUtils.formatCurrency(delivSell))
                if (orderAmt > 0.0) {
                    append("\nOrd: ${DateKeyUtils.formatCurrency(orderAmt)}")
                }
                if (dayCost > 0.01 || dayPercentGross > 0.009 || dayHasBasis || dayExpAmt > 0.01 || dayProfitOwnCourier > 0.01) {
                    if (dayCost > 0.01 || dayExpAmt > 0.01) {
                        append("\nCost ${DateKeyUtils.formatCurrency(dayCost)} • Exp ${DateKeyUtils.formatCurrency(dayExpAmt)}")
                    }
                    if (dayPercentGross > 0.009) {
                        append("\nGross (+%): ${DateKeyUtils.formatCurrency(dayGross)}")
                    }
                    append("\nNet Profit ${DateKeyUtils.formatCurrency(dayNetProfit)}")
                }
            }
            val hasPending = due > 0.0 || produced < target || delivDone < dDelivs.size

            ReportTableRow(
                cells = listOf(
                    dk,
                    "${dOrders.size}",
                    amtCell,
                    DateKeyUtils.formatCurrency(collectedOnDay),
                    DateKeyUtils.formatCurrency(due),
                    prodDisplay,
                    delivDisplay
                ),
                statusBadge = if (hasPending) "Pending" else "Cleared",
                highlightWarning = hasPending
            )
        }

        val rangeActiveDelivs = rangeDelivs.filter { it.orderId !in cancelledOrderIds }
        val grandOrderAmt = rangeOrders.sumOf { it.totalAmount }
        val grandDelivSell = rangeActiveDelivs.sumOf { it.effectiveDeliveryAmount }
        val grandRevenueExclTax = resolutionsByDeliveryId.values.sumOf { it.revenueExclTax }
        val grandItemCost = resolutionsByDeliveryId.values.sumOf { it.explicitCostAmount }
        val grandGrossProfit = resolutionsByDeliveryId.values.sumOf { it.grossProfitAmount }
        val grandPercentProfit = resolutionsByDeliveryId.values.sumOf { it.percentBasedGrossProfit }
        val grandDue = rangeActiveDelivs.sumOf { it.effectiveReceivableDue }
        val grandTarget = rangeProds.sumOf { it.targetQty }
        val grandDelivDone = rangeDelivs.count { it.deliveryStatus == DeliveryStatus.DELIVERED }
        val grandCompanyCourier = rangeDelivs.sumOf { it.companyCourierCharge }
        val grandProfitCompanyCourier = rangeActiveDelivs.sumOf { it.companyCourierCharge.coerceAtLeast(0.0) }
        val grandCustomerCourier = rangeDelivs.sumOf { it.customerCourierCharge }
        val grandDailyExpenses = rangeExpenses.sumOf { it.amount.coerceAtLeast(0.0) }
        val grandNetProfit = grandGrossProfit - grandProfitCompanyCourier - grandDailyExpenses
        val grandNetBalance = grandCollected - grandCompanyCourier

        val summaryText = buildString {
            appendLine("*DailyOps - Date Wise Report*")
            appendLine("Period: $fromDate to $toDate (${dateKeys.size} active day(s))")
            appendLine("Orders: ${rangeOrders.size} (Order Amt: ${DateKeyUtils.formatCurrency(grandOrderAmt)}) | Delivered Sell: ${DateKeyUtils.formatCurrency(grandDelivSell)}")
            val pctNote = if (grandPercentProfit > 0.009) " (incl. Sell %: ${DateKeyUtils.formatCurrency(grandPercentProfit)})" else ""
            appendLine("Delivered Sell (Excl. Tax): ${DateKeyUtils.formatCurrency(grandRevenueExclTax)} | Item Cost: ${DateKeyUtils.formatCurrency(grandItemCost)} | Gross Profit: ${DateKeyUtils.formatCurrency(grandGrossProfit)}$pctNote")
            appendLine("Daily Operating Expenses (${rangeExpenses.size}): ${DateKeyUtils.formatCurrency(grandDailyExpenses)}")
            appendLine("Courier Charge — Own Paid: ${DateKeyUtils.formatCurrency(grandCompanyCourier)} | Customer Pays: ${DateKeyUtils.formatCurrency(grandCustomerCourier)}")
            appendLine("Net Profit: ${DateKeyUtils.formatCurrency(grandNetProfit)}")
            appendLine("Collected: ${DateKeyUtils.formatCurrency(grandCollected)} | Deliv Due: ${DateKeyUtils.formatCurrency(grandDue)}")
            appendLine("Net Account Balance: ${DateKeyUtils.formatCurrency(grandNetBalance)}")
            appendLine("Production: ${DateKeyUtils.formatQty(grandProduced)} / ${DateKeyUtils.formatQty(grandTarget)}")
            appendLine("Delivered: $grandDelivDone / ${rangeDelivs.size}")
            if (rows.isNotEmpty()) {
                appendLine()
                rows.take(15).forEach { r ->
                    appendLine("${r.cells[0]}: ${r.cells[1]} ord | ${r.cells[2].replace("\n", " | ")} | Coll ${r.cells[3]} | Deliv Due ${r.cells[4]} | Prod ${r.cells[5]}")
                }
            }
        }.trim()

        return ReportDocument(
            mode = ReportMode.DATE_WISE,
            title = "Date-Wise Operations Report",
            scopeLabel = "From $fromDate to $toDate",
            generatedAtLabel = "Generated $generatedAt",
            kpis = listOf(
                ReportMetricKpi("Active Days", "${dateKeys.size}"),
                ReportMetricKpi("Orders", "${rangeOrders.size}"),
                ReportMetricKpi("Order Value", DateKeyUtils.formatCurrency(grandOrderAmt)),
                ReportMetricKpi("Deliv Sell", DateKeyUtils.formatCurrency(grandDelivSell)),
                ReportMetricKpi("Item Cost", DateKeyUtils.formatCurrency(grandItemCost)),
                ReportMetricKpi("Gross Profit", DateKeyUtils.formatCurrency(grandGrossProfit)),
                ReportMetricKpi("Daily Exp", DateKeyUtils.formatCurrency(grandDailyExpenses)),
                ReportMetricKpi("Courier (Own)", DateKeyUtils.formatCurrency(grandCompanyCourier)),
                ReportMetricKpi("Net Profit", DateKeyUtils.formatCurrency(grandNetProfit)),
                ReportMetricKpi("Collected", DateKeyUtils.formatCurrency(grandCollected)),
                ReportMetricKpi("Deliv Due", DateKeyUtils.formatCurrency(grandDue)),
                ReportMetricKpi("Produced", "${DateKeyUtils.formatQty(grandProduced)} / ${DateKeyUtils.formatQty(grandTarget)}")
            ),
            columnHeaders = listOf("Date", "Orders", "Deliv Sell / Profit", "Collected", "Deliv Due", "Prod/Tgt", "Delivered"),
            columnWeights = listOf(1.2f, 0.7f, 1.35f, 0.95f, 0.95f, 1.05f, 0.9f),
            rows = rows,
            totalsRow = listOf(
                "TOTAL (${dateKeys.size}d)",
                "${rangeOrders.size}",
                "${DateKeyUtils.formatCurrency(grandDelivSell)}\nOrd ${DateKeyUtils.formatCurrency(grandOrderAmt)} • Profit ${DateKeyUtils.formatCurrency(grandNetProfit)}",
                DateKeyUtils.formatCurrency(grandCollected),
                DateKeyUtils.formatCurrency(grandDue),
                "${DateKeyUtils.formatQty(grandProduced)}/${DateKeyUtils.formatQty(grandTarget)}",
                "$grandDelivDone/${rangeDelivs.size}"
            ),
            textSummary = summaryText,
            fileBaseName = "DailyOps_DateWise_${fromDate}_to_${toDate}_$stamp"
        )
    }

    private fun buildCustomerWise(
        generatedAt: String,
        stamp: String,
        filterQuery: String,
        allOrders: List<CustomerOrder>,
        allProductions: List<ProductionBatch>,
        allDeliveries: List<DeliveryRecord>,
        profitLookupIndex: OrderProfitResolver.LookupIndex = OrderProfitResolver.LookupIndex()
    ): ReportDocument {
        val activeOrders = allOrders.filter { it.orderStatus != OrderStatus.CANCELLED }
        val delivsById = allDeliveries.associateBy { it.id }
        val delivsByProdId = allDeliveries.filter { it.productionId.isNotBlank() }.groupBy { it.productionId }
        val delivsByOrderId = allDeliveries.filter { it.orderId.isNotBlank() }.groupBy { it.orderId }
        val ordersById = activeOrders.associateBy { it.id }

        data class CustomerBucket(
            val key: String,
            var name: String,
            var phone: String,
            val orders: MutableList<CustomerOrder> = mutableListOf(),
            val batches: MutableList<ProductionBatch> = mutableListOf(),
            var undeliveredCount: Int = 0
        )

        val buckets = linkedMapOf<String, CustomerBucket>()

        activeOrders.forEach { order ->
            val key = CustomerIdentityUtils.normalizeKey(order.customerName, order.customerPhone)
                .ifBlank { "ord:${order.id}" }
            val bucket = buckets.getOrPut(key) {
                CustomerBucket(
                    key = key,
                    name = order.customerName.ifBlank { "Unnamed Customer" },
                    phone = order.customerPhone
                )
            }
            if (bucket.name == "Unnamed Customer" && order.customerName.isNotBlank()) bucket.name = order.customerName
            if (bucket.phone.isBlank() && order.customerPhone.isNotBlank()) bucket.phone = order.customerPhone
            bucket.orders.add(order)
        }

        allProductions.forEach { batch ->
            val linkedOrder = batch.orderId.takeIf { it.isNotBlank() }?.let { ordersById[it] }
            if (batch.orderId.isNotBlank() && linkedOrder == null && allOrders.any { it.id == batch.orderId && it.orderStatus == OrderStatus.CANCELLED }) {
                return@forEach
            }
            val cName = batch.customerName.ifBlank { linkedOrder?.customerName.orEmpty() }
            val cPhone = batch.customerPhone.ifBlank { linkedOrder?.customerPhone.orEmpty() }
            val key = CustomerIdentityUtils.normalizeKey(cName, cPhone)
                .ifBlank { "batch:${batch.id}" }
            val bucket = buckets.getOrPut(key) {
                CustomerBucket(
                    key = key,
                    name = cName.ifBlank { "Stock / Internal" },
                    phone = cPhone
                )
            }
            bucket.batches.add(batch)
            val delivs = (
                batch.effectiveDeliveryIds.mapNotNull { delivsById[it] } +
                    delivsByProdId[batch.id].orEmpty() +
                    batch.orderId.takeIf { it.isNotBlank() }?.let { delivsByOrderId[it] }.orEmpty()
                ).distinctBy { it.id }
            val allDelivered = delivs.isNotEmpty() && delivs.all { it.deliveryStatus == DeliveryStatus.DELIVERED }
            val remProd = (batch.targetQty - batch.producedQty).coerceAtLeast(0.0)
            val remDeliv = if (batch.deliveredQty > 0.0) (batch.targetQty - batch.deliveredQty).coerceAtLeast(0.0) else 0.0
            if (!allDelivered || remProd > 0.0 || remDeliv > 0.001) {
                bucket.undeliveredCount++
            }
        }

        val cancelledOrderIds = allOrders
            .filter { it.orderStatus == OrderStatus.CANCELLED }
            .map { it.id }
            .toSet()
        val batchesByOrderId = allProductions.filter { it.orderId.isNotBlank() }.associateBy { it.orderId }
        val builtBuckets = buckets.values
            .filter { b ->
                val bucketDelivs = (
                    b.orders.flatMap { delivsByOrderId[it.id].orEmpty() } +
                        b.batches.flatMap { delivsByProdId[it.id].orEmpty() }
                    ).distinctBy { it.id }
                filterQuery.isEmpty() ||
                    b.name.lowercase().contains(filterQuery) ||
                    b.phone.lowercase().contains(filterQuery) ||
                    b.orders.any { o ->
                        o.itemName.lowercase().contains(filterQuery) ||
                            o.items.any { it.itemName.lowercase().contains(filterQuery) }
                    } ||
                    bucketDelivs.any { matchesDeliveryQuery(it, filterQuery) }
            }
            .map { b ->
                val linkedIds = b.orders.mapNotNull { batchesByOrderId[it.id]?.id }.toSet()
                val standaloneBatches = b.batches.filter { it.id !in linkedIds }
                val consolidated = buildConsolidatedCustomerRow(
                    customerName = b.name,
                    customerPhone = b.phone,
                    orders = b.orders,
                    standaloneBatches = standaloneBatches,
                    batchesByOrderId = batchesByOrderId,
                    delivsById = delivsById,
                    delivsByOrderId = delivsByOrderId,
                    delivsByProdId = delivsByProdId,
                    profitLookupIndex = profitLookupIndex
                )
                Triple(b, consolidated, (b.batches.sumOf { it.targetQty } - b.batches.sumOf { it.producedQty }).coerceAtLeast(0.0))
            }
            .sortedWith(
                compareByDescending<Triple<CustomerBucket, ConsolidatedCustomerMetrics, Double>> { it.second.totalDue }
                    .thenByDescending { it.first.undeliveredCount }
                    .thenByDescending { it.second.totalBilled }
                    .thenByDescending { it.first.orders.sumOf { o -> o.totalAmount } }
            )

        var totalOrders = 0
        var totalOrderAmt = 0.0
        var totalDelivSell = 0.0
        var totalSubtotal = 0.0
        var totalCost = 0.0
        var totalGrossProfitSum = 0.0
        var totalPercentProfitSum = 0.0
        var totalPaid = 0.0
        var totalDue = 0.0
        var totalProdRem = 0.0
        var totalUndelivered = 0

        val rows = mutableListOf<ReportTableRow>()

        builtBuckets.forEach { (b, consolidated, remProdQty) ->
            totalOrders += b.orders.size
            totalOrderAmt += b.orders.sumOf { it.totalAmount }
            totalDelivSell += consolidated.totalBilled
            totalPaid += consolidated.totalPaid
            totalDue += consolidated.totalDue
            totalProdRem += remProdQty
            totalUndelivered += b.undeliveredCount
            totalSubtotal += consolidated.totalSubtotal
            totalCost += consolidated.totalCost
            totalGrossProfitSum += consolidated.grossProfit
            totalPercentProfitSum += consolidated.percentBasedGrossProfit
            rows.add(consolidated.row)
        }

        val activeDelivs = allDeliveries.filter { it.orderId !in cancelledOrderIds }
        val totalCompanyCourier = activeDelivs.sumOf { it.companyCourierCharge }
        val totalCustomerCourier = activeDelivs.sumOf { it.customerCourierCharge }
        val netAllCustomersBalance = totalPaid - totalCompanyCourier
        val totalGrossProfit = totalGrossProfitSum
        val totalNetProfit = totalGrossProfit - totalCompanyCourier

        val summaryText = buildString {
            appendLine("*DailyOps - Customer Wise Report*")
            appendLine("Customers: ${builtBuckets.size} | Total Orders: $totalOrders (Order Value: ${DateKeyUtils.formatCurrency(totalOrderAmt)})")
            appendLine("Delivered Sell: ${DateKeyUtils.formatCurrency(totalDelivSell)} | Order Sub (Excl. Tax): ${DateKeyUtils.formatCurrency(totalSubtotal)}")
            val pctNote = if (totalPercentProfitSum > 0.009) " (incl. Sell %: ${DateKeyUtils.formatCurrency(totalPercentProfitSum)})" else ""
            appendLine("Item Cost: ${DateKeyUtils.formatCurrency(totalCost)} | Gross Profit: ${DateKeyUtils.formatCurrency(totalGrossProfit)}$pctNote | Net Profit (After Courier): ${DateKeyUtils.formatCurrency(totalNetProfit)}")
            appendLine("Paid: ${DateKeyUtils.formatCurrency(totalPaid)} | Deliv Due: ${DateKeyUtils.formatCurrency(totalDue)}")
            appendLine("Courier Charge — Own Paid: ${DateKeyUtils.formatCurrency(totalCompanyCourier)} | Customer Pays: ${DateKeyUtils.formatCurrency(totalCustomerCourier)}")
            appendLine("Net Account Balance: ${DateKeyUtils.formatCurrency(netAllCustomersBalance)}")
            appendLine("Pending Prod Qty: ${DateKeyUtils.formatQty(totalProdRem)} ($totalUndelivered open batches)")
            if (rows.isNotEmpty()) {
                appendLine()
                appendLine("Customer Breakdown (${rows.size}):")
                rows.take(40).forEachIndexed { i, r ->
                    appendLine("${i + 1}. ${r.cells[0].replace("\n", " | ")}")
                    appendLine("   Items: ${r.cells[1].replace("\n", " | ")}")
                    appendLine("   Deliv Sell ${r.cells[3].replace("\n", " ")} | Paid ${r.cells[4].replace("\n", " ")} | Deliv Due ${r.cells[5].replace("\n", " ")}")
                }
            }
        }.trim()

        return ReportDocument(
            mode = ReportMode.CUSTOMER_WISE,
            title = "Customer-Wise Ledger Report",
            scopeLabel = if (filterQuery.isBlank()) "All Customers (${builtBuckets.size})" else "Filter: \"$filterQuery\" (${builtBuckets.size})",
            generatedAtLabel = "Generated $generatedAt",
            kpis = listOf(
                ReportMetricKpi("Customers", "${builtBuckets.size}"),
                ReportMetricKpi("Deliv Sell", DateKeyUtils.formatCurrency(totalDelivSell)),
                ReportMetricKpi("Order Value", DateKeyUtils.formatCurrency(totalOrderAmt)),
                ReportMetricKpi("Item Cost", DateKeyUtils.formatCurrency(totalCost)),
                ReportMetricKpi("Gross Profit", DateKeyUtils.formatCurrency(totalGrossProfit)),
                ReportMetricKpi("Net Profit", DateKeyUtils.formatCurrency(totalNetProfit)),
                ReportMetricKpi("Collected", DateKeyUtils.formatCurrency(totalPaid)),
                ReportMetricKpi("Courier (Own)", DateKeyUtils.formatCurrency(totalCompanyCourier)),
                ReportMetricKpi("Deliv Due", DateKeyUtils.formatCurrency(totalDue)),
                ReportMetricKpi("Prod Qty Due", DateKeyUtils.formatQty(totalProdRem))
            ),
            columnHeaders = listOf("Customer", "All Items & Orders", "Order Qty", "Deliv Sell", "Paid (Details)", "Deliv Due", "Prod & Delivery Details"),
            columnWeights = listOf(1.2f, 1.85f, 0.85f, 0.9f, 1.0f, 0.9f, 1.9f),
            rows = rows,
            totalsRow = listOf(
                "TOTAL (${builtBuckets.size} cust)",
                "$totalOrders orders (Ord ${DateKeyUtils.formatCurrency(totalOrderAmt)})",
                "-",
                DateKeyUtils.formatCurrency(totalDelivSell),
                DateKeyUtils.formatCurrency(totalPaid),
                DateKeyUtils.formatCurrency(totalDue),
                "Profit ${DateKeyUtils.formatCurrency(totalNetProfit)} • ${DateKeyUtils.formatQty(totalProdRem)} qty ($totalUndelivered)"
            ),
            textSummary = summaryText,
            fileBaseName = "DailyOps_CustomerWise_$stamp"
        )
    }

    private fun buildProductWise(
        generatedAt: String,
        stamp: String,
        filterQuery: String,
        allOrders: List<CustomerOrder>,
        allProductions: List<ProductionBatch>,
        allDeliveries: List<DeliveryRecord>,
        profitLookupIndex: OrderProfitResolver.LookupIndex = OrderProfitResolver.LookupIndex()
    ): ReportDocument {
        val activeOrders = allOrders.filter { it.orderStatus != OrderStatus.CANCELLED }
        val cancelledOrderIds = allOrders.filter { it.orderStatus == OrderStatus.CANCELLED }.map { it.id }.toSet()
        val ordersById = activeOrders.associateBy { it.id }
        val prodsById = allProductions.associateBy { it.id }

        data class ProductBucket(
            val key: String,
            var displayName: String,
            var unit: String,
            var orderedQty: Double = 0.0,
            var orderAmount: Double = 0.0,
            var salesAmount: Double = 0.0,
            var deliveryDueAmount: Double = 0.0,
            var subtotalAmount: Double = 0.0,
            var costAmount: Double = 0.0,
            var resolvedGrossProfit: Double = 0.0,
            var percentBasedGrossProfit: Double = 0.0,
            val profitSources: MutableSet<ProfitSource> = mutableSetOf(),
            var estCollectedAmount: Double = 0.0,
            var producedQty: Double = 0.0,
            var deliveredQty: Double = 0.0,
            var linkedTargetProdQty: Double = 0.0,
            var standaloneTargetProdQty: Double = 0.0,
            var companyCourierCharge: Double = 0.0,
            var customerCourierCharge: Double = 0.0,
            val orderIds: MutableSet<String> = mutableSetOf()
        )

        val buckets = linkedMapOf<String, ProductBucket>()

        activeOrders.forEach { order ->
            val items = order.effectiveItems
            val orderLineSum = items.filter { !it.gift }.sumOf {
                if (it.lineTotal > 0.0) it.lineTotal else it.quantity * it.unitPrice
            }.takeIf { it > 0.0 } ?: order.totalAmount
            val nonGiftCount = items.count { !it.gift }.coerceAtLeast(1)
            val orderProfitRes = OrderProfitResolver.resolveOrderWithIndex(order, profitLookupIndex)

            items.forEachIndexed { idx, line ->
                val cleanName = ItemCatalogUtils.normalizeItemName(line.itemName).ifBlank { "Unnamed Item" }
                val cleanUnit = line.unit.trim().ifBlank { "pcs" }
                val key = normalizeItemKey(cleanName, cleanUnit).ifBlank { "${cleanName.lowercase()}|${cleanUnit.lowercase()}" }
                val bucket = buckets.getOrPut(key) {
                    ProductBucket(key = key, displayName = cleanName, unit = cleanUnit)
                }
                val lineAmt = if (line.gift) 0.0 else if (line.lineTotal > 0.0) line.lineTotal else line.quantity * line.unitPrice
                val ratio = when {
                    line.gift -> 0.0
                    orderLineSum > 0.0 -> (lineAmt / orderLineSum).coerceIn(0.0, 1.0)
                    else -> 1.0 / nonGiftCount
                }
                val itemOrdAmt = if (line.gift) 0.0 else if (order.totalAmount > 0.0) order.totalAmount * ratio else lineAmt
                val itemSub = if (line.gift) 0.0 else if (order.effectiveSubtotalAmount > 0.0) order.effectiveSubtotalAmount * ratio else lineAmt
                val lineRes = orderProfitRes.lines.getOrNull(idx)
                val itemCost = lineRes?.explicitCostAmount
                    ?: if (line.costTotal > 0.0) line.costTotal else order.effectiveCostAmount * ratio
                val itemGross = lineRes?.grossProfitAmount ?: 0.0
                val itemPctGross = if (
                    lineRes != null &&
                    lineRes.source != ProfitSource.NONE &&
                    lineRes.source != ProfitSource.LINE_COST &&
                    lineRes.source != ProfitSource.ORDER_COST
                ) {
                    itemGross
                } else 0.0
                val itemPaid = if (line.gift) 0.0 else order.effectivePaidAmount * ratio

                bucket.orderedQty += line.quantity.coerceAtLeast(0.0)
                bucket.orderAmount += itemOrdAmt
                bucket.subtotalAmount += itemSub
                bucket.costAmount += itemCost
                bucket.resolvedGrossProfit += itemGross
                bucket.percentBasedGrossProfit += itemPctGross
                if (lineRes != null && lineRes.source != ProfitSource.NONE) {
                    bucket.profitSources.add(lineRes.source)
                }
                bucket.estCollectedAmount += itemPaid
                bucket.orderIds.add(order.id)
            }
        }

        allProductions.forEach { batch ->
            if (batch.orderId in cancelledOrderIds) return@forEach
            val isLinkedToActiveOrder = batch.orderId.isNotBlank() && batch.orderId in ordersById
            if (batch.items.isNotEmpty()) {
                batch.items.forEach { line ->
                    val cleanName = ItemCatalogUtils.normalizeItemName(line.itemName.ifBlank { batch.productName })
                        .ifBlank { "Unnamed Item" }
                    val cleanUnit = line.unit.trim().ifBlank { "pcs" }
                    val key = normalizeItemKey(cleanName, cleanUnit).ifBlank { "${cleanName.lowercase()}|${cleanUnit.lowercase()}" }
                    val bucket = buckets.getOrPut(key) {
                        ProductBucket(key = key, displayName = cleanName, unit = cleanUnit)
                    }
                    val tQty = line.targetQty.coerceAtLeast(0.0)
                    if (isLinkedToActiveOrder) {
                        bucket.linkedTargetProdQty += tQty
                    } else {
                        bucket.standaloneTargetProdQty += tQty
                        val amt = if (line.gift) 0.0 else tQty * line.unitPrice.coerceAtLeast(0.0)
                        bucket.subtotalAmount += amt
                    }
                    bucket.producedQty += line.producedQty
                    bucket.deliveredQty += line.deliveredQty
                }
            } else if (batch.productName.isNotBlank()) {
                val cleanName = ItemCatalogUtils.normalizeItemName(batch.productName)
                val cleanUnit = batch.unit.trim().ifBlank { "pcs" }
                val key = normalizeItemKey(cleanName, cleanUnit).ifBlank { "${cleanName.lowercase()}|${cleanUnit.lowercase()}" }
                val bucket = buckets.getOrPut(key) {
                    ProductBucket(key = key, displayName = cleanName, unit = cleanUnit)
                }
                val tQty = batch.targetQty.coerceAtLeast(0.0)
                if (isLinkedToActiveOrder) {
                    bucket.linkedTargetProdQty += tQty
                } else {
                    bucket.standaloneTargetProdQty += tQty
                    val amt = ((batch.targetQty * batch.unitPrice).takeIf { it > 0.0 } ?: batch.codAmount).coerceAtLeast(0.0)
                    bucket.subtotalAmount += amt
                }
                bucket.producedQty += batch.producedQty
                bucket.deliveredQty += batch.deliveredQty
            }
        }

        allDeliveries.forEach { deliv ->
            if (deliv.orderId in cancelledOrderIds) return@forEach
            val allocations = allocateDeliveryByItems(deliv, ordersById, prodsById)
            allocations.forEach { alloc ->
                buckets[alloc.itemKey]?.let { b ->
                    b.salesAmount += alloc.salesShare
                    b.deliveryDueAmount += alloc.dueShare
                    b.companyCourierCharge += alloc.companyFeeShare
                    b.customerCourierCharge += alloc.customerFeeShare
                }
            }
        }

        val sortedBuckets = buckets.values
            .filter { p ->
                filterQuery.isEmpty() || p.displayName.lowercase().contains(filterQuery)
            }
            .sortedByDescending { maxOf(it.orderedQty, it.linkedTargetProdQty) + it.standaloneTargetProdQty }

        var totalOrdered = 0.0
        var totalProduced = 0.0
        var totalDelivered = 0.0
        var totalDueQty = 0.0
        var totalOrderVal = 0.0
        var totalSales = 0.0
        var totalPayDue = 0.0
        var totalSubtotal = 0.0
        var totalCost = 0.0
        var totalGrossProfitSum = 0.0
        var totalPercentProfitSum = 0.0
        var totalCollected = 0.0
        var totalCompanyCourier = 0.0
        var totalCustomerCourier = 0.0

        val rows = sortedBuckets.map { p ->
            val effectiveTarget = maxOf(p.orderedQty, p.linkedTargetProdQty) + p.standaloneTargetProdQty
            val orderDueQty = (effectiveTarget - p.deliveredQty).coerceAtLeast(0.0)
            val payDue = p.deliveryDueAmount
            val itemNetBalance = p.estCollectedAmount - p.companyCourierCharge
            val itemGrossProfit = p.resolvedGrossProfit
            val itemNetProfit = itemGrossProfit - p.companyCourierCharge
            val hasProfitBasis = p.costAmount > 0.01 || p.percentBasedGrossProfit > 0.009 || p.profitSources.isNotEmpty()

            totalOrdered += effectiveTarget
            totalProduced += p.producedQty
            totalDelivered += p.deliveredQty
            totalDueQty += orderDueQty
            totalOrderVal += p.orderAmount
            totalSales += p.salesAmount
            totalPayDue += payDue
            totalSubtotal += p.subtotalAmount
            totalCost += p.costAmount
            totalGrossProfitSum += itemGrossProfit
            totalPercentProfitSum += p.percentBasedGrossProfit
            totalCollected += p.estCollectedAmount
            totalCompanyCourier += p.companyCourierCharge
            totalCustomerCourier += p.customerCourierCharge

            val netProfitCell = buildString {
                append(DateKeyUtils.formatCurrency(itemNetBalance))
                if (hasProfitBasis) {
                    val srcTag = if (p.percentBasedGrossProfit > 0.009) {
                        val lbl = if (p.profitSources.size > 1) ProfitSource.MIXED.label else p.profitSources.firstOrNull()?.label ?: "%"
                        " ($lbl)"
                    } else ""
                    append("\nProfit$srcTag: ${DateKeyUtils.formatCurrency(itemNetProfit)}")
                }
            }

            ReportTableRow(
                cells = listOf(
                    "${p.displayName} (${p.unit})\n${p.orderIds.size} order(s) • Tap for Item Ledger",
                    "Ord: ${DateKeyUtils.formatQty(effectiveTarget)}\nProd: ${DateKeyUtils.formatQty(p.producedQty)} • Deliv: ${DateKeyUtils.formatQty(p.deliveredQty)}",
                    "${DateKeyUtils.formatQty(orderDueQty)} ${p.unit}",
                    "Deliv Sell: ${DateKeyUtils.formatCurrency(p.salesAmount)}" +
                        (if (p.orderAmount > 0.0) "\nOrd: ${DateKeyUtils.formatCurrency(p.orderAmount)}" else "") +
                        "\nColl: ${DateKeyUtils.formatCurrency(p.estCollectedAmount)}" +
                        (if (p.costAmount > 0.01) "\nCost: ${DateKeyUtils.formatCurrency(p.costAmount)}" else "") +
                        (if (p.percentBasedGrossProfit > 0.009) "\nSell % Profit: ${DateKeyUtils.formatCurrency(p.percentBasedGrossProfit)}" else ""),
                    DateKeyUtils.formatCurrency(payDue),
                    "Own: ${DateKeyUtils.formatCurrency(p.companyCourierCharge)}\nCust: ${DateKeyUtils.formatCurrency(p.customerCourierCharge)}",
                    netProfitCell
                ),
                statusBadge = if (orderDueQty > 0.0 || payDue > 0.01) "Due" else "Clear",
                highlightWarning = orderDueQty > 0.0 || payDue > 0.01,
                drillItemKey = p.key
            )
        }

        val totalNetBalance = totalCollected - totalCompanyCourier
        val totalGrossProfit = totalGrossProfitSum
        val totalNetProfit = totalGrossProfit - totalCompanyCourier

        val summaryText = buildString {
            appendLine("*DailyOps - Product & Item-Wise Accounting*")
            appendLine("Items: ${sortedBuckets.size}")
            appendLine("Ordered: ${DateKeyUtils.formatQty(totalOrdered)} | Produced: ${DateKeyUtils.formatQty(totalProduced)} | Delivered: ${DateKeyUtils.formatQty(totalDelivered)} | Qty Due: ${DateKeyUtils.formatQty(totalDueQty)}")
            val pctNote = if (totalPercentProfitSum > 0.009) " (incl. Sell %: ${DateKeyUtils.formatCurrency(totalPercentProfitSum)})" else ""
            appendLine("Deliv Sell: ${DateKeyUtils.formatCurrency(totalSales)} | Order Value: ${DateKeyUtils.formatCurrency(totalOrderVal)} | Item Cost: ${DateKeyUtils.formatCurrency(totalCost)}")
            appendLine("Gross Profit: ${DateKeyUtils.formatCurrency(totalGrossProfit)}$pctNote | Net Profit (After Courier): ${DateKeyUtils.formatCurrency(totalNetProfit)}")
            appendLine("Collected: ${DateKeyUtils.formatCurrency(totalCollected)} | Deliv Due: ${DateKeyUtils.formatCurrency(totalPayDue)}")
            appendLine("Courier Charge — Own Paid: ${DateKeyUtils.formatCurrency(totalCompanyCourier)} | Customer Pays: ${DateKeyUtils.formatCurrency(totalCustomerCourier)}")
            appendLine("Net Account Balance: ${DateKeyUtils.formatCurrency(totalNetBalance)}")
            if (rows.isNotEmpty()) {
                appendLine()
                rows.take(25).forEachIndexed { i, r ->
                    appendLine("${i + 1}. ${r.cells[0].replace("\n", " | ")} | ${r.cells[1].replace("\n", " ")} | Due ${r.cells[2]}")
                    appendLine("   ${r.cells[3].replace("\n", " | ")} | Deliv Due ${r.cells[4]} | Courier(${r.cells[5].replace("\n", ", ")}) | ${r.cells[6].replace("\n", " | ")}")
                }
            }
        }.trim()

        return ReportDocument(
            mode = ReportMode.PRODUCT_WISE,
            title = "Item-Wise Accounting Summary",
            scopeLabel = if (filterQuery.isBlank()) "All Items (${sortedBuckets.size})" else "Filter: \"$filterQuery\" (${sortedBuckets.size})",
            generatedAtLabel = "Generated $generatedAt",
            kpis = listOf(
                ReportMetricKpi("Items", "${sortedBuckets.size}"),
                ReportMetricKpi("Ordered Qty", DateKeyUtils.formatQty(totalOrdered)),
                ReportMetricKpi("Delivered / Due", "${DateKeyUtils.formatQty(totalDelivered)} / ${DateKeyUtils.formatQty(totalDueQty)}"),
                ReportMetricKpi("Deliv Sell", DateKeyUtils.formatCurrency(totalSales)),
                ReportMetricKpi("Order Value", DateKeyUtils.formatCurrency(totalOrderVal)),
                ReportMetricKpi("Item Cost", DateKeyUtils.formatCurrency(totalCost)),
                ReportMetricKpi("Gross Profit", DateKeyUtils.formatCurrency(totalGrossProfit)),
                ReportMetricKpi("Net Profit", DateKeyUtils.formatCurrency(totalNetProfit)),
                ReportMetricKpi("Collected", DateKeyUtils.formatCurrency(totalCollected)),
                ReportMetricKpi("Deliv Due", DateKeyUtils.formatCurrency(totalPayDue)),
                ReportMetricKpi("Courier (Own)", DateKeyUtils.formatCurrency(totalCompanyCourier))
            ),
            columnHeaders = listOf("Item", "Qty (Ord/Prod/Deliv)", "Qty Due", "Deliv Sell / Coll", "Deliv Due", "Courier (Own/Cust)", "Net Bal / Profit"),
            columnWeights = listOf(1.6f, 1.3f, 0.8f, 1.25f, 0.85f, 1.1f, 1.1f),
            rows = rows,
            totalsRow = listOf(
                "TOTAL (${sortedBuckets.size})",
                "Ord ${DateKeyUtils.formatQty(totalOrdered)} / Del ${DateKeyUtils.formatQty(totalDelivered)}",
                DateKeyUtils.formatQty(totalDueQty),
                "Sell ${DateKeyUtils.formatCurrency(totalSales)} / Ord ${DateKeyUtils.formatCurrency(totalOrderVal)}",
                DateKeyUtils.formatCurrency(totalPayDue),
                "Own ${DateKeyUtils.formatCurrency(totalCompanyCourier)} / Cust ${DateKeyUtils.formatCurrency(totalCustomerCourier)}",
                "Bal ${DateKeyUtils.formatCurrency(totalNetBalance)} | Profit ${DateKeyUtils.formatCurrency(totalNetProfit)}"
            ),
            textSummary = summaryText,
            fileBaseName = "DailyOps_ProductWise_$stamp"
        )
    }

    private fun buildSingleItemReport(
        item: ReportItemOption,
        useDateRange: Boolean,
        rawStart: String,
        rawEnd: String,
        generatedAt: String,
        stamp: String,
        filterQuery: String,
        itemOrders: List<CustomerOrder>,
        itemProds: List<ProductionBatch>,
        itemDelivs: List<DeliveryRecord>,
        profitLookupIndex: OrderProfitResolver.LookupIndex = OrderProfitResolver.LookupIndex()
    ): ReportDocument {
        val (fromDate, toDate) = if (rawStart <= rawEnd) rawStart to rawEnd else rawEnd to rawStart

        val activeOrders = itemOrders
            .filter { it.orderStatus != OrderStatus.CANCELLED }
            .let { list -> if (useDateRange) list.filter { it.dateKey in fromDate..toDate } else list }
            .sortedByDescending { it.dateKey }

        val activeOrderIds = activeOrders.map { it.id }.toSet()
        val cancelledOrderIds = itemOrders.filter { it.orderStatus == OrderStatus.CANCELLED }.map { it.id }.toSet()

        val activeProds = itemProds
            .filter { it.orderId !in cancelledOrderIds }
            .let { list ->
                if (useDateRange) {
                    list.filter {
                        it.dateKey in fromDate..toDate ||
                            it.orderId in activeOrderIds ||
                            it.productionRuns.any { r -> (DateKeyUtils.normalizeDateKey(r.runDate) ?: r.runDate) in fromDate..toDate }
                    }
                } else {
                    list
                }
            }

        val activeDelivs = itemDelivs
            .filter { it.orderId !in cancelledOrderIds }
            .let { list ->
                if (useDateRange) {
                    list.filter { d ->
                        val condDate = DateKeyUtils.normalizeDateKey(d.conditionReceivedDate) ?: d.conditionReceivedDate
                        d.dateKey in fromDate..toDate ||
                            d.orderId in activeOrderIds ||
                            (d.conditionEnabled && d.conditionReceived && condDate in fromDate..toDate)
                    }
                } else {
                    list
                }
            }

        val ordersById = activeOrders.associateBy { it.id }
        val prodsById = activeProds.associateBy { it.id }
        val batchesByOrderId = activeProds.filter { it.orderId.isNotBlank() }.associateBy { it.orderId }
        val delivsById = activeDelivs.associateBy { it.id }
        val delivsByOrderId = activeDelivs.filter { it.orderId.isNotBlank() }.groupBy { it.orderId }
        val delivsByProdId = activeDelivs.filter { it.productionId.isNotBlank() }.groupBy { it.productionId }

        fun resolveBatchDelivs(batch: ProductionBatch?, orderId: String): List<DeliveryRecord> {
            val fromIds = batch?.effectiveDeliveryIds?.mapNotNull { delivsById[it] }.orEmpty()
            val fromProd = batch?.let { delivsByProdId[it.id] }.orEmpty()
            val fromOrder = orderId.takeIf { it.isNotBlank() }?.let { delivsByOrderId[it] }.orEmpty()
            return (fromIds + fromProd + fromOrder).distinctBy { it.id }
        }

        fun itemCourierSharesForDelivs(delivs: List<DeliveryRecord>): Pair<Double, Double> {
            var ownSum = 0.0
            var custSum = 0.0
            delivs.forEach { d ->
                val allocs = allocateDeliveryByItems(d, ordersById, prodsById)
                val matching = allocs.filter { it.itemKey == item.key }
                if (matching.isNotEmpty()) {
                    ownSum += matching.sumOf { it.companyFeeShare }
                    custSum += matching.sumOf { it.customerFeeShare }
                } else if (allocs.isEmpty() && d.deliveryFee > 0.0) {
                    ownSum += d.companyCourierCharge
                    custSum += d.customerCourierCharge
                }
            }
            return ownSum to custSum
        }

        fun itemSalesAndDueForDelivs(delivs: List<DeliveryRecord>): Pair<Double, Double> {
            var salesSum = 0.0
            var dueSum = 0.0
            delivs.forEach { d ->
                val allocs = allocateDeliveryByItems(d, ordersById, prodsById)
                val matching = allocs.filter { it.itemKey == item.key }
                if (matching.isNotEmpty()) {
                    salesSum += matching.sumOf { it.salesShare }
                    dueSum += matching.sumOf { it.dueShare }
                }
            }
            return salesSum to dueSum
        }

        val rows = mutableListOf<ReportTableRow>()
        val linkedBatchIds = mutableSetOf<String>()
        var totalOrderedQty = 0.0
        var totalProducedQty = 0.0
        var totalDeliveredQty = 0.0
        var totalBilled = 0.0
        var totalSubtotal = 0.0
        var totalCost = 0.0
        var totalGrossProfit = 0.0
        var totalPercentProfit = 0.0
        var totalCollected = 0.0
        var totalOwnCourier = 0.0
        var totalCustCourier = 0.0

        activeOrders.forEach { order ->
            val batch = batchesByOrderId[order.id]
            if (batch != null) linkedBatchIds.add(batch.id)
            val delivs = resolveBatchDelivs(batch, order.id)
            val items = order.effectiveItems
            val orderLineSum = items.filter { !it.gift }.sumOf {
                if (it.lineTotal > 0.0) it.lineTotal else it.quantity * it.unitPrice
            }.takeIf { it > 0.0 } ?: order.totalAmount
            val nonGiftCount = items.count { !it.gift }.coerceAtLeast(1)
            val orderProfitRes = OrderProfitResolver.resolveOrderWithIndex(order, profitLookupIndex)

            val matchedLines = items.withIndex().filter { (_, line) ->
                normalizeItemKey(line.itemName, line.unit) == item.key
            }
            if (matchedLines.isEmpty()) return@forEach

            val (orderOwnFee, orderCustFee) = itemCourierSharesForDelivs(delivs)
            val (orderDelivSell, orderDelivDue) = itemSalesAndDueForDelivs(delivs)
            val feeSplitOwn = orderOwnFee / matchedLines.size
            val feeSplitCust = orderCustFee / matchedLines.size
            val delivSellSplit = orderDelivSell / matchedLines.size
            val delivDueSplit = orderDelivDue / matchedLines.size

            val chqNumPart = if (order.lastChequeNumber.isNotBlank()) " • Cheque #${order.lastChequeNumber}" else ""
            val byPart = if (order.lastCollectedBy.isNotBlank()) " • by ${order.lastCollectedBy}" else ""
            val chqPersonPart = if (order.lastChequePersonName.isNotBlank() &&
                !order.lastChequePersonName.equals(order.lastCollectedBy, ignoreCase = true)
            ) {
                " • Dep: ${order.lastChequePersonName}"
            } else {
                ""
            }
            val payInfo = if (order.lastPaymentMethod.isNotBlank() || order.lastPaidDate.isNotBlank() || order.lastChequeNumber.isNotBlank()) {
                "\n${listOfNotNull(order.lastPaidDate.takeIf { it.isNotBlank() }, order.lastPaymentMethod.takeIf { it.isNotBlank() }).joinToString(" • ")}$chqNumPart$byPart$chqPersonPart"
            } else ""

            matchedLines.forEach { (idx, line) ->
                val matchedProdLine = batch?.items?.let { pItems ->
                    pItems.firstOrNull {
                        it.itemName.trim().equals(line.itemName.trim(), ignoreCase = true)
                    } ?: pItems.getOrNull(idx)
                }
                val itemProd = when {
                    matchedProdLine != null -> matchedProdLine.producedQty
                    items.size == 1 && batch != null -> batch.producedQty
                    else -> 0.0
                }
                val itemDeliv = when {
                    matchedProdLine != null && matchedProdLine.deliveredQty > 0.0 -> matchedProdLine.deliveredQty
                    items.size == 1 && batch != null && batch.deliveredQty > 0.0 -> batch.deliveredQty
                    else -> 0.0
                }
                val prodSteps = buildItemRunStepsText(batch, line.itemName, line.quantity, itemProd, line.unit)
                val delivSteps = buildItemDeliveryStepsText(delivs, line.itemName, items.size, line.quantity, itemDeliv, line.unit, includeMediaForSingle = true)

                val matchesFilter = filterQuery.isEmpty() ||
                    order.customerName.lowercase().contains(filterQuery) ||
                    order.customerPhone.lowercase().contains(filterQuery) ||
                    order.dateKey.contains(filterQuery) ||
                    line.itemSize.lowercase().contains(filterQuery) ||
                    line.brandType.lowercase().contains(filterQuery) ||
                    delivSteps.lowercase().contains(filterQuery)
                if (!matchesFilter) return@forEach

                val lineAmt = if (line.gift) 0.0 else if (line.lineTotal > 0.0) line.lineTotal else line.quantity * line.unitPrice
                val ratio = when {
                    line.gift -> 0.0
                    orderLineSum > 0.0 -> (lineAmt / orderLineSum).coerceIn(0.0, 1.0)
                    else -> 1.0 / nonGiftCount
                }
                val itemOrdAmt = if (line.gift) 0.0 else if (order.totalAmount > 0.0) order.totalAmount * ratio else lineAmt
                val itemSub = if (line.gift) 0.0 else if (order.effectiveSubtotalAmount > 0.0) order.effectiveSubtotalAmount * ratio else lineAmt
                val lineRes = orderProfitRes.lines.getOrNull(idx)
                val itemCost = lineRes?.explicitCostAmount
                    ?: if (line.costTotal > 0.0) line.costTotal else order.effectiveCostAmount * ratio
                val itemGross = lineRes?.grossProfitAmount ?: 0.0
                val isPctSource = lineRes != null &&
                    lineRes.source != ProfitSource.NONE &&
                    lineRes.source != ProfitSource.LINE_COST &&
                    lineRes.source != ProfitSource.ORDER_COST
                val itemPctGross = if (isPctSource) itemGross else 0.0
                val itemPaid = if (line.gift) 0.0 else order.effectivePaidAmount * ratio
                val itemBilled = if (line.gift) 0.0 else delivSellSplit
                val itemPayDue = if (line.gift) 0.0 else delivDueSplit
                val itemNetBal = itemPaid - feeSplitOwn
                val itemNetProfit = itemGross - feeSplitOwn
                val hasLineProfit = itemCost > 0.01 || itemPctGross > 0.009 || (lineRes != null && lineRes.source != ProfitSource.NONE)
                val qtyDue = (line.quantity - itemDeliv).coerceAtLeast(0.0)

                totalOrderedQty += line.quantity
                totalProducedQty += itemProd
                totalDeliveredQty += itemDeliv
                totalBilled += itemBilled
                totalSubtotal += itemSub
                totalCost += itemCost
                totalGrossProfit += itemGross
                totalPercentProfit += itemPctGross
                totalCollected += itemPaid
                totalOwnCourier += feeSplitOwn
                totalCustCourier += feeSplitCust

                val metaParts = listOfNotNull(
                    "GIFT • Free".takeIf { line.gift },
                    line.itemSize.takeIf { it.isNotBlank() },
                    line.brandType.takeIf { it.isNotBlank() },
                    order.customerPhone.takeIf { it.isNotBlank() }
                )
                val metaLine = if (metaParts.isNotEmpty()) "\n${metaParts.joinToString(" • ")}" else ""
                val hasPending = itemPayDue > 0.009 || qtyDue > 0.001

                rows.add(
                    ReportTableRow(
                        cells = listOf(
                            "${order.dateKey} • ${order.customerName.ifBlank { "Walk-in" }}$metaLine",
                            "Ord: ${DateKeyUtils.formatQty(line.quantity)} ${line.unit}\n$prodSteps",
                            delivSteps,
                            (if (line.gift) "৳0 (GIFT • Free)" else DateKeyUtils.formatCurrency(itemBilled)) +
                                (if (!line.gift && itemOrdAmt > 0.0) "\nOrd: ${DateKeyUtils.formatCurrency(itemOrdAmt)}" else "") +
                                (if (itemCost > 0.01) "\nCost: ${DateKeyUtils.formatCurrency(itemCost)}" else "") +
                                (if (itemPctGross > 0.009 && lineRes != null) "\n${lineRes.source.label}: ${DateKeyUtils.formatQty(lineRes.appliedProfitPercent)}%" else ""),
                            "${DateKeyUtils.formatCurrency(itemPaid)}$payInfo",
                            "Own: ${DateKeyUtils.formatCurrency(feeSplitOwn)}\nCust: ${DateKeyUtils.formatCurrency(feeSplitCust)}",
                            "Net: ${DateKeyUtils.formatCurrency(itemNetBal)}\nDeliv Due: ${DateKeyUtils.formatCurrency(itemPayDue)}" +
                                if (hasLineProfit) "\nProfit: ${DateKeyUtils.formatCurrency(itemNetProfit)}" else ""
                        ),
                        statusBadge = if (hasPending) "Due" else "Clear",
                        highlightWarning = hasPending
                    )
                )
            }
        }

        // Standalone batches containing this item
        activeProds.filter { it.id !in linkedBatchIds }.forEach { batch ->
            val delivs = resolveBatchDelivs(batch, batch.orderId)
            val (batchOwnFee, batchCustFee) = itemCourierSharesForDelivs(delivs)
            val (batchDelivSell, batchDelivDue) = itemSalesAndDueForDelivs(delivs)
            if (batch.items.isNotEmpty()) {
                val matched = batch.items.filter { normalizeItemKey(it.itemName, it.unit) == item.key }
                if (matched.isEmpty()) return@forEach
                val feeOwn = batchOwnFee / matched.size
                val feeCust = batchCustFee / matched.size
                val sellSplit = batchDelivSell / matched.size
                val dueSplit = batchDelivDue / matched.size
                matched.forEach { pLine ->
                    val prodSteps = buildItemRunStepsText(batch, pLine.itemName, pLine.targetQty, pLine.producedQty, pLine.unit)
                    val delivSteps = buildItemDeliveryStepsText(delivs, pLine.itemName, batch.items.size, pLine.targetQty, pLine.deliveredQty, pLine.unit, includeMediaForSingle = true)
                    val matchesFilter = filterQuery.isEmpty() ||
                        batch.customerName.lowercase().contains(filterQuery) ||
                        batch.dateKey.contains(filterQuery) ||
                        delivSteps.lowercase().contains(filterQuery)
                    if (!matchesFilter) return@forEach
                    val estAmt = if (pLine.gift) 0.0 else pLine.targetQty * pLine.unitPrice
                    val delivBilled = if (pLine.gift) 0.0 else sellSplit
                    val delivDue = if (pLine.gift) 0.0 else dueSplit
                    val qtyDue = (pLine.targetQty - pLine.deliveredQty).coerceAtLeast(0.0)
                    totalOrderedQty += pLine.targetQty
                    totalProducedQty += pLine.producedQty
                    totalDeliveredQty += pLine.deliveredQty
                    totalBilled += delivBilled
                    totalSubtotal += estAmt
                    totalOwnCourier += feeOwn
                    totalCustCourier += feeCust

                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                "${batch.dateKey} • ${batch.customerName.ifBlank { "Stock Batch" }} (Batch)" +
                                    if (pLine.gift) "\nGIFT • Free" else "",
                                "Ord: ${DateKeyUtils.formatQty(pLine.targetQty)} ${pLine.unit}\n$prodSteps",
                                delivSteps,
                                if (pLine.gift) "৳0 (GIFT • Free)" else DateKeyUtils.formatCurrency(delivBilled),
                                "৳0",
                                "Own: ${DateKeyUtils.formatCurrency(feeOwn)}\nCust: ${DateKeyUtils.formatCurrency(feeCust)}",
                                "Net: ${DateKeyUtils.formatCurrency(-feeOwn)}\nDeliv Due: ${DateKeyUtils.formatCurrency(delivDue)}"
                            ),
                            statusBadge = if (qtyDue > 0.001 || delivDue > 0.009) "Due" else "Clear",
                            highlightWarning = qtyDue > 0.001 || delivDue > 0.009
                        )
                    )
                }
            } else if (normalizeItemKey(batch.productName, batch.unit) == item.key) {
                val prodSteps = buildItemRunStepsText(batch, batch.productName, batch.targetQty, batch.producedQty, batch.unit)
                val delivSteps = buildItemDeliveryStepsText(delivs, batch.productName, 1, batch.targetQty, batch.deliveredQty, batch.unit, includeMediaForSingle = true)
                val matchesFilter = filterQuery.isEmpty() ||
                    batch.customerName.lowercase().contains(filterQuery) ||
                    batch.dateKey.contains(filterQuery) ||
                    delivSteps.lowercase().contains(filterQuery)
                if (matchesFilter) {
                    val estAmt = (batch.targetQty * batch.unitPrice).takeIf { it > 0.0 } ?: batch.codAmount
                    val qtyDue = (batch.targetQty - batch.deliveredQty).coerceAtLeast(0.0)
                    totalOrderedQty += batch.targetQty
                    totalProducedQty += batch.producedQty
                    totalDeliveredQty += batch.deliveredQty
                    totalBilled += batchDelivSell
                    totalSubtotal += estAmt
                    totalOwnCourier += batchOwnFee
                    totalCustCourier += batchCustFee

                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                "${batch.dateKey} • ${batch.customerName.ifBlank { "Stock Batch" }} (Batch)",
                                "Ord: ${DateKeyUtils.formatQty(batch.targetQty)} ${batch.unit}\n$prodSteps",
                                delivSteps,
                                DateKeyUtils.formatCurrency(batchDelivSell),
                                "৳0",
                                "Own: ${DateKeyUtils.formatCurrency(batchOwnFee)}\nCust: ${DateKeyUtils.formatCurrency(batchCustFee)}",
                                "Net: ${DateKeyUtils.formatCurrency(-batchOwnFee)}\nDeliv Due: ${DateKeyUtils.formatCurrency(batchDelivDue)}"
                            ),
                            statusBadge = if (qtyDue > 0.001 || batchDelivDue > 0.009) "Due" else "Clear",
                            highlightWarning = qtyDue > 0.001 || batchDelivDue > 0.009
                        )
                    )
                }
            }
        }

        val totalPayDue = itemSalesAndDueForDelivs(activeDelivs).second
        val totalQtyDue = (totalOrderedQty - totalDeliveredQty).coerceAtLeast(0.0)
        val netAccountBalance = totalCollected - totalOwnCourier
        val itemGrossProfit = totalGrossProfit
        val itemNetProfit = itemGrossProfit - totalOwnCourier
        val periodLabel = if (useDateRange) "$fromDate to $toDate" else "All Dates"

        val summaryText = buildString {
            appendLine("*DailyOps - Item Accounting Statement*")
            appendLine("Item: ${item.itemName} (${item.unit}) | Period: $periodLabel")
            appendLine("Orders: ${activeOrders.size} | Ordered: ${DateKeyUtils.formatQty(totalOrderedQty)} ${item.unit} | Produced: ${DateKeyUtils.formatQty(totalProducedQty)} | Delivered: ${DateKeyUtils.formatQty(totalDeliveredQty)} | Qty Due: ${DateKeyUtils.formatQty(totalQtyDue)}")
            appendLine("Total Billed: ${DateKeyUtils.formatCurrency(totalBilled)} | Sales (Excl. Tax): ${DateKeyUtils.formatCurrency(totalSubtotal)} | Item Cost: ${DateKeyUtils.formatCurrency(totalCost)}")
            val pctNote = if (totalPercentProfit > 0.009) " (incl. Sell %: ${DateKeyUtils.formatCurrency(totalPercentProfit)})" else ""
            appendLine("Gross Profit: ${DateKeyUtils.formatCurrency(itemGrossProfit)}$pctNote | Net Profit (After Courier): ${DateKeyUtils.formatCurrency(itemNetProfit)}")
            appendLine("Collected: ${DateKeyUtils.formatCurrency(totalCollected)} | Pay Due: ${DateKeyUtils.formatCurrency(totalPayDue)}")
            appendLine("Courier Charge — Own Paid: ${DateKeyUtils.formatCurrency(totalOwnCourier)} | Customer Pays: ${DateKeyUtils.formatCurrency(totalCustCourier)}")
            appendLine("Net Item Account Balance (Collected - Own Courier): ${DateKeyUtils.formatCurrency(netAccountBalance)}")
            if (rows.isNotEmpty()) {
                appendLine()
                appendLine("Step-by-Step Item Ledger (${rows.size}):")
                rows.take(40).forEachIndexed { i, r ->
                    appendLine("${i + 1}. ${r.cells[0].replace("\n", " | ")}")
                    appendLine("   ${r.cells[1].replace("\n", " | ")}")
                    appendLine("   Deliv: ${r.cells[2].replace("\n", " | ")}")
                    appendLine("   Bill ${r.cells[3].replace("\n", " ")} | Coll ${r.cells[4].replace("\n", " ")} | Courier(${r.cells[5].replace("\n", ", ")}) | ${r.cells[6].replace("\n", " | ")}")
                }
            }
        }.trim()

        val safeItemFile = item.itemName
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .ifBlank { "Item" }
            .take(28)

        return ReportDocument(
            mode = ReportMode.PRODUCT_WISE,
            title = "Item Ledger — ${item.itemName} (${item.unit})",
            scopeLabel = "Item: ${item.itemName} (${item.unit}) • $periodLabel",
            generatedAtLabel = "Generated $generatedAt",
            kpis = listOf(
                ReportMetricKpi("Orders", "${activeOrders.size}"),
                ReportMetricKpi("Ord / Deliv", "${DateKeyUtils.formatQty(totalOrderedQty)} / ${DateKeyUtils.formatQty(totalDeliveredQty)}"),
                ReportMetricKpi("Deliv Sell", DateKeyUtils.formatCurrency(totalBilled)),
                ReportMetricKpi("Item Cost", DateKeyUtils.formatCurrency(totalCost)),
                ReportMetricKpi("Gross Profit", DateKeyUtils.formatCurrency(itemGrossProfit)),
                ReportMetricKpi("Net Profit", DateKeyUtils.formatCurrency(itemNetProfit)),
                ReportMetricKpi("Collected", DateKeyUtils.formatCurrency(totalCollected)),
                ReportMetricKpi("Deliv Due", DateKeyUtils.formatCurrency(totalPayDue)),
                ReportMetricKpi("Courier (Own)", DateKeyUtils.formatCurrency(totalOwnCourier))
            ),
            columnHeaders = listOf("Date / Customer", "Order & Prod Steps", "Delivery & Courier", "Deliv Sell", "Est. Paid", "Courier (Own/Cust)", "Net Bal / Profit"),
            columnWeights = listOf(1.35f, 1.35f, 1.65f, 0.9f, 0.95f, 1.05f, 1.1f),
            rows = rows,
            totalsRow = listOf(
                "TOTAL (${rows.size} entries)",
                "Ord ${DateKeyUtils.formatQty(totalOrderedQty)} / Prod ${DateKeyUtils.formatQty(totalProducedQty)}",
                "Deliv ${DateKeyUtils.formatQty(totalDeliveredQty)} / Due ${DateKeyUtils.formatQty(totalQtyDue)}",
                DateKeyUtils.formatCurrency(totalBilled),
                DateKeyUtils.formatCurrency(totalCollected),
                "Own ${DateKeyUtils.formatCurrency(totalOwnCourier)} / Cust ${DateKeyUtils.formatCurrency(totalCustCourier)}",
                "Profit ${DateKeyUtils.formatCurrency(itemNetProfit)} | Due ${DateKeyUtils.formatCurrency(totalPayDue)}"
            ),
            textSummary = summaryText,
            fileBaseName = "DailyOps_Item_${safeItemFile}_$stamp"
        )
    }

    private fun buildSingleCustomerReport(
        customer: ReportCustomerOption,
        useDateRange: Boolean,
        rawStart: String,
        rawEnd: String,
        generatedAt: String,
        stamp: String,
        filterQuery: String,
        custOrders: List<CustomerOrder>,
        custProds: List<ProductionBatch>,
        custDelivs: List<DeliveryRecord>,
        profitLookupIndex: OrderProfitResolver.LookupIndex = OrderProfitResolver.LookupIndex()
    ): ReportDocument {
        val (fromDate, toDate) = if (rawStart <= rawEnd) rawStart to rawEnd else rawEnd to rawStart

        val activeOrders = custOrders
            .filter { it.orderStatus != OrderStatus.CANCELLED }
            .let { list -> if (useDateRange) list.filter { it.dateKey in fromDate..toDate } else list }
            .sortedByDescending { it.dateKey }

        val activeOrderIds = activeOrders.map { it.id }.toSet()
        val cancelledOrderIds = custOrders.filter { it.orderStatus == OrderStatus.CANCELLED }.map { it.id }.toSet()

        val activeProds = custProds
            .filter { it.orderId !in cancelledOrderIds }
            .let { list ->
                if (useDateRange) {
                    list.filter {
                        it.dateKey in fromDate..toDate ||
                            it.orderId in activeOrderIds ||
                            it.productionRuns.any { r -> (DateKeyUtils.normalizeDateKey(r.runDate) ?: r.runDate) in fromDate..toDate }
                    }
                } else {
                    list
                }
            }

        val activeDelivs = custDelivs
            .filter { it.orderId !in cancelledOrderIds }
            .let { list ->
                if (useDateRange) {
                    list.filter { d ->
                        val condDate = DateKeyUtils.normalizeDateKey(d.conditionReceivedDate) ?: d.conditionReceivedDate
                        d.dateKey in fromDate..toDate ||
                            d.orderId in activeOrderIds ||
                            (d.conditionEnabled && d.conditionReceived && condDate in fromDate..toDate)
                    }
                } else {
                    list
                }
            }

        val batchesByOrderId = activeProds.filter { it.orderId.isNotBlank() }.associateBy { it.orderId }
        val delivsById = activeDelivs.associateBy { it.id }
        val delivsByOrderId = activeDelivs.filter { it.orderId.isNotBlank() }.groupBy { it.orderId }
        val delivsByProdId = activeDelivs.filter { it.productionId.isNotBlank() }.groupBy { it.productionId }

        val linkedIds = activeOrders.mapNotNull { batchesByOrderId[it.id]?.id }.toSet()
        val standaloneBatches = activeProds.filter { it.id !in linkedIds }

        val consolidated = buildConsolidatedCustomerRow(
            customerName = customer.name,
            customerPhone = customer.phone,
            customerBusinessType = customer.businessType,
            orders = activeOrders,
            standaloneBatches = standaloneBatches,
            batchesByOrderId = batchesByOrderId,
            delivsById = delivsById,
            delivsByOrderId = delivsByOrderId,
            delivsByProdId = delivsByProdId,
            itemFilterQuery = filterQuery,
            profitLookupIndex = profitLookupIndex
        )

        val rows = if (consolidated.itemsCount > 0 || (filterQuery.isEmpty() && (activeOrders.isNotEmpty() || standaloneBatches.isNotEmpty()))) {
            listOf(consolidated.row)
        } else {
            emptyList()
        }

        val totalTargetQty = consolidated.totalTargetQty
        val totalProducedQty = consolidated.totalProducedQty
        val totalDeliveredQty = consolidated.totalDeliveredQty
        val totalBilled = consolidated.totalBilled
        val totalSubtotal = consolidated.totalSubtotal
        val totalCost = consolidated.totalCost
        val grossProfit = consolidated.grossProfit
        val totalPaid = consolidated.totalPaid
        val totalDue = consolidated.totalDue
        val deliveredCount = activeDelivs.count { it.deliveryStatus == DeliveryStatus.DELIVERED }
        val remainingOrderQtyDue = (totalTargetQty - totalDeliveredQty).coerceAtLeast(0.0)
        val custCompanyCourier = activeDelivs.sumOf { it.companyCourierCharge }
        val custCustomerCourier = activeDelivs.sumOf { it.customerCourierCharge }
        val custNetBalance = totalPaid - custCompanyCourier
        val custNetProfit = grossProfit - custCompanyCourier

        val paymentHistoryEntries = activeOrders
            .flatMap { o ->
                o.paymentHistory.map { entry ->
                    val chqNumPart = if (entry.chequeNumber.isNotBlank() &&
                        !entry.referenceNote.contains(entry.chequeNumber, ignoreCase = true)
                    ) {
                        " • Cheque #${entry.chequeNumber}"
                    } else {
                        ""
                    }
                    val byPart = if (entry.collectedBy.isNotBlank()) " • by ${entry.collectedBy}" else ""
                    val chqPersonPart = if (entry.chequePersonName.isNotBlank() &&
                        !entry.chequePersonName.equals(entry.collectedBy, ignoreCase = true)
                    ) {
                        " • Dep: ${entry.chequePersonName}"
                    } else {
                        ""
                    }
                    val refPart = if (entry.referenceNote.isNotBlank()) " • ${entry.referenceNote}" else ""
                    Triple(entry.paidDate, entry.amount, "${entry.paymentMethod}$chqNumPart$byPart$chqPersonPart$refPart")
                }
            }
            .sortedByDescending { it.first }

        val scopeDetails = buildList {
            if (customer.businessType.isNotBlank()) add(customer.businessType)
            if (customer.phone.isNotBlank()) add(customer.phone)
            if (useDateRange) add("$fromDate to $toDate") else add("All Dates")
        }.joinToString(" • ")

        val summaryText = buildString {
            appendLine("*DailyOps - Customer Statement Report*")
            appendLine("Customer: ${customer.name}")
            if (customer.businessType.isNotBlank()) appendLine("Business Type: ${customer.businessType}")
            if (customer.phone.isNotBlank()) appendLine("Phone: ${customer.phone}")
            if (customer.address.isNotBlank()) appendLine("Address: ${customer.address}")
            appendLine("Period: ${if (useDateRange) "$fromDate to $toDate" else "All Dates"}")
            appendLine("Orders: ${activeOrders.size} | Items: ${consolidated.itemsCount} | Total Billed: ${DateKeyUtils.formatCurrency(totalBilled)}")
            val pctNote = if (consolidated.percentBasedGrossProfit > 0.009) " (incl. Sell %: ${DateKeyUtils.formatCurrency(consolidated.percentBasedGrossProfit)})" else ""
            appendLine("Sales (Excl. Tax): ${DateKeyUtils.formatCurrency(totalSubtotal)} | Item Cost: ${DateKeyUtils.formatCurrency(totalCost)} | Gross Profit: ${DateKeyUtils.formatCurrency(grossProfit)}$pctNote | Net Profit (After Courier): ${DateKeyUtils.formatCurrency(custNetProfit)}")
            appendLine("Collected: ${DateKeyUtils.formatCurrency(totalPaid)} | Pay Due: ${DateKeyUtils.formatCurrency(totalDue)}")
            appendLine("Courier Charge — Own Paid: ${DateKeyUtils.formatCurrency(custCompanyCourier)} | Customer Pays: ${DateKeyUtils.formatCurrency(custCustomerCourier)}")
            appendLine("Net Account Balance: ${DateKeyUtils.formatCurrency(custNetBalance)}")
            appendLine("Order Qty: ${DateKeyUtils.formatQty(totalTargetQty)} | Produced: ${DateKeyUtils.formatQty(totalProducedQty)} | Delivered: ${DateKeyUtils.formatQty(totalDeliveredQty)} | Order Due Qty: ${DateKeyUtils.formatQty(remainingOrderQtyDue)}")
            appendLine("Dispatches: $deliveredCount / ${activeDelivs.size} Delivered")
            if (paymentHistoryEntries.isNotEmpty()) {
                appendLine()
                appendLine("Payment History:")
                paymentHistoryEntries.take(15).forEach { (pDate, pAmt, pInfo) ->
                    appendLine("• $pDate: ${DateKeyUtils.formatCurrency(pAmt)} via $pInfo")
                }
            }
            if (rows.isNotEmpty()) {
                val r = rows.first()
                appendLine()
                appendLine("All Items & Order Details (${consolidated.itemsCount}):")
                appendLine(r.cells[1])
                appendLine()
                appendLine("Production & Delivery Details:")
                appendLine(r.cells[6])
            }
        }.trim()

        val safeCustomerFile = customer.name
            .replace(Regex("[^a-zA-Z0-9]+"), "_")
            .trim('_')
            .ifBlank { "Customer" }
            .take(28)

        return ReportDocument(
            mode = ReportMode.CUSTOMER_WISE,
            title = "Customer Report — ${customer.name}",
            scopeLabel = scopeDetails.ifBlank { customer.name },
            generatedAtLabel = "Generated $generatedAt",
            kpis = listOf(
                ReportMetricKpi("Orders", "${activeOrders.size}"),
                ReportMetricKpi("Deliv Sell", DateKeyUtils.formatCurrency(totalBilled)),
                ReportMetricKpi("Order Value", DateKeyUtils.formatCurrency(consolidated.totalOrderAmount)),
                ReportMetricKpi("Item Cost", DateKeyUtils.formatCurrency(totalCost)),
                ReportMetricKpi("Gross Profit", DateKeyUtils.formatCurrency(grossProfit)),
                ReportMetricKpi("Net Profit", DateKeyUtils.formatCurrency(custNetProfit)),
                ReportMetricKpi("Collected", DateKeyUtils.formatCurrency(totalPaid)),
                ReportMetricKpi("Courier (Own)", DateKeyUtils.formatCurrency(custCompanyCourier)),
                ReportMetricKpi("Deliv Due", DateKeyUtils.formatCurrency(totalDue)),
                ReportMetricKpi("Deliv / Due Qty", "${DateKeyUtils.formatQty(totalDeliveredQty)} / ${DateKeyUtils.formatQty(remainingOrderQtyDue)}")
            ),
            columnHeaders = listOf("Customer", "All Items & Orders", "Order Qty", "Deliv Sell", "Paid (Details)", "Deliv Due", "Prod & Delivery Details"),
            columnWeights = listOf(1.2f, 1.85f, 0.85f, 0.9f, 1.0f, 0.9f, 1.9f),
            rows = rows,
            totalsRow = listOf(
                "TOTAL (${consolidated.itemsCount} items)",
                "${activeOrders.size} orders",
                DateKeyUtils.formatQty(totalTargetQty),
                DateKeyUtils.formatCurrency(totalBilled),
                DateKeyUtils.formatCurrency(totalPaid),
                DateKeyUtils.formatCurrency(totalDue),
                "Profit ${DateKeyUtils.formatCurrency(custNetProfit)} • Deliv ${DateKeyUtils.formatQty(totalDeliveredQty)}"
            ),
            textSummary = summaryText,
            fileBaseName = "DailyOps_Customer_${safeCustomerFile}_$stamp"
        )
    }
}
