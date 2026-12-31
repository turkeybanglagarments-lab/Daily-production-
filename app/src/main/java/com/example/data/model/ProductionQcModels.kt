package com.example.data.model

data class ProductionQcLineInput(
    val lineIndex: Int = 0,
    val itemName: String = "",
    val itemSize: String = "",
    val brandType: String = "",
    val producedQty: Double = 0.0,
    val qcQty: Double = 0.0,
    val unit: String = "pcs",
    val rawMaterialLinks: List<RawMaterialLinkSpec> = emptyList()
)

data class MultiCustomerProductionItemInput(
    val itemName: String = "",
    val itemSize: String = "",
    val brandType: String = "",
    val targetQty: Double = 0.0,
    val producedQty: Double = 0.0,
    val qcQty: Double = 0.0,
    val unit: String = "pcs",
    val unitPrice: Double = 0.0,
    val qcRawMaterialLinks: List<RawMaterialLinkSpec> = emptyList(),
    val prodRawMaterialLinks: List<RawMaterialLinkSpec> = emptyList()
)

data class MultiCustomerProductionGroupInput(
    val customerName: String = "",
    val brandType: String = ItemCatalogUtils.BRANDED,
    val batchCode: String = "",
    val shiftOrLine: String = "",
    val supervisor: String = "",
    val notes: String = "",
    val items: List<MultiCustomerProductionItemInput> = emptyList()
)

object ProductionQcSyncHelper {
    const val QC_DOC_PREFIX = "prodqc_"

    fun sanitizeBatchIdForDoc(batchId: String): String =
        batchId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(48)

    fun buildDeterministicQcDocPrefix(batchId: String): String {
        val cleanBatch = sanitizeBatchIdForDoc(batchId)
        return "${QC_DOC_PREFIX}${cleanBatch}_"
    }

    fun buildDeterministicQcDocId(batchId: String, lineIndex: Int): String {
        val cleanBatch = sanitizeBatchIdForDoc(batchId)
        val safeIdx = lineIndex.coerceAtLeast(0)
        return "${QC_DOC_PREFIX}${cleanBatch}_$safeIdx"
    }

    fun buildQcPackBatchNo(batchCode: String, batchId: String): String {
        val cleanCode = batchCode.trim().take(40)
        if (cleanCode.isNotEmpty()) return cleanCode
        val tail = sanitizeBatchIdForDoc(batchId).takeLast(6).uppercase()
        return if (tail.isNotEmpty()) "PROD-$tail" else "PROD-QC"
    }

    fun isLinkedToBatch(record: QcRecord, batchId: String): Boolean {
        if (batchId.isBlank()) return false
        return record.id.startsWith(buildDeterministicQcDocPrefix(batchId))
    }

    fun extractLineIndex(recordId: String, batchId: String): Int? {
        if (batchId.isBlank()) return null
        val prefix = buildDeterministicQcDocPrefix(batchId)
        if (!recordId.startsWith(prefix)) return null
        return recordId.removePrefix(prefix).toIntOrNull()
    }

    fun findLinkedQcRecordsForBatch(
        batch: ProductionBatch,
        allQcRecords: List<QcRecord>
    ): List<QcRecord> {
        if (batch.id.isBlank()) return emptyList()
        return allQcRecords
            .filter { isLinkedToBatch(it, batch.id) }
            .sortedBy { extractLineIndex(it.id, batch.id) ?: Int.MAX_VALUE }
    }

    fun buildQcQtyByBatchId(allQcRecords: List<QcRecord>): Map<String, Double> {
        if (allQcRecords.isEmpty()) return emptyMap()
        val totals = mutableMapOf<String, Double>()
        allQcRecords.forEach { rec ->
            if (!rec.id.startsWith(QC_DOC_PREFIX)) return@forEach
            val body = rec.id.removePrefix(QC_DOC_PREFIX)
            val lastUnderscore = body.lastIndexOf('_')
            if (lastUnderscore <= 0) return@forEach
            val batchKey = body.substring(0, lastUnderscore)
            if (batchKey.isNotEmpty()) {
                totals[batchKey] = (totals[batchKey] ?: 0.0) + rec.qcPassedQty
            }
        }
        return totals
    }

    fun resolveBrandType(explicitBrand: String, customerName: String): String {
        val norm = ItemCatalogUtils.normalizeBrandType(explicitBrand)
        if (norm == ItemCatalogUtils.BRANDED || norm == ItemCatalogUtils.NON_BRANDED) {
            if (norm == ItemCatalogUtils.BRANDED && customerName.trim().isEmpty()) {
                return ItemCatalogUtils.NON_BRANDED
            }
            return norm
        }
        return if (customerName.trim().isNotEmpty()) {
            ItemCatalogUtils.BRANDED
        } else {
            ItemCatalogUtils.NON_BRANDED
        }
    }

    fun resolveCountableQcLinksForItem(
        itemName: String,
        historicalQcRecords: List<QcRecord> = emptyList(),
        savedItems: List<SavedItem> = emptyList()
    ): List<RawMaterialLinkSpec> {
        val cleanLower = ItemCatalogUtils.normalizeItemName(itemName).lowercase()
        if (cleanLower.isEmpty()) return emptyList()

        val fromQc = historicalQcRecords
            .filter {
                ItemCatalogUtils.normalizeItemName(it.itemName).lowercase() == cleanLower &&
                    it.rawMaterialLinks.isNotEmpty()
            }
            .sortedByDescending { it.dateKey }
            .firstOrNull()
            ?.rawMaterialLinks
            .orEmpty()
            .filter { it.nature == RawMaterialNature.COUNTABLE }
            .let { Dec2026ProductionRawMaterialSync.sanitizeLinks(it) }
        if (fromQc.isNotEmpty()) return fromQc

        return savedItems
            .firstOrNull { ItemCatalogUtils.normalizeItemName(it.name).lowercase() == cleanLower }
            ?.rawMaterialLinks
            .orEmpty()
            .filter { it.nature == RawMaterialNature.COUNTABLE }
            .let { Dec2026ProductionRawMaterialSync.sanitizeLinks(it) }
    }

    fun buildCombinedCustomerProfiles(
        savedCustomers: List<CustomerProfile>,
        allOrders: List<CustomerOrder> = emptyList(),
        allProductions: List<ProductionBatch> = emptyList(),
        allDailyProductions: List<DailyProductionLog> = emptyList()
    ): List<CustomerProfile> {
        val byKey = linkedMapOf<String, CustomerProfile>()
        fun isValidCustomerName(clean: String): Boolean =
            clean.isNotEmpty() &&
                !clean.equals("Non Branded", ignoreCase = true) &&
                !clean.equals("Non-Branded", ignoreCase = true)

        savedCustomers.forEach { cust ->
            val clean = DailyProductionPoolCalculator.normalizeCustomerName(cust.name)
            if (isValidCustomerName(clean)) {
                val key = clean.lowercase()
                if (!byKey.containsKey(key)) {
                    byKey[key] = cust.copy(name = clean)
                }
            }
        }
        allOrders.forEach { order ->
            val clean = DailyProductionPoolCalculator.normalizeCustomerName(order.customerName)
            if (isValidCustomerName(clean)) {
                val key = clean.lowercase()
                if (!byKey.containsKey(key)) {
                    byKey[key] = CustomerProfile(
                        name = clean,
                        phone = order.customerPhone.trim(),
                        address = order.deliveryAddress.trim()
                    )
                }
            }
        }
        allProductions.forEach { batch ->
            val clean = DailyProductionPoolCalculator.normalizeCustomerName(batch.customerName)
            if (isValidCustomerName(clean)) {
                val key = clean.lowercase()
                if (!byKey.containsKey(key)) {
                    byKey[key] = CustomerProfile(
                        name = clean,
                        phone = batch.customerPhone.trim(),
                        address = batch.deliveryAddress.trim()
                    )
                }
            }
        }
        allDailyProductions.forEach { log ->
            if (!log.isNonBranded) {
                val clean = DailyProductionPoolCalculator.normalizeCustomerName(log.customerName)
                if (isValidCustomerName(clean)) {
                    val key = clean.lowercase()
                    if (!byKey.containsKey(key)) {
                        byKey[key] = CustomerProfile(name = clean)
                    }
                }
            }
        }
        return byKey.values.sortedBy { it.name.lowercase() }
    }

    const val DAILY_PROD_QC_DOC_PREFIX = "dprodqc_"

    fun buildDeterministicDailyProdQcDocId(logId: String): String {
        val cleanLog = sanitizeBatchIdForDoc(logId)
        return "$DAILY_PROD_QC_DOC_PREFIX$cleanLog"
    }

    fun isLinkedToDailyProdLog(record: QcRecord, logId: String): Boolean {
        if (logId.isBlank()) return false
        return record.id == buildDeterministicDailyProdQcDocId(logId)
    }

    fun findLinkedQcRecordForDailyLog(
        logId: String,
        allQcRecords: List<QcRecord>
    ): QcRecord? {
        if (logId.isBlank()) return null
        val targetId = buildDeterministicDailyProdQcDocId(logId)
        return allQcRecords.firstOrNull { it.id == targetId }
    }

    fun buildQcRecordByDailyLogId(allQcRecords: List<QcRecord>): Map<String, QcRecord> {
        if (allQcRecords.isEmpty()) return emptyMap()
        val result = linkedMapOf<String, QcRecord>()
        allQcRecords.forEach { rec ->
            if (rec.id.startsWith(DAILY_PROD_QC_DOC_PREFIX)) {
                val logKey = rec.id.removePrefix(DAILY_PROD_QC_DOC_PREFIX)
                if (logKey.isNotEmpty()) {
                    result[logKey] = rec
                }
            }
        }
        return result
    }

    fun extractDailyLogIdFromQcDoc(qcRecordId: String): String? {
        if (!qcRecordId.startsWith(DAILY_PROD_QC_DOC_PREFIX)) return null
        return qcRecordId.removePrefix(DAILY_PROD_QC_DOC_PREFIX).takeIf { it.isNotBlank() }
    }

    fun extractBatchIdFromQcDoc(qcRecordId: String): String? {
        if (!qcRecordId.startsWith(QC_DOC_PREFIX)) return null
        val body = qcRecordId.removePrefix(QC_DOC_PREFIX)
        val lastUnderscore = body.lastIndexOf('_')
        if (lastUnderscore <= 0) return null
        return body.substring(0, lastUnderscore).takeIf { it.isNotBlank() }
    }

    fun isStandaloneLegacyQcRecord(record: QcRecord): Boolean =
        !record.id.startsWith(QC_DOC_PREFIX) && !record.id.startsWith(DAILY_PROD_QC_DOC_PREFIX)

    fun filterCustomersByFirstLetterOrPrefix(
        customers: List<CustomerProfile>,
        query: String
    ): List<CustomerProfile> {
        val cleanQuery = query.trim().replace(Regex("\\s+"), " ")
        if (cleanQuery.isEmpty()) return customers.sortedBy { it.name.lowercase() }
        return CustomerSuggestionLookup.filterByNamePrefix(customers, cleanQuery)
    }
}
