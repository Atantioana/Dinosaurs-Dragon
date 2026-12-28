package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ColorContainerAmber = Color(0xFF4B3010)

private val ApexColorScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = ObsidianDeep,
    primaryContainer = ColorContainerAmber,
    onPrimaryContainer = AmberGlow,
    secondary = EmeraldJade,
    onSecondary = ObsidianDeep,
    secondaryContainer = EmeraldMoss,
    onSecondaryContainer = BoneParchment,
    tertiary = LagoonTeal,
    onTertiary = ObsidianDeep,
    background = ObsidianDeep,
    onBackground = BoneParchment,
    surface = ObsidianSurface,
    onSurface = BoneParchment,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = MistSage,
    surfaceContainerLowest = ObsidianDeep,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = SlateOutline,
    outlineVariant = SlateOutline,
    error = EmberCrimson,
    onError = BoneParchment,
)

val ApexShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun ApexRealmTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ApexColorScheme,
        typography = Typography,
        shapes = ApexShapes,
        content = content,
    )
}
