package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = CobaltLight,
    onPrimary = InkNavy,
    primaryContainer = CobaltDarkContainer,
    onPrimaryContainer = CobaltContainer,
    secondary = EmeraldCheckLight,
    onSecondary = InkNavy,
    secondaryContainer = EmeraldDarkContainer,
    onSecondaryContainer = EmeraldContainer,
    tertiary = CoralMarkerLight,
    onTertiary = InkNavy,
    tertiaryContainer = CoralDarkContainer,
    onTertiaryContainer = CoralContainer,
    background = MidnightBackground,
    onBackground = CrispOffWhite,
    surface = MidnightSurface,
    onSurface = CrispOffWhite,
    surfaceVariant = MidnightSurfaceVariant,
    onSurfaceVariant = CoolSlateText,
    outline = DarkOutline
)

private val LightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = CobaltDarkText,
    secondary = EmeraldCheck,
    onSecondary = Color.White,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldDarkText,
    tertiary = CoralMarker,
    onTertiary = Color.White,
    tertiaryContainer = CoralContainer,
    onTertiaryContainer = CoralDarkText,
    background = PaperBackground,
    onBackground = InkNavy,
    surface = PureWhiteSurface,
    onSurface = InkNavy,
    surfaceVariant = SoftSlateSurface,
    onSurfaceVariant = MutedSlate,
    outline = SubtleOutline
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun KhoanhDungTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
