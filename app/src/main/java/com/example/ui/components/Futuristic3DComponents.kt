package com.example.ui.components

import android.content.Context
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CosmicNavySurface
import com.example.ui.theme.CyberPurple
import com.example.ui.theme.DeepNavyBg
import com.example.ui.theme.GlassNavyElevated
import com.example.ui.theme.GlassNavySurface
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.PrestigeGold
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.TextIcePrimary
import kotlin.math.cos
import kotlin.math.sin

object VaultSecurityPrefs {
    private const val PREFS_NAME = "dailyops_security_vault"
    private const val KEY_LOCK_ENABLED = "vault_lock_enabled"
    private const val KEY_PIN = "vault_pin"
    private const val KEY_PASSWORD = "vault_password"
    private const val KEY_METHOD = "vault_method"
    private const val KEY_PRO_PLAN = "pro_plan_cycle"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isLockEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LOCK_ENABLED, false)

    fun setLockEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_LOCK_ENABLED, enabled).apply()
    }

    fun getPin(context: Context): String =
        prefs(context).getString(KEY_PIN, "2026") ?: "2026"

    fun setPin(context: Context, pin: String) {
        prefs(context).edit().putString(KEY_PIN, pin).apply()
    }

    fun getPassword(context: Context): String =
        prefs(context).getString(KEY_PASSWORD, "dailyops") ?: "dailyops"

    fun setPassword(context: Context, password: String) {
        prefs(context).edit().putString(KEY_PASSWORD, password).apply()
    }

    fun getPreferredMethod(context: Context): String =
        prefs(context).getString(KEY_METHOD, "FINGERPRINT") ?: "FINGERPRINT"

    fun setPreferredMethod(context: Context, method: String) {
        prefs(context).edit().putString(KEY_METHOD, method).apply()
    }

    fun getProPlanCycle(context: Context): String =
        prefs(context).getString(KEY_PRO_PLAN, "ANNUAL") ?: "ANNUAL"

    fun setProPlanCycle(context: Context, cycle: String) {
        prefs(context).edit().putString(KEY_PRO_PLAN, cycle).apply()
    }
}

@Composable
fun SpaceCyberBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "space_bg")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "nebula_pulse"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        SpaceVoid,
                        DeepNavyBg,
                        Color(0xFF0A112D),
                        SpaceVoid
                    )
                )
            )
            .drawBehind {
                // Top-left Neon Blue + Cyan cosmic nebula glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonBlue.copy(alpha = 0.22f * pulse),
                            NeonCyan.copy(alpha = 0.08f * pulse),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.12f, size.height * 0.10f),
                        radius = size.maxDimension * 0.55f
                    ),
                    center = Offset(size.width * 0.12f, size.height * 0.10f),
                    radius = size.maxDimension * 0.55f
                )

                // Mid-right Cyber Purple nebula glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CyberPurple.copy(alpha = 0.22f * pulse),
                            NeonBlue.copy(alpha = 0.07f * pulse),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.92f, size.height * 0.42f),
                        radius = size.maxDimension * 0.50f
                    ),
                    center = Offset(size.width * 0.92f, size.height * 0.42f),
                    radius = size.maxDimension * 0.50f
                )

                // Subtle bottom cyan/gold floor glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonCyan.copy(alpha = 0.12f),
                            PrestigeGold.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.95f),
                        radius = size.maxDimension * 0.45f
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.95f),
                    radius = size.maxDimension * 0.45f
                )

                // Subtle futuristic coordinate stars & grid dots
                val step = 64.dp.toPx()
                var x = step * 0.5f
                while (x < size.width) {
                    var y = step * 0.5f
                    while (y < size.height) {
                        drawCircle(
                            color = TextIcePrimary.copy(alpha = 0.06f),
                            radius = 1.2.dp.toPx(),
                            center = Offset(x, y)
                        )
                        y += step
                    }
                    x += step
                }
            },
        content = content
    )
}

@Composable
fun GlassNeonCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderStart: Color = NeonCyan.copy(alpha = 0.55f),
    borderEnd: Color = CyberPurple.copy(alpha = 0.45f),
    containerAlpha: Float = 0.72f,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "glass_card_scale"
    )
    val shape = RoundedCornerShape(cornerRadius)

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(color = NeonCyan),
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        GlassNavyElevated.copy(alpha = containerAlpha),
                        CosmicNavySurface.copy(alpha = (containerAlpha + 0.14f).coerceAtMost(0.95f)),
                        GlassNavySurface.copy(alpha = containerAlpha)
                    )
                ),
                shape = shape
            )
            .border(
                width = 1.15.dp,
                brush = Brush.linearGradient(
                    colors = listOf(borderStart, borderEnd)
                ),
                shape = shape
            )
            .then(clickModifier)
    ) {
        // Specular 3D top glass rim highlight
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.24f),
                            Color.Transparent
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun FuturisticGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    gradientColors: List<Color> = listOf(NeonBlue, NeonCyan),
    contentColor: Color = Color(0xFF031424),
    cornerRadius: Dp = 16.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "btn_scale"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val effectiveColors = if (enabled) gradientColors else gradientColors.map { it.copy(alpha = 0.35f) }

    Box(
        modifier = modifier
            .heightIn(min = 50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                brush = Brush.horizontalGradient(effectiveColors),
                shape = shape
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (enabled) 0.45f else 0.15f),
                        Color.Transparent
                    )
                ),
                shape = shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.White),
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) contentColor else contentColor.copy(alpha = 0.6f),
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (enabled) contentColor else contentColor.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun Floating3DIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    primaryGlow: Color = NeonCyan,
    secondaryGlow: Color = CyberPurple,
    animateFloat: Boolean = true
) {
    val yOffset = if (animateFloat) {
        val infiniteTransition = rememberInfiniteTransition(label = "float_badge")
        val offset by infiniteTransition.animateFloat(
            initialValue = -2.5f,
            targetValue = 2.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bob"
        )
        offset.dp
    } else {
        0.dp
    }

    Box(
        modifier = modifier
            .offset(y = yOffset)
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.28f),
                        secondaryGlow.copy(alpha = 0.22f)
                    )
                )
            )
            .border(
                width = 1.1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.85f),
                        secondaryGlow.copy(alpha = 0.65f)
                    )
                ),
                shape = RoundedCornerShape(14.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = primaryGlow,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@Composable
fun SecureConnectionBadge(
    modifier: Modifier = Modifier,
    label: String = "SECURE CONNECTION • TLS 1.3"
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sec_pulse")
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )

    Surface(
        shape = RoundedCornerShape(100.dp),
        color = NeonEmerald.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.48f)),
        modifier = modifier.testTag("secure_connection_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(NeonEmerald.copy(alpha = dotAlpha))
            )
            Icon(
                imageVector = Icons.Outlined.VerifiedUser,
                contentDescription = null,
                tint = NeonEmerald,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFamily,
                color = NeonEmerald,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun HolographicScannerRing(
    progress: Float,
    isScanning: Boolean,
    isVerified: Boolean,
    isFaceMode: Boolean,
    onTapScan: () -> Unit,
    modifier: Modifier = Modifier,
    ringSize: Dp = 204.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "holo_ring")
    val outerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isScanning) 1800 else 5500, easing = LinearEasing)
        ),
        label = "outer_rot"
    )
    val innerAngle by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isScanning) 1400 else 4200, easing = LinearEasing)
        ),
        label = "inner_rot"
    )
    val beamPos by infiniteTransition.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beam_pos"
    )
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_glow"
    )

    val coreColor = when {
        isVerified -> NeonEmerald
        isScanning -> NeonCyan
        else -> NeonBlue
    }

    Box(
        modifier = modifier
            .size(ringSize)
            .clip(CircleShape)
            .clickable(onClick = onTapScan)
            .testTag("holographic_scanner_ring"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f

            // Outer 3D Holographic Aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        coreColor.copy(alpha = 0.28f * pulseGlow),
                        CyberPurple.copy(alpha = 0.16f * pulseGlow),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR
                ),
                center = center,
                radius = maxR
            )

            // Outer segmented neon blue + purple orbital arc
            val outerStroke = 3.5.dp.toPx()
            val outerInset = outerStroke + 4.dp.toPx()
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(NeonBlue, CyberPurple, NeonCyan, NeonBlue)
                ),
                startAngle = outerAngle,
                sweepAngle = 250f,
                useCenter = false,
                topLeft = Offset(outerInset, outerInset),
                size = Size(size.width - outerInset * 2, size.height - outerInset * 2),
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )

            // Dashed cyber orbital track
            val dashInset = outerInset + 11.dp.toPx()
            drawCircle(
                color = CyberPurple.copy(alpha = 0.55f),
                radius = (size.minDimension - dashInset * 2) / 2f,
                center = center,
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), outerAngle)
                )
            )

            // Inner counter-rotating cyan + gold arc
            val innerInset = dashInset + 10.dp.toPx()
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(NeonCyan, PrestigeGold, CyberPurple, NeonCyan)
                ),
                startAngle = innerAngle,
                sweepAngle = 210f,
                useCenter = false,
                topLeft = Offset(innerInset, innerInset),
                size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            )

            // Progress completion ring
            if (progress > 0f) {
                val progInset = innerInset + 8.dp.toPx()
                drawArc(
                    color = if (isVerified) NeonEmerald else NeonCyan,
                    startAngle = -90f,
                    sweepAngle = (progress.coerceIn(0f, 1f) * 360f),
                    useCenter = false,
                    topLeft = Offset(progInset, progInset),
                    size = Size(size.width - progInset * 2, size.height - progInset * 2),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Orbiting telemetry nodes
            for (i in 0 until 4) {
                val rad = Math.toRadians((outerAngle + i * 90f).toDouble())
                val orbitR = (size.minDimension - outerInset * 2) / 2f
                val nx = center.x + (orbitR * cos(rad)).toFloat()
                val ny = center.y + (orbitR * sin(rad)).toFloat()
                drawCircle(
                    color = if (i % 2 == 0) NeonCyan else CyberPurple,
                    radius = 3.dp.toPx(),
                    center = Offset(nx, ny)
                )
            }

            // Laser scanner beam sweep during active scan
            if (isScanning && !isVerified) {
                val beamY = size.height * beamPos
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, NeonCyan, Color.White, NeonCyan, Color.Transparent)
                    ),
                    start = Offset(size.width * 0.22f, beamY),
                    end = Offset(size.width * 0.78f, beamY),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Inner 3D Glass Core
        Box(
            modifier = Modifier
                .size(ringSize * 0.56f)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            coreColor.copy(alpha = 0.26f),
                            GlassNavySurface.copy(alpha = 0.88f)
                        )
                    )
                )
                .border(
                    width = 1.4.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(coreColor.copy(alpha = 0.85f), CyberPurple.copy(alpha = 0.75f))
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isFaceMode) Icons.Outlined.Face else Icons.Outlined.Fingerprint,
                contentDescription = if (isFaceMode) "Holographic Face ID Scanner" else "Holographic Fingerprint Scanner",
                tint = coreColor,
                modifier = Modifier.size(ringSize * 0.30f)
            )
        }
    }
}

@Composable
fun BackToHome3DButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Back to Home"
) {
    FuturisticGradientButton(
        text = label,
        onClick = onClick,
        icon = Icons.Outlined.Home,
        gradientColors = listOf(CyberPurple, NeonBlue, NeonCyan),
        contentColor = Color.White,
        cornerRadius = 18.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("back_to_home_3d_button")
    )
}

@Composable
fun BackSubheaderButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = GlassNavySurface.copy(alpha = 0.85f),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(NeonCyan.copy(0.6f), CyberPurple.copy(0.6f)))
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag("subscreen_back_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back",
                tint = NeonCyan,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Home",
                style = MaterialTheme.typography.labelLarge,
                color = TextIcePrimary
            )
        }
    }
}
