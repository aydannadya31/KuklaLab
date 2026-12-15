package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val KuklaDarkColorScheme = darkColorScheme(
    primary = ElectricTangerine,
    onPrimary = Color(0xFF1A0900),
    primaryContainer = ElectricTangerineDark,
    onPrimaryContainer = ElectricTangerineLight,
    secondary = NeonMint,
    onSecondary = Color(0xFF02201C),
    secondaryContainer = NeonMintDark,
    onSecondaryContainer = NeonMintLight,
    tertiary = AmberGold,
    onTertiary = Color(0xFF211700),
    tertiaryContainer = AmberGoldDark,
    onTertiaryContainer = AmberGold,
    background = StudioInk,
    onBackground = CrispWhite,
    surface = StudioSlate,
    onSurface = CrispWhite,
    surfaceVariant = StudioElevated,
    onSurfaceVariant = MutedSilver,
    outline = StudioOutline,
    outlineVariant = StudioOutlineSubtle,
    error = DangerCoral,
    onError = Color(0xFF2D040A)
)

private val KuklaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun KuklaLabTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KuklaDarkColorScheme,
        typography = Typography,
        shapes = KuklaShapes,
        content = content
    )
}
