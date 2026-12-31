package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiUiState
import com.example.data.model.DashboardSearchAction
import com.example.data.model.DashboardSearchResultItem
import com.example.data.model.DashboardSearchSection
import com.example.data.model.DashboardUniversalSearch
import com.example.ui.theme.CosmicNavySurface
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.GlassNavyElevated
import com.example.ui.theme.GlassNavySurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonRose
import com.example.ui.theme.PrestigeGold
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted
import com.example.ui.viewmodel.DailyOpsDashboardUi

enum class DashboardSearchDisplayMode(val label: String) {
    CARDS("Cards"),
    TABLE("Table"),
    AI_CUSTOM("AI Custom")
}

@Composable
fun DashboardUniversalSearchSection(
    dashboard: DailyOpsDashboardUi,
    searchAiState: AiUiState,
    onAskAiFormat: (query: String, matchedContext: String) -> Unit,
    onClearAiState: () -> Unit,
    onExecuteAction: (DashboardSearchAction) -> Unit,
    onCloseSearch: (() -> Unit)? = null,
    autoFocusTrigger: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var selectedSection by remember { mutableStateOf<DashboardSearchSection?>(null) }
    var displayMode by remember { mutableStateOf(DashboardSearchDisplayMode.TABLE) }
    var voiceStatusMsg by remember { mutableStateOf<String?>(null) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(autoFocusTrigger) {
        if (autoFocusTrigger > 0) {
            try {
                searchFocusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    val searchReport = remember(query, dashboard, selectedSection) {
        DashboardUniversalSearch.search(
            query = query,
            dashboard = dashboard,
            sectionFilter = selectedSection,
            showAllWhenBlank = true
        )
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                query = spoken
                voiceStatusMsg = null
                val freshReport = DashboardUniversalSearch.search(
                    query = spoken,
                    dashboard = dashboard,
                    sectionFilter = selectedSection,
                    showAllWhenBlank = true
                )
                if (spoken.split(Regex("\\s+")).size >= 2) {
                    displayMode = DashboardSearchDisplayMode.AI_CUSTOM
                    onAskAiFormat(spoken, freshReport.matchedContextForAi)
                } else {
                    displayMode = DashboardSearchDisplayMode.TABLE
                }
            }
        }
    }

    fun launchVoiceCommand() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak in Bangla or English (e.g. Rahim er due list)...")
        }
        try {
            if (intent.resolveActivity(context.packageManager) != null) {
                voiceStatusMsg = null
                voiceLauncher.launch(intent)
            } else {
                voiceStatusMsg = "Voice recognition is not available on this device. Please type your search."
            }
        } catch (_: Exception) {
            voiceStatusMsg = "Could not start voice recognition. Please type your search."
        }
    }

    GlassNeonCard(
        cornerRadius = 20.dp,
        borderStart = NeonCyan.copy(alpha = 0.72f),
        borderEnd = CyberPurple.copy(alpha = 0.72f),
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_universal_search_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Search Table & Voice Command",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan
                    )
                    Text(
                        text = "Search Orders, Production, QC, Stock, Delivery & Bank",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextNebulaMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (onCloseSearch != null) {
                    IconButton(
                        onClick = onCloseSearch,
                        modifier = Modifier.testTag("dashboard_search_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close search table",
                            tint = TextNebulaMuted
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { next ->
                        query = next
                        voiceStatusMsg = null
                        if (next.isBlank()) {
                            selectedSection = null
                            onClearAiState()
                        }
                    },
                    placeholder = {
                        Text(
                            text = "Search customer, item, stock, due, date or command...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = NeonCyan
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    query = ""
                                    selectedSection = null
                                    voiceStatusMsg = null
                                    onClearAiState()
                                },
                                modifier = Modifier.testTag("dashboard_search_clear_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (query.isNotBlank() && displayMode == DashboardSearchDisplayMode.AI_CUSTOM) {
                                onAskAiFormat(query, searchReport.matchedContextForAi)
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(searchFocusRequester)
                        .testTag("dashboard_universal_search_input")
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CyberPurple.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f))
                ) {
                    IconButton(
                        onClick = { launchVoiceCommand() },
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("dashboard_voice_search_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = "Voice search command",
                            tint = NeonCyan
                        )
                    }
                }
            }

            if (!voiceStatusMsg.isNullOrBlank()) {
                Text(
                    text = voiceStatusMsg!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = PrestigeGold
                )
            }

            if (query.isBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("All", "Due", "Stock", "QC", "Delivery", "Bank").forEach { quick ->
                        FilterChip(
                            selected = quick == "All" && selectedSection == null,
                            onClick = {
                                if (quick == "All") {
                                    query = ""
                                    selectedSection = null
                                    displayMode = DashboardSearchDisplayMode.TABLE
                                } else {
                                    query = quick
                                    displayMode = DashboardSearchDisplayMode.TABLE
                                }
                            },
                            label = { Text(quick) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = GlassNavySurface.copy(alpha = 0.72f),
                                labelColor = TextIcePrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dashboard_quick_search_${quick.lowercase()}")
                        )
                    }
                }
            }

            AnimatedVisibility(visible = true) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Display format mode chips: Cards / Table / AI Custom ("je vabe caibo")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = displayMode == DashboardSearchDisplayMode.CARDS,
                            onClick = { displayMode = DashboardSearchDisplayMode.CARDS },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.ViewAgenda,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Cards (${searchReport.totalMatchedCount})") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dashboard_search_mode_cards")
                        )
                        FilterChip(
                            selected = displayMode == DashboardSearchDisplayMode.TABLE,
                            onClick = { displayMode = DashboardSearchDisplayMode.TABLE },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.TableChart,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Table View") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dashboard_search_mode_table")
                        )
                        FilterChip(
                            selected = displayMode == DashboardSearchDisplayMode.AI_CUSTOM,
                            onClick = {
                                displayMode = DashboardSearchDisplayMode.AI_CUSTOM
                                onAskAiFormat(query, searchReport.matchedContextForAi)
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("AI Custom View") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyberPurple.copy(alpha = 0.28f),
                                selectedLabelColor = NeonCyan
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dashboard_search_mode_ai")
                        )
                    }

                    // Section filter chips
                    if (searchReport.sectionCounts.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedSection == null,
                                onClick = { selectedSection = null },
                                label = { Text("All (${searchReport.results.size})") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            searchReport.sectionCounts.entries.forEach { (sec, cnt) ->
                                FilterChip(
                                    selected = selectedSection == sec,
                                    onClick = {
                                        selectedSection = if (selectedSection == sec) null else sec
                                    },
                                    label = { Text("${sec.label} ($cnt)") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        when (displayMode) {
                            DashboardSearchDisplayMode.CARDS -> {
                                if (searchReport.results.isEmpty()) {
                                    EmptySearchPromptRow(
                                        query = query.ifBlank { "All records" },
                                        onTryAi = {
                                            if (query.isNotBlank()) {
                                                displayMode = DashboardSearchDisplayMode.AI_CUSTOM
                                                onAskAiFormat(query, searchReport.matchedContextForAi)
                                            }
                                        }
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        searchReport.results.take(15).forEach { item ->
                                            SearchResultRowCard(
                                                item = item,
                                                onClick = { onExecuteAction(item.action) }
                                            )
                                        }
                                        if (searchReport.results.size > 15) {
                                            Text(
                                                text = "Showing top 15 of ${searchReport.totalMatchedCount} matches. Refine search or switch to Table / AI View.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextNebulaMuted
                                            )
                                        }
                                    }
                                }
                            }

                            DashboardSearchDisplayMode.TABLE -> {
                                if (searchReport.results.isEmpty()) {
                                    EmptySearchPromptRow(
                                        query = query.ifBlank { "All records" },
                                        onTryAi = {
                                            if (query.isNotBlank()) {
                                                displayMode = DashboardSearchDisplayMode.AI_CUSTOM
                                                onAskAiFormat(query, searchReport.matchedContextForAi)
                                            }
                                        }
                                    )
                                } else {
                                    SearchTabularBreakdownCard(
                                        results = searchReport.results.take(30),
                                        onExecuteAction = onExecuteAction
                                    )
                                }
                            }

                            DashboardSearchDisplayMode.AI_CUSTOM -> {
                                SearchAiResponseCard(
                                    query = query,
                                    aiState = searchAiState,
                                    onRegenerate = {
                                        if (query.isNotBlank()) {
                                            onAskAiFormat(query, searchReport.matchedContextForAi)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptySearchPromptRow(
    query: String,
    onTryAi: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CosmicNavySurface.copy(alpha = 0.72f),
        border = BorderStroke(0.8.dp, GlassNavyElevated),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "No direct record matched \"$query\".",
                style = MaterialTheme.typography.bodySmall,
                color = TextNebulaMuted
            )
            FilledTonalButton(
                onClick = onTryAi,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Ask AI to Analyze & Format")
            }
        }
    }
}

@Composable
private fun SearchResultRowCard(
    item: DashboardSearchResultItem,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = CosmicNavySurface.copy(alpha = 0.85f),
        border = BorderStroke(0.9.dp, NeonCyan.copy(alpha = 0.3f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("search_result_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = CyberPurple.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = item.section.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (item.secondaryBadge.isNotBlank()) {
                        Text(
                            text = item.secondaryBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = PrestigeGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextIcePrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextNebulaMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.metricBadge,
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    color = NeonEmerald
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = "Open item",
                    tint = NeonCyan,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun SearchTabularBreakdownCard(
    results: List<DashboardSearchResultItem>,
    onExecuteAction: (DashboardSearchAction) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CosmicNavySurface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_search_table_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TableCell("Section", 88, bold = true, color = NeonCyan)
                TableCell("Date", 88, bold = true, color = NeonCyan)
                TableCell("Party / Type", 120, bold = true, color = NeonCyan)
                TableCell("Item / Details", 150, bold = true, color = NeonCyan)
                TableCell("Value / Qty", 110, bold = true, color = NeonCyan)
                TableCell("Status", 96, bold = true, color = NeonCyan)
            }
            HorizontalDivider(color = NeonCyan.copy(alpha = 0.25f))
            results.forEach { row ->
                val cols = row.tableColumns
                Surface(
                    onClick = { onExecuteAction(row.action) },
                    color = GlassNavySurface.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TableCell(cols.getOrElse(0) { row.section.label }, 88)
                        TableCell(cols.getOrElse(1) { row.dateKey.ifBlank { "-" } }, 88)
                        TableCell(cols.getOrElse(2) { "-" }, 120)
                        TableCell(cols.getOrElse(3) { row.title }, 150)
                        TableCell(cols.getOrElse(4) { row.metricBadge }, 110, color = NeonEmerald)
                        TableCell(cols.getOrElse(5) { row.secondaryBadge }, 96, color = PrestigeGold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TableCell(
    text: String,
    widthDp: Int,
    bold: Boolean = false,
    color: androidx.compose.ui.graphics.Color = TextIcePrimary
) {
    Text(
        text = text.ifBlank { "-" },
        style = MaterialTheme.typography.labelSmall,
        fontFamily = JetBrainsMonoFamily,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(widthDp.dp)
    )
}

@Composable
private fun SearchAiResponseCard(
    query: String,
    aiState: AiUiState,
    onRegenerate: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CosmicNavySurface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, CyberPurple.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_search_ai_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "AI Custom Output",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCyan
                    )
                }
                OutlinedButton(
                    onClick = onRegenerate,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dashboard_search_ai_refresh_btn")
                ) {
                    Text("Refresh")
                }
            }

            when (aiState) {
                is AiUiState.Idle -> {
                    Text(
                        text = "Tap Refresh to format \"$query\" in your requested style.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextNebulaMuted
                    )
                }
                is AiUiState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Analyzing full app data & formatting...",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextIcePrimary
                        )
                    }
                }
                is AiUiState.Streaming -> {
                    Text(
                        text = aiState.text,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = TextIcePrimary
                    )
                }
                is AiUiState.Success -> {
                    Text(
                        text = aiState.text,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = TextIcePrimary
                    )
                }
                is AiUiState.Error -> {
                    Text(
                        text = aiState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonRose
                    )
                }
            }
        }
    }
}
