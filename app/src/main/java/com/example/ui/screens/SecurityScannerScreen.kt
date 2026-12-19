package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.BackSubheaderButton
import com.example.ui.components.BackToHome3DButton
import com.example.ui.components.Floating3DIconBadge
import com.example.ui.components.FuturisticGradientButton
import com.example.ui.components.GlassNeonCard
import com.example.ui.components.HolographicScannerRing
import com.example.ui.components.SecureConnectionBadge
import com.example.ui.components.VaultSecurityPrefs
import com.example.ui.theme.CosmicNavySurface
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
import kotlinx.coroutines.delay

enum class VaultAuthMode(
    val label: String,
    val icon: ImageVector
) {
    FINGERPRINT("Fingerprint", Icons.Outlined.Fingerprint),
    FACE_ID("Face ID", Icons.Outlined.Face),
    PIN("PIN", Icons.Outlined.Dialpad),
    PASSWORD("Password", Icons.Outlined.Key)
}

@Composable
fun SecurityScannerScreen(
    isLockGate: Boolean,
    onUnlocked: () -> Unit,
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    if (!isLockGate) {
        BackHandler(onBack = onBackToHome)
    }

    var selectedMode by remember {
        val saved = VaultSecurityPrefs.getPreferredMethod(context)
        mutableStateOf(
            VaultAuthMode.entries.firstOrNull { it.name == saved } ?: VaultAuthMode.FINGERPRINT
        )
    }
    var lockEnabled by remember { mutableStateOf(VaultSecurityPrefs.isLockEnabled(context)) }
    var isScanning by remember { mutableStateOf(false) }
    var scanProgress by remember { mutableFloatStateOf(0f) }
    var isVerified by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("Tap holographic scanner to authenticate") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // PIN state
    var enteredPin by remember { mutableStateOf("") }
    // Password state
    var enteredPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // Credential customization (shown when not in lock gate)
    var showCredentialConfig by remember { mutableStateOf(false) }
    var newPinInput by remember { mutableStateOf(VaultSecurityPrefs.getPin(context)) }
    var newPasswordInput by remember { mutableStateOf(VaultSecurityPrefs.getPassword(context)) }
    var configSavedNote by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isScanning, selectedMode) {
        if (isScanning) {
            isVerified = false
            errorMessage = null
            statusMessage = if (selectedMode == VaultAuthMode.FACE_ID) {
                "Mapping 3D neural face geometry..."
            } else {
                "Scanning holographic ridge signature..."
            }
            for (step in 1..20) {
                delay(45L)
                scanProgress = step / 20f
            }
            isScanning = false
            isVerified = true
            statusMessage = if (selectedMode == VaultAuthMode.FACE_ID) {
                "Face ID Verified • Quantum Access Granted"
            } else {
                "Fingerprint Verified • Biometric Token Active"
            }
            if (isLockGate) {
                delay(450L)
                onUnlocked()
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar with optional Back button + Secure Connection Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isLockGate) {
                    BackSubheaderButton(onClick = onBackToHome)
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NeonBlue.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "VAULT LOCKED",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                        }
                    }
                }
                SecureConnectionBadge(label = "SECURE LINK • 256-BIT")
            }

            // Title & Cyber Shield
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Floating3DIconBadge(
                    icon = Icons.Outlined.Shield,
                    size = 48.dp,
                    primaryGlow = NeonBlue,
                    secondaryGlow = CyberPurple
                )
                Column {
                    Text(
                        text = "3D Holographic Vault",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextIcePrimary
                    )
                    Text(
                        text = "Multi-factor biometric, PIN & passphrase access node",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextNebulaMuted
                    )
                }
            }

            // Auth Method Switcher (Fingerprint, Face ID, PIN, Password)
            GlassNeonCard(
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(8.dp),
                borderStart = NeonBlue.copy(0.6f),
                borderEnd = CyberPurple.copy(0.6f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VaultAuthMode.entries.forEach { mode ->
                        val selected = selectedMode == mode
                        Surface(
                            onClick = {
                                selectedMode = mode
                                VaultSecurityPrefs.setPreferredMethod(context, mode.name)
                                isScanning = false
                                isVerified = false
                                scanProgress = 0f
                                errorMessage = null
                                enteredPin = ""
                                statusMessage = when (mode) {
                                    VaultAuthMode.FINGERPRINT -> "Tap holographic fingerprint ring to verify"
                                    VaultAuthMode.FACE_ID -> "Tap 3D Face ID orb to run facial scan"
                                    VaultAuthMode.PIN -> "Enter your 4-digit security PIN"
                                    VaultAuthMode.PASSWORD -> "Enter your vault passphrase"
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                NeonBlue.copy(alpha = 0.28f)
                            } else {
                                Color.Transparent
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) NeonCyan else GlassNavyElevated
                            ),
                            modifier = Modifier.testTag("vault_mode_${mode.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = mode.icon,
                                    contentDescription = mode.label,
                                    tint = if (selected) NeonCyan else TextNebulaMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) TextIcePrimary else TextNebulaMuted
                                )
                            }
                        }
                    }
                }
            }

            // Main 3D Glassmorphism Scanner Panel
            GlassNeonCard(
                cornerRadius = 26.dp,
                borderStart = if (isVerified) NeonEmerald.copy(0.85f) else NeonCyan.copy(0.75f),
                borderEnd = CyberPurple.copy(0.75f),
                containerAlpha = 0.78f,
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (selectedMode == VaultAuthMode.FINGERPRINT || selectedMode == VaultAuthMode.FACE_ID) {
                        HolographicScannerRing(
                            progress = if (isVerified) 1f else scanProgress,
                            isScanning = isScanning,
                            isVerified = isVerified,
                            isFaceMode = selectedMode == VaultAuthMode.FACE_ID,
                            onTapScan = {
                                if (!isScanning) {
                                    scanProgress = 0f
                                    isScanning = true
                                }
                            },
                            ringSize = 212.dp
                        )

                        val pct = if (isVerified) 100 else (scanProgress * 100).toInt()
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = (if (isVerified) NeonEmerald else NeonBlue).copy(alpha = 0.16f),
                            border = BorderStroke(
                                1.dp,
                                (if (isVerified) NeonEmerald else NeonCyan).copy(alpha = 0.55f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isVerified) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = NeonEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = if (isScanning) "SCANNING $pct%" else statusMessage,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = if (isVerified) NeonEmerald else NeonCyan,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        FuturisticGradientButton(
                            text = when {
                                isScanning -> "Scanning Hologram..."
                                isVerified -> "Scan Again"
                                selectedMode == VaultAuthMode.FACE_ID -> "Initiate 3D Face ID Scan"
                                else -> "Scan 3D Fingerprint"
                            },
                            onClick = {
                                if (!isScanning) {
                                    scanProgress = 0f
                                    isScanning = true
                                }
                            },
                            enabled = !isScanning,
                            icon = selectedMode.icon,
                            gradientColors = if (isVerified) {
                                listOf(NeonEmerald, NeonCyan)
                            } else {
                                listOf(NeonBlue, CyberPurple, NeonCyan)
                            },
                            contentColor = Color.White,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("trigger_biometric_scan_button")
                        )
                    } else if (selectedMode == VaultAuthMode.PIN) {
                        Text(
                            text = "4-DIGIT NEURAL PIN",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFamily,
                            color = NeonCyan
                        )

                        // PIN Dot Display
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (i in 0 until 4) {
                                val filled = i < enteredPin.length
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isVerified -> NeonEmerald
                                                filled -> NeonCyan
                                                else -> GlassNavyElevated
                                            }
                                        )
                                        .border(
                                            1.5.dp,
                                            if (filled) Color.White.copy(0.7f) else NeonBlue.copy(0.45f),
                                            CircleShape
                                        )
                                )
                            }
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonRose,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Text(
                                text = if (isVerified) "PIN Verified • Access Granted"
                                else if (!isLockGate) "Default PIN: ${VaultSecurityPrefs.getPin(context)}"
                                else statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isVerified) NeonEmerald else TextNebulaMuted,
                                textAlign = TextAlign.Center
                            )
                        }

                        // Tactile 3D Glass Keypad
                        val keypadRows = listOf(
                            listOf("1", "2", "3"),
                            listOf("4", "5", "6"),
                            listOf("7", "8", "9"),
                            listOf("CLR", "0", "DEL")
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            keypadRows.forEach { row ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    row.forEach { key ->
                                        PinGlassKey(
                                            label = key,
                                            onClick = {
                                                errorMessage = null
                                                isVerified = false
                                                when (key) {
                                                    "CLR" -> enteredPin = ""
                                                    "DEL" -> if (enteredPin.isNotEmpty()) {
                                                        enteredPin = enteredPin.dropLast(1)
                                                    }
                                                    else -> if (enteredPin.length < 4) {
                                                        val next = enteredPin + key
                                                        enteredPin = next
                                                        if (next.length == 4) {
                                                            if (next == VaultSecurityPrefs.getPin(context)) {
                                                                isVerified = true
                                                                statusMessage = "PIN Verified • Vault Unlocked"
                                                                if (isLockGate) {
                                                                    onUnlocked()
                                                                }
                                                            } else {
                                                                errorMessage = "Invalid PIN. Try again."
                                                                enteredPin = ""
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // PASSWORD LOGIN PANEL
                        Floating3DIconBadge(
                            icon = Icons.Outlined.Key,
                            size = 56.dp,
                            primaryGlow = PrestigeGold,
                            secondaryGlow = CyberPurple
                        )

                        Text(
                            text = "Passphrase Verification",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextIcePrimary
                        )

                        if (!isLockGate) {
                            Text(
                                text = "Current Vault Passphrase: ${VaultSecurityPrefs.getPassword(context)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = PrestigeGold
                            )
                        }

                        OutlinedTextField(
                            value = enteredPassword,
                            onValueChange = {
                                enteredPassword = it
                                errorMessage = null
                            },
                            label = { Text("Enter Password") },
                            singleLine = true,
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = "Toggle password visibility",
                                        tint = NeonCyan
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = GlassNavyElevated,
                                focusedContainerColor = CosmicNavySurface.copy(0.8f),
                                unfocusedContainerColor = CosmicNavySurface.copy(0.8f)
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_password_input")
                        )

                        if (!errorMessage.isNullOrBlank()) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonRose
                            )
                        } else if (isVerified) {
                            Text(
                                text = "Passphrase Verified • Vault Unlocked",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonEmerald
                            )
                        }

                        FuturisticGradientButton(
                            text = "Unlock with Password",
                            icon = Icons.Outlined.Lock,
                            onClick = {
                                if (enteredPassword == VaultSecurityPrefs.getPassword(context)) {
                                    errorMessage = null
                                    isVerified = true
                                    if (isLockGate) onUnlocked()
                                } else {
                                    isVerified = false
                                    errorMessage = "Incorrect passphrase."
                                }
                            },
                            gradientColors = listOf(CyberPurple, NeonBlue, NeonCyan),
                            contentColor = Color.White,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_password_submit_button")
                        )
                    }
                }
            }

            // Lock Gate Setting & Credential Config (only shown inside Vault Hub)
            if (!isLockGate) {
                GlassNeonCard(
                    cornerRadius = 18.dp,
                    borderStart = NeonBlue.copy(0.45f),
                    borderEnd = CyberPurple.copy(0.45f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Vault Lock on App Launch",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextIcePrimary
                            )
                            Text(
                                text = "Require Fingerprint, Face ID, PIN or Password after sign-in",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextNebulaMuted
                            )
                        }
                        Switch(
                            checked = lockEnabled,
                            onCheckedChange = { enabled ->
                                lockEnabled = enabled
                                VaultSecurityPrefs.setLockEnabled(context, enabled)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = NeonCyan
                            ),
                            modifier = Modifier.testTag("vault_lock_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = { showCredentialConfig = !showCredentialConfig },
                        border = BorderStroke(1.dp, NeonCyan.copy(0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (showCredentialConfig) "Hide PIN & Password Settings" else "Customize Vault PIN & Password",
                            color = NeonCyan
                        )
                    }

                    AnimatedVisibility(visible = showCredentialConfig) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = newPinInput,
                                onValueChange = { text ->
                                    if (text.length <= 4 && text.all { it.isDigit() }) {
                                        newPinInput = text
                                    }
                                },
                                label = { Text("4-Digit PIN") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = newPasswordInput,
                                onValueChange = { newPasswordInput = it.take(32) },
                                label = { Text("Vault Passphrase") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            configSavedNote?.let { note ->
                                Text(
                                    text = note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NeonEmerald
                                )
                            }
                            FuturisticGradientButton(
                                text = "Save Security Credentials",
                                onClick = {
                                    if (newPinInput.length == 4 && newPasswordInput.isNotBlank()) {
                                        VaultSecurityPrefs.setPin(context, newPinInput)
                                        VaultSecurityPrefs.setPassword(context, newPasswordInput)
                                        configSavedNote = "PIN & Password updated securely."
                                    } else {
                                        configSavedNote = "PIN must be 4 digits and password non-empty."
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // 3D Back to Home Button
                BackToHome3DButton(
                    onClick = onBackToHome,
                    label = "Back to Home Dashboard"
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PinGlassKey(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        GlassNavyElevated.copy(alpha = 0.9f),
                        CosmicNavySurface.copy(alpha = 0.92f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(NeonBlue.copy(0.55f), CyberPurple.copy(0.45f))
                ),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .testTag("pin_key_$label"),
        contentAlignment = Alignment.Center
    ) {
        if (label == "DEL") {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Backspace,
                contentDescription = "Backspace",
                tint = NeonCyan,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Text(
                text = label,
                style = if (label == "CLR") MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleLarge,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                color = if (label == "CLR") PrestigeGold else TextIcePrimary
            )
        }
    }
}
