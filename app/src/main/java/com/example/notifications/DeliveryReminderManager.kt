package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.CustomerOrder
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.OrderStatus
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.concurrent.TimeUnit

data class DeliveryReminderItem(
    val orderId: String,
    val customerName: String,
    val customerPhone: String,
    val itemSummary: String,
    val estimatedDeliveryDate: String,
    val dueAmount: Double,
    val daysRemaining: Int,
    val orderStatusLabel: String,
    val urgentOrder: Boolean = false,
    val deliveryWithinDays: Int = 0
) {
    val isOneDayBefore: Boolean get() = daysRemaining == 1
    val isDueToday: Boolean get() = daysRemaining == 0
    val isOverdue: Boolean get() = daysRemaining < 0
    val isUrgent: Boolean get() = daysRemaining <= 1 || urgentOrder
    val notificationKey: String get() = "${orderId}|${estimatedDeliveryDate}|${daysRemaining}"
    val phoneDedupeKey: String get() = "${orderId}|${estimatedDeliveryDate}"
    val reminderTriggerDateKey: String
        get() = DateKeyUtils.shiftDays(estimatedDeliveryDate, -1)
}

object DeliveryReminderCalculator {

    fun computeReminders(
        orders: List<CustomerOrder>,
        deliveries: List<DeliveryRecord>,
        todayKey: String = DateKeyUtils.todayKey()
    ): List<DeliveryReminderItem> {
        val deliveredOrderIds = deliveries
            .filter { it.deliveryStatus == DeliveryStatus.DELIVERED && it.orderId.isNotBlank() }
            .map { it.orderId }
            .toSet()

        val todayUtcMillis = DateKeyUtils.toUtcMillis(todayKey)

        return orders.mapNotNull { order ->
            if (order.orderStatus == OrderStatus.CANCELLED) return@mapNotNull null
            if (order.id.isNotBlank() && order.id in deliveredOrderIds) return@mapNotNull null

            val normalizedEst = DateKeyUtils.normalizeDateKey(order.estimatedDeliveryDate)
                ?: return@mapNotNull null
            val estUtcMillis = DateKeyUtils.toUtcMillis(normalizedEst)
            val daysRemaining = TimeUnit.MILLISECONDS.toDays(estUtcMillis - todayUtcMillis).toInt()

            // Track past 7 days overdue up to 30 days ahead so users see both urgent 1-day-before alerts
            // and upcoming scheduled reminders inside the app.
            if (daysRemaining !in -7..30) return@mapNotNull null

            val itemSummary = when {
                order.effectiveItems.size > 1 ->
                    "${order.effectiveItems.first().itemName} (+${order.effectiveItems.size - 1} more)"
                order.effectiveItems.size == 1 -> {
                    val first = order.effectiveItems.first()
                    "${first.itemName} (${DateKeyUtils.formatQty(first.quantity)} ${first.unit})"
                }
                order.itemName.isNotBlank() -> order.itemName
                else -> "Order"
            }

            DeliveryReminderItem(
                orderId = order.id,
                customerName = order.customerName.ifBlank { "Customer" },
                customerPhone = order.customerPhone,
                itemSummary = itemSummary,
                estimatedDeliveryDate = normalizedEst,
                dueAmount = order.dueAmount,
                daysRemaining = daysRemaining,
                orderStatusLabel = order.orderStatus.label,
                urgentOrder = order.urgentDelivery,
                deliveryWithinDays = order.deliveryWithinDays
            )
        }.sortedWith(
            compareBy<DeliveryReminderItem> {
                when {
                    it.urgentOrder && it.daysRemaining <= 1 -> 0
                    it.daysRemaining == 1 -> 1 // Highest standard priority: 1 day before Est. Delivery Date
                    it.daysRemaining == 0 -> 2
                    it.daysRemaining < 0 -> 3
                    it.urgentOrder -> 4
                    else -> 5
                }
            }.thenByDescending { it.urgentOrder }
                .thenBy { it.daysRemaining }
                .thenBy { it.customerName.lowercase() }
        )
    }
}

object DeliveryReminderPrefs {
    private const val PREFS_NAME = "dailyops_delivery_reminders"
    private const val KEY_TRACKED_ORDERS_JSON = "tracked_orders_json"
    private const val KEY_NOTIFIED_TOMORROW_KEYS = "notified_tomorrow_keys"
    private const val KEY_DISMISSED_BANNER_KEYS = "dismissed_banner_keys"
    private const val KEY_READ_IN_APP_KEYS = "read_in_app_keys"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveTrackedOrders(
        context: Context,
        orders: List<CustomerOrder>,
        deliveries: List<DeliveryRecord>
    ) {
        val deliveredOrderIds = deliveries
            .filter { it.deliveryStatus == DeliveryStatus.DELIVERED && it.orderId.isNotBlank() }
            .map { it.orderId }
            .toSet()

        val array = JSONArray()
        orders.forEach { order ->
            if (order.orderStatus == OrderStatus.CANCELLED) return@forEach
            if (order.id.isNotBlank() && order.id in deliveredOrderIds) return@forEach
            val estDate = DateKeyUtils.normalizeDateKey(order.estimatedDeliveryDate) ?: return@forEach
            val summary = when {
                order.effectiveItems.size > 1 ->
                    "${order.effectiveItems.first().itemName} (+${order.effectiveItems.size - 1} more)"
                order.effectiveItems.size == 1 -> {
                    val first = order.effectiveItems.first()
                    "${first.itemName} (${DateKeyUtils.formatQty(first.quantity)} ${first.unit})"
                }
                order.itemName.isNotBlank() -> order.itemName
                else -> "Order"
            }
            array.put(
                JSONObject().apply {
                    put("id", order.id)
                    put("customerName", order.customerName.ifBlank { "Customer" })
                    put("customerPhone", order.customerPhone)
                    put("itemSummary", summary)
                    put("estimatedDeliveryDate", estDate)
                    put("dueAmount", order.dueAmount)
                    put("orderStatusLabel", order.orderStatus.label)
                    put("urgentDelivery", order.urgentDelivery)
                    put("deliveryWithinDays", order.deliveryWithinDays)
                }
            )
        }
        val nextJson = array.toString()
        val sp = prefs(context)
        if (sp.getString(KEY_TRACKED_ORDERS_JSON, null) != nextJson) {
            sp.edit().putString(KEY_TRACKED_ORDERS_JSON, nextJson).apply()
        }
    }

    fun loadTrackedReminders(
        context: Context,
        todayKey: String = DateKeyUtils.todayKey()
    ): List<DeliveryReminderItem> {
        val raw = prefs(context).getString(KEY_TRACKED_ORDERS_JSON, null) ?: return emptyList()
        val todayUtcMillis = DateKeyUtils.toUtcMillis(todayKey)
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val estDate = DateKeyUtils.normalizeDateKey(
                        obj.optString("estimatedDeliveryDate", "")
                    ) ?: continue
                    val estUtcMillis = DateKeyUtils.toUtcMillis(estDate)
                    val daysRemaining = TimeUnit.MILLISECONDS.toDays(estUtcMillis - todayUtcMillis).toInt()
                    if (daysRemaining !in -7..30) continue
                    add(
                        DeliveryReminderItem(
                            orderId = obj.optString("id", ""),
                            customerName = obj.optString("customerName", "Customer"),
                            customerPhone = obj.optString("customerPhone", ""),
                            itemSummary = obj.optString("itemSummary", "Order"),
                            estimatedDeliveryDate = estDate,
                            dueAmount = obj.optDouble("dueAmount", 0.0),
                            daysRemaining = daysRemaining,
                            orderStatusLabel = obj.optString("orderStatusLabel", "Pending"),
                            urgentOrder = obj.optBoolean("urgentDelivery", false),
                            deliveryWithinDays = obj.optInt("deliveryWithinDays", 0)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun hasNotifiedOneDayBefore(context: Context, item: DeliveryReminderItem, todayKey: String): Boolean {
        val set = prefs(context).getStringSet(KEY_NOTIFIED_TOMORROW_KEYS, emptySet()).orEmpty()
        return "${item.phoneDedupeKey}|$todayKey" in set
    }

    fun markNotifiedOneDayBefore(context: Context, item: DeliveryReminderItem, todayKey: String) {
        val current = prefs(context)
            .getStringSet(KEY_NOTIFIED_TOMORROW_KEYS, emptySet())
            .orEmpty()
            .toMutableSet()
        current.add("${item.phoneDedupeKey}|$todayKey")
        // Trim stale entries if set grows large
        val trimmed = if (current.size > 300) current.toList().takeLast(200).toSet() else current
        prefs(context).edit().putStringSet(KEY_NOTIFIED_TOMORROW_KEYS, trimmed).apply()
    }

    fun getDismissedBannerKeys(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_DISMISSED_BANNER_KEYS, emptySet()).orEmpty()

    fun dismissBannerKey(context: Context, notificationKey: String) {
        val current = getDismissedBannerKeys(context).toMutableSet()
        current.add(notificationKey)
        prefs(context).edit().putStringSet(KEY_DISMISSED_BANNER_KEYS, current).apply()
    }

    fun getReadInAppKeys(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_READ_IN_APP_KEYS, emptySet()).orEmpty()

    fun markAllRead(context: Context, keys: Collection<String>) {
        if (keys.isEmpty()) return
        val current = getReadInAppKeys(context).toMutableSet()
        current.addAll(keys)
        val trimmed = if (current.size > 300) current.toList().takeLast(200).toSet() else current
        prefs(context).edit().putStringSet(KEY_READ_IN_APP_KEYS, trimmed).apply()
    }

    fun markKeyRead(context: Context, notificationKey: String) {
        val current = getReadInAppKeys(context).toMutableSet()
        current.add(notificationKey)
        prefs(context).edit().putStringSet(KEY_READ_IN_APP_KEYS, current).apply()
    }
}

object DeliveryNotificationHelper {
    const val CHANNEL_ID = "dailyops_delivery_reminders"
    private const val GROUP_KEY_DELIVERY = "com.example.dailyops.DELIVERY_REMINDERS"
    private const val SUMMARY_NOTIFICATION_ID = 71000
    const val EXTRA_OPEN_NOTIFICATIONS = "open_delivery_notifications"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.delivery_reminder_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.delivery_reminder_channel_desc)
                enableLights(true)
                enableVibration(true)
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Posts phone notifications for every order whose Estimated Delivery Date is exactly
     * 1 day away (Tomorrow), deduplicating per (orderId, estimatedDeliveryDate, todayKey).
     */
    fun dispatchOneDayBeforeNotifications(
        context: Context,
        reminders: List<DeliveryReminderItem>,
        todayKey: String = DateKeyUtils.todayKey()
    ): Int {
        createChannel(context)
        if (!hasNotificationPermission(context)) return 0

        val tomorrowItems = reminders.filter { it.isOneDayBefore }
        val pendingToNotify = tomorrowItems.filter { item ->
            !DeliveryReminderPrefs.hasNotifiedOneDayBefore(context, item, todayKey)
        }
        if (pendingToNotify.isEmpty()) return 0

        val nm = NotificationManagerCompat.from(context)
        var postedCount = 0

        pendingToNotify.forEach { item ->
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_NOTIFICATIONS, true)
            }
            val notifId = (item.orderId.hashCode() and 0x0FFF) + 71100
            val pendingIntent = PendingIntent.getActivity(
                context,
                notifId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val duePart = if (item.dueAmount > 0.0) {
                " • Due ${DateKeyUtils.formatCurrency(item.dueAmount)}"
            } else {
                ""
            }
            val urgentTag = if (item.urgentOrder) "[URGENT] " else ""
            val withinPart = if (item.deliveryWithinDays > 0) " • Within ${item.deliveryWithinDays}d" else ""
            val title = "${urgentTag}Delivery Tomorrow (1 Day Left): ${item.customerName}"
            val body = "${item.itemSummary} • Est. ${DateKeyUtils.formatDisplay(item.estimatedDeliveryDate)}$withinPart$duePart"

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_delivery)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText("$body\nPrepare production & dispatch today so delivery stays on schedule.")
                )
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setGroup(GROUP_KEY_DELIVERY)
                .setContentIntent(pendingIntent)
                .build()

            try {
                nm.notify(notifId, notification)
                DeliveryReminderPrefs.markNotifiedOneDayBefore(context, item, todayKey)
                postedCount++
            } catch (_: SecurityException) {
                // Permission revoked mid-flight; ignore safely.
            }
        }

        if (postedCount > 1) {
            val summaryIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_NOTIFICATIONS, true)
            }
            val summaryPendingIntent = PendingIntent.getActivity(
                context,
                SUMMARY_NOTIFICATION_ID,
                summaryIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val summaryNotification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_delivery)
                .setContentTitle("$postedCount Deliveries Due Tomorrow")
                .setContentText("Tap to review tomorrow's scheduled deliveries in DailyOps")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setGroup(GROUP_KEY_DELIVERY)
                .setGroupSummary(true)
                .setAutoCancel(true)
                .setContentIntent(summaryPendingIntent)
                .build()
            try {
                nm.notify(SUMMARY_NOTIFICATION_ID, summaryNotification)
            } catch (_: SecurityException) {
            }
        }

        return postedCount
    }
}

object DeliveryReminderScheduler {
    private const val ACTION_CHECK_DELIVERIES = "com.example.notifications.ACTION_CHECK_DELIVERIES"
    private const val REQUEST_CODE_DAILY_CHECK = 81001

    fun checkIntent(context: Context): Intent =
        Intent(context, DeliveryReminderReceiver::class.java).apply {
            action = ACTION_CHECK_DELIVERIES
        }

    /**
     * Uses AlarmManager.setInexactRepeating (Play Policy compliant — does NOT require
     * SCHEDULE_EXACT_ALARM / USE_EXACT_ALARM) to check tracked orders once daily around 09:00 AM
     * even if the user hasn't opened the app yet.
     */
    fun scheduleDailyCheck(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            REQUEST_CODE_DAILY_CHECK,
            checkIntent(appContext),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }
}

class DeliveryReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            DeliveryReminderScheduler.scheduleDailyCheck(context)
        }
        val todayKey = DateKeyUtils.todayKey()
        val tracked = DeliveryReminderPrefs.loadTrackedReminders(context, todayKey)
        if (tracked.isNotEmpty()) {
            DeliveryNotificationHelper.dispatchOneDayBeforeNotifications(context, tracked, todayKey)
        }
    }
}
