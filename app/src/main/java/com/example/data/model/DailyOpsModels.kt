package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class OrderStatus(val label: String) {
    PENDING("Pending"),
    IN_PRODUCTION("In Production"),
    READY("Ready"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String): OrderStatus = when (raw) {
            "DELIVERED" -> READY
            else -> entries.firstOrNull { it.name == raw } ?: PENDING
        }
    }
}

enum class PaymentStatus(val label: String) {
    UNPAID("Unpaid"),
    PARTIAL("Partial Paid"),
    PAID("Paid");

    companion object {
        fun fromRaw(raw: String): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: UNPAID
    }
}

enum class ProductionStatus(val label: String) {
    PLANNED("Planned"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String): ProductionStatus =
            entries.firstOrNull { it.name == raw } ?: PLANNED
    }
}

enum class DeliveryStatus(val label: String) {
    PENDING("Pending"),
    OUT_FOR_DELIVERY("Out for Delivery"),
    DELIVERED("Delivered"),
    FAILED("Failed");

    companion object {
        fun fromRaw(raw: String): DeliveryStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class DeliveryMedia(val label: String) {
    RIDER("Rider"),
    COURIER("Courier");

    companion object {
        fun fromRaw(raw: String): DeliveryMedia =
            entries.firstOrNull { it.name == raw } ?: RIDER
    }
}

enum class CourierChargePayer(val label: String, val shortLabel: String) {
    COMPANY("Company / Own Pays", "Own Paid"),
    CUSTOMER("Customer Pays", "Customer Pays");

    companion object {
        fun fromRaw(raw: String): CourierChargePayer =
            entries.firstOrNull { it.name == raw } ?: COMPANY
    }
}

@Keep
@IgnoreExtraProperties
data class CustomerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val businessType: String = "",
    val phone: String = "",
    val address: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val nameLower: String = "",
    val defaultSize: String = "",
    val defaultBrandType: String = "",
    val unit: String = "pcs",
    val unitPrice: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomerItemPreset(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerKey: String = "",
    val customerName: String = "",
    val itemName: String = "",
    val itemNameLower: String = "",
    val itemSize: String = "",
    val brandType: String = "",
    val unit: String = "pcs",
    val unitPrice: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RegularPriceItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val brandType: String = ItemCatalogUtils.BRANDED,
    val itemName: String = "",
    val itemNameLower: String = "",
    val itemSize: String = "",
    val itemColor: String = "",
    val unit: String = "pcs",
    val unitPrice: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class RegularPriceDraftEntry(
    val brandType: String = ItemCatalogUtils.BRANDED,
    val itemName: String = "",
    val itemSize: String = "",
    val itemColor: String = "",
    val unit: String = "pcs",
    val unitPrice: Double = 0.0,
    val notes: String = ""
)

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val itemName: String = "",
    val itemSize: String = "",
    val brandType: String = "",
    val quantity: Double = 1.0,
    val unit: String = "pcs",
    val unitPrice: Double = 0.0,
    val lineTotal: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class ProductionLineItem(
    val itemName: String = "",
    val itemSize: String = "",
    val brandType: String = "",
    val targetQty: Double = 1.0,
    val producedQty: Double = 0.0,
    val deliveredQty: Double = 0.0,
    val unit: String = "pcs",
    val unitPrice: Double = 0.0
) {
    val readyToDeliverQty: Double get() = (producedQty - deliveredQty).coerceAtLeast(0.0)
    val remainingToProduceQty: Double get() = (targetQty - producedQty).coerceAtLeast(0.0)
    val orderRemainingDueQty: Double get() = (targetQty - deliveredQty).coerceAtLeast(0.0)
}

@Keep
@IgnoreExtraProperties
data class ProductionRunEntry(
    val runDate: String = DateKeyUtils.todayKey(),
    val itemName: String = "",
    val itemSize: String = "",
    val brandType: String = "",
    val qty: Double = 0.0,
    val unit: String = "pcs",
    val shiftOrLine: String = "",
    val supervisor: String = "",
    val notes: String = ""
)

@Keep
@IgnoreExtraProperties
data class DeliveryLineItem(
    val itemName: String = "",
    val itemSize: String = "",
    val brandType: String = "",
    val qty: Double = 0.0,
    val unit: String = "pcs",
    val unitPrice: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class PaymentEntry(
    val amount: Double = 0.0,
    val paidDate: String = DateKeyUtils.todayKey(),
    val paymentMethod: String = "Cash",
    val collectedBy: String = "",
    val referenceNote: String = ""
)

@Keep
@IgnoreExtraProperties
data class CustomerOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = DateKeyUtils.todayKey(),
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val itemName: String = "",
    val items: List<OrderLineItem> = emptyList(),
    val quantity: Double = 1.0,
    val unit: String = "pcs",
    val unitPrice: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val deliveryAddress: String = "",
    val estimatedDeliveryDate: String = "",
    val urgentDelivery: Boolean = false,
    val deliveryWithinDays: Int = 0,
    val notes: String = "",
    val status: String = OrderStatus.PENDING.name,
    val paymentStatus: String = PaymentStatus.UNPAID.name,
    val lastPaidDate: String = "",
    val lastPaymentMethod: String = "",
    val lastCollectedBy: String = "",
    val paymentHistory: List<PaymentEntry> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val orderStatus: OrderStatus get() = OrderStatus.fromRaw(status)
    val paymentState: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)

    val effectiveItems: List<OrderLineItem>
        get() = if (items.isNotEmpty()) {
            items
        } else if (itemName.isNotBlank()) {
            listOf(
                OrderLineItem(
                    itemName = itemName,
                    quantity = quantity,
                    unit = unit,
                    unitPrice = unitPrice,
                    lineTotal = totalAmount
                )
            )
        } else {
            emptyList()
        }

    val effectivePaidAmount: Double
        get() = when (paymentState) {
            PaymentStatus.PAID -> totalAmount.coerceAtLeast(0.0)
            PaymentStatus.UNPAID -> 0.0
            PaymentStatus.PARTIAL -> paidAmount.coerceIn(0.0, totalAmount.coerceAtLeast(0.0))
        }

    val dueAmount: Double
        get() = (totalAmount - effectivePaidAmount).coerceAtLeast(0.0)

    @get:Exclude
    val deliveryDeadlineSummary: String
        get() {
            val est = estimatedDeliveryDate.trim()
            val daysPart = when {
                deliveryWithinDays > 0 -> "Within $deliveryWithinDays day${if (deliveryWithinDays == 1) "" else "s"}"
                est.isNotBlank() && est == dateKey -> "Same Day (0d)"
                else -> ""
            }
            val datePart = if (est.isNotBlank()) "Est. Delivery: ${DateKeyUtils.formatDisplay(est)}" else ""
            return listOfNotNull(
                daysPart.takeIf { it.isNotBlank() },
                datePart.takeIf { it.isNotBlank() }
            ).joinToString(" • ")
        }

    /**
     * Returns how much money was collected for this order on [targetDateKey],
     * using [paymentHistory] entries first and falling back to [lastPaidDate] / [dateKey]
     * for any legacy or manually edited paid balance not covered by history entries.
     */
    fun collectedAmountOnDate(targetDateKey: String): Double {
        if (orderStatus == OrderStatus.CANCELLED) return 0.0
        val effectivePaid = effectivePaidAmount
        if (effectivePaid <= 0.0) return 0.0

        val normalizedTarget = DateKeyUtils.normalizeDateKey(targetDateKey) ?: targetDateKey
        if (paymentHistory.isEmpty()) {
            val fallbackDate = lastPaidDate.ifBlank { dateKey }
            return if (fallbackDate == normalizedTarget) effectivePaid else 0.0
        }

        val historyMatched = paymentHistory
            .filter { (DateKeyUtils.normalizeDateKey(it.paidDate) ?: it.paidDate) == normalizedTarget }
            .sumOf { it.amount.coerceAtLeast(0.0) }

        val historyTotal = paymentHistory.sumOf { it.amount.coerceAtLeast(0.0) }
        val unrecordedDelta = (effectivePaid - historyTotal).coerceAtLeast(0.0)
        val fallbackDate = lastPaidDate.ifBlank { dateKey }
        val deltaForTarget = if (unrecordedDelta > 0.009 && fallbackDate == normalizedTarget) unrecordedDelta else 0.0

        return (historyMatched + deltaForTarget).coerceAtMost(effectivePaid)
    }
}

@Keep
@IgnoreExtraProperties
data class ProductionBatch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = DateKeyUtils.todayKey(),
    val orderId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val estimatedDeliveryDate: String = "",
    val urgentDelivery: Boolean = false,
    val deliveryWithinDays: Int = 0,
    val codAmount: Double = 0.0,
    val unitPrice: Double = 0.0,
    val orderTotalAmount: Double = 0.0,
    val orderPaidAmount: Double = 0.0,
    val deliveryId: String = "",
    val deliveryIds: List<String> = emptyList(),
    val deliveredQty: Double = 0.0,
    val productName: String = "",
    val items: List<ProductionLineItem> = emptyList(),
    val productionRuns: List<ProductionRunEntry> = emptyList(),
    val batchCode: String = "",
    val targetQty: Double = 1.0,
    val producedQty: Double = 0.0,
    val unit: String = "pcs",
    val shiftOrLine: String = "",
    val supervisor: String = "",
    val rawMaterialNotes: String = "",
    val status: String = ProductionStatus.PLANNED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val productionStatus: ProductionStatus get() = ProductionStatus.fromRaw(status)
    val progressFraction: Float
        get() = if (targetQty <= 0.0) 0f else (producedQty / targetQty).toFloat().coerceIn(0f, 1f)
    val deliveredProgressFraction: Float
        get() = if (targetQty <= 0.0) 0f else (deliveredQty / targetQty).toFloat().coerceIn(0f, 1f)
    val isLinkedToOrder: Boolean get() = orderId.isNotBlank()
    val effectiveDeliveryIds: List<String>
        get() = (deliveryIds + listOfNotNull(deliveryId.takeIf { it.isNotBlank() })).distinct()
    val deliveryCount: Int get() = effectiveDeliveryIds.size
    val isSubmittedToDelivery: Boolean get() = effectiveDeliveryIds.isNotEmpty()
    val readyToDeliverQty: Double get() = (producedQty - deliveredQty).coerceAtLeast(0.0)
    val orderRemainingDueQty: Double get() = (targetQty - deliveredQty).coerceAtLeast(0.0)
    val isFullyDelivered: Boolean get() = targetQty > 0.0 && deliveredQty >= targetQty - 0.001

    fun producedQtyOnDate(targetDateKey: String): Double {
        val norm = DateKeyUtils.normalizeDateKey(targetDateKey) ?: targetDateKey.trim()
        return if (productionRuns.isNotEmpty()) {
            productionRuns
                .filter { (DateKeyUtils.normalizeDateKey(it.runDate) ?: it.runDate.trim()) == norm }
                .sumOf { it.qty.coerceAtLeast(0.0) }
        } else {
            val batchDate = DateKeyUtils.normalizeDateKey(dateKey) ?: dateKey.trim()
            if (batchDate == norm) producedQty.coerceAtLeast(0.0) else 0.0
        }
    }

    fun producedQtyForItemOnDate(itemName: String, targetDateKey: String): Double {
        val normDate = DateKeyUtils.normalizeDateKey(targetDateKey) ?: targetDateKey.trim()
        val normItem = itemName.trim()
        return if (productionRuns.isNotEmpty()) {
            productionRuns
                .filter {
                    (DateKeyUtils.normalizeDateKey(it.runDate) ?: it.runDate.trim()) == normDate &&
                        it.itemName.trim().equals(normItem, ignoreCase = true)
                }
                .sumOf { it.qty.coerceAtLeast(0.0) }
        } else {
            val batchDate = DateKeyUtils.normalizeDateKey(dateKey) ?: dateKey.trim()
            if (batchDate == normDate) {
                items.firstOrNull { it.itemName.trim().equals(normItem, ignoreCase = true) }
                    ?.producedQty?.coerceAtLeast(0.0) ?: 0.0
            } else {
                0.0
            }
        }
    }

    @get:Exclude
    val deliveryDeadlineSummary: String
        get() {
            val est = estimatedDeliveryDate.trim()
            val daysPart = when {
                deliveryWithinDays > 0 -> "Within $deliveryWithinDays day${if (deliveryWithinDays == 1) "" else "s"}"
                est.isNotBlank() && est == dateKey -> "Same Day (0d)"
                else -> ""
            }
            val datePart = if (est.isNotBlank()) "Est. Delivery: ${DateKeyUtils.formatDisplay(est)}" else ""
            return listOfNotNull(
                daysPart.takeIf { it.isNotBlank() },
                datePart.takeIf { it.isNotBlank() }
            ).joinToString(" • ")
        }
}

data class ProducedPriceBreakdown(
    val producedValue: Double,
    val advancePaid: Double,
    val payableCod: Double
)

object ProductionPriceCalculator {
    fun calculate(
        batch: ProductionBatch,
        producedQty: Double,
        items: List<ProductionLineItem>
    ): ProducedPriceBreakdown {
        val safeQty = producedQty.coerceAtLeast(0.0)
        val producedValue = when {
            items.isNotEmpty() && items.any { it.unitPrice > 0.0 } -> {
                items.sumOf { (it.producedQty.coerceAtLeast(0.0) * it.unitPrice.coerceAtLeast(0.0)) }
            }
            batch.unitPrice > 0.0 -> {
                safeQty * batch.unitPrice
            }
            batch.orderTotalAmount > 0.0 && batch.targetQty > 0.0 -> {
                (safeQty / batch.targetQty) * batch.orderTotalAmount
            }
            batch.codAmount > 0.0 && batch.targetQty > 0.0 -> {
                (safeQty / batch.targetQty) * (batch.codAmount + batch.orderPaidAmount)
            }
            else -> 0.0
        }.coerceAtLeast(0.0)

        val advancePaid = batch.orderPaidAmount.coerceAtLeast(0.0)
        val payableCod = (producedValue - advancePaid).coerceAtLeast(0.0)
        return ProducedPriceBreakdown(
            producedValue = producedValue,
            advancePaid = advancePaid,
            payableCod = payableCod
        )
    }

    fun calculateDispatch(
        batch: ProductionBatch,
        dispatchQty: Double,
        dispatchItems: List<DeliveryLineItem>,
        alreadyDeliveredValue: Double = 0.0,
        orderRemainingDue: Double? = null
    ): ProducedPriceBreakdown {
        val safeQty = dispatchQty.coerceAtLeast(0.0)
        val dispatchValue = when {
            dispatchItems.isNotEmpty() && dispatchItems.any { it.unitPrice > 0.0 } -> {
                dispatchItems.sumOf { (it.qty.coerceAtLeast(0.0) * it.unitPrice.coerceAtLeast(0.0)) }
            }
            batch.unitPrice > 0.0 -> {
                safeQty * batch.unitPrice
            }
            batch.orderTotalAmount > 0.0 && batch.targetQty > 0.0 -> {
                (safeQty / batch.targetQty) * batch.orderTotalAmount
            }
            batch.codAmount > 0.0 && batch.targetQty > 0.0 -> {
                (safeQty / batch.targetQty) * (batch.codAmount + batch.orderPaidAmount)
            }
            else -> 0.0
        }.coerceAtLeast(0.0)

        val totalPaid = batch.orderPaidAmount.coerceAtLeast(0.0)
        val remainingAdvance = (totalPaid - alreadyDeliveredValue.coerceAtLeast(0.0)).coerceAtLeast(0.0)
        var payableCod = (dispatchValue - remainingAdvance).coerceAtLeast(0.0)
        if (orderRemainingDue != null) {
            payableCod = payableCod.coerceAtMost(orderRemainingDue.coerceAtLeast(0.0))
        }
        return ProducedPriceBreakdown(
            producedValue = dispatchValue,
            advancePaid = totalPaid,
            payableCod = payableCod
        )
    }
}

@Keep
@IgnoreExtraProperties
data class DeliveryRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = DateKeyUtils.todayKey(),
    val orderId: String = "",
    val productionId: String = "",
    val dispatchNumber: Int = 1,
    val totalDispatchedQty: Double = 0.0,
    val items: List<DeliveryLineItem> = emptyList(),
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val itemsSummary: String = "",
    val deliveryMedia: String = DeliveryMedia.RIDER.name,
    val driverName: String = "",
    val vehicleNote: String = "",
    val courierName: String = "",
    val courierBranch: String = "",
    val courierSlipNo: String = "",
    val conditionEnabled: Boolean = false,
    val conditionAmount: Double = 0.0,
    val conditionReceived: Boolean = false,
    val conditionReceivedDate: String = "",
    val deliveryAmount: Double = 0.0,
    val codAmount: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val courierChargePayer: String = CourierChargePayer.COMPANY.name,
    val notes: String = "",
    val status: String = DeliveryStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val deliveryStatus: DeliveryStatus get() = DeliveryStatus.fromRaw(status)
    val mediaType: DeliveryMedia get() = DeliveryMedia.fromRaw(deliveryMedia)
    val chargePayer: CourierChargePayer get() = CourierChargePayer.fromRaw(courierChargePayer)
    val companyCourierCharge: Double
        get() = if (chargePayer == CourierChargePayer.COMPANY) deliveryFee.coerceAtLeast(0.0) else 0.0
    val customerCourierCharge: Double
        get() = if (chargePayer == CourierChargePayer.CUSTOMER) deliveryFee.coerceAtLeast(0.0) else 0.0
    val effectiveDeliveryAmount: Double
        get() = if (deliveryAmount > 0.0) deliveryAmount else codAmount
    val hasCourierDetails: Boolean
        get() = mediaType == DeliveryMedia.COURIER ||
            conditionEnabled ||
            courierName.isNotBlank() ||
            courierBranch.isNotBlank() ||
            courierSlipNo.isNotBlank()
    val conditionCourierSummary: String
        get() = listOfNotNull(
            courierName.trim().takeIf { it.isNotBlank() },
            courierBranch.trim().takeIf { it.isNotBlank() }?.let { "Branch: $it" },
            courierSlipNo.trim().takeIf { it.isNotBlank() }?.let { "Challan/Inv: $it" }
        ).joinToString(" • ")
}

data class DailySummary(
    val totalOrders: Int = 0,
    val activeOrders: Int = 0,
    val readyOrders: Int = 0,
    val totalOrderValue: Double = 0.0,
    val totalPaidValue: Double = 0.0,
    val paidOrdersCount: Int = 0,
    val totalBatches: Int = 0,
    val completedBatches: Int = 0,
    val totalTargetQty: Double = 0.0,
    val totalProducedQty: Double = 0.0,
    val totalDeliveries: Int = 0,
    val outForDeliveryCount: Int = 0,
    val deliveredCount: Int = 0,
    val pendingCodAmount: Double = 0.0,
    val totalCourierCharge: Double = 0.0,
    val companyCourierCharge: Double = 0.0,
    val customerCourierCharge: Double = 0.0,
    val netAccountBalance: Double = 0.0,
    val totalCustomers: Int = 0
) {
    val productionPercent: Int
        get() = if (totalTargetQty <= 0.0) 0 else ((totalProducedQty / totalTargetQty) * 100.0).toInt().coerceIn(0, 100)
}

@Keep
@IgnoreExtraProperties
data class DailyProductionLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = DateKeyUtils.todayKey(),
    val customerName: String = "",
    val customerNameLower: String = "",
    val itemName: String = "",
    val itemNameLower: String = "",
    val itemSize: String = "",
    val brandType: String = ItemCatalogUtils.BRANDED,
    val producedQty: Double = 0.0,
    val usedQty: Double = 0.0,
    val unit: String = "pcs",
    val shiftOrLine: String = "",
    val supervisor: String = "",
    val notes: String = "",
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
    val remainingQty: Double
        get() = (producedQty - usedQty).coerceAtLeast(0.0)

    @get:Exclude
    val isDepleted: Boolean
        get() = remainingQty <= 0.001
}

data class DailyProductionPoolSummary(
    val poolKey: String,
    val isNonBranded: Boolean,
    val customerName: String,
    val customerNameLower: String,
    val itemName: String,
    val itemNameLower: String,
    val itemSize: String,
    val brandType: String,
    val unit: String,
    val totalProducedQty: Double,
    val totalUsedQty: Double,
    val totalAvailableQty: Double,
    val previousRemainingQty: Double,
    val latestDateKey: String,
    val latestAddedQty: Double,
    val entries: List<DailyProductionLog>
)

data class DailyProductionConsumption(
    val itemName: String,
    val brandType: String = "",
    val customerName: String = "",
    val qtyToUse: Double,
    val preferredLogId: String? = null
)

object DailyProductionPoolCalculator {
    fun normalizeCustomerName(raw: String): String =
        raw.trim().replace(Regex("\\s+"), " ").take(80)

    fun normalizeCustomerKey(raw: String): String =
        normalizeCustomerName(raw).lowercase()

    fun buildPools(logs: List<DailyProductionLog>): List<DailyProductionPoolSummary> {
        if (logs.isEmpty()) return emptyList()
        val grouped = linkedMapOf<String, MutableList<DailyProductionLog>>()
        logs.forEach { log ->
            val itemNorm = ItemCatalogUtils.normalizeItemName(log.itemName)
            if (itemNorm.isEmpty()) return@forEach
            val itemLower = itemNorm.lowercase()
            val brandNorm = ItemCatalogUtils.normalizeBrandType(log.brandType)
                .ifBlank { ItemCatalogUtils.BRANDED }
            val isNonBranded = brandNorm == ItemCatalogUtils.NON_BRANDED
            val custLower = if (isNonBranded) "" else normalizeCustomerKey(log.customerName)
            if (!isNonBranded && custLower.isEmpty()) return@forEach
            val poolKey = if (isNonBranded) {
                "NB||$itemLower"
            } else {
                "BR||$custLower||$itemLower"
            }
            grouped.getOrPut(poolKey) { mutableListOf() }.add(log)
        }

        return grouped.entries.map { (poolKey, rawList) ->
            val sortedChrono = rawList.sortedWith(
                compareBy<DailyProductionLog> { it.dateKey }
                    .thenBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                    .thenBy { it.id }
            )
            val first = sortedChrono.first()
            val latest = sortedChrono.last()
            val brandNorm = ItemCatalogUtils.normalizeBrandType(latest.brandType)
                .ifBlank { ItemCatalogUtils.BRANDED }
            val isNonBranded = brandNorm == ItemCatalogUtils.NON_BRANDED
            val totalProd = sortedChrono.sumOf { it.producedQty.coerceAtLeast(0.0) }
            val totalUsed = sortedChrono.sumOf { it.usedQty.coerceAtLeast(0.0) }
            val totalAvail = sortedChrono.sumOf { it.remainingQty }
            val latestRem = latest.remainingQty
            val prevRem = (totalAvail - latestRem).coerceAtLeast(0.0)
            val bestSize = sortedChrono.asReversed().firstOrNull { it.itemSize.isNotBlank() }?.itemSize.orEmpty()
            val bestCustName = if (isNonBranded) "" else {
                sortedChrono.asReversed().firstOrNull { it.customerName.isNotBlank() }?.customerName ?: first.customerName
            }
            DailyProductionPoolSummary(
                poolKey = poolKey,
                isNonBranded = isNonBranded,
                customerName = normalizeCustomerName(bestCustName),
                customerNameLower = normalizeCustomerKey(bestCustName),
                itemName = ItemCatalogUtils.normalizeItemName(latest.itemName),
                itemNameLower = ItemCatalogUtils.normalizeItemName(latest.itemName).lowercase(),
                itemSize = bestSize,
                brandType = brandNorm,
                unit = latest.unit.ifBlank { first.unit }.ifBlank { "pcs" },
                totalProducedQty = totalProd,
                totalUsedQty = totalUsed,
                totalAvailableQty = totalAvail,
                previousRemainingQty = prevRem,
                latestDateKey = latest.dateKey,
                latestAddedQty = latest.producedQty.coerceAtLeast(0.0),
                entries = sortedChrono.filter { it.remainingQty > 0.001 }.ifEmpty { sortedChrono }
            )
        }.sortedWith(
            compareByDescending<DailyProductionPoolSummary> { it.totalAvailableQty > 0.001 }
                .thenBy { it.isNonBranded }
                .thenBy { it.customerNameLower }
                .thenBy { it.itemNameLower }
        )
    }

    fun findMatchingPool(
        pools: List<DailyProductionPoolSummary>,
        customerName: String,
        itemName: String,
        brandType: String
    ): DailyProductionPoolSummary? {
        val itemLower = ItemCatalogUtils.normalizeItemName(itemName).lowercase()
        if (itemLower.isEmpty()) return null
        val normBrand = ItemCatalogUtils.normalizeBrandType(brandType)
        val custLower = normalizeCustomerKey(customerName)
        return when {
            normBrand == ItemCatalogUtils.NON_BRANDED -> {
                pools.firstOrNull { it.isNonBranded && it.itemNameLower == itemLower }
            }
            normBrand == ItemCatalogUtils.BRANDED -> {
                if (custLower.isNotEmpty()) {
                    pools.firstOrNull { !it.isNonBranded && it.customerNameLower == custLower && it.itemNameLower == itemLower }
                } else null
            }
            else -> {
                // Unknown brand: check customer-specific first, then fallback to Non Branded total pool
                (if (custLower.isNotEmpty()) {
                    pools.firstOrNull { !it.isNonBranded && it.customerNameLower == custLower && it.itemNameLower == itemLower && it.totalAvailableQty > 0.001 }
                } else null)
                    ?: pools.firstOrNull { it.isNonBranded && it.itemNameLower == itemLower && it.totalAvailableQty > 0.001 }
                    ?: (if (custLower.isNotEmpty()) {
                        pools.firstOrNull { !it.isNonBranded && it.customerNameLower == custLower && it.itemNameLower == itemLower }
                    } else null)
                    ?: pools.firstOrNull { it.isNonBranded && it.itemNameLower == itemLower }
            }
        }
    }

    fun matchingPoolsForSelection(
        pools: List<DailyProductionPoolSummary>,
        customerName: String,
        itemName: String,
        brandType: String
    ): List<DailyProductionPoolSummary> {
        val custLower = normalizeCustomerKey(customerName)
        val itemLower = ItemCatalogUtils.normalizeItemName(itemName).lowercase()
        val normBrand = ItemCatalogUtils.normalizeBrandType(brandType)
        return pools.filter { pool ->
            if (pool.totalAvailableQty <= 0.001) return@filter false
            val itemOk = itemLower.isEmpty() || pool.itemNameLower == itemLower
            if (!itemOk) return@filter false
            when (normBrand) {
                ItemCatalogUtils.NON_BRANDED -> pool.isNonBranded
                ItemCatalogUtils.BRANDED -> !pool.isNonBranded && (custLower.isEmpty() || pool.customerNameLower == custLower)
                else -> {
                    if (pool.isNonBranded) {
                        true
                    } else {
                        custLower.isNotEmpty() && pool.customerNameLower == custLower
                    }
                }
            }
        }
    }
}

data class PreviousCustomerDueItem(
    val batchId: String,
    val orderId: String,
    val dateKey: String,
    val productName: String,
    val batchCode: String,
    val targetQty: Double,
    val producedQty: Double,
    val remainingProductionQty: Double,
    val unit: String,
    val deliveryStatusLabel: String,
    val codDueAmount: Double
)

data class ItemPreviousDueInfo(
    val itemName: String,
    val unit: String,
    val unitPrice: Double,
    val newOrderTargetQty: Double,
    val prevDueProdQty: Double,
    val totalTargetQty: Double,
    val newOrderPrice: Double,
    val prevDuePrice: Double,
    val totalCombinedPrice: Double
)

data class CustomerProductionDueSummary(
    val customerKey: String,
    val customerDisplayName: String,
    val totalCustomerBatches: Int,
    val previousPendingCount: Int,
    val previousTargetQty: Double,
    val previousProducedQty: Double,
    val previousRemainingProductionQty: Double,
    val currentRemainingQty: Double,
    val combinedRemainingQty: Double,
    val previousUndeliveredItems: List<PreviousCustomerDueItem>,
    val totalPendingCodDue: Double,
    val matchingItemPrevDueQty: Double = 0.0,
    val matchingItemPrevDuePrice: Double = 0.0,
    val combinedTotalTargetQty: Double = 0.0,
    val combinedTotalPrice: Double = 0.0,
    val itemDueDetails: List<ItemPreviousDueInfo> = emptyList()
)

object CustomerIdentityUtils {
    fun normalizeKey(name: String, phone: String): String {
        val digits = phone.filter { it.isDigit() }
        if (digits.length >= 6) return "ph:$digits"
        val cleanName = name.trim().lowercase().replace(Regex("\\s+"), " ")
        return if (cleanName.isNotBlank()) "nm:$cleanName" else ""
    }

    fun customerItemPresetDocId(customerKey: String, itemName: String): String {
        val cleanCustomer = customerKey.trim().lowercase()
        val cleanItem = ItemCatalogUtils.normalizeItemName(itemName).lowercase()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$cleanCustomer||$cleanItem".toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }.take(24)
        return "cip_$hex"
    }
}

object ItemCatalogUtils {
    const val BRANDED = "Branded"
    const val NON_BRANDED = "Non Branded"
    val BRAND_TYPES = listOf(BRANDED, NON_BRANDED)

    fun normalizeItemName(raw: String): String =
        raw.trim().replace(Regex("\\s+"), " ").take(100)

    fun normalizeItemSize(raw: String): String =
        raw.trim().replace(Regex("\\s+"), " ").take(60)

    fun normalizeItemColor(raw: String): String =
        raw.trim().replace(Regex("\\s+"), " ").take(40)

    fun normalizeBrandType(raw: String): String = when (raw.trim().lowercase()) {
        "branded" -> BRANDED
        "non branded", "non-branded", "nonbranded" -> NON_BRANDED
        else -> ""
    }

    fun catalogDocId(name: String): String {
        val cleanLower = normalizeItemName(name).lowercase()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(cleanLower.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }.take(24)
        return "item_$hex"
    }

    fun filterByFirstWordPrefix(items: List<SavedItem>, query: String): List<SavedItem> {
        val normalizedQuery = query.trim().replace(Regex("\\s+"), " ").lowercase()
        if (normalizedQuery.isEmpty()) return emptyList()
        val hasSpace = normalizedQuery.contains(' ')
        return items
            .filter { item ->
                val cleanName = item.name.trim().replace(Regex("\\s+"), " ")
                if (cleanName.isEmpty()) return@filter false
                val lowerName = cleanName.lowercase()
                if (hasSpace) {
                    lowerName.startsWith(normalizedQuery)
                } else {
                    val firstWord = lowerName.split(' ').firstOrNull().orEmpty()
                    firstWord.startsWith(normalizedQuery) || lowerName.startsWith(normalizedQuery)
                }
            }
            .sortedBy { it.name.lowercase() }
    }
}

object CustomerItemPresetLookup {
    private fun presetMatchesCustomer(
        preset: CustomerItemPreset,
        customerKey: String,
        nameKey: String,
        cleanCustomerLower: String
    ): Boolean {
        if (customerKey.isNotBlank() && preset.customerKey == customerKey) return true
        val targetHasPhone = customerKey.startsWith("ph:")
        val presetHasPhone = preset.customerKey.startsWith("ph:")
        if (targetHasPhone && presetHasPhone) return false
        if (nameKey.isNotBlank() && preset.customerKey == nameKey) return true
        return cleanCustomerLower.isNotBlank() &&
            preset.customerName.trim().replace(Regex("\\s+"), " ").lowercase() == cleanCustomerLower
    }

    fun findMatch(
        presets: List<CustomerItemPreset>,
        customerName: String,
        customerPhone: String,
        itemName: String
    ): CustomerItemPreset? {
        val cleanItemLower = ItemCatalogUtils.normalizeItemName(itemName).lowercase()
        if (cleanItemLower.isEmpty()) return null
        val customerKey = CustomerIdentityUtils.normalizeKey(customerName, customerPhone)
        val nameKey = CustomerIdentityUtils.normalizeKey(customerName, "")
        val cleanCustomerLower = customerName.trim().replace(Regex("\\s+"), " ").lowercase()
        if (customerKey.isBlank() && cleanCustomerLower.isBlank()) return null

        return presets.firstOrNull { preset ->
            preset.itemNameLower == cleanItemLower &&
                presetMatchesCustomer(preset, customerKey, nameKey, cleanCustomerLower)
        }
    }

    fun forCustomer(
        presets: List<CustomerItemPreset>,
        customerName: String,
        customerPhone: String
    ): List<CustomerItemPreset> {
        val customerKey = CustomerIdentityUtils.normalizeKey(customerName, customerPhone)
        val nameKey = CustomerIdentityUtils.normalizeKey(customerName, "")
        val cleanCustomerLower = customerName.trim().replace(Regex("\\s+"), " ").lowercase()
        if (customerKey.isBlank() && cleanCustomerLower.isBlank()) return emptyList()

        val byItem = linkedMapOf<String, CustomerItemPreset>()
        presets.forEach { preset ->
            if (preset.itemNameLower.isNotBlank() &&
                presetMatchesCustomer(preset, customerKey, nameKey, cleanCustomerLower)
            ) {
                byItem.putIfAbsent(preset.itemNameLower, preset)
            }
        }
        return byItem.values.sortedBy { it.itemName.lowercase() }
    }
}

object DateKeyUtils {
    private const val PATTERN = "yyyy-MM-dd"

    fun todayKey(): String {
        val sdf = SimpleDateFormat(PATTERN, Locale.US)
        return sdf.format(Date())
    }

    fun fromMillis(millis: Long): String = fromUtcMillis(millis)

    fun toMillis(dateKey: String): Long = toUtcMillis(dateKey)

    fun fromUtcMillis(millis: Long): String {
        val sdf = SimpleDateFormat(PATTERN, Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(millis))
    }

    fun toUtcMillis(dateKey: String): Long {
        val normalized = normalizeDateKey(dateKey) ?: todayKey()
        val sdf = SimpleDateFormat(PATTERN, Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        return try {
            sdf.parse(normalized)?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }

    fun normalizeDateKey(raw: String): String? {
        val ascii = buildString(raw.length) {
            for (ch in raw.trim()) {
                when (ch) {
                    in '০'..'৯' -> append(('0'.code + (ch.code - '০'.code)).toChar())
                    '/', '.' -> append('-')
                    else -> append(ch)
                }
            }
        }
        if (ascii.isEmpty()) return null
        val parts = ascii.split('-')
        if (parts.size != 3) return null
        val p0 = parts[0].toIntOrNull() ?: return null
        val p1 = parts[1].toIntOrNull() ?: return null
        val p2 = parts[2].toIntOrNull() ?: return null
        val (year, month, day) = when {
            parts[0].length == 4 -> Triple(p0, p1, p2)
            parts[2].length == 4 -> Triple(p2, p1, p0)
            else -> return null
        }
        if (year !in 2000..2100 || month !in 1..12 || day !in 1..31) return null
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    fun shiftDays(dateKey: String, deltaDays: Int): String {
        val sdf = SimpleDateFormat(PATTERN, Locale.US)
        val normalized = normalizeDateKey(dateKey) ?: todayKey()
        val cal = Calendar.getInstance()
        cal.time = try {
            sdf.parse(normalized) ?: Date()
        } catch (_: Exception) {
            Date()
        }
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return sdf.format(cal.time)
    }

    fun daysBetween(startDateKey: String, endDateKey: String): Int? {
        val cleanStart = normalizeDateKey(startDateKey) ?: return null
        val cleanEnd = normalizeDateKey(endDateKey) ?: return null
        val diffMillis = toUtcMillis(cleanEnd) - toUtcMillis(cleanStart)
        return java.util.concurrent.TimeUnit.MILLISECONDS.toDays(diffMillis).toInt()
    }

    fun formatDisplay(dateKey: String): String {
        val today = todayKey()
        val yesterday = shiftDays(today, -1)
        val tomorrow = shiftDays(today, 1)
        val sdfIn = SimpleDateFormat(PATTERN, Locale.US)
        val sdfOut = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US)
        val shortOut = SimpleDateFormat("dd MMM", Locale.US)
        val parsed = try {
            sdfIn.parse(dateKey)
        } catch (_: Exception) {
            null
        } ?: return dateKey

        return when (dateKey) {
            today -> "Today • ${shortOut.format(parsed)}"
            yesterday -> "Yesterday • ${shortOut.format(parsed)}"
            tomorrow -> "Tomorrow • ${shortOut.format(parsed)}"
            else -> sdfOut.format(parsed)
        }
    }

    fun formatQty(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }

    fun formatCurrency(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            String.format(Locale.US, "৳%,d", amount.toLong())
        } else {
            String.format(Locale.US, "৳%,.2f", amount)
        }
    }

    fun parseNumber(raw: String): Double? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val sb = StringBuilder(trimmed.length)
        for (ch in trimmed) {
            when (ch) {
                in '০'..'৯' -> sb.append(('0'.code + (ch.code - '০'.code)).toChar())
                in '0'..'9', '.', '-', '+' -> sb.append(ch)
                ',', ' ', '\u00A0', '৳' -> Unit
                else -> return null
            }
        }
        val normalized = sb.toString()
        if (normalized.isEmpty()) return null
        val value = normalized.toDoubleOrNull() ?: return null
        return if (value.isFinite()) value else null
    }
}
