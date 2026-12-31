package com.example.data.model

import com.example.ui.viewmodel.DailyOpsDashboardUi

enum class DashboardSearchSection(val label: String) {
    ORDER("Order"),
    PRODUCTION("Production"),
    DAILY_PROD("Daily Prod & QC"),
    RAW_MATERIAL("Raw Material"),
    DELIVERY("Delivery"),
    EXPENSE("Expense"),
    CUSTOMER("Customer"),
    ITEM_CATALOG("Items & Price"),
    BANK_MOBILE("Bank & Mobile")
}

sealed interface DashboardSearchAction {
    data class EditOrder(val order: CustomerOrder) : DashboardSearchAction
    data class EditProduction(val batch: ProductionBatch) : DashboardSearchAction
    data class EditDailyProduction(val log: DailyProductionLog) : DashboardSearchAction
    data class EditQc(val record: QcRecord) : DashboardSearchAction
    data class EditRawMaterial(val entry: RawMaterialEntry) : DashboardSearchAction
    data class EditDelivery(val delivery: DeliveryRecord) : DashboardSearchAction
    data class EditExpense(val expense: DailyExpense) : DashboardSearchAction
    data class CreateOrderForCustomer(val customer: CustomerProfile) : DashboardSearchAction
    data class OpenSection(val section: DashboardSearchSection) : DashboardSearchAction
}

data class DashboardSearchResultItem(
    val id: String,
    val section: DashboardSearchSection,
    val title: String,
    val subtitle: String,
    val metricBadge: String,
    val secondaryBadge: String = "",
    val dateKey: String = "",
    val score: Int = 1,
    val tableColumns: List<String> = emptyList(),
    val action: DashboardSearchAction
)

data class DashboardSearchReport(
    val query: String,
    val effectiveTokens: List<String>,
    val results: List<DashboardSearchResultItem>,
    val sectionCounts: Map<DashboardSearchSection, Int>,
    val totalMatchedCount: Int,
    val matchedContextForAi: String
)

object DashboardUniversalSearch {

    private val STOP_WORDS = setOf(
        "er", "ta", "ti", "gulo", "gula", "sob", "shob", "sokol", "sokoler", "kache", "theke",
        "diye", "koro", "dao", "dekhao", "dekhan", "show", "all", "list", "table", "akare",
        "vabe", "bhabe", "jevabe", "jemon", "format", "detail", "details", "report", "summary",
        "of", "for", "in", "on", "to", "the", "a", "an", "and", "or", "with", "my", "me", "find",
        "search", "give", "please", "pls", "ki", "koto", "koita", "ache", "hoyeche", "hishab",
        "hisab", "amar", "jeta", "caibo", "chaibo", "bangla", "banglai", "english", "chart"
    )

    fun extractTokens(query: String): List<String> {
        val rawTokens = query.trim()
            .lowercase()
            .split(Regex("[\\s,;|/?!।]+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (rawTokens.isEmpty()) return emptyList()
        val meaningful = rawTokens.filter { it !in STOP_WORDS && it.length >= 2 }
        return if (meaningful.isNotEmpty()) meaningful.distinct() else rawTokens.distinct()
    }

    private fun scoreTextMatch(
        searchableText: String,
        tokens: List<String>,
        rawQueryLower: String
    ): Int {
        if (tokens.isEmpty() && rawQueryLower.isBlank()) return 0
        val hay = searchableText.lowercase()
        var score = 0
        if (rawQueryLower.length >= 2 && hay.contains(rawQueryLower)) {
            score += 10
        }
        var matchedTokens = 0
        tokens.forEach { token ->
            if (hay.contains(token)) {
                matchedTokens++
                score += if (token.length >= 4) 4 else 2
            }
        }
        if (matchedTokens == 0) return 0
        if (matchedTokens == tokens.size && tokens.size > 1) {
            score += 8
        }
        return score
    }

    fun search(
        query: String,
        dashboard: DailyOpsDashboardUi,
        sectionFilter: DashboardSearchSection? = null,
        maxResults: Int = 80,
        showAllWhenBlank: Boolean = false
    ): DashboardSearchReport {
        val trimmed = query.trim()
        val rawLower = trimmed.lowercase()
        val isBrowseAll = (trimmed.isBlank() && showAllWhenBlank) ||
            rawLower in setOf("all", "shob", "sob", "sokol", "show all")
        val tokens = if (isBrowseAll) emptyList() else extractTokens(trimmed)
        if (trimmed.isBlank() && !showAllWhenBlank) {
            return DashboardSearchReport(
                query = "",
                effectiveTokens = emptyList(),
                results = emptyList(),
                sectionCounts = emptyMap(),
                totalMatchedCount = 0,
                matchedContextForAi = ""
            )
        }

        fun matchScore(searchableText: String): Int =
            if (isBrowseAll) 1 else scoreTextMatch(searchableText, tokens, rawLower)

        val allMatches = mutableListOf<DashboardSearchResultItem>()

        // 1. Orders
        if (sectionFilter == null || sectionFilter == DashboardSearchSection.ORDER) {
            dashboard.allOrders.forEach { o ->
                val text = buildString {
                    append("order ")
                    append(o.customerName).append(' ')
                    append(o.customerPhone).append(' ')
                    append(o.dateKey).append(' ')
                    append(o.itemName).append(' ')
                    append(o.orderStatus.label).append(' ')
                    append(o.paymentState.label).append(' ')
                    append(o.lastPaymentMethod).append(' ')
                    append(o.lastChequeNumber).append(' ')
                    append(o.lastChequePersonName).append(' ')
                    append(o.notes).append(' ')
                    if (o.dueAmount > 0.009) append("due unpaid partial ")
                    o.effectiveItems.forEach {
                        append(it.itemName).append(' ').append(it.itemSize).append(' ').append(it.brandType).append(' ')
                    }
                }
                val s = matchScore(text)
                if (s > 0) {
                    val itemsLabel = o.effectiveItems.joinToString(", ") {
                        "${it.itemName} (${DateKeyUtils.formatQty(it.quantity)} ${it.unit})"
                    }.ifBlank { o.itemName }
                    allMatches.add(
                        DashboardSearchResultItem(
                            id = "sr_ord_${o.id}",
                            section = DashboardSearchSection.ORDER,
                            title = "${o.customerName} • $itemsLabel",
                            subtitle = "${o.dateKey} • ${o.orderStatus.label} • Paid ${DateKeyUtils.formatCurrency(o.effectivePaidAmount)}",
                            metricBadge = DateKeyUtils.formatCurrency(o.totalAmount),
                            secondaryBadge = if (o.dueAmount > 0.009) "Due ${DateKeyUtils.formatCurrency(o.dueAmount)}" else o.paymentState.label,
                            dateKey = o.dateKey,
                            score = s,
                            tableColumns = listOf("Order", o.dateKey, o.customerName, itemsLabel, DateKeyUtils.formatCurrency(o.totalAmount), if (o.dueAmount > 0.009) "Due ${DateKeyUtils.formatCurrency(o.dueAmount)}" else "Paid"),
                            action = DashboardSearchAction.EditOrder(o)
                        )
                    )
                }
            }
        }

        // 2. Production Batches
        if (sectionFilter == null || sectionFilter == DashboardSearchSection.PRODUCTION) {
            dashboard.allProductions.forEach { b ->
                val text = buildString {
                    append("production batch ")
                    append(b.productName).append(' ')
                    append(b.customerName).append(' ')
                    append(b.batchCode).append(' ')
                    append(b.dateKey).append(' ')
                    append(b.productionStatus.label).append(' ')
                    append(b.shiftOrLine).append(' ')
                    append(b.supervisor).append(' ')
                    b.items.forEach {
                        append(it.itemName).append(' ').append(it.itemSize).append(' ').append(it.brandType).append(' ')
                    }
                }
                val s = matchScore(text)
                if (s > 0) {
                    val custPart = b.customerName.ifBlank { "Internal" }
                    allMatches.add(
                        DashboardSearchResultItem(
                            id = "sr_prod_${b.id}",
                            section = DashboardSearchSection.PRODUCTION,
                            title = "${b.productName} ($custPart)",
                            subtitle = "${b.dateKey} • ${b.batchCode.ifBlank { "Batch" }} • Target ${DateKeyUtils.formatQty(b.targetQty)} • Deliv ${DateKeyUtils.formatQty(b.deliveredQty)}",
                            metricBadge = "Prod ${DateKeyUtils.formatQty(b.producedQty)} ${b.unit}",
                            secondaryBadge = b.productionStatus.label,
                            dateKey = b.dateKey,
                            score = s,
                            tableColumns = listOf("Production", b.dateKey, custPart, b.productName, "${DateKeyUtils.formatQty(b.producedQty)}/${DateKeyUtils.formatQty(b.targetQty)} ${b.unit}", b.productionStatus.label),
                            action = DashboardSearchAction.EditProduction(b)
                        )
                    )
                }
            }
        }

        // 3. Daily Production Logs
        if (sectionFilter == null || sectionFilter == DashboardSearchSection.DAILY_PROD) {
            dashboard.allDailyProductions.forEach { log ->
                val text = "daily production ${log.itemName} ${log.customerName} ${log.itemSize} ${log.brandType} ${log.dateKey} ${log.shiftOrLine} ${log.supervisor} ${log.notes}"
                val s = matchScore(text)
                if (s > 0) {
                    allMatches.add(
                        DashboardSearchResultItem(
                            id = "sr_dprod_${log.id}",
                            section = DashboardSearchSection.DAILY_PROD,
                            title = "${log.itemName}${log.itemSize.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()}",
                            subtitle = "${log.dateKey} • ${log.customerName.ifBlank { log.brandType }} • Shift ${log.shiftOrLine.ifBlank { "-" }}",
                            metricBadge = "${DateKeyUtils.formatQty(log.producedQty)} ${log.unit}",
                            secondaryBadge = log.brandType,
                            dateKey = log.dateKey,
                            score = s,
                            tableColumns = listOf("Daily Prod", log.dateKey, log.customerName.ifBlank { log.brandType }, log.itemName, "${DateKeyUtils.formatQty(log.producedQty)} ${log.unit}", log.shiftOrLine.ifBlank { "-" }),
                            action = DashboardSearchAction.EditDailyProduction(log)
                        )
                    )
                }
            }
        }

        // 4. QC & Pack Records (integrated under Daily Prod & QC)
        if (sectionFilter == null || sectionFilter == DashboardSearchSection.DAILY_PROD) {
            dashboard.allQcRecords.forEach { qc ->
                val text = "daily prod qc pack ${qc.itemName} ${qc.customerName} ${qc.itemSize} ${qc.brandType} ${qc.dateKey} ${qc.packBatchNo} ${qc.inspectorName} ${qc.notes}"
                val s = matchScore(text)
                if (s > 0) {
                    allMatches.add(
                        DashboardSearchResultItem(
                            id = "sr_qc_${qc.id}",
                            section = DashboardSearchSection.DAILY_PROD,
                            title = "QC: ${qc.itemName}${qc.customerName.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()}",
                            subtitle = "${qc.dateKey} • Packed ${DateKeyUtils.formatQty(qc.packedQty)} • Ready ${DateKeyUtils.formatQty(qc.readyAvailableQty)} ${qc.unit}",
                            metricBadge = "Pass ${DateKeyUtils.formatQty(qc.qcPassedQty)} ${qc.unit}",
                            secondaryBadge = qc.packBatchNo.ifBlank { qc.brandType },
                            dateKey = qc.dateKey,
                            score = s,
                            tableColumns = listOf("Daily Prod & QC", qc.dateKey, qc.customerName.ifBlank { qc.brandType }, "QC: ${qc.itemName}", "Pass ${DateKeyUtils.formatQty(qc.qcPassedQty)}", "Ready ${DateKeyUtils.formatQty(qc.readyAvailableQty)}"),
                            action = DashboardSearchAction.EditQc(qc)
                        )
                    )
                }
            }
        }

        // 5. Raw Material Balances + Entries
        if (sectionFilter == null || sectionFilter == DashboardSearchSection.RAW_MATERIAL) {
            dashboard.rawMaterialSummary.balances.forEach { bal ->
                val text = "raw material stock balance ${bal.materialName} ${bal.materialSize} ${bal.unit} ${bal.materialNature.label}"
                val s = matchScore(text)
                if (s > 0) {
                    val sizePart = if (bal.materialSize.isNotBlank()) " (${bal.materialSize})" else ""
                    allMatches.add(
                        DashboardSearchResultItem(
                            id = "sr_rm_bal_${bal.balanceKey}",
                            section = DashboardSearchSection.RAW_MATERIAL,
                            title = "Stock: ${bal.materialName}$sizePart",
                            subtitle = "IN ${DateKeyUtils.formatQty(bal.totalInQty)} • OUT ${DateKeyUtils.formatQty(bal.totalOutQty)} ${bal.unit}",
                            metricBadge = "Stock ${DateKeyUtils.formatQty(bal.balanceQty)} ${bal.unit}",
                            secondaryBadge = if (bal.isLowStock) "LOW STOCK" else bal.materialNature.label,
                            dateKey = bal.lastDateKey,
                            score = s + 2,
                            tableColumns = listOf("RM Stock", bal.lastDateKey, "-", "${bal.materialName}$sizePart", "${DateKeyUtils.formatQty(bal.balanceQty)} ${bal.unit}", "IN ${DateKeyUtils.formatQty(bal.totalInQty)} / OUT ${DateKeyUtils.formatQty(bal.totalOutQty)}"),
                            action = DashboardSearchAction.OpenSection(DashboardSearchSection.RAW_MATERIAL)
                        )
                    )
                }
            }
            dashboard.allRawMaterialEntries.forEach { entry ->
                val text = "raw material entry ${entry.materialName} ${entry.materialSize} ${entry.unit} ${entry.dateKey} ${entry.type.name} ${entry.referenceNo}"
                val s = matchScore(text)
                if (s > 0) {
                    val sizePart = if (entry.materialSize.isNotBlank()) " (${entry.materialSize})" else ""
                    allMatches.add(
                        DashboardSearchResultItem(
                            id = "sr_rm_ent_${entry.id}",
                            section = DashboardSearchSection.RAW_MATERIAL,
                            title = "${entry.type.label}: ${entry.materialName}$sizePart",
                            subtitle = "${entry.dateKey} • ${entry.resolvedSourceType.label}",
                            metricBadge = "${DateKeyUtils.formatQty(entry.quantity)} ${entry.unit}",
                            secondaryBadge = entry.referenceNo,
                            dateKey = entry.dateKey,
                            score = s,
                            tableColumns = listOf("RM ${entry.type.name}", entry.dateKey, entry.resolvedSourceType.label, "${entry.materialName}$sizePart", "${DateKeyUtils.formatQty(entry.quantity)} ${entry.unit}", entry.referenceNo),
                            action = DashboardSearchAction.EditRawMaterial(entry)
                        )
                    )
                }
            }
        }

        // 6. Deliveries
        if (sectionFilter == null || sectionFilter == DashboardSearchSection.DELIVERY) {
            dashboard.allDeliveries.forEach { d ->
                val text = buildString {
                    append("delivery dispatch ")
                    append(d.customerName).append(' ')
                    append(d.customerPhone).append(' ')
                    append(d.itemsSummary).append(' ')
                    append(d.dateKey).append(' ')
                    append(d.deliveryStatus.label).append(' ')
                    append(d.courierName).append(' ')
                    append(d.driverName).append(' ')
                    append(d.companyChallanNo).append(' ')
                    append(d.courierSlipNo).append(' ')
                    append(d.lastPaymentMethod).append(' ')
                    append(d.lastChequeNumber).append(' ')
                    if (d.hasAnyReceivableDue) append("due cod condition ")
                }
                val s = matchScore(text)
                if (s > 0) {
                    allMatches.add(
                        DashboardSearchResultItem(
                            id = "sr_del_${d.id}",
                            section = DashboardSearchSection.DELIVERY,
                            title = "${d.customerName} • ${d.itemsSummary}",
                            subtitle = "${d.dateKey} • ${d.deliveryStatus.label} • ${d.courierName.ifBlank { d.driverName.ifBlank { d.mediaType.label } }}",
                            metricBadge = DateKeyUtils.formatCurrency(d.effectiveDeliveryAmount),
                            secondaryBadge = if (d.hasAnyReceivableDue) "Due ${DateKeyUtils.formatCurrency(d.effectiveReceivableDue)}" else d.deliveryStatus.label,
                            dateKey = d.dateKey,
                            score = s,
                            tableColumns = listOf("Delivery", d.dateKey, d.customerName, d.itemsSummary, DateKeyUtils.formatCurrency(d.effectiveDeliveryAmount), d.deliveryStatus.label),
                            action = DashboardSearchAction.EditDelivery(d)
                        )
                    )
                }
            }
        }

        // 7. Expenses
        if (sectionFilter == null || sectionFilter == DashboardSearchSection.EXPENSE) {
            dashboard.allExpenses.forEach { exp ->
                val text = "expense cost ${exp.title} ${exp.category} ${exp.dateKey} ${exp.paymentMethod} ${exp.chequeNumber} ${exp.chequePersonName} ${exp.notes}"
                val s = matchScore(text)
                if (s > 0) {
                    allMatches.add(
                        DashboardSearchResultItem(
                            id = "sr_exp_${exp.id}",
                            section = DashboardSearchSection.EXPENSE,
                            title = "${exp.title} (${exp.category})",
                            subtitle = "${exp.dateKey} • ${exp.paymentMethod}${exp.chequeNumber.takeIf { it.isNotBlank() }?.let { " • Chq $it" }.orEmpty()}",
                            metricBadge = DateKeyUtils.formatCurrency(exp.amount),
                            secondaryBadge = exp.paymentMethod,
                            dateKey = exp.dateKey,
                            score = s,
                            tableColumns = listOf("Expense", exp.dateKey, exp.category, exp.title, DateKeyUtils.formatCurrency(exp.amount), exp.paymentMethod),
                            action = DashboardSearchAction.EditExpense(exp)
                        )
                    )
                }
            }
        }

        // 8. Customers
        if (sectionFilter == null || sectionFilter == DashboardSearchSection.CUSTOMER) {
            dashboard.allCustomers.forEach { c ->
                val text = "customer client ${c.name} ${c.phone} ${c.businessType} ${c.address} ${c.notes}"
                val s = matchScore(text)
                if (s > 0) {
                    allMatches.add(
                        DashboardSearchResultItem(
                            id = "sr_cust_${c.id}",
                            section = DashboardSearchSection.CUSTOMER,
                            title = c.name,
                            subtitle = listOfNotNull(
                                c.phone.takeIf { it.isNotBlank() },
                                c.businessType.takeIf { it.isNotBlank() },
                                c.address.takeIf { it.isNotBlank() }
                            ).joinToString(" • ").ifBlank { "Saved Customer" },
                            metricBadge = "Customer",
                            secondaryBadge = "Tap to Order",
                            score = s,
                            tableColumns = listOf("Customer", "-", c.name, c.businessType.ifBlank { "-" }, c.phone, c.address),
                            action = DashboardSearchAction.CreateOrderForCustomer(c)
                        )
                    )
                }
            }
        }

        // 9. Items & Regular Prices
        if (sectionFilter == null || sectionFilter == DashboardSearchSection.ITEM_CATALOG) {
            dashboard.allRegularPrices.forEach { rp ->
                val text = "price regular item ${rp.itemName} ${rp.itemSize} ${rp.brandType} ${rp.itemColor} ${rp.unit}"
                val s = matchScore(text)
                if (s > 0) {
                    allMatches.add(
                        DashboardSearchResultItem(
                            id = "sr_rp_${rp.id}",
                            section = DashboardSearchSection.ITEM_CATALOG,
                            title = "${rp.itemName}${rp.itemSize.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()}",
                            subtitle = "${rp.brandType} • Unit ${rp.unit}",
                            metricBadge = DateKeyUtils.formatCurrency(rp.unitPrice),
                            secondaryBadge = "Regular Price",
                            score = s,
                            tableColumns = listOf("Price", "-", rp.brandType, rp.itemName, DateKeyUtils.formatCurrency(rp.unitPrice), rp.unit),
                            action = DashboardSearchAction.OpenSection(DashboardSearchSection.ITEM_CATALOG)
                        )
                    )
                }
            }
            dashboard.savedItems.forEach { si ->
                val text = "saved item catalog ${si.name} ${si.defaultSize} ${si.defaultBrandType} ${si.unit}"
                val s = matchScore(text)
                if (s > 0) {
                    allMatches.add(
                        DashboardSearchResultItem(
                            id = "sr_si_${si.id}",
                            section = DashboardSearchSection.ITEM_CATALOG,
                            title = si.name,
                            subtitle = listOfNotNull(
                                si.defaultSize.takeIf { it.isNotBlank() },
                                si.defaultBrandType.takeIf { it.isNotBlank() },
                                "Unit ${si.unit}"
                            ).joinToString(" • "),
                            metricBadge = if (si.unitPrice > 0.0) DateKeyUtils.formatCurrency(si.unitPrice) else "Catalog",
                            secondaryBadge = "Saved Item",
                            score = s,
                            tableColumns = listOf("Item", "-", si.defaultBrandType.ifBlank { "-" }, si.name, DateKeyUtils.formatCurrency(si.unitPrice), si.unit),
                            action = DashboardSearchAction.OpenSection(DashboardSearchSection.ITEM_CATALOG)
                        )
                    )
                }
            }
        }

        // 10. Bank & Mobile Statements
        if (sectionFilter == null || sectionFilter == DashboardSearchSection.BANK_MOBILE) {
            dashboard.bankMobileStatementSummary.entriesNewestFirst.forEach { bm ->
                val text = "bank mobile ${bm.methodName} ${bm.customerOrPayee} ${bm.particulars} ${bm.dateKey} ${bm.direction.label} ${bm.chequeNumber} ${bm.chequePersonName} ${bm.collectedBy}"
                val s = matchScore(text)
                if (s > 0) {
                    allMatches.add(
                        DashboardSearchResultItem(
                            id = "sr_bm_${bm.id}",
                            section = DashboardSearchSection.BANK_MOBILE,
                            title = "${bm.methodName}: ${bm.customerOrPayee.ifBlank { bm.particulars }}",
                            subtitle = "${bm.dateKey} • ${bm.direction.label} • ${bm.particulars}",
                            metricBadge = DateKeyUtils.formatCurrency(bm.amount),
                            secondaryBadge = bm.chequeNumber.takeIf { it.isNotBlank() }?.let { "Chq $it" } ?: bm.channelType.label,
                            dateKey = bm.dateKey,
                            score = s,
                            tableColumns = listOf("Bank/Mob", bm.dateKey, bm.customerOrPayee, bm.methodName, DateKeyUtils.formatCurrency(bm.amount), bm.direction.label),
                            action = DashboardSearchAction.OpenSection(DashboardSearchSection.BANK_MOBILE)
                        )
                    )
                }
            }
        }

        val sorted = allMatches.sortedWith(
            compareByDescending<DashboardSearchResultItem> { it.score }
                .thenByDescending { it.dateKey }
                .thenBy { it.title.lowercase() }
        )
        val counts = sorted.groupingBy { it.section }.eachCount()
        val limited = sorted.take(maxResults)

        val aiContext = buildString {
            appendLine("Total matches across app: ${sorted.size}")
            if (limited.isNotEmpty()) {
                appendLine("Top matched records (Section | Date | Party | Item/Details | Primary Value | Extra):")
                limited.take(40).forEach { r ->
                    appendLine("- ${r.tableColumns.joinToString(" | ")}")
                }
            }
            if (dashboard.rawMaterialSummary.balances.isNotEmpty()) {
                appendLine("\nCurrent Raw Material Stock Snapshot (top 25):")
                dashboard.rawMaterialSummary.balances.take(25).forEach { b ->
                    appendLine("- ${b.materialName} (${b.materialSize.ifBlank { "-" }}): Stock ${DateKeyUtils.formatQty(b.balanceQty)} ${b.unit} (IN ${DateKeyUtils.formatQty(b.totalInQty)}, OUT ${DateKeyUtils.formatQty(b.totalOutQty)})")
                }
            }
            appendLine("\nAll-Time Orders Count: ${dashboard.allOrders.size}, Productions Count: ${dashboard.allProductions.size}, QC Records: ${dashboard.allQcRecords.size}, Deliveries: ${dashboard.allDeliveries.size}, Expenses: ${dashboard.allExpenses.size}, Customers: ${dashboard.allCustomers.size}")
        }

        return DashboardSearchReport(
            query = trimmed,
            effectiveTokens = tokens,
            results = limited,
            sectionCounts = counts,
            totalMatchedCount = sorted.size,
            matchedContextForAi = aiContext
        )
    }
}
