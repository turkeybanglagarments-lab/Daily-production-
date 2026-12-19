package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ai.AiToolPreset
import com.example.ai.AiUiState
import com.example.ai.DailyOpsAiViewModel
import com.example.ui.components.BackSubheaderButton
import com.example.ui.components.BackToHome3DButton
import com.example.ui.components.Floating3DIconBadge
import com.example.ui.components.FuturisticGradientButton
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.SecureConnectionBadge
import com.example.ui.components.VaultSecurityPrefs
import com.example.ui.theme.CosmicNavySurface
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.ErrorContainerDark
import com.example.ui.theme.GlassNavyElevated
import com.example.ui.theme.GlassNavySurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.OnErrorContainerDark
import com.example.ui.theme.PrestigeAmber
import com.example.ui.theme.PrestigeGold
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted
import com.example.ui.viewmodel.DailyOpsDashboardUi

@Composable
fun AiToolsDashboardScreen(
    dashboard: DailyOpsDashboardUi,
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier,
    aiViewModel: DailyOpsAiViewModel = viewModel()
) {
    BackHandler(onBack = onBackToHome)

    val context = LocalContext.current
    val aiState by aiViewModel.uiState.collectAsStateWithLifecycle()
    var customPrompt by remember { mutableStateOf("") }
    var billingCycle by remember { mutableStateOf(VaultSecurityPrefs.getProPlanCycle(context)) }
    var selectedProBadgeNote by remember { mutableStateOf<String?>(null) }

    val infiniteTransition = rememberInfiniteTransition(label = "mascot_float")
    val mascotFloatY by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_bob"
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BackSubheaderButton(onClick = onBackToHome)
                SecureConnectionBadge(label = "NEURAL CORE • LIVE")
            }

            // 3D Robot Mascot Hero Card
            GlassNeonCard(
                cornerRadius = 26.dp,
                borderStart = NeonCyan.copy(0.85f),
                borderEnd = CyberPurple.copy(0.85f),
                containerAlpha = 0.80f,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .offset(y = mascotFloatY.dp)
                            .size(104.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(
                                width = 1.6.dp,
                                brush = Brush.linearGradient(listOf(NeonCyan, CyberPurple, PrestigeGold)),
                                shape = RoundedCornerShape(22.dp)
                            )
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_robot_mascot_1797676447046),
                            contentDescription = "3D AI Robot Mascot",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = NeonCyan.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, NeonCyan.copy(0.55f))
                        ) {
                            Text(
                                text = "DAILYOPS AI COPILOT",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = NeonCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "AI Tools Dashboard",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextIcePrimary
                        )
                        Text(
                            text = "Live intelligence over ${dashboard.orders.size} orders, ${dashboard.productions.size} batches & ${dashboard.deliveries.size} deliveries.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextNebulaMuted
                        )
                    }
                }
            }

            // 2x2 Futuristic AI Tool Cards
            Text(
                text = "One-Tap AI Operations Tools",
                style = MaterialTheme.typography.titleMedium,
                color = TextIcePrimary
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AiPresetToolCard(
                        preset = AiToolPreset.OPS_BRIEF,
                        icon = Icons.Outlined.AutoAwesome,
                        glowColor = NeonCyan,
                        onClick = { aiViewModel.runPresetTool(AiToolPreset.OPS_BRIEF, dashboard) },
                        modifier = Modifier.weight(1f)
                    )
                    AiPresetToolCard(
                        preset = AiToolPreset.PRODUCTION_PLAN,
                        icon = Icons.Outlined.Factory,
                        glowColor = CyberPurple,
                        onClick = { aiViewModel.runPresetTool(AiToolPreset.PRODUCTION_PLAN, dashboard) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AiPresetToolCard(
                        preset = AiToolPreset.PAYMENT_FOLLOWUP,
                        icon = Icons.Outlined.Payments,
                        glowColor = PrestigeGold,
                        onClick = { aiViewModel.runPresetTool(AiToolPreset.PAYMENT_FOLLOWUP, dashboard) },
                        modifier = Modifier.weight(1f)
                    )
                    AiPresetToolCard(
                        preset = AiToolPreset.DELIVERY_ROUTE,
                        icon = Icons.Outlined.LocalShipping,
                        glowColor = NeonBlue,
                        onClick = { aiViewModel.runPresetTool(AiToolPreset.DELIVERY_ROUTE, dashboard) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Custom Prompt Input Bar
            GlassNeonCard(
                cornerRadius = 20.dp,
                borderStart = NeonBlue.copy(0.6f),
                borderEnd = NeonCyan.copy(0.6f),
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customPrompt,
                        onValueChange = { customPrompt = it.take(300) },
                        placeholder = {
                            Text(
                                "Ask AI about orders, due cash or batch output...",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextNebulaMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = GlassNavyElevated,
                            focusedContainerColor = CosmicNavySurface.copy(0.85f),
                            unfocusedContainerColor = CosmicNavySurface.copy(0.85f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_custom_prompt_input")
                    )
                    IconButton(
                        onClick = {
                            if (customPrompt.isNotBlank() && aiState !is AiUiState.Loading) {
                                val promptToSend = customPrompt
                                customPrompt = ""
                                aiViewModel.askCustomPrompt(promptToSend, dashboard)
                            }
                        },
                        enabled = customPrompt.isNotBlank() && aiState !is AiUiState.Loading,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(listOf(NeonBlue, CyberPurple))
                            )
                            .testTag("ai_send_prompt_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Send,
                            contentDescription = "Ask AI",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Streaming AI Output Console
            GlassNeonCard(
                cornerRadius = 22.dp,
                borderStart = CyberPurple.copy(0.65f),
                borderEnd = NeonCyan.copy(0.65f),
                containerAlpha = 0.82f
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (val s = aiState) {
                                is AiUiState.Streaming -> "${s.toolTitle} • Streaming"
                                is AiUiState.Success -> s.toolTitle
                                is AiUiState.Loading -> "Analyzing DailyOps..."
                                is AiUiState.Error -> "AI Telemetry Error"
                                AiUiState.Idle -> "Neural Output Console"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = NeonCyan
                        )
                        if (aiState is AiUiState.Loading || aiState is AiUiState.Streaming) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = NeonCyan,
                                strokeWidth = 2.dp
                            )
                        }
                    }

                    when (val state = aiState) {
                        AiUiState.Idle -> {
                            Text(
                                text = "Select any AI tool card above or enter a custom question. The 3D Robot Copilot analyzes your live orders, partial payments, production batches, and delivery queue.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextNebulaMuted
                            )
                        }

                        AiUiState.Loading -> {
                            Text(
                                text = "Connecting to Gemini neural core...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextNebulaMuted
                            )
                        }

                        is AiUiState.Streaming -> {
                            Text(
                                text = state.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextIcePrimary,
                                modifier = Modifier.testTag("ai_response_text")
                            )
                        }

                        is AiUiState.Success -> {
                            Text(
                                text = state.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextIcePrimary,
                                modifier = Modifier.testTag("ai_response_text")
                            )
                        }

                        is AiUiState.Error -> {
                            Surface(
                                color = ErrorContainerDark,
                                contentColor = OnErrorContainerDark,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Premium Subscription Section
            Text(
                text = "Premium Subscription",
                style = MaterialTheme.typography.titleMedium,
                color = PrestigeGold
            )

            GlassNeonCard(
                cornerRadius = 24.dp,
                borderStart = PrestigeGold.copy(0.85f),
                borderEnd = CyberPurple.copy(0.80f),
                containerAlpha = 0.85f
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Floating3DIconBadge(
                                icon = Icons.Outlined.WorkspacePremium,
                                size = 46.dp,
                                primaryGlow = PrestigeGold,
                                secondaryGlow = CyberPurple
                            )
                            Column {
                                Text(
                                    text = "DailyOps Cyber Pro",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PrestigeGold
                                )
                                Text(
                                    text = "Enterprise AI & Multi-Shift Command",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextNebulaMuted
                                )
                            }
                        }
                    }

                    // Monthly vs Annual Plan Switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(CosmicNavySurface)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("MONTHLY" to "Monthly • ৳499", "ANNUAL" to "Annual • ৳3,990 (-33%)").forEach { (key, label) ->
                            val selected = billingCycle == key
                            Surface(
                                onClick = {
                                    billingCycle = key
                                    VaultSecurityPrefs.setProPlanCycle(context, key)
                                    selectedProBadgeNote = null
                                },
                                shape = RoundedCornerShape(11.dp),
                                color = if (selected) PrestigeGold.copy(alpha = 0.22f) else Color.Transparent,
                                border = if (selected) BorderStroke(1.dp, PrestigeGold.copy(0.75f)) else null,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) PrestigeGold else TextNebulaMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    val perks = listOf(
                        "Unlimited Gemini AI Ops Briefs & Demand Forecasts",
                        "3D Holographic Biometric + PIN Vault Protection",
                        "Multi-Shift Production Bottleneck Alerts",
                        "Priority Cloud Sync & Exportable Ledger Snapshots"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        perks.forEach { perk ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = PrestigeGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = perk,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextIcePrimary
                                )
                            }
                        }
                    }

                    selectedProBadgeNote?.let { note ->
                        Surface(
                            color = NeonEmerald.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, NeonEmerald.copy(0.45f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonEmerald,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    FuturisticGradientButton(
                        text = if (billingCycle == "ANNUAL") "Select Cyber Pro Annual (৳3,990/yr)" else "Select Cyber Pro Monthly (৳499/mo)",
                        icon = Icons.Outlined.WorkspacePremium,
                        gradientColors = listOf(PrestigeGold, PrestigeAmber),
                        contentColor = Color(0xFF231600),
                        onClick = {
                            selectedProBadgeNote = "Cyber Pro (${billingCycle.lowercase()}) plan preview active — all AI tools & 3D Vault features are unlocked in this build."
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pro_plan_select_button")
                    )
                }
            }

            BackToHome3DButton(
                onClick = onBackToHome,
                label = "Back to Home Dashboard"
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AiPresetToolCard(
    preset: AiToolPreset,
    icon: ImageVector,
    glowColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassNeonCard(
        cornerRadius = 18.dp,
        borderStart = glowColor.copy(0.75f),
        borderEnd = CyberPurple.copy(0.55f),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier.testTag("ai_tool_${preset.name.lowercase()}")
    ) {
        Floating3DIconBadge(
            icon = icon,
            size = 40.dp,
            primaryGlow = glowColor,
            secondaryGlow = CyberPurple,
            animateFloat = false
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = preset.title,
            style = MaterialTheme.typography.titleSmall,
            color = TextIcePrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = preset.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextNebulaMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
