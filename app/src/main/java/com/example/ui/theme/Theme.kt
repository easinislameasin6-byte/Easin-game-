package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmerald,
    onPrimary = OnBengalEmeraldContainer,
    primaryContainer = BengalEmerald,
    onPrimaryContainer = BengalEmeraldContainer,
    secondary = DarkTerracotta,
    onSecondary = OnTerracottaContainer,
    secondaryContainer = TerracottaRed,
    onSecondaryContainer = TerracottaContainer,
    tertiary = DarkMarigold,
    onTertiary = OnMarigoldContainer,
    tertiaryContainer = MarigoldGold,
    onTertiaryContainer = MarigoldContainer,
    background = DarkJungleBg,
    onBackground = LightDewText,
    surface = DarkJungleSurface,
    onSurface = LightDewText,
    surfaceVariant = DarkJungleContainer,
    onSurfaceVariant = MutedDewText,
    outline = MutedDewText
)

private val LightColorScheme = lightColorScheme(
    primary = BengalEmerald,
    onPrimary = OnBengalEmerald,
    primaryContainer = BengalEmeraldContainer,
    onPrimaryContainer = OnBengalEmeraldContainer,
    secondary = TerracottaRed,
    onSecondary = OnTerracottaRed,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = OnTerracottaContainer,
    tertiary = MarigoldGold,
    onTertiary = OnMarigoldGold,
    tertiaryContainer = MarigoldContainer,
    onTertiaryContainer = OnMarigoldContainer,
    background = ParchmentCream,
    onBackground = CharcoalInk,
    surface = AlabasterSurface,
    onSurface = CharcoalInk,
    surfaceVariant = WarmSandContainer,
    onSurfaceVariant = MutedLeafInk,
    outline = BambooOutline
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun YasinsHaatTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
