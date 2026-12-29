package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RawMaterialEntryType(val label: String) {
    IN("Material IN"),
    OUT("Material OUT");

    companion object {
        fun fromRaw(raw: String): RawMaterialEntryType =
            entries.firstOrNull { it.name == raw.trim().uppercase() } ?: IN
    }
}

enum class RawMaterialNature(
    val label: String,
    val linkedSectionLabel: String,
    val examplesHint: String
) {
    UNCOUNTABLE(
        label = "Uncountable",
        linkedSectionLabel = "Daily Production",
        examplesHint = "White Sugar, Brown Sugar, Coffee, Creamer, Milk"
    ),
    COUNTABLE(
        label = "Countable",
        linkedSectionLabel = "QC & Pack",
        examplesHint = "Straw, Paper Cup, Plastic Cup, Wooden Spoon, Stirrer, Fork, Knife"
    );

    companion object {
        fun fromRawOrNull(raw: String): RawMaterialNature? {
            val clean = raw.trim().uppercase()
            return entries.firstOrNull { it.name == clean }
        }

        fun fromRaw(raw: String, fallback: RawMaterialNature = UNCOUNTABLE): RawMaterialNature =
            fromRawOrNull(raw) ?: fallback
    }
}

enum class RawMaterialSourceType(val label: String) {
    MANUAL("Manual"),
    DAILY_PRODUCTION("Auto • Prod"),
    QC("Auto • QC");

    companion object {
        fun fromRaw(raw: String): RawMaterialSourceType =
            entries.firstOrNull { it.name == raw.trim().uppercase() } ?: MANUAL
    }
}

object RawMaterialClassificationHelper {
    private val countableKeywords = listOf(
        "straw", "paper cup", "plastic cup", "cup", "wooden spoon", "spoon",
        "stirrer", "wooden fork", "fork", "wooden knife", "knife",
        "lid", "cap", "sleeve", "napkin", "tissue", "bag", "box", "carton",
        "tube", "sachet", "wrapper", "stick", "plate", "bowl", "tray",
        "স্ট্র", "পেপার কাপ", "প্লাস্টিক কাপ", "কাপ", "উডেন স্পুন", "স্পুন",
        "স্ট্রাইরার", "উডেন ফর্ক", "ফর্ক", "উডেন নাইফ", "নাইফ"
    )

    private val uncountableKeywords = listOf(
        "white sugar", "brown sugar", "sugar", "coffee", "creamer", "milk",
        "powder", "syrup", "oil", "flour", "honey", "tea", "cocoa", "chocolate",
        "liquid", "granule", "granules", "resin", "ink", "glue", "adhesive",
        "wax", "chemical", "water", "salt",
        "হোয়াইট সুগার", "ব্রাউন সুগার", "সুগার", "চিনি", "কফি", "ক্রিমার", "মিল্ক", "দুধ"
    )

    private val uncountableUnits = setOf("kg", "g", "gm", "mg", "l", "ml", "ton", "liter", "litre")
    private val countableUnits = setOf("pcs", "pc", "piece", "pieces", "pack", "box", "dozen", "carton")

    fun inferNature(
        name: String,
        category: String = "",
        unit: String = "",
        explicitNature: String = ""
    ): RawMaterialNature {
        RawMaterialNature.fromRawOrNull(explicitNature)?.let { return it }

        val combined = "${name.trim()} ${category.trim()}".lowercase()
        // Check countable items first (e.g., "Coffee Stirrer", "Paper Cup")
        if (countableKeywords.any { combined.contains(it) }) {
            return RawMaterialNature.COUNTABLE
        }
        if (uncountableKeywords.any { combined.contains(it) }) {
            return RawMaterialNature.UNCOUNTABLE
        }

        val cleanUnit = unit.trim().lowercase()
        if (cleanUnit in uncountableUnits) return RawMaterialNature.UNCOUNTABLE
        if (cleanUnit in countableUnits) return RawMaterialNature.COUNTABLE
        return RawMaterialNature.UNCOUNTABLE
    }
}

object RawMaterialUnitConverter {
    private val massFactorsToGram = mapOf(
        "mg" to 0.001,
        "g" to 1.0,
        "gm" to 1.0,
        "gram" to 1.0,
        "grams" to 1.0,
        "kg" to 1000.0,
        "kgs" to 1000.0,
        "ton" to 1_000_000.0
    )

    private val volumeFactorsToMl = mapOf(
        "ml" to 1.0,
        "l" to 1000.0,
        "liter" to 1000.0,
        "litre" to 1000.0
    )

    private val countFactorsToPcs = mapOf(
        "pc" to 1.0,
        "pcs" to 1.0,
        "piece" to 1.0,
        "pieces" to 1.0,
        "dozen" to 12.0
    )

    fun compatibleInputUnits(stockUnit: String, nature: RawMaterialNature): List<String> {
        val clean = stockUnit.trim().ifBlank { if (nature == RawMaterialNature.COUNTABLE) "pcs" else "kg" }
        val lower = clean.lowercase()
        return when {
            lower in massFactorsToGram -> listOf("g", "kg", "mg")
            lower in volumeFactorsToMl -> listOf("ml", "L")
            nature == RawMaterialNature.COUNTABLE -> listOf(clean, "pcs", "dozen").distinct()
            else -> listOf(clean, "g", "kg", "ml", "L").distinct()
        }
    }

    fun defaultInputUnit(stockUnit: String, nature: RawMaterialNature): String {
        val clean = stockUnit.trim().ifBlank { if (nature == RawMaterialNature.COUNTABLE) "pcs" else "kg" }
        return when (clean.lowercase()) {
            "kg", "kgs", "ton" -> "g"
            "l", "liter", "litre" -> "ml"
            else -> clean
        }
    }

    fun convertQuantity(qty: Double, fromUnit: String, toUnit: String): Double {
        if (qty <= 0.0) return 0.0
        val from = fromUnit.trim().lowercase()
        val to = toUnit.trim().lowercase()
        if (from.isEmpty() || to.isEmpty() || from == to) return round6(qty)

        val fromMass = massFactorsToGram[from]
        val toMass = massFactorsToGram[to]
        if (fromMass != null && toMass != null) {
            return round6((qty * fromMass) / toMass)
        }

        val fromVol = volumeFactorsToMl[from]
        val toVol = volumeFactorsToMl[to]
        if (fromVol != null && toVol != null) {
            return round6((qty * fromVol) / toVol)
        }

        val fromCnt = countFactorsToPcs[from]
        val toCnt = countFactorsToPcs[to]
        if (fromCnt != null && toCnt != null) {
            return round6((qty * fromCnt) / toCnt)
        }

        return round6(qty)
    }

    fun calculateDeductedQty(
        producedOrPassedQty: Double,
        qtyPerPiece: Double,
        inputUnit: String,
        materialUnit: String
    ): Double {
        if (producedOrPassedQty <= 0.0 || qtyPerPiece <= 0.0) return 0.0
        val perPieceInStockUnit = convertQuantity(qtyPerPiece, inputUnit, materialUnit)
        return round6((producedOrPassedQty * perPieceInStockUnit).coerceAtLeast(0.0))
    }

    private fun round6(value: Double): Double =
        kotlin.math.round(value * 1_000_000.0) / 1_000_000.0
}

object RawMaterialCategories {
    val ALL = listOf(
        "Sugar & Sweetener",
        "Beverage & Food",
        "Cups & Lids",
        "Cutlery & Stirrer",
        "Paper & Board",
        "Plastic & Poly",
        "Metal & Foil",
        "Ink & Chemical",
        "Glue & Tape",
        "Packaging",
        "General"
    )

    val UNITS = listOf("kg", "pcs", "g", "L", "ml", "roll", "box", "ton", "m", "pack")
}

@Keep
@IgnoreExtraProperties
data class RawMaterialLinkSpec(
    val materialName: String = "",
    val materialUnit: String = "kg",
    val materialNature: String = RawMaterialNature.UNCOUNTABLE.name,
    val qtyPerPiece: Double = 0.0,
    val inputUnit: String = "g",
    val deductedQty: Double = 0.0,
    val outEntryId: String = ""
) {
    @get:Exclude
    val nature: RawMaterialNature
        get() = RawMaterialNature.fromRaw(materialNature)

    fun toFirestoreMap(computedDeductedQty: Double = deductedQty, entryId: String = outEntryId): Map<String, Any> =
        hashMapOf(
            "materialName" to RawMaterialLedgerCalculator.normalizeMaterialName(materialName),
            "materialUnit" to materialUnit.trim().ifBlank { "kg" }.take(20),
            "materialNature" to nature.name,
            "qtyPerPiece" to qtyPerPiece.coerceAtLeast(0.0),
            "inputUnit" to inputUnit.trim().ifBlank { materialUnit }.take(20),
            "deductedQty" to computedDeductedQty.coerceAtLeast(0.0),
            "outEntryId" to entryId.trim().take(128)
        )
}

@Keep
@IgnoreExtraProperties
data class RawMaterialEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = DateKeyUtils.todayKey(),
    val entryType: String = RawMaterialEntryType.IN.name,
    val materialName: String = "",
    val materialNameLower: String = "",
    val materialCategory: String = "",
    val materialSize: String = "",
    val materialNature: String = "",
    val lowStockThreshold: Double = 0.0,
    val sourceType: String = "",
    val sourceId: String = "",
    val quantity: Double = 0.0,
    val unit: String = "kg",
    val unitCost: Double = 0.0,
    val totalCost: Double = 0.0,
    val paidAmount: Double = 0.0,
    val supplierName: String = "",
    val referenceNo: String = "",
    val usedFor: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val type: RawMaterialEntryType
        get() = RawMaterialEntryType.fromRaw(entryType)

    @get:Exclude
    val isStockIn: Boolean
        get() = type == RawMaterialEntryType.IN

    @get:Exclude
    val isStockOut: Boolean
        get() = type == RawMaterialEntryType.OUT

    @get:Exclude
    val resolvedNature: RawMaterialNature
        get() = RawMaterialClassificationHelper.inferNature(
            name = materialName,
            category = materialCategory,
            unit = unit,
            explicitNature = materialNature
        )

    @get:Exclude
    val resolvedSourceType: RawMaterialSourceType
        get() = RawMaterialSourceType.fromRaw(sourceType)

    @get:Exclude
    val isAutoDeducted: Boolean
        get() = resolvedSourceType == RawMaterialSourceType.DAILY_PRODUCTION ||
            resolvedSourceType == RawMaterialSourceType.QC

    @get:Exclude
    val effectiveTotalCost: Double
        get() = if (totalCost > 0.0) totalCost else (quantity * unitCost).coerceAtLeast(0.0)

    @get:Exclude
    val dueAmount: Double
        get() = if (isStockIn) (effectiveTotalCost - paidAmount).coerceAtLeast(0.0) else 0.0
}

data class RawMaterialBalanceSummary(
    val balanceKey: String,
    val materialName: String,
    val materialNameLower: String,
    val materialCategory: String,
    val materialSize: String,
    val materialNature: RawMaterialNature,
    val lowStockThreshold: Double,
    val effectiveThreshold: Double,
    val unit: String,
    val totalInQty: Double,
    val totalOutQty: Double,
    val balanceQty: Double,
    val totalPurchaseCost: Double,
    val totalPaidAmount: Double,
    val supplierDueAmount: Double,
    val avgUnitCost: Double,
    val estimatedStockValue: Double,
    val lastDateKey: String,
    val lastSupplierName: String,
    val entriesCount: Int
) {
    val isOutOfStock: Boolean get() = balanceQty <= 0.001
    val isLowStock: Boolean get() = !isOutOfStock && effectiveThreshold > 0.0 && balanceQty <= effectiveThreshold + 0.0001
    val hasStockWarning: Boolean get() = isOutOfStock || isLowStock
}

data class RawMaterialLedgerSummary(
    val periodEntriesCount: Int = 0,
    val periodInQty: Double = 0.0,
    val periodOutQty: Double = 0.0,
    val periodPurchaseCost: Double = 0.0,
    val periodPaidAmount: Double = 0.0,
    val periodDueAmount: Double = 0.0,
    val totalMaterialsCount: Int = 0,
    val countableCount: Int = 0,
    val uncountableCount: Int = 0,
    val allTimeInQty: Double = 0.0,
    val allTimeOutQty: Double = 0.0,
    val allTimeBalanceQty: Double = 0.0,
    val allTimePurchaseCost: Double = 0.0,
    val allTimePaidAmount: Double = 0.0,
    val allTimeSupplierDue: Double = 0.0,
    val allTimeStockValue: Double = 0.0,
    val lowOrOutCount: Int = 0,
    val warningBalances: List<RawMaterialBalanceSummary> = emptyList(),
    val balances: List<RawMaterialBalanceSummary> = emptyList()
)

object RawMaterialLedgerCalculator {
    fun normalizeMaterialName(raw: String): String =
        raw.trim().replace(Regex("\\s+"), " ").take(100)

    fun normalizeMaterialKey(name: String, unit: String): String {
        val cleanName = normalizeMaterialName(name).lowercase()
        val cleanUnit = unit.trim().ifBlank { "kg" }.lowercase()
        return "$cleanName::$cleanUnit"
    }

    private fun defaultAutoThreshold(unit: String, totalInQty: Double): Double {
        if (totalInQty <= 0.0) return 0.0
        val tenPercent = totalInQty * 0.15
        val unitFloor = when (unit.trim().lowercase()) {
            "kg", "kgs", "l", "liter", "litre" -> 5.0
            "g", "gm", "ml" -> 500.0
            "pcs", "pc", "piece", "pieces" -> 100.0
            "box", "pack", "roll" -> 5.0
            "ton" -> 0.2
            else -> 5.0
        }
        return minOf(unitFloor, tenPercent).coerceAtLeast(0.0)
    }

    fun buildBalances(allEntries: List<RawMaterialEntry>): List<RawMaterialBalanceSummary> {
        if (allEntries.isEmpty()) return emptyList()
        val grouped = linkedMapOf<String, MutableList<RawMaterialEntry>>()
        allEntries.forEach { entry ->
            val cleanName = normalizeMaterialName(entry.materialName)
            if (cleanName.isBlank()) return@forEach
            val key = normalizeMaterialKey(cleanName, entry.unit)
            grouped.getOrPut(key) { mutableListOf() }.add(entry)
        }

        return grouped.map { (key, list) ->
            val sortedNewest = list.sortedWith(
                compareByDescending<RawMaterialEntry> { it.dateKey }
                    .thenByDescending { it.updatedAt?.seconds ?: 0L }
            )
            val first = sortedNewest.first()
            val inEntries = list.filter { it.isStockIn }
            val outEntries = list.filter { it.isStockOut }

            val totalIn = inEntries.sumOf { it.quantity.coerceAtLeast(0.0) }
            val totalOut = outEntries.sumOf { it.quantity.coerceAtLeast(0.0) }
            val balance = totalIn - totalOut

            val purchaseCost = inEntries.sumOf { it.effectiveTotalCost }
            val paid = inEntries.sumOf { it.paidAmount.coerceAtLeast(0.0) }
            val due = (purchaseCost - paid).coerceAtLeast(0.0)
            val avgCost = if (totalIn > 0.0001) purchaseCost / totalIn else {
                sortedNewest.firstOrNull { it.unitCost > 0.0 }?.unitCost ?: 0.0
            }
            val stockValue = balance.coerceAtLeast(0.0) * avgCost

            val bestCategory = sortedNewest.firstNotNullOfOrNull { it.materialCategory.trim().takeIf(String::isNotBlank) }.orEmpty()
            val bestSize = sortedNewest.firstNotNullOfOrNull { it.materialSize.trim().takeIf(String::isNotBlank) }.orEmpty()
            val bestSupplier = inEntries.sortedByDescending { it.dateKey }
                .firstNotNullOfOrNull { it.supplierName.trim().takeIf(String::isNotBlank) }
                .orEmpty()
            val resolvedUnit = first.unit.trim().ifBlank { "kg" }
            val explicitNature = sortedNewest.firstNotNullOfOrNull {
                RawMaterialNature.fromRawOrNull(it.materialNature)
            }
            val resolvedNature = explicitNature ?: RawMaterialClassificationHelper.inferNature(
                name = first.materialName,
                category = bestCategory,
                unit = resolvedUnit
            )
            val explicitThreshold = sortedNewest.firstOrNull { it.lowStockThreshold > 0.0 }?.lowStockThreshold ?: 0.0
            val effectiveThreshold = if (explicitThreshold > 0.0) {
                explicitThreshold
            } else {
                defaultAutoThreshold(resolvedUnit, totalIn)
            }

            RawMaterialBalanceSummary(
                balanceKey = key,
                materialName = normalizeMaterialName(first.materialName),
                materialNameLower = normalizeMaterialName(first.materialName).lowercase(),
                materialCategory = bestCategory,
                materialSize = bestSize,
                materialNature = resolvedNature,
                lowStockThreshold = explicitThreshold,
                effectiveThreshold = effectiveThreshold,
                unit = resolvedUnit,
                totalInQty = totalIn,
                totalOutQty = totalOut,
                balanceQty = balance,
                totalPurchaseCost = purchaseCost,
                totalPaidAmount = paid,
                supplierDueAmount = due,
                avgUnitCost = avgCost,
                estimatedStockValue = stockValue,
                lastDateKey = sortedNewest.maxOfOrNull { it.dateKey }.orEmpty(),
                lastSupplierName = bestSupplier,
                entriesCount = list.size
            )
        }.sortedWith(
            compareByDescending<RawMaterialBalanceSummary> { it.hasStockWarning }
                .thenByDescending { it.isOutOfStock }
                .thenByDescending { it.balanceQty > 0.001 }
                .thenByDescending { it.lastDateKey }
                .thenBy { it.materialNameLower }
        )
    }

    fun compute(
        periodEntries: List<RawMaterialEntry>,
        allEntries: List<RawMaterialEntry>
    ): RawMaterialLedgerSummary {
        val periodIn = periodEntries.filter { it.isStockIn }
        val periodOut = periodEntries.filter { it.isStockOut }
        val periodCost = periodIn.sumOf { it.effectiveTotalCost }
        val periodPaid = periodIn.sumOf { it.paidAmount.coerceAtLeast(0.0) }

        val allIn = allEntries.filter { it.isStockIn }
        val allOut = allEntries.filter { it.isStockOut }
        val allInQty = allIn.sumOf { it.quantity.coerceAtLeast(0.0) }
        val allOutQty = allOut.sumOf { it.quantity.coerceAtLeast(0.0) }
        val allCost = allIn.sumOf { it.effectiveTotalCost }
        val allPaid = allIn.sumOf { it.paidAmount.coerceAtLeast(0.0) }

        val balances = buildBalances(allEntries)
        val warnings = balances.filter { it.hasStockWarning }
        return RawMaterialLedgerSummary(
            periodEntriesCount = periodEntries.size,
            periodInQty = periodIn.sumOf { it.quantity.coerceAtLeast(0.0) },
            periodOutQty = periodOut.sumOf { it.quantity.coerceAtLeast(0.0) },
            periodPurchaseCost = periodCost,
            periodPaidAmount = periodPaid,
            periodDueAmount = (periodCost - periodPaid).coerceAtLeast(0.0),
            totalMaterialsCount = balances.size,
            countableCount = balances.count { it.materialNature == RawMaterialNature.COUNTABLE },
            uncountableCount = balances.count { it.materialNature == RawMaterialNature.UNCOUNTABLE },
            allTimeInQty = allInQty,
            allTimeOutQty = allOutQty,
            allTimeBalanceQty = allInQty - allOutQty,
            allTimePurchaseCost = allCost,
            allTimePaidAmount = allPaid,
            allTimeSupplierDue = (allCost - allPaid).coerceAtLeast(0.0),
            allTimeStockValue = balances.sumOf { it.estimatedStockValue },
            lowOrOutCount = warnings.size,
            warningBalances = warnings,
            balances = balances
        )
    }
}

@Keep
@IgnoreExtraProperties
data class QcRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = DateKeyUtils.todayKey(),
    val customerName: String = "",
    val customerNameLower: String = "",
    val itemName: String = "",
    val itemNameLower: String = "",
    val itemSize: String = "",
    val brandType: String = ItemCatalogUtils.BRANDED,
    val qcPassedQty: Double = 0.0,
    val packedQty: Double = 0.0,
    val rejectedQty: Double = 0.0,
    val dispatchedQty: Double = 0.0,
    val unit: String = "pcs",
    val inspectorName: String = "",
    val packBatchNo: String = "",
    val notes: String = "",
    val rawMaterialLinks: List<RawMaterialLinkSpec> = emptyList(),
    val linkedRawMaterialIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val normalizedBrandType: String
        get() = ItemCatalogUtils.normalizeBrandType(brandType).ifBlank { ItemCatalogUtils.BRANDED }

    @get:Exclude
    val isNonBranded: Boolean
        get() = normalizedBrandType == ItemCatalogUtils.NON_BRANDED

    @get:Exclude
    val readyAvailableQty: Double
        get() = (packedQty - dispatchedQty).coerceAtLeast(0.0)

    @get:Exclude
    val pendingPackQty: Double
        get() = (qcPassedQty - packedQty).coerceAtLeast(0.0)

    @get:Exclude
    val isFullyDispatched: Boolean
        get() = packedQty > 0.001 && readyAvailableQty <= 0.001
}

data class QcBatchItemInput(
    val customerName: String = "",
    val itemName: String = "",
    val itemSize: String = "",
    val brandType: String = ItemCatalogUtils.BRANDED,
    val qcPassedQty: Double = 0.0,
    val packedQty: Double = 0.0,
    val rejectedQty: Double = 0.0,
    val unit: String = "pcs",
    val rawMaterialLinks: List<RawMaterialLinkSpec> = emptyList()
)

data class QcItemReadySummary(
    val readyKey: String,
    val isNonBranded: Boolean,
    val customerName: String,
    val customerNameLower: String,
    val itemName: String,
    val itemNameLower: String,
    val itemSize: String,
    val brandType: String,
    val unit: String,
    val totalQcPassedQty: Double,
    val totalPackedQty: Double,
    val totalRejectedQty: Double,
    val totalDispatchedQty: Double,
    val readyAvailableQty: Double,
    val pendingPackQty: Double,
    val latestDateKey: String,
    val entriesCount: Int
)

data class QcLedgerSummary(
    val periodEntriesCount: Int = 0,
    val periodQcPassedQty: Double = 0.0,
    val periodPackedQty: Double = 0.0,
    val periodRejectedQty: Double = 0.0,
    val periodReadyAvailableQty: Double = 0.0,
    val periodBrandedPackedQty: Double = 0.0,
    val periodNonBrandedPackedQty: Double = 0.0,
    val allTimeEntriesCount: Int = 0,
    val allTimeQcPassedQty: Double = 0.0,
    val allTimePackedQty: Double = 0.0,
    val allTimeRejectedQty: Double = 0.0,
    val allTimeDispatchedQty: Double = 0.0,
    val allTimeReadyAvailableQty: Double = 0.0,
    val allTimePendingPackQty: Double = 0.0,
    val readyItemsCount: Int = 0,
    val itemSummaries: List<QcItemReadySummary> = emptyList()
)

object QcLedgerCalculator {
    fun recordReadyKey(rec: QcRecord): String {
        val cleanItem = ItemCatalogUtils.normalizeItemName(rec.itemName)
        if (cleanItem.isBlank()) return ""
        val itemLower = cleanItem.lowercase()
        val unitLower = rec.unit.trim().ifBlank { "pcs" }.lowercase()
        return if (rec.isNonBranded) {
            "nb::$itemLower::$unitLower"
        } else {
            val custLower = DailyProductionPoolCalculator.normalizeCustomerKey(rec.customerName)
            "br::$custLower::$itemLower::$unitLower"
        }
    }

    fun matchingRecordsForSummary(
        summary: QcItemReadySummary,
        allRecords: List<QcRecord>
    ): List<QcRecord> {
        if (allRecords.isEmpty() || summary.readyKey.isBlank()) return emptyList()
        return allRecords
            .filter { recordReadyKey(it) == summary.readyKey }
            .sortedWith(
                compareByDescending<QcRecord> { it.dateKey }
                    .thenByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
            )
    }

    fun buildItemSummaries(allRecords: List<QcRecord>): List<QcItemReadySummary> {
        if (allRecords.isEmpty()) return emptyList()
        val grouped = linkedMapOf<String, MutableList<QcRecord>>()
        allRecords.forEach { rec ->
            val key = recordReadyKey(rec)
            if (key.isBlank()) return@forEach
            grouped.getOrPut(key) { mutableListOf() }.add(rec)
        }

        return grouped.map { (key, list) ->
            val sortedNewest = list.sortedByDescending { it.dateKey }
            val first = sortedNewest.first()
            val totalQc = list.sumOf { it.qcPassedQty.coerceAtLeast(0.0) }
            val totalPacked = list.sumOf { it.packedQty.coerceAtLeast(0.0) }
            val totalRejected = list.sumOf { it.rejectedQty.coerceAtLeast(0.0) }
            val totalDispatched = list.sumOf { it.dispatchedQty.coerceAtLeast(0.0) }
            val readyAvail = (totalPacked - totalDispatched).coerceAtLeast(0.0)
            val pendingPack = (totalQc - totalPacked).coerceAtLeast(0.0)
            val bestSize = sortedNewest.firstNotNullOfOrNull { it.itemSize.trim().takeIf(String::isNotBlank) }.orEmpty()
            val bestCustomer = if (first.isNonBranded) "" else {
                sortedNewest.firstNotNullOfOrNull {
                    DailyProductionPoolCalculator.normalizeCustomerName(it.customerName).takeIf(String::isNotBlank)
                }.orEmpty()
            }

            QcItemReadySummary(
                readyKey = key,
                isNonBranded = first.isNonBranded,
                customerName = bestCustomer,
                customerNameLower = bestCustomer.lowercase(),
                itemName = ItemCatalogUtils.normalizeItemName(first.itemName),
                itemNameLower = ItemCatalogUtils.normalizeItemName(first.itemName).lowercase(),
                itemSize = bestSize,
                brandType = first.normalizedBrandType,
                unit = first.unit.trim().ifBlank { "pcs" },
                totalQcPassedQty = totalQc,
                totalPackedQty = totalPacked,
                totalRejectedQty = totalRejected,
                totalDispatchedQty = totalDispatched,
                readyAvailableQty = readyAvail,
                pendingPackQty = pendingPack,
                latestDateKey = sortedNewest.maxOfOrNull { it.dateKey }.orEmpty(),
                entriesCount = list.size
            )
        }.sortedWith(
            compareByDescending<QcItemReadySummary> { it.readyAvailableQty > 0.001 }
                .thenByDescending { it.readyAvailableQty }
                .thenByDescending { it.latestDateKey }
                .thenBy { it.itemNameLower }
        )
    }

    fun compute(
        periodRecords: List<QcRecord>,
        allRecords: List<QcRecord>
    ): QcLedgerSummary {
        val periodBranded = periodRecords.filter { !it.isNonBranded }
        val periodNonBranded = periodRecords.filter { it.isNonBranded }
        val itemSummaries = buildItemSummaries(allRecords)

        val allQc = allRecords.sumOf { it.qcPassedQty.coerceAtLeast(0.0) }
        val allPacked = allRecords.sumOf { it.packedQty.coerceAtLeast(0.0) }
        val allRejected = allRecords.sumOf { it.rejectedQty.coerceAtLeast(0.0) }
        val allDispatched = allRecords.sumOf { it.dispatchedQty.coerceAtLeast(0.0) }

        return QcLedgerSummary(
            periodEntriesCount = periodRecords.size,
            periodQcPassedQty = periodRecords.sumOf { it.qcPassedQty.coerceAtLeast(0.0) },
            periodPackedQty = periodRecords.sumOf { it.packedQty.coerceAtLeast(0.0) },
            periodRejectedQty = periodRecords.sumOf { it.rejectedQty.coerceAtLeast(0.0) },
            periodReadyAvailableQty = periodRecords.sumOf { it.readyAvailableQty },
            periodBrandedPackedQty = periodBranded.sumOf { it.packedQty.coerceAtLeast(0.0) },
            periodNonBrandedPackedQty = periodNonBranded.sumOf { it.packedQty.coerceAtLeast(0.0) },
            allTimeEntriesCount = allRecords.size,
            allTimeQcPassedQty = allQc,
            allTimePackedQty = allPacked,
            allTimeRejectedQty = allRejected,
            allTimeDispatchedQty = allDispatched,
            allTimeReadyAvailableQty = (allPacked - allDispatched).coerceAtLeast(0.0),
            allTimePendingPackQty = (allQc - allPacked).coerceAtLeast(0.0),
            readyItemsCount = itemSummaries.count { it.readyAvailableQty > 0.001 },
            itemSummaries = itemSummaries
        )
    }
}
