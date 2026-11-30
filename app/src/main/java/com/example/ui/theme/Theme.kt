package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class VedaXPalette(
    val isLight: Boolean,
    val bgTop: Color,
    val bgMiddle: Color,
    val bgBottom: Color,
    val cardSurface: Color,
    val cardSurfaceAlt: Color,
    val cardElevated: Color,
    val innerSurface: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textAccent: Color,
    val brandPrimary: Color,
    val brandSecondary: Color,
    val brandHighlight: Color,
    val onBrand: Color,
    val dockBackground: Color,
    val dockBorder: Color,
    val dockActivePill: Color,
    val dockSelectedContent: Color,
    val dockUnselectedContent: Color,
    val verifiedAccent: Color,
    val verifiedContainer: Color,
    val warningAccent: Color,
    val warningContainer: Color,
    val alertAccent: Color,
    val alertContainer: Color
)

private val DarkVedaXPalette = VedaXPalette(
    isLight = false,
    bgTop = ObsidianVoid,
    bgMiddle = DeepAubergine,
    bgBottom = ObsidianVoid,
    cardSurface = PlumSurface,
    cardSurfaceAlt = DeepAubergine,
    cardElevated = ElevatedVelvet,
    innerSurface = DeepAubergine,
    borderSubtle = MutedVioletBorder,
    borderStrong = ElectricLavender,
    textPrimary = PaleIris,
    textSecondary = MutedLavenderText,
    textAccent = ElectricLavender,
    brandPrimary = ImperialPurple,
    brandSecondary = RoyalAmethyst,
    brandHighlight = VibrantOrchid,
    onBrand = PaleIris,
    dockBackground = DeepAubergine,
    dockBorder = VibrantOrchid,
    dockActivePill = ImperialPurple,
    dockSelectedContent = PaleIris,
    dockUnselectedContent = MutedLavenderText,
    verifiedAccent = VerifiedMint,
    verifiedContainer = VerifiedMintContainer,
    warningAccent = WarningAmber,
    warningContainer = WarningAmberContainer,
    alertAccent = AlertCrimson,
    alertContainer = AlertCrimsonContainer
)

private val LightLavenderVedaXPalette = VedaXPalette(
    isLight = true,
    bgTop = LavenderMistBg,
    bgMiddle = SoftLilac,
    bgBottom = LavenderMistBg,
    cardSurface = LavenderCloudSurface,
    cardSurfaceAlt = LavenderSoftCard,
    cardElevated = LavenderSoftCard,
    innerSurface = LavenderMistBg,
    borderSubtle = LavenderBorderLight,
    borderStrong = ImperialPurple,
    textPrimary = DeepInkPurple,
    textSecondary = MutedPlumInk,
    textAccent = ImperialPurple,
    brandPrimary = ImperialPurple,
    brandSecondary = RoyalAmethyst,
    brandHighlight = VibrantOrchid,
    onBrand = PaleIris,
    dockBackground = DeepPlum,
    dockBorder = VibrantOrchid,
    dockActivePill = RoyalAmethyst,
    dockSelectedContent = PaleIris,
    dockUnselectedContent = ElectricLavender,
    verifiedAccent = VerifiedMintDarkText,
    verifiedContainer = VerifiedMintLightContainer,
    warningAccent = WarningAmberDarkText,
    warningContainer = WarningAmberLightContainer,
    alertAccent = AlertCrimsonDarkText,
    alertContainer = AlertCrimsonLightContainer
)

val LocalVedaXPalette = staticCompositionLocalOf { DarkVedaXPalette }

object VedaXThemeColors {
    val current: VedaXPalette
        @Composable get() = LocalVedaXPalette.current
}

private val VedaXDarkColorScheme = darkColorScheme(
    primary = RoyalAmethyst,
    onPrimary = PaleIris,
    primaryContainer = DeepPlum,
    onPrimaryContainer = SoftLilac,
    secondary = VibrantOrchid,
    onSecondary = ObsidianVoid,
    secondaryContainer = ElevatedVelvet,
    onSecondaryContainer = ElectricLavender,
    tertiary = ElectricLavender,
    onTertiary = ObsidianVoid,
    tertiaryContainer = VelvetContainerHigh,
    onTertiaryContainer = PaleIris,
    background = ObsidianVoid,
    onBackground = PaleIris,
    surface = DeepAubergine,
    onSurface = PaleIris,
    surfaceVariant = PlumSurface,
    onSurfaceVariant = MutedLavenderText,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = DeepAubergine,
    surfaceContainer = PlumSurface,
    surfaceContainerHigh = ElevatedVelvet,
    surfaceContainerHighest = VelvetContainerHigh,
    outline = MutedVioletBorder,
    outlineVariant = ElevatedVelvet,
    error = AlertCrimson,
    onError = ObsidianVoid,
    errorContainer = AlertCrimsonContainer,
    onErrorContainer = PaleIris
)

private val VedaXLightColorScheme = lightColorScheme(
    primary = ImperialPurple,
    onPrimary = PaleIris,
    primaryContainer = LavenderSoftCard,
    onPrimaryContainer = DeepInkPurple,
    secondary = RoyalAmethyst,
    onSecondary = PaleIris,
    secondaryContainer = LavenderElevatedCard,
    onSecondaryContainer = DeepInkPurple,
    tertiary = VibrantOrchid,
    onTertiary = DeepInkPurple,
    tertiaryContainer = SoftLilac,
    onTertiaryContainer = DeepInkPurple,
    background = LavenderMistBg,
    onBackground = DeepInkPurple,
    surface = LavenderCloudSurface,
    onSurface = DeepInkPurple,
    surfaceVariant = LavenderSoftCard,
    onSurfaceVariant = MutedPlumInk,
    surfaceContainerLowest = LavenderCloudSurface,
    surfaceContainerLow = LavenderMistBg,
    surfaceContainer = LavenderSoftCard,
    surfaceContainerHigh = LavenderElevatedCard,
    surfaceContainerHighest = ElectricLavender,
    outline = LavenderBorderLight,
    outlineVariant = LavenderElevatedCard,
    error = AlertCrimsonDarkText,
    onError = PaleIris,
    errorContainer = AlertCrimsonLightContainer,
    onErrorContainer = AlertCrimsonDarkText
)

// Mixed Hierarchy: 22dp hero cards, 16dp buttons, 12dp inner chips
val VedaXShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VedaXTheme(
    useLightLavender: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (useLightLavender) LightLavenderVedaXPalette else DarkVedaXPalette
    val colorScheme = if (useLightLavender) VedaXLightColorScheme else VedaXDarkColorScheme

    CompositionLocalProvider(LocalVedaXPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VedaXTypography,
            shapes = VedaXShapes,
            content = content
        )
    }
}
