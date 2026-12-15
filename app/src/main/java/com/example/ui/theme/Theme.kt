package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ApexColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianBg,
    primaryContainer = CyanMuted,
    onPrimaryContainer = TextPrimary,
    secondary = RacingCoral,
    onSecondary = TextPrimary,
    secondaryContainer = CoralMuted,
    onSecondaryContainer = TextPrimary,
    tertiary = ChampionshipGold,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CarbonSurface,
    onSurface = TextPrimary,
    surfaceVariant = CarbonSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = CarbonOutline,
    error = RacingCoral,
    onError = TextPrimary,
)

private val ApexShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
)

@Composable
fun ApexDriftTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ApexColorScheme,
        typography = AppTypography,
        shapes = ApexShapes,
        content = content,
    )
}
