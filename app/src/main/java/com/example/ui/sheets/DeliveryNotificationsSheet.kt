package com.example.ui.sheets

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DateKeyUtils
import com.example.notifications.DeliveryReminderItem
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CosmicNavySurface
import com.example.ui.theme.DeepNavyBg
import com.example.ui.theme.GlassNavyElevated
import com.example.ui.theme.GlassNavySurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.OnPrestigeGold
import com.example.ui.theme.PrestigeAmber
import com.example.ui.theme.PrestigeGold
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusDangerFg
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusInfoFg
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusSuccessFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted

@Composable
fun DeliveryReminderBanner(
    urgentReminders: List<DeliveryReminderItem>,
    onViewAll: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (urgentReminders.isEmpty()) return

    val tomorrowReminders = urgentReminders.filter { it.isOneDayBefore }
    val primary = tomorrowReminders.firstOrNull() ?: urgentReminders.first()
    val extraCount = urgentReminders.size - 1
    val isTomorrow = tomorrowReminders.isNotEmpty()

    val accentColor = if (isTomorrow) PrestigeGold else StatusDangerFg
    val bgColor = if (isTomorrow) StatusWarningBg else StatusDangerBg

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = bgColor.copy(alpha = 0.92f),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.78f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("delivery_reminder_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onViewAll)
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.NotificationsActive,
                contentDescription = "Delivery reminder alert",
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                val urgentPrefix = if (primary.urgentOrder) "URGENT • " else ""
                Text(
                    text = when {
                        tomorrowReminders.size > 1 ->
                            "${urgentPrefix}${tomorrowReminders.size} Deliveries Tomorrow (1 Day Left)"
                        isTomorrow ->
                            "${urgentPrefix}Delivery Tomorrow (1 Day Left): ${primary.customerName}"
                        primary.isDueToday ->
                            "${urgentPrefix}Delivery Due Today: ${primary.customerName}"
                        primary.isOverdue ->
                            "${urgentPrefix}Overdue Delivery: ${primary.customerName}"
                        else ->
                            "${urgentPrefix}Scheduled Delivery (${primary.daysRemaining}d left): ${primary.customerName}"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (primary.urgentOrder) StatusDangerFg else accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val extraLabel = if (extraCount > 0) " (+$extraCount more)" else ""
                val withinLabel = if (primary.deliveryWithinDays > 0) " • Within ${primary.deliveryWithinDays}d" else ""
                Text(
                    text = "${primary.itemSummary}$withinLabel • Est. ${DateKeyUtils.formatDisplay(primary.estimatedDeliveryDate)}$extraLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextIcePrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onViewAll,
                modifier = Modifier.testTag("banner_view_reminders_button")
            ) {
                Text(
                    text = "View",
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("banner_dismiss_reminders_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Dismiss reminder banner",
                    tint = TextNebulaMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryNotificationsSheet(
    reminders: List<DeliveryReminderItem>,
    hasPhonePermission: Boolean,
    onRequestPhonePermission: () -> Unit,
    onOpenOrder: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )
    val tomorrowItems = reminders.filter { it.isOneDayBefore }
    val dueTodayOrOverdue = reminders.filter { it.daysRemaining <= 0 }
    val upcomingItems = reminders.filter { it.daysRemaining >= 2 }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        dragHandle = null,
        containerColor = CosmicNavySurface,
        contentColor = TextIcePrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = PrestigeGold,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = "Delivery Reminders",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextIcePrimary
                        )
                        Text(
                            text = "Auto-notifies 1 day before Estimated Delivery Date",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextNebulaMuted
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_notifications_sheet")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close notifications",
                        tint = TextNebulaMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // System phone notification permission card
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPhonePermission) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = StatusWarningBg,
                    border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsOff,
                            contentDescription = null,
                            tint = PrestigeGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Phone Notifications Disabled",
                                style = MaterialTheme.typography.labelLarge,
                                color = PrestigeGold
                            )
                            Text(
                                text = "Allow notifications to receive alerts on your phone 1 day before delivery.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextIcePrimary
                            )
                        }
                        Button(
                            onClick = onRequestPhonePermission,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrestigeGold,
                                contentColor = OnPrestigeGold
                            ),
                            modifier = Modifier.testTag("enable_phone_notifications_button")
                        ) {
                            Text("Allow", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = StatusSuccessBg.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = NeonEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Phone notifications active — alerts fire 1 day before Est. Delivery",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusSuccessFg
                        )
                    }
                }
            }

            if (reminders.isEmpty()) {
                GlassNeonCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderStart = NeonCyan.copy(alpha = 0.4f),
                    borderEnd = GlassNavyElevated
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "No Pending Delivery Reminders",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextIcePrimary
                        )
                        Text(
                            text = "Set an Estimated Delivery Date when adding an order. You will automatically receive an app and phone notification 1 day before delivery.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextNebulaMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    if (tomorrowItems.isNotEmpty()) {
                        item {
                            Text(
                                text = "1 DAY LEFT — DELIVERY TOMORROW (${tomorrowItems.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMonoFamily,
                                color = PrestigeGold
                            )
                        }
                        items(tomorrowItems, key = { "tmr_${it.orderId}_${it.estimatedDeliveryDate}" }) { item ->
                            ReminderDetailCard(
                                item = item,
                                onClick = { onOpenOrder(item.orderId) }
                            )
                        }
                    }

                    if (dueTodayOrOverdue.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "DUE TODAY / OVERDUE (${dueTodayOrOverdue.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMonoFamily,
                                color = StatusDangerFg
                            )
                        }
                        items(dueTodayOrOverdue, key = { "due_${it.orderId}_${it.estimatedDeliveryDate}" }) { item ->
                            ReminderDetailCard(
                                item = item,
                                onClick = { onOpenOrder(item.orderId) }
                            )
                        }
                    }

                    if (upcomingItems.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "SCHEDULED UPCOMING ALERTS (${upcomingItems.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMonoFamily,
                                color = NeonCyan
                            )
                        }
                        items(upcomingItems, key = { "upc_${it.orderId}_${it.estimatedDeliveryDate}" }) { item ->
                            ReminderDetailCard(
                                item = item,
                                onClick = { onOpenOrder(item.orderId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReminderDetailCard(
    item: DeliveryReminderItem,
    onClick: () -> Unit
) {
    val (badgeLabel, badgeBg, badgeFg) = when {
        item.isOneDayBefore -> Triple("1 Day Left • Tomorrow", StatusWarningBg, PrestigeGold)
        item.isDueToday -> Triple("Due Today", StatusDangerBg, StatusDangerFg)
        item.isOverdue -> Triple("${-item.daysRemaining}d Overdue", StatusDangerBg, StatusDangerFg)
        else -> Triple("In ${item.daysRemaining} Days", StatusInfoBg, StatusInfoFg)
    }

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = GlassNavySurface.copy(alpha = 0.85f),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                item.urgentOrder -> StatusDangerFg.copy(alpha = 0.78f)
                item.isOneDayBefore -> PrestigeAmber.copy(alpha = 0.7f)
                else -> GlassNavyElevated
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reminder_card_${item.orderId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.customerName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextIcePrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.urgentOrder) {
                        StatusBadge(
                            label = "URGENT",
                            bgColor = StatusDangerBg,
                            fgColor = StatusDangerFg
                        )
                    }
                    StatusBadge(
                        label = badgeLabel,
                        bgColor = badgeBg,
                        fgColor = badgeFg
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocalShipping,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = item.itemSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextIcePrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = TextNebulaMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    val withinSuffix = if (item.deliveryWithinDays > 0) " (Within ${item.deliveryWithinDays}d)" else ""
                    Text(
                        text = "Est. Delivery: ${DateKeyUtils.formatDisplay(item.estimatedDeliveryDate)}$withinSuffix",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextNebulaMuted
                    )
                }
                if (item.dueAmount > 0.0) {
                    Text(
                        text = "Due ${DateKeyUtils.formatCurrency(item.dueAmount)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFamily,
                        color = PrestigeGold
                    )
                }
            }

            if (item.daysRemaining >= 2) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = NeonCyan.copy(alpha = 0.8f),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "1-day alert scheduled for ${DateKeyUtils.formatDisplay(item.reminderTriggerDateKey)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}
