package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class ExtendedFinancialColors(
    val positive: Color,
    val positiveContainer: Color,
    val onPositiveContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val negative: Color,
    val negativeContainer: Color,
    val onNegativeContainer: Color
)

private val LightExtendedColors = ExtendedFinancialColors(
    positive = PositiveGreenLight,
    positiveContainer = PositiveContainerLight,
    onPositiveContainer = OnPositiveContainerLight,
    warning = WarningAmberLight,
    warningContainer = WarningContainerLight,
    onWarningContainer = OnWarningContainerLight,
    negative = NegativeRedLight,
    negativeContainer = NegativeContainerLight,
    onNegativeContainer = OnNegativeContainerLight
)

private val DarkExtendedColors = ExtendedFinancialColors(
    positive = PositiveGreenDark,
    positiveContainer = PositiveContainerDark,
    onPositiveContainer = OnPositiveContainerDark,
    warning = WarningAmberDark,
    warningContainer = WarningContainerDark,
    onWarningContainer = OnWarningContainerDark,
    negative = NegativeRedDark,
    negativeContainer = NegativeContainerDark,
    onNegativeContainer = OnNegativeContainerDark
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = ForestTeal,
    onPrimary = Color.White,
    primaryContainer = SageContainer,
    onPrimaryContainer = OnSageContainer,
    secondary = WarmBrass,
    onSecondary = Color.White,
    secondaryContainer = WarmBrassContainer,
    onSecondaryContainer = OnWarmBrassContainer,
    tertiary = SlateBlue,
    onTertiary = Color.White,
    tertiaryContainer = SlateBlueContainer,
    onTertiaryContainer = OnSlateBlueContainer,
    background = AlabasterBg,
    onBackground = InkPrimary,
    surface = SurfaceWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceTintVariant,
    onSurfaceVariant = InkSecondary,
    outline = OutlineHairline,
    outlineVariant = Color(0xFFE1E8E6),
    error = NegativeRedLight,
    onError = Color.White,
    errorContainer = NegativeContainerLight,
    onErrorContainer = OnNegativeContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = MintTealDark,
    onPrimary = OnMintTealDark,
    primaryContainer = ForestContainerDark,
    onPrimaryContainer = OnForestContainerDark,
    secondary = CopperDark,
    onSecondary = OnCopperDark,
    secondaryContainer = CopperContainerDark,
    onSecondaryContainer = OnCopperContainerDark,
    tertiary = Color(0xFF8CC5E3),
    onTertiary = Color(0xFF0A2A3B),
    tertiaryContainer = Color(0xFF194257),
    onTertiaryContainer = Color(0xFFD6EEF9),
    background = ObsidianBg,
    onBackground = InkPrimaryDark,
    surface = ObsidianSurface,
    onSurface = InkPrimaryDark,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = InkSecondaryDark,
    outline = OutlineDark,
    outlineVariant = Color(0xFF23302E),
    error = NegativeRedDark,
    onError = Color(0xFF470C0C),
    errorContainer = NegativeContainerDark,
    onErrorContainer = OnNegativeContainerDark
)

@Composable
fun HomeLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HomeLedgerTypography,
            content = content
        )
    }
}

object HomeLedgerThemeTokens {
    val extended: ExtendedFinancialColors
        @Composable get() = LocalExtendedColors.current
}
