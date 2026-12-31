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

enum class DeliveryPaymentTerm(val label: String, val shortLabel: String) {
    COD("Cash on Delivery (COD)", "COD"),
    DUE("Due / Baki (Later)", "Due"),
    PARTIAL("Partial Paid", "Partial"),
    PAID("Paid", "Paid");

    companion object {
        fun fromRaw(raw: String): DeliveryPaymentTerm =
            entries.firstOrNull { it.name == raw.trim().uppercase() } ?: COD
    }
}

object PaymentChannels {
    val DELIVERY_COLLECTION_METHODS = listOf(
        "Cash",
        "Bank",
        "Bank Transfer",
        "Mobile Banking",
        "bKash",
        "Nagad",
        "Rocket",
        "Cheque",
        "Card"
    )

    fun channelGroup(method: String): String {
        val lower = method.trim().lowercase()
        return when {
            lower.contains("cash") -> "Cash"
            lower.contains("mobile") || lower.contains("bkash") || lower.contains("nagad") ||
                lower.contains("rocket") || lower.contains("upay") || lower.contains("cellfin") ||
                lower.contains("mcash") || lower.contains("surecash") || lower.contains("mfs") ||
                lower == "tap" -> "Mobile Banking"
            lower.contains("bank") || lower.contains("cheque") || lower.contains("card") ||
                lower.contains("beftn") || lower.contains("npsb") || lower.contains("rtgs") ||
                lower.contains("draft") || lower.contains("eft") -> "Bank"
            lower.contains("condition") || lower.contains("courier") -> "Courier"
            else -> "Other"
        }
    }

    fun isBankOrMobile(method: String): Boolean {
        val grp = channelGroup(method)
        return grp == "Bank" || grp == "Mobile Banking"
    }

    fun isChequeMethod(method: String): Boolean =
        method.trim().contains("cheque", ignoreCase = true)

    fun formatChequeReference(
        chequeNumber: String,
        baseNote: String = ""
    ): String {
        val cleanCheque = chequeNumber.trim().take(60)
        val cleanNote = baseNote.trim()
        return when {
            cleanCheque.isNotEmpty() && cleanNote.isNotEmpty() -> {
                if (cleanNote.contains(cleanCheque, ignoreCase = true)) cleanNote
                else "Cheque #$cleanCheque • $cleanNote"
            }
            cleanCheque.isNotEmpty() -> "Cheque #$cleanCheque"
            else -> cleanNote
        }.take(150)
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
    val defaultProfitPercent: Double = 0.0,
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
    val defaultCostPrice: Double = 0.0,
    val defaultProfitPercent: Double = 0.0,
    val rawMaterialLinks: List<RawMaterialLinkSpec> = emptyList(),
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
    val costPrice: Double = 0.0,
    val profitPercent: Double = 0.0,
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
    val costPrice: Double = 0.0,
    val profitPercent: Double = 0.0,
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
    val costPrice: Double = 0.0,
    val profitPercent: Double = 0.0,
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
    val lineTotal: Double = 0.0,
    val costPrice: Double = 0.0,
    val profitPercent: Double = 0.0,
    val gift: Boolean = false,
    val rawMaterialLinks: List<RawMaterialLinkSpec> = emptyList()
) {
    @get:Exclude
    val costTotal: Double
        get() = (quantity.coerceAtLeast(0.0) * costPrice.coerceAtLeast(0.0)).coerceAtLeast(0.0)
}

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
    val unitPrice: Double = 0.0,
    val gift: Boolean = false,
    val rawMaterialLinks: List<RawMaterialLinkSpec> = emptyList()
) {
    val readyToDeliverQty: Double get() = (producedQty - deliveredQty).coerceAtLeast(0.0)
    val remainingToProduceQty: Double get() = (targetQty - producedQty).coerceAtLeast(0.0)
    val orderRemainingDueQty: Double get() = (targetQty - deliveredQty).coerceAtLeast(0.0)
    @get:Exclude
    val excessProducedQty: Double
        get() = ExcessProductionCarryoverCalculator.calculateLineExcessQty(
            targetQty = targetQty,
            producedQty = producedQty,
            deliveredQty = deliveredQty
        )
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
    val unitPrice: Double = 0.0,
    val gift: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class PaymentEntry(
    val amount: Double = 0.0,
    val paidDate: String = DateKeyUtils.todayKey(),
    val paymentMethod: String = "Cash",
    val collectedBy: String = "",
    val referenceNote: String = "",
    val chequeNumber: String = "",
    val chequePersonName: String = ""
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
    val subtotalAmount: Double = 0.0,
    val vatPercent: Double = 0.0,
    val vatAmount: Double = 0.0,
    val taxPercent: Double = 0.0,
    val taxAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val totalCostAmount: Double = 0.0,
    val profitPercent: Double = 0.0,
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
    val lastChequeNumber: String = "",
    val lastChequePersonName: String = "",
    val paymentHistory: List<PaymentEntry> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val orderStatus: OrderStatus get() = OrderStatus.fromRaw(status)
    val paymentState: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)

    @get:Exclude
    val effectiveSubtotalAmount: Double
        get() = when {
            subtotalAmount > 0.0 -> subtotalAmount
            vatAmount > 0.0 || taxAmount > 0.0 -> (totalAmount - vatAmount - taxAmount).coerceAtLeast(0.0)
            else -> effectiveItems.sumOf { it.lineTotal }.takeIf { it > 0.0 } ?: totalAmount.coerceAtLeast(0.0)
        }

    @get:Exclude
    val effectiveCostAmount: Double
        get() = if (totalCostAmount > 0.0) {
            totalCostAmount.coerceAtLeast(0.0)
        } else {
            effectiveItems.sumOf { it.costTotal }.coerceAtLeast(0.0)
        }

    @get:Exclude
    val grossProfitAmount: Double
        get() = effectiveSubtotalAmount - effectiveCostAmount

    @get:Exclude
    val hasVatOrTax: Boolean
        get() = vatPercent > 0.0001 || vatAmount > 0.0001 || taxPercent > 0.0001 || taxAmount > 0.0001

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
    val hasGiftItem: Boolean
        get() = effectiveItems.any { it.gift }

    @get:Exclude
    val giftItemsCount: Int
        get() = effectiveItems.count { it.gift }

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
    val rawMaterialLinks: List<RawMaterialLinkSpec> = emptyList(),
    val linkedRawMaterialIds: List<String> = emptyList(),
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
    @get:Exclude
    val excessProducedQty: Double
        get() = ExcessProductionCarryoverCalculator.totalExcessQty(
            targetQty = targetQty,
            producedQty = producedQty,
            deliveredQty = deliveredQty,
            items = items
        )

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
    val hasGiftItem: Boolean
        get() = items.any { it.gift }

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
            items.isNotEmpty() && items.all { it.gift } -> 0.0
            items.isNotEmpty() && items.any { !it.gift && it.unitPrice > 0.0 } -> {
                items.filter { !it.gift }.sumOf { (it.producedQty.coerceAtLeast(0.0) * it.unitPrice.coerceAtLeast(0.0)) }
            }
            items.isNotEmpty() && batch.unitPrice > 0.0 -> {
                items.filter { !it.gift }.sumOf { it.producedQty.coerceAtLeast(0.0) } * batch.unitPrice
            }
            batch.unitPrice > 0.0 -> {
                safeQty * batch.unitPrice
            }
            batch.orderTotalAmount > 0.0 && batch.targetQty > 0.0 -> {
                val ratioBase = if (items.isNotEmpty()) {
                    val billableTarget = items.filter { !it.gift }.sumOf { it.targetQty.coerceAtLeast(0.0) }
                    val billableProduced = items.filter { !it.gift }.sumOf { it.producedQty.coerceAtLeast(0.0) }
                    if (billableTarget > 0.0) (billableProduced / billableTarget) else 0.0
                } else {
                    safeQty / batch.targetQty
                }
                ratioBase * batch.orderTotalAmount
            }
            batch.codAmount > 0.0 && batch.targetQty > 0.0 -> {
                val ratioBase = if (items.isNotEmpty()) {
                    val billableTarget = items.filter { !it.gift }.sumOf { it.targetQty.coerceAtLeast(0.0) }
                    val billableProduced = items.filter { !it.gift }.sumOf { it.producedQty.coerceAtLeast(0.0) }
                    if (billableTarget > 0.0) (billableProduced / billableTarget) else 0.0
                } else {
                    safeQty / batch.targetQty
                }
                ratioBase * (batch.codAmount + batch.orderPaidAmount)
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
            dispatchItems.isNotEmpty() && dispatchItems.all { it.gift } -> 0.0
            dispatchItems.isNotEmpty() && dispatchItems.any { !it.gift && it.unitPrice > 0.0 } -> {
                dispatchItems.filter { !it.gift }.sumOf { (it.qty.coerceAtLeast(0.0) * it.unitPrice.coerceAtLeast(0.0)) }
            }
            dispatchItems.isNotEmpty() && batch.unitPrice > 0.0 -> {
                dispatchItems.filter { !it.gift }.sumOf { it.qty.coerceAtLeast(0.0) } * batch.unitPrice
            }
            batch.unitPrice > 0.0 -> {
                safeQty * batch.unitPrice
            }
            batch.orderTotalAmount > 0.0 && batch.targetQty > 0.0 -> {
                val ratioBase = if (dispatchItems.isNotEmpty()) {
                    val billableDispatch = dispatchItems.filter { !it.gift }.sumOf { it.qty.coerceAtLeast(0.0) }
                    (billableDispatch / batch.targetQty)
                } else {
                    safeQty / batch.targetQty
                }
                ratioBase * batch.orderTotalAmount
            }
            batch.codAmount > 0.0 && batch.targetQty > 0.0 -> {
                val ratioBase = if (dispatchItems.isNotEmpty()) {
                    val billableDispatch = dispatchItems.filter { !it.gift }.sumOf { it.qty.coerceAtLeast(0.0) }
                    (billableDispatch / batch.targetQty)
                } else {
                    safeQty / batch.targetQty
                }
                ratioBase * (batch.codAmount + batch.orderPaidAmount)
            }
            else -> 0.0
        }.coerceAtLeast(0.0)

        val totalPaid = batch.orderPaidAmount.coerceAtLeast(0.0)
        val remainingAdvance = (totalPaid - alreadyDeliveredValue.coerceAtLeast(0.0)).coerceAtLeast(0.0)
        val payableCod = (dispatchValue - remainingAdvance).coerceAtLeast(0.0)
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
    val companyChallanNo: String = "",
    val conditionEnabled: Boolean = false,
    val conditionAmount: Double = 0.0,
    val conditionReceived: Boolean = false,
    val conditionReceivedDate: String = "",
    val deliveryAmount: Double = 0.0,
    val paymentTerm: String = DeliveryPaymentTerm.COD.name,
    val paidAmount: Double = 0.0,
    val dueAmount: Double = 0.0,
    val lastPaidDate: String = "",
    val lastPaymentMethod: String = "",
    val lastCollectedBy: String = "",
    val lastChequeNumber: String = "",
    val lastChequePersonName: String = "",
    val paymentHistory: List<PaymentEntry> = emptyList(),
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
    @get:Exclude
    val paymentTermType: DeliveryPaymentTerm get() = DeliveryPaymentTerm.fromRaw(paymentTerm)
    val companyCourierCharge: Double
        get() = if (chargePayer == CourierChargePayer.COMPANY) deliveryFee.coerceAtLeast(0.0) else 0.0
    val customerCourierCharge: Double
        get() = if (chargePayer == CourierChargePayer.CUSTOMER) deliveryFee.coerceAtLeast(0.0) else 0.0
    val effectiveDeliveryAmount: Double
        get() = if (deliveryAmount > 0.0) deliveryAmount else maxOf(codAmount, paidAmount + dueAmount)
    @get:Exclude
    val effectivePaidAmount: Double
        get() = paidAmount.coerceAtLeast(0.0)
    @get:Exclude
    val effectiveDueAmount: Double
        get() = when {
            dueAmount > 0.001 -> dueAmount.coerceAtLeast(0.0)
            paymentTermType == DeliveryPaymentTerm.DUE || paymentTermType == DeliveryPaymentTerm.PARTIAL ->
                (effectiveDeliveryAmount - effectivePaidAmount).coerceAtLeast(0.0)
            else -> 0.0
        }
    @get:Exclude
    val hasRemainingDue: Boolean
        get() = effectiveDueAmount > 0.001
    @get:Exclude
    val effectiveReceivableDue: Double
        get() = when (paymentTermType) {
            DeliveryPaymentTerm.PAID -> 0.0
            DeliveryPaymentTerm.COD -> if (conditionEnabled && conditionReceived) 0.0 else codAmount.coerceAtLeast(0.0)
            DeliveryPaymentTerm.DUE, DeliveryPaymentTerm.PARTIAL -> effectiveDueAmount.coerceAtLeast(0.0)
        }
    @get:Exclude
    val hasAnyReceivableDue: Boolean
        get() = effectiveReceivableDue > 0.009
    @get:Exclude
    val isDeferredDueOrPartial: Boolean
        get() = paymentTermType == DeliveryPaymentTerm.DUE ||
            paymentTermType == DeliveryPaymentTerm.PARTIAL ||
            effectiveDueAmount > 0.001
    val hasCourierDetails: Boolean
        get() = mediaType == DeliveryMedia.COURIER ||
            conditionEnabled ||
            courierName.isNotBlank() ||
            courierBranch.isNotBlank() ||
            courierSlipNo.isNotBlank()
    @get:Exclude
    val hasGiftItem: Boolean
        get() = items.any { it.gift }
    @get:Exclude
    val giftItemsCount: Int
        get() = items.count { it.gift }
    val conditionCourierSummary: String
        get() = listOfNotNull(
            courierName.trim().takeIf { it.isNotBlank() },
            courierBranch.trim().takeIf { it.isNotBlank() }?.let { "Branch: $it" },
            courierSlipNo.trim().takeIf { it.isNotBlank() }?.let { "Challan/Inv: $it" },
            companyChallanNo.trim().takeIf { it.isNotBlank() }?.let { "Co. Challan: $it" }
        ).joinToString(" • ")
}

data class DailySummary(
    val totalOrders: Int = 0,
    val activeOrders: Int = 0,
    val readyOrders: Int = 0,
    val totalOrderValue: Double = 0.0,
    val totalDeliverySalesValue: Double = 0.0,
    val totalDeliveryDueValue: Double = 0.0,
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
    val totalCustomers: Int = 0,
    val totalRevenueExclTax: Double = 0.0,
    val totalCostAmount: Double = 0.0,
    val grossProfitAmount: Double = 0.0,
    val dailyExpensesAmount: Double = 0.0,
    val netProfitAmount: Double = 0.0,
    val ordersWithCostOrPercentCount: Int = 0,
    val globalSellProfitPercent: Double = 0.0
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

data class DailyProductionBatchItemInput(
    val customerName: String = "",
    val itemName: String = "",
    val itemSize: String = "",
    val brandType: String = ItemCatalogUtils.BRANDED,
    val producedQty: Double = 0.0,
    val qcPassedQty: Double = 0.0,
    val packedQty: Double? = null,
    val rejectedQty: Double? = null,
    val unit: String = "pcs",
    val rawMaterialLinks: List<RawMaterialLinkSpec> = emptyList(),
    val qcRawMaterialLinks: List<RawMaterialLinkSpec> = emptyList()
)

data class DailyProductionLedgerSummary(
    val periodEntriesCount: Int = 0,
    val periodProducedQty: Double = 0.0,
    val periodUsedQty: Double = 0.0,
    val periodRemainingQty: Double = 0.0,
    val periodBrandedEntriesCount: Int = 0,
    val periodBrandedProducedQty: Double = 0.0,
    val periodNonBrandedEntriesCount: Int = 0,
    val periodNonBrandedProducedQty: Double = 0.0,
    val allTimeEntriesCount: Int = 0,
    val allTimeProducedQty: Double = 0.0,
    val allTimeUsedQty: Double = 0.0,
    val allTimeRemainingQty: Double = 0.0,
    val allTimeBrandedProducedQty: Double = 0.0,
    val allTimeNonBrandedProducedQty: Double = 0.0,
    val activePoolsCount: Int = 0
)

object DailyProductionLedgerCalculator {
    fun compute(
        periodLogs: List<DailyProductionLog>,
        allLogs: List<DailyProductionLog>,
        pools: List<DailyProductionPoolSummary> = DailyProductionPoolCalculator.buildPools(allLogs)
    ): DailyProductionLedgerSummary {
        val periodBranded = periodLogs.filter { !it.isNonBranded }
        val periodNonBranded = periodLogs.filter { it.isNonBranded }
        val allBranded = allLogs.filter { !it.isNonBranded }
        val allNonBranded = allLogs.filter { it.isNonBranded }

        return DailyProductionLedgerSummary(
            periodEntriesCount = periodLogs.size,
            periodProducedQty = periodLogs.sumOf { it.producedQty.coerceAtLeast(0.0) },
            periodUsedQty = periodLogs.sumOf { it.usedQty.coerceAtLeast(0.0) },
            periodRemainingQty = periodLogs.sumOf { it.remainingQty },
            periodBrandedEntriesCount = periodBranded.size,
            periodBrandedProducedQty = periodBranded.sumOf { it.producedQty.coerceAtLeast(0.0) },
            periodNonBrandedEntriesCount = periodNonBranded.size,
            periodNonBrandedProducedQty = periodNonBranded.sumOf { it.producedQty.coerceAtLeast(0.0) },
            allTimeEntriesCount = allLogs.size,
            allTimeProducedQty = allLogs.sumOf { it.producedQty.coerceAtLeast(0.0) },
            allTimeUsedQty = allLogs.sumOf { it.usedQty.coerceAtLeast(0.0) },
            allTimeRemainingQty = allLogs.sumOf { it.remainingQty },
            allTimeBrandedProducedQty = allBranded.sumOf { it.producedQty.coerceAtLeast(0.0) },
            allTimeNonBrandedProducedQty = allNonBranded.sumOf { it.producedQty.coerceAtLeast(0.0) },
            activePoolsCount = pools.count { it.totalAvailableQty > 0.001 }
        )
    }
}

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

data class ExcessProductionEntry(
    val docId: String,
    val itemName: String,
    val itemNameLower: String,
    val itemSize: String,
    val brandType: String,
    val customerName: String,
    val customerNameLower: String,
    val excessQty: Double,
    val unit: String
) {
    val isNonBranded: Boolean get() = brandType == ItemCatalogUtils.NON_BRANDED
}

object ExcessProductionCarryoverCalculator {
    const val EXCESS_DOC_PREFIX = "exprod_"

    fun isAutoExcessLogId(logId: String): Boolean = logId.startsWith(EXCESS_DOC_PREFIX)

    fun excessDailyDocId(batchId: String, itemName: String): String {
        val cleanBatchId = batchId.trim()
        val cleanItemLower = ItemCatalogUtils.normalizeItemName(itemName).lowercase()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$cleanBatchId||$cleanItemLower".toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }.take(24)
        return "$EXCESS_DOC_PREFIX$hex"
    }

    fun resolveBrandAndCustomer(rawBrandType: String, rawCustomerName: String): Pair<String, String> {
        val normalizedBrand = ItemCatalogUtils.normalizeBrandType(rawBrandType)
        val cleanCustomer = DailyProductionPoolCalculator.normalizeCustomerName(rawCustomerName)
        return if (normalizedBrand == ItemCatalogUtils.NON_BRANDED || cleanCustomer.isEmpty()) {
            ItemCatalogUtils.NON_BRANDED to ""
        } else {
            ItemCatalogUtils.BRANDED to cleanCustomer
        }
    }

    fun calculateLineExcessQty(
        targetQty: Double,
        producedQty: Double,
        deliveredQty: Double
    ): Double {
        val baseline = maxOf(targetQty.coerceAtLeast(0.0), deliveredQty.coerceAtLeast(0.0))
        return (producedQty.coerceAtLeast(0.0) - baseline).coerceAtLeast(0.0)
    }

    fun totalExcessQty(
        targetQty: Double,
        producedQty: Double,
        deliveredQty: Double,
        items: List<ProductionLineItem>
    ): Double {
        return if (items.isNotEmpty()) {
            items.sumOf { line ->
                calculateLineExcessQty(
                    targetQty = line.targetQty,
                    producedQty = line.producedQty,
                    deliveredQty = line.deliveredQty
                )
            }
        } else {
            calculateLineExcessQty(
                targetQty = targetQty,
                producedQty = producedQty,
                deliveredQty = deliveredQty
            )
        }
    }

    fun calculateSyncTargets(
        batchId: String,
        productName: String,
        customerName: String,
        targetQty: Double,
        producedQty: Double,
        deliveredQty: Double,
        unit: String,
        items: List<ProductionLineItem>,
        previousItems: List<ProductionLineItem> = emptyList()
    ): List<ExcessProductionEntry> {
        val cleanBatchId = batchId.trim()
        if (cleanBatchId.isEmpty()) return emptyList()
        val fallbackUnit = unit.trim().ifBlank { "pcs" }.take(20)

        val entries = linkedMapOf<String, ExcessProductionEntry>()
        if (items.isNotEmpty()) {
            val grouped = items
                .mapNotNull { line ->
                    val normItem = ItemCatalogUtils.normalizeItemName(line.itemName)
                    if (normItem.isEmpty()) null else normItem.lowercase() to line
                }
                .groupBy({ it.first }, { it.second })

            grouped.forEach { (itemLower, lines) ->
                val rep = lines.first()
                val cleanItem = ItemCatalogUtils.normalizeItemName(rep.itemName)
                val sumTarget = lines.sumOf { it.targetQty.coerceAtLeast(0.0) }
                val sumProduced = lines.sumOf { it.producedQty.coerceAtLeast(0.0) }
                val sumDelivered = lines.sumOf { it.deliveredQty.coerceAtLeast(0.0) }
                val excess = calculateLineExcessQty(sumTarget, sumProduced, sumDelivered)
                val bestBrand = lines.firstNotNullOfOrNull {
                    ItemCatalogUtils.normalizeBrandType(it.brandType).takeIf { b -> b.isNotBlank() }
                }.orEmpty()
                val (resolvedBrand, resolvedCust) = resolveBrandAndCustomer(bestBrand, customerName)
                val bestSize = lines.firstNotNullOfOrNull {
                    ItemCatalogUtils.normalizeItemSize(it.itemSize).takeIf { s -> s.isNotBlank() }
                }.orEmpty()
                val bestUnit = lines.firstNotNullOfOrNull {
                    it.unit.trim().takeIf { u -> u.isNotBlank() }
                }?.take(20) ?: fallbackUnit

                val docId = excessDailyDocId(cleanBatchId, cleanItem)
                entries[docId] = ExcessProductionEntry(
                    docId = docId,
                    itemName = cleanItem,
                    itemNameLower = itemLower,
                    itemSize = bestSize,
                    brandType = resolvedBrand,
                    customerName = resolvedCust,
                    customerNameLower = DailyProductionPoolCalculator.normalizeCustomerKey(resolvedCust),
                    excessQty = if (excess > 0.001) excess.coerceAtMost(1_000_000.0) else 0.0,
                    unit = bestUnit
                )
            }

            // Ensure any removed items from previous batch also clear out stale auto-carryover docs
            previousItems.forEach { prev ->
                val cleanPrevItem = ItemCatalogUtils.normalizeItemName(prev.itemName)
                if (cleanPrevItem.isEmpty()) return@forEach
                val docId = excessDailyDocId(cleanBatchId, cleanPrevItem)
                if (!entries.containsKey(docId)) {
                    val (resolvedBrand, resolvedCust) = resolveBrandAndCustomer(prev.brandType, customerName)
                    entries[docId] = ExcessProductionEntry(
                        docId = docId,
                        itemName = cleanPrevItem,
                        itemNameLower = cleanPrevItem.lowercase(),
                        itemSize = ItemCatalogUtils.normalizeItemSize(prev.itemSize),
                        brandType = resolvedBrand,
                        customerName = resolvedCust,
                        customerNameLower = DailyProductionPoolCalculator.normalizeCustomerKey(resolvedCust),
                        excessQty = 0.0,
                        unit = prev.unit.trim().ifBlank { fallbackUnit }.take(20)
                    )
                }
            }
        } else {
            val cleanProd = ItemCatalogUtils.normalizeItemName(productName)
            if (cleanProd.isNotEmpty()) {
                val excess = calculateLineExcessQty(targetQty, producedQty, deliveredQty)
                val (resolvedBrand, resolvedCust) = resolveBrandAndCustomer("", customerName)
                val docId = excessDailyDocId(cleanBatchId, cleanProd)
                entries[docId] = ExcessProductionEntry(
                    docId = docId,
                    itemName = cleanProd,
                    itemNameLower = cleanProd.lowercase(),
                    itemSize = "",
                    brandType = resolvedBrand,
                    customerName = resolvedCust,
                    customerNameLower = DailyProductionPoolCalculator.normalizeCustomerKey(resolvedCust),
                    excessQty = if (excess > 0.001) excess.coerceAtMost(1_000_000.0) else 0.0,
                    unit = fallbackUnit
                )
            }
        }
        return entries.values.toList()
    }

    fun calculateEntries(
        batchId: String,
        productName: String,
        customerName: String,
        targetQty: Double,
        producedQty: Double,
        deliveredQty: Double,
        unit: String,
        items: List<ProductionLineItem>
    ): List<ExcessProductionEntry> {
        val effectiveBatchId = batchId.trim().ifBlank { "preview" }
        return calculateSyncTargets(
            batchId = effectiveBatchId,
            productName = productName,
            customerName = customerName,
            targetQty = targetQty,
            producedQty = producedQty,
            deliveredQty = deliveredQty,
            unit = unit,
            items = items
        ).filter { it.excessQty > 0.001 }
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

data class CatalogItemSuggestion(
    val id: String,
    val itemName: String,
    val itemSize: String = "",
    val itemColor: String = "",
    val brandType: String = "",
    val unit: String = "pcs",
    val unitPrice: Double = 0.0,
    val costPrice: Double = 0.0,
    val profitPercent: Double = 0.0,
    val isFromCustomerPreset: Boolean = false,
    val isFromRegularPrice: Boolean = false
)

object ItemCatalogSuggestionBuilder {
    fun matchesPrefix(itemName: String, query: String): Boolean {
        val normalizedQuery = query.trim().replace(Regex("\\s+"), " ").lowercase()
        if (normalizedQuery.isEmpty()) return true
        val cleanName = itemName.trim().replace(Regex("\\s+"), " ")
        if (cleanName.isEmpty()) return false
        val lowerName = cleanName.lowercase()
        return if (normalizedQuery.contains(' ')) {
            lowerName.startsWith(normalizedQuery)
        } else {
            val firstWord = lowerName.split(' ').firstOrNull().orEmpty()
            firstWord.startsWith(normalizedQuery) || lowerName.startsWith(normalizedQuery)
        }
    }

    fun buildCustomerSuggestions(
        customerItemPresets: List<CustomerItemPreset>,
        customerName: String,
        customerPhone: String,
        query: String
    ): List<CatalogItemSuggestion> {
        return CustomerItemPresetLookup.forCustomer(
            presets = customerItemPresets,
            customerName = customerName,
            customerPhone = customerPhone
        )
            .filter { matchesPrefix(it.itemName, query) }
            .map { preset ->
                CatalogItemSuggestion(
                    id = "cust_${preset.id}_${preset.itemNameLower}",
                    itemName = preset.itemName,
                    itemSize = preset.itemSize,
                    itemColor = "",
                    brandType = ItemCatalogUtils.normalizeBrandType(preset.brandType),
                    unit = preset.unit.ifBlank { "pcs" },
                    unitPrice = preset.unitPrice,
                    costPrice = preset.costPrice.coerceAtLeast(0.0),
                    profitPercent = preset.profitPercent.coerceIn(0.0, 100.0),
                    isFromCustomerPreset = true,
                    isFromRegularPrice = false
                )
            }
    }

    fun buildBrandedCatalogSuggestions(
        regularPrices: List<RegularPriceItem>,
        savedItems: List<SavedItem>,
        selectedBrandFilter: String,
        query: String
    ): List<CatalogItemSuggestion> {
        val brandFilter = ItemCatalogUtils.normalizeBrandType(selectedBrandFilter)
        val seenKeys = hashSetOf<String>()
        val regBrandNamePairs = hashSetOf<String>()
        val results = mutableListOf<CatalogItemSuggestion>()

        regularPrices.forEach { reg ->
            val regBrand = ItemCatalogUtils.normalizeBrandType(reg.brandType).ifBlank { ItemCatalogUtils.BRANDED }
            if (brandFilter.isNotBlank() && regBrand != brandFilter) return@forEach
            val cleanName = ItemCatalogUtils.normalizeItemName(reg.itemName)
            if (cleanName.isEmpty() || !matchesPrefix(cleanName, query)) return@forEach
            val cleanSize = ItemCatalogUtils.normalizeItemSize(reg.itemSize)
            val cleanColor = ItemCatalogUtils.normalizeItemColor(reg.itemColor)
            val nameLower = cleanName.lowercase()
            val dedupKey = "${regBrand.lowercase()}||$nameLower||${cleanSize.lowercase()}||${cleanColor.lowercase()}"
            if (seenKeys.add(dedupKey)) {
                regBrandNamePairs.add("${regBrand.lowercase()}||$nameLower")
                results.add(
                    CatalogItemSuggestion(
                        id = "reg_${reg.id}_$dedupKey",
                        itemName = cleanName,
                        itemSize = cleanSize,
                        itemColor = cleanColor,
                        brandType = regBrand,
                        unit = reg.unit.ifBlank { "pcs" },
                        unitPrice = reg.unitPrice.coerceAtLeast(0.0),
                        costPrice = reg.costPrice.coerceAtLeast(0.0),
                        profitPercent = reg.profitPercent.coerceIn(0.0, 100.0),
                        isFromCustomerPreset = false,
                        isFromRegularPrice = true
                    )
                )
            }
        }

        savedItems.forEach { saved ->
            val savedBrand = ItemCatalogUtils.normalizeBrandType(saved.defaultBrandType)
            if (brandFilter.isNotBlank() && savedBrand != brandFilter) return@forEach
            val cleanName = ItemCatalogUtils.normalizeItemName(saved.name)
            if (cleanName.isEmpty() || !matchesPrefix(cleanName, query)) return@forEach
            val cleanSize = ItemCatalogUtils.normalizeItemSize(saved.defaultSize)
            val nameLower = cleanName.lowercase()
            val pairKey = "${savedBrand.lowercase()}||$nameLower"
            // Avoid redundant fallback row when Regular Price already defines this brand+item
            if (savedBrand.isNotBlank() && pairKey in regBrandNamePairs) return@forEach
            val dedupKey = "${savedBrand.lowercase()}||$nameLower||${cleanSize.lowercase()}||"
            if (seenKeys.add(dedupKey)) {
                results.add(
                    CatalogItemSuggestion(
                        id = "sav_${saved.id}_$dedupKey",
                        itemName = cleanName,
                        itemSize = cleanSize,
                        itemColor = "",
                        brandType = savedBrand,
                        unit = saved.unit.ifBlank { "pcs" },
                        unitPrice = saved.unitPrice.coerceAtLeast(0.0),
                        costPrice = saved.defaultCostPrice.coerceAtLeast(0.0),
                        profitPercent = saved.defaultProfitPercent.coerceIn(0.0, 100.0),
                        isFromCustomerPreset = false,
                        isFromRegularPrice = false
                    )
                )
            }
        }

        return results.sortedWith(
            compareBy<CatalogItemSuggestion> { it.itemName.lowercase() }
                .thenBy { !it.isFromRegularPrice }
                .thenBy { it.brandType.lowercase() }
                .thenBy { it.itemSize.lowercase() }
                .thenBy { it.unitPrice }
        )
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

object CustomerSuggestionLookup {
    fun filterByNamePrefix(
        savedCustomers: List<CustomerProfile>,
        query: String
    ): List<CustomerProfile> {
        val cleanQuery = query.trim().replace(Regex("\\s+"), " ").lowercase()
        if (cleanQuery.isEmpty()) return emptyList()
        val digitQuery = cleanQuery.filter { it.isDigit() }
        val primaryMatches = mutableListOf<CustomerProfile>()
        val secondaryMatches = mutableListOf<CustomerProfile>()

        savedCustomers.forEach { customer ->
            val cleanName = customer.name.trim().replace(Regex("\\s+"), " ")
            if (cleanName.isEmpty()) return@forEach
            val lowerName = cleanName.lowercase()
            if (lowerName.startsWith(cleanQuery)) {
                primaryMatches.add(customer)
            } else if (cleanQuery.length >= 2) {
                val otherWords = lowerName.split(' ').drop(1)
                val phoneDigits = customer.phone.filter { it.isDigit() }
                if (otherWords.any { it.startsWith(cleanQuery) } ||
                    (digitQuery.length >= 3 && phoneDigits.startsWith(digitQuery))
                ) {
                    secondaryMatches.add(customer)
                }
            }
        }
        return primaryMatches.sortedBy { it.name.lowercase() } +
            secondaryMatches.sortedBy { it.name.lowercase() }
    }
}

object OrderDuplicateLookup {
    fun buildMatchSignature(
        dateKey: String,
        customerId: String,
        customerName: String,
        customerPhone: String
    ): String {
        val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey) ?: dateKey.trim()
        val cleanId = customerId.trim()
        val identity = if (cleanId.isNotBlank()) {
            "id:$cleanId"
        } else {
            CustomerIdentityUtils.normalizeKey(customerName, customerPhone)
        }
        return "$normalizedDate||$identity"
    }

    fun findSameDateCustomerOrders(
        existingOrders: List<CustomerOrder>,
        dateKey: String,
        customerId: String,
        customerName: String,
        customerPhone: String,
        excludeOrderId: String? = null
    ): List<CustomerOrder> {
        val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey) ?: dateKey.trim()
        if (normalizedDate.isEmpty()) return emptyList()
        val cleanCustomerId = customerId.trim()
        val cleanName = customerName.trim().replace(Regex("\\s+"), " ").lowercase()
        val cleanPhoneDigits = customerPhone.filter { it.isDigit() }
        if (cleanCustomerId.isEmpty() && cleanName.isEmpty() && cleanPhoneDigits.length < 6) {
            return emptyList()
        }

        return existingOrders.filter { order ->
            if (!excludeOrderId.isNullOrBlank() && order.id == excludeOrderId) return@filter false
            if (order.orderStatus == OrderStatus.CANCELLED) return@filter false
            val orderDate = DateKeyUtils.normalizeDateKey(order.dateKey) ?: order.dateKey.trim()
            if (orderDate != normalizedDate) return@filter false

            val idMatch = cleanCustomerId.isNotBlank() &&
                order.customerId.isNotBlank() &&
                order.customerId == cleanCustomerId
            if (idMatch) return@filter true

            val orderNameLower = order.customerName.trim().replace(Regex("\\s+"), " ").lowercase()
            val orderPhoneDigits = order.customerPhone.filter { it.isDigit() }
            val phoneMatch = cleanPhoneDigits.length >= 6 &&
                orderPhoneDigits.length >= 6 &&
                cleanPhoneDigits == orderPhoneDigits
            if (phoneMatch) return@filter true

            val phoneConflict = cleanPhoneDigits.length >= 6 &&
                orderPhoneDigits.length >= 6 &&
                cleanPhoneDigits != orderPhoneDigits
            cleanName.isNotEmpty() && orderNameLower == cleanName && !phoneConflict
        }
    }
}

data class OrderTaxBreakdown(
    val subtotalAmount: Double,
    val vatPercent: Double,
    val vatAmount: Double,
    val taxPercent: Double,
    val taxAmount: Double,
    val grandTotal: Double
)

object OrderPricingCalculator {
    const val MAX_TAX_RATE_PERCENT = 100.0
    const val MAX_ORDER_AMOUNT = 100_000_000.0

    private fun round2(value: Double): Double =
        kotlin.math.round(value.coerceAtLeast(0.0) * 100.0) / 100.0

    fun calculate(
        itemsSubtotal: Double,
        vatPercent: Double,
        taxPercent: Double
    ): OrderTaxBreakdown {
        val safeSubtotal = round2(itemsSubtotal.takeIf { it.isFinite() } ?: 0.0)
            .coerceIn(0.0, MAX_ORDER_AMOUNT)
        val safeVatPct = (vatPercent.takeIf { it.isFinite() } ?: 0.0)
            .coerceIn(0.0, MAX_TAX_RATE_PERCENT)
        val safeTaxPct = (taxPercent.takeIf { it.isFinite() } ?: 0.0)
            .coerceIn(0.0, MAX_TAX_RATE_PERCENT)
        val vatAmt = round2(safeSubtotal * (safeVatPct / 100.0))
        val taxAmt = round2(safeSubtotal * (safeTaxPct / 100.0))
        val grandTotal = round2(safeSubtotal + vatAmt + taxAmt)
            .coerceIn(0.0, MAX_ORDER_AMOUNT)
        return OrderTaxBreakdown(
            subtotalAmount = safeSubtotal,
            vatPercent = round2(safeVatPct),
            vatAmount = vatAmt,
            taxPercent = round2(safeTaxPct),
            taxAmount = taxAmt,
            grandTotal = grandTotal
        )
    }

    fun calculateFromAmounts(
        itemsSubtotal: Double,
        vatAmount: Double,
        taxAmount: Double
    ): OrderTaxBreakdown {
        val safeSubtotal = round2(itemsSubtotal.takeIf { it.isFinite() } ?: 0.0)
            .coerceIn(0.0, MAX_ORDER_AMOUNT)
        val safeVatAmt = round2((vatAmount.takeIf { it.isFinite() } ?: 0.0).coerceIn(0.0, MAX_ORDER_AMOUNT))
        val safeTaxAmt = round2((taxAmount.takeIf { it.isFinite() } ?: 0.0).coerceIn(0.0, MAX_ORDER_AMOUNT))
        val vatPct = if (safeSubtotal > 0.0) {
            round2(((safeVatAmt / safeSubtotal) * 100.0).coerceIn(0.0, MAX_TAX_RATE_PERCENT))
        } else 0.0
        val taxPct = if (safeSubtotal > 0.0) {
            round2(((safeTaxAmt / safeSubtotal) * 100.0).coerceIn(0.0, MAX_TAX_RATE_PERCENT))
        } else 0.0
        val grandTotal = round2(safeSubtotal + safeVatAmt + safeTaxAmt)
            .coerceIn(0.0, MAX_ORDER_AMOUNT)
        return OrderTaxBreakdown(
            subtotalAmount = safeSubtotal,
            vatPercent = vatPct,
            vatAmount = safeVatAmt,
            taxPercent = taxPct,
            taxAmount = safeTaxAmt,
            grandTotal = grandTotal
        )
    }
}

data class CollectionActivityEntry(
    val orderId: String,
    val customerName: String,
    val paidDate: String,
    val amount: Double,
    val paymentMethod: String,
    val collectedBy: String,
    val chequeNumber: String = "",
    val chequePersonName: String = ""
)

data class CollectionMetricsSummary(
    val totalCollected: Double = 0.0,
    val todayCollected: Double = 0.0,
    val selectedDateCollected: Double = 0.0,
    val monthCollected: Double = 0.0,
    val monthPrefix: String = "",
    val totalDue: Double = 0.0,
    val totalBilled: Double = 0.0,
    val collectionPercent: Int = 0,
    val fullPaidOrdersCount: Int = 0,
    val partialPaidOrdersCount: Int = 0,
    val unpaidOrdersCount: Int = 0,
    val dueDeliveriesCount: Int = 0,
    val recentCollections: List<CollectionActivityEntry> = emptyList()
)

object DashboardCollectionCalculator {
    fun compute(
        allOrders: List<CustomerOrder>,
        selectedDateKey: String,
        todayDateKey: String = DateKeyUtils.todayKey(),
        allDeliveries: List<DeliveryRecord> = emptyList()
    ): CollectionMetricsSummary {
        val activeOrders = allOrders.filter { it.orderStatus != OrderStatus.CANCELLED }
        val activeOrderIds = activeOrders.map { it.id }.toSet()
        val cancelledOrderIds = allOrders
            .filter { it.orderStatus == OrderStatus.CANCELLED }
            .map { it.id }
            .toSet()
        val activeDeliveries = allDeliveries.filter { it.orderId !in cancelledOrderIds }
        val ordersById = activeOrders.associateBy { it.id }

        val normalizedToday = DateKeyUtils.normalizeDateKey(todayDateKey) ?: todayDateKey
        val normalizedSelected = DateKeyUtils.normalizeDateKey(selectedDateKey) ?: selectedDateKey
        val monthPrefix = normalizedSelected.take(7)

        // Sell & Due count strictly after delivery (orders alone do not count as Sell or Due).
        val totalBilled = activeDeliveries.sumOf { it.effectiveDeliveryAmount.coerceAtLeast(0.0) }
        val totalDue = activeDeliveries.sumOf { it.effectiveReceivableDue }
        val dueDeliveriesCount = activeDeliveries.count { it.hasAnyReceivableDue }

        val orderCollected = activeOrders.sumOf { it.effectivePaidAmount }
        val unlinkedDeliveries = activeDeliveries.filter { it.orderId.isBlank() || it.orderId !in activeOrderIds }
        val unlinkedDelivCollected = unlinkedDeliveries.sumOf { it.effectivePaidAmount }
        val linkedDelivExcessTotal = activeDeliveries
            .filter { it.orderId.isNotBlank() && it.orderId in activeOrderIds }
            .groupBy { it.orderId }
            .entries
            .sumOf { (orderId, delivs) ->
                val delivPaid = delivs.sumOf { it.effectivePaidAmount }
                val ordPaid = ordersById[orderId]?.effectivePaidAmount ?: 0.0
                (delivPaid - ordPaid).coerceAtLeast(0.0)
            }
        val totalCollected = orderCollected + unlinkedDelivCollected + linkedDelivExcessTotal

        val collectionPct = if (totalBilled <= 0.0) {
            0
        } else {
            ((totalCollected / totalBilled) * 100.0).toInt().coerceIn(0, 100)
        }

        val todayCollected = activeOrders.sumOf { it.collectedAmountOnDate(normalizedToday) } +
            unlinkedDeliveries.sumOf { deliveryCollectedOnDate(it, normalizedToday) }
        val selectedDateCollected = activeOrders.sumOf { it.collectedAmountOnDate(normalizedSelected) } +
            unlinkedDeliveries.sumOf { deliveryCollectedOnDate(it, normalizedSelected) }
        val monthCollected = activeOrders.sumOf { order ->
            collectedAmountInMonth(order, monthPrefix)
        } + unlinkedDeliveries.sumOf { deliv ->
            deliveryCollectedInMonth(deliv, monthPrefix)
        }

        val fullPaidCount = activeDeliveries.count {
            !it.hasAnyReceivableDue && (it.effectiveDeliveryAmount > 0.009 || it.effectivePaidAmount > 0.009)
        }
        val partialPaidCount = activeDeliveries.count {
            it.hasAnyReceivableDue && it.effectivePaidAmount > 0.009
        }
        val unpaidCount = activeDeliveries.count {
            it.hasAnyReceivableDue && it.effectivePaidAmount <= 0.009
        }

        val entries = mutableListOf<CollectionActivityEntry>()
        activeOrders.forEach { order ->
            val effectivePaid = order.effectivePaidAmount
            if (effectivePaid <= 0.009) return@forEach
            if (order.paymentHistory.isEmpty()) {
                val rawDate = order.lastPaidDate.ifBlank { order.dateKey }
                val pDate = DateKeyUtils.normalizeDateKey(rawDate) ?: rawDate
                val method = order.lastPaymentMethod.ifBlank { "Cash" }
                val chequeNum = if (PaymentChannels.isChequeMethod(method)) order.lastChequeNumber.trim() else ""
                val chequePerson = if (PaymentChannels.isChequeMethod(method)) {
                    order.lastChequePersonName.trim().ifBlank { order.lastCollectedBy.trim() }
                } else ""
                entries.add(
                    CollectionActivityEntry(
                        orderId = order.id,
                        customerName = order.customerName,
                        paidDate = pDate,
                        amount = effectivePaid,
                        paymentMethod = method,
                        collectedBy = order.lastCollectedBy.trim().ifBlank { chequePerson },
                        chequeNumber = chequeNum,
                        chequePersonName = chequePerson
                    )
                )
            } else {
                var historySum = 0.0
                order.paymentHistory.forEach { hist ->
                    val amt = hist.amount.coerceAtLeast(0.0)
                    if (amt > 0.009) {
                        historySum += amt
                        val pDate = DateKeyUtils.normalizeDateKey(hist.paidDate) ?: hist.paidDate
                        val method = hist.paymentMethod.ifBlank { "Cash" }
                        val chequeNum = hist.chequeNumber.trim().ifBlank {
                            if (PaymentChannels.isChequeMethod(method) && order.paymentHistory.size == 1) order.lastChequeNumber.trim() else ""
                        }
                        val chequePerson = hist.chequePersonName.trim().ifBlank {
                            if (PaymentChannels.isChequeMethod(method)) {
                                hist.collectedBy.trim().ifBlank { order.lastChequePersonName.trim() }
                            } else ""
                        }
                        entries.add(
                            CollectionActivityEntry(
                                orderId = order.id,
                                customerName = order.customerName,
                                paidDate = pDate,
                                amount = amt,
                                paymentMethod = method,
                                collectedBy = hist.collectedBy.trim().ifBlank { chequePerson },
                                chequeNumber = chequeNum,
                                chequePersonName = chequePerson
                            )
                        )
                    }
                }
                val unrecordedDelta = (effectivePaid - historySum).coerceAtLeast(0.0)
                if (unrecordedDelta > 0.009) {
                    val rawDate = order.lastPaidDate.ifBlank { order.dateKey }
                    val pDate = DateKeyUtils.normalizeDateKey(rawDate) ?: rawDate
                    val method = order.lastPaymentMethod.ifBlank { "Cash" }
                    val chequeNum = if (PaymentChannels.isChequeMethod(method)) order.lastChequeNumber.trim() else ""
                    val chequePerson = if (PaymentChannels.isChequeMethod(method)) {
                        order.lastChequePersonName.trim().ifBlank { order.lastCollectedBy.trim() }
                    } else ""
                    entries.add(
                        CollectionActivityEntry(
                            orderId = order.id,
                            customerName = order.customerName,
                            paidDate = pDate,
                            amount = unrecordedDelta,
                            paymentMethod = method,
                            collectedBy = order.lastCollectedBy.trim().ifBlank { chequePerson },
                            chequeNumber = chequeNum,
                            chequePersonName = chequePerson
                        )
                    )
                }
            }
        }
        unlinkedDeliveries.forEach { deliv ->
            val effectivePaid = deliv.effectivePaidAmount
            if (effectivePaid <= 0.009) return@forEach
            if (deliv.paymentHistory.isEmpty()) {
                val rawDate = deliv.lastPaidDate.ifBlank { deliv.dateKey }
                val pDate = DateKeyUtils.normalizeDateKey(rawDate) ?: rawDate
                val method = deliv.lastPaymentMethod.ifBlank { "Cash" }
                val chequeNum = if (PaymentChannels.isChequeMethod(method)) deliv.lastChequeNumber.trim() else ""
                val chequePerson = if (PaymentChannels.isChequeMethod(method)) {
                    deliv.lastChequePersonName.trim().ifBlank { deliv.lastCollectedBy.trim() }
                } else ""
                entries.add(
                    CollectionActivityEntry(
                        orderId = "",
                        customerName = deliv.customerName,
                        paidDate = pDate,
                        amount = effectivePaid,
                        paymentMethod = method,
                        collectedBy = deliv.lastCollectedBy.trim().ifBlank { chequePerson },
                        chequeNumber = chequeNum,
                        chequePersonName = chequePerson
                    )
                )
            } else {
                var historySum = 0.0
                deliv.paymentHistory.forEach { hist ->
                    val amt = hist.amount.coerceAtLeast(0.0)
                    if (amt > 0.009) {
                        historySum += amt
                        val pDate = DateKeyUtils.normalizeDateKey(hist.paidDate) ?: hist.paidDate
                        val method = hist.paymentMethod.ifBlank { "Cash" }
                        val chequeNum = hist.chequeNumber.trim().ifBlank {
                            if (PaymentChannels.isChequeMethod(method) && deliv.paymentHistory.size == 1) deliv.lastChequeNumber.trim() else ""
                        }
                        val chequePerson = hist.chequePersonName.trim().ifBlank {
                            if (PaymentChannels.isChequeMethod(method)) {
                                hist.collectedBy.trim().ifBlank { deliv.lastChequePersonName.trim() }
                            } else ""
                        }
                        entries.add(
                            CollectionActivityEntry(
                                orderId = "",
                                customerName = deliv.customerName,
                                paidDate = pDate,
                                amount = amt,
                                paymentMethod = method,
                                collectedBy = hist.collectedBy.trim().ifBlank { chequePerson },
                                chequeNumber = chequeNum,
                                chequePersonName = chequePerson
                            )
                        )
                    }
                }
                val unrecordedDelta = (effectivePaid - historySum).coerceAtLeast(0.0)
                if (unrecordedDelta > 0.009) {
                    val rawDate = deliv.lastPaidDate.ifBlank { deliv.dateKey }
                    val pDate = DateKeyUtils.normalizeDateKey(rawDate) ?: rawDate
                    val method = deliv.lastPaymentMethod.ifBlank { "Cash" }
                    val chequeNum = if (PaymentChannels.isChequeMethod(method)) deliv.lastChequeNumber.trim() else ""
                    val chequePerson = if (PaymentChannels.isChequeMethod(method)) {
                        deliv.lastChequePersonName.trim().ifBlank { deliv.lastCollectedBy.trim() }
                    } else ""
                    entries.add(
                        CollectionActivityEntry(
                            orderId = "",
                            customerName = deliv.customerName,
                            paidDate = pDate,
                            amount = unrecordedDelta,
                            paymentMethod = method,
                            collectedBy = deliv.lastCollectedBy.trim().ifBlank { chequePerson },
                            chequeNumber = chequeNum,
                            chequePersonName = chequePerson
                        )
                    )
                }
            }
        }
        val recentCollections = entries
            .sortedWith(
                compareByDescending<CollectionActivityEntry> { it.paidDate }
                    .thenByDescending { it.amount }
            )
            .take(5)

        return CollectionMetricsSummary(
            totalCollected = totalCollected,
            todayCollected = todayCollected,
            selectedDateCollected = selectedDateCollected,
            monthCollected = monthCollected,
            monthPrefix = monthPrefix,
            totalDue = totalDue,
            totalBilled = totalBilled,
            collectionPercent = collectionPct,
            fullPaidOrdersCount = fullPaidCount,
            partialPaidOrdersCount = partialPaidCount,
            unpaidOrdersCount = unpaidCount,
            dueDeliveriesCount = dueDeliveriesCount,
            recentCollections = recentCollections
        )
    }

    fun deliveryCollectedOnDate(delivery: DeliveryRecord, targetDateKey: String): Double {
        val normalizedTarget = DateKeyUtils.normalizeDateKey(targetDateKey) ?: targetDateKey
        val effectivePaid = delivery.effectivePaidAmount
        if (effectivePaid <= 0.0) return 0.0
        if (delivery.paymentHistory.isEmpty()) {
            val rawDate = delivery.lastPaidDate.ifBlank { delivery.dateKey }
            val pDate = DateKeyUtils.normalizeDateKey(rawDate) ?: rawDate
            return if (pDate == normalizedTarget) effectivePaid else 0.0
        }
        val historyMatched = delivery.paymentHistory
            .filter {
                val pDate = DateKeyUtils.normalizeDateKey(it.paidDate) ?: it.paidDate
                pDate == normalizedTarget
            }
            .sumOf { it.amount.coerceAtLeast(0.0) }
        val historyTotal = delivery.paymentHistory.sumOf { it.amount.coerceAtLeast(0.0) }
        val unrecordedDelta = (effectivePaid - historyTotal).coerceAtLeast(0.0)
        val rawDate = delivery.lastPaidDate.ifBlank { delivery.dateKey }
        val fallbackDate = DateKeyUtils.normalizeDateKey(rawDate) ?: rawDate
        val deltaForDate = if (unrecordedDelta > 0.009 && fallbackDate == normalizedTarget) unrecordedDelta else 0.0
        return (historyMatched + deltaForDate).coerceAtMost(effectivePaid)
    }

    private fun deliveryCollectedInMonth(delivery: DeliveryRecord, yearMonthPrefix: String): Double {
        if (yearMonthPrefix.length < 7) return 0.0
        val effectivePaid = delivery.effectivePaidAmount
        if (effectivePaid <= 0.0) return 0.0
        if (delivery.paymentHistory.isEmpty()) {
            val rawDate = delivery.lastPaidDate.ifBlank { delivery.dateKey }
            val pDate = DateKeyUtils.normalizeDateKey(rawDate) ?: rawDate
            return if (pDate.startsWith(yearMonthPrefix)) effectivePaid else 0.0
        }
        val historyMatched = delivery.paymentHistory
            .filter {
                val pDate = DateKeyUtils.normalizeDateKey(it.paidDate) ?: it.paidDate
                pDate.startsWith(yearMonthPrefix)
            }
            .sumOf { it.amount.coerceAtLeast(0.0) }
        val historyTotal = delivery.paymentHistory.sumOf { it.amount.coerceAtLeast(0.0) }
        val unrecordedDelta = (effectivePaid - historyTotal).coerceAtLeast(0.0)
        val rawDate = delivery.lastPaidDate.ifBlank { delivery.dateKey }
        val fallbackDate = DateKeyUtils.normalizeDateKey(rawDate) ?: rawDate
        val deltaForMonth = if (unrecordedDelta > 0.009 && fallbackDate.startsWith(yearMonthPrefix)) unrecordedDelta else 0.0
        return (historyMatched + deltaForMonth).coerceAtMost(effectivePaid)
    }

    private fun collectedAmountInMonth(order: CustomerOrder, yearMonthPrefix: String): Double {
        if (order.orderStatus == OrderStatus.CANCELLED || yearMonthPrefix.length < 7) return 0.0
        val effectivePaid = order.effectivePaidAmount
        if (effectivePaid <= 0.0) return 0.0
        if (order.paymentHistory.isEmpty()) {
            val rawDate = order.lastPaidDate.ifBlank { order.dateKey }
            val fallbackDate = DateKeyUtils.normalizeDateKey(rawDate) ?: rawDate
            return if (fallbackDate.startsWith(yearMonthPrefix)) effectivePaid else 0.0
        }
        val historyMatched = order.paymentHistory
            .filter {
                val pDate = DateKeyUtils.normalizeDateKey(it.paidDate) ?: it.paidDate
                pDate.startsWith(yearMonthPrefix)
            }
            .sumOf { it.amount.coerceAtLeast(0.0) }
        val historyTotal = order.paymentHistory.sumOf { it.amount.coerceAtLeast(0.0) }
        val unrecordedDelta = (effectivePaid - historyTotal).coerceAtLeast(0.0)
        val rawDate = order.lastPaidDate.ifBlank { order.dateKey }
        val fallbackDate = DateKeyUtils.normalizeDateKey(rawDate) ?: rawDate
        val deltaForMonth = if (unrecordedDelta > 0.009 && fallbackDate.startsWith(yearMonthPrefix)) unrecordedDelta else 0.0
        return (historyMatched + deltaForMonth).coerceAtMost(effectivePaid)
    }
}

enum class ExpenseCategory(val label: String) {
    RAW_MATERIAL("Raw Material"),
    SALARY_LABOR("Salary / Labor"),
    RENT_UTILITY("Rent & Utility"),
    PACKAGING("Packaging"),
    TRANSPORT("Transport"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String): ExpenseCategory {
            val clean = raw.trim()
            return entries.firstOrNull {
                it.label.equals(clean, ignoreCase = true) || it.name.equals(clean, ignoreCase = true)
            } ?: OTHER
        }
    }
}

@Keep
@IgnoreExtraProperties
data class DailyExpense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = DateKeyUtils.todayKey(),
    val category: String = ExpenseCategory.OTHER.label,
    val title: String = "",
    val amount: Double = 0.0,
    val paymentMethod: String = "Cash",
    val chequeNumber: String = "",
    val chequePersonName: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProfitSettings(
    @DocumentId val id: String = "profitConfig",
    val userId: String = "",
    val defaultSellProfitPercent: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class ProfitSource(val label: String) {
    NONE("Not Set"),
    LINE_COST("Item Cost"),
    ORDER_COST("Order Cost"),
    LINE_PERCENT("Item Line %"),
    ORDER_PERCENT("Order %"),
    CUSTOMER_PERCENT("Customer %"),
    ITEM_CATALOG_PERCENT("Catalog %"),
    GLOBAL_PERCENT("Global Sell %"),
    MIXED("Mixed Cost + %")
}

data class LineProfitResolution(
    val revenueExclTax: Double = 0.0,
    val explicitCostAmount: Double = 0.0,
    val impliedCostAmount: Double = 0.0,
    val effectiveCostAmount: Double = 0.0,
    val grossProfitAmount: Double = 0.0,
    val appliedProfitPercent: Double = 0.0,
    val source: ProfitSource = ProfitSource.NONE
)

data class OrderProfitResolution(
    val orderId: String = "",
    val revenueExclTax: Double = 0.0,
    val explicitCostAmount: Double = 0.0,
    val impliedCostAmount: Double = 0.0,
    val effectiveCostAmount: Double = 0.0,
    val grossProfitAmount: Double = 0.0,
    val effectiveProfitPercent: Double = 0.0,
    val costBasedGrossProfit: Double = 0.0,
    val percentBasedGrossProfit: Double = 0.0,
    val resolvedFromCostCount: Int = 0,
    val resolvedFromPercentCount: Int = 0,
    val primarySource: ProfitSource = ProfitSource.NONE,
    val lines: List<LineProfitResolution> = emptyList()
) {
    val hasProfitBasis: Boolean
        get() = resolvedFromCostCount > 0 ||
            resolvedFromPercentCount > 0 ||
            explicitCostAmount > 0.009 ||
            percentBasedGrossProfit > 0.009
}

object OrderProfitResolver {

    class LookupIndex(
        allCustomers: List<CustomerProfile> = emptyList(),
        savedItems: List<SavedItem> = emptyList(),
        regularPrices: List<RegularPriceItem> = emptyList(),
        customerItemPresets: List<CustomerItemPreset> = emptyList(),
        val profitSettings: ProfitSettings = ProfitSettings()
    ) {
        private val customersById = allCustomers
            .filter { it.id.isNotBlank() }
            .associateBy { it.id }

        private val customersByKey = buildMap<String, CustomerProfile> {
            allCustomers.forEach { customer ->
                val key = CustomerIdentityUtils.normalizeKey(customer.name, customer.phone)
                if (key.isNotBlank()) {
                    val existing = this[key]
                    if (existing == null || (existing.defaultProfitPercent <= 0.0 && customer.defaultProfitPercent > 0.0)) {
                        put(key, customer)
                    }
                }
            }
        }

        private val presetsByExactKey = linkedMapOf<String, Double>()
        private val presetsByCustItem = linkedMapOf<String, Double>()

        private val regByExactKey = linkedMapOf<String, Double>()
        private val regByBrandItem = linkedMapOf<String, Double>()
        private val regByItem = linkedMapOf<String, Double>()

        private val savedByExactKey = linkedMapOf<String, Double>()
        private val savedByItem = linkedMapOf<String, Double>()

        init {
            customerItemPresets.forEach { preset ->
                val pct = preset.profitPercent.coerceIn(0.0, 100.0)
                if (pct > 0.0) {
                    val cKey = preset.customerKey.trim().ifBlank {
                        CustomerIdentityUtils.normalizeKey(preset.customerName, "")
                    }
                    val itemLower = ItemCatalogUtils.normalizeItemName(preset.itemName).lowercase()
                    val normSize = ItemCatalogUtils.normalizeItemSize(preset.itemSize).lowercase()
                    val normBrand = ItemCatalogUtils.normalizeBrandType(preset.brandType).lowercase()
                    if (cKey.isNotBlank() && itemLower.isNotBlank()) {
                        presetsByExactKey.putIfAbsent("$cKey||$itemLower||$normSize||$normBrand", pct)
                        presetsByCustItem.putIfAbsent("$cKey||$itemLower", pct)
                    }
                }
            }

            regularPrices.forEach { reg ->
                val pct = reg.profitPercent.coerceIn(0.0, 100.0)
                if (pct > 0.0) {
                    val itemLower = ItemCatalogUtils.normalizeItemName(reg.itemName).lowercase()
                    val normSize = ItemCatalogUtils.normalizeItemSize(reg.itemSize).lowercase()
                    val normBrand = ItemCatalogUtils.normalizeBrandType(reg.brandType).lowercase()
                    if (itemLower.isNotBlank()) {
                        regByExactKey.putIfAbsent("$normBrand||$itemLower||$normSize", pct)
                        regByBrandItem.putIfAbsent("$normBrand||$itemLower", pct)
                        regByItem.putIfAbsent(itemLower, pct)
                    }
                }
            }

            savedItems.forEach { saved ->
                val pct = saved.defaultProfitPercent.coerceIn(0.0, 100.0)
                if (pct > 0.0) {
                    val itemLower = ItemCatalogUtils.normalizeItemName(saved.name).lowercase()
                    val normSize = ItemCatalogUtils.normalizeItemSize(saved.defaultSize).lowercase()
                    val normBrand = ItemCatalogUtils.normalizeBrandType(saved.defaultBrandType).lowercase()
                    if (itemLower.isNotBlank()) {
                        savedByExactKey.putIfAbsent("$normBrand||$itemLower||$normSize", pct)
                        savedByItem.putIfAbsent(itemLower, pct)
                    }
                }
            }
        }

        fun resolveCustomerProfitPercent(customerId: String, customerName: String, customerPhone: String): Double {
            val byId = customerId.trim().takeIf { it.isNotBlank() }?.let { customersById[it] }
            if (byId != null && byId.defaultProfitPercent > 0.0) {
                return byId.defaultProfitPercent.coerceIn(0.0, 100.0)
            }
            val custKey = CustomerIdentityUtils.normalizeKey(customerName, customerPhone)
            val byKey = custKey.takeIf { it.isNotBlank() }?.let { customersByKey[it] }
            if (byKey != null && byKey.defaultProfitPercent > 0.0) {
                return byKey.defaultProfitPercent.coerceIn(0.0, 100.0)
            }
            if (customerPhone.isNotBlank()) {
                val byNameOnly = CustomerIdentityUtils.normalizeKey(customerName, "")
                    .takeIf { it.isNotBlank() }
                    ?.let { customersByKey[it] }
                if (byNameOnly != null && byNameOnly.defaultProfitPercent > 0.0) {
                    return byNameOnly.defaultProfitPercent.coerceIn(0.0, 100.0)
                }
            }
            return 0.0
        }

        fun resolveCatalogItemProfitPercent(
            customerName: String,
            customerPhone: String,
            line: OrderLineItem
        ): Double {
            val itemLower = ItemCatalogUtils.normalizeItemName(line.itemName).lowercase()
            if (itemLower.isBlank()) return 0.0
            val normSize = ItemCatalogUtils.normalizeItemSize(line.itemSize).lowercase()
            val normBrand = ItemCatalogUtils.normalizeBrandType(line.brandType).lowercase()
            val custKey = CustomerIdentityUtils.normalizeKey(customerName, customerPhone)
            val nameOnlyKey = CustomerIdentityUtils.normalizeKey(customerName, "")

            if (custKey.isNotBlank()) {
                presetsByExactKey["$custKey||$itemLower||$normSize||$normBrand"]?.let { return it }
                presetsByCustItem["$custKey||$itemLower"]?.let { return it }
            }
            if (nameOnlyKey.isNotBlank() && nameOnlyKey != custKey) {
                presetsByExactKey["$nameOnlyKey||$itemLower||$normSize||$normBrand"]?.let { return it }
                presetsByCustItem["$nameOnlyKey||$itemLower"]?.let { return it }
            }

            regByExactKey["$normBrand||$itemLower||$normSize"]?.let { return it }
            if (normBrand.isNotBlank()) {
                regByBrandItem["$normBrand||$itemLower"]?.let { return it }
            }
            regByItem[itemLower]?.let { return it }

            savedByExactKey["$normBrand||$itemLower||$normSize"]?.let { return it }
            savedByItem[itemLower]?.let { return it }

            return 0.0
        }

        val globalDefaultPercent: Double
            get() = profitSettings.defaultSellProfitPercent.coerceIn(0.0, 100.0)
    }

    fun resolveOrder(
        order: CustomerOrder,
        allCustomers: List<CustomerProfile> = emptyList(),
        savedItems: List<SavedItem> = emptyList(),
        regularPrices: List<RegularPriceItem> = emptyList(),
        customerItemPresets: List<CustomerItemPreset> = emptyList(),
        profitSettings: ProfitSettings = ProfitSettings()
    ): OrderProfitResolution {
        val index = LookupIndex(
            allCustomers = allCustomers,
            savedItems = savedItems,
            regularPrices = regularPrices,
            customerItemPresets = customerItemPresets,
            profitSettings = profitSettings
        )
        return resolveOrderWithIndex(order, index)
    }

    fun resolveOrderWithIndex(
        order: CustomerOrder,
        index: LookupIndex
    ): OrderProfitResolution {
        val orderRev = order.effectiveSubtotalAmount.coerceAtLeast(0.0)
        val items = order.effectiveItems
        if (items.isEmpty()) {
            val orderPct = order.profitPercent.coerceIn(0.0, 100.0)
            val custPct = index.resolveCustomerProfitPercent(order.customerId, order.customerName, order.customerPhone)
            val globalPct = index.globalDefaultPercent
            val legacyCost = order.totalCostAmount.coerceAtLeast(0.0)
            val singleRes = resolveSingleLine(
                line = OrderLineItem(itemName = order.itemName, quantity = order.quantity, unit = order.unit, unitPrice = order.unitPrice, lineTotal = orderRev),
                lineRev = orderRev,
                legacyOrderCostShare = legacyCost,
                orderProfitPercent = orderPct,
                customerProfitPercent = custPct,
                catalogProfitPercent = 0.0,
                globalProfitPercent = globalPct
            )
            return OrderProfitResolution(
                orderId = order.id,
                revenueExclTax = orderRev,
                explicitCostAmount = singleRes.explicitCostAmount,
                impliedCostAmount = singleRes.impliedCostAmount,
                effectiveCostAmount = singleRes.effectiveCostAmount,
                grossProfitAmount = singleRes.grossProfitAmount,
                effectiveProfitPercent = singleRes.appliedProfitPercent,
                costBasedGrossProfit = if (singleRes.source == ProfitSource.LINE_COST || singleRes.source == ProfitSource.ORDER_COST) singleRes.grossProfitAmount else 0.0,
                percentBasedGrossProfit = if (singleRes.source != ProfitSource.NONE && singleRes.source != ProfitSource.LINE_COST && singleRes.source != ProfitSource.ORDER_COST) singleRes.grossProfitAmount else 0.0,
                resolvedFromCostCount = if (singleRes.source == ProfitSource.LINE_COST || singleRes.source == ProfitSource.ORDER_COST) 1 else 0,
                resolvedFromPercentCount = if (singleRes.source != ProfitSource.NONE && singleRes.source != ProfitSource.LINE_COST && singleRes.source != ProfitSource.ORDER_COST) 1 else 0,
                primarySource = singleRes.source,
                lines = listOf(singleRes)
            )
        }

        val lineSum = items.sumOf {
            if (it.gift) 0.0 else if (it.lineTotal > 0.0) it.lineTotal else (it.quantity.coerceAtLeast(0.0) * it.unitPrice.coerceAtLeast(0.0))
        }
        val anyLineHasCost = items.any { it.costPrice > 0.0 }
        val legacyOrderLevelCost = if (!anyLineHasCost && order.totalCostAmount > 0.0) {
            order.totalCostAmount.coerceAtLeast(0.0)
        } else {
            0.0
        }
        val orderPct = order.profitPercent.coerceIn(0.0, 100.0)
        val custPct = index.resolveCustomerProfitPercent(order.customerId, order.customerName, order.customerPhone)
        val globalPct = index.globalDefaultPercent
        val nonGiftCount = items.count { !it.gift }.coerceAtLeast(1)

        val resolvedLines = items.map { line ->
            val rawLineAmt = if (line.gift) {
                0.0
            } else if (line.lineTotal > 0.0) {
                line.lineTotal.coerceAtLeast(0.0)
            } else {
                (line.quantity.coerceAtLeast(0.0) * line.unitPrice.coerceAtLeast(0.0)).coerceAtLeast(0.0)
            }
            val revRatio = when {
                line.gift -> 0.0
                lineSum > 0.0 -> (rawLineAmt / lineSum).coerceIn(0.0, 1.0)
                else -> 1.0 / nonGiftCount
            }
            val costRatio = if (lineSum > 0.0) {
                if (line.gift) 0.0 else (rawLineAmt / lineSum).coerceIn(0.0, 1.0)
            } else {
                1.0 / items.size.coerceAtLeast(1)
            }
            val lineRev = if (line.gift) 0.0 else if (orderRev > 0.0) orderRev * revRatio else rawLineAmt
            val legacyCostShare = legacyOrderLevelCost * costRatio
            val catalogPct = index.resolveCatalogItemProfitPercent(
                customerName = order.customerName,
                customerPhone = order.customerPhone,
                line = line
            )
            resolveSingleLine(
                line = line,
                lineRev = lineRev,
                legacyOrderCostShare = legacyCostShare,
                orderProfitPercent = orderPct,
                customerProfitPercent = custPct,
                catalogProfitPercent = catalogPct,
                globalProfitPercent = globalPct
            )
        }

        val explicitCost = resolvedLines.sumOf { it.explicitCostAmount }
        val impliedCost = resolvedLines.sumOf { it.impliedCostAmount }
        val effectiveCost = explicitCost + impliedCost
        val grossProfit = resolvedLines.sumOf { it.grossProfitAmount }
        val costBasedProfit = resolvedLines
            .filter { it.source == ProfitSource.LINE_COST || it.source == ProfitSource.ORDER_COST }
            .sumOf { it.grossProfitAmount }
        val percentBasedProfit = resolvedLines
            .filter {
                it.source != ProfitSource.NONE &&
                    it.source != ProfitSource.LINE_COST &&
                    it.source != ProfitSource.ORDER_COST
            }
            .sumOf { it.grossProfitAmount }
        val costCount = resolvedLines.count { it.source == ProfitSource.LINE_COST || it.source == ProfitSource.ORDER_COST }
        val pctCount = resolvedLines.count {
            it.source != ProfitSource.NONE &&
                it.source != ProfitSource.LINE_COST &&
                it.source != ProfitSource.ORDER_COST
        }
        val activeSources = resolvedLines.map { it.source }.filter { it != ProfitSource.NONE }.distinct()
        val primarySource = when {
            activeSources.isEmpty() -> ProfitSource.NONE
            activeSources.size == 1 -> activeSources.first()
            else -> ProfitSource.MIXED
        }
        val effectivePct = if (orderRev > 0.0) ((grossProfit / orderRev) * 100.0) else 0.0

        return OrderProfitResolution(
            orderId = order.id,
            revenueExclTax = orderRev,
            explicitCostAmount = explicitCost,
            impliedCostAmount = impliedCost,
            effectiveCostAmount = effectiveCost,
            grossProfitAmount = grossProfit,
            effectiveProfitPercent = effectivePct,
            costBasedGrossProfit = costBasedProfit,
            percentBasedGrossProfit = percentBasedProfit,
            resolvedFromCostCount = costCount,
            resolvedFromPercentCount = pctCount,
            primarySource = primarySource,
            lines = resolvedLines
        )
    }

    fun resolveDeliveryWithIndex(
        delivery: DeliveryRecord,
        linkedOrder: CustomerOrder?,
        index: LookupIndex
    ): OrderProfitResolution {
        val delivGross = delivery.effectiveDeliveryAmount.coerceAtLeast(0.0)
        val allDeliveryItemsGift = delivery.items.isNotEmpty() && delivery.items.all { it.gift }

        val delivRev: Double = when {
            allDeliveryItemsGift || delivGross <= 0.0 -> 0.0
            linkedOrder != null && linkedOrder.hasVatOrTax && linkedOrder.totalAmount > 0.0 -> {
                val orderSub = linkedOrder.effectiveSubtotalAmount.coerceAtLeast(0.0)
                val delivLineSum = delivery.items
                    .filter { !it.gift }
                    .sumOf { it.qty.coerceAtLeast(0.0) * it.unitPrice.coerceAtLeast(0.0) }
                if (delivLineSum > 0.0 && kotlin.math.abs(delivGross - delivLineSum) <= 0.5) {
                    delivGross
                } else if (delivery.items.isEmpty() && orderSub > 0.0 && kotlin.math.abs(delivGross - orderSub) <= 0.5) {
                    delivGross
                } else {
                    delivGross * (orderSub / linkedOrder.totalAmount).coerceIn(0.0, 1.0)
                }
            }
            else -> delivGross
        }

        val custName = delivery.customerName.ifBlank { linkedOrder?.customerName.orEmpty() }
        val custPhone = delivery.customerPhone.ifBlank { linkedOrder?.customerPhone.orEmpty() }
        val custPct = index.resolveCustomerProfitPercent(linkedOrder?.customerId.orEmpty(), custName, custPhone)
        val globalPct = index.globalDefaultPercent
        val orderPct = linkedOrder?.profitPercent?.coerceIn(0.0, 100.0) ?: 0.0

        val dItems = delivery.items
        if (dItems.isEmpty()) {
            if (linkedOrder != null) {
                val orderRes = resolveOrderWithIndex(linkedOrder, index)
                val scale = when {
                    linkedOrder.effectiveSubtotalAmount > 0.0 ->
                        (delivRev / linkedOrder.effectiveSubtotalAmount).coerceAtLeast(0.0)
                    linkedOrder.totalAmount > 0.0 ->
                        (delivGross / linkedOrder.totalAmount).coerceAtLeast(0.0)
                    else -> 0.0
                }
                if (delivRev <= 0.0 && scale <= 0.0) {
                    return OrderProfitResolution(orderId = delivery.id)
                }
                val scaledRev = delivRev
                val scaledExplicit = orderRes.explicitCostAmount * scale
                val scaledImplied = orderRes.impliedCostAmount * scale
                val scaledGross = orderRes.grossProfitAmount * scale
                val scaledCostGross = orderRes.costBasedGrossProfit * scale
                val scaledPctGross = orderRes.percentBasedGrossProfit * scale
                return OrderProfitResolution(
                    orderId = delivery.id,
                    revenueExclTax = scaledRev,
                    explicitCostAmount = scaledExplicit,
                    impliedCostAmount = scaledImplied,
                    effectiveCostAmount = scaledExplicit + scaledImplied,
                    grossProfitAmount = scaledGross,
                    effectiveProfitPercent = if (scaledRev > 0.0) (scaledGross / scaledRev) * 100.0 else 0.0,
                    costBasedGrossProfit = scaledCostGross,
                    percentBasedGrossProfit = scaledPctGross,
                    resolvedFromCostCount = if (scale > 0.0) orderRes.resolvedFromCostCount else 0,
                    resolvedFromPercentCount = if (scale > 0.0) orderRes.resolvedFromPercentCount else 0,
                    primarySource = orderRes.primarySource,
                    lines = emptyList()
                )
            }

            if (delivRev <= 0.0) {
                return OrderProfitResolution(orderId = delivery.id)
            }
            val syntheticLine = OrderLineItem(
                itemName = delivery.itemsSummary,
                quantity = delivery.totalDispatchedQty.coerceAtLeast(1.0),
                unit = "pcs",
                unitPrice = if (delivery.totalDispatchedQty > 0.0) delivRev / delivery.totalDispatchedQty else delivRev,
                lineTotal = delivRev
            )
            val catalogPct = index.resolveCatalogItemProfitPercent(custName, custPhone, syntheticLine)
            val singleRes = resolveSingleLine(
                line = syntheticLine,
                lineRev = delivRev,
                legacyOrderCostShare = 0.0,
                orderProfitPercent = 0.0,
                customerProfitPercent = custPct,
                catalogProfitPercent = catalogPct,
                globalProfitPercent = globalPct
            )
            val isCostSource = singleRes.source == ProfitSource.LINE_COST || singleRes.source == ProfitSource.ORDER_COST
            val isPctSource = singleRes.source != ProfitSource.NONE && !isCostSource
            return OrderProfitResolution(
                orderId = delivery.id,
                revenueExclTax = delivRev,
                explicitCostAmount = singleRes.explicitCostAmount,
                impliedCostAmount = singleRes.impliedCostAmount,
                effectiveCostAmount = singleRes.effectiveCostAmount,
                grossProfitAmount = singleRes.grossProfitAmount,
                effectiveProfitPercent = singleRes.appliedProfitPercent,
                costBasedGrossProfit = if (isCostSource) singleRes.grossProfitAmount else 0.0,
                percentBasedGrossProfit = if (isPctSource) singleRes.grossProfitAmount else 0.0,
                resolvedFromCostCount = if (isCostSource) 1 else 0,
                resolvedFromPercentCount = if (isPctSource) 1 else 0,
                primarySource = singleRes.source,
                lines = listOf(singleRes)
            )
        }

        val orderItems = linkedOrder?.effectiveItems.orEmpty()
        fun findMatchingOrderLine(dLine: DeliveryLineItem): OrderLineItem? {
            val dName = ItemCatalogUtils.normalizeItemName(dLine.itemName).lowercase()
            if (dName.isBlank()) return null
            val dUnit = dLine.unit.trim().lowercase()
            val dSize = ItemCatalogUtils.normalizeItemSize(dLine.itemSize).lowercase()
            val sameName = orderItems.filter {
                ItemCatalogUtils.normalizeItemName(it.itemName).lowercase() == dName
            }
            if (sameName.isEmpty()) return null
            if (sameName.size == 1) return sameName.first()
            return sameName.firstOrNull {
                (dSize.isBlank() || ItemCatalogUtils.normalizeItemSize(it.itemSize).lowercase() == dSize) &&
                    (dUnit.isBlank() || it.unit.trim().lowercase() == dUnit)
            } ?: sameName.firstOrNull {
                kotlin.math.abs(it.unitPrice - dLine.unitPrice) < 0.01
            } ?: sameName.first()
        }

        val matchedPairs = dItems.map { dLine ->
            val m = findMatchingOrderLine(dLine)
            val qty = dLine.qty.coerceAtLeast(0.0)
            val effUnitPrice = when {
                dLine.gift -> 0.0
                dLine.unitPrice > 0.0 -> dLine.unitPrice
                m != null && m.unitPrice > 0.0 -> m.unitPrice
                else -> 0.0
            }
            val rawAmt = if (dLine.gift) 0.0 else (qty * effUnitPrice).coerceAtLeast(0.0)
            Triple(dLine, m, rawAmt)
        }
        val billableSum = matchedPairs.sumOf { it.third }
        val nonGiftCount = dItems.count { !it.gift }.coerceAtLeast(1)

        val anyOrderLineHasCost = orderItems.any { it.costPrice > 0.0 }
        val legacyDelivCostTotal = if (
            linkedOrder != null &&
            !anyOrderLineHasCost &&
            linkedOrder.totalCostAmount > 0.0 &&
            linkedOrder.effectiveSubtotalAmount > 0.0
        ) {
            (delivRev / linkedOrder.effectiveSubtotalAmount).coerceAtLeast(0.0) * linkedOrder.totalCostAmount.coerceAtLeast(0.0)
        } else {
            0.0
        }

        val resolvedLines = matchedPairs.map { (dLine, mOrderLine, rawAmt) ->
            val revRatio = when {
                dLine.gift -> 0.0
                billableSum > 0.0 -> (rawAmt / billableSum).coerceIn(0.0, 1.0)
                else -> 1.0 / nonGiftCount
            }
            val costRatio = if (billableSum > 0.0) {
                if (dLine.gift) 0.0 else (rawAmt / billableSum).coerceIn(0.0, 1.0)
            } else {
                1.0 / dItems.size.coerceAtLeast(1)
            }
            val lineRev = if (dLine.gift) 0.0 else delivRev * revRatio
            val legacyCostShare = legacyDelivCostTotal * costRatio
            val effUnitPrice = when {
                dLine.gift -> 0.0
                dLine.unitPrice > 0.0 -> dLine.unitPrice
                mOrderLine != null && mOrderLine.unitPrice > 0.0 -> mOrderLine.unitPrice
                else -> 0.0
            }
            val syntheticLine = OrderLineItem(
                itemName = dLine.itemName,
                itemSize = dLine.itemSize.ifBlank { mOrderLine?.itemSize.orEmpty() },
                brandType = dLine.brandType.ifBlank { mOrderLine?.brandType ?: ItemCatalogUtils.BRANDED },
                quantity = dLine.qty.coerceAtLeast(0.0),
                unit = dLine.unit,
                unitPrice = effUnitPrice,
                lineTotal = lineRev,
                costPrice = mOrderLine?.costPrice ?: 0.0,
                profitPercent = mOrderLine?.profitPercent ?: 0.0,
                gift = dLine.gift
            )
            val catalogPct = index.resolveCatalogItemProfitPercent(
                customerName = custName,
                customerPhone = custPhone,
                line = syntheticLine
            )
            resolveSingleLine(
                line = syntheticLine,
                lineRev = lineRev,
                legacyOrderCostShare = legacyCostShare,
                orderProfitPercent = orderPct,
                customerProfitPercent = custPct,
                catalogProfitPercent = catalogPct,
                globalProfitPercent = globalPct
            )
        }

        val explicitCost = resolvedLines.sumOf { it.explicitCostAmount }
        val impliedCost = resolvedLines.sumOf { it.impliedCostAmount }
        val effectiveCost = explicitCost + impliedCost
        val grossProfit = resolvedLines.sumOf { it.grossProfitAmount }
        val costBasedProfit = resolvedLines
            .filter { it.source == ProfitSource.LINE_COST || it.source == ProfitSource.ORDER_COST }
            .sumOf { it.grossProfitAmount }
        val percentBasedProfit = resolvedLines
            .filter {
                it.source != ProfitSource.NONE &&
                    it.source != ProfitSource.LINE_COST &&
                    it.source != ProfitSource.ORDER_COST
            }
            .sumOf { it.grossProfitAmount }
        val costCount = resolvedLines.count { it.source == ProfitSource.LINE_COST || it.source == ProfitSource.ORDER_COST }
        val pctCount = resolvedLines.count {
            it.source != ProfitSource.NONE &&
                it.source != ProfitSource.LINE_COST &&
                it.source != ProfitSource.ORDER_COST
        }
        val activeSources = resolvedLines.map { it.source }.filter { it != ProfitSource.NONE }.distinct()
        val primarySource = when {
            activeSources.isEmpty() -> ProfitSource.NONE
            activeSources.size == 1 -> activeSources.first()
            else -> ProfitSource.MIXED
        }
        val effectivePct = if (delivRev > 0.0) ((grossProfit / delivRev) * 100.0) else 0.0

        return OrderProfitResolution(
            orderId = delivery.id,
            revenueExclTax = delivRev,
            explicitCostAmount = explicitCost,
            impliedCostAmount = impliedCost,
            effectiveCostAmount = effectiveCost,
            grossProfitAmount = grossProfit,
            effectiveProfitPercent = effectivePct,
            costBasedGrossProfit = costBasedProfit,
            percentBasedGrossProfit = percentBasedProfit,
            resolvedFromCostCount = costCount,
            resolvedFromPercentCount = pctCount,
            primarySource = primarySource,
            lines = resolvedLines
        )
    }

    private fun resolveSingleLine(
        line: OrderLineItem,
        lineRev: Double,
        legacyOrderCostShare: Double,
        orderProfitPercent: Double,
        customerProfitPercent: Double,
        catalogProfitPercent: Double,
        globalProfitPercent: Double
    ): LineProfitResolution {
        if (line.gift) {
            val giftCost = if (line.costPrice > 0.0) {
                line.costTotal.coerceAtLeast(0.0)
            } else {
                legacyOrderCostShare.coerceAtLeast(0.0)
            }
            val source = when {
                line.costPrice > 0.0 -> ProfitSource.LINE_COST
                legacyOrderCostShare > 0.0 -> ProfitSource.ORDER_COST
                else -> ProfitSource.NONE
            }
            return LineProfitResolution(
                revenueExclTax = 0.0,
                explicitCostAmount = giftCost,
                impliedCostAmount = 0.0,
                effectiveCostAmount = giftCost,
                grossProfitAmount = -giftCost,
                appliedProfitPercent = 0.0,
                source = source
            )
        }
        val cleanLinePct = line.profitPercent.coerceIn(0.0, 100.0)
        if (cleanLinePct > 0.0) {
            val gross = lineRev * (cleanLinePct / 100.0)
            val implied = (lineRev - gross).coerceAtLeast(0.0)
            return LineProfitResolution(
                revenueExclTax = lineRev,
                explicitCostAmount = 0.0,
                impliedCostAmount = implied,
                effectiveCostAmount = implied,
                grossProfitAmount = gross,
                appliedProfitPercent = cleanLinePct,
                source = ProfitSource.LINE_PERCENT
            )
        }
        if (line.costPrice > 0.0) {
            val cost = line.costTotal.coerceAtLeast(0.0)
            val gross = lineRev - cost
            val effPct = if (lineRev > 0.0) ((gross / lineRev) * 100.0) else 0.0
            return LineProfitResolution(
                revenueExclTax = lineRev,
                explicitCostAmount = cost,
                impliedCostAmount = 0.0,
                effectiveCostAmount = cost,
                grossProfitAmount = gross,
                appliedProfitPercent = effPct,
                source = ProfitSource.LINE_COST
            )
        }
        if (orderProfitPercent > 0.0) {
            val gross = lineRev * (orderProfitPercent / 100.0)
            val implied = (lineRev - gross).coerceAtLeast(0.0)
            return LineProfitResolution(
                revenueExclTax = lineRev,
                explicitCostAmount = 0.0,
                impliedCostAmount = implied,
                effectiveCostAmount = implied,
                grossProfitAmount = gross,
                appliedProfitPercent = orderProfitPercent,
                source = ProfitSource.ORDER_PERCENT
            )
        }
        if (legacyOrderCostShare > 0.0) {
            val gross = lineRev - legacyOrderCostShare
            val effPct = if (lineRev > 0.0) ((gross / lineRev) * 100.0) else 0.0
            return LineProfitResolution(
                revenueExclTax = lineRev,
                explicitCostAmount = legacyOrderCostShare,
                impliedCostAmount = 0.0,
                effectiveCostAmount = legacyOrderCostShare,
                grossProfitAmount = gross,
                appliedProfitPercent = effPct,
                source = ProfitSource.ORDER_COST
            )
        }
        val fallbackPctAndSource: Pair<Double, ProfitSource> = when {
            customerProfitPercent > 0.0 -> customerProfitPercent to ProfitSource.CUSTOMER_PERCENT
            catalogProfitPercent > 0.0 -> catalogProfitPercent to ProfitSource.ITEM_CATALOG_PERCENT
            globalProfitPercent > 0.0 -> globalProfitPercent to ProfitSource.GLOBAL_PERCENT
            else -> 0.0 to ProfitSource.NONE
        }
        val (pct, source) = fallbackPctAndSource
        if (pct > 0.0) {
            val gross = lineRev * (pct / 100.0)
            val implied = (lineRev - gross).coerceAtLeast(0.0)
            return LineProfitResolution(
                revenueExclTax = lineRev,
                explicitCostAmount = 0.0,
                impliedCostAmount = implied,
                effectiveCostAmount = implied,
                grossProfitAmount = gross,
                appliedProfitPercent = pct,
                source = source
            )
        }
        return LineProfitResolution(
            revenueExclTax = lineRev,
            explicitCostAmount = 0.0,
            impliedCostAmount = 0.0,
            effectiveCostAmount = 0.0,
            grossProfitAmount = 0.0,
            appliedProfitPercent = 0.0,
            source = ProfitSource.NONE
        )
    }
}

data class PeriodProfitStats(
    val revenueExclTax: Double = 0.0,
    val itemCost: Double = 0.0,
    val grossProfit: Double = 0.0,
    val ownCourierExpense: Double = 0.0,
    val dailyExpenses: Double = 0.0,
    val netProfit: Double = 0.0,
    val explicitItemCost: Double = itemCost,
    val costBasedGrossProfit: Double = 0.0,
    val percentBasedGrossProfit: Double = 0.0
) {
    val totalOperatingExpenses: Double
        get() = ownCourierExpense + dailyExpenses
}

data class ProfitMetricsSummary(
    val allTime: PeriodProfitStats = PeriodProfitStats(),
    val today: PeriodProfitStats = PeriodProfitStats(),
    val selectedDate: PeriodProfitStats = PeriodProfitStats(),
    val month: PeriodProfitStats = PeriodProfitStats(),
    val monthPrefix: String = "",
    val ordersCount: Int = 0,
    val ordersWithCostCount: Int = 0,
    val expensesCount: Int = 0,
    val grossMarginPercent: Int = 0,
    val recentExpenses: List<DailyExpense> = emptyList(),
    val globalDefaultProfitPercent: Double = 0.0,
    val ordersWithPercentProfitCount: Int = 0
)

object DashboardProfitCalculator {
    private fun computePeriod(
        deliveries: List<DeliveryRecord>,
        expenses: List<DailyExpense>,
        resolutionsByDeliveryId: Map<String, OrderProfitResolution>
    ): PeriodProfitStats {
        val resolvedList = deliveries.mapNotNull { resolutionsByDeliveryId[it.id] }
        val revenueExclTax = resolvedList.sumOf { it.revenueExclTax }
        val explicitCost = resolvedList.sumOf { it.explicitCostAmount }
        val costBasedGross = resolvedList.sumOf { it.costBasedGrossProfit }
        val percentBasedGross = resolvedList.sumOf { it.percentBasedGrossProfit }
        val grossProfit = resolvedList.sumOf { it.grossProfitAmount }
        val ownCourierExpense = deliveries.sumOf { it.companyCourierCharge.coerceAtLeast(0.0) }
        val dailyExpenses = expenses.sumOf { it.amount.coerceAtLeast(0.0) }
        val netProfit = grossProfit - ownCourierExpense - dailyExpenses
        return PeriodProfitStats(
            revenueExclTax = revenueExclTax,
            itemCost = explicitCost,
            grossProfit = grossProfit,
            ownCourierExpense = ownCourierExpense,
            dailyExpenses = dailyExpenses,
            netProfit = netProfit,
            explicitItemCost = explicitCost,
            costBasedGrossProfit = costBasedGross,
            percentBasedGrossProfit = percentBasedGross
        )
    }

    fun compute(
        allOrders: List<CustomerOrder>,
        allDeliveries: List<DeliveryRecord>,
        allExpenses: List<DailyExpense>,
        selectedDateKey: String,
        todayDateKey: String = DateKeyUtils.todayKey(),
        allCustomers: List<CustomerProfile> = emptyList(),
        savedItems: List<SavedItem> = emptyList(),
        regularPrices: List<RegularPriceItem> = emptyList(),
        customerItemPresets: List<CustomerItemPreset> = emptyList(),
        profitSettings: ProfitSettings = ProfitSettings()
    ): ProfitMetricsSummary {
        val activeOrders = allOrders.filter { it.orderStatus != OrderStatus.CANCELLED }
        val activeOrdersById = activeOrders.associateBy { it.id }
        val cancelledOrderIds = allOrders
            .filter { it.orderStatus == OrderStatus.CANCELLED }
            .map { it.id }
            .toSet()
        val activeDeliveries = allDeliveries.filter { it.orderId !in cancelledOrderIds }

        val lookupIndex = OrderProfitResolver.LookupIndex(
            allCustomers = allCustomers,
            savedItems = savedItems,
            regularPrices = regularPrices,
            customerItemPresets = customerItemPresets,
            profitSettings = profitSettings
        )
        val resolutionsByDeliveryId = activeDeliveries.associate { delivery ->
            val linkedOrder = activeOrdersById[delivery.orderId]
            delivery.id to OrderProfitResolver.resolveDeliveryWithIndex(delivery, linkedOrder, lookupIndex)
        }

        val normalizedToday = DateKeyUtils.normalizeDateKey(todayDateKey) ?: todayDateKey
        val normalizedSelected = DateKeyUtils.normalizeDateKey(selectedDateKey) ?: selectedDateKey
        val monthPrefix = normalizedSelected.take(7)

        fun normDate(raw: String): String = DateKeyUtils.normalizeDateKey(raw) ?: raw.trim()

        val allTimeStats = computePeriod(activeDeliveries, allExpenses, resolutionsByDeliveryId)
        val todayStats = computePeriod(
            deliveries = activeDeliveries.filter { normDate(it.dateKey) == normalizedToday },
            expenses = allExpenses.filter { normDate(it.dateKey) == normalizedToday },
            resolutionsByDeliveryId = resolutionsByDeliveryId
        )
        val selectedStats = computePeriod(
            deliveries = activeDeliveries.filter { normDate(it.dateKey) == normalizedSelected },
            expenses = allExpenses.filter { normDate(it.dateKey) == normalizedSelected },
            resolutionsByDeliveryId = resolutionsByDeliveryId
        )
        val monthStats = if (monthPrefix.length >= 7) {
            computePeriod(
                deliveries = activeDeliveries.filter { normDate(it.dateKey).startsWith(monthPrefix) },
                expenses = allExpenses.filter { normDate(it.dateKey).startsWith(monthPrefix) },
                resolutionsByDeliveryId = resolutionsByDeliveryId
            )
        } else {
            allTimeStats
        }

        val grossMarginPct = if (allTimeStats.revenueExclTax > 0.0) {
            ((allTimeStats.grossProfit / allTimeStats.revenueExclTax) * 100.0).toInt().coerceIn(-999, 100)
        } else 0

        val recentExpenses = allExpenses.sortedWith(
            compareByDescending<DailyExpense> { normDate(it.dateKey) }
                .thenByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                .thenByDescending { it.amount }
        ).take(5)

        val delivsWithCost = resolutionsByDeliveryId.values.count { it.resolvedFromCostCount > 0 }
        val delivsWithPct = resolutionsByDeliveryId.values.count { it.resolvedFromPercentCount > 0 }

        return ProfitMetricsSummary(
            allTime = allTimeStats,
            today = todayStats,
            selectedDate = selectedStats,
            month = monthStats,
            monthPrefix = monthPrefix,
            ordersCount = activeDeliveries.size,
            ordersWithCostCount = delivsWithCost,
            expensesCount = allExpenses.size,
            grossMarginPercent = grossMarginPct,
            recentExpenses = recentExpenses,
            globalDefaultProfitPercent = profitSettings.defaultSellProfitPercent.coerceIn(0.0, 100.0),
            ordersWithPercentProfitCount = delivsWithPct
        )
    }
}

enum class DashboardOrderRange(val label: String) {
    TODAY("Today"),
    MONTH("Month"),
    DATE_TO_DATE("Date to Date"),
    START_TO_TILL("Start to Till")
}

data class OrderPeriodSummary(
    val range: DashboardOrderRange = DashboardOrderRange.TODAY,
    val rangeLabel: String = "",
    val ordersCount: Int = 0,
    val totalOrderAmount: Double = 0.0,
    val subtotalExclVatAmount: Double = 0.0,
    val totalQuantity: Double = 0.0,
    val pendingOrdersCount: Int = 0,
    val inProdOrdersCount: Int = 0,
    val readyOrdersCount: Int = 0,
    val cancelledOrdersCount: Int = 0,
    val earliestDateKey: String = ""
)

object DashboardOrderSummaryCalculator {
    fun compute(
        allOrders: List<CustomerOrder>,
        range: DashboardOrderRange,
        todayDateKey: String = DateKeyUtils.todayKey(),
        customStartDateKey: String = todayDateKey,
        customEndDateKey: String = todayDateKey
    ): OrderPeriodSummary {
        val normalizedToday = DateKeyUtils.normalizeDateKey(todayDateKey) ?: todayDateKey
        val monthPrefix = normalizedToday.take(7)
        val normStartRaw = DateKeyUtils.normalizeDateKey(customStartDateKey) ?: normalizedToday
        val normEndRaw = DateKeyUtils.normalizeDateKey(customEndDateKey) ?: normalizedToday
        val (rangeStart, rangeEnd) = if (normStartRaw <= normEndRaw) {
            normStartRaw to normEndRaw
        } else {
            normEndRaw to normStartRaw
        }

        fun normOrderDate(raw: String): String = DateKeyUtils.normalizeDateKey(raw) ?: raw.trim()

        val allNonCancelled = allOrders.filter { it.orderStatus != OrderStatus.CANCELLED }
        val earliestDate = allNonCancelled
            .map { normOrderDate(it.dateKey) }
            .filter { it.length == 10 }
            .minOrNull()
            .orEmpty()

        val periodOrders = allOrders.filter { order ->
            val d = normOrderDate(order.dateKey)
            when (range) {
                DashboardOrderRange.TODAY -> d == normalizedToday
                DashboardOrderRange.MONTH -> d.startsWith(monthPrefix)
                DashboardOrderRange.DATE_TO_DATE -> d >= rangeStart && d <= rangeEnd
                DashboardOrderRange.START_TO_TILL -> d.isBlank() || d <= normalizedToday
            }
        }
        val activePeriodOrders = periodOrders.filter { it.orderStatus != OrderStatus.CANCELLED }
        val cancelledCount = periodOrders.count { it.orderStatus == OrderStatus.CANCELLED }

        val label = when (range) {
            DashboardOrderRange.TODAY -> DateKeyUtils.formatDisplay(normalizedToday)
            DashboardOrderRange.MONTH -> "Month ($monthPrefix)"
            DashboardOrderRange.DATE_TO_DATE -> "$rangeStart to $rangeEnd"
            DashboardOrderRange.START_TO_TILL -> if (earliestDate.isNotBlank()) {
                "$earliestDate to $normalizedToday"
            } else {
                "Up to $normalizedToday"
            }
        }

        return OrderPeriodSummary(
            range = range,
            rangeLabel = label,
            ordersCount = activePeriodOrders.size,
            totalOrderAmount = activePeriodOrders.sumOf { it.totalAmount.coerceAtLeast(0.0) },
            subtotalExclVatAmount = activePeriodOrders.sumOf { it.effectiveSubtotalAmount.coerceAtLeast(0.0) },
            totalQuantity = activePeriodOrders.sumOf { order ->
                val eff = order.effectiveItems
                if (eff.isNotEmpty()) {
                    eff.sumOf { it.quantity.coerceAtLeast(0.0) }
                } else {
                    order.quantity.coerceAtLeast(0.0)
                }
            },
            pendingOrdersCount = activePeriodOrders.count { it.orderStatus == OrderStatus.PENDING },
            inProdOrdersCount = activePeriodOrders.count { it.orderStatus == OrderStatus.IN_PRODUCTION },
            readyOrdersCount = activePeriodOrders.count { it.orderStatus == OrderStatus.READY },
            cancelledOrdersCount = cancelledCount,
            earliestDateKey = earliestDate
        )
    }
}

object DateKeyUtils {
    private const val PATTERN = "yyyy-MM-dd"

    private val localSdf = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat(PATTERN, Locale.US)
    }
    private val utcSdf = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat(PATTERN, Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
    }
    private val displayOutSdf = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US)
    }
    private val shortOutSdf = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("dd MMM", Locale.US)
    }

    fun todayKey(): String {
        return localSdf.get()!!.format(Date())
    }

    fun fromMillis(millis: Long): String = fromUtcMillis(millis)

    fun toMillis(dateKey: String): Long = toUtcMillis(dateKey)

    fun fromUtcMillis(millis: Long): String {
        return utcSdf.get()!!.format(Date(millis))
    }

    fun toUtcMillis(dateKey: String): Long {
        val normalized = normalizeDateKey(dateKey) ?: todayKey()
        return try {
            utcSdf.get()!!.parse(normalized)?.time ?: System.currentTimeMillis()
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
        val sdf = localSdf.get()!!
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
        val parsed = try {
            localSdf.get()!!.parse(dateKey)
        } catch (_: Exception) {
            null
        } ?: return dateKey

        return when (dateKey) {
            today -> "Today • ${shortOutSdf.get()!!.format(parsed)}"
            yesterday -> "Yesterday • ${shortOutSdf.get()!!.format(parsed)}"
            tomorrow -> "Tomorrow • ${shortOutSdf.get()!!.format(parsed)}"
            else -> displayOutSdf.get()!!.format(parsed)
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

data class Dec2026MaterialDeduction(
    val docId: String,
    val materialKey: String,
    val materialName: String,
    val materialUnit: String,
    val materialNature: RawMaterialNature,
    val deductedQty: Double,
    val dateKey: String,
    val usedForLabel: String,
    val notes: String
)

data class Dec2026ItemRequirementStatus(
    val itemName: String,
    val unit: String,
    val totalOrderedQty: Double,
    val totalProducedQty: Double,
    val resolvedLinks: List<RawMaterialLinkSpec>,
    val batchesCount: Int,
    val producedBatchesCount: Int,
    val syncedBatchesCount: Int
) {
    val hasRecipe: Boolean get() = resolvedLinks.isNotEmpty()
    val needsRecipe: Boolean get() = totalProducedQty > 0.001 && resolvedLinks.isEmpty()
    val needsSync: Boolean get() = hasRecipe && producedBatchesCount > syncedBatchesCount
}

data class Dec2026SyncOverview(
    val dec26OrdersCount: Int = 0,
    val dec26BatchesCount: Int = 0,
    val producedBatchesCount: Int = 0,
    val syncedBatchesCount: Int = 0,
    val pendingSyncBatchesCount: Int = 0,
    val missingRecipeBatchesCount: Int = 0,
    val itemStatuses: List<Dec2026ItemRequirementStatus> = emptyList()
) {
    val hasAnyDec26Activity: Boolean get() = dec26OrdersCount > 0 || dec26BatchesCount > 0
}

object Dec2026ProductionRawMaterialSync {
    const val DEC_2026_PREFIX = "2026-12-"
    const val AUTO_DEC26_REF = "AUTO-DEC26"

    fun isDecember2026DateKey(rawDateKey: String?): Boolean {
        if (rawDateKey.isNullOrBlank()) return false
        val norm = DateKeyUtils.normalizeDateKey(rawDateKey) ?: rawDateKey.trim()
        return norm.startsWith(DEC_2026_PREFIX)
    }

    fun resolveEffectiveDec26DateKey(batch: ProductionBatch): String {
        val decRuns = batch.productionRuns
            .mapNotNull { DateKeyUtils.normalizeDateKey(it.runDate) ?: it.runDate.trim().takeIf(String::isNotBlank) }
            .filter { isDecember2026DateKey(it) }
        if (decRuns.isNotEmpty()) return decRuns.maxOrNull()!!
        val normBatch = DateKeyUtils.normalizeDateKey(batch.dateKey) ?: batch.dateKey.trim()
        return if (isDecember2026DateKey(normBatch)) normBatch else "2026-12-31"
    }

    fun buildDeterministicOutDocId(batchId: String, materialKey: String): String {
        val cleanBatch = batchId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(48)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(materialKey.toByteArray(Charsets.UTF_8))
            .take(8)
            .joinToString("") { "%02x".format(it) }
        return "auto_dec26_${cleanBatch}_$digest"
    }

    fun sanitizeLinks(links: List<RawMaterialLinkSpec>): List<RawMaterialLinkSpec> {
        val seen = linkedSetOf<String>()
        val result = mutableListOf<RawMaterialLinkSpec>()
        links.forEach { link ->
            val cleanName = RawMaterialLedgerCalculator.normalizeMaterialName(link.materialName)
            if (cleanName.isNotEmpty() && link.qtyPerPiece > 0.0 && link.qtyPerPiece.isFinite()) {
                val cleanUnit = link.materialUnit.trim().ifBlank {
                    if (link.nature == RawMaterialNature.COUNTABLE) "pcs" else "kg"
                }.take(20)
                val key = RawMaterialLedgerCalculator.normalizeMaterialKey(cleanName, cleanUnit)
                if (seen.add(key)) {
                    result.add(
                        link.copy(
                            materialName = cleanName,
                            materialUnit = cleanUnit,
                            materialNature = link.nature.name,
                            qtyPerPiece = link.qtyPerPiece.coerceIn(0.000001, 1_000_000.0),
                            inputUnit = link.inputUnit.trim().ifBlank { cleanUnit }.take(20),
                            outEntryId = ""
                        )
                    )
                }
            }
        }
        return result.take(20)
    }

    fun buildHistoricalRecipeIndex(
        dailyProductions: List<DailyProductionLog>,
        qcRecords: List<QcRecord>
    ): Map<String, List<RawMaterialLinkSpec>> {
        val prodByItem = dailyProductions
            .filter { it.rawMaterialLinks.isNotEmpty() && it.itemName.isNotBlank() }
            .sortedByDescending { it.dateKey }
            .groupBy { ItemCatalogUtils.normalizeItemName(it.itemName).lowercase() }
            .mapValues { (_, list) -> list.first().rawMaterialLinks }
        val qcByItem = qcRecords
            .filter { it.rawMaterialLinks.isNotEmpty() && it.itemName.isNotBlank() }
            .sortedByDescending { it.dateKey }
            .groupBy { ItemCatalogUtils.normalizeItemName(it.itemName).lowercase() }
            .mapValues { (_, list) -> list.first().rawMaterialLinks }

        val allKeys = (prodByItem.keys + qcByItem.keys).distinct()
        return allKeys.associateWith { key ->
            sanitizeLinks(prodByItem[key].orEmpty() + qcByItem[key].orEmpty())
        }.filterValues { it.isNotEmpty() }
    }

    fun resolveLinksForItem(
        itemName: String,
        explicitLinks: List<RawMaterialLinkSpec> = emptyList(),
        linkedOrder: CustomerOrder? = null,
        savedItemsByLower: Map<String, SavedItem> = emptyMap(),
        historicalRecipesByLower: Map<String, List<RawMaterialLinkSpec>> = emptyMap()
    ): List<RawMaterialLinkSpec> {
        val cleanExplicit = sanitizeLinks(explicitLinks)
        if (cleanExplicit.isNotEmpty()) return cleanExplicit

        val normLower = ItemCatalogUtils.normalizeItemName(itemName).lowercase()
        if (normLower.isEmpty()) return emptyList()

        val orderLineLinks = linkedOrder?.effectiveItems
            ?.firstOrNull { ItemCatalogUtils.normalizeItemName(it.itemName).lowercase() == normLower }
            ?.rawMaterialLinks
            .orEmpty()
            .let(::sanitizeLinks)
        if (orderLineLinks.isNotEmpty()) return orderLineLinks

        val catalogLinks = savedItemsByLower[normLower]?.rawMaterialLinks.orEmpty().let(::sanitizeLinks)
        if (catalogLinks.isNotEmpty()) return catalogLinks

        return historicalRecipesByLower[normLower].orEmpty().let(::sanitizeLinks)
    }

    fun computeBatchDeductions(
        batch: ProductionBatch,
        linkedOrder: CustomerOrder? = null,
        savedItemsByLower: Map<String, SavedItem> = emptyMap(),
        historicalRecipesByLower: Map<String, List<RawMaterialLinkSpec>> = emptyMap(),
        qcHandledCountableItemsLower: Set<String> = emptySet()
    ): List<Dec2026MaterialDeduction> {
        if (!isDecember2026DateKey(batch.dateKey)) return emptyList()
        if (batch.id.isBlank()) return emptyList()
        if (linkedOrder?.orderStatus == OrderStatus.CANCELLED) return emptyList()

        val effectiveDateKey = resolveEffectiveDec26DateKey(batch)
        val appliedFromDailyProdByItem = mutableMapOf<String, Double>()
        batch.productionRuns.forEach { run ->
            if (run.notes.contains("Applied from Daily Production", ignoreCase = true) && run.qty > 0.0) {
                val k = ItemCatalogUtils.normalizeItemName(run.itemName).lowercase()
                if (k.isNotEmpty()) {
                    appliedFromDailyProdByItem[k] = (appliedFromDailyProdByItem[k] ?: 0.0) + run.qty
                }
            }
        }

        data class LineTarget(
            val name: String,
            val producedQty: Double,
            val unit: String,
            val links: List<RawMaterialLinkSpec>
        )

        val lineTargets = if (batch.items.isNotEmpty()) {
            batch.items.map { line ->
                val links = resolveLinksForItem(
                    itemName = line.itemName,
                    explicitLinks = line.rawMaterialLinks.ifEmpty {
                        if (batch.items.size == 1) batch.rawMaterialLinks else emptyList()
                    },
                    linkedOrder = linkedOrder,
                    savedItemsByLower = savedItemsByLower,
                    historicalRecipesByLower = historicalRecipesByLower
                )
                LineTarget(
                    name = ItemCatalogUtils.normalizeItemName(line.itemName),
                    producedQty = line.producedQty.coerceAtLeast(0.0),
                    unit = line.unit.trim().ifBlank { batch.unit.ifBlank { "pcs" } },
                    links = links
                )
            }
        } else {
            val cleanProdName = ItemCatalogUtils.normalizeItemName(batch.productName)
            val links = resolveLinksForItem(
                itemName = cleanProdName,
                explicitLinks = batch.rawMaterialLinks,
                linkedOrder = linkedOrder,
                savedItemsByLower = savedItemsByLower,
                historicalRecipesByLower = historicalRecipesByLower
            )
            listOf(
                LineTarget(
                    name = cleanProdName,
                    producedQty = batch.producedQty.coerceAtLeast(0.0),
                    unit = batch.unit.trim().ifBlank { "pcs" },
                    links = links
                )
            )
        }

        data class AccMaterial(
            val materialKey: String,
            val materialName: String,
            val materialUnit: String,
            val materialNature: RawMaterialNature,
            var totalQty: Double = 0.0,
            val itemParts: MutableList<String> = mutableListOf()
        )

        val accByKey = linkedMapOf<String, AccMaterial>()
        lineTargets.forEach { target ->
            if (target.name.isBlank() || target.producedQty <= 0.0001 || target.links.isEmpty()) {
                return@forEach
            }
            val itemLower = target.name.lowercase()
            val appliedDailyQty = appliedFromDailyProdByItem[itemLower] ?: 0.0
            target.links.forEach { link ->
                if (link.nature == RawMaterialNature.COUNTABLE && itemLower in qcHandledCountableItemsLower) {
                    return@forEach
                }
                // Guard against double deduction when user explicitly consumed from Daily Production
                val effectiveProducedForMaterial = if (link.nature == RawMaterialNature.UNCOUNTABLE) {
                    (target.producedQty - appliedDailyQty).coerceAtLeast(0.0)
                } else {
                    target.producedQty
                }
                if (effectiveProducedForMaterial <= 0.0001) return@forEach

                val deducted = RawMaterialUnitConverter.calculateDeductedQty(
                    producedOrPassedQty = effectiveProducedForMaterial,
                    qtyPerPiece = link.qtyPerPiece,
                    inputUnit = link.inputUnit,
                    materialUnit = link.materialUnit
                ).coerceIn(0.0, 1_000_000.0)
                if (deducted <= 0.000001) return@forEach

                val matKey = RawMaterialLedgerCalculator.normalizeMaterialKey(link.materialName, link.materialUnit)
                val acc = accByKey.getOrPut(matKey) {
                    AccMaterial(
                        materialKey = matKey,
                        materialName = link.materialName,
                        materialUnit = link.materialUnit,
                        materialNature = link.nature
                    )
                }
                acc.totalQty = (acc.totalQty + deducted).coerceIn(0.0, 1_000_000.0)
                acc.itemParts.add(
                    "${target.name}: ${DateKeyUtils.formatQty(link.qtyPerPiece)} ${link.inputUnit}/${target.unit} × ${DateKeyUtils.formatQty(effectiveProducedForMaterial)}"
                )
            }
        }

        val batchLabel = batch.batchCode.trim().takeIf { it.isNotBlank() }?.let { "[$it] " } ?: ""
        val usedForLabel = "Dec26 Prod: $batchLabel${batch.productName} (${DateKeyUtils.formatQty(batch.producedQty)} ${batch.unit})"
            .take(100)

        return accByKey.values.mapNotNull { acc ->
            val roundedQty = kotlin.math.round(acc.totalQty * 1_000_000.0) / 1_000_000.0
            if (roundedQty <= 0.000001) return@mapNotNull null
            Dec2026MaterialDeduction(
                docId = buildDeterministicOutDocId(batch.id, acc.materialKey),
                materialKey = acc.materialKey,
                materialName = acc.materialName,
                materialUnit = acc.materialUnit,
                materialNature = acc.materialNature,
                deductedQty = roundedQty,
                dateKey = effectiveDateKey,
                usedForLabel = usedForLabel,
                notes = acc.itemParts.joinToString(" | ").take(300)
            )
        }
    }

    fun buildOverview(
        orders: List<CustomerOrder>,
        productions: List<ProductionBatch>,
        savedItems: List<SavedItem>,
        dailyProductions: List<DailyProductionLog>,
        qcRecords: List<QcRecord>,
        rawMaterialEntries: List<RawMaterialEntry>
    ): Dec2026SyncOverview {
        val decOrders = orders.filter { it.orderStatus != OrderStatus.CANCELLED && isDecember2026DateKey(it.dateKey) }
        val decOrdersById = decOrders.associateBy { it.id }
        val cancelledIds = orders.filter { it.orderStatus == OrderStatus.CANCELLED }.map { it.id }.toSet()
        val decBatches = productions.filter { it.orderId !in cancelledIds && isDecember2026DateKey(it.dateKey) }
        val savedByLower = savedItems.associateBy { ItemCatalogUtils.normalizeItemName(it.name).lowercase() }
        val histRecipes = buildHistoricalRecipeIndex(dailyProductions, qcRecords)
        val outEntriesById = rawMaterialEntries.filter { it.isStockOut }.associateBy { it.id }

        data class ItemAcc(
            val itemName: String,
            var unit: String,
            var orderedQty: Double = 0.0,
            var producedQty: Double = 0.0,
            var explicitLinks: List<RawMaterialLinkSpec> = emptyList(),
            val batchIds: MutableSet<String> = mutableSetOf(),
            val producedBatchIds: MutableSet<String> = mutableSetOf(),
            val syncedBatchIds: MutableSet<String> = mutableSetOf()
        )

        val itemsAcc = linkedMapOf<String, ItemAcc>()
        var producedBatchesCount = 0
        var syncedBatchesCount = 0
        var pendingSyncBatchesCount = 0
        var missingRecipeBatchesCount = 0

        decBatches.forEach { batch ->
            val linkedOrder = batch.orderId.takeIf { it.isNotBlank() }?.let { decOrdersById[it] }
            val expectedDeductions = computeBatchDeductions(
                batch = batch,
                linkedOrder = linkedOrder,
                savedItemsByLower = savedByLower,
                historicalRecipesByLower = histRecipes
            )
            val batchIsSynced = expectedDeductions.isNotEmpty() && expectedDeductions.all { ded ->
                val existing = outEntriesById[ded.docId]
                existing != null &&
                    kotlin.math.abs(existing.quantity - ded.deductedQty) <= 0.001 &&
                    existing.dateKey == ded.dateKey
            }
            val lines = if (batch.items.isNotEmpty()) {
                batch.items
            } else {
                listOf(
                    ProductionLineItem(
                        itemName = batch.productName,
                        targetQty = batch.targetQty,
                        producedQty = batch.producedQty,
                        unit = batch.unit,
                        rawMaterialLinks = batch.rawMaterialLinks
                    )
                )
            }

            var batchHasAnyLinks = false
            lines.forEach { line ->
                val normName = ItemCatalogUtils.normalizeItemName(line.itemName)
                if (normName.isBlank()) return@forEach
                val lower = normName.lowercase()
                val resolved = resolveLinksForItem(
                    itemName = normName,
                    explicitLinks = line.rawMaterialLinks,
                    linkedOrder = linkedOrder,
                    savedItemsByLower = savedByLower,
                    historicalRecipesByLower = histRecipes
                )
                if (resolved.isNotEmpty()) batchHasAnyLinks = true
                val acc = itemsAcc.getOrPut(lower) {
                    ItemAcc(itemName = normName, unit = line.unit.ifBlank { "pcs" })
                }
                if (acc.explicitLinks.isEmpty() && resolved.isNotEmpty()) {
                    acc.explicitLinks = resolved
                }
                acc.orderedQty += line.targetQty.coerceAtLeast(0.0)
                acc.producedQty += line.producedQty.coerceAtLeast(0.0)
                acc.batchIds.add(batch.id)
                if (line.producedQty > 0.001) {
                    acc.producedBatchIds.add(batch.id)
                    if (batchIsSynced) {
                        acc.syncedBatchIds.add(batch.id)
                    }
                }
            }

            if (batch.producedQty > 0.001) {
                producedBatchesCount++
                when {
                    !batchHasAnyLinks -> missingRecipeBatchesCount++
                    batchIsSynced -> syncedBatchesCount++
                    else -> pendingSyncBatchesCount++
                }
            }
        }

        // Also include Dec 2026 order items whose batches haven't produced yet if missing from itemsAcc
        decOrders.forEach { order ->
            order.effectiveItems.forEach { line ->
                val normName = ItemCatalogUtils.normalizeItemName(line.itemName)
                if (normName.isBlank()) return@forEach
                val lower = normName.lowercase()
                val resolved = resolveLinksForItem(
                    itemName = normName,
                    explicitLinks = line.rawMaterialLinks,
                    linkedOrder = order,
                    savedItemsByLower = savedByLower,
                    historicalRecipesByLower = histRecipes
                )
                val existing = itemsAcc[lower]
                if (existing == null) {
                    itemsAcc[lower] = ItemAcc(
                        itemName = normName,
                        unit = line.unit.ifBlank { "pcs" },
                        orderedQty = line.quantity.coerceAtLeast(0.0),
                        explicitLinks = resolved
                    )
                } else if (existing.explicitLinks.isEmpty() && resolved.isNotEmpty()) {
                    existing.explicitLinks = resolved
                }
            }
        }

        val itemStatuses = itemsAcc.values.map { acc ->
            Dec2026ItemRequirementStatus(
                itemName = acc.itemName,
                unit = acc.unit,
                totalOrderedQty = acc.orderedQty,
                totalProducedQty = acc.producedQty,
                resolvedLinks = acc.explicitLinks,
                batchesCount = acc.batchIds.size,
                producedBatchesCount = acc.producedBatchIds.size,
                syncedBatchesCount = acc.syncedBatchIds.size
            )
        }.sortedWith(
            compareByDescending<Dec2026ItemRequirementStatus> { it.needsRecipe }
                .thenByDescending { it.needsSync }
                .thenByDescending { it.totalProducedQty }
                .thenBy { it.itemName.lowercase() }
        )

        return Dec2026SyncOverview(
            dec26OrdersCount = decOrders.size,
            dec26BatchesCount = decBatches.size,
            producedBatchesCount = producedBatchesCount,
            syncedBatchesCount = syncedBatchesCount,
            pendingSyncBatchesCount = pendingSyncBatchesCount,
            missingRecipeBatchesCount = missingRecipeBatchesCount,
            itemStatuses = itemStatuses
        )
    }
}
