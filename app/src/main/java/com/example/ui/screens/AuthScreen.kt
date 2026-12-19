package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.BuildConfig
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.ui.components.Floating3DIconBadge
import com.example.ui.components.FuturisticGradientButton
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.HolographicScannerRing
import com.example.ui.components.SecureConnectionBadge
import com.example.ui.components.SpaceCyberBackdrop
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.ErrorContainerDark
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.OnErrorContainerDark
import com.example.ui.theme.PrestigeGold
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted
import kotlinx.coroutines.delay

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isCheckingAutoSignIn by remember { mutableStateOf(true) }
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var previewScanProgress by remember { mutableFloatStateOf(0.72f) }
    var isScannerPulse by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingAutoSignIn = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingAutoSignIn = false
            },
            scope = scope
        )
    }

    LaunchedEffect(isScannerPulse) {
        if (isScannerPulse) {
            for (step in 1..16) {
                delay(40L)
                previewScanProgress = step / 16f
            }
            isScannerPulse = false
        }
    }

    SpaceCyberBackdrop(
        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 540.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SecureConnectionBadge(label = "SECURE LINK • CLOUD ENCRYPTED")

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3D Holographic Scanner Ring + Robot Mascot Orb
                    Box(contentAlignment = Alignment.Center) {
                        HolographicScannerRing(
                            progress = previewScanProgress,
                            isScanning = isScannerPulse || isSigningIn,
                            isVerified = false,
                            isFaceMode = false,
                            onTapScan = { isScannerPulse = true },
                            ringSize = 184.dp
                        )
                        Image(
                            painter = painterResource(id = R.drawable.img_robot_mascot_1797676447046),
                            contentDescription = "3D DailyOps Robot Mascot",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(58.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 1.5.dp,
                                    brush = Brush.linearGradient(listOf(NeonCyan, CyberPurple)),
                                    shape = CircleShape
                                )
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "DailyOps",
                        style = MaterialTheme.typography.displaySmall,
                        color = TextIcePrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Futuristic 3D command center for customer orders, production batches, delivery tracking & AI ops.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextNebulaMuted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    GlassNeonCard(
                        cornerRadius = 22.dp,
                        borderStart = NeonCyan.copy(0.6f),
                        borderEnd = CyberPurple.copy(0.6f),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            AuthCyberFeatureRow(
                                icon = Icons.Outlined.Fingerprint,
                                glowColor = NeonBlue,
                                title = "3D Holographic Access Vault",
                                subtitle = "Fingerprint, Face ID, PIN & Password protection inside"
                            )
                            AuthCyberFeatureRow(
                                icon = Icons.Outlined.AutoAwesome,
                                glowColor = CyberPurple,
                                title = "AI Robot Ops Assistant",
                                subtitle = "Live Gemini briefs, batch plans & customer follow-ups"
                            )
                            AuthCyberFeatureRow(
                                icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                                glowColor = PrestigeGold,
                                title = "Orders -> Production -> Delivery",
                                subtitle = "Automated workflow pipeline synced in real time"
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            color = ErrorContainerDark,
                            contentColor = OnErrorContainerDark,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (isSigningIn || isCheckingAutoSignIn) {
                        GlassNeonCard(
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(vertical = 14.dp, horizontal = 18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = NeonCyan,
                                    strokeWidth = 2.5.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = if (isCheckingAutoSignIn) "Verifying encrypted session..." else "Authenticating with Google...",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextIcePrimary
                                )
                            }
                        }
                    } else {
                        FuturisticGradientButton(
                            text = "Sign in with Google",
                            icon = Icons.AutoMirrored.Filled.Login,
                            gradientColors = listOf(NeonBlue, CyberPurple, NeonCyan),
                            contentColor = Color.White,
                            cornerRadius = 18.dp,
                            onClick = {
                                errorMessage = null
                                isSigningIn = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isSigningIn = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isSigningIn = false
                                        errorMessage = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { msg ->
                                        isSigningIn = false
                                        errorMessage = msg
                                    }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("google_sign_in_button")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Your daily records are privately synced to your Google account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextNebulaMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("auth_version_text")
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthCyberFeatureRow(
    icon: ImageVector,
    glowColor: Color,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Floating3DIconBadge(
            icon = icon,
            size = 42.dp,
            primaryGlow = glowColor,
            secondaryGlow = CyberPurple,
            animateFloat = false
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = TextIcePrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextNebulaMuted
            )
        }
    }
}
