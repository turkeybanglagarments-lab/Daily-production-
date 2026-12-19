package com.example.reports

import com.example.data.model.CustomerIdentityUtils
import com.example.data.model.CustomerOrder
import com.example.data.model.DateKeyUtils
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

object ReportDataBuilder {

    fun build(
        mode: ReportMode,
        selectedDateKey: String,
        startDateKey: String,
        endDateKey: String,
        filterQuery: String,
        allOrders: List<CustomerOrder>,
        allProductions: List<ProductionBatch>,
        allDeliveries: List<DeliveryRecord>
    ): ReportDocument {
        val generatedAt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val cleanQuery = filterQuery.trim().lowercase()

        return when (mode) {
            ReportMode.DAILY_WISE -> buildDailyWise(
                dateKey = selectedDateKey,
                generatedAt = generatedAt,
                stamp = stamp,
                filterQuery = cleanQuery,
                allOrders = allOrders,
                allProductions = allProductions,
                allDeliveries = allDeliveries
            )

            ReportMode.DATE_WISE -> buildDateWise(
                rawStart = startDateKey,
                rawEnd = endDateKey,
                generatedAt = generatedAt,
                stamp = stamp,
                allOrders = allOrders,
                allProductions = allProductions,
                allDeliveries = allDeliveries
            )

            ReportMode.CUSTOMER_WISE -> buildCustomerWise(
                generatedAt = generatedAt,
                stamp = stamp,
                filterQuery = cleanQuery,
                allOrders = allOrders,
                allProductions = allProductions,
                allDeliveries = allDeliveries
            )

            ReportMode.PRODUCT_WISE -> buildProductWise(
                generatedAt = generatedAt,
                stamp = stamp,
                filterQuery = cleanQuery,
                allOrders = allOrders,
                allProductions = allProductions
            )
        }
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
                    o.customerPhone.lowercase().contains(filterQuery)
            }
        val dayProds = allProductions.filter { it.dateKey == dateKey }
            .filter { b ->
                filterQuery.isEmpty() ||
                    b.customerName.lowercase().contains(filterQuery) ||
                    b.productName.lowercase().contains(filterQuery) ||
                    b.batchCode.lowercase().contains(filterQuery)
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
                            DateKeyUtils.formatCurrency(order.effectivePaidAmount),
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

                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                order.customerName.ifBlank { "Walk-in" },
                                "${lineItem.itemName} (${DateKeyUtils.formatQty(lineItem.quantity)} ${lineItem.unit})",
                                "${DateKeyUtils.formatQty(itemProduced)}/${DateKeyUtils.formatQty(lineItem.quantity)} ${lineItem.unit}",
                                DateKeyUtils.formatCurrency(itemTotal),
                                DateKeyUtils.formatCurrency(itemPaid),
                                DateKeyUtils.formatCurrency(itemDue),
                                delivText
                            ),
                            statusBadge = delivText,
                            highlightWarning = hasDue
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
                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                batch.customerName.ifBlank { "Stock Batch" },
                                "${pLine.itemName} (${DateKeyUtils.formatQty(pLine.targetQty)} ${pLine.unit})",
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
        val totalTarget = dayProds.sumOf { it.targetQty }
        val totalProduced = dayProds.sumOf { it.producedQty }
        val deliveredCount = dayDelivs.count { it.deliveryStatus == DeliveryStatus.DELIVERED }

        val summaryText = buildString {
            appendLine("*DailyOps - Daily Report*")
            appendLine("Date: ${DateKeyUtils.formatDisplay(dateKey)} ($dateKey)")
            appendLine("Orders: ${dayOrders.size} | Total: ${DateKeyUtils.formatCurrency(totalOrderAmt)}")
            appendLine("Paid: ${DateKeyUtils.formatCurrency(totalPaid)} | Due: ${DateKeyUtils.formatCurrency(totalDue)}")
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
                ReportMetricKpi("Paid / Due", "${DateKeyUtils.formatCurrency(totalPaid)} / ${DateKeyUtils.formatCurrency(totalDue)}"),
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

        val rangeOrders = allOrders.filter { it.dateKey in fromDate..toDate && it.orderStatus != OrderStatus.CANCELLED }
        val rangeProds = allProductions.filter { it.dateKey in fromDate..toDate }
        val rangeDelivs = allDeliveries.filter { it.dateKey in fromDate..toDate }

        val dateKeys = (rangeOrders.map { it.dateKey } + rangeProds.map { it.dateKey } + rangeDelivs.map { it.dateKey })
            .distinct()
            .sortedDescending()

        val ordersByDate = rangeOrders.groupBy { it.dateKey }
        val prodsByDate = rangeProds.groupBy { it.dateKey }
        val delivsByDate = rangeDelivs.groupBy { it.dateKey }

        val rows = dateKeys.map { dk ->
            val dOrders = ordersByDate[dk].orEmpty()
            val dProds = prodsByDate[dk].orEmpty()
            val dDelivs = delivsByDate[dk].orEmpty()
            val amt = dOrders.sumOf { it.totalAmount }
            val paid = dOrders.sumOf { it.effectivePaidAmount }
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
                    DateKeyUtils.formatCurrency(paid),
                    DateKeyUtils.formatCurrency(due),
                    "${DateKeyUtils.formatQty(produced)}/${DateKeyUtils.formatQty(target)}",
                    "$delivDone/${dDelivs.size}"
                ),
                statusBadge = if (hasPending) "Pending" else "Cleared",
                highlightWarning = hasPending
            )
        }

        val grandAmt = rangeOrders.sumOf { it.totalAmount }
        val grandPaid = rangeOrders.sumOf { it.effectivePaidAmount }
        val grandDue = rangeOrders.sumOf { it.dueAmount }
        val grandTarget = rangeProds.sumOf { it.targetQty }
        val grandProduced = rangeProds.sumOf { it.producedQty }
        val grandDelivDone = rangeDelivs.count { it.deliveryStatus == DeliveryStatus.DELIVERED }

        val summaryText = buildString {
            appendLine("*DailyOps - Date Wise Report*")
            appendLine("Period: $fromDate to $toDate (${dateKeys.size} active day(s))")
            appendLine("Orders: ${rangeOrders.size} | Total: ${DateKeyUtils.formatCurrency(grandAmt)}")
            appendLine("Paid: ${DateKeyUtils.formatCurrency(grandPaid)} | Due: ${DateKeyUtils.formatCurrency(grandDue)}")
            appendLine("Production: ${DateKeyUtils.formatQty(grandProduced)} / ${DateKeyUtils.formatQty(grandTarget)}")
            appendLine("Delivered: $grandDelivDone / ${rangeDelivs.size}")
            if (rows.isNotEmpty()) {
                appendLine()
                rows.take(15).forEach { r ->
                    appendLine("${r.cells[0]}: ${r.cells[1]} ord | ${r.cells[2]} | Due ${r.cells[4]} | Prod ${r.cells[5]}")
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
                ReportMetricKpi("Total Due", DateKeyUtils.formatCurrency(grandDue)),
                ReportMetricKpi("Produced", "${DateKeyUtils.formatQty(grandProduced)} / ${DateKeyUtils.formatQty(grandTarget)}")
            ),
            columnHeaders = listOf("Date", "Orders", "Order Amt", "Paid", "Due", "Prod/Tgt", "Delivered"),
            columnWeights = listOf(1.2f, 0.7f, 1.1f, 1.0f, 1.0f, 1.1f, 0.9f),
            rows = rows,
            totalsRow = listOf(
                "TOTAL (${dateKeys.size}d)",
                "${rangeOrders.size}",
                DateKeyUtils.formatCurrency(grandAmt),
                DateKeyUtils.formatCurrency(grandPaid),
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

                    rows.add(
                        ReportTableRow(
                            cells = listOf(
                                custLabel,
                                "${line.itemName} (${order.dateKey})",
                                "${DateKeyUtils.formatQty(line.quantity)} ${line.unit}",
                                DateKeyUtils.formatCurrency(itemTotal),
                                DateKeyUtils.formatCurrency(itemPaid),
                                DateKeyUtils.formatCurrency(itemDue),
                                "${DateKeyUtils.formatQty(itemRemProd)} ${line.unit} rem"
                            ),
                            statusBadge = if (hasPending) "Due / Pend" else "Clear",
                            highlightWarning = hasPending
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
                        rows.add(
                            ReportTableRow(
                                cells = listOf(
                                    custLabel,
                                    "${line.itemName} (${batch.dateKey})",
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
}
