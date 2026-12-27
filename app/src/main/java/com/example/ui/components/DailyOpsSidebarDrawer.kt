package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.DateKeyUtils
import com.example.data.model.ItemCatalogUtils
import com.example.ui.theme.CosmicNavySurface
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.GlassNavyElevated
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.PrestigeGold
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted

enum class SidebarDestination {
    OVERVIEW,
    ORDERS,
    PRODUCTION,
    DAILY_PRODUCTION,
    RAW_MATERIAL,
    QC,
    DELIVERY,
    BANK_MOBILE,
    ITEMS,
    CUSTOMERS,
    REGULAR_PRICE,
    DUE_LIST,
    REPORTS,
    BACKUP_DRIVE,
    AI_TOOLS,
    SECURITY_VAULT
}

@Composable
fun DailyOpsSidebarContent(
    userEmail: String?,
    userName: String?,
    activeDestination: SidebarDestination,
    showAllDates: Boolean,
    ordersCount: Int,
    batchesCount: Int,
    dailyProdDueCount: Int = 0,
    rawMaterialCount: Int = 0,
    qcReadyItemsCount: Int = 0,
    deliveriesCount: Int,
    bankMobileTxCount: Int = 0,
    bankMobileNetAmount: Double = 0.0,
    trackedItemsCount: Int,
    customersCount: Int,
    brandedPriceCount: Int,
    nonBrandedPriceCount: Int,
    dueOrdersCount: Int,
    unreadUrgentCount: Int,
    onCloseDrawer: () -> Unit,
    onSelectDestination: (SidebarDestination) -> Unit,
    onAddOrder: () -> Unit,
    onAddProduction: () -> Unit,
    onAddDailyProduction: () -> Unit = {},
    onAddRawMaterial: () -> Unit = {},
    onAddQc: () -> Unit = {},
    onAddCustomer: () -> Unit,
    onAddExpense: () -> Unit = {},
    onAddRegularPrice: (brandType: String) -> Unit,
    onOpenNotifications: () -> Unit,
    onToggleAllDates: () -> Unit,
    onSignOutConfirmed: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSignOutDialog by remember { mutableStateOf(false) }

    ModalDrawerSheet(
        drawerContainerColor = CosmicNavySurface,
        drawerContentColor = TextIcePrimary,
        modifier = modifier
            .widthIn(min = 276.dp, max = 316.dp)
            .fillMaxHeight()
            .testTag("sidebar_drawer_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Drawer Branding & Close Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "DailyOps Menu",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextIcePrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = NeonBlue.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = NeonCyan,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = userName?.takeIf { it.isNotBlank() } ?: userEmail ?: "Operations Account",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextNebulaMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onCloseDrawer,
                    modifier = Modifier.testTag("close_sidebar_drawer_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close sidebar menu",
                        tint = TextNebulaMuted
                    )
                }
            }

            HorizontalDivider(
                color = GlassNavyElevated,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            // 1. Main Screens / Sections
            DrawerSectionLabel("NAVIGATION")

            SidebarMenuItem(
                label = "Dashboard",
                icon = Icons.Outlined.Dashboard,
                selected = activeDestination == SidebarDestination.OVERVIEW,
                accent = NeonCyan,
                onClick = { onSelectDestination(SidebarDestination.OVERVIEW) },
                testTag = "drawer_nav_overview"
            )
            SidebarMenuItem(
                label = "Orders",
                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                selected = activeDestination == SidebarDestination.ORDERS,
                badge = ordersCount.toString(),
                accent = NeonCyan,
                onClick = { onSelectDestination(SidebarDestination.ORDERS) },
                testTag = "drawer_nav_orders"
            )
            SidebarMenuItem(
                label = "Production",
                icon = Icons.Outlined.Factory,
                selected = activeDestination == SidebarDestination.PRODUCTION,
                badge = batchesCount.toString(),
                accent = CyberPurple,
                onClick = { onSelectDestination(SidebarDestination.PRODUCTION) },
                testTag = "drawer_nav_production"
            )
            SidebarMenuItem(
                label = "Daily Production",
                icon = Icons.Outlined.PrecisionManufacturing,
                selected = activeDestination == SidebarDestination.DAILY_PRODUCTION,
                badge = if (dailyProdDueCount > 0) "$dailyProdDueCount Pool" else "0",
                accent = NeonEmerald,
                onClick = { onSelectDestination(SidebarDestination.DAILY_PRODUCTION) },
                testTag = "drawer_nav_daily_production"
            )
            SidebarMenuItem(
                label = "Raw Material",
                icon = Icons.Outlined.Inventory2,
                selected = activeDestination == SidebarDestination.RAW_MATERIAL,
                badge = rawMaterialCount.toString(),
                accent = PrestigeGold,
                onClick = { onSelectDestination(SidebarDestination.RAW_MATERIAL) },
                testTag = "drawer_nav_raw_material"
            )
            SidebarMenuItem(
                label = "QC & Pack",
                icon = Icons.Outlined.Verified,
                selected = activeDestination == SidebarDestination.QC,
                badge = if (qcReadyItemsCount > 0) "$qcReadyItemsCount Ready" else "0",
                accent = NeonEmerald,
                onClick = { onSelectDestination(SidebarDestination.QC) },
                testTag = "drawer_nav_qc"
            )
            SidebarMenuItem(
                label = "Delivery",
                icon = Icons.Outlined.LocalShipping,
                selected = activeDestination == SidebarDestination.DELIVERY,
                badge = deliveriesCount.toString(),
                accent = NeonBlue,
                onClick = { onSelectDestination(SidebarDestination.DELIVERY) },
                testTag = "drawer_nav_delivery"
            )
            SidebarMenuItem(
                label = "Bank & Mobile",
                icon = Icons.Outlined.AccountBalance,
                selected = activeDestination == SidebarDestination.BANK_MOBILE,
                badge = if (bankMobileTxCount > 0) DateKeyUtils.formatCurrency(bankMobileNetAmount) else "0",
                accent = NeonCyan,
                onClick = { onSelectDestination(SidebarDestination.BANK_MOBILE) },
                testTag = "drawer_nav_bank_mobile"
            )
            SidebarMenuItem(
                label = "Items",
                icon = Icons.Outlined.Inventory2,
                selected = activeDestination == SidebarDestination.ITEMS,
                badge = trackedItemsCount.toString(),
                accent = NeonEmerald,
                onClick = { onSelectDestination(SidebarDestination.ITEMS) },
                testTag = "drawer_nav_items"
            )
            SidebarMenuItem(
                label = "Customers",
                icon = Icons.Outlined.People,
                selected = activeDestination == SidebarDestination.CUSTOMERS,
                badge = customersCount.toString(),
                accent = PrestigeGold,
                onClick = { onSelectDestination(SidebarDestination.CUSTOMERS) },
                testTag = "drawer_nav_customers"
            )
            SidebarMenuItem(
                label = "Regular Price",
                icon = Icons.Outlined.Sell,
                selected = activeDestination == SidebarDestination.REGULAR_PRICE,
                badge = "${brandedPriceCount}B / ${nonBrandedPriceCount}N",
                accent = NeonEmerald,
                onClick = { onSelectDestination(SidebarDestination.REGULAR_PRICE) },
                testTag = "drawer_nav_regular_price"
            )

            HorizontalDivider(
                color = GlassNavyElevated,
                modifier = Modifier.padding(vertical = 6.dp)
            )

            // 2. Quick Create Actions (All "+ New" buttons consolidated here)
            DrawerSectionLabel("CREATE NEW")

            SidebarMenuItem(
                label = "+ New Order",
                icon = Icons.Outlined.AddCircleOutline,
                selected = false,
                accent = NeonCyan,
                onClick = onAddOrder,
                testTag = "drawer_action_add_order"
            )
            SidebarMenuItem(
                label = "+ New Production Batch",
                icon = Icons.Outlined.Factory,
                selected = false,
                accent = CyberPurple,
                onClick = onAddProduction,
                testTag = "drawer_action_add_production"
            )
            SidebarMenuItem(
                label = "+ New Daily Production",
                icon = Icons.Outlined.PrecisionManufacturing,
                selected = false,
                accent = NeonEmerald,
                onClick = onAddDailyProduction,
                testTag = "drawer_action_add_daily_production"
            )
            SidebarMenuItem(
                label = "+ Raw Material IN/OUT",
                icon = Icons.Outlined.Inventory2,
                selected = false,
                accent = PrestigeGold,
                onClick = onAddRawMaterial,
                testTag = "drawer_action_add_raw_material"
            )
            SidebarMenuItem(
                label = "+ Log QC & Pack",
                icon = Icons.Outlined.Verified,
                selected = false,
                accent = NeonEmerald,
                onClick = onAddQc,
                testTag = "drawer_action_add_qc"
            )
            SidebarMenuItem(
                label = "+ New Customer",
                icon = Icons.Outlined.PersonAdd,
                selected = false,
                accent = PrestigeGold,
                onClick = onAddCustomer,
                testTag = "drawer_action_add_customer"
            )
            SidebarMenuItem(
                label = "+ New Daily Expense",
                icon = Icons.Outlined.Payments,
                selected = false,
                accent = NeonRose,
                onClick = onAddExpense,
                testTag = "drawer_action_add_expense"
            )
            SidebarMenuItem(
                label = "+ Add Branded Price",
                icon = Icons.Outlined.Verified,
                selected = false,
                accent = NeonCyan,
                onClick = { onAddRegularPrice(ItemCatalogUtils.BRANDED) },
                testTag = "drawer_action_add_branded_price"
            )
            SidebarMenuItem(
                label = "+ Add Non Branded Price",
                icon = Icons.Outlined.Category,
                selected = false,
                accent = PrestigeGold,
                onClick = { onAddRegularPrice(ItemCatalogUtils.NON_BRANDED) },
                testTag = "drawer_action_add_non_branded_price"
            )

            HorizontalDivider(
                color = GlassNavyElevated,
                modifier = Modifier.padding(vertical = 6.dp)
            )

            // 3. Tools, Finance & Alerts
            DrawerSectionLabel("TOOLS & FINANCE")

            SidebarMenuItem(
                label = "Due List & Collection",
                icon = Icons.Outlined.Payments,
                selected = activeDestination == SidebarDestination.DUE_LIST,
                badge = if (dueOrdersCount > 0) "$dueOrdersCount Due" else "Settled",
                accent = if (dueOrdersCount > 0) PrestigeGold else NeonEmerald,
                onClick = { onSelectDestination(SidebarDestination.DUE_LIST) },
                testTag = "drawer_nav_due_list"
            )
            SidebarMenuItem(
                label = "Reports & Export",
                icon = Icons.Outlined.Assessment,
                selected = activeDestination == SidebarDestination.REPORTS,
                badge = "PDF/XLS",
                accent = PrestigeGold,
                onClick = { onSelectDestination(SidebarDestination.REPORTS) },
                testTag = "drawer_nav_reports"
            )
            SidebarMenuItem(
                label = "Backup & Drive",
                icon = Icons.Outlined.CloudUpload,
                selected = activeDestination == SidebarDestination.BACKUP_DRIVE,
                badge = "Device+Drive",
                accent = NeonEmerald,
                onClick = { onSelectDestination(SidebarDestination.BACKUP_DRIVE) },
                testTag = "drawer_nav_backup_drive"
            )
            SidebarMenuItem(
                label = "Delivery Notifications",
                icon = if (unreadUrgentCount > 0) Icons.Filled.NotificationsActive else Icons.Outlined.Notifications,
                selected = false,
                badge = if (unreadUrgentCount > 0) "$unreadUrgentCount Urgent" else null,
                accent = if (unreadUrgentCount > 0) NeonRose else NeonCyan,
                onClick = onOpenNotifications,
                testTag = "drawer_action_notifications"
            )
            SidebarMenuItem(
                label = "AI Tools Hub",
                icon = Icons.Outlined.AutoAwesome,
                selected = activeDestination == SidebarDestination.AI_TOOLS,
                accent = NeonCyan,
                onClick = { onSelectDestination(SidebarDestination.AI_TOOLS) },
                testTag = "drawer_nav_ai_hub"
            )
            SidebarMenuItem(
                label = "3D Security Vault",
                icon = Icons.Outlined.Fingerprint,
                selected = activeDestination == SidebarDestination.SECURITY_VAULT,
                accent = CyberPurple,
                onClick = { onSelectDestination(SidebarDestination.SECURITY_VAULT) },
                testTag = "drawer_nav_security_vault"
            )

            HorizontalDivider(
                color = GlassNavyElevated,
                modifier = Modifier.padding(vertical = 6.dp)
            )

            // 4. Filter & Account
            DrawerSectionLabel("CONTROLS & ACCOUNT")

            SidebarMenuItem(
                label = if (showAllDates) "Show Selected Date Only" else "Show All Dates",
                icon = Icons.Outlined.CalendarMonth,
                selected = showAllDates,
                badge = if (showAllDates) "ALL" else "DAY",
                accent = NeonBlue,
                onClick = onToggleAllDates,
                testTag = "drawer_action_toggle_dates"
            )
            SidebarMenuItem(
                label = "Sign Out",
                icon = Icons.AutoMirrored.Outlined.Logout,
                selected = false,
                accent = NeonRose,
                onClick = { showSignOutDialog = true },
                testTag = "drawer_action_sign_out"
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            containerColor = CosmicNavySurface,
            title = { Text("Sign out of DailyOps?", color = TextIcePrimary) },
            text = {
                Text(
                    "Your orders, production batches, regular prices, and delivery records stay safely encrypted and synced in the cloud.",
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

@Composable
private fun DrawerSectionLabel(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Bold,
        color = TextNebulaMuted,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
    )
}

@Composable
private fun SidebarMenuItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    badge: String? = null
) {
    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        selected = selected,
        onClick = onClick,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else accent.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp)
            )
        },
        badge = badge?.let { badgeText ->
            {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        },
        shape = RoundedCornerShape(14.dp),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = accent.copy(alpha = 0.16f),
            unselectedContainerColor = Color.Transparent,
            selectedIconColor = accent,
            unselectedIconColor = accent.copy(alpha = 0.85f),
            selectedTextColor = TextIcePrimary,
            unselectedTextColor = TextIcePrimary
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}
