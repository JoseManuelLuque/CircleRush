package com.pibardoslabs.circlerush.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val PibardosDarkColorScheme = darkColorScheme(
    primary = PibardosColors.Orange,
    onPrimary = PibardosColors.Ink,
    primaryContainer = PibardosColors.OrangeDeep,
    onPrimaryContainer = PibardosColors.Cream,
    secondary = PibardosColors.OrangeBright,
    onSecondary = PibardosColors.Ink,
    secondaryContainer = PibardosColors.OrangeDeep,
    onSecondaryContainer = PibardosColors.Cream,
    tertiary = PibardosColors.Amber,
    onTertiary = PibardosColors.Ink,
    background = PibardosColors.Ink,
    onBackground = PibardosColors.Cream,
    surface = PibardosColors.Surface,
    onSurface = PibardosColors.Cream,
    surfaceVariant = PibardosColors.Surface2,
    onSurfaceVariant = PibardosColors.MutedDark,
    outline = PibardosColors.LineDark,
    outlineVariant = PibardosColors.LineDark,
    error = PibardosColors.Error,
    onError = PibardosColors.Ink
)

@Composable
fun CircleRushTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PibardosDarkColorScheme,
        typography = Typography,
        content = content
    )
}
