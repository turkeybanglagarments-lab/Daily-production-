package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CyberDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = OnNeonCyan,
    primaryContainer = NeonCyanContainer,
    onPrimaryContainer = OnNeonCyanContainer,
    secondary = CyberPurple,
    onSecondary = OnCyberPurple,
    secondaryContainer = CyberPurpleContainer,
    onSecondaryContainer = OnCyberPurpleContainer,
    tertiary = NeonBlue,
    onTertiary = OnNeonBlue,
    tertiaryContainer = NeonBlueContainer,
    onTertiaryContainer = OnNeonBlueContainer,
    background = SpaceVoid,
    onBackground = TextIcePrimary,
    surface = CosmicNavySurface,
    onSurface = TextIcePrimary,
    surfaceVariant = GlassNavySurface,
    onSurfaceVariant = TextNebulaMuted,
    surfaceContainerLow = DeepNavyBg,
    surfaceContainer = CosmicNavySurface,
    surfaceContainerHigh = GlassNavySurface,
    surfaceContainerHighest = GlassNavyElevated,
    outline = GlassBorderSubtle,
    outlineVariant = GlassBorderSubtle.copy(alpha = 0.65f),
    error = NeonRose,
    onError = OnCyberPurple,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
)

val DailyOpsShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun DailyOpsTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CyberDarkColorScheme,
        typography = DailyOpsTypography,
        shapes = DailyOpsShapes,
        content = content
    )
}
