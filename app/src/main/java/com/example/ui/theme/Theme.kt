package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorMixSurfaceHigh = androidx.compose.ui.graphics.Color(0xFF243045)

private val KothaColorScheme = darkColorScheme(
    primary = TealPrimary,
    onPrimary = OnTealPrimary,
    primaryContainer = TealContainer,
    onPrimaryContainer = TealPrimary,
    secondary = AmberSecondary,
    onSecondary = OnAmberSecondary,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberSecondary,
    tertiary = SkyAccent,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCardHigh,
    onSurfaceVariant = TextSecondary,
    outline = SurfaceStroke,
    outlineVariant = ObsidianBgElevated,
    error = CoralError,
    onError = ObsidianBg,
    errorContainer = CoralContainer,
    onErrorContainer = CoralError,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianBgElevated,
    surfaceContainer = SurfaceCard,
    surfaceContainerHigh = SurfaceCardHigh,
    surfaceContainerHighest = ColorMixSurfaceHigh,
)

val KothaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun KothaTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = KothaColorScheme,
        typography = KothaTypography,
        shapes = KothaShapes,
        content = content,
    )
}
