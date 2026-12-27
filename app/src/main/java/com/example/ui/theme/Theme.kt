package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BattleverseDarkColorScheme = darkColorScheme(
    primary = SolarAmber,
    onPrimary = OnAccentDark,
    primaryContainer = SolarAmberDark,
    onPrimaryContainer = SolarAmberBright,
    secondary = ElectricCyan,
    onSecondary = OnAccentDark,
    secondaryContainer = ElectricCyanDark,
    onSecondaryContainer = ElectricCyan,
    tertiary = ApexGold,
    onTertiary = OnAccentDark,
    background = ObsidianVoid,
    onBackground = InkPrimary,
    surface = BasaltSurface,
    onSurface = InkPrimary,
    surfaceVariant = SlateCard,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = BasaltSurface,
    surfaceContainer = SlateCard,
    surfaceContainerHigh = SlateElevated,
    outline = SlateBorder,
    outlineVariant = SlateBorder.copy(alpha = 0.55f),
    error = CrimsonHazard,
    onError = InkPrimary
)

val BattleverseShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun BattleverseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BattleverseDarkColorScheme,
        typography = AppTypography,
        shapes = BattleverseShapes,
        content = content
    )
}
