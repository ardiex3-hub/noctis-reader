package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NoctisDarkColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = ObsidianBlack,
    primaryContainer = GoldContainer,
    onPrimaryContainer = WarmGoldBright,
    secondary = MutedParchment,
    onSecondary = ObsidianBlack,
    secondaryContainer = ElevatedSurface,
    onSecondaryContainer = WarmIvory,
    tertiary = EmeraldAccent,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = WarmIvory,
    surface = MidnightSurface,
    onSurface = WarmIvory,
    surfaceVariant = SlateSurface,
    onSurfaceVariant = MutedParchment,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = ElevatedSurface,
    surfaceContainerHighest = Color(0xFF282D3B),
    outline = SurfaceHairline,
    outlineVariant = Color(0xFF202430),
    error = CrimsonError,
    onError = ObsidianBlack
)

val NoctisShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NoctisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NoctisDarkColorScheme,
        typography = NoctisTypography,
        shapes = NoctisShapes,
        content = content
    )
}
