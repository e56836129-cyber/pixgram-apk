package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Immutable
data class PixgramPalette(
    val canvas: Color,
    val surfaceElevated: Color,
    val ink: Color,
    val mutedInk: Color,
    val hairline: Color,
    val badgeRed: Color,
    val heartRed: Color,
    val actionBlue: Color,
    val storyRingBrush: Brush,
    val overlayScrim: Color,
    val overlayText: Color
)

private val LightPalette = PixgramPalette(
    canvas = PureWhite,
    surfaceElevated = SoftCanvas,
    ink = InkBlack,
    mutedInk = MutedSlate,
    hairline = HairlineGray,
    badgeRed = BadgeRed,
    heartRed = HeartRed,
    actionBlue = ActionBlue,
    storyRingBrush = Brush.linearGradient(
        colors = listOf(BrandCoral, BrandMagenta, BrandViolet, BrandIndigo)
    ),
    overlayScrim = InkBlack.copy(alpha = 0.55f),
    overlayText = PureWhite
)

private val DarkPalette = PixgramPalette(
    canvas = DarkCanvas,
    surfaceElevated = DarkSurface,
    ink = DarkInk,
    mutedInk = DarkMuted,
    hairline = DarkHairline,
    badgeRed = BadgeRed,
    heartRed = HeartRed,
    actionBlue = ActionBlue,
    storyRingBrush = Brush.linearGradient(
        colors = listOf(BrandCoral, BrandMagenta, BrandViolet, BrandIndigo)
    ),
    overlayScrim = InkBlack.copy(alpha = 0.65f),
    overlayText = PureWhite
)

val LocalPixgramPalette = staticCompositionLocalOf { LightPalette }

private val LightColorScheme = lightColorScheme(
    primary = InkBlack,
    onPrimary = PureWhite,
    secondary = ActionBlue,
    onSecondary = PureWhite,
    tertiary = BrandMagenta,
    onTertiary = PureWhite,
    background = PureWhite,
    onBackground = InkBlack,
    surface = PureWhite,
    onSurface = InkBlack,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = MutedSlate,
    outline = HairlineGray,
    error = BadgeRed,
    onError = PureWhite
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkInk,
    onPrimary = DarkCanvas,
    secondary = ActionBlue,
    onSecondary = PureWhite,
    tertiary = BrandMagenta,
    onTertiary = PureWhite,
    background = DarkCanvas,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceMuted,
    onSurfaceVariant = DarkMuted,
    outline = DarkHairline,
    error = BadgeRed,
    onError = PureWhite
)

object PixgramTheme {
    val palette: PixgramPalette
        @Composable
        get() = LocalPixgramPalette.current
}

@Composable
fun PixgramTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val palette = if (darkTheme) DarkPalette else LightPalette

    CompositionLocalProvider(LocalPixgramPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PixgramTypography,
            content = content
        )
    }
}
