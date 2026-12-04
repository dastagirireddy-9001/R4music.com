package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorSurfaceVariantGlass = androidx.compose.ui.graphics.Color(0xFF101C42)
private val ColorSurfaceContainerHighGlass = androidx.compose.ui.graphics.Color(0xFF13224F)
private val ColorSurfaceContainerHighestGlass = androidx.compose.ui.graphics.Color(0xFF182A5E)

private val BlueNeonGlassColorScheme = darkColorScheme(
    primary = PrimaryBlue,
    onPrimary = TextWhite,
    primaryContainer = BlueGlassFill,
    onPrimaryContainer = TextWhite,
    secondary = NeonGreen,
    onSecondary = TextOnNeon,
    secondaryContainer = GreenGlassFill,
    onSecondaryContainer = NeonGreen,
    tertiary = ArtistLightBlue,
    onTertiary = GlassBgStart,
    background = GlassBgStart,
    onBackground = TextWhite,
    surface = GlassSurfaceSolid,
    onSurface = TextWhite,
    surfaceVariant = ColorSurfaceVariantGlass,
    onSurfaceVariant = ArtistLightBlue,
    surfaceContainerLowest = GlassBgEnd,
    surfaceContainerLow = GlassBgStart,
    surfaceContainer = GlassSurfaceSolid,
    surfaceContainerHigh = ColorSurfaceContainerHighGlass,
    surfaceContainerHighest = ColorSurfaceContainerHighestGlass,
    outline = GlassBorder,
    outlineVariant = GlassBorder,
    error = ErrorRed,
    onError = TextWhite
)

val TuneShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TuneAITheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BlueNeonGlassColorScheme,
        typography = TuneTypography,
        shapes = TuneShapes,
        content = content
    )
}
