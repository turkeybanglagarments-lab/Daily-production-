package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryStatus
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductionStatus
import com.example.ui.theme.CosmicNavySurface
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.GlassNavyElevated
import com.example.ui.theme.GlassNavySurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonRose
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
fun DailyOpsTopHeader(
    userEmail: String?,
    userName: String?,
    unreadNotificationsCount: Int = 0,
    onOpenNotifications: () -> Unit = {},
    onOpenReports: () -> Unit,
    onOpenAiHub: () -> Unit,
    onOpenSecurityVault: () -> Unit,
    onSignOutConfirmed: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSignOutDialog by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "DailyOps",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextIcePrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = NeonBlue.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                    contentColor = NeonCyan
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("app_version_badge")
                    )
                }
            }
            Text(
                text = userName?.takeIf { it.isNotBlank() } ?: userEmail ?: "Cyber Operations Hub",
                style = MaterialTheme.typography.bodySmall,
                color = TextNebulaMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Delivery Notifications Bell IconButton (48dp touch target)
            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier.testTag("header_notifications_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    if (unreadNotificationsCount > 0) {
                                        listOf(PrestigeGold.copy(0.26f), NeonRose.copy(0.24f))
                                    } else {
                                        listOf(NeonCyan.copy(0.18f), NeonBlue.copy(0.18f))
                                    }
                                )
                            )
                            .border(
                                1.dp,
                                if (unreadNotificationsCount > 0) PrestigeGold.copy(alpha = 0.85f)
                                else NeonCyan.copy(alpha = 0.5f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (unreadNotificationsCount > 0) {
                                Icons.Filled.NotificationsActive
                            } else {
                                Icons.Outlined.Notifications
                            },
                            contentDescription = if (unreadNotificationsCount > 0) {
                                "Open Delivery Notifications ($unreadNotificationsCount active)"
                            } else {
                                "Open Delivery Notifications"
                            },
                            tint = if (unreadNotificationsCount > 0) PrestigeGold else NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (unreadNotificationsCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = NeonRose,
                            border = BorderStroke(1.dp, CosmicNavySurface),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .testTag("header_notifications_badge")
                        ) {
                            Text(
                                text = if (unreadNotificationsCount > 9) "9+" else unreadNotificationsCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextIcePrimary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.dp)
                            )
                        }
                    }
                }
            }

            // Reports & Export Hub IconButton (48dp touch target)
            IconButton(
                onClick = onOpenReports,
                modifier = Modifier.testTag("header_reports_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(NeonCyan.copy(0.24f), NeonBlue.copy(0.24f))
                            )
                        )
                        .border(1.dp, NeonCyan.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Assessment,
                        contentDescription = "Open Reports & Export",
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // AI Tools Hub Quick Trigger (48dp touch target)
            Surface(
                onClick = onOpenAiHub,
                shape = RoundedCornerShape(12.dp),
                color = CyberPurple.copy(alpha = 0.24f),
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(listOf(NeonCyan.copy(0.75f), CyberPurple.copy(0.85f)))
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("header_ai_hub_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = "Open AI Tools Hub",
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "AI",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextIcePrimary
                    )
                }
            }

            // 3D Holographic Security Vault IconButton (48dp touch target)
            IconButton(
                onClick = onOpenSecurityVault,
                modifier = Modifier.testTag("header_security_vault_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(NeonBlue.copy(0.28f), CyberPurple.copy(0.28f))
                            )
                        )
                        .border(1.dp, NeonCyan.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Fingerprint,
                        contentDescription = "Open 3D Security Vault",
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            IconButton(
                onClick = { showSignOutDialog = true },
                modifier = Modifier.testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = "Sign out",
                    tint = TextNebulaMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = CosmicNavySurface,
            title = { Text("Sign out of DailyOps?", color = TextIcePrimary) },
            text = {
                Text(
                    "Your orders, production batches, and delivery records stay safely encrypted and synced in the cloud.",
                    color = TextNebulaMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        onSignOutConfirmed()
                    },
                    modifier = Modifier.testTag("confirm_sign_out_button")
                ) {
                    Text("Sign Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateNavigatorBar(
    selectedDateKey: String,
    showAllDates: Boolean,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onDateSelected: (String) -> Unit,
    onToggleAllDates: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = GlassNavySurface.copy(alpha = 0.78f),
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(listOf(NeonBlue.copy(0.45f), CyberPurple.copy(0.45f)))
            ),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onPreviousDay,
                    modifier = Modifier.testTag("prev_day_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous day",
                        tint = NeonCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clickable { showPicker = true }
                        .padding(vertical = 8.dp)
                        .testTag("date_picker_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showAllDates) "All Dates" else DateKeyUtils.formatDisplay(selectedDateKey),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextIcePrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onNextDay,
                    modifier = Modifier.testTag("next_day_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next day",
                        tint = NeonCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        FilterChip(
            selected = showAllDates,
            onClick = onToggleAllDates,
            label = { Text("All", style = MaterialTheme.typography.labelMedium) },
            colors = FilterChipDefaults.filterChipColors(
                containerColor = GlassNavySurface.copy(alpha = 0.78f),
                labelColor = TextNebulaMuted,
                selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                selectedLabelColor = NeonCyan
            ),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = showAllDates,
                borderColor = GlassNavyElevated,
                selectedBorderColor = NeonCyan
            ),
            modifier = Modifier.testTag("toggle_all_dates_chip")
        )
    }

    if (showPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toUtcMillis(selectedDateKey)
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onDateSelected(DateKeyUtils.fromUtcMillis(millis))
                        }
                        showPicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
fun SearchFieldBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = TextNebulaMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Clear search",
                        tint = TextNebulaMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = GlassNavySurface.copy(alpha = 0.8f),
            unfocusedContainerColor = CosmicNavySurface.copy(alpha = 0.78f),
            focusedBorderColor = NeonCyan,
            unfocusedBorderColor = GlassNavyElevated,
            focusedTextColor = TextIcePrimary,
            unfocusedTextColor = TextIcePrimary
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("search_input")
    )
}

@Composable
fun StatusBadge(
    label: String,
    bgColor: Color,
    fgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = bgColor,
        contentColor = fgColor,
        border = BorderStroke(0.8.dp, fgColor.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun orderStatusColors(status: OrderStatus): Pair<Color, Color> = when (status) {
    OrderStatus.PENDING -> StatusWarningBg to StatusWarningFg
    OrderStatus.IN_PRODUCTION -> StatusInfoBg to StatusInfoFg
    OrderStatus.READY -> StatusSuccessBg to StatusSuccessFg
    OrderStatus.CANCELLED -> StatusDangerBg to StatusDangerFg
}

@Composable
fun paymentStatusColors(status: PaymentStatus): Pair<Color, Color> = when (status) {
    PaymentStatus.UNPAID -> StatusDangerBg to StatusDangerFg
    PaymentStatus.PARTIAL -> StatusWarningBg to StatusWarningFg
    PaymentStatus.PAID -> StatusSuccessBg to StatusSuccessFg
}

@Composable
fun productionStatusColors(status: ProductionStatus): Pair<Color, Color> = when (status) {
    ProductionStatus.PLANNED -> StatusWarningBg to StatusWarningFg
    ProductionStatus.IN_PROGRESS -> StatusInfoBg to StatusInfoFg
    ProductionStatus.COMPLETED -> StatusSuccessBg to StatusSuccessFg
}

@Composable
fun deliveryStatusColors(status: DeliveryStatus): Pair<Color, Color> = when (status) {
    DeliveryStatus.PENDING -> StatusWarningBg to StatusWarningFg
    DeliveryStatus.OUT_FOR_DELIVERY -> StatusInfoBg to StatusInfoFg
    DeliveryStatus.DELIVERED -> StatusSuccessBg to StatusSuccessFg
    DeliveryStatus.FAILED -> StatusDangerBg to StatusDangerFg
}

@Composable
fun EmptyLedgerCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassNeonCard(
        modifier = modifier.fillMaxWidth(),
        borderStart = NeonCyan.copy(alpha = 0.55f),
        borderEnd = CyberPurple.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_cyber_hero_1797676445946),
                contentDescription = "Futuristic operations workspace",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .border(
                        1.dp,
                        NeonCyan.copy(alpha = 0.35f),
                        MaterialTheme.shapes.medium
                    )
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextIcePrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextNebulaMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            FuturisticGradientButton(
                text = actionLabel,
                onClick = onActionClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("empty_state_add_button")
            )
        }
    }
}
