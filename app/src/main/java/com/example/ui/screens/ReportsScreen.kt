package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DateKeyUtils
import com.example.reports.ReportCustomerOption
import com.example.reports.ReportDataBuilder
import com.example.reports.ReportExportFormat
import com.example.reports.ReportItemOption
import com.example.reports.ReportMode
import com.example.reports.ReportShareAndSaveHelper
import com.example.ui.components.BackSubheaderButton
import com.example.ui.components.BackToHome3DButton
import com.example.ui.components.Floating3DIconBadge
import com.example.ui.components.FuturisticGradientButton
import com.example.ui.components.GlassNeonCard
import com.example.ui.theme.CosmicNavySurface
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.DeepNavyBg
import com.example.ui.theme.GlassNavyElevated
import com.example.ui.theme.GlassNavySurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.PrestigeGold
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted
import com.example.ui.viewmodel.DailyOpsDashboardUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private enum class DateTargetField {
    DAILY,
    RANGE_START,
    RANGE_END
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    dashboard: DailyOpsDashboardUi,
    onShowMessage: (String) -> Unit,
    onBackToHome: () -> Unit,
    initialCustomerKey: String? = null,
    initialItemKey: String? = null,
    initialMode: ReportMode? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedMode by rememberSaveable { mutableStateOf(initialMode ?: ReportMode.DAILY_WISE) }
    var shareFormat by rememberSaveable { mutableStateOf(ReportExportFormat.PDF) }
    var dailyDateKey by rememberSaveable(dashboard.selectedDateKey) { mutableStateOf(dashboard.selectedDateKey) }
    var rangeStartKey by rememberSaveable { mutableStateOf(DateKeyUtils.shiftDays(DateKeyUtils.todayKey(), -6)) }
    var rangeEndKey by rememberSaveable { mutableStateOf(DateKeyUtils.todayKey()) }
    var filterQuery by rememberSaveable { mutableStateOf("") }
    var selectedCustomerKey by rememberSaveable { mutableStateOf(initialCustomerKey) }
    var selectedItemKey by rememberSaveable { mutableStateOf(initialItemKey) }
    var customerUseDateRange by rememberSaveable { mutableStateOf(false) }
    var itemUseDateRange by rememberSaveable { mutableStateOf(false) }
    var showCustomerPickerSheet by remember { mutableStateOf(false) }
    var showItemPickerSheet by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialCustomerKey, initialItemKey, initialMode) {
        if (initialCustomerKey != null) {
            selectedCustomerKey = initialCustomerKey
            filterQuery = ""
        }
        if (initialItemKey != null) {
            selectedItemKey = initialItemKey
            filterQuery = ""
        }
        if (initialMode != null) {
            selectedMode = initialMode
        }
    }

    var activeDateField by remember { mutableStateOf<DateTargetField?>(null) }
    var pendingSafSourceFile by remember { mutableStateOf<File?>(null) }

    val safCreateDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri: Uri? ->
        val src = pendingSafSourceFile
        pendingSafSourceFile = null
        if (uri != null && src != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    ReportShareAndSaveHelper.copyFileToSafUri(context, src, uri)
                }
                res.onSuccess { msg ->
                    statusBanner = msg
                    onShowMessage(msg)
                }.onFailure { err ->
                    val errMsg = err.localizedMessage ?: "Failed to save file"
                    statusBanner = errMsg
                    onShowMessage(errMsg)
                }
            }
        }
    }

    val customerOptions = remember(
        dashboard.allCustomers,
        dashboard.allOrders,
        dashboard.allProductions,
        dashboard.allDeliveries
    ) {
        ReportDataBuilder.collectCustomerOptions(
            allCustomers = dashboard.allCustomers,
            allOrders = dashboard.allOrders,
            allProductions = dashboard.allProductions,
            allDeliveries = dashboard.allDeliveries
        )
    }

    val selectedCustomerOption = remember(selectedCustomerKey, customerOptions) {
        selectedCustomerKey?.let { key -> customerOptions.firstOrNull { it.key == key } }
    }

    val itemOptions = remember(
        dashboard.allOrders,
        dashboard.allProductions,
        dashboard.allDeliveries
    ) {
        ReportDataBuilder.collectItemOptions(
            allOrders = dashboard.allOrders,
            allProductions = dashboard.allProductions,
            allDeliveries = dashboard.allDeliveries
        )
    }

    val selectedItemOption = remember(selectedItemKey, itemOptions) {
        selectedItemKey?.let { key -> itemOptions.firstOrNull { it.key == key } }
    }

    val reportDoc = remember(
        selectedMode,
        dailyDateKey,
        rangeStartKey,
        rangeEndKey,
        filterQuery,
        selectedCustomerKey,
        selectedCustomerOption,
        customerUseDateRange,
        selectedItemKey,
        selectedItemOption,
        itemUseDateRange,
        dashboard.allOrders,
        dashboard.allProductions,
        dashboard.allDeliveries
    ) {
        ReportDataBuilder.build(
            mode = selectedMode,
            selectedDateKey = dailyDateKey,
            startDateKey = rangeStartKey,
            endDateKey = rangeEndKey,
            filterQuery = filterQuery,
            allOrders = dashboard.allOrders,
            allProductions = dashboard.allProductions,
            allDeliveries = dashboard.allDeliveries,
            selectedCustomerKey = selectedCustomerKey,
            selectedCustomerOption = selectedCustomerOption,
            customerUseDateRange = customerUseDateRange,
            selectedItemKey = selectedItemKey,
            selectedItemOption = selectedItemOption,
            itemUseDateRange = itemUseDateRange
        )
    }

    fun launchDownload(format: ReportExportFormat) {
        if (isExporting) return
        scope.launch {
            isExporting = true
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val file = ReportShareAndSaveHelper.generateFile(context, reportDoc, format)
                    ReportShareAndSaveHelper.downloadReport(
                        context = context,
                        sourceFile = file,
                        mimeType = format.mimeType,
                        onRequireSafPicker = { src, _ ->
                            pendingSafSourceFile = src
                            safCreateDocLauncher.launch(src.name)
                        }
                    ).getOrThrow()
                }
            }
            isExporting = false
            result.onSuccess { msg ->
                statusBanner = msg
                onShowMessage(msg)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Download failed"
                statusBanner = msg
                onShowMessage(msg)
            }
        }
    }

    fun launchPrint() {
        if (isExporting) return
        scope.launch {
            isExporting = true
            val fileResult = withContext(Dispatchers.IO) {
                runCatching {
                    ReportShareAndSaveHelper.generateFile(context, reportDoc, ReportExportFormat.PDF)
                }
            }
            isExporting = false
            fileResult.onSuccess { pdfFile ->
                ReportShareAndSaveHelper.printPdf(
                    context = context,
                    pdfFile = pdfFile,
                    jobTitle = "DailyOps - ${reportDoc.title}"
                ).onSuccess {
                    statusBanner = "Print dialog opened for ${pdfFile.name}"
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "Print failed"
                    statusBanner = msg
                    onShowMessage(msg)
                }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Could not prepare PDF for printing"
                statusBanner = msg
                onShowMessage(msg)
            }
        }
    }

    fun launchEmail() {
        if (isExporting) return
        scope.launch {
            isExporting = true
            val fileResult = withContext(Dispatchers.IO) {
                runCatching {
                    ReportShareAndSaveHelper.generateFile(context, reportDoc, shareFormat)
                }
            }
            isExporting = false
            fileResult.onSuccess { file ->
                ReportShareAndSaveHelper.sendViaEmail(
                    context = context,
                    file = file,
                    mimeType = shareFormat.mimeType,
                    subject = "${reportDoc.title} • ${reportDoc.scopeLabel}",
                    body = reportDoc.textSummary
                ).onSuccess {
                    statusBanner = "Email prepared with ${file.name}"
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "No email app available"
                    statusBanner = msg
                    onShowMessage(msg)
                }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Failed to build report file"
                statusBanner = msg
                onShowMessage(msg)
            }
        }
    }

    fun launchWhatsApp(textOnly: Boolean = false) {
        if (isExporting) return
        if (textOnly) {
            ReportShareAndSaveHelper.shareBytesTextOnlyWhatsApp(context, reportDoc.textSummary)
                .onSuccess { statusBanner = "Opening WhatsApp with text summary" }
                .onFailure { err -> onShowMessage(err.localizedMessage ?: "Could not share to WhatsApp") }
            return
        }
        scope.launch {
            isExporting = true
            val fileResult = withContext(Dispatchers.IO) {
                runCatching {
                    ReportShareAndSaveHelper.generateFile(context, reportDoc, shareFormat)
                }
            }
            isExporting = false
            fileResult.onSuccess { file ->
                ReportShareAndSaveHelper.sendViaWhatsApp(
                    context = context,
                    file = file,
                    mimeType = shareFormat.mimeType,
                    summaryText = reportDoc.textSummary
                ).onSuccess { msg ->
                    statusBanner = msg
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "WhatsApp share failed"
                    statusBanner = msg
                    onShowMessage(msg)
                }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Failed to create attachment"
                statusBanner = msg
                onShowMessage(msg)
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("reports_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sub-header with Home Back button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BackSubheaderButton(onClick = onBackToHome)
                Spacer(modifier = Modifier.width(10.dp))
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Reports & Export",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextIcePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "PDF • Excel • Print • Email • WhatsApp",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Floating3DIconBadge(
                        icon = Icons.Outlined.Assessment,
                        size = 42.dp,
                        primaryGlow = PrestigeGold,
                        secondaryGlow = NeonCyan,
                        animateFloat = false
                    )
                }
            }
        }

        // 4 Report Modes Selector
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportMode.entries.forEach { mode ->
                    val selected = selectedMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedMode = mode
                            filterQuery = ""
                        },
                        label = {
                            Text(
                                text = mode.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = GlassNavySurface.copy(alpha = 0.78f),
                            labelColor = TextNebulaMuted,
                            selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                            selectedLabelColor = NeonCyan
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = GlassNavyElevated,
                            selectedBorderColor = NeonCyan
                        ),
                        modifier = Modifier.testTag("report_mode_${mode.name.lowercase()}")
                    )
                }
            }
        }

        // Mode-Specific Scope / Filter Controls
        item {
            GlassNeonCard(
                cornerRadius = 18.dp,
                borderStart = NeonBlue.copy(0.6f),
                borderEnd = CyberPurple.copy(0.55f),
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = buildString {
                                append(selectedMode.shortSubtitle)
                                selectedCustomerOption?.let { append(" • ${it.name}") }
                                selectedItemOption?.let { append(" • Item: ${it.itemName}") }
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${reportDoc.rows.size} row(s)",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFamily,
                            color = PrestigeGold
                        )
                    }

                    // Universal Customer Scope Selector (applies to ALL 4 report modes)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Customer Report Filter",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextNebulaMuted
                            )
                            if (selectedCustomerOption != null) {
                                TextButton(
                                    onClick = { selectedCustomerKey = null },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("report_customer_clear")
                                ) {
                                    Text("Show All Customers", color = PrestigeGold, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        Surface(
                            onClick = { showCustomerPickerSheet = true },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selectedCustomerOption != null) {
                                PrestigeGold.copy(alpha = 0.14f)
                            } else {
                                CosmicNavySurface.copy(alpha = 0.85f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selectedCustomerOption != null) PrestigeGold.copy(0.65f) else NeonCyan.copy(0.45f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("report_customer_picker_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (selectedCustomerOption != null) {
                                        Icons.Outlined.PersonOutline
                                    } else {
                                        Icons.Outlined.People
                                    },
                                    contentDescription = null,
                                    tint = if (selectedCustomerOption != null) PrestigeGold else NeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedCustomerOption?.name ?: "All Customers (Combined Report)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextIcePrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subText = if (selectedCustomerOption != null) {
                                        buildString {
                                            append(selectedCustomerOption.businessType.ifBlank { "Customer" })
                                            if (selectedCustomerOption.phone.isNotBlank()) {
                                                append(" • ${selectedCustomerOption.phone}")
                                            }
                                            append(" • ${selectedCustomerOption.ordersCount} orders")
                                        }
                                    } else {
                                        "Tap to view separate report for any customer"
                                    }
                                    Text(
                                        text = subText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selectedCustomerOption != null) PrestigeGold else TextNebulaMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.ExpandMore,
                                    contentDescription = "Choose customer",
                                    tint = if (selectedCustomerOption != null) PrestigeGold else NeonCyan
                                )
                            }
                        }

                        if (customerOptions.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                QuickSelectableChip(
                                    label = "All Customers",
                                    selected = selectedCustomerKey == null,
                                    onClick = { selectedCustomerKey = null }
                                )
                                customerOptions.take(12).forEach { cust ->
                                    QuickSelectableChip(
                                        label = cust.name,
                                        selected = selectedCustomerKey == cust.key,
                                        onClick = {
                                            selectedCustomerKey = if (selectedCustomerKey == cust.key) null else cust.key
                                            filterQuery = ""
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Individual Item Scope Selector ("Every Item Hishab" across all modes & Product Wise Ledger)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Item-Wise Accounting Filter",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextNebulaMuted
                            )
                            if (selectedItemOption != null) {
                                TextButton(
                                    onClick = { selectedItemKey = null },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("report_item_clear")
                                ) {
                                    Text("Show All Items", color = NeonCyan, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        Surface(
                            onClick = { showItemPickerSheet = true },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selectedItemOption != null) {
                                NeonCyan.copy(alpha = 0.14f)
                            } else {
                                CosmicNavySurface.copy(alpha = 0.85f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selectedItemOption != null) NeonCyan.copy(0.75f) else CyberPurple.copy(0.45f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("report_item_picker_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Inventory2,
                                    contentDescription = null,
                                    tint = if (selectedItemOption != null) NeonCyan else CyberPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedItemOption?.let { "${it.itemName} (${it.unit})" }
                                            ?: "All Items (Select Individual Item Ledger)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextIcePrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subText = if (selectedItemOption != null) {
                                        "${selectedItemOption.ordersCount} order(s) • Net Bal ${DateKeyUtils.formatCurrency(selectedItemOption.netAccountBalance)} • Own Courier ${DateKeyUtils.formatCurrency(selectedItemOption.companyCourierCharge)}"
                                    } else {
                                        "Tap to view separate accounting for any individual item"
                                    }
                                    Text(
                                        text = subText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selectedItemOption != null) NeonCyan else TextNebulaMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.ExpandMore,
                                    contentDescription = "Choose item",
                                    tint = if (selectedItemOption != null) NeonCyan else CyberPurple
                                )
                            }
                        }

                        if (itemOptions.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                QuickSelectableChip(
                                    label = "All Items",
                                    selected = selectedItemKey == null,
                                    onClick = { selectedItemKey = null }
                                )
                                itemOptions.take(12).forEach { opt ->
                                    QuickSelectableChip(
                                        label = "${opt.itemName} (${opt.unit})",
                                        selected = selectedItemKey == opt.key,
                                        onClick = {
                                            if (selectedItemKey == opt.key) {
                                                selectedItemKey = null
                                            } else {
                                                selectedItemKey = opt.key
                                                selectedMode = ReportMode.PRODUCT_WISE
                                                filterQuery = ""
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    when (selectedMode) {
                        ReportMode.DAILY_WISE -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(onClick = { dailyDateKey = DateKeyUtils.shiftDays(dailyDateKey, -1) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Previous day",
                                        tint = NeonCyan
                                    )
                                }
                                Surface(
                                    onClick = { activeDateField = DateTargetField.DAILY },
                                    shape = RoundedCornerShape(12.dp),
                                    color = CosmicNavySurface.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, NeonCyan.copy(0.5f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CalendarMonth,
                                            contentDescription = null,
                                            tint = NeonCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = DateKeyUtils.formatDisplay(dailyDateKey),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextIcePrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(onClick = { dailyDateKey = DateKeyUtils.shiftDays(dailyDateKey, 1) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Next day",
                                        tint = NeonCyan
                                    )
                                }
                            }
                            ReportFilterBox(
                                query = filterQuery,
                                placeholder = "Optional filter: customer or item...",
                                onQueryChange = { filterQuery = it }
                            )
                        }

                        ReportMode.DATE_WISE -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DateRangeChipButton(
                                    label = "From",
                                    dateKey = rangeStartKey,
                                    onClick = { activeDateField = DateTargetField.RANGE_START },
                                    modifier = Modifier.weight(1f)
                                )
                                DateRangeChipButton(
                                    label = "To",
                                    dateKey = rangeEndKey,
                                    onClick = { activeDateField = DateTargetField.RANGE_END },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val today = DateKeyUtils.todayKey()
                                QuickRangeChip("Today") {
                                    rangeStartKey = today
                                    rangeEndKey = today
                                }
                                QuickRangeChip("Last 7 Days") {
                                    rangeStartKey = DateKeyUtils.shiftDays(today, -6)
                                    rangeEndKey = today
                                }
                                QuickRangeChip("Last 30 Days") {
                                    rangeStartKey = DateKeyUtils.shiftDays(today, -29)
                                    rangeEndKey = today
                                }
                                QuickRangeChip("All Time") {
                                    rangeStartKey = "2020-01-01"
                                    rangeEndKey = DateKeyUtils.shiftDays(today, 30)
                                }
                            }
                        }

                        ReportMode.CUSTOMER_WISE -> {
                            if (selectedCustomerOption != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    QuickSelectableChip(
                                        label = "All Time",
                                        selected = !customerUseDateRange,
                                        onClick = { customerUseDateRange = false }
                                    )
                                    QuickSelectableChip(
                                        label = "Date Range",
                                        selected = customerUseDateRange,
                                        onClick = { customerUseDateRange = true }
                                    )
                                }
                                if (customerUseDateRange) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        DateRangeChipButton(
                                            label = "From",
                                            dateKey = rangeStartKey,
                                            onClick = { activeDateField = DateTargetField.RANGE_START },
                                            modifier = Modifier.weight(1f)
                                        )
                                        DateRangeChipButton(
                                            label = "To",
                                            dateKey = rangeEndKey,
                                            onClick = { activeDateField = DateTargetField.RANGE_END },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val today = DateKeyUtils.todayKey()
                                        QuickRangeChip("Today") {
                                            rangeStartKey = today
                                            rangeEndKey = today
                                        }
                                        QuickRangeChip("Last 7 Days") {
                                            rangeStartKey = DateKeyUtils.shiftDays(today, -6)
                                            rangeEndKey = today
                                        }
                                        QuickRangeChip("Last 30 Days") {
                                            rangeStartKey = DateKeyUtils.shiftDays(today, -29)
                                            rangeEndKey = today
                                        }
                                    }
                                }
                                ReportFilterBox(
                                    query = filterQuery,
                                    placeholder = "Filter items inside ${selectedCustomerOption.name}'s report...",
                                    onQueryChange = { filterQuery = it }
                                )
                            } else {
                                ReportFilterBox(
                                    query = filterQuery,
                                    placeholder = "Filter customer list by name or phone...",
                                    onQueryChange = { filterQuery = it }
                                )
                            }
                        }

                        ReportMode.PRODUCT_WISE -> {
                            if (selectedItemOption != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    QuickSelectableChip(
                                        label = "All Time",
                                        selected = !itemUseDateRange,
                                        onClick = { itemUseDateRange = false }
                                    )
                                    QuickSelectableChip(
                                        label = "Date Range",
                                        selected = itemUseDateRange,
                                        onClick = { itemUseDateRange = true }
                                    )
                                }
                                if (itemUseDateRange) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        DateRangeChipButton(
                                            label = "From",
                                            dateKey = rangeStartKey,
                                            onClick = { activeDateField = DateTargetField.RANGE_START },
                                            modifier = Modifier.weight(1f)
                                        )
                                        DateRangeChipButton(
                                            label = "To",
                                            dateKey = rangeEndKey,
                                            onClick = { activeDateField = DateTargetField.RANGE_END },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val today = DateKeyUtils.todayKey()
                                        QuickRangeChip("Today") {
                                            rangeStartKey = today
                                            rangeEndKey = today
                                        }
                                        QuickRangeChip("Last 7 Days") {
                                            rangeStartKey = DateKeyUtils.shiftDays(today, -6)
                                            rangeEndKey = today
                                        }
                                        QuickRangeChip("Last 30 Days") {
                                            rangeStartKey = DateKeyUtils.shiftDays(today, -29)
                                            rangeEndKey = today
                                        }
                                    }
                                }
                                ReportFilterBox(
                                    query = filterQuery,
                                    placeholder = "Filter customer, courier or challan inside ${selectedItemOption.itemName}...",
                                    onQueryChange = { filterQuery = it }
                                )
                            } else {
                                ReportFilterBox(
                                    query = filterQuery,
                                    placeholder = "Filter by product / item name...",
                                    onQueryChange = { filterQuery = it }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Export & Share Action Hub (PDF, Excel, Print, Email, WhatsApp, Download)
        item {
            GlassNeonCard(
                cornerRadius = 20.dp,
                borderStart = PrestigeGold.copy(0.7f),
                borderEnd = NeonCyan.copy(0.7f),
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Export, Print & Share",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextIcePrimary
                        )
                        // Share Attachment Format Toggle (PDF vs Excel)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReportExportFormat.entries.forEach { fmt ->
                                val selected = shareFormat == fmt
                                FilterChip(
                                    selected = selected,
                                    onClick = { shareFormat = fmt },
                                    label = {
                                        Text(
                                            text = if (fmt == ReportExportFormat.PDF) "PDF" else "Excel",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = CosmicNavySurface,
                                        labelColor = TextNebulaMuted,
                                        selectedContainerColor = PrestigeGold.copy(alpha = 0.24f),
                                        selectedLabelColor = PrestigeGold
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = GlassNavyElevated,
                                        selectedBorderColor = PrestigeGold
                                    )
                                )
                            }
                        }
                    }

                    // Download PDF & Download Excel buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FuturisticGradientButton(
                            text = if (isExporting) "Working..." else "Download PDF",
                            icon = Icons.Outlined.PictureAsPdf,
                            enabled = !isExporting,
                            gradientColors = listOf(NeonRose, CyberPurple),
                            contentColor = Color.White,
                            cornerRadius = 14.dp,
                            onClick = { launchDownload(ReportExportFormat.PDF) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("download_pdf_button")
                        )
                        FuturisticGradientButton(
                            text = if (isExporting) "Working..." else "Download Excel",
                            icon = Icons.Outlined.TableChart,
                            enabled = !isExporting,
                            gradientColors = listOf(NeonEmerald, NeonCyan),
                            contentColor = Color(0xFF04141D),
                            cornerRadius = 14.dp,
                            onClick = { launchDownload(ReportExportFormat.EXCEL) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("download_excel_button")
                        )
                    }

                    // Print, Email, WhatsApp row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReportActionTile(
                            icon = Icons.Outlined.Print,
                            label = "Print",
                            accent = NeonCyan,
                            enabled = !isExporting,
                            onClick = { launchPrint() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("print_report_button")
                        )
                        ReportActionTile(
                            icon = Icons.Outlined.Email,
                            label = "Email (${if (shareFormat == ReportExportFormat.PDF) "PDF" else "XLSX"})",
                            accent = NeonBlue,
                            enabled = !isExporting,
                            onClick = { launchEmail() },
                            modifier = Modifier
                                .weight(1.15f)
                                .testTag("email_report_button")
                        )
                        ReportActionTile(
                            icon = Icons.AutoMirrored.Outlined.Send,
                            label = "WhatsApp",
                            accent = NeonEmerald,
                            enabled = !isExporting,
                            onClick = { launchWhatsApp(textOnly = false) },
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("whatsapp_report_button")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Email & WhatsApp attach ${shareFormat.label}.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextNebulaMuted
                        )
                        TextButton(
                            onClick = { launchWhatsApp(textOnly = true) },
                            enabled = !isExporting
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                tint = NeonEmerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("WhatsApp Text", color = NeonEmerald, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    statusBanner?.let { banner ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NeonEmerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonEmerald,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // KPI Summary Strip
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(reportDoc.kpis) { kpi ->
                    GlassNeonCard(
                        cornerRadius = 14.dp,
                        borderStart = NeonCyan.copy(0.45f),
                        borderEnd = CyberPurple.copy(0.45f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = kpi.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = kpi.value,
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = TextIcePrimary
                        )
                    }
                }
            }
        }

        // Totals Summary Banner
        if (reportDoc.totalsRow.isNotEmpty()) {
            item {
                GlassNeonCard(
                    cornerRadius = 16.dp,
                    borderStart = NeonBlue.copy(0.55f),
                    borderEnd = PrestigeGold.copy(0.55f),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Text(
                        text = "${reportDoc.title} — Totals",
                        style = MaterialTheme.typography.labelLarge,
                        color = PrestigeGold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        reportDoc.columnHeaders.forEachIndexed { idx, colName ->
                            val totVal = reportDoc.totalsRow.getOrElse(idx) { "-" }
                            if (totVal != "-") {
                                Column {
                                    Text(
                                        text = colName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextNebulaMuted
                                    )
                                    Text(
                                        text = totVal,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = TextIcePrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Detailed Report Rows Preview
        if (reportDoc.rows.isEmpty()) {
            item {
                GlassNeonCard(
                    cornerRadius = 18.dp,
                    borderStart = GlassNavyElevated,
                    borderEnd = GlassNavyElevated,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Text(
                        text = "No matching records for ${reportDoc.scopeLabel}",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextIcePrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Try switching dates or clearing the search filter above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextNebulaMuted
                    )
                }
            }
        } else {
            itemsIndexed(reportDoc.rows) { idx, row ->
                val drillKey = row.drillItemKey
                GlassNeonCard(
                    cornerRadius = 16.dp,
                    borderStart = if (row.highlightWarning) PrestigeGold.copy(0.65f) else NeonCyan.copy(0.42f),
                    borderEnd = if (row.highlightWarning) CyberPurple.copy(0.55f) else NeonBlue.copy(0.42f),
                    onClick = if (drillKey != null) {
                        {
                            selectedItemKey = drillKey
                            selectedMode = ReportMode.PRODUCT_WISE
                            filterQuery = ""
                        }
                    } else null,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "${idx + 1}. ${row.cells.firstOrNull().orEmpty()}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextIcePrimary,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (row.statusBadge.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(100.dp),
                                    color = if (row.highlightWarning) PrestigeGold.copy(0.18f) else NeonEmerald.copy(0.18f),
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (row.highlightWarning) PrestigeGold.copy(0.6f) else NeonEmerald.copy(0.6f)
                                    )
                                ) {
                                    Text(
                                        text = row.statusBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (row.highlightWarning) PrestigeGold else NeonEmerald,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = GlassNavyElevated)

                        // Remaining columns as clean label-value pairs
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (c in 1 until row.cells.size step 2) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = reportDoc.columnHeaders.getOrElse(c) { "" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextNebulaMuted
                                        )
                                        Text(
                                            text = row.cells[c],
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = TextIcePrimary,
                                            maxLines = 20,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (c + 1 < row.cells.size) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = reportDoc.columnHeaders.getOrElse(c + 1) { "" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextNebulaMuted
                                            )
                                            Text(
                                                text = row.cells[c + 1],
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = JetBrainsMonoFamily,
                                                color = if (row.highlightWarning && (c + 1 == 5 || c + 1 == 4 || c + 1 == 6)) {
                                                    PrestigeGold
                                                } else {
                                                    NeonCyan
                                                },
                                                maxLines = 20,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom 3D Back to Home Button
        item {
            Spacer(modifier = Modifier.height(4.dp))
            BackToHome3DButton(onClick = onBackToHome)
        }
    }

    activeDateField?.let { field ->
        val initialKey = when (field) {
            DateTargetField.DAILY -> dailyDateKey
            DateTargetField.RANGE_START -> rangeStartKey
            DateTargetField.RANGE_END -> rangeEndKey
        }
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toMillis(initialKey)
        )
        DatePickerDialog(
            onDismissRequest = { activeDateField = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = DateKeyUtils.fromMillis(millis)
                            when (field) {
                                DateTargetField.DAILY -> dailyDateKey = picked
                                DateTargetField.RANGE_START -> rangeStartKey = picked
                                DateTargetField.RANGE_END -> rangeEndKey = picked
                            }
                        }
                        activeDateField = null
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDateField = null }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showCustomerPickerSheet) {
        ReportCustomerPickerSheet(
            customers = customerOptions,
            selectedCustomerKey = selectedCustomerKey,
            onSelectAll = {
                selectedCustomerKey = null
                filterQuery = ""
                showCustomerPickerSheet = false
            },
            onSelectCustomer = { option ->
                selectedCustomerKey = option.key
                filterQuery = ""
                showCustomerPickerSheet = false
            },
            onDismiss = { showCustomerPickerSheet = false }
        )
    }

    if (showItemPickerSheet) {
        ReportItemPickerSheet(
            items = itemOptions,
            selectedItemKey = selectedItemKey,
            onSelectAll = {
                selectedItemKey = null
                filterQuery = ""
                showItemPickerSheet = false
            },
            onSelectItem = { option ->
                selectedItemKey = option.key
                selectedMode = ReportMode.PRODUCT_WISE
                filterQuery = ""
                showItemPickerSheet = false
            },
            onDismiss = { showItemPickerSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportItemPickerSheet(
    items: List<ReportItemOption>,
    selectedItemKey: String?,
    onSelectAll: () -> Unit,
    onSelectItem: (ReportItemOption) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    val filtered = remember(items, search) {
        val q = search.trim().lowercase()
        if (q.isBlank()) {
            items
        } else {
            items.filter {
                it.itemName.lowercase().contains(q) || it.unit.lowercase().contains(q)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepNavyBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Select Individual Item Ledger",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextIcePrimary
                    )
                    Text(
                        text = "${items.size} item(s) tracked across orders & production",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close item picker",
                        tint = TextNebulaMuted
                    )
                }
            }

            ReportFilterBox(
                query = search,
                placeholder = "Search item name...",
                onQueryChange = { search = it }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    val isAllSelected = selectedItemKey == null
                    Surface(
                        onClick = onSelectAll,
                        shape = RoundedCornerShape(14.dp),
                        color = if (isAllSelected) NeonCyan.copy(alpha = 0.16f) else CosmicNavySurface.copy(alpha = 0.88f),
                        border = BorderStroke(
                            1.dp,
                            if (isAllSelected) NeonCyan else GlassNavyElevated
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("report_item_option_all")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                tint = NeonCyan
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "All Items (Combined Summary)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextIcePrimary
                                )
                                Text(
                                    text = "View accounting summary across every item",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextNebulaMuted
                                )
                            }
                            if (isAllSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = NeonCyan
                                )
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No items matched \"$search\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextNebulaMuted
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.key }) { item ->
                        val isSelected = selectedItemKey == item.key
                        val qtyDue = (item.totalOrderedQty - item.totalDeliveredQty).coerceAtLeast(0.0)
                        Surface(
                            onClick = { onSelectItem(item) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) NeonCyan.copy(alpha = 0.16f) else GlassNavySurface.copy(alpha = 0.78f),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) NeonCyan else GlassNavyElevated
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("report_item_option_${item.key}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Inventory2,
                                    contentDescription = null,
                                    tint = if (isSelected) NeonCyan else CyberPurple
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.itemName} (${item.unit})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextIcePrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val meta = buildString {
                                        append("${item.ordersCount} ord • Ord ${DateKeyUtils.formatQty(item.totalOrderedQty)} / Deliv ${DateKeyUtils.formatQty(item.totalDeliveredQty)}")
                                        if (qtyDue > 0.0) append(" • Due ${DateKeyUtils.formatQty(qtyDue)}")
                                    }
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextNebulaMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Net ${DateKeyUtils.formatCurrency(item.netAccountBalance)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontFamily = JetBrainsMonoFamily,
                                        color = NeonEmerald
                                    )
                                    if (item.companyCourierCharge > 0.0 || item.customerCourierCharge > 0.0) {
                                        Text(
                                            text = "Cour: ${DateKeyUtils.formatCurrency(item.companyCourierCharge)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = PrestigeGold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportCustomerPickerSheet(
    customers: List<ReportCustomerOption>,
    selectedCustomerKey: String?,
    onSelectAll: () -> Unit,
    onSelectCustomer: (ReportCustomerOption) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    val filtered = remember(customers, search) {
        val q = search.trim().lowercase()
        if (q.isBlank()) {
            customers
        } else {
            customers.filter {
                it.name.lowercase().contains(q) ||
                    it.phone.lowercase().contains(q) ||
                    it.businessType.lowercase().contains(q)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepNavyBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Select Customer for Report",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextIcePrimary
                    )
                    Text(
                        text = "${customers.size} customer(s) available",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close customer picker",
                        tint = TextNebulaMuted
                    )
                }
            }

            ReportFilterBox(
                query = search,
                placeholder = "Search customer by name, phone, or business...",
                onQueryChange = { search = it }
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    val isAllSelected = selectedCustomerKey == null
                    Surface(
                        onClick = onSelectAll,
                        shape = RoundedCornerShape(14.dp),
                        color = if (isAllSelected) NeonCyan.copy(alpha = 0.16f) else CosmicNavySurface.copy(alpha = 0.88f),
                        border = BorderStroke(
                            1.dp,
                            if (isAllSelected) NeonCyan else GlassNavyElevated
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("report_customer_option_all")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.People,
                                contentDescription = null,
                                tint = NeonCyan
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "All Customers (Combined Report)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextIcePrimary
                                )
                                Text(
                                    text = "Include records from all customers",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextNebulaMuted
                                )
                            }
                            if (isAllSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = NeonCyan
                                )
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No customers matched \"$search\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextNebulaMuted
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.key }) { cust ->
                        val isSelected = selectedCustomerKey == cust.key
                        Surface(
                            onClick = { onSelectCustomer(cust) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) PrestigeGold.copy(alpha = 0.16f) else GlassNavySurface.copy(alpha = 0.78f),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) PrestigeGold else GlassNavyElevated
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("report_customer_option_${cust.key}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PersonOutline,
                                    contentDescription = null,
                                    tint = if (isSelected) PrestigeGold else NeonCyan
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = cust.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextIcePrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (cust.businessType.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(100.dp),
                                                color = CyberPurple.copy(alpha = 0.22f)
                                            ) {
                                                Text(
                                                    text = cust.businessType,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = NeonCyan,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    val meta = buildString {
                                        if (cust.phone.isNotBlank()) append("${cust.phone} • ")
                                        append("${cust.ordersCount} order(s)")
                                        append(" • Total ${String.format(Locale.US, "%.0f", cust.totalAmount)}")
                                    }
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextNebulaMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    if (cust.dueAmount > 0.01) {
                                        Text(
                                            text = "Due ${String.format(Locale.US, "%.0f", cust.dueAmount)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = PrestigeGold
                                        )
                                    } else {
                                        Text(
                                            text = "Clear",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = NeonEmerald
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportFilterBox(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodySmall,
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
                modifier = Modifier.size(18.dp)
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Clear filter",
                        tint = TextNebulaMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = GlassNavySurface.copy(alpha = 0.85f),
            unfocusedContainerColor = CosmicNavySurface.copy(alpha = 0.82f),
            focusedBorderColor = NeonCyan,
            unfocusedBorderColor = GlassNavyElevated,
            focusedTextColor = TextIcePrimary,
            unfocusedTextColor = TextIcePrimary
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun DateRangeChipButton(
    label: String,
    dateKey: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = CosmicNavySurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, NeonCyan.copy(0.45f)),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextNebulaMuted
                )
                Text(
                    text = dateKey,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = JetBrainsMonoFamily,
                    color = TextIcePrimary
                )
            }
        }
    }
}

@Composable
private fun QuickRangeChip(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(100.dp),
        color = GlassNavySurface.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, CyberPurple.copy(0.5f)),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = NeonCyan,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickSelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(100.dp),
        color = if (selected) PrestigeGold.copy(alpha = 0.22f) else GlassNavySurface.copy(alpha = 0.8f),
        border = BorderStroke(
            1.dp,
            if (selected) PrestigeGold else CyberPurple.copy(0.5f)
        ),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) PrestigeGold else NeonCyan,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ReportActionTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = if (enabled) 0.16f else 0.06f),
        border = BorderStroke(1.dp, accent.copy(alpha = if (enabled) 0.65f else 0.2f)),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) accent else TextNebulaMuted,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) TextIcePrimary else TextNebulaMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
