package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val OlOnalDarkColorScheme = darkColorScheme(
    primary = TerracottaPrimary,
    onPrimary = OnTerracotta,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = TextPrimary,
    secondary = StatusEmerald,
    onSecondary = ObsidianBackground,
    secondaryContainer = StatusEmeraldContainer,
    onSecondaryContainer = StatusEmerald,
    background = ObsidianBackground,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = KeycapBorder,
    outlineVariant = KeycapFill
)

private val OlOnalShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun OlOnalKeyboardTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = OlOnalDarkColorScheme,
        typography = OlOnalTypography,
        shapes = OlOnalShapes,
        content = content
    )
}
