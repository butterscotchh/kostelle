package org.umn.utsmap.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = EarthyBrown,
    onPrimary = Color.White,
    primaryContainer = WarmSand,
    onPrimaryContainer = EarthyBrownDark,
    secondary = MutedGreen,
    onSecondary = Color.White,
    secondaryContainer = MutedGreen.copy(alpha = 0.14f),
    onSecondaryContainer = MutedGreenDark,
    background = SurfaceWarm,
    onBackground = TextPrimary,
    surface = CardBackground,
    onSurface = TextPrimary,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = OutlineBorder,
    error = TerracottaError,
    onError = Color.White
)

@Composable
fun KostellaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}