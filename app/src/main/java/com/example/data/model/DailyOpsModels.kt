package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class OrderStatus(val label: String) {
    PENDING("Pending"),
    IN_PRODUCTION("In Production"),
    READY("Ready"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentStatus(val label: String) {
    UNPAID("Unpaid"),
    PARTIAL("Partial"),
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

@Keep
@IgnoreExtraProperties
data class CustomerOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = DateKeyUtils.todayKey(),
    val customerName: String = "",
    val customerPhone: String = "",
    val itemName: String = "",
    val quantity: Double = 1.0,
    val unit: String = "pcs",
    val unitPrice: Double = 0.0,
    val totalAmount: Double = 0.0,
    val deliveryAddress: String = "",
    val notes: String = "",
    val status: String = OrderStatus.PENDING.name,
    val paymentStatus: String = PaymentStatus.UNPAID.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val orderStatus: OrderStatus get() = OrderStatus.fromRaw(status)
    val paymentState: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
}

@Keep
@IgnoreExtraProperties
data class ProductionBatch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = DateKeyUtils.todayKey(),
    val productName: String = "",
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
}

@Keep
@IgnoreExtraProperties
data class DeliveryRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = DateKeyUtils.todayKey(),
    val orderId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val itemsSummary: String = "",
    val driverName: String = "",
    val vehicleNote: String = "",
    val codAmount: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val notes: String = "",
    val status: String = DeliveryStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val deliveryStatus: DeliveryStatus get() = DeliveryStatus.fromRaw(status)
}

data class DailySummary(
    val totalOrders: Int = 0,
    val activeOrders: Int = 0,
    val readyOrders: Int = 0,
    val totalOrderValue: Double = 0.0,
    val paidOrdersCount: Int = 0,
    val totalBatches: Int = 0,
    val completedBatches: Int = 0,
    val totalTargetQty: Double = 0.0,
    val totalProducedQty: Double = 0.0,
    val totalDeliveries: Int = 0,
    val outForDeliveryCount: Int = 0,
    val deliveredCount: Int = 0,
    val pendingCodAmount: Double = 0.0
) {
    val productionPercent: Int
        get() = if (totalTargetQty <= 0.0) 0 else ((totalProducedQty / totalTargetQty) * 100.0).toInt().coerceIn(0, 100)
}

object DateKeyUtils {
    private const val PATTERN = "yyyy-MM-dd"

    fun todayKey(): String {
        val sdf = SimpleDateFormat(PATTERN, Locale.US)
        return sdf.format(Date())
    }

    fun fromMillis(millis: Long): String {
        val sdf = SimpleDateFormat(PATTERN, Locale.US)
        return sdf.format(Date(millis))
    }

    fun toMillis(dateKey: String): Long {
        val sdf = SimpleDateFormat(PATTERN, Locale.US)
        return try {
            sdf.parse(dateKey)?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }

    fun shiftDays(dateKey: String, deltaDays: Int): String {
        val sdf = SimpleDateFormat(PATTERN, Locale.US)
        val cal = Calendar.getInstance()
        cal.time = try {
            sdf.parse(dateKey) ?: Date()
        } catch (_: Exception) {
            Date()
        }
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return sdf.format(cal.time)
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
}
