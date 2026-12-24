package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val KlipLightColorScheme = lightColorScheme(
    primary = CoralFlash,
    onPrimary = StudioCard,
    primaryContainer = CoralSoft,
    onPrimaryContainer = CoralFlashDark,
    secondary = AmberGlow,
    onSecondary = InkDark,
    secondaryContainer = AmberSoft,
    onSecondaryContainer = InkDark,
    tertiary = MintLive,
    onTertiary = StudioCard,
    tertiaryContainer = MintSoft,
    onTertiaryContainer = InkDark,
    background = StudioCream,
    onBackground = InkDark,
    surface = StudioCard,
    onSurface = InkDark,
    surfaceVariant = StudioCreamHigh,
    onSurfaceVariant = InkMuted,
    outline = StudioHairline,
    outlineVariant = StudioCreamHigh,
)

private val KlipDarkColorScheme = darkColorScheme(
    primary = CoralFlash,
    onPrimary = StudioCard,
    primaryContainer = Color(0xFF4A1924),
    onPrimaryContainer = CoralSoft,
    secondary = AmberGlow,
    onSecondary = BoothObsidian,
    secondaryContainer = Color(0xFF3E2D0F),
    onSecondaryContainer = AmberSoft,
    tertiary = MintLive,
    onTertiary = BoothObsidian,
    background = BoothObsidian,
    onBackground = BoothText,
    surface = BoothSurface,
    onSurface = BoothText,
    surfaceVariant = BoothSurfaceHigh,
    onSurfaceVariant = BoothMuted,
    outline = BoothSurfaceHigh,
)

val KlipShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun KlipBoothTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) KlipDarkColorScheme else KlipLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = KlipShapes,
        content = content,
    )
}
