package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// R4music Blue + Neon Green Glass Theme
val GlassBgStart = Color(0xFF050A1F)
val GlassBgMid = Color(0xFF07112E)
val GlassBgEnd = Color(0xFF040818)

// Core Accents
val PrimaryBlue = Color(0xFF1E90FF)
val DeepBlue = Color(0xFF0F4FCC)
val NeonGreen = Color(0xFF00FF88)
val ArtistLightBlue = Color(0xFFA0D8FF)

// Glassmorphism Tokens (White 12% Fill, White 25% Border)
val GlassFill = Color.White.copy(alpha = 0.12f)
val GlassFillStrong = Color.White.copy(alpha = 0.16f)
val GlassFillSubtle = Color.White.copy(alpha = 0.08f)
val GlassBorder = Color.White.copy(alpha = 0.25f)
val GlassBorderBright = Color.White.copy(alpha = 0.38f)
val GlassHeaderFill = Color(0xCC060D28)
val GlassSurfaceSolid = Color(0xFF0B1433)

// Tinted Glass Variants
val BlueGlassFill = PrimaryBlue.copy(alpha = 0.22f)
val BlueGlassBorder = PrimaryBlue.copy(alpha = 0.65f)
val GreenGlassFill = NeonGreen.copy(alpha = 0.16f)
val GreenGlassBorder = NeonGreen.copy(alpha = 0.72f)
val ErrorRed = Color(0xFFFF4D6D)
val RedGlassFill = ErrorRed.copy(alpha = 0.22f)
val RedGlassBorder = ErrorRed.copy(alpha = 0.72f)

// Text Tokens
val TextWhite = Color(0xFFFFFFFF)
val TextArtist = ArtistLightBlue
val TextMuted = Color(0xB3A0D8FF)
val TextOnNeon = Color(0xFF04101C)

// Gradients
val BlueToGreenBrush = Brush.horizontalGradient(
    colors = listOf(PrimaryBlue, NeonGreen)
)

val GreenToBlueBrush = Brush.horizontalGradient(
    colors = listOf(NeonGreen, PrimaryBlue)
)

val ActiveGreenBorderBrush = Brush.linearGradient(
    colors = listOf(NeonGreen, PrimaryBlue, NeonGreen.copy(alpha = 0.75f))
)
