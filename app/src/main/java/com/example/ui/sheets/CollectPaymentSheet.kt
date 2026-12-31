package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomerOrder
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryRecord
import com.example.data.model.PaymentStatus
import com.example.ui.components.StatusBadge
import com.example.ui.components.paymentStatusColors
import com.example.ui.theme.CosmicNavySurface
import com.example.ui.theme.GlassNavyElevated
import com.example.ui.theme.GlassNavySurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.PrestigeGold
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted

import com.example.data.model.DeliveryPaymentTerm
import com.example.data.model.PaymentChannels

val PAYMENT_METHODS = listOf(
    "Cash",
    "Bank",
    "Bank Transfer",
    "Mobile Banking",
    "bKash",
    "Nagad",
    "Rocket",
    "Cheque",
    "Courier Condition",
    "Card",
    "Other"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectPaymentSheet(
    order: CustomerOrder,
    pendingConditionDeliveries: List<DeliveryRecord> = emptyList(),
    collectorSuggestions: List<String> = emptyList(),
    defaultDateKey: String = DateKeyUtils.todayKey(),
    isSaving: Boolean,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onConfirmPayment: (
        amountPaidNow: Double,
        paidDate: String,
        paymentMethod: String,
        collectedBy: String,
        referenceNote: String,
        markConditionDeliveryIds: List<String>,
        chequeNumber: String,
        chequePersonName: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )
    val remainingDue = order.dueAmount.coerceAtLeast(0.0)

    var amountText by remember(order.id, remainingDue) {
        mutableStateOf(DateKeyUtils.formatQty(remainingDue))
    }
    var paidDateKey by remember(order.id, defaultDateKey) {
        mutableStateOf(DateKeyUtils.normalizeDateKey(defaultDateKey) ?: DateKeyUtils.todayKey())
    }
    var selectedMethod by remember(order.id, pendingConditionDeliveries) {
        mutableStateOf(
            when {
                pendingConditionDeliveries.isNotEmpty() -> "Courier Condition"
                order.lastPaymentMethod in PAYMENT_METHODS -> order.lastPaymentMethod
                else -> "Cash"
            }
        )
    }
    val selectedConditionIds = remember(order.id, pendingConditionDeliveries) {
        mutableStateListOf<String>().apply {
            if (pendingConditionDeliveries.isNotEmpty()) {
                addAll(pendingConditionDeliveries.map { it.id })
            }
        }
    }
    var customMethodText by remember(order.id) { mutableStateOf("") }
    var chequeNumber by remember(order.id) { mutableStateOf("") }
    var chequePersonName by remember(order.id) { mutableStateOf("") }
    var collectedBy by remember(order.id) {
        mutableStateOf(order.lastCollectedBy.trim().take(80))
    }
    var referenceNote by remember(order.id, pendingConditionDeliveries) {
        val defaultChallan = pendingConditionDeliveries.firstOrNull()?.let { d ->
            listOfNotNull(
                d.courierName.takeIf { it.isNotBlank() },
                d.courierSlipNo.takeIf { it.isNotBlank() }?.let { "Challan #$it" },
                d.companyChallanNo.takeIf { it.isNotBlank() }?.let { "Co. Challan #$it" }
            ).joinToString(" • ")
        }.orEmpty()
        mutableStateOf(defaultChallan)
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val quickCollectors = remember(collectorSuggestions) {
        val defaults = listOf("Owner", "Manager", "Rider", "Cashier")
        val seen = linkedSetOf<String>()
        buildList {
            (collectorSuggestions + defaults).forEach { raw ->
                val clean = raw.trim().take(80)
                if (clean.isNotEmpty() && seen.add(clean.lowercase())) {
                    add(clean)
                }
            }
        }
    }

    val parsedAmount = DateKeyUtils.parseNumber(amountText) ?: 0.0
    val appliedPreview = parsedAmount.coerceIn(0.0, remainingDue)
    val totalAfter = (order.effectivePaidAmount + appliedPreview).coerceAtMost(order.totalAmount)
    val remainingAfter = (order.totalAmount - totalAfter).coerceAtLeast(0.0)
    val resultingStatus = when {
        remainingAfter <= 0.009 -> PaymentStatus.PAID
        totalAfter > 0.0 -> PaymentStatus.PARTIAL
        else -> PaymentStatus.UNPAID
    }
    val (resPayBg, resPayFg) = paymentStatusColors(resultingStatus)
    val displayedError = validationError?.takeIf { it.isNotBlank() } ?: saveError?.takeIf { it.isNotBlank() }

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
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 16.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Payments,
                        contentDescription = null,
                        tint = NeonEmerald,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = "Collect Due Payment",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextIcePrimary
                        )
                        Text(
                            text = order.customerName,
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonCyan
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close payment sheet",
                        tint = TextNebulaMuted
                    )
                }
            }

            // Current Balance Card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = GlassNavySurface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${order.dateKey} • ${order.itemName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextNebulaMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Order Total", style = MaterialTheme.typography.labelSmall, color = TextNebulaMuted)
                            Text(
                                text = DateKeyUtils.formatCurrency(order.totalAmount),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = TextIcePrimary
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Already Paid", style = MaterialTheme.typography.labelSmall, color = TextNebulaMuted)
                            Text(
                                text = DateKeyUtils.formatCurrency(order.effectivePaidAmount),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = NeonEmerald
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Current Due", style = MaterialTheme.typography.labelSmall, color = TextNebulaMuted)
                            Text(
                                text = DateKeyUtils.formatCurrency(remainingDue),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = PrestigeGold
                            )
                        }
                    }
                }
            }

            // Payment Amount + Quick Fill Chips
            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    validationError = null
                },
                label = { Text("Paid Amount Now (৳)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("collect_payment_amount_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        amountText = DateKeyUtils.formatQty(remainingDue)
                        validationError = null
                    },
                    border = BorderStroke(1.dp, NeonEmerald.copy(0.6f)),
                    modifier = Modifier.testTag("quick_full_due_button")
                ) {
                    Text("Full Due (${DateKeyUtils.formatCurrency(remainingDue)})", color = NeonEmerald)
                }
                if (remainingDue >= 2.0) {
                    OutlinedButton(
                        onClick = {
                            amountText = DateKeyUtils.formatQty((remainingDue * 0.5))
                            validationError = null
                        },
                        border = BorderStroke(1.dp, PrestigeGold.copy(0.6f))
                    ) {
                        Text("50% (${DateKeyUtils.formatCurrency(remainingDue * 0.5)})", color = PrestigeGold)
                    }
                }
            }

            // Paid Date Selector
            OutlinedTextField(
                value = DateKeyUtils.formatDisplay(paidDateKey),
                onValueChange = {},
                readOnly = true,
                label = { Text("Paid Date") },
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = "Select paid date",
                            tint = NeonCyan
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
                    .testTag("collect_payment_date_input")
            )

            // Payment Method Selection
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Payment Method (Kivabe Paid Koreche)",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextIcePrimary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PAYMENT_METHODS.forEach { method ->
                        val selected = selectedMethod == method
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedMethod = method
                                validationError = null
                            },
                            label = { Text(method) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = GlassNavySurface,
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
                            modifier = Modifier.testTag("payment_method_chip_${method.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }

            if (selectedMethod == "Other") {
                OutlinedTextField(
                    value = customMethodText,
                    onValueChange = {
                        customMethodText = it
                        validationError = null
                    },
                    label = { Text("Specify Payment Method") },
                    placeholder = { Text("e.g., Upay, Pathao Pay, Adjustment") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_payment_method_input")
                )
            }

            val activeOrderMethod = if (selectedMethod == "Other") customMethodText.trim() else selectedMethod
            if (PaymentChannels.isChequeMethod(activeOrderMethod)) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = NeonCyan.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_collect_cheque_section")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Cheque Details (জমা / Deposit)",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan
                        )
                        OutlinedTextField(
                            value = chequeNumber,
                            onValueChange = { chequeNumber = it.take(60) },
                            label = { Text("Cheque Number (চেক নম্বর)") },
                            placeholder = { Text("e.g., CHQ-458921") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("collect_order_cheque_number_input")
                        )
                        OutlinedTextField(
                            value = chequePersonName,
                            onValueChange = { chequePersonName = it.take(80) },
                            label = { Text("Deposited / Submitted By (জমাকারীর নাম)") },
                            placeholder = { Text("Name of person depositing/handing over cheque") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("collect_order_cheque_person_input")
                        )
                    }
                }
            }

            // Collected By (Who collected the money)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = collectedBy,
                    onValueChange = { collectedBy = it.take(80) },
                    label = { Text("Collected By (K Collect Koreche)") },
                    placeholder = { Text("e.g., Owner, Rahim, Rider") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.PersonOutline,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (collectedBy.isNotEmpty()) {
                            IconButton(onClick = { collectedBy = "" }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear collector name",
                                    tint = TextNebulaMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("collect_payment_by_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickCollectors.forEachIndexed { idx, person ->
                        val selected = collectedBy.trim().equals(person, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                collectedBy = if (selected) "" else person
                            },
                            label = { Text(person) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = GlassNavySurface,
                                labelColor = TextNebulaMuted,
                                selectedContainerColor = NeonEmerald.copy(alpha = 0.22f),
                                selectedLabelColor = NeonEmerald
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = GlassNavyElevated,
                                selectedBorderColor = NeonEmerald
                            ),
                            modifier = Modifier.testTag("collector_chip_$idx")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = referenceNote,
                onValueChange = { referenceNote = it },
                label = { Text("TrxID / Challan / Reference Note (Optional)") },
                placeholder = { Text("e.g., TrxID AB12CD34 or Challan #CN-102") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payment_reference_note_input")
            )

            if (pendingConditionDeliveries.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = PrestigeGold.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Mark Condition Money Received (${DateKeyUtils.formatDisplay(paidDateKey)})",
                            style = MaterialTheme.typography.labelLarge,
                            color = PrestigeGold
                        )
                        pendingConditionDeliveries.forEach { deliv ->
                            val isChecked = deliv.id in selectedConditionIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isChecked) selectedConditionIds.remove(deliv.id)
                                        else selectedConditionIds.add(deliv.id)
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        if (checked && deliv.id !in selectedConditionIds) {
                                            selectedConditionIds.add(deliv.id)
                                        } else if (!checked) {
                                            selectedConditionIds.remove(deliv.id)
                                        }
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = deliv.conditionCourierSummary.ifBlank { "Condition Delivery #${deliv.dispatchNumber}" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextIcePrimary
                                    )
                                    Text(
                                        text = "Dispatch #${deliv.dispatchNumber} (${deliv.dateKey}) • Condition: ${DateKeyUtils.formatCurrency(deliv.conditionAmount)}",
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

            // Live Result Preview
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = GlassNavySurface.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, GlassNavyElevated),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "After This Payment",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextNebulaMuted
                        )
                        Text(
                            text = "Paid: ${DateKeyUtils.formatCurrency(totalAfter)} • Due: ${DateKeyUtils.formatCurrency(remainingAfter)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFamily,
                            color = if (remainingAfter <= 0.009) NeonEmerald else PrestigeGold
                        )
                    }
                    StatusBadge(
                        label = resultingStatus.label,
                        bgColor = resPayBg,
                        fgColor = resPayFg
                    )
                }
            }

            // Existing Payment History (if any)
            if (order.paymentHistory.isNotEmpty()) {
                HorizontalDivider(color = GlassNavyElevated)
                Text(
                    text = "Previous Payments (${order.paymentHistory.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = NeonCyan
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    order.paymentHistory.asReversed().forEach { entry ->
                        val bySuffix = if (entry.collectedBy.isNotBlank()) " • by ${entry.collectedBy}" else ""
                        val chequeSuffix = buildString {
                            if (entry.chequeNumber.isNotBlank()) append(" • Cheque #${entry.chequeNumber}")
                            if (entry.chequePersonName.isNotBlank()) append(" (Depositor: ${entry.chequePersonName})")
                        }
                        val noteSuffix = if (entry.referenceNote.isNotBlank()) " (${entry.referenceNote})" else ""
                        Text(
                            text = "• ${entry.paidDate} — ${DateKeyUtils.formatCurrency(entry.amount)} via ${entry.paymentMethod}$chequeSuffix$bySuffix$noteSuffix",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextNebulaMuted
                        )
                    }
                }
            }

            if (!displayedError.isNullOrBlank()) {
                Text(
                    text = displayedError,
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonRose
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val amt = DateKeyUtils.parseNumber(amountText)
                        val resolvedMethod = if (selectedMethod == "Other") {
                            customMethodText.trim()
                        } else {
                            selectedMethod
                        }
                        when {
                            amt == null || amt <= 0.0 -> {
                                validationError = "Enter a valid payment amount greater than 0."
                            }
                            amt > remainingDue + 0.01 -> {
                                validationError = "Amount cannot exceed remaining due (${DateKeyUtils.formatCurrency(remainingDue)})."
                            }
                            resolvedMethod.isBlank() -> {
                                validationError = "Please specify how the customer paid."
                            }
                            else -> {
                                validationError = null
                                val isCheque = PaymentChannels.isChequeMethod(resolvedMethod)
                                onConfirmPayment(
                                    amt.coerceAtMost(remainingDue),
                                    paidDateKey,
                                    resolvedMethod,
                                    collectedBy.trim(),
                                    referenceNote.trim(),
                                    selectedConditionIds.toList(),
                                    if (isCheque) chequeNumber.trim().take(60) else "",
                                    if (isCheque) chequePersonName.trim().take(80) else ""
                                )
                            }
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .weight(1.5f)
                        .testTag("confirm_collect_payment_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Confirm Payment")
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateKeyUtils.toUtcMillis(paidDateKey)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            paidDateKey = DateKeyUtils.fromUtcMillis(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectDeliveryPaymentSheet(
    delivery: DeliveryRecord,
    collectorSuggestions: List<String> = emptyList(),
    defaultDateKey: String = DateKeyUtils.todayKey(),
    isSaving: Boolean,
    saveError: String? = null,
    onDismiss: () -> Unit,
    onConfirmPayment: (
        amountPaidNow: Double,
        paidDate: String,
        paymentMethod: String,
        collectedBy: String,
        referenceNote: String,
        alsoSyncLinkedOrder: Boolean,
        chequeNumber: String,
        chequePersonName: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden }
    )
    val collectibleDue = maxOf(delivery.effectiveDueAmount, delivery.codAmount).coerceAtLeast(0.0)
    val totalDeliveryBill = delivery.effectiveDeliveryAmount.coerceAtLeast(collectibleDue)

    var amountText by remember(delivery.id, collectibleDue) {
        mutableStateOf(DateKeyUtils.formatQty(collectibleDue))
    }
    var paidDateKey by remember(delivery.id, defaultDateKey) {
        mutableStateOf(DateKeyUtils.normalizeDateKey(defaultDateKey) ?: DateKeyUtils.todayKey())
    }
    var selectedMethod by remember(delivery.id) {
        val last = delivery.lastPaymentMethod
        mutableStateOf(
            when {
                last in PaymentChannels.DELIVERY_COLLECTION_METHODS -> last
                else -> "Cash"
            }
        )
    }
    var customMethodText by remember(delivery.id) { mutableStateOf("") }
    var chequeNumber by remember(delivery.id) { mutableStateOf("") }
    var chequePersonName by remember(delivery.id) { mutableStateOf("") }
    var collectedBy by remember(delivery.id) {
        mutableStateOf(delivery.lastCollectedBy.ifBlank { delivery.driverName }.trim().take(80))
    }
    var referenceNote by remember(delivery.id) {
        mutableStateOf(
            listOfNotNull(
                delivery.companyChallanNo.takeIf { it.isNotBlank() }?.let { "Challan #$it" },
                delivery.courierSlipNo.takeIf { it.isNotBlank() }?.let { "Slip #$it" }
            ).joinToString(" • ")
        )
    }
    var syncOrderChecked by remember(delivery.id) { mutableStateOf(delivery.orderId.isNotBlank()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val quickCollectors = remember(collectorSuggestions) {
        val defaults = listOf("Owner", "Manager", "Rider", "Cashier")
        val seen = linkedSetOf<String>()
        buildList {
            (collectorSuggestions + defaults).forEach { raw ->
                val clean = raw.trim().take(80)
                if (clean.isNotEmpty() && seen.add(clean.lowercase())) add(clean)
            }
        }
    }

    val parsedAmount = DateKeyUtils.parseNumber(amountText) ?: 0.0
    val appliedPreview = parsedAmount.coerceIn(0.0, collectibleDue)
    val paidAfter = (delivery.effectivePaidAmount + appliedPreview)
    val remainingAfter = (collectibleDue - appliedPreview).coerceAtLeast(0.0)
    val nextTerm = if (remainingAfter <= 0.009) DeliveryPaymentTerm.PAID else DeliveryPaymentTerm.PARTIAL
    val displayedError = validationError?.takeIf { it.isNotBlank() } ?: saveError?.takeIf { it.isNotBlank() }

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
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 16.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Payments,
                        contentDescription = null,
                        tint = NeonEmerald,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = "Collect Delivery Due",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextIcePrimary
                        )
                        Text(
                            text = "${delivery.customerName} • Dispatch #${delivery.dispatchNumber}",
                            style = MaterialTheme.typography.bodySmall,
                            color = NeonCyan
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close delivery payment sheet",
                        tint = TextNebulaMuted
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = GlassNavySurface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${delivery.dateKey} • ${delivery.itemsSummary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextNebulaMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Delivery Bill", style = MaterialTheme.typography.labelSmall, color = TextNebulaMuted)
                            Text(
                                text = DateKeyUtils.formatCurrency(totalDeliveryBill),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = TextIcePrimary
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Paid", style = MaterialTheme.typography.labelSmall, color = TextNebulaMuted)
                            Text(
                                text = DateKeyUtils.formatCurrency(delivery.effectivePaidAmount),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = NeonEmerald
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (delivery.isDeferredDueOrPartial) "Due Balance" else "COD Balance",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextNebulaMuted
                            )
                            Text(
                                text = DateKeyUtils.formatCurrency(collectibleDue),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = PrestigeGold
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; validationError = null },
                label = { Text("Amount Paid Now (৳)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("deliv_collect_amount_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        amountText = DateKeyUtils.formatQty(collectibleDue)
                        validationError = null
                    },
                    border = BorderStroke(1.dp, NeonEmerald.copy(0.6f))
                ) {
                    Text("Full Due (${DateKeyUtils.formatCurrency(collectibleDue)})", color = NeonEmerald)
                }
                if (collectibleDue >= 2.0) {
                    OutlinedButton(
                        onClick = {
                            amountText = DateKeyUtils.formatQty(collectibleDue * 0.5)
                            validationError = null
                        },
                        border = BorderStroke(1.dp, PrestigeGold.copy(0.6f))
                    ) {
                        Text("50% (${DateKeyUtils.formatCurrency(collectibleDue * 0.5)})", color = PrestigeGold)
                    }
                }
            }

            OutlinedTextField(
                value = DateKeyUtils.formatDisplay(paidDateKey),
                onValueChange = {},
                readOnly = true,
                label = { Text("Payment Date") },
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = "Select payment date",
                            tint = NeonCyan
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val group = PaymentChannels.channelGroup(selectedMethod)
                Text(
                    text = "Payment Channel (Cash / Bank / Mobile Banking) • $group",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextIcePrimary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (PaymentChannels.DELIVERY_COLLECTION_METHODS + "Other").forEach { method ->
                        val selected = selectedMethod == method
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedMethod = method
                                validationError = null
                            },
                            label = { Text(method) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = GlassNavySurface,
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
                            modifier = Modifier.testTag("deliv_pay_channel_${method.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }

            if (selectedMethod == "Other") {
                OutlinedTextField(
                    value = customMethodText,
                    onValueChange = { customMethodText = it; validationError = null },
                    label = { Text("Specify Payment Channel") },
                    placeholder = { Text("e.g., Upay, Tap, Bank Draft") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val activeDelivMethod = if (selectedMethod == "Other") customMethodText.trim() else selectedMethod
            if (PaymentChannels.isChequeMethod(activeDelivMethod)) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = NeonCyan.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deliv_collect_cheque_section")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Cheque Details (জমা / Deposit)",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan
                        )
                        OutlinedTextField(
                            value = chequeNumber,
                            onValueChange = { chequeNumber = it.take(60) },
                            label = { Text("Cheque Number (চেক নম্বর)") },
                            placeholder = { Text("e.g., CHQ-458921") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("collect_deliv_cheque_number_input")
                        )
                        OutlinedTextField(
                            value = chequePersonName,
                            onValueChange = { chequePersonName = it.take(80) },
                            label = { Text("Deposited / Submitted By (জমাকারীর নাম)") },
                            placeholder = { Text("Name of person depositing/handing over cheque") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("collect_deliv_cheque_person_input")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = collectedBy,
                    onValueChange = { collectedBy = it.take(80) },
                    label = { Text("Collected By") },
                    placeholder = { Text("e.g., Owner, Cashier, Rider") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.PersonOutline,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickCollectors.forEach { person ->
                        val selected = collectedBy.trim().equals(person, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { collectedBy = if (selected) "" else person },
                            label = { Text(person) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = referenceNote,
                onValueChange = { referenceNote = it.take(150) },
                label = { Text("TrxID / Bank Ref / Challan Note (Optional)") },
                placeholder = { Text("e.g., bKash TrxID or Bank Deposit Slip") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (delivery.orderId.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { syncOrderChecked = !syncOrderChecked },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = syncOrderChecked,
                        onCheckedChange = { syncOrderChecked = it }
                    )
                    Text(
                        text = "Also update linked Order due balance",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextIcePrimary
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = GlassNavySurface.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, GlassNavyElevated),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "After This Payment",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextNebulaMuted
                        )
                        Text(
                            text = "Paid: ${DateKeyUtils.formatCurrency(paidAfter)} • Due: ${DateKeyUtils.formatCurrency(remainingAfter)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = JetBrainsMonoFamily,
                            color = if (remainingAfter <= 0.009) NeonEmerald else PrestigeGold
                        )
                    }
                    StatusBadge(
                        label = nextTerm.shortLabel,
                        bgColor = if (nextTerm == DeliveryPaymentTerm.PAID) NeonEmerald.copy(0.2f) else PrestigeGold.copy(0.2f),
                        fgColor = if (nextTerm == DeliveryPaymentTerm.PAID) NeonEmerald else PrestigeGold
                    )
                }
            }

            if (delivery.paymentHistory.isNotEmpty()) {
                HorizontalDivider(color = GlassNavyElevated)
                Text(
                    text = "Delivery Payment History (${delivery.paymentHistory.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = NeonCyan
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    delivery.paymentHistory.asReversed().forEach { entry ->
                        val bySuffix = if (entry.collectedBy.isNotBlank()) " • ${entry.collectedBy}" else ""
                        val chequeSuffix = buildString {
                            if (entry.chequeNumber.isNotBlank()) append(" • Cheque #${entry.chequeNumber}")
                            if (entry.chequePersonName.isNotBlank()) append(" (Depositor: ${entry.chequePersonName})")
                        }
                        val refSuffix = if (entry.referenceNote.isNotBlank()) " (${entry.referenceNote})" else ""
                        Text(
                            text = "• ${entry.paidDate} — ${DateKeyUtils.formatCurrency(entry.amount)} via ${entry.paymentMethod}$chequeSuffix$bySuffix$refSuffix",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextNebulaMuted
                        )
                    }
                }
            }

            if (!displayedError.isNullOrBlank()) {
                Text(
                    text = displayedError,
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonRose
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val amt = DateKeyUtils.parseNumber(amountText)
                        val resolvedMethod = if (selectedMethod == "Other") customMethodText.trim() else selectedMethod
                        when {
                            amt == null || amt <= 0.0 -> {
                                validationError = "Enter a valid payment amount greater than 0."
                            }
                            amt > collectibleDue + 0.01 -> {
                                validationError = "Amount cannot exceed due balance (${DateKeyUtils.formatCurrency(collectibleDue)})."
                            }
                            resolvedMethod.isBlank() -> {
                                validationError = "Select or enter payment channel (Cash / Bank / Mobile Banking)."
                            }
                            else -> {
                                validationError = null
                                val isCheque = PaymentChannels.isChequeMethod(resolvedMethod)
                                onConfirmPayment(
                                    amt.coerceAtMost(collectibleDue),
                                    paidDateKey,
                                    resolvedMethod,
                                    collectedBy.trim(),
                                    referenceNote.trim(),
                                    syncOrderChecked,
                                    if (isCheque) chequeNumber.trim().take(60) else "",
                                    if (isCheque) chequePersonName.trim().take(80) else ""
                                )
                            }
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .weight(1.5f)
                        .testTag("confirm_deliv_collect_payment_btn")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Receive Payment")
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = DateKeyUtils.toUtcMillis(paidDateKey))
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { paidDateKey = DateKeyUtils.fromUtcMillis(it) }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
