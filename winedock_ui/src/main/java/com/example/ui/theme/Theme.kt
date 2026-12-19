package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val WineDockDarkColorScheme = darkColorScheme(
    primary = CyanPulse,
    onPrimary = Color(0xFF001B22),
    primaryContainer = CyanMuted,
    onPrimaryContainer = CyanPulse,
    secondary = EmeraldReady,
    onSecondary = Color(0xFF00210E),
    secondaryContainer = EmeraldMuted,
    onSecondaryContainer = EmeraldReady,
    tertiary = VioletLayer,
    onTertiary = Color(0xFFF3EEFF),
    tertiaryContainer = VioletMuted,
    onTertiaryContainer = Color(0xFFD1BFFF),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ConsoleSurface,
    onSurface = TextPrimary,
    surfaceVariant = ConsoleSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ConsoleSurface,
    surfaceContainer = ConsoleSurfaceVariant,
    surfaceContainerHigh = ConsoleSurfaceHigh,
    surfaceContainerHighest = Color(0xFF23324D),
    outline = ConsoleBorder,
    outlineVariant = Color(0xFF1A263D),
    error = CoralError,
    onError = Color(0xFF2E0000)
)

private val WineDockShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WineDockTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = WineDockDarkColorScheme,
        typography = WineDockTypography,
        shapes = WineDockShapes,
        content = content
    )
}
