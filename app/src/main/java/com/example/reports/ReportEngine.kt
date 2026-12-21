package com.example.reports

import com.example.data.model.CustomerIdentityUtils
import com.example.data.model.CustomerOrder
import com.example.data.model.CustomerProfile
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryMedia
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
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
    val highlightWarning: Boolean = false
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

object ReportDataBuilder {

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
        customerUseDateRange: Boolean = false
    ): ReportDocument {
        val generatedAt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val cleanQuery = filterQuery.trim().lowercase()
        val cleanCustomerKey = selectedCustomerKey?.trim()?.takeIf { it.isNotBlank() }

        val (scopedOrders, scopedProds, scopedDelivs) = if (cleanCustomerKey == null) {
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

            ReportMode.PRODUCT_WISE -> buildProductWise(
                generatedAt = generatedAt,
                stamp = stamp,
                filterQuery = cleanQuery,
                allOrders = scopedOrders,
                allProductions = scopedProds
            )
        }

        if (cleanCustomerKey != null && selectedCustomerOption != null && mode != ReportMode.CUSTOMER_WISE) {
            val safeFilePart = selectedCustomerOption.name
                .replace(Regex("[^a-zA-Z0-9]+"), "_")
                .trim('_')
                .ifBlank { "Client" }
                .take(24)
            return doc.copy(
                title = "${selectedCustomerOption.name} • ${doc.title}",
                scopeLabel = "Customer: ${selectedCustomerOption.name} • ${doc.scopeLabel}",
                textSummary = "Customer: ${selectedCustomerOption.name}" +
                    (if (selectedCustomerOption.phone.isNotBlank()) " (${selectedCustomerOption.phone})" else "") +
                    "\n" + doc.textSummary,
                fileBaseName = "${doc.fileBaseName}_$safeFilePart"
            )
        }

        return doc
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
        val dayOrders = allOrders.filter { it.dateKey == dateKey && it.orderStatus != OrderStatus.CANCELLED }
            .filter { o ->
                filterQuery.isEmpty() ||
                    o.customerName.lowercase().contains(filterQuery) ||
                    o.itemName.lowercase().contains(filterQuery) ||
                    o.items.any {
                        it.itemName.lowercase().contains(filterQuery) ||
                            it.brandType.lowercase().contains(filterQuery)
                    } ||
                    o.customerPhone.lowercase().contains(filterQuery) ||
                    (o.urgentDelivery && "urgent".contains(filterQuery))
            }
        val dayProds = allProductions.filter { it.dateKey == dateKey }
            .filter { b ->
                filterQuery.isEmpty() ||
                    b.customerName.lowercase().contains(filterQuery) ||
                    b.productName.lowercase().contains(filterQuery) ||
                    b.items.any {
                        it.itemName.lowercase().contains(filterQuery) ||
                            it.brandType.lowercase().contains(filterQuery)
                    } ||
                    b.batchCode.lowercase().contains(filterQuery) ||
                    (b.urgentDelivery && "urgent".contains(filterQuery))
            }
        val dayDelivs = allDeliveries.filter { it.dateKey == dateKey }

        val prodsByOrderId = dayProds.filter { it.orderId.isNotBlank() }.associateBy { it.orderId }
        val delivsById = allDeliveries.associateBy { it.id }
        val delivsByOrderId = allDeliveries.filter { it.orderId.isNotBlank() }.associateBy { it.orderId }
        val delivsByProdId = allDeliveries.filter { it.productionId.isNotBlank() }.associateBy { it.productionId }

        val rows = mutableListOf<ReportTableRow>()
        val linkedBatchIds = mutableSetOf<String>()

        dayOrders.forEach { order ->
            val batch = prodsByOrderId[order.id]
            if (batch != null) linkedBatchIds.add(batch.id)
            val deliv = batch?.deliveryId?.takeIf { it.isNotBlank() }?.let { delivsById[it] }
                ?: batch?.let { delivsByProdId[it.id] }
                ?: delivsByOrderId[order.id]

            val delivText = deliv?.deliveryStatus?.label ?: "Not Sent"
            val orderItems = order.effectiveItems
            val orderLineSum = orderItems.sumOf {
                if (it.lineTotal > 0.0) it.lineTotal else it.quantity * it.unitPrice
            }.takeIf { it > 0.0 } ?: order.totalAmount

            val collectedByTag = if (order.lastCollectedBy.isNotBlank() && order.effectivePaidAmount > 0.0) {
                "\nby ${order.lastCollectedBy}"
            } else ""

            if (orderItems.isEmpty()) {
                val prodQty = batch?.producedQty ?: 0.0
                val prodText = "${DateKeyUtils.formatQty(prodQty)}/${DateKeyUtils.formatQty(order.quantity)} ${order.unit}"
                val hasDue = order.dueAmount > 0.0 || deliv?.deliveryStatus != DeliveryStatus.DELIVERED
                rows.add(
                    ReportTableRow(
                        cells = listOf(
                            order.customerName.ifBlank { "Walk-in" },
                            order.itemName.ifBlank { "-" },
                            prodText,
                            DateKeyUtils.formatCurrency(order.totalAmount),
                            "${DateKeyUtils.formatCurrency(order.effectivePaidAmount)}$collectedByTag",
                            DateKeyUtils.formatCurrency(order.dueAmount),
                            delivText
                        ),
                        statusBadge = delivText,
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
                    val lineAmt = if (lineItem.lineTotal > 0.0) lineItem.lineTotal else lineItem.quantity * lineItem.unitPrice
                    val ratio = if (orderLineSum > 0.0) (lineAmt / orderLineSum).coerceIn(0.0, 1.0) else (1.0 / orderItems.size)
                    val itemTotal = if (order.totalAmount > 0.0) order.totalAmount * ratio else lineAmt
                    val itemPaid = order.effectivePaidAmount * ratio
                    val itemDue = (itemTotal - itemPaid).coerceAtLeast(0.0)
                    val hasDue = itemDue > 0.0 || itemProduced < lineItem.quantity || deliv?.deliveryStatus != DeliveryStatus.DELIVERED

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
                                order.customerName.ifBlank { "Walk-in" },
                                "${lineItem.itemName}$metaTag (${DateKeyUtils.formatQty(lineItem.quantity)} ${lineItem.unit})",
                                "${DateKeyUtils.formatQty(itemProduced)}/${DateKeyUtils.formatQty(lineItem.quantity)} ${lineItem.unit}",
                                DateKeyUtils.formatCurrency(itemTotal),
                                "${DateKeyUtils.formatCurrency(itemPaid)}$collectedByTag",
                                DateKeyUtils.formatCurrency(itemDue),
                                delivText
                            ),
                            statusBadge = delivText,
                            highlightWarning = hasDue || order.urgentDelivery
                        )
                    )
                }
            }
        }

        // Also include standalone production batches (not linked to an order on this date), one row per item
        dayProds.filter { it.id !in linkedBatchIds }.forEach { batch ->
            val deliv = batch.deliveryId.takeIf { it.isNotBlank() }?.let { delivsById[it] }
                ?: delivsByProdId[batch.id]
            val delivText = deliv?.deliveryStatus?.label ?: "In Prod"
            if (batch.items.isNotEmpty()) {
                batch.items.forEach { pLine ->
                    val lineValue = pLine.producedQty * pLine.unitPrice
                    val metaParts = listOfNotNull(
                        pLine.itemSize.takeIf { it.isNotBlank() },
                        pLine.brandType.takeIf { it.isNotBlank() }
                    )
                    val metaTag = if (metaParts.isNotEmpty()) " [${metaParts.joinToString(" • ")}]" else ""
                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                batch.customerName.ifBlank { "Stock Batch" },
                                "${pLine.itemName}$metaTag (${DateKeyUtils.formatQty(pLine.targetQty)} ${pLine.unit})",
                                "${DateKeyUtils.formatQty(pLine.producedQty)}/${DateKeyUtils.formatQty(pLine.targetQty)} ${pLine.unit}",
                                DateKeyUtils.formatCurrency(lineValue),
                                "৳0",
                                DateKeyUtils.formatCurrency(lineValue),
                                delivText
                            ),
                            statusBadge = delivText,
                            highlightWarning = pLine.producedQty < pLine.targetQty || deliv?.deliveryStatus != DeliveryStatus.DELIVERED
                        )
                    )
                }
            } else {
                val prodVal = (batch.producedQty * batch.unitPrice).takeIf { it > 0.0 } ?: batch.codAmount
                rows.add(
                    ReportTableRow(
                        cells = listOf(
                            batch.customerName.ifBlank { "Stock Batch" },
                            batch.productName,
                            "${DateKeyUtils.formatQty(batch.producedQty)}/${DateKeyUtils.formatQty(batch.targetQty)} ${batch.unit}",
                            DateKeyUtils.formatCurrency(prodVal),
                            "৳0",
                            DateKeyUtils.formatCurrency(batch.codAmount),
                            delivText
                        ),
                        statusBadge = delivText,
                        highlightWarning = batch.producedQty < batch.targetQty || deliv?.deliveryStatus != DeliveryStatus.DELIVERED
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
        val totalProduced = dayProds.sumOf { it.producedQty }
        val deliveredCount = dayDelivs.count { it.deliveryStatus == DeliveryStatus.DELIVERED }

        val summaryText = buildString {
            appendLine("*DailyOps - Daily Report*")
            appendLine("Date: ${DateKeyUtils.formatDisplay(dateKey)} ($dateKey)")
            appendLine("Orders: ${dayOrders.size} | Total: ${DateKeyUtils.formatCurrency(totalOrderAmt)}")
            appendLine("Order Paid: ${DateKeyUtils.formatCurrency(totalPaid)} | Due: ${DateKeyUtils.formatCurrency(totalDue)}")
            appendLine("Cash Collected ($dateKey): ${DateKeyUtils.formatCurrency(collectedOnDate)}")
            appendLine("Production: ${DateKeyUtils.formatQty(totalProduced)} / ${DateKeyUtils.formatQty(totalTarget)} qty")
            appendLine("Deliveries: $deliveredCount / ${dayDelivs.size} Delivered")
            if (rows.isNotEmpty()) {
                appendLine()
                appendLine("Items Breakdown (${rows.size}):")
                rows.take(40).forEachIndexed { i, r ->
                    appendLine("${i + 1}. ${r.cells[0]} — ${r.cells[1]} | Prod ${r.cells[2]} | Amt ${r.cells[3]} | Due ${r.cells[5]} | ${r.cells[6]}")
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
                ReportMetricKpi("Order Due", DateKeyUtils.formatCurrency(totalDue)),
                ReportMetricKpi("Produced", "${DateKeyUtils.formatQty(totalProduced)} / ${DateKeyUtils.formatQty(totalTarget)}"),
                ReportMetricKpi("Delivered", "$deliveredCount / ${dayDelivs.size}")
            ),
            columnHeaders = listOf("Customer", "Items", "Prod", "Total", "Paid", "Due", "Delivery"),
            columnWeights = listOf(1.4f, 1.8f, 0.9f, 1.0f, 1.0f, 1.0f, 1.1f),
            rows = rows,
            totalsRow = listOf(
                "TOTAL (${rows.size})",
                "-",
                "${DateKeyUtils.formatQty(totalProduced)}/${DateKeyUtils.formatQty(totalTarget)}",
                DateKeyUtils.formatCurrency(totalOrderAmt),
                DateKeyUtils.formatCurrency(totalPaid),
                DateKeyUtils.formatCurrency(totalDue),
                "$deliveredCount Done"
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
        val collectionDates = allActiveOrders.flatMap { o ->
            if (o.paymentHistory.isNotEmpty()) {
                o.paymentHistory.mapNotNull { DateKeyUtils.normalizeDateKey(it.paidDate) }
            } else if (o.effectivePaidAmount > 0.0) {
                listOfNotNull(DateKeyUtils.normalizeDateKey(o.lastPaidDate.ifBlank { o.dateKey }))
            } else {
                emptyList()
            }
        }.filter { it in fromDate..toDate }

        val dateKeys = (rangeOrders.map { it.dateKey } + rangeProds.map { it.dateKey } + rangeDelivs.map { it.dateKey } + collectionDates)
            .distinct()
            .sortedDescending()

        val ordersByDate = rangeOrders.groupBy { it.dateKey }
        val prodsByDate = rangeProds.groupBy { it.dateKey }
        val delivsByDate = rangeDelivs.groupBy { it.dateKey }

        var grandCollected = 0.0
        val rows = dateKeys.map { dk ->
            val dOrders = ordersByDate[dk].orEmpty()
            val dProds = prodsByDate[dk].orEmpty()
            val dDelivs = delivsByDate[dk].orEmpty()
            val amt = dOrders.sumOf { it.totalAmount }
            val collectedOnDay = allActiveOrders.sumOf { it.collectedAmountOnDate(dk) }
            grandCollected += collectedOnDay
            val due = dOrders.sumOf { it.dueAmount }
            val target = dProds.sumOf { it.targetQty }
            val produced = dProds.sumOf { it.producedQty }
            val delivDone = dDelivs.count { it.deliveryStatus == DeliveryStatus.DELIVERED }
            val hasPending = due > 0.0 || produced < target || delivDone < dDelivs.size

            ReportTableRow(
                cells = listOf(
                    dk,
                    "${dOrders.size}",
                    DateKeyUtils.formatCurrency(amt),
                    DateKeyUtils.formatCurrency(collectedOnDay),
                    DateKeyUtils.formatCurrency(due),
                    "${DateKeyUtils.formatQty(produced)}/${DateKeyUtils.formatQty(target)}",
                    "$delivDone/${dDelivs.size}"
                ),
                statusBadge = if (hasPending) "Pending" else "Cleared",
                highlightWarning = hasPending
            )
        }

        val grandAmt = rangeOrders.sumOf { it.totalAmount }
        val grandDue = rangeOrders.sumOf { it.dueAmount }
        val grandTarget = rangeProds.sumOf { it.targetQty }
        val grandProduced = rangeProds.sumOf { it.producedQty }
        val grandDelivDone = rangeDelivs.count { it.deliveryStatus == DeliveryStatus.DELIVERED }

        val summaryText = buildString {
            appendLine("*DailyOps - Date Wise Report*")
            appendLine("Period: $fromDate to $toDate (${dateKeys.size} active day(s))")
            appendLine("Orders: ${rangeOrders.size} | Total: ${DateKeyUtils.formatCurrency(grandAmt)}")
            appendLine("Collected: ${DateKeyUtils.formatCurrency(grandCollected)} | Order Due: ${DateKeyUtils.formatCurrency(grandDue)}")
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
        val delivsByProdId = allDeliveries.filter { it.productionId.isNotBlank() }.associateBy { it.productionId }
        val delivsByOrderId = allDeliveries.filter { it.orderId.isNotBlank() }.associateBy { it.orderId }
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
            val deliv = batch.deliveryId.takeIf { it.isNotBlank() }?.let { delivsById[it] }
                ?: delivsByProdId[batch.id]
                ?: batch.orderId.takeIf { it.isNotBlank() }?.let { delivsByOrderId[it] }
            val isDelivered = deliv?.deliveryStatus == DeliveryStatus.DELIVERED
            val remProd = (batch.targetQty - batch.producedQty).coerceAtLeast(0.0)
            if (!isDelivered || remProd > 0.0) {
                bucket.undeliveredCount++
            }
        }

        val sortedBuckets = buckets.values
            .filter { b ->
                filterQuery.isEmpty() ||
                    b.name.lowercase().contains(filterQuery) ||
                    b.phone.lowercase().contains(filterQuery)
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
                    val itemRemProd = (line.quantity - itemProd).coerceAtLeast(0.0)
                    val lineAmt = if (line.lineTotal > 0.0) line.lineTotal else line.quantity * line.unitPrice
                    val ratio = if (orderLineSum > 0.0) (lineAmt / orderLineSum).coerceIn(0.0, 1.0) else (1.0 / items.size.coerceAtLeast(1))
                    val itemTotal = if (order.totalAmount > 0.0) order.totalAmount * ratio else lineAmt
                    val itemPaid = order.effectivePaidAmount * ratio
                    val itemDue = (itemTotal - itemPaid).coerceAtLeast(0.0)
                    val hasPending = itemDue > 0.0 || itemRemProd > 0.0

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
                                "${DateKeyUtils.formatQty(itemRemProd)} ${line.unit} rem"
                            ),
                            statusBadge = if (hasPending) "Due / Pend" else "Clear",
                            highlightWarning = hasPending || order.urgentDelivery
                        )
                    )
                }
            }

            // Include any standalone production batches for this customer not linked to an order above
            b.batches.filter { it.id !in linkedBatchIds }.forEach { batch ->
                if (batch.items.isNotEmpty()) {
                    batch.items.forEach { line ->
                        val rem = (line.targetQty - line.producedQty).coerceAtLeast(0.0)
                        val amtLine = line.targetQty * line.unitPrice
                        val metaParts = listOfNotNull(
                            line.itemSize.takeIf { it.isNotBlank() },
                            line.brandType.takeIf { it.isNotBlank() }
                        )
                        val metaTag = if (metaParts.isNotEmpty()) " [${metaParts.joinToString(" • ")}]" else ""
                        rows.add(
                            ReportTableRow(
                                cells = listOf(
                                    custLabel,
                                    "${line.itemName}$metaTag (${batch.dateKey})",
                                    "${DateKeyUtils.formatQty(line.targetQty)} ${line.unit}",
                                    DateKeyUtils.formatCurrency(amtLine),
                                    "৳0",
                                    DateKeyUtils.formatCurrency(amtLine),
                                    "${DateKeyUtils.formatQty(rem)} ${line.unit} rem"
                                ),
                                statusBadge = if (rem > 0.0) "Due / Pend" else "Clear",
                                highlightWarning = rem > 0.0
                            )
                        )
                    }
                } else {
                    val rem = (batch.targetQty - batch.producedQty).coerceAtLeast(0.0)
                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                custLabel,
                                "${batch.productName} (${batch.dateKey})",
                                "${DateKeyUtils.formatQty(batch.targetQty)} ${batch.unit}",
                                DateKeyUtils.formatCurrency(batch.codAmount),
                                "৳0",
                                DateKeyUtils.formatCurrency(batch.codAmount),
                                "${DateKeyUtils.formatQty(rem)} ${batch.unit} rem"
                            ),
                            statusBadge = if (rem > 0.0) "Due / Pend" else "Clear",
                            highlightWarning = rem > 0.0 || batch.codAmount > 0.0
                        )
                    )
                }
            }
        }

        val summaryText = buildString {
            appendLine("*DailyOps - Customer Wise Report*")
            appendLine("Customers: ${sortedBuckets.size} | Total Orders: $totalOrders")
            appendLine("Total Billing: ${DateKeyUtils.formatCurrency(totalAmt)}")
            appendLine("Paid: ${DateKeyUtils.formatCurrency(totalPaid)} | Payment Due: ${DateKeyUtils.formatCurrency(totalDue)}")
            appendLine("Pending Prod Qty: ${DateKeyUtils.formatQty(totalProdRem)} ($totalUndelivered open batches)")
            if (rows.isNotEmpty()) {
                appendLine()
                appendLine("Items Breakdown (${rows.size}):")
                rows.take(40).forEachIndexed { i, r ->
                    appendLine("${i + 1}. ${r.cells[0]} — ${r.cells[1]} (${r.cells[2]}) | Amt ${r.cells[3]} | Due ${r.cells[5]} | Prod Due: ${r.cells[6]}")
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
                ReportMetricKpi("Payment Due", DateKeyUtils.formatCurrency(totalDue)),
                ReportMetricKpi("Prod Qty Due", DateKeyUtils.formatQty(totalProdRem)),
                ReportMetricKpi("Open Batches", "$totalUndelivered")
            ),
            columnHeaders = listOf("Customer", "Item (Date)", "Qty", "Total", "Paid", "Pay Due", "Prod Due"),
            columnWeights = listOf(1.35f, 1.55f, 0.8f, 0.95f, 0.95f, 0.95f, 1.15f),
            rows = rows,
            totalsRow = listOf(
                "TOTAL (${sortedBuckets.size} cust)",
                "$totalOrders orders",
                "-",
                DateKeyUtils.formatCurrency(totalAmt),
                DateKeyUtils.formatCurrency(totalPaid),
                DateKeyUtils.formatCurrency(totalDue),
                "${DateKeyUtils.formatQty(totalProdRem)} qty ($totalUndelivered)"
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
        allProductions: List<ProductionBatch>
    ): ReportDocument {
        val activeOrders = allOrders.filter { it.orderStatus != OrderStatus.CANCELLED }
        val cancelledOrderIds = allOrders.filter { it.orderStatus == OrderStatus.CANCELLED }.map { it.id }.toSet()

        data class ProductBucket(
            var displayName: String,
            var unit: String,
            var orderedQty: Double = 0.0,
            var salesAmount: Double = 0.0,
            var producedQty: Double = 0.0,
            var targetProdQty: Double = 0.0,
            val orderIds: MutableSet<String> = mutableSetOf()
        )

        val buckets = linkedMapOf<String, ProductBucket>()

        activeOrders.forEach { order ->
            order.effectiveItems.forEach { line ->
                val cleanName = line.itemName.trim().ifBlank { "Unnamed Item" }
                val key = "${cleanName.lowercase()}|${line.unit.trim().lowercase()}"
                val bucket = buckets.getOrPut(key) {
                    ProductBucket(displayName = cleanName, unit = line.unit.ifBlank { "pcs" })
                }
                bucket.orderedQty += line.quantity
                val lineAmt = if (line.lineTotal > 0.0) line.lineTotal else line.quantity * line.unitPrice
                bucket.salesAmount += lineAmt
                bucket.orderIds.add(order.id)
            }
        }

        allProductions.forEach { batch ->
            if (batch.orderId in cancelledOrderIds) return@forEach
            if (batch.items.isNotEmpty()) {
                batch.items.forEach { line ->
                    val cleanName = line.itemName.trim().ifBlank { batch.productName.ifBlank { "Unnamed Item" } }
                    val key = "${cleanName.lowercase()}|${line.unit.trim().lowercase()}"
                    val bucket = buckets.getOrPut(key) {
                        ProductBucket(displayName = cleanName, unit = line.unit.ifBlank { "pcs" })
                    }
                    bucket.targetProdQty += line.targetQty
                    bucket.producedQty += line.producedQty
                }
            } else if (batch.productName.isNotBlank()) {
                val cleanName = batch.productName.trim()
                val key = "${cleanName.lowercase()}|${batch.unit.trim().lowercase()}"
                val bucket = buckets.getOrPut(key) {
                    ProductBucket(displayName = cleanName, unit = batch.unit.ifBlank { "pcs" })
                }
                bucket.targetProdQty += batch.targetQty
                bucket.producedQty += batch.producedQty
            }
        }

        val sortedBuckets = buckets.values
            .filter { p ->
                filterQuery.isEmpty() || p.displayName.lowercase().contains(filterQuery)
            }
            .sortedByDescending { maxOf(it.orderedQty, it.targetProdQty) }

        var totalOrdered = 0.0
        var totalProduced = 0.0
        var totalPending = 0.0
        var totalSales = 0.0

        val rows = sortedBuckets.map { p ->
            val effectiveTarget = maxOf(p.orderedQty, p.targetProdQty)
            val pending = (effectiveTarget - p.producedQty).coerceAtLeast(0.0)
            totalOrdered += effectiveTarget
            totalProduced += p.producedQty
            totalPending += pending
            totalSales += p.salesAmount

            ReportTableRow(
                cells = listOf(
                    p.displayName,
                    p.unit,
                    DateKeyUtils.formatQty(effectiveTarget),
                    DateKeyUtils.formatQty(p.producedQty),
                    DateKeyUtils.formatQty(pending),
                    "${p.orderIds.size}",
                    DateKeyUtils.formatCurrency(p.salesAmount)
                ),
                statusBadge = if (pending > 0.0) "Pending" else "Done",
                highlightWarning = pending > 0.0
            )
        }

        val summaryText = buildString {
            appendLine("*DailyOps - Product Wise Report*")
            appendLine("Products: ${sortedBuckets.size}")
            appendLine("Ordered/Target: ${DateKeyUtils.formatQty(totalOrdered)} | Produced: ${DateKeyUtils.formatQty(totalProduced)}")
            appendLine("Pending Production: ${DateKeyUtils.formatQty(totalPending)} | Total Value: ${DateKeyUtils.formatCurrency(totalSales)}")
            if (rows.isNotEmpty()) {
                appendLine()
                rows.take(15).forEachIndexed { i, r ->
                    appendLine("${i + 1}. ${r.cells[0]} (${r.cells[1]}) | Tgt ${r.cells[2]} | Prod ${r.cells[3]} | Pend ${r.cells[4]} | ${r.cells[6]}")
                }
            }
        }.trim()

        return ReportDocument(
            mode = ReportMode.PRODUCT_WISE,
            title = "Product-Wise Summary Report",
            scopeLabel = if (filterQuery.isBlank()) "All Products (${sortedBuckets.size})" else "Filter: \"$filterQuery\" (${sortedBuckets.size})",
            generatedAtLabel = "Generated $generatedAt",
            kpis = listOf(
                ReportMetricKpi("Products", "${sortedBuckets.size}"),
                ReportMetricKpi("Target Qty", DateKeyUtils.formatQty(totalOrdered)),
                ReportMetricKpi("Produced Qty", DateKeyUtils.formatQty(totalProduced)),
                ReportMetricKpi("Pending Qty", DateKeyUtils.formatQty(totalPending)),
                ReportMetricKpi("Sales Value", DateKeyUtils.formatCurrency(totalSales))
            ),
            columnHeaders = listOf("Product", "Unit", "Ordered", "Produced", "Pending", "Orders", "Sales Value"),
            columnWeights = listOf(1.8f, 0.7f, 0.9f, 0.9f, 0.9f, 0.75f, 1.15f),
            rows = rows,
            totalsRow = listOf(
                "TOTAL (${sortedBuckets.size})",
                "-",
                DateKeyUtils.formatQty(totalOrdered),
                DateKeyUtils.formatQty(totalProduced),
                DateKeyUtils.formatQty(totalPending),
                "${activeOrders.size}",
                DateKeyUtils.formatCurrency(totalSales)
            ),
            textSummary = summaryText,
            fileBaseName = "DailyOps_ProductWise_$stamp"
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
                    list.filter { it.dateKey in fromDate..toDate || it.orderId in activeOrderIds }
                } else {
                    list
                }
            }

        val activeDelivs = custDelivs
            .filter { it.orderId !in cancelledOrderIds }
            .let { list ->
                if (useDateRange) {
                    list.filter { it.dateKey in fromDate..toDate || it.orderId in activeOrderIds }
                } else {
                    list
                }
            }

        val batchesByOrderId = activeProds.filter { it.orderId.isNotBlank() }.associateBy { it.orderId }
        val delivsById = activeDelivs.associateBy { it.id }
        val delivsByOrderId = activeDelivs.filter { it.orderId.isNotBlank() }.associateBy { it.orderId }
        val delivsByProdId = activeDelivs.filter { it.productionId.isNotBlank() }.associateBy { it.productionId }

        fun deliveryLabelFor(deliv: DeliveryRecord?): String {
            if (deliv == null) return "Not Sent"
            val mediaPart = when (deliv.mediaType) {
                DeliveryMedia.COURIER -> {
                    val courier = deliv.courierName.ifBlank { "Courier" }
                    val slip = deliv.courierSlipNo.takeIf { it.isNotBlank() }?.let { " #$it" }.orEmpty()
                    val cond = if (deliv.conditionEnabled && deliv.conditionAmount > 0.0) {
                        " (Cond ${DateKeyUtils.formatCurrency(deliv.conditionAmount)})"
                    } else ""
                    "$courier$slip$cond"
                }
                DeliveryMedia.RIDER -> {
                    val drv = deliv.driverName.ifBlank { "Rider" }
                    if (deliv.vehicleNote.isNotBlank()) "$drv (${deliv.vehicleNote})" else drv
                }
            }
            return "${deliv.deliveryStatus.label}\n$mediaPart"
        }

        val rows = mutableListOf<ReportTableRow>()
        val linkedBatchIds = mutableSetOf<String>()

        var totalTargetQty = 0.0
        var totalProducedQty = 0.0
        var totalBilled = 0.0
        var totalPaid = 0.0
        var totalDue = 0.0

        activeOrders.forEach { order ->
            val batch = batchesByOrderId[order.id]
            if (batch != null) linkedBatchIds.add(batch.id)
            val deliv = batch?.deliveryId?.takeIf { it.isNotBlank() }?.let { delivsById[it] }
                ?: batch?.let { delivsByProdId[it.id] }
                ?: delivsByOrderId[order.id]
            val delivText = deliveryLabelFor(deliv)
            val delivShort = deliv?.deliveryStatus?.label ?: "Not Sent"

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
                val matchesFilter = filterQuery.isEmpty() ||
                    order.itemName.lowercase().contains(filterQuery) ||
                    order.dateKey.contains(filterQuery) ||
                    order.lastPaymentMethod.lowercase().contains(filterQuery) ||
                    order.lastCollectedBy.lowercase().contains(filterQuery) ||
                    order.paymentHistory.any { it.collectedBy.lowercase().contains(filterQuery) } ||
                    delivText.lowercase().contains(filterQuery)
                if (matchesFilter) {
                    val prodQty = batch?.producedQty ?: 0.0
                    totalTargetQty += order.quantity
                    totalProducedQty += prodQty
                    totalBilled += order.totalAmount
                    totalPaid += order.effectivePaidAmount
                    totalDue += order.dueAmount
                    val hasPending = order.dueAmount > 0.009 || prodQty < order.quantity || deliv?.deliveryStatus != DeliveryStatus.DELIVERED
                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                "${order.dateKey}\n${order.itemName.ifBlank { "-" }}",
                                "${DateKeyUtils.formatQty(order.quantity)} ${order.unit}",
                                "${DateKeyUtils.formatQty(prodQty)}/${DateKeyUtils.formatQty(order.quantity)}",
                                DateKeyUtils.formatCurrency(order.totalAmount),
                                "${DateKeyUtils.formatCurrency(order.effectivePaidAmount)}$payInfoSuffix",
                                DateKeyUtils.formatCurrency(order.dueAmount),
                                delivText
                            ),
                            statusBadge = if (order.dueAmount > 0.009) "Due" else delivShort,
                            highlightWarning = hasPending
                        )
                    )
                }
            } else {
                items.forEachIndexed { idx, line ->
                    val matchesFilter = filterQuery.isEmpty() ||
                        line.itemName.lowercase().contains(filterQuery) ||
                        line.brandType.lowercase().contains(filterQuery) ||
                        order.dateKey.contains(filterQuery) ||
                        order.lastPaymentMethod.lowercase().contains(filterQuery) ||
                        order.lastCollectedBy.lowercase().contains(filterQuery) ||
                        (order.urgentDelivery && "urgent".contains(filterQuery)) ||
                        order.paymentHistory.any { it.collectedBy.lowercase().contains(filterQuery) } ||
                        delivText.lowercase().contains(filterQuery)
                    if (!matchesFilter) return@forEachIndexed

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
                    val lineAmt = if (line.lineTotal > 0.0) line.lineTotal else line.quantity * line.unitPrice
                    val ratio = if (orderLineSum > 0.0) (lineAmt / orderLineSum).coerceIn(0.0, 1.0) else (1.0 / items.size)
                    val itemTotal = if (order.totalAmount > 0.0) order.totalAmount * ratio else lineAmt
                    val itemPaid = order.effectivePaidAmount * ratio
                    val itemDue = (itemTotal - itemPaid).coerceAtLeast(0.0)

                    totalTargetQty += line.quantity
                    totalProducedQty += itemProd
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
                    val hasPending = itemDue > 0.009 || itemProd < line.quantity || deliv?.deliveryStatus != DeliveryStatus.DELIVERED
                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                "${order.dateKey} • ${line.itemName}$metaTag$estNote",
                                "${DateKeyUtils.formatQty(line.quantity)} ${line.unit}",
                                "${DateKeyUtils.formatQty(itemProd)}/${DateKeyUtils.formatQty(line.quantity)} ${line.unit}",
                                DateKeyUtils.formatCurrency(itemTotal),
                                "${DateKeyUtils.formatCurrency(itemPaid)}$payInfoSuffix",
                                DateKeyUtils.formatCurrency(itemDue),
                                delivText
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
            val deliv = batch.deliveryId.takeIf { it.isNotBlank() }?.let { delivsById[it] }
                ?: delivsByProdId[batch.id]
            val delivText = deliveryLabelFor(deliv)
            val delivShort = deliv?.deliveryStatus?.label ?: "In Prod"
            if (batch.items.isNotEmpty()) {
                batch.items.forEach { pLine ->
                    val matchesFilter = filterQuery.isEmpty() ||
                        pLine.itemName.lowercase().contains(filterQuery) ||
                        pLine.brandType.lowercase().contains(filterQuery) ||
                        batch.dateKey.contains(filterQuery) ||
                        delivText.lowercase().contains(filterQuery)
                    if (!matchesFilter) return@forEach
                    val amt = pLine.targetQty * pLine.unitPrice
                    totalTargetQty += pLine.targetQty
                    totalProducedQty += pLine.producedQty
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
                                "${batch.dateKey} • ${pLine.itemName}$metaTag (Batch)",
                                "${DateKeyUtils.formatQty(pLine.targetQty)} ${pLine.unit}",
                                "${DateKeyUtils.formatQty(pLine.producedQty)}/${DateKeyUtils.formatQty(pLine.targetQty)} ${pLine.unit}",
                                DateKeyUtils.formatCurrency(amt),
                                "৳0",
                                DateKeyUtils.formatCurrency(amt),
                                delivText
                            ),
                            statusBadge = delivShort,
                            highlightWarning = pLine.producedQty < pLine.targetQty || deliv?.deliveryStatus != DeliveryStatus.DELIVERED
                        )
                    )
                }
            } else {
                val matchesFilter = filterQuery.isEmpty() ||
                    batch.productName.lowercase().contains(filterQuery) ||
                    batch.dateKey.contains(filterQuery) ||
                    delivText.lowercase().contains(filterQuery)
                if (matchesFilter) {
                    totalTargetQty += batch.targetQty
                    totalProducedQty += batch.producedQty
                    totalBilled += batch.codAmount
                    totalDue += batch.codAmount
                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                "${batch.dateKey} • ${batch.productName} (Batch)",
                                "${DateKeyUtils.formatQty(batch.targetQty)} ${batch.unit}",
                                "${DateKeyUtils.formatQty(batch.producedQty)}/${DateKeyUtils.formatQty(batch.targetQty)} ${batch.unit}",
                                DateKeyUtils.formatCurrency(batch.codAmount),
                                "৳0",
                                DateKeyUtils.formatCurrency(batch.codAmount),
                                delivText
                            ),
                            statusBadge = delivShort,
                            highlightWarning = batch.producedQty < batch.targetQty || batch.codAmount > 0.0
                        )
                    )
                }
            }
        }

        val deliveredCount = activeDelivs.count { it.deliveryStatus == DeliveryStatus.DELIVERED }
        val pendingProdQty = (totalTargetQty - totalProducedQty).coerceAtLeast(0.0)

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
            appendLine("Collected: ${DateKeyUtils.formatCurrency(totalPaid)} | Remaining Due: ${DateKeyUtils.formatCurrency(totalDue)}")
            appendLine("Production: ${DateKeyUtils.formatQty(totalProducedQty)} / ${DateKeyUtils.formatQty(totalTargetQty)} (Pending ${DateKeyUtils.formatQty(pendingProdQty)})")
            appendLine("Deliveries: $deliveredCount / ${activeDelivs.size} Delivered")
            if (paymentHistoryEntries.isNotEmpty()) {
                appendLine()
                appendLine("Payment History:")
                paymentHistoryEntries.take(15).forEach { (pDate, pAmt, pInfo) ->
                    appendLine("• $pDate: ${DateKeyUtils.formatCurrency(pAmt)} via $pInfo")
                }
            }
            if (rows.isNotEmpty()) {
                appendLine()
                appendLine("Itemized Ledger (${rows.size}):")
                rows.take(40).forEachIndexed { i, r ->
                    appendLine("${i + 1}. ${r.cells[0].replace("\n", " ")} | Qty ${r.cells[1]} | Prod ${r.cells[2]} | Total ${r.cells[3]} | Paid ${r.cells[4].replace("\n", " ")} | Due ${r.cells[5]} | ${r.cells[6].replace("\n", " ")}")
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
                ReportMetricKpi("Pay Due", DateKeyUtils.formatCurrency(totalDue)),
                ReportMetricKpi("Produced", "${DateKeyUtils.formatQty(totalProducedQty)} / ${DateKeyUtils.formatQty(totalTargetQty)}"),
                ReportMetricKpi("Delivered", "$deliveredCount / ${activeDelivs.size}")
            ),
            columnHeaders = listOf("Date / Item", "Qty", "Prod", "Total", "Paid (Method)", "Pay Due", "Delivery"),
            columnWeights = listOf(1.55f, 0.8f, 0.9f, 0.9f, 1.15f, 0.9f, 1.25f),
            rows = rows,
            totalsRow = listOf(
                "TOTAL (${rows.size} items)",
                DateKeyUtils.formatQty(totalTargetQty),
                "${DateKeyUtils.formatQty(totalProducedQty)}/${DateKeyUtils.formatQty(totalTargetQty)}",
                DateKeyUtils.formatCurrency(totalBilled),
                DateKeyUtils.formatCurrency(totalPaid),
                DateKeyUtils.formatCurrency(totalDue),
                "$deliveredCount/${activeDelivs.size} Done"
            ),
            textSummary = summaryText,
            fileBaseName = "DailyOps_Customer_${safeCustomerFile}_$stamp"
        )
    }
}
