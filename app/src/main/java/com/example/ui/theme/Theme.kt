package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MausamColorScheme = darkColorScheme(
    primary = CrescentAmber,
    onPrimary = NightCanvas,
    primaryContainer = ElevatedGlass,
    onPrimaryContainer = IvoryPrimary,
    secondary = MargallaEmerald,
    onSecondary = NightCanvas,
    secondaryContainer = SlateSurface,
    onSecondaryContainer = KarakoramIce,
    tertiary = IndusCerulean,
    onTertiary = NightCanvas,
    background = NightCanvas,
    onBackground = IvoryPrimary,
    surface = DeepSkySurface,
    onSurface = IvoryPrimary,
    surfaceVariant = SlateSurface,
    onSurfaceVariant = MistSecondary,
    outline = GlassStroke,
    outlineVariant = SubtleDivider,
    error = AqiUnhealthy,
    onError = NightCanvas
)

val MausamShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MausamTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MausamColorScheme,
        typography = Typography,
        shapes = MausamShapes,
        content = content
    )
}
