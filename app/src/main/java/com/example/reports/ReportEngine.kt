package com.example.reports

import com.example.data.model.CourierChargePayer
import com.example.data.model.CustomerIdentityUtils
import com.example.data.model.CustomerOrder
import com.example.data.model.CustomerProfile
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryMedia
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.ItemCatalogUtils
import com.example.data.model.OrderStatus
import com.example.data.model.ProductionBatch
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
    val sizes: List<String> = emptyList()
) {
    val netAccountBalance: Double get() = estCollectedAmount - companyCourierCharge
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
        val customerFeeShare: Double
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
                    val v = q * dLine.unitPrice.coerceAtLeast(0.0)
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
                            rawLines.add(RawLine(k, q, q * bLine.unitPrice.coerceAtLeast(0.0)))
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
                            val v = if (oLine.lineTotal > 0.0 && sumOrderQty > 0.0) {
                                oLine.lineTotal * (q / oLine.quantity.coerceAtLeast(1.0))
                            } else {
                                q * oLine.unitPrice.coerceAtLeast(0.0)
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
                customerFeeShare = custFee * ratio
            )
        }
    }

    fun collectItemOptions(
        allOrders: List<CustomerOrder>,
        allProductions: List<ProductionBatch>,
        allDeliveries: List<DeliveryRecord>
    ): List<ReportItemOption> {
        val activeOrders = allOrders.filter { it.orderStatus != OrderStatus.CANCELLED }
        val cancelledOrderIds = allOrders.filter { it.orderStatus == OrderStatus.CANCELLED }.map { it.id }.toSet()
        val ordersById = activeOrders.associateBy { it.id }
        val prodsById = allProductions.associateBy { it.id }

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
            var estCollectedAmount: Double = 0.0,
            var companyCourierCharge: Double = 0.0,
            var customerCourierCharge: Double = 0.0
        )

        val map = linkedMapOf<String, MutableItemOpt>()

        activeOrders.forEach { order ->
            val items = order.effectiveItems
            val lineSum = items.sumOf {
                if (it.lineTotal > 0.0) it.lineTotal else it.quantity * it.unitPrice
            }.takeIf { it > 0.0 } ?: order.totalAmount
            val custKey = CustomerIdentityUtils.normalizeKey(order.customerName, order.customerPhone)

            items.forEach { line ->
                val cleanName = ItemCatalogUtils.normalizeItemName(line.itemName).ifBlank { "Unnamed Item" }
                val cleanUnit = line.unit.trim().ifBlank { "pcs" }
                val key = normalizeItemKey(cleanName, cleanUnit)
                if (key.isBlank()) return@forEach
                val opt = map.getOrPut(key) {
                    MutableItemOpt(key = key, itemName = cleanName, unit = cleanUnit)
                }
                val rawAmt = if (line.lineTotal > 0.0) line.lineTotal else line.quantity * line.unitPrice
                val ratio = if (lineSum > 0.0) (rawAmt / lineSum).coerceIn(0.0, 1.0) else (1.0 / items.size.coerceAtLeast(1))
                val itemBilled = if (order.totalAmount > 0.0) order.totalAmount * ratio else rawAmt
                val itemPaid = order.effectivePaidAmount * ratio

                opt.orderIds.add(order.id)
                if (custKey.isNotBlank()) opt.customerKeys.add(custKey)
                line.brandType.trim().takeIf { it.isNotBlank() }?.let { opt.brandTypes.add(it) }
                line.itemSize.trim().takeIf { it.isNotBlank() }?.let { opt.sizes.add(it) }
                opt.orderedQty += line.quantity.coerceAtLeast(0.0)
                opt.billedAmount += itemBilled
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
                        opt.billedAmount += (tQty * line.unitPrice.coerceAtLeast(0.0))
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
                    val estVal = (batch.targetQty * batch.unitPrice).takeIf { it > 0.0 } ?: batch.codAmount
                    opt.billedAmount += estVal.coerceAtLeast(0.0)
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
                    opt.companyCourierCharge += alloc.companyFeeShare
                    opt.customerCourierCharge += alloc.customerFeeShare
                }
            }
        }

        return map.values
            .map { opt ->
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
                    sizes = opt.sizes.sorted()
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
                opt.totalAmount += o.totalAmount
                opt.dueAmount += o.dueAmount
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

        allDeliveries.forEach { d ->
            val key = CustomerIdentityUtils.normalizeKey(d.customerName, d.customerPhone)
            if (key.isNotBlank()) {
                map.getOrPut(key) {
                    MutableOpt(
                        key = key,
                        name = d.customerName.trim().ifBlank { "Customer" },
                        phone = d.customerPhone.trim(),
                        businessType = "",
                        address = d.deliveryAddress.trim()
                    )
                }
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
                    } else if (includeMediaForSingle && sorted.size == 1) {
                        val drv = d.driverName.ifBlank { "Rider" }
                        add(if (d.vehicleNote.isNotBlank()) "$drv (${d.vehicleNote})" else drv)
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
        selectedCustomerKey: String? = null,
        selectedCustomerOption: ReportCustomerOption? = null,
        customerUseDateRange: Boolean = false,
        selectedItemKey: String? = null,
        selectedItemOption: ReportItemOption? = null,
        itemUseDateRange: Boolean = false
    ): ReportDocument {
        val generatedAt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val cleanQuery = filterQuery.trim().lowercase()
        val cleanCustomerKey = selectedCustomerKey?.trim()?.takeIf { it.isNotBlank() }
        val cleanItemKey = selectedItemKey?.trim()?.takeIf { it.isNotBlank() }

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

        val doc = when (mode) {
            ReportMode.DAILY_WISE -> buildDailyWise(
                dateKey = selectedDateKey,
                generatedAt = generatedAt,
                stamp = stamp,
                filterQuery = cleanQuery,
                allOrders = scopedOrders,
                allProductions = scopedProds,
                allDeliveries = scopedDelivs
            )

            ReportMode.DATE_WISE -> buildDateWise(
                rawStart = startDateKey,
                rawEnd = endDateKey,
                generatedAt = generatedAt,
                stamp = stamp,
                allOrders = scopedOrders,
                allProductions = scopedProds,
                allDeliveries = scopedDelivs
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
                    custDelivs = scopedDelivs
                )
            } else {
                buildCustomerWise(
                    generatedAt = generatedAt,
                    stamp = stamp,
                    filterQuery = cleanQuery,
                    allOrders = scopedOrders,
                    allProductions = scopedProds,
                    allDeliveries = scopedDelivs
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
                    itemDelivs = scopedDelivs
                )
            } else {
                buildProductWise(
                    generatedAt = generatedAt,
                    stamp = stamp,
                    filterQuery = cleanQuery,
                    allOrders = scopedOrders,
                    allProductions = scopedProds,
                    allDeliveries = scopedDelivs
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

    private fun buildDailyWise(
        dateKey: String,
        generatedAt: String,
        stamp: String,
        filterQuery: String,
        allOrders: List<CustomerOrder>,
        allProductions: List<ProductionBatch>,
        allDeliveries: List<DeliveryRecord>
    ): ReportDocument {
        val delivsById = allDeliveries.associateBy { it.id }
        val delivsByOrderId = allDeliveries.filter { it.orderId.isNotBlank() }.groupBy { it.orderId }
        val delivsByProdId = allDeliveries.filter { it.productionId.isNotBlank() }.groupBy { it.productionId }
        val ordersById = allOrders.filter { it.orderStatus != OrderStatus.CANCELLED }.associateBy { it.id }

        val dayOrders = allOrders.filter { it.dateKey == dateKey && it.orderStatus != OrderStatus.CANCELLED }
            .filter { o ->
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

        val dayDelivs = allDeliveries.filter { it.dateKey == dateKey }
        val dayConditionReceipts = allDeliveries.filter {
            it.conditionEnabled &&
                it.conditionReceived &&
                (DateKeyUtils.normalizeDateKey(it.conditionReceivedDate) ?: it.conditionReceivedDate) == dateKey
        }
        val activityDelivs = (dayDelivs + dayConditionReceipts).distinctBy { it.id }
        val dayDelivProdIds = activityDelivs.mapNotNull { it.productionId.takeIf { id -> id.isNotBlank() } }.toSet()
        val dayDelivOrderIds = activityDelivs.mapNotNull { it.orderId.takeIf { id -> id.isNotBlank() } }.toSet()

        val dayProds = allProductions.filter { batch ->
            batch.dateKey == dateKey ||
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

        fun resolveDelivs(batch: ProductionBatch?, orderId: String): List<DeliveryRecord> {
            val fromIds = batch?.effectiveDeliveryIds?.mapNotNull { delivsById[it] }.orEmpty()
            val fromProd = batch?.let { delivsByProdId[it.id] }.orEmpty()
            val fromOrder = orderId.takeIf { it.isNotBlank() }?.let { delivsByOrderId[it] }.orEmpty()
            return (fromIds + fromProd + fromOrder).distinctBy { it.id }
        }

        fun delivSummaryText(delivs: List<DeliveryRecord>, unit: String, fallback: String = "Not Sent"): String {
            if (delivs.isEmpty()) return fallback
            if (delivs.size == 1) {
                val d = delivs.first()
                val qtySuffix = if (d.totalDispatchedQty > 0.0) " (${DateKeyUtils.formatQty(d.totalDispatchedQty)} $unit)" else ""
                return "${d.deliveryStatus.label}$qtySuffix"
            }
            val totalDisp = delivs.sumOf { it.totalDispatchedQty }
            val doneCount = delivs.count { it.deliveryStatus == DeliveryStatus.DELIVERED }
            val qtyPart = if (totalDisp > 0.0) " ${DateKeyUtils.formatQty(totalDisp)}$unit" else ""
            return "${delivs.size}x$qtyPart ($doneCount/${delivs.size} Deliv)"
        }

        fun isFullyDelivered(delivs: List<DeliveryRecord>, batch: ProductionBatch?): Boolean {
            if (delivs.isEmpty()) return false
            val allDone = delivs.all { it.deliveryStatus == DeliveryStatus.DELIVERED }
            val qtyCovered = batch == null || batch.deliveredQty <= 0.0 || batch.deliveredQty >= batch.targetQty - 0.001
            return allDone && qtyCovered
        }

        val rows = mutableListOf<ReportTableRow>()
        val linkedBatchIds = mutableSetOf<String>()
        val includedOrderIds = mutableSetOf<String>()

        fun appendOrderRows(order: CustomerOrder, batch: ProductionBatch?, isCarryOverActivity: Boolean) {
            includedOrderIds.add(order.id)
            if (batch != null) linkedBatchIds.add(batch.id)
            val delivs = resolveDelivs(batch, order.id)
            val delivBadge = delivSummaryText(delivs, order.unit, "Not Sent")
            val allDelivDone = isFullyDelivered(delivs, batch)
            val orderItems = order.effectiveItems
            val orderLineSum = orderItems.sumOf {
                if (it.lineTotal > 0.0) it.lineTotal else it.quantity * it.unitPrice
            }.takeIf { it > 0.0 } ?: order.totalAmount

            val collectedByTag = if (order.lastCollectedBy.isNotBlank() && order.effectivePaidAmount > 0.0) {
                "\nby ${order.lastCollectedBy}"
            } else ""
            val invoiceTag = if (isCarryOverActivity) "\n(Inv ${order.dateKey})" else ""

            if (orderItems.isEmpty()) {
                val prodQty = batch?.producedQty ?: 0.0
                val delivQty = batch?.deliveredQty ?: 0.0
                val prodCell = buildItemRunStepsText(
                    batch = batch,
                    itemName = order.itemName,
                    targetQty = order.quantity,
                    producedQty = prodQty,
                    unit = order.unit,
                    highlightDateKey = dateKey
                )
                val delivCell = buildItemDeliveryStepsText(
                    delivs = delivs,
                    itemName = order.itemName,
                    itemCount = 1,
                    targetQty = order.quantity,
                    deliveredQty = delivQty,
                    unit = order.unit
                )
                val hasDue = order.dueAmount > 0.0 || delivQty < order.quantity - 0.001 || !allDelivDone
                rows.add(
                    ReportTableRow(
                        cells = listOf(
                            "${order.customerName.ifBlank { "Walk-in" }}$invoiceTag",
                            "${order.itemName.ifBlank { "-" }}\nOrder: ${DateKeyUtils.formatQty(order.quantity)} ${order.unit}",
                            prodCell,
                            DateKeyUtils.formatCurrency(order.totalAmount),
                            "${DateKeyUtils.formatCurrency(order.effectivePaidAmount)}$collectedByTag",
                            DateKeyUtils.formatCurrency(order.dueAmount),
                            delivCell
                        ),
                        statusBadge = delivBadge,
                        highlightWarning = hasDue
                    )
                )
            } else {
                orderItems.forEachIndexed { idx, lineItem ->
                    val matchedProdLine = batch?.items?.let { pItems ->
                        pItems.firstOrNull {
                            it.itemName.trim().equals(lineItem.itemName.trim(), ignoreCase = true)
                        } ?: pItems.getOrNull(idx)
                    }
                    val itemProduced = when {
                        matchedProdLine != null -> matchedProdLine.producedQty
                        orderItems.size == 1 && batch != null -> batch.producedQty
                        else -> 0.0
                    }
                    val itemDelivQty = when {
                        matchedProdLine != null && matchedProdLine.deliveredQty > 0.0 -> matchedProdLine.deliveredQty
                        orderItems.size == 1 && batch != null && batch.deliveredQty > 0.0 -> batch.deliveredQty
                        else -> 0.0
                    }
                    val prodCell = buildItemRunStepsText(
                        batch = batch,
                        itemName = lineItem.itemName,
                        targetQty = lineItem.quantity,
                        producedQty = itemProduced,
                        unit = lineItem.unit,
                        highlightDateKey = dateKey
                    )
                    val delivCell = buildItemDeliveryStepsText(
                        delivs = delivs,
                        itemName = lineItem.itemName,
                        itemCount = orderItems.size,
                        targetQty = lineItem.quantity,
                        deliveredQty = itemDelivQty,
                        unit = lineItem.unit
                    )
                    val lineAmt = if (lineItem.lineTotal > 0.0) lineItem.lineTotal else lineItem.quantity * lineItem.unitPrice
                    val ratio = if (orderLineSum > 0.0) (lineAmt / orderLineSum).coerceIn(0.0, 1.0) else (1.0 / orderItems.size)
                    val itemTotal = if (order.totalAmount > 0.0) order.totalAmount * ratio else lineAmt
                    val itemPaid = order.effectivePaidAmount * ratio
                    val itemDue = (itemTotal - itemPaid).coerceAtLeast(0.0)
                    val hasDue = itemDue > 0.0 || itemDelivQty < lineItem.quantity - 0.001 || !allDelivDone

                    val metaParts = listOfNotNull(
                        lineItem.itemSize.takeIf { it.isNotBlank() },
                        lineItem.brandType.takeIf { it.isNotBlank() },
                        if (order.urgentDelivery) "URGENT" else null,
                        order.deliveryWithinDays.takeIf { it > 0 }?.let { "Within ${it}d" }
                    )
                    val metaTag = if (metaParts.isNotEmpty()) " [${metaParts.joinToString(" • ")}]" else ""
                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                "${order.customerName.ifBlank { "Walk-in" }}$invoiceTag",
                                "${lineItem.itemName}$metaTag\nTotal Order: ${DateKeyUtils.formatQty(lineItem.quantity)} ${lineItem.unit}",
                                prodCell,
                                DateKeyUtils.formatCurrency(itemTotal),
                                "${DateKeyUtils.formatCurrency(itemPaid)}$collectedByTag",
                                DateKeyUtils.formatCurrency(itemDue),
                                delivCell
                            ),
                            statusBadge = delivBadge,
                            highlightWarning = hasDue || order.urgentDelivery
                        )
                    )
                }
            }
        }

        dayOrders.forEach { order ->
            appendOrderRows(order, prodsByOrderId[order.id], isCarryOverActivity = false)
        }

        // Include active batches on this date (from today's runs or dispatches) linked to earlier-date orders, plus standalone batches
        dayProds.filter { it.id !in linkedBatchIds }.forEach { batch ->
            val linkedOrder = batch.orderId.takeIf { it.isNotBlank() }?.let { ordersById[it] }
            if (linkedOrder != null && linkedOrder.id !in includedOrderIds) {
                appendOrderRows(linkedOrder, batch, isCarryOverActivity = linkedOrder.dateKey != dateKey)
                return@forEach
            }
            val delivs = resolveDelivs(batch, batch.orderId)
            val delivBadge = delivSummaryText(delivs, batch.unit, "In Prod")
            val allDelivDone = isFullyDelivered(delivs, batch)
            if (batch.items.isNotEmpty()) {
                batch.items.forEach { pLine ->
                    val lineValue = pLine.producedQty * pLine.unitPrice
                    val metaParts = listOfNotNull(
                        pLine.itemSize.takeIf { it.isNotBlank() },
                        pLine.brandType.takeIf { it.isNotBlank() }
                    )
                    val metaTag = if (metaParts.isNotEmpty()) " [${metaParts.joinToString(" • ")}]" else ""
                    val prodCell = buildItemRunStepsText(
                        batch = batch,
                        itemName = pLine.itemName,
                        targetQty = pLine.targetQty,
                        producedQty = pLine.producedQty,
                        unit = pLine.unit,
                        highlightDateKey = dateKey
                    )
                    val delivCell = buildItemDeliveryStepsText(
                        delivs = delivs,
                        itemName = pLine.itemName,
                        itemCount = batch.items.size,
                        targetQty = pLine.targetQty,
                        deliveredQty = pLine.deliveredQty,
                        unit = pLine.unit
                    )
                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                batch.customerName.ifBlank { "Stock Batch" },
                                "${pLine.itemName}$metaTag\nTotal Order: ${DateKeyUtils.formatQty(pLine.targetQty)} ${pLine.unit}",
                                prodCell,
                                DateKeyUtils.formatCurrency(lineValue),
                                "৳0",
                                DateKeyUtils.formatCurrency(lineValue),
                                delivCell
                            ),
                            statusBadge = delivBadge,
                            highlightWarning = pLine.deliveredQty < pLine.targetQty - 0.001 || !allDelivDone
                        )
                    )
                }
            } else {
                val prodVal = (batch.producedQty * batch.unitPrice).takeIf { it > 0.0 } ?: batch.codAmount
                val prodCell = buildItemRunStepsText(
                    batch = batch,
                    itemName = batch.productName,
                    targetQty = batch.targetQty,
                    producedQty = batch.producedQty,
                    unit = batch.unit,
                    highlightDateKey = dateKey
                )
                val delivCell = buildItemDeliveryStepsText(
                    delivs = delivs,
                    itemName = batch.productName,
                    itemCount = 1,
                    targetQty = batch.targetQty,
                    deliveredQty = batch.deliveredQty,
                    unit = batch.unit
                )
                rows.add(
                    ReportTableRow(
                        cells = listOf(
                            batch.customerName.ifBlank { "Stock Batch" },
                            "${batch.productName}\nTotal Order: ${DateKeyUtils.formatQty(batch.targetQty)} ${batch.unit}",
                            prodCell,
                            DateKeyUtils.formatCurrency(prodVal),
                            "৳0",
                            DateKeyUtils.formatCurrency(batch.codAmount),
                            delivCell
                        ),
                        statusBadge = delivBadge,
                        highlightWarning = batch.deliveredQty < batch.targetQty - 0.001 || !allDelivDone
                    )
                )
            }
        }

        val totalOrderAmt = dayOrders.sumOf { it.totalAmount }
        val totalPaid = dayOrders.sumOf { it.effectivePaidAmount }
        val totalDue = dayOrders.sumOf { it.dueAmount }
        val collectedOnDate = allOrders
            .filter { it.orderStatus != OrderStatus.CANCELLED }
            .sumOf { it.collectedAmountOnDate(dateKey) }
        val totalTarget = dayProds.sumOf { it.targetQty }
        val totalProducedToday = dayProds.sumOf { it.producedQtyOnDate(dateKey) }
        val deliveredCount = dayDelivs.count { it.deliveryStatus == DeliveryStatus.DELIVERED }
        val dispatchedTodayQty = dayDelivs.sumOf { it.totalDispatchedQty }
        val conditionReceivedAmtOnDate = dayConditionReceipts.sumOf {
            if (it.conditionAmount > 0.0) it.conditionAmount else it.codAmount
        }
        val dayCompanyCourier = dayDelivs.sumOf { it.companyCourierCharge }
        val dayCustomerCourier = dayDelivs.sumOf { it.customerCourierCharge }
        val netDayAccountBalance = collectedOnDate - dayCompanyCourier

        val summaryText = buildString {
            appendLine("*DailyOps - Daily Report*")
            appendLine("Date: ${DateKeyUtils.formatDisplay(dateKey)} ($dateKey)")
            appendLine("Orders: ${dayOrders.size} | Total: ${DateKeyUtils.formatCurrency(totalOrderAmt)}")
            appendLine("Order Paid: ${DateKeyUtils.formatCurrency(totalPaid)} | Due: ${DateKeyUtils.formatCurrency(totalDue)}")
            appendLine("Cash Collected ($dateKey): ${DateKeyUtils.formatCurrency(collectedOnDate)}")
            appendLine("Courier Charge — Own Paid: ${DateKeyUtils.formatCurrency(dayCompanyCourier)} | Customer Pays: ${DateKeyUtils.formatCurrency(dayCustomerCourier)}")
            appendLine("Net Account Balance ($dateKey): ${DateKeyUtils.formatCurrency(netDayAccountBalance)}")
            if (dayConditionReceipts.isNotEmpty()) {
                appendLine("Condition Received ($dateKey): ${dayConditionReceipts.size} dispatch(es) • ${DateKeyUtils.formatCurrency(conditionReceivedAmtOnDate)}")
            }
            appendLine("Today Produced: ${DateKeyUtils.formatQty(totalProducedToday)} qty (Target Pool: ${DateKeyUtils.formatQty(totalTarget)})")
            appendLine("Dispatched Today: ${DateKeyUtils.formatQty(dispatchedTodayQty)} qty • Delivered: $deliveredCount / ${dayDelivs.size}")
            if (rows.isNotEmpty()) {
                appendLine()
                appendLine("Step-by-Step Breakdown (${rows.size}):")
                rows.take(40).forEachIndexed { i, r ->
                    appendLine("${i + 1}. ${r.cells[0].replace("\n", " ")} — ${r.cells[1].replace("\n", " ")}")
                    appendLine("   Prod: ${r.cells[2].replace("\n", " | ")}")
                    appendLine("   Deliv: ${r.cells[6].replace("\n", " | ")} | Amt ${r.cells[3]} | Pay Due ${r.cells[5]}")
                }
            }
        }.trim()

        return ReportDocument(
            mode = ReportMode.DAILY_WISE,
            title = "Daily Operations Report",
            scopeLabel = "Date: ${DateKeyUtils.formatDisplay(dateKey)} ($dateKey)",
            generatedAtLabel = "Generated $generatedAt",
            kpis = listOf(
                ReportMetricKpi("Orders", "${dayOrders.size}"),
                ReportMetricKpi("Order Value", DateKeyUtils.formatCurrency(totalOrderAmt)),
                ReportMetricKpi("Collected ($dateKey)", DateKeyUtils.formatCurrency(collectedOnDate)),
                ReportMetricKpi("Courier (Own)", DateKeyUtils.formatCurrency(dayCompanyCourier)),
                ReportMetricKpi("Net Acc. Bal.", DateKeyUtils.formatCurrency(netDayAccountBalance)),
                ReportMetricKpi("Courier (Cust)", DateKeyUtils.formatCurrency(dayCustomerCourier)),
                ReportMetricKpi("Order Due", DateKeyUtils.formatCurrency(totalDue)),
                ReportMetricKpi("Today Prod", DateKeyUtils.formatQty(totalProducedToday)),
                ReportMetricKpi("Delivered", "$deliveredCount / ${dayDelivs.size}")
            ),
            columnHeaders = listOf("Customer", "Item & Order", "Production Steps", "Total", "Paid", "Pay Due", "Delivery & Due Steps"),
            columnWeights = listOf(1.25f, 1.55f, 1.45f, 0.9f, 0.9f, 0.9f, 1.55f),
            rows = rows,
            totalsRow = listOf(
                "TOTAL (${rows.size})",
                "-",
                "Today: ${DateKeyUtils.formatQty(totalProducedToday)}",
                DateKeyUtils.formatCurrency(totalOrderAmt),
                DateKeyUtils.formatCurrency(totalPaid),
                DateKeyUtils.formatCurrency(totalDue),
                "Net ${DateKeyUtils.formatCurrency(netDayAccountBalance)} • $deliveredCount Done"
            ),
            textSummary = summaryText,
            fileBaseName = "DailyOps_Daily_${dateKey}_$stamp"
        )
    }

    private fun buildDateWise(
        rawStart: String,
        rawEnd: String,
        generatedAt: String,
        stamp: String,
        allOrders: List<CustomerOrder>,
        allProductions: List<ProductionBatch>,
        allDeliveries: List<DeliveryRecord>
    ): ReportDocument {
        val (fromDate, toDate) = if (rawStart <= rawEnd) rawStart to rawEnd else rawEnd to rawStart

        val allActiveOrders = allOrders.filter { it.orderStatus != OrderStatus.CANCELLED }
        val rangeOrders = allActiveOrders.filter { it.dateKey in fromDate..toDate }
        val rangeProds = allProductions.filter { it.dateKey in fromDate..toDate }
        val rangeDelivs = allDeliveries.filter { it.dateKey in fromDate..toDate }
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

        val dateKeys = (rangeOrders.map { it.dateKey } + rangeProds.map { it.dateKey } + rangeDelivs.map { it.dateKey } + runDates + collectionDates + conditionReceiptDates)
            .distinct()
            .sortedDescending()

        fun producedOnDay(batch: ProductionBatch, dk: String): Double {
            if (batch.productionRuns.isEmpty()) {
                return if (batch.dateKey == dk) batch.producedQty else 0.0
            }
            val runsQty = batch.productionRuns
                .filter { (DateKeyUtils.normalizeDateKey(it.runDate) ?: it.runDate) == dk }
                .sumOf { it.qty }
            val loggedTotal = batch.productionRuns.sumOf { it.qty }
            val unloggedDelta = if (batch.dateKey == dk) (batch.producedQty - loggedTotal).coerceAtLeast(0.0) else 0.0
            return runsQty + unloggedDelta
        }

        val ordersByDate = rangeOrders.groupBy { it.dateKey }
        val prodsByDate = rangeProds.groupBy { it.dateKey }
        val delivsByDate = rangeDelivs.groupBy { it.dateKey }

        var grandCollected = 0.0
        var grandProduced = 0.0
        val rows = dateKeys.map { dk ->
            val dOrders = ordersByDate[dk].orEmpty()
            val dProds = prodsByDate[dk].orEmpty()
            val dDelivs = delivsByDate[dk].orEmpty()
            val amt = dOrders.sumOf { it.totalAmount }
            val collectedOnDay = allActiveOrders.sumOf { it.collectedAmountOnDate(dk) }
            grandCollected += collectedOnDay
            val due = dOrders.sumOf { it.dueAmount }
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
            val hasPending = due > 0.0 || produced < target || delivDone < dDelivs.size

            ReportTableRow(
                cells = listOf(
                    dk,
                    "${dOrders.size}",
                    DateKeyUtils.formatCurrency(amt),
                    DateKeyUtils.formatCurrency(collectedOnDay),
                    DateKeyUtils.formatCurrency(due),
                    prodDisplay,
                    delivDisplay
                ),
                statusBadge = if (hasPending) "Pending" else "Cleared",
                highlightWarning = hasPending
            )
        }

        val grandAmt = rangeOrders.sumOf { it.totalAmount }
        val grandDue = rangeOrders.sumOf { it.dueAmount }
        val grandTarget = rangeProds.sumOf { it.targetQty }
        val grandDelivDone = rangeDelivs.count { it.deliveryStatus == DeliveryStatus.DELIVERED }
        val grandCompanyCourier = rangeDelivs.sumOf { it.companyCourierCharge }
        val grandCustomerCourier = rangeDelivs.sumOf { it.customerCourierCharge }
        val grandNetBalance = grandCollected - grandCompanyCourier

        val summaryText = buildString {
            appendLine("*DailyOps - Date Wise Report*")
            appendLine("Period: $fromDate to $toDate (${dateKeys.size} active day(s))")
            appendLine("Orders: ${rangeOrders.size} | Total: ${DateKeyUtils.formatCurrency(grandAmt)}")
            appendLine("Collected: ${DateKeyUtils.formatCurrency(grandCollected)} | Order Due: ${DateKeyUtils.formatCurrency(grandDue)}")
            appendLine("Courier Charge — Own Paid: ${DateKeyUtils.formatCurrency(grandCompanyCourier)} | Customer Pays: ${DateKeyUtils.formatCurrency(grandCustomerCourier)}")
            appendLine("Net Account Balance: ${DateKeyUtils.formatCurrency(grandNetBalance)}")
            appendLine("Production: ${DateKeyUtils.formatQty(grandProduced)} / ${DateKeyUtils.formatQty(grandTarget)}")
            appendLine("Delivered: $grandDelivDone / ${rangeDelivs.size}")
            if (rows.isNotEmpty()) {
                appendLine()
                rows.take(15).forEach { r ->
                    appendLine("${r.cells[0]}: ${r.cells[1]} ord | ${r.cells[2]} | Coll ${r.cells[3]} | Due ${r.cells[4]} | Prod ${r.cells[5]}")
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
                ReportMetricKpi("Sales Total", DateKeyUtils.formatCurrency(grandAmt)),
                ReportMetricKpi("Collected", DateKeyUtils.formatCurrency(grandCollected)),
                ReportMetricKpi("Courier (Own)", DateKeyUtils.formatCurrency(grandCompanyCourier)),
                ReportMetricKpi("Net Acc. Bal.", DateKeyUtils.formatCurrency(grandNetBalance)),
                ReportMetricKpi("Courier (Cust)", DateKeyUtils.formatCurrency(grandCustomerCourier)),
                ReportMetricKpi("Remaining Due", DateKeyUtils.formatCurrency(grandDue)),
                ReportMetricKpi("Produced", "${DateKeyUtils.formatQty(grandProduced)} / ${DateKeyUtils.formatQty(grandTarget)}")
            ),
            columnHeaders = listOf("Date", "Orders", "Order Amt", "Collected", "Due", "Prod/Tgt", "Delivered"),
            columnWeights = listOf(1.2f, 0.7f, 1.1f, 1.0f, 1.0f, 1.1f, 0.9f),
            rows = rows,
            totalsRow = listOf(
                "TOTAL (${dateKeys.size}d)",
                "${rangeOrders.size}",
                DateKeyUtils.formatCurrency(grandAmt),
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
        allDeliveries: List<DeliveryRecord>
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

        val sortedBuckets = buckets.values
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
            .sortedWith(
                compareByDescending<CustomerBucket> { it.orders.sumOf { o -> o.dueAmount } }
                    .thenByDescending { it.undeliveredCount }
                    .thenByDescending { it.orders.sumOf { o -> o.totalAmount } }
            )

        var totalOrders = 0
        var totalAmt = 0.0
        var totalPaid = 0.0
        var totalDue = 0.0
        var totalProdRem = 0.0
        var totalUndelivered = 0

        val batchesByOrderId = allProductions.filter { it.orderId.isNotBlank() }.associateBy { it.orderId }
        val rows = mutableListOf<ReportTableRow>()

        sortedBuckets.forEach { b ->
            val amt = b.orders.sumOf { it.totalAmount }
            val paid = b.orders.sumOf { it.effectivePaidAmount }
            val due = b.orders.sumOf { it.dueAmount }
            val targetQty = b.batches.sumOf { it.targetQty }
            val producedQty = b.batches.sumOf { it.producedQty }
            val remProdQty = (targetQty - producedQty).coerceAtLeast(0.0)

            totalOrders += b.orders.size
            totalAmt += amt
            totalPaid += paid
            totalDue += due
            totalProdRem += remProdQty
            totalUndelivered += b.undeliveredCount

            val custLabel = if (b.phone.isNotBlank()) "${b.name} (${b.phone})" else b.name
            val linkedBatchIds = mutableSetOf<String>()

            b.orders.forEach { order ->
                val linkedBatch = batchesByOrderId[order.id]
                if (linkedBatch != null) linkedBatchIds.add(linkedBatch.id)
                val items = order.effectiveItems
                val orderLineSum = items.sumOf {
                    if (it.lineTotal > 0.0) it.lineTotal else it.quantity * it.unitPrice
                }.takeIf { it > 0.0 } ?: order.totalAmount

                items.forEachIndexed { idx, line ->
                    val matchedProdLine = linkedBatch?.items?.let { pItems ->
                        pItems.firstOrNull {
                            it.itemName.trim().equals(line.itemName.trim(), ignoreCase = true)
                        } ?: pItems.getOrNull(idx)
                    }
                    val itemProd = when {
                        matchedProdLine != null -> matchedProdLine.producedQty
                        items.size == 1 && linkedBatch != null -> linkedBatch.producedQty
                        else -> 0.0
                    }
                    val itemDeliv = when {
                        matchedProdLine != null && matchedProdLine.deliveredQty > 0.0 -> matchedProdLine.deliveredQty
                        items.size == 1 && linkedBatch != null && linkedBatch.deliveredQty > 0.0 -> linkedBatch.deliveredQty
                        else -> 0.0
                    }
                    val itemOrderDue = (line.quantity - itemDeliv).coerceAtLeast(0.0)
                    val delivsForBatch = linkedBatch?.let { bItem ->
                        (bItem.effectiveDeliveryIds.mapNotNull { delivsById[it] } +
                            delivsByProdId[bItem.id].orEmpty() +
                            delivsByOrderId[order.id].orEmpty()).distinctBy { it.id }
                    } ?: delivsByOrderId[order.id].orEmpty()
                    val stepProgressText = buildString {
                        append(
                            buildItemRunStepsText(
                                batch = linkedBatch,
                                itemName = line.itemName,
                                targetQty = line.quantity,
                                producedQty = itemProd,
                                unit = line.unit
                            )
                        )
                        append("\n")
                        append(
                            buildItemDeliveryStepsText(
                                delivs = delivsForBatch,
                                itemName = line.itemName,
                                itemCount = items.size,
                                targetQty = line.quantity,
                                deliveredQty = itemDeliv,
                                unit = line.unit
                            )
                        )
                    }

                    val lineAmt = if (line.lineTotal > 0.0) line.lineTotal else line.quantity * line.unitPrice
                    val ratio = if (orderLineSum > 0.0) (lineAmt / orderLineSum).coerceIn(0.0, 1.0) else (1.0 / items.size.coerceAtLeast(1))
                    val itemTotal = if (order.totalAmount > 0.0) order.totalAmount * ratio else lineAmt
                    val itemPaid = order.effectivePaidAmount * ratio
                    val itemDue = (itemTotal - itemPaid).coerceAtLeast(0.0)
                    val hasPending = itemDue > 0.0 || itemOrderDue > 0.001

                    val metaParts = listOfNotNull(
                        line.itemSize.takeIf { it.isNotBlank() },
                        line.brandType.takeIf { it.isNotBlank() },
                        if (order.urgentDelivery) "URGENT" else null,
                        order.deliveryWithinDays.takeIf { it > 0 }?.let { "Within ${it}d" }
                    )
                    val metaTag = if (metaParts.isNotEmpty()) " [${metaParts.joinToString(" • ")}]" else ""
                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                custLabel,
                                "${line.itemName}$metaTag (${order.dateKey})",
                                "${DateKeyUtils.formatQty(line.quantity)} ${line.unit}",
                                DateKeyUtils.formatCurrency(itemTotal),
                                DateKeyUtils.formatCurrency(itemPaid),
                                DateKeyUtils.formatCurrency(itemDue),
                                stepProgressText
                            ),
                            statusBadge = if (hasPending) "Due / Pend" else "Clear",
                            highlightWarning = hasPending || order.urgentDelivery
                        )
                    )
                }
            }

            // Include any standalone production batches for this customer not linked to an order above
            b.batches.filter { it.id !in linkedBatchIds }.forEach { batch ->
                val batchDelivs = (batch.effectiveDeliveryIds.mapNotNull { delivsById[it] } +
                    delivsByProdId[batch.id].orEmpty()).distinctBy { it.id }
                if (batch.items.isNotEmpty()) {
                    batch.items.forEach { line ->
                        val rem = (line.targetQty - line.deliveredQty).coerceAtLeast(0.0)
                        val amtLine = line.targetQty * line.unitPrice
                        val metaParts = listOfNotNull(
                            line.itemSize.takeIf { it.isNotBlank() },
                            line.brandType.takeIf { it.isNotBlank() }
                        )
                        val metaTag = if (metaParts.isNotEmpty()) " [${metaParts.joinToString(" • ")}]" else ""
                        val stepText = buildString {
                            append(buildItemRunStepsText(batch, line.itemName, line.targetQty, line.producedQty, line.unit))
                            append("\n")
                            append(buildItemDeliveryStepsText(batchDelivs, line.itemName, batch.items.size, line.targetQty, line.deliveredQty, line.unit))
                        }
                        rows.add(
                            ReportTableRow(
                                cells = listOf(
                                    custLabel,
                                    "${line.itemName}$metaTag (${batch.dateKey})",
                                    "${DateKeyUtils.formatQty(line.targetQty)} ${line.unit}",
                                    DateKeyUtils.formatCurrency(amtLine),
                                    "৳0",
                                    DateKeyUtils.formatCurrency(amtLine),
                                    stepText
                                ),
                                statusBadge = if (rem > 0.0) "Due / Pend" else "Clear",
                                highlightWarning = rem > 0.0
                            )
                        )
                    }
                } else {
                    val rem = (batch.targetQty - batch.deliveredQty).coerceAtLeast(0.0)
                    val stepText = buildString {
                        append(buildItemRunStepsText(batch, batch.productName, batch.targetQty, batch.producedQty, batch.unit))
                        append("\n")
                        append(buildItemDeliveryStepsText(batchDelivs, batch.productName, 1, batch.targetQty, batch.deliveredQty, batch.unit))
                    }
                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                custLabel,
                                "${batch.productName} (${batch.dateKey})",
                                "${DateKeyUtils.formatQty(batch.targetQty)} ${batch.unit}",
                                DateKeyUtils.formatCurrency(batch.codAmount),
                                "৳0",
                                DateKeyUtils.formatCurrency(batch.codAmount),
                                stepText
                            ),
                            statusBadge = if (rem > 0.0) "Due / Pend" else "Clear",
                            highlightWarning = rem > 0.0 || batch.codAmount > 0.0
                        )
                    )
                }
            }
        }

        val totalCompanyCourier = allDeliveries.sumOf { it.companyCourierCharge }
        val totalCustomerCourier = allDeliveries.sumOf { it.customerCourierCharge }
        val netAllCustomersBalance = totalPaid - totalCompanyCourier

        val summaryText = buildString {
            appendLine("*DailyOps - Customer Wise Report*")
            appendLine("Customers: ${sortedBuckets.size} | Total Orders: $totalOrders")
            appendLine("Total Billing: ${DateKeyUtils.formatCurrency(totalAmt)}")
            appendLine("Paid: ${DateKeyUtils.formatCurrency(totalPaid)} | Payment Due: ${DateKeyUtils.formatCurrency(totalDue)}")
            appendLine("Courier Charge — Own Paid: ${DateKeyUtils.formatCurrency(totalCompanyCourier)} | Customer Pays: ${DateKeyUtils.formatCurrency(totalCustomerCourier)}")
            appendLine("Net Account Balance: ${DateKeyUtils.formatCurrency(netAllCustomersBalance)}")
            appendLine("Pending Prod Qty: ${DateKeyUtils.formatQty(totalProdRem)} ($totalUndelivered open batches)")
            if (rows.isNotEmpty()) {
                appendLine()
                appendLine("Step-by-Step Breakdown (${rows.size}):")
                rows.take(40).forEachIndexed { i, r ->
                    appendLine("${i + 1}. ${r.cells[0]} — ${r.cells[1]} (${r.cells[2]}) | Amt ${r.cells[3]} | Pay Due ${r.cells[5]}")
                    appendLine("   ${r.cells[6].replace("\n", " | ")}")
                }
            }
        }.trim()

        return ReportDocument(
            mode = ReportMode.CUSTOMER_WISE,
            title = "Customer-Wise Ledger Report",
            scopeLabel = if (filterQuery.isBlank()) "All Customers (${sortedBuckets.size})" else "Filter: \"$filterQuery\" (${sortedBuckets.size})",
            generatedAtLabel = "Generated $generatedAt",
            kpis = listOf(
                ReportMetricKpi("Customers", "${sortedBuckets.size}"),
                ReportMetricKpi("Total Billing", DateKeyUtils.formatCurrency(totalAmt)),
                ReportMetricKpi("Collected", DateKeyUtils.formatCurrency(totalPaid)),
                ReportMetricKpi("Courier (Own)", DateKeyUtils.formatCurrency(totalCompanyCourier)),
                ReportMetricKpi("Net Acc. Bal.", DateKeyUtils.formatCurrency(netAllCustomersBalance)),
                ReportMetricKpi("Payment Due", DateKeyUtils.formatCurrency(totalDue)),
                ReportMetricKpi("Prod Qty Due", DateKeyUtils.formatQty(totalProdRem)),
                ReportMetricKpi("Open Batches", "$totalUndelivered")
            ),
            columnHeaders = listOf("Customer", "Item (Date)", "Total Order", "Total", "Paid", "Pay Due", "Step Progress & Due"),
            columnWeights = listOf(1.25f, 1.45f, 0.8f, 0.9f, 0.9f, 0.9f, 1.75f),
            rows = rows,
            totalsRow = listOf(
                "TOTAL (${sortedBuckets.size} cust)",
                "$totalOrders orders",
                "-",
                DateKeyUtils.formatCurrency(totalAmt),
                DateKeyUtils.formatCurrency(totalPaid),
                DateKeyUtils.formatCurrency(totalDue),
                "Net ${DateKeyUtils.formatCurrency(netAllCustomersBalance)} • ${DateKeyUtils.formatQty(totalProdRem)} qty ($totalUndelivered)"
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
        allDeliveries: List<DeliveryRecord>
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
            var salesAmount: Double = 0.0,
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
            val orderLineSum = items.sumOf {
                if (it.lineTotal > 0.0) it.lineTotal else it.quantity * it.unitPrice
            }.takeIf { it > 0.0 } ?: order.totalAmount

            items.forEach { line ->
                val cleanName = ItemCatalogUtils.normalizeItemName(line.itemName).ifBlank { "Unnamed Item" }
                val cleanUnit = line.unit.trim().ifBlank { "pcs" }
                val key = normalizeItemKey(cleanName, cleanUnit).ifBlank { "${cleanName.lowercase()}|${cleanUnit.lowercase()}" }
                val bucket = buckets.getOrPut(key) {
                    ProductBucket(key = key, displayName = cleanName, unit = cleanUnit)
                }
                val lineAmt = if (line.lineTotal > 0.0) line.lineTotal else line.quantity * line.unitPrice
                val ratio = if (orderLineSum > 0.0) (lineAmt / orderLineSum).coerceIn(0.0, 1.0) else (1.0 / items.size.coerceAtLeast(1))
                val itemBilled = if (order.totalAmount > 0.0) order.totalAmount * ratio else lineAmt
                val itemPaid = order.effectivePaidAmount * ratio

                bucket.orderedQty += line.quantity.coerceAtLeast(0.0)
                bucket.salesAmount += itemBilled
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
                        bucket.salesAmount += tQty * line.unitPrice.coerceAtLeast(0.0)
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
                    bucket.salesAmount += ((batch.targetQty * batch.unitPrice).takeIf { it > 0.0 } ?: batch.codAmount).coerceAtLeast(0.0)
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
        var totalSales = 0.0
        var totalCollected = 0.0
        var totalCompanyCourier = 0.0
        var totalCustomerCourier = 0.0

        val rows = sortedBuckets.map { p ->
            val effectiveTarget = maxOf(p.orderedQty, p.linkedTargetProdQty) + p.standaloneTargetProdQty
            val orderDueQty = (effectiveTarget - p.deliveredQty).coerceAtLeast(0.0)
            val payDue = (p.salesAmount - p.estCollectedAmount).coerceAtLeast(0.0)
            val itemNetBalance = p.estCollectedAmount - p.companyCourierCharge

            totalOrdered += effectiveTarget
            totalProduced += p.producedQty
            totalDelivered += p.deliveredQty
            totalDueQty += orderDueQty
            totalSales += p.salesAmount
            totalCollected += p.estCollectedAmount
            totalCompanyCourier += p.companyCourierCharge
            totalCustomerCourier += p.customerCourierCharge

            ReportTableRow(
                cells = listOf(
                    "${p.displayName} (${p.unit})\n${p.orderIds.size} order(s) • Tap for Item Ledger",
                    "Ord: ${DateKeyUtils.formatQty(effectiveTarget)}\nProd: ${DateKeyUtils.formatQty(p.producedQty)} • Deliv: ${DateKeyUtils.formatQty(p.deliveredQty)}",
                    "${DateKeyUtils.formatQty(orderDueQty)} ${p.unit}",
                    "Bill: ${DateKeyUtils.formatCurrency(p.salesAmount)}\nColl: ${DateKeyUtils.formatCurrency(p.estCollectedAmount)}",
                    DateKeyUtils.formatCurrency(payDue),
                    "Own: ${DateKeyUtils.formatCurrency(p.companyCourierCharge)}\nCust: ${DateKeyUtils.formatCurrency(p.customerCourierCharge)}",
                    DateKeyUtils.formatCurrency(itemNetBalance)
                ),
                statusBadge = if (orderDueQty > 0.0 || payDue > 0.01) "Due" else "Clear",
                highlightWarning = orderDueQty > 0.0 || payDue > 0.01,
                drillItemKey = p.key
            )
        }

        val totalPayDue = (totalSales - totalCollected).coerceAtLeast(0.0)
        val totalNetBalance = totalCollected - totalCompanyCourier

        val summaryText = buildString {
            appendLine("*DailyOps - Product & Item-Wise Accounting*")
            appendLine("Items: ${sortedBuckets.size}")
            appendLine("Ordered: ${DateKeyUtils.formatQty(totalOrdered)} | Produced: ${DateKeyUtils.formatQty(totalProduced)} | Delivered: ${DateKeyUtils.formatQty(totalDelivered)} | Qty Due: ${DateKeyUtils.formatQty(totalDueQty)}")
            appendLine("Total Billed: ${DateKeyUtils.formatCurrency(totalSales)} | Collected: ${DateKeyUtils.formatCurrency(totalCollected)} | Pay Due: ${DateKeyUtils.formatCurrency(totalPayDue)}")
            appendLine("Courier Charge — Own Paid: ${DateKeyUtils.formatCurrency(totalCompanyCourier)} | Customer Pays: ${DateKeyUtils.formatCurrency(totalCustomerCourier)}")
            appendLine("Net Account Balance: ${DateKeyUtils.formatCurrency(totalNetBalance)}")
            if (rows.isNotEmpty()) {
                appendLine()
                rows.take(25).forEachIndexed { i, r ->
                    appendLine("${i + 1}. ${r.cells[0].replace("\n", " | ")} | ${r.cells[1].replace("\n", " ")} | Due ${r.cells[2]}")
                    appendLine("   ${r.cells[3].replace("\n", " | ")} | PayDue ${r.cells[4]} | Courier(${r.cells[5].replace("\n", ", ")}) | Net ${r.cells[6]}")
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
                ReportMetricKpi("Total Billed", DateKeyUtils.formatCurrency(totalSales)),
                ReportMetricKpi("Collected", DateKeyUtils.formatCurrency(totalCollected)),
                ReportMetricKpi("Courier (Own)", DateKeyUtils.formatCurrency(totalCompanyCourier)),
                ReportMetricKpi("Net Acc. Bal.", DateKeyUtils.formatCurrency(totalNetBalance)),
                ReportMetricKpi("Courier (Cust)", DateKeyUtils.formatCurrency(totalCustomerCourier))
            ),
            columnHeaders = listOf("Item", "Qty (Ord/Prod/Deliv)", "Qty Due", "Billed / Coll", "Pay Due", "Courier (Own/Cust)", "Net Acc. Bal."),
            columnWeights = listOf(1.6f, 1.3f, 0.8f, 1.2f, 0.85f, 1.1f, 1.0f),
            rows = rows,
            totalsRow = listOf(
                "TOTAL (${sortedBuckets.size})",
                "Ord ${DateKeyUtils.formatQty(totalOrdered)} / Del ${DateKeyUtils.formatQty(totalDelivered)}",
                DateKeyUtils.formatQty(totalDueQty),
                "Bill ${DateKeyUtils.formatCurrency(totalSales)} / Coll ${DateKeyUtils.formatCurrency(totalCollected)}",
                DateKeyUtils.formatCurrency(totalPayDue),
                "Own ${DateKeyUtils.formatCurrency(totalCompanyCourier)} / Cust ${DateKeyUtils.formatCurrency(totalCustomerCourier)}",
                DateKeyUtils.formatCurrency(totalNetBalance)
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
        itemDelivs: List<DeliveryRecord>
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

        val rows = mutableListOf<ReportTableRow>()
        val linkedBatchIds = mutableSetOf<String>()
        var totalOrderedQty = 0.0
        var totalProducedQty = 0.0
        var totalDeliveredQty = 0.0
        var totalBilled = 0.0
        var totalCollected = 0.0
        var totalOwnCourier = 0.0
        var totalCustCourier = 0.0

        activeOrders.forEach { order ->
            val batch = batchesByOrderId[order.id]
            if (batch != null) linkedBatchIds.add(batch.id)
            val delivs = resolveBatchDelivs(batch, order.id)
            val items = order.effectiveItems
            val orderLineSum = items.sumOf {
                if (it.lineTotal > 0.0) it.lineTotal else it.quantity * it.unitPrice
            }.takeIf { it > 0.0 } ?: order.totalAmount

            val matchedLines = items.withIndex().filter { (_, line) ->
                normalizeItemKey(line.itemName, line.unit) == item.key
            }
            if (matchedLines.isEmpty()) return@forEach

            val (orderOwnFee, orderCustFee) = itemCourierSharesForDelivs(delivs)
            val feeSplitOwn = orderOwnFee / matchedLines.size
            val feeSplitCust = orderCustFee / matchedLines.size

            val byPart = if (order.lastCollectedBy.isNotBlank()) " • by ${order.lastCollectedBy}" else ""
            val payInfo = if (order.lastPaymentMethod.isNotBlank() || order.lastPaidDate.isNotBlank()) {
                "\n${listOfNotNull(order.lastPaidDate.takeIf { it.isNotBlank() }, order.lastPaymentMethod.takeIf { it.isNotBlank() }).joinToString(" • ")}$byPart"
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

                val lineAmt = if (line.lineTotal > 0.0) line.lineTotal else line.quantity * line.unitPrice
                val ratio = if (orderLineSum > 0.0) (lineAmt / orderLineSum).coerceIn(0.0, 1.0) else (1.0 / items.size.coerceAtLeast(1))
                val itemBilled = if (order.totalAmount > 0.0) order.totalAmount * ratio else lineAmt
                val itemPaid = order.effectivePaidAmount * ratio
                val itemPayDue = (itemBilled - itemPaid).coerceAtLeast(0.0)
                val itemNetBal = itemPaid - feeSplitOwn
                val qtyDue = (line.quantity - itemDeliv).coerceAtLeast(0.0)

                totalOrderedQty += line.quantity
                totalProducedQty += itemProd
                totalDeliveredQty += itemDeliv
                totalBilled += itemBilled
                totalCollected += itemPaid
                totalOwnCourier += feeSplitOwn
                totalCustCourier += feeSplitCust

                val metaParts = listOfNotNull(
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
                            DateKeyUtils.formatCurrency(itemBilled),
                            "${DateKeyUtils.formatCurrency(itemPaid)}$payInfo",
                            "Own: ${DateKeyUtils.formatCurrency(feeSplitOwn)}\nCust: ${DateKeyUtils.formatCurrency(feeSplitCust)}",
                            "Net: ${DateKeyUtils.formatCurrency(itemNetBal)}\nDue: ${DateKeyUtils.formatCurrency(itemPayDue)}"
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
            if (batch.items.isNotEmpty()) {
                val matched = batch.items.filter { normalizeItemKey(it.itemName, it.unit) == item.key }
                if (matched.isEmpty()) return@forEach
                val feeOwn = batchOwnFee / matched.size
                val feeCust = batchCustFee / matched.size
                matched.forEach { pLine ->
                    val prodSteps = buildItemRunStepsText(batch, pLine.itemName, pLine.targetQty, pLine.producedQty, pLine.unit)
                    val delivSteps = buildItemDeliveryStepsText(delivs, pLine.itemName, batch.items.size, pLine.targetQty, pLine.deliveredQty, pLine.unit, includeMediaForSingle = true)
                    val matchesFilter = filterQuery.isEmpty() ||
                        batch.customerName.lowercase().contains(filterQuery) ||
                        batch.dateKey.contains(filterQuery) ||
                        delivSteps.lowercase().contains(filterQuery)
                    if (!matchesFilter) return@forEach
                    val billed = pLine.targetQty * pLine.unitPrice
                    val qtyDue = (pLine.targetQty - pLine.deliveredQty).coerceAtLeast(0.0)
                    totalOrderedQty += pLine.targetQty
                    totalProducedQty += pLine.producedQty
                    totalDeliveredQty += pLine.deliveredQty
                    totalBilled += billed
                    totalOwnCourier += feeOwn
                    totalCustCourier += feeCust

                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                "${batch.dateKey} • ${batch.customerName.ifBlank { "Stock Batch" }} (Batch)",
                                "Ord: ${DateKeyUtils.formatQty(pLine.targetQty)} ${pLine.unit}\n$prodSteps",
                                delivSteps,
                                DateKeyUtils.formatCurrency(billed),
                                "৳0",
                                "Own: ${DateKeyUtils.formatCurrency(feeOwn)}\nCust: ${DateKeyUtils.formatCurrency(feeCust)}",
                                "Net: ${DateKeyUtils.formatCurrency(-feeOwn)}\nDue: ${DateKeyUtils.formatCurrency(billed)}"
                            ),
                            statusBadge = if (qtyDue > 0.001) "Due" else "Clear",
                            highlightWarning = qtyDue > 0.001 || billed > 0.0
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
                    val billed = (batch.targetQty * batch.unitPrice).takeIf { it > 0.0 } ?: batch.codAmount
                    val qtyDue = (batch.targetQty - batch.deliveredQty).coerceAtLeast(0.0)
                    totalOrderedQty += batch.targetQty
                    totalProducedQty += batch.producedQty
                    totalDeliveredQty += batch.deliveredQty
                    totalBilled += billed
                    totalOwnCourier += batchOwnFee
                    totalCustCourier += batchCustFee

                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                "${batch.dateKey} • ${batch.customerName.ifBlank { "Stock Batch" }} (Batch)",
                                "Ord: ${DateKeyUtils.formatQty(batch.targetQty)} ${batch.unit}\n$prodSteps",
                                delivSteps,
                                DateKeyUtils.formatCurrency(billed),
                                "৳0",
                                "Own: ${DateKeyUtils.formatCurrency(batchOwnFee)}\nCust: ${DateKeyUtils.formatCurrency(batchCustFee)}",
                                "Net: ${DateKeyUtils.formatCurrency(-batchOwnFee)}\nDue: ${DateKeyUtils.formatCurrency(billed)}"
                            ),
                            statusBadge = if (qtyDue > 0.001) "Due" else "Clear",
                            highlightWarning = qtyDue > 0.001 || billed > 0.0
                        )
                    )
                }
            }
        }

        val totalPayDue = (totalBilled - totalCollected).coerceAtLeast(0.0)
        val totalQtyDue = (totalOrderedQty - totalDeliveredQty).coerceAtLeast(0.0)
        val netAccountBalance = totalCollected - totalOwnCourier
        val periodLabel = if (useDateRange) "$fromDate to $toDate" else "All Time"

        val summaryText = buildString {
            appendLine("*DailyOps - Item Accounting Statement*")
            appendLine("Item: ${item.itemName} (${item.unit}) | Period: $periodLabel")
            appendLine("Orders: ${activeOrders.size} | Ordered: ${DateKeyUtils.formatQty(totalOrderedQty)} ${item.unit} | Produced: ${DateKeyUtils.formatQty(totalProducedQty)} | Delivered: ${DateKeyUtils.formatQty(totalDeliveredQty)} | Qty Due: ${DateKeyUtils.formatQty(totalQtyDue)}")
            appendLine("Total Billed: ${DateKeyUtils.formatCurrency(totalBilled)} | Collected: ${DateKeyUtils.formatCurrency(totalCollected)} | Pay Due: ${DateKeyUtils.formatCurrency(totalPayDue)}")
            appendLine("Courier Charge — Own Paid: ${DateKeyUtils.formatCurrency(totalOwnCourier)} | Customer Pays: ${DateKeyUtils.formatCurrency(totalCustCourier)}")
            appendLine("Net Item Account Balance (Collected - Own Courier): ${DateKeyUtils.formatCurrency(netAccountBalance)}")
            if (rows.isNotEmpty()) {
                appendLine()
                appendLine("Step-by-Step Item Ledger (${rows.size}):")
                rows.take(40).forEachIndexed { i, r ->
                    appendLine("${i + 1}. ${r.cells[0].replace("\n", " | ")}")
                    appendLine("   ${r.cells[1].replace("\n", " | ")}")
                    appendLine("   Deliv: ${r.cells[2].replace("\n", " | ")}")
                    appendLine("   Bill ${r.cells[3]} | Coll ${r.cells[4].replace("\n", " ")} | Courier(${r.cells[5].replace("\n", ", ")}) | ${r.cells[6].replace("\n", " | ")}")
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
                ReportMetricKpi("Qty Due", "${DateKeyUtils.formatQty(totalQtyDue)} ${item.unit}"),
                ReportMetricKpi("Total Billed", DateKeyUtils.formatCurrency(totalBilled)),
                ReportMetricKpi("Collected", DateKeyUtils.formatCurrency(totalCollected)),
                ReportMetricKpi("Pay Due", DateKeyUtils.formatCurrency(totalPayDue)),
                ReportMetricKpi("Courier (Own)", DateKeyUtils.formatCurrency(totalOwnCourier)),
                ReportMetricKpi("Courier (Cust)", DateKeyUtils.formatCurrency(totalCustCourier)),
                ReportMetricKpi("Net Item Bal.", DateKeyUtils.formatCurrency(netAccountBalance))
            ),
            columnHeaders = listOf("Date / Customer", "Order & Prod Steps", "Delivery & Courier", "Billed", "Est. Paid", "Courier (Own/Cust)", "Net Bal / Due"),
            columnWeights = listOf(1.35f, 1.35f, 1.65f, 0.85f, 0.95f, 1.05f, 1.05f),
            rows = rows,
            totalsRow = listOf(
                "TOTAL (${rows.size} entries)",
                "Ord ${DateKeyUtils.formatQty(totalOrderedQty)} / Prod ${DateKeyUtils.formatQty(totalProducedQty)}",
                "Deliv ${DateKeyUtils.formatQty(totalDeliveredQty)} / Due ${DateKeyUtils.formatQty(totalQtyDue)}",
                DateKeyUtils.formatCurrency(totalBilled),
                DateKeyUtils.formatCurrency(totalCollected),
                "Own ${DateKeyUtils.formatCurrency(totalOwnCourier)} / Cust ${DateKeyUtils.formatCurrency(totalCustCourier)}",
                "Net ${DateKeyUtils.formatCurrency(netAccountBalance)} | Due ${DateKeyUtils.formatCurrency(totalPayDue)}"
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
        custDelivs: List<DeliveryRecord>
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

        fun resolveBatchDelivs(batch: ProductionBatch?, orderId: String): List<DeliveryRecord> {
            val fromIds = batch?.effectiveDeliveryIds?.mapNotNull { delivsById[it] }.orEmpty()
            val fromProd = batch?.let { delivsByProdId[it.id] }.orEmpty()
            val fromOrder = orderId.takeIf { it.isNotBlank() }?.let { delivsByOrderId[it] }.orEmpty()
            return (fromIds + fromProd + fromOrder).distinctBy { it.id }
        }

        fun isBatchFullyDelivered(delivs: List<DeliveryRecord>, batch: ProductionBatch?): Boolean {
            if (delivs.isEmpty()) return false
            val allDone = delivs.all { it.deliveryStatus == DeliveryStatus.DELIVERED }
            val qtyDone = batch == null || batch.deliveredQty <= 0.0 || batch.deliveredQty >= batch.targetQty - 0.001
            return allDone && qtyDone
        }

        val rows = mutableListOf<ReportTableRow>()
        val linkedBatchIds = mutableSetOf<String>()

        var totalTargetQty = 0.0
        var totalProducedQty = 0.0
        var totalDeliveredQty = 0.0
        var totalBilled = 0.0
        var totalPaid = 0.0
        var totalDue = 0.0

        activeOrders.forEach { order ->
            val batch = batchesByOrderId[order.id]
            if (batch != null) linkedBatchIds.add(batch.id)
            val delivs = resolveBatchDelivs(batch, order.id)
            val allDelivDone = isBatchFullyDelivered(delivs, batch)
            val delivShort = when {
                delivs.isEmpty() -> "Not Sent"
                delivs.size == 1 -> delivs.first().deliveryStatus.label
                else -> "${delivs.size}x Disp"
            }

            val byPart = if (order.lastCollectedBy.isNotBlank()) " • by ${order.lastCollectedBy}" else ""
            val payInfoSuffix = when {
                order.lastPaidDate.isNotBlank() && order.lastPaymentMethod.isNotBlank() ->
                    "\n${order.lastPaidDate} (${order.lastPaymentMethod})$byPart"
                order.lastPaymentMethod.isNotBlank() -> "\n${order.lastPaymentMethod}$byPart"
                order.lastCollectedBy.isNotBlank() -> "\nby ${order.lastCollectedBy}"
                else -> ""
            }

            val items = order.effectiveItems
            val orderLineSum = items.sumOf {
                if (it.lineTotal > 0.0) it.lineTotal else it.quantity * it.unitPrice
            }.takeIf { it > 0.0 } ?: order.totalAmount

            if (items.isEmpty()) {
                val prodQty = batch?.producedQty ?: 0.0
                val delivQty = batch?.deliveredQty ?: 0.0
                val prodSteps = buildItemRunStepsText(batch, order.itemName, order.quantity, prodQty, order.unit)
                val delivSteps = buildItemDeliveryStepsText(delivs, order.itemName, 1, order.quantity, delivQty, order.unit, includeMediaForSingle = true)
                val matchesFilter = filterQuery.isEmpty() ||
                    order.itemName.lowercase().contains(filterQuery) ||
                    order.dateKey.contains(filterQuery) ||
                    order.lastPaymentMethod.lowercase().contains(filterQuery) ||
                    order.lastCollectedBy.lowercase().contains(filterQuery) ||
                    order.paymentHistory.any { it.collectedBy.lowercase().contains(filterQuery) } ||
                    delivSteps.lowercase().contains(filterQuery)
                if (matchesFilter) {
                    totalTargetQty += order.quantity
                    totalProducedQty += prodQty
                    totalDeliveredQty += delivQty
                    totalBilled += order.totalAmount
                    totalPaid += order.effectivePaidAmount
                    totalDue += order.dueAmount
                    val hasPending = order.dueAmount > 0.009 || delivQty < order.quantity - 0.001 || !allDelivDone
                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                "${order.dateKey} • ${order.itemName.ifBlank { "-" }}\nTotal Order: ${DateKeyUtils.formatQty(order.quantity)} ${order.unit}",
                                "${DateKeyUtils.formatQty(order.quantity)} ${order.unit}",
                                prodSteps,
                                DateKeyUtils.formatCurrency(order.totalAmount),
                                "${DateKeyUtils.formatCurrency(order.effectivePaidAmount)}$payInfoSuffix",
                                DateKeyUtils.formatCurrency(order.dueAmount),
                                delivSteps
                            ),
                            statusBadge = if (order.dueAmount > 0.009) "Due" else delivShort,
                            highlightWarning = hasPending
                        )
                    )
                }
            } else {
                items.forEachIndexed { idx, line ->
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
                        line.itemName.lowercase().contains(filterQuery) ||
                        line.brandType.lowercase().contains(filterQuery) ||
                        order.dateKey.contains(filterQuery) ||
                        order.lastPaymentMethod.lowercase().contains(filterQuery) ||
                        order.lastCollectedBy.lowercase().contains(filterQuery) ||
                        (order.urgentDelivery && "urgent".contains(filterQuery)) ||
                        order.paymentHistory.any { it.collectedBy.lowercase().contains(filterQuery) } ||
                        delivSteps.lowercase().contains(filterQuery)
                    if (!matchesFilter) return@forEachIndexed

                    val lineAmt = if (line.lineTotal > 0.0) line.lineTotal else line.quantity * line.unitPrice
                    val ratio = if (orderLineSum > 0.0) (lineAmt / orderLineSum).coerceIn(0.0, 1.0) else (1.0 / items.size)
                    val itemTotal = if (order.totalAmount > 0.0) order.totalAmount * ratio else lineAmt
                    val itemPaid = order.effectivePaidAmount * ratio
                    val itemDue = (itemTotal - itemPaid).coerceAtLeast(0.0)

                    totalTargetQty += line.quantity
                    totalProducedQty += itemProd
                    totalDeliveredQty += itemDeliv
                    totalBilled += itemTotal
                    totalPaid += itemPaid
                    totalDue += itemDue

                    val metaParts = listOfNotNull(
                        line.itemSize.takeIf { it.isNotBlank() },
                        line.brandType.takeIf { it.isNotBlank() },
                        if (order.urgentDelivery) "URGENT" else null
                    )
                    val metaTag = if (metaParts.isNotEmpty()) " [${metaParts.joinToString(" • ")}]" else ""
                    val withinPrefix = if (order.deliveryWithinDays > 0) "Within ${order.deliveryWithinDays}d • " else ""
                    val estNote = when {
                        order.estimatedDeliveryDate.isNotBlank() -> "\n${withinPrefix}Est: ${order.estimatedDeliveryDate}"
                        order.deliveryWithinDays > 0 -> "\nWithin ${order.deliveryWithinDays}d"
                        else -> ""
                    }
                    val hasPending = itemDue > 0.009 || itemDeliv < line.quantity - 0.001 || !allDelivDone
                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                "${order.dateKey} • ${line.itemName}$metaTag\nTotal Order: ${DateKeyUtils.formatQty(line.quantity)} ${line.unit}$estNote",
                                "${DateKeyUtils.formatQty(line.quantity)} ${line.unit}",
                                prodSteps,
                                DateKeyUtils.formatCurrency(itemTotal),
                                "${DateKeyUtils.formatCurrency(itemPaid)}$payInfoSuffix",
                                DateKeyUtils.formatCurrency(itemDue),
                                delivSteps
                            ),
                            statusBadge = if (itemDue > 0.009) "Due" else delivShort,
                            highlightWarning = hasPending || order.urgentDelivery
                        )
                    )
                }
            }
        }

        // Standalone batches for this customer (not linked to an active order above)
        activeProds.filter { it.id !in linkedBatchIds }.forEach { batch ->
            val delivs = resolveBatchDelivs(batch, batch.orderId)
            val allDelivDone = isBatchFullyDelivered(delivs, batch)
            val delivShort = when {
                delivs.isEmpty() -> "In Prod"
                delivs.size == 1 -> delivs.first().deliveryStatus.label
                else -> "${delivs.size}x Disp"
            }
            if (batch.items.isNotEmpty()) {
                batch.items.forEach { pLine ->
                    val prodSteps = buildItemRunStepsText(batch, pLine.itemName, pLine.targetQty, pLine.producedQty, pLine.unit)
                    val delivSteps = buildItemDeliveryStepsText(delivs, pLine.itemName, batch.items.size, pLine.targetQty, pLine.deliveredQty, pLine.unit, includeMediaForSingle = true)
                    val matchesFilter = filterQuery.isEmpty() ||
                        pLine.itemName.lowercase().contains(filterQuery) ||
                        pLine.brandType.lowercase().contains(filterQuery) ||
                        batch.dateKey.contains(filterQuery) ||
                        delivSteps.lowercase().contains(filterQuery)
                    if (!matchesFilter) return@forEach
                    val amt = pLine.targetQty * pLine.unitPrice
                    totalTargetQty += pLine.targetQty
                    totalProducedQty += pLine.producedQty
                    totalDeliveredQty += pLine.deliveredQty
                    totalBilled += amt
                    totalDue += amt
                    val metaParts = listOfNotNull(
                        pLine.itemSize.takeIf { it.isNotBlank() },
                        pLine.brandType.takeIf { it.isNotBlank() }
                    )
                    val metaTag = if (metaParts.isNotEmpty()) " [${metaParts.joinToString(" • ")}]" else ""
                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                "${batch.dateKey} • ${pLine.itemName}$metaTag (Batch)\nTotal Order: ${DateKeyUtils.formatQty(pLine.targetQty)} ${pLine.unit}",
                                "${DateKeyUtils.formatQty(pLine.targetQty)} ${pLine.unit}",
                                prodSteps,
                                DateKeyUtils.formatCurrency(amt),
                                "৳0",
                                DateKeyUtils.formatCurrency(amt),
                                delivSteps
                            ),
                            statusBadge = delivShort,
                            highlightWarning = pLine.deliveredQty < pLine.targetQty - 0.001 || !allDelivDone
                        )
                    )
                }
            } else {
                val prodSteps = buildItemRunStepsText(batch, batch.productName, batch.targetQty, batch.producedQty, batch.unit)
                val delivSteps = buildItemDeliveryStepsText(delivs, batch.productName, 1, batch.targetQty, batch.deliveredQty, batch.unit, includeMediaForSingle = true)
                val matchesFilter = filterQuery.isEmpty() ||
                    batch.productName.lowercase().contains(filterQuery) ||
                    batch.dateKey.contains(filterQuery) ||
                    delivSteps.lowercase().contains(filterQuery)
                if (matchesFilter) {
                    totalTargetQty += batch.targetQty
                    totalProducedQty += batch.producedQty
                    totalDeliveredQty += batch.deliveredQty
                    totalBilled += batch.codAmount
                    totalDue += batch.codAmount
                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                "${batch.dateKey} • ${batch.productName} (Batch)\nTotal Order: ${DateKeyUtils.formatQty(batch.targetQty)} ${batch.unit}",
                                "${DateKeyUtils.formatQty(batch.targetQty)} ${batch.unit}",
                                prodSteps,
                                DateKeyUtils.formatCurrency(batch.codAmount),
                                "৳0",
                                DateKeyUtils.formatCurrency(batch.codAmount),
                                delivSteps
                            ),
                            statusBadge = delivShort,
                            highlightWarning = batch.deliveredQty < batch.targetQty - 0.001 || !allDelivDone
                        )
                    )
                }
            }
        }

        val deliveredCount = activeDelivs.count { it.deliveryStatus == DeliveryStatus.DELIVERED }
        val remainingOrderQtyDue = (totalTargetQty - totalDeliveredQty).coerceAtLeast(0.0)
        val custCompanyCourier = activeDelivs.sumOf { it.companyCourierCharge }
        val custCustomerCourier = activeDelivs.sumOf { it.customerCourierCharge }
        val custNetBalance = totalPaid - custCompanyCourier

        val paymentHistoryEntries = activeOrders
            .flatMap { o ->
                o.paymentHistory.map { entry ->
                    val byPart = if (entry.collectedBy.isNotBlank()) " • by ${entry.collectedBy}" else ""
                    val refPart = if (entry.referenceNote.isNotBlank()) " • ${entry.referenceNote}" else ""
                    Triple(entry.paidDate, entry.amount, "${entry.paymentMethod}$byPart$refPart")
                }
            }
            .sortedByDescending { it.first }

        val scopeDetails = buildList {
            if (customer.businessType.isNotBlank()) add(customer.businessType)
            if (customer.phone.isNotBlank()) add(customer.phone)
            if (useDateRange) add("$fromDate to $toDate") else add("All Time")
        }.joinToString(" • ")

        val summaryText = buildString {
            appendLine("*DailyOps - Customer Statement Report*")
            appendLine("Customer: ${customer.name}")
            if (customer.businessType.isNotBlank()) appendLine("Business Type: ${customer.businessType}")
            if (customer.phone.isNotBlank()) appendLine("Phone: ${customer.phone}")
            if (customer.address.isNotBlank()) appendLine("Address: ${customer.address}")
            appendLine("Period: ${if (useDateRange) "$fromDate to $toDate" else "All Time"}")
            appendLine("Orders: ${activeOrders.size} | Total Billed: ${DateKeyUtils.formatCurrency(totalBilled)}")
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
                appendLine()
                appendLine("Step-by-Step Itemized Ledger (${rows.size}):")
                rows.take(40).forEachIndexed { i, r ->
                    appendLine("${i + 1}. ${r.cells[0].replace("\n", " | ")}")
                    appendLine("   Prod: ${r.cells[2].replace("\n", " | ")}")
                    appendLine("   Deliv: ${r.cells[6].replace("\n", " | ")}")
                    appendLine("   Total ${r.cells[3]} | Paid ${r.cells[4].replace("\n", " ")} | Pay Due ${r.cells[5]}")
                }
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
                ReportMetricKpi("Total Billed", DateKeyUtils.formatCurrency(totalBilled)),
                ReportMetricKpi("Collected", DateKeyUtils.formatCurrency(totalPaid)),
                ReportMetricKpi("Courier (Own)", DateKeyUtils.formatCurrency(custCompanyCourier)),
                ReportMetricKpi("Net Acc. Bal.", DateKeyUtils.formatCurrency(custNetBalance)),
                ReportMetricKpi("Courier (Cust)", DateKeyUtils.formatCurrency(custCustomerCourier)),
                ReportMetricKpi("Pay Due", DateKeyUtils.formatCurrency(totalDue)),
                ReportMetricKpi("Produced", "${DateKeyUtils.formatQty(totalProducedQty)} / ${DateKeyUtils.formatQty(totalTargetQty)}"),
                ReportMetricKpi("Deliv / Due Qty", "${DateKeyUtils.formatQty(totalDeliveredQty)} / ${DateKeyUtils.formatQty(remainingOrderQtyDue)}")
            ),
            columnHeaders = listOf("Date / Item", "Total Order", "Production Steps", "Total", "Paid (Method)", "Pay Due", "Delivery & Due Steps"),
            columnWeights = listOf(1.45f, 0.75f, 1.35f, 0.85f, 1.05f, 0.85f, 1.65f),
            rows = rows,
            totalsRow = listOf(
                "TOTAL (${rows.size} items)",
                DateKeyUtils.formatQty(totalTargetQty),
                "${DateKeyUtils.formatQty(totalProducedQty)}/${DateKeyUtils.formatQty(totalTargetQty)}",
                DateKeyUtils.formatCurrency(totalBilled),
                DateKeyUtils.formatCurrency(totalPaid),
                DateKeyUtils.formatCurrency(totalDue),
                "Net ${DateKeyUtils.formatCurrency(custNetBalance)} • Deliv ${DateKeyUtils.formatQty(totalDeliveredQty)}"
            ),
            textSummary = summaryText,
            fileBaseName = "DailyOps_Customer_${safeCustomerFile}_$stamp"
        )
    }
}
