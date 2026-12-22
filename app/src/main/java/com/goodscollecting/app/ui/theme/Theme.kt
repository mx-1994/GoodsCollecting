package com.goodscollecting.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object CardGameColors {
    // Tabletop & Obsidian Deck Surfaces
    val TabletopBg = Color(0xFF0D0F18)
    val TabletopFelt = Color(0xFF131726)
    val CardSurface = Color(0xFF1A2033)
    val CardSurfaceElevated = Color(0xFF232B42)
    val CardInnerWell = Color(0xFF111522)

    // Ink & Typography
    val IvoryText = Color(0xFFF6F0E1)
    val SlateText = Color(0xFFA7B1CB)
    val MutedText = Color(0xFF6B7490)

    // Game Semantic Accents
    val SovereignGold = Color(0xFFF6C453)
    val SovereignGoldBright = Color(0xFFFFE599)
    val SovereignGoldDeep = Color(0xFF996B15)
    val EmeraldEnergy = Color(0xFF2EE59D)
    val EmeraldEnergyDeep = Color(0xFF106B4A)
    val CrimsonDanger = Color(0xFFFF5E7E)
    val CrimsonDeep = Color(0xFF5A1829)

    // Subtle Hairline Dividers
    val FrameHairline = Color(0xFF2E3856)
}

private val CardGameColorScheme = darkColorScheme(
    primary = CardGameColors.SovereignGold,
    onPrimary = Color(0xFF1D1403),
    primaryContainer = Color(0xFF3C2D0D),
    onPrimaryContainer = CardGameColors.SovereignGoldBright,
    secondary = CardGameColors.EmeraldEnergy,
    onSecondary = Color(0xFF042216),
    secondaryContainer = Color(0xFF123A2B),
    onSecondaryContainer = Color(0xFFA2F7D2),
    tertiary = Color(0xFFB97CFF),
    onTertiary = Color(0xFF21083E),
    background = CardGameColors.TabletopBg,
    onBackground = CardGameColors.IvoryText,
    surface = CardGameColors.TabletopFelt,
    onSurface = CardGameColors.IvoryText,
    surfaceVariant = CardGameColors.CardSurface,
    onSurfaceVariant = CardGameColors.SlateText,
    surfaceContainerHigh = CardGameColors.CardSurfaceElevated,
    surfaceContainer = CardGameColors.CardSurface,
    surfaceContainerLow = CardGameColors.TabletopFelt,
    outline = CardGameColors.FrameHairline,
    outlineVariant = Color(0xFF252D46),
    inverseSurface = CardGameColors.CardSurfaceElevated,
    inverseOnSurface = CardGameColors.IvoryText,
    inversePrimary = CardGameColors.SovereignGold,
    error = CardGameColors.CrimsonDanger,
    onError = Color(0xFF2E040E)
)

@Composable
fun GoodsCollectingTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CardGameColorScheme,
        typography = CardGameTypography,
        content = content
    )
}
