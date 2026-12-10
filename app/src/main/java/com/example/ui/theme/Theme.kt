package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class VibeLinkColors(
    val verifiedGreen: Color,
    val liveAmber: Color,
    val pkLeftBlue: Color,
    val pkRightRose: Color,
    val coinGold: Color,
    val borderSubtle: Color,
    val glassSurface: Color,
    val softCardSurface: Color,
    val isDark: Boolean
)

val LocalVibeLinkColors = staticCompositionLocalOf {
    VibeLinkColors(
        verifiedGreen = EmeraldVerified,
        liveAmber = WarmAmberGold,
        pkLeftBlue = CobaltBlue,
        pkRightRose = CoralRose,
        coinGold = WarmAmberGold,
        borderSubtle = HairlineLight,
        glassSurface = PurePaperWhite.copy(alpha = 0.90f),
        softCardSurface = SoftStoneSurface,
        isDark = false
    )
}

private val VibeLinkLightColorScheme = lightColorScheme(
    primary = RoyalIndigo,
    onPrimary = PurePaperWhite,
    primaryContainer = SoftPeriwinkleTint,
    onPrimaryContainer = RoyalIndigo,
    secondary = CoralRose,
    onSecondary = PurePaperWhite,
    secondaryContainer = CoralRose.copy(alpha = 0.12f),
    onSecondaryContainer = CoralRose,
    tertiary = CobaltBlue,
    onTertiary = PurePaperWhite,
    tertiaryContainer = CobaltBlue.copy(alpha = 0.12f),
    onTertiaryContainer = CobaltBlue,
    background = AlabasterCanvas,
    onBackground = InkCharcoal,
    surface = PurePaperWhite,
    onSurface = InkCharcoal,
    surfaceVariant = SoftStoneSurface,
    onSurfaceVariant = MutedCoolSlate,
    outline = HairlineLight,
    error = ErrorCrimson,
    onError = PurePaperWhite
)

private val VibeLinkDarkColorScheme = darkColorScheme(
    primary = SoftIndigoLight,
    onPrimary = MidnightCanvas,
    primaryContainer = RoyalIndigoBright.copy(alpha = 0.30f),
    onPrimaryContainer = CrispAlabasterText,
    secondary = SoftRoseLight,
    onSecondary = MidnightCanvas,
    secondaryContainer = SoftRoseLight.copy(alpha = 0.20f),
    onSecondaryContainer = SoftRoseLight,
    tertiary = SoftCobaltLight,
    onTertiary = MidnightCanvas,
    tertiaryContainer = SoftCobaltLight.copy(alpha = 0.20f),
    onTertiaryContainer = CrispAlabasterText,
    background = MidnightCanvas,
    onBackground = CrispAlabasterText,
    surface = MidnightCard,
    onSurface = CrispAlabasterText,
    surfaceVariant = MidnightElevated,
    onSurfaceVariant = MutedNightSlate,
    outline = HairlineDark,
    error = SoftRoseLight,
    onError = MidnightCanvas
)

private val VibeLinkShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun VibeLinkTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) VibeLinkDarkColorScheme else VibeLinkLightColorScheme
    val extendedColors = if (darkTheme) {
        VibeLinkColors(
            verifiedGreen = EmeraldLight,
            liveAmber = GoldAccentLight,
            pkLeftBlue = SoftCobaltLight,
            pkRightRose = SoftRoseLight,
            coinGold = GoldAccentLight,
            borderSubtle = HairlineDark,
            glassSurface = MidnightElevated.copy(alpha = 0.90f),
            softCardSurface = MidnightElevated,
            isDark = true
        )
    } else {
        VibeLinkColors(
            verifiedGreen = EmeraldVerified,
            liveAmber = WarmAmberGold,
            pkLeftBlue = CobaltBlue,
            pkRightRose = CoralRose,
            coinGold = WarmAmberGold,
            borderSubtle = HairlineLight,
            glassSurface = PurePaperWhite.copy(alpha = 0.90f),
            softCardSurface = SoftStoneSurface,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalVibeLinkColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VibeLinkTypography,
            shapes = VibeLinkShapes,
            content = content
        )
    }
}
