package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BankMobileChannelType
import com.example.data.model.BankMobileStatementEntry
import com.example.data.model.CustomerOrder
import com.example.data.model.DailyExpense
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryRecord
import com.example.data.model.StatementDirection
import com.example.data.model.StatementSourceType
import com.example.ui.components.EmptyLedgerCard
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.CyberPurple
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

private enum class BankMobileChannelFilter(val label: String) {
    ALL("All"),
    BANK("Bank"),
    MOBILE_BANKING("Mobile Banking")
}

private enum class StatementFlowFilter(val label: String) {
    ALL("All Flow"),
    CREDIT_ONLY("Collected (IN)"),
    DEBIT_ONLY("Expenses (OUT)")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BankMobileStatementScreen(
    dashboard: DailyOpsDashboardUi,
    onOpenDueList: () -> Unit,
    onAddExpenseClick: () -> Unit,
    onOpenOrder: (CustomerOrder) -> Unit,
    onOpenDelivery: (DeliveryRecord) -> Unit,
    onOpenExpense: (DailyExpense) -> Unit,
    modifier: Modifier = Modifier
) {
    val stmt = dashboard.bankMobileStatementSummary
    var channelFilter by rememberSaveable { mutableStateOf(BankMobileChannelFilter.ALL) }
    var flowFilter by rememberSaveable { mutableStateOf(StatementFlowFilter.ALL) }
    var selectedMethodFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var newestFirst by rememberSaveable { mutableStateOf(true) }

    val baseEntries = if (newestFirst) stmt.entriesNewestFirst else stmt.entriesOldestFirst

    val filteredEntries = remember(
        baseEntries,
        channelFilter,
        flowFilter,
        selectedMethodFilter,
        dashboard.showAllDates,
        dashboard.selectedDateKey,
        dashboard.searchQuery
    ) {
        val q = dashboard.searchQuery.trim().lowercase()
        val selectedDate = dashboard.selectedDateKey
        baseEntries.filter { entry ->
            val dateOk = dashboard.showAllDates || entry.dateKey == selectedDate
            val channelOk = when (channelFilter) {
                BankMobileChannelFilter.ALL -> true
                BankMobileChannelFilter.BANK -> entry.channelType == BankMobileChannelType.BANK
                BankMobileChannelFilter.MOBILE_BANKING -> entry.channelType == BankMobileChannelType.MOBILE_BANKING
            }
            val flowOk = when (flowFilter) {
                StatementFlowFilter.ALL -> true
                StatementFlowFilter.CREDIT_ONLY -> entry.direction == StatementDirection.CREDIT
                StatementFlowFilter.DEBIT_ONLY -> entry.direction == StatementDirection.DEBIT
            }
            val methodOk = selectedMethodFilter.isNullOrBlank() ||
                entry.methodName.equals(selectedMethodFilter, ignoreCase = true)
            val queryOk = q.isEmpty() ||
                entry.customerOrPayee.lowercase().contains(q) ||
                entry.methodName.lowercase().contains(q) ||
                entry.particulars.lowercase().contains(q) ||
                entry.referenceNote.lowercase().contains(q) ||
                entry.collectedBy.lowercase().contains(q) ||
                entry.chequeNumber.lowercase().contains(q) ||
                entry.chequePersonName.lowercase().contains(q) ||
                entry.dateKey.lowercase().contains(q)
            dateOk && channelOk && flowOk && methodOk && queryOk
        }
    }

    val displayedCollectedTotal = remember(filteredEntries) {
        filteredEntries.filter { it.direction == StatementDirection.CREDIT }.sumOf { it.amount }
    }
    val displayedExpenseTotal = remember(filteredEntries) {
        filteredEntries.filter { it.direction == StatementDirection.DEBIT }.sumOf { it.amount }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("bank_mobile_statement_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Executive Bank & Mobile Banking Balance Header Card
        item {
            GlassNeonCard(
                cornerRadius = 20.dp,
                borderStart = NeonCyan.copy(alpha = 0.85f),
                borderEnd = CyberPurple.copy(alpha = 0.75f),
                contentPadding = PaddingValues(15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bank_mobile_summary_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalance,
                                contentDescription = "Bank and Mobile Banking Statement",
                                tint = NeonCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "Bank & Mobile Statement",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextIcePrimary
                                )
                                Text(
                                    text = "${stmt.totalTxCount} total transactions • All-Time Net",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextNebulaMuted
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = DateKeyUtils.formatCurrency(stmt.combinedNet),
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (stmt.combinedNet >= 0.0) NeonEmerald else NeonRose,
                                modifier = Modifier.testTag("bank_mobile_net_balance_value")
                            )
                            Text(
                                text = "IN ${DateKeyUtils.formatCurrency(stmt.combinedCredit)}" +
                                    if (stmt.combinedDebit > 0.009) " • OUT ${DateKeyUtils.formatCurrency(stmt.combinedDebit)}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = NeonCyan
                            )
                        }
                    }

                    // Bank vs Mobile Banking Split Cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NeonBlue.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, NeonBlue.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 76.dp)
                                .clickable {
                                    channelFilter = if (channelFilter == BankMobileChannelFilter.BANK) {
                                        BankMobileChannelFilter.ALL
                                    } else {
                                        BankMobileChannelFilter.BANK
                                    }
                                    selectedMethodFilter = null
                                }
                                .testTag("bank_channel_summary_tile")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AccountBalance,
                                        contentDescription = "Bank Channel",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Bank (${stmt.bankTxCount})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = NeonCyan
                                    )
                                }
                                Text(
                                    text = DateKeyUtils.formatCurrency(stmt.totalBankNet),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = TextIcePrimary
                                )
                                Text(
                                    text = "In ${DateKeyUtils.formatCurrency(stmt.totalBankCredit)}" +
                                        if (stmt.totalBankDebit > 0.009) " • Out ${DateKeyUtils.formatCurrency(stmt.totalBankDebit)}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = TextNebulaMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CyberPurple.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, CyberPurple.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 76.dp)
                                .clickable {
                                    channelFilter = if (channelFilter == BankMobileChannelFilter.MOBILE_BANKING) {
                                        BankMobileChannelFilter.ALL
                                    } else {
                                        BankMobileChannelFilter.MOBILE_BANKING
                                    }
                                    selectedMethodFilter = null
                                }
                                .testTag("mobile_channel_summary_tile")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PhoneAndroid,
                                        contentDescription = "Mobile Banking Channel",
                                        tint = PrestigeGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Mobile (${stmt.mobileTxCount})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PrestigeGold
                                    )
                                }
                                Text(
                                    text = DateKeyUtils.formatCurrency(stmt.totalMobileNet),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = TextIcePrimary
                                )
                                Text(
                                    text = "In ${DateKeyUtils.formatCurrency(stmt.totalMobileCredit)}" +
                                        if (stmt.totalMobileDebit > 0.009) " • Out ${DateKeyUtils.formatCurrency(stmt.totalMobileDebit)}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = TextNebulaMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (!dashboard.showAllDates) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = GlassNavySurface.copy(alpha = 0.85f),
                            border = BorderStroke(0.8.dp, GlassNavyElevated),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Selected Date (${DateKeyUtils.formatDisplay(dashboard.selectedDateKey)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextNebulaMuted
                                )
                                Text(
                                    text = "Bank ${DateKeyUtils.formatCurrency(stmt.periodBankCredit)} • Mobile ${DateKeyUtils.formatCurrency(stmt.periodMobileCredit)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = NeonEmerald
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onOpenDueList,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = NeonEmerald.copy(alpha = 0.18f),
                                contentColor = NeonEmerald
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("bank_mobile_collect_due_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Payments,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Collect Due", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onAddExpenseClick,
                            border = BorderStroke(1.dp, NeonRose.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("bank_mobile_add_expense_button")
                        ) {
                            Text(
                                text = "+ Bank/MFS Expense",
                                color = NeonRose,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 2. Method Breakdown Strip (bKash, Nagad, Bank Transfer, Cheque, etc.)
        if (stmt.methodBreakdowns.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Channel Breakdown (Tap to filter)",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextNebulaMuted
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        stmt.methodBreakdowns.forEach { item ->
                            val isSelected = selectedMethodFilter.equals(item.methodName, ignoreCase = true)
                            val accent = if (item.channelType == BankMobileChannelType.BANK) NeonCyan else PrestigeGold
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) accent.copy(alpha = 0.22f) else GlassNavySurface.copy(alpha = 0.85f),
                                border = BorderStroke(
                                    width = if (isSelected) 1.4.dp else 0.9.dp,
                                    color = if (isSelected) accent else GlassNavyElevated
                                ),
                                modifier = Modifier
                                    .heightIn(min = 56.dp)
                                    .clickable {
                                        selectedMethodFilter = if (isSelected) null else item.methodName
                                    }
                                    .testTag("method_breakdown_${item.methodName.lowercase().replace(" ", "_")}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "${item.methodName} (${item.txCount})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    Text(
                                        text = DateKeyUtils.formatCurrency(item.netTotal),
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

        // 3. Filters & Statement Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BankMobileChannelFilter.entries.forEach { filter ->
                        val selected = channelFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = {
                                channelFilter = filter
                                selectedMethodFilter = null
                            },
                            label = { Text(filter.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = GlassNavySurface,
                                labelColor = TextNebulaMuted,
                                selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                selectedLabelColor = NeonCyan
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("stmt_channel_filter_${filter.name.lowercase()}")
                        )
                    }
                    StatementFlowFilter.entries.forEach { f ->
                        val selected = flowFilter == f
                        FilterChip(
                            selected = selected,
                            onClick = { flowFilter = f },
                            label = { Text(f.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = GlassNavySurface,
                                labelColor = TextNebulaMuted,
                                selectedContainerColor = CyberPurple.copy(alpha = 0.22f),
                                selectedLabelColor = CyberPurple
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("stmt_flow_filter_${f.name.lowercase()}")
                        )
                    }
                    FilterChip(
                        selected = !newestFirst,
                        onClick = { newestFirst = !newestFirst },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.SwapVert,
                                contentDescription = "Toggle statement order",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(if (newestFirst) "Newest" else "Oldest") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("stmt_sort_toggle")
                    )
                }

                // Filtered Totals Bar
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GlassNavySurface.copy(alpha = 0.72f),
                    border = BorderStroke(0.8.dp, GlassNavyElevated),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Statement (${filteredEntries.size} entries)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextIcePrimary
                        )
                        Text(
                            text = buildString {
                                append("+${DateKeyUtils.formatCurrency(displayedCollectedTotal)}")
                                if (displayedExpenseTotal > 0.009) {
                                    append("  -${DateKeyUtils.formatCurrency(displayedExpenseTotal)}")
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            color = NeonEmerald
                        )
                    }
                }
            }
        }

        // 4. Statement Rows (or Empty State)
        if (filteredEntries.isEmpty()) {
            item {
                EmptyLedgerCard(
                    title = if (stmt.totalTxCount == 0) {
                        "No Bank or Mobile Banking Transactions Yet"
                    } else {
                        "No Matching Statement Entries"
                    },
                    subtitle = if (stmt.totalTxCount == 0) {
                        "Whenever you collect an Order or Delivery payment via Bank, Bank Transfer, bKash, Nagad, Rocket, Cheque, or Card, it automatically appears here as a running statement."
                    } else {
                        "Try switching to All Dates in the top bar or clearing the channel/search filter."
                    },
                    actionLabel = "Collect Payment Now",
                    onActionClick = onOpenDueList
                )
            }
        } else {
            items(filteredEntries, key = { it.id }) { entry ->
                BankMobileStatementRowCard(
                    entry = entry,
                    onClick = {
                        when (entry.sourceType) {
                            StatementSourceType.ORDER -> {
                                dashboard.allOrders.firstOrNull { it.id == entry.sourceId }?.let(onOpenOrder)
                            }
                            StatementSourceType.DELIVERY -> {
                                dashboard.allDeliveries.firstOrNull { it.id == entry.sourceId }?.let(onOpenDelivery)
                            }
                            StatementSourceType.EXPENSE -> {
                                dashboard.allExpenses.firstOrNull { it.id == entry.sourceId }?.let(onOpenExpense)
                            }
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BankMobileStatementRowCard(
    entry: BankMobileStatementEntry,
    onClick: () -> Unit
) {
    val isCredit = entry.direction == StatementDirection.CREDIT
    val amountColor = if (isCredit) NeonEmerald else NeonRose
    val channelColor = if (entry.channelType == BankMobileChannelType.BANK) NeonCyan else PrestigeGold

    GlassNeonCard(
        cornerRadius = 16.dp,
        borderStart = amountColor.copy(alpha = 0.55f),
        borderEnd = channelColor.copy(alpha = 0.45f),
        onClick = onClick,
        contentPadding = PaddingValues(13.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stmt_row_${entry.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = amountColor.copy(alpha = 0.16f),
                        border = BorderStroke(0.8.dp, amountColor.copy(alpha = 0.45f)),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (isCredit) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward,
                            contentDescription = entry.direction.label,
                            tint = amountColor,
                            modifier = Modifier.padding(7.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.customerOrPayee,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextIcePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = entry.particulars,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextNebulaMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = (if (isCredit) "+" else "-") + DateKeyUtils.formatCurrency(entry.amount),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        color = amountColor
                    )
                    Text(
                        text = "Bal ${DateKeyUtils.formatCurrency(entry.runningBalance)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = NeonCyan
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StatusBadge(
                    label = entry.dateKey,
                    bgColor = GlassNavyElevated,
                    fgColor = TextIcePrimary
                )
                StatusBadge(
                    label = "${entry.methodName} (${entry.channelType.label})",
                    bgColor = channelColor.copy(alpha = 0.18f),
                    fgColor = channelColor
                )
                StatusBadge(
                    label = entry.sourceType.label,
                    bgColor = CyberPurple.copy(alpha = 0.18f),
                    fgColor = CyberPurple
                )
                if (entry.chequeNumber.isNotBlank()) {
                    StatusBadge(
                        label = "Cheque #${entry.chequeNumber}",
                        bgColor = PrestigeGold.copy(alpha = 0.2f),
                        fgColor = PrestigeGold
                    )
                }
                if (entry.chequePersonName.isNotBlank()) {
                    StatusBadge(
                        label = if (isCredit) {
                            "Deposited by ${entry.chequePersonName}"
                        } else {
                            "Withdrawn by ${entry.chequePersonName}"
                        },
                        bgColor = NeonBlue.copy(alpha = 0.16f),
                        fgColor = TextIcePrimary
                    )
                }
                if (entry.collectedBy.isNotBlank() &&
                    !entry.collectedBy.equals(entry.chequePersonName, ignoreCase = true)
                ) {
                    StatusBadge(
                        label = "By ${entry.collectedBy}",
                        bgColor = NeonBlue.copy(alpha = 0.16f),
                        fgColor = TextIcePrimary
                    )
                }
            }

            if (entry.referenceNote.isNotBlank()) {
                HorizontalDivider(color = GlassNavyElevated.copy(alpha = 0.65f))
                Text(
                    text = "Ref/Trx: ${entry.referenceNote}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = TextNebulaMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
