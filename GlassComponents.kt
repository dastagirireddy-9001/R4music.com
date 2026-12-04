package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Scale
import com.example.ui.theme.ActiveGreenBorderBrush
import com.example.ui.theme.ArtistLightBlue
import com.example.ui.theme.BlueGlassBorder
import com.example.ui.theme.BlueGlassFill
import com.example.ui.theme.BlueToGreenBrush
import com.example.ui.theme.DeepBlue
import com.example.ui.theme.GlassBgEnd
import com.example.ui.theme.GlassBgMid
import com.example.ui.theme.GlassBgStart
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassFillSubtle
import com.example.ui.theme.GlassSurfaceSolid
import com.example.ui.theme.GreenGlassBorder
import com.example.ui.theme.GreenGlassFill
import com.example.ui.theme.GreenToBlueBrush
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import kotlin.math.PI
import kotlin.math.sin

/**
 * Smooth cached album/song cover image loader with soft crossfade.
 */
@Composable
fun R4CoverImage(
    url: String,
    contentDescription: String?,
    sizePx: Int = 200,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current

    val optimizedUrl = remember(url, sizePx) {
        if (sizePx <= 220 && url.contains("-500x500.")) {
            url.replace("-500x500.", "-150x150.")
        } else {
            url
        }
    }

    val request = remember(optimizedUrl, sizePx) {
        ImageRequest.Builder(context)
            .data(optimizedUrl)
            .size(sizePx, sizePx)
            .scale(Scale.FILL)
            .crossfade(220)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
    }

    Box(
        modifier = modifier.background(GlassSurfaceSolid)
    ) {
        if (optimizedUrl.isNotBlank()) {
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Smooth morphing Play / Pause / Buffering icon.
 */
@Composable
fun MorphPlayPauseIcon(
    isPlaying: Boolean,
    isBuffering: Boolean = false,
    tint: Color = NeonGreen,
    iconSize: Dp = 26.dp,
    modifier: Modifier = Modifier
) {
    val stateKey = when {
        isBuffering -> 0
        isPlaying -> 1
        else -> 2
    }
    AnimatedContent(
        targetState = stateKey,
        transitionSpec = {
            (fadeIn(tween(140)) + scaleIn(tween(140), initialScale = 0.82f)) togetherWith
                (fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.82f))
        },
        label = "morphPlayPause",
        modifier = modifier
    ) { target ->
        when (target) {
            0 -> CircularProgressIndicator(
                color = tint,
                modifier = Modifier.size(iconSize * 0.72f),
                strokeWidth = 2.4.dp
            )
            1 -> Icon(
                imageVector = Icons.Filled.Pause,
                contentDescription = "Pause",
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
            else -> Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Play",
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Neon Green Glass Circle Play/Pause Button with luminous green glow & Neon Green icon.
 */
@Composable
fun GlassPlayButton(
    isPlaying: Boolean,
    isBuffering: Boolean = false,
    onClick: () -> Unit,
    buttonSize: Dp = 64.dp,
    iconSize: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = tween(140),
        label = "playBtnScale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(buttonSize)
            .scale(scale)
    ) {
        // Soft Neon Green glow halo
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonGreen.copy(alpha = if (isPlaying) 0.42f else 0.28f),
                        NeonGreen.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.62f
                )
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            NeonGreen.copy(alpha = 0.24f),
                            GlassFill
                        )
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(NeonGreen, GreenGlassBorder, PrimaryBlue.copy(alpha = 0.55f))
                    ),
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
        ) {
            MorphPlayPauseIcon(
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                tint = NeonGreen,
                iconSize = iconSize
            )
        }
    }
}

/**
 * Reusable Blue Glass Circle Button (used for Player Previous/Next and glass icon actions).
 */
@Composable
fun BlueGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    buttonSize: Dp = 52.dp,
    iconSize: Dp = 26.dp,
    tint: Color = PrimaryBlue,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = tween(130),
        label = "blueGlassScale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(buttonSize.coerceAtLeast(48.dp))
            .scale(scale)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(BlueGlassFill, GlassFill)
                )
            )
            .border(1.2.dp, BlueGlassBorder, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Dark Navy-Black (#050A1F) Backdrop with blurred Primary Blue (#1E90FF) glow blobs behind.
 */
@Composable
fun GlassBackdrop(
    isDarkTheme: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(GlassBgStart, GlassBgMid, GlassBgEnd)
                )
            )
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .blur(20.dp)
        ) {
            // Top-left luminous Primary Blue blob
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        PrimaryBlue.copy(alpha = 0.42f),
                        DeepBlue.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.16f, size.height * 0.14f),
                    radius = size.minDimension * 0.68f
                ),
                radius = size.minDimension * 0.68f,
                center = Offset(size.width * 0.16f, size.height * 0.14f)
            )

            // Mid-right Primary Blue ambient orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        PrimaryBlue.copy(alpha = 0.34f),
                        PrimaryBlue.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.44f),
                    radius = size.minDimension * 0.64f
                ),
                radius = size.minDimension * 0.64f,
                center = Offset(size.width * 0.88f, size.height * 0.44f)
            )

            // Bottom-left deep blue glow with subtle Neon Green edge mist
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        PrimaryBlue.copy(alpha = 0.30f),
                        NeonGreen.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.24f, size.height * 0.84f),
                    radius = size.minDimension * 0.72f
                ),
                radius = size.minDimension * 0.72f,
                center = Offset(size.width * 0.24f, size.height * 0.84f)
            )
        }
        content()
    }
}

/**
 * R4music Logo: White bold wordmark + glowing Neon Green dot + glass square emblem.
 */
@Composable
fun R4MusicLogo(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showTagline: Boolean = false,
    badgeSize: Dp = if (compact) 36.dp else 52.dp,
    titleFontSize: TextUnit = if (compact) 20.sp else 30.sp
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        R4EmblemBadge(size = badgeSize)
        Spacer(modifier = Modifier.width(if (compact) 10.dp else 14.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val wordmark = remember {
                    buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextWhite,
                                letterSpacing = (-0.8).sp
                            )
                        ) { append("R4") }
                        withStyle(
                            SpanStyle(
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.Light,
                                color = TextWhite.copy(alpha = 0.92f)
                            )
                        ) { append("music") }
                    }
                }
                Text(
                    text = wordmark,
                    fontSize = titleFontSize,
                    lineHeight = titleFontSize * 1.08f
                )
                Spacer(modifier = Modifier.width(5.dp))
                // Glowing Neon Green dot
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(if (compact) 12.dp else 16.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(NeonGreen.copy(alpha = 0.6f), Color.Transparent),
                                center = center,
                                radius = size.minDimension * 0.75f
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(if (compact) 7.dp else 9.dp)
                            .clip(CircleShape)
                            .background(NeonGreen)
                    )
                }
            }
            if (showTagline) {
                Text(
                    text = "Feel Every Beat",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArtistLightBlue
                )
            }
        }
    }
}

/**
 * Rounded Glass Square Emblem with White "R" + Blue-Green "4" + Neon Green accent dot.
 */
@Composable
fun R4EmblemBadge(
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        PrimaryBlue.copy(alpha = 0.34f),
                        GlassFill
                    )
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(listOf(PrimaryBlue, NeonGreen.copy(alpha = 0.8f))),
                shape = shape
            )
    ) {
        val text = remember {
            buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextWhite
                    )
                ) { append("R") }
                withStyle(
                    SpanStyle(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        color = NeonGreen
                    )
                ) { append("4") }
            }
        }
        Text(
            text = text,
            fontSize = (size.value * 0.44f).sp
        )
    }
}

/**
 * Animated Neon Green Equalizer Bars for active song indicator.
 */
@Composable
fun LimeEqualizerBars(
    isPlaying: Boolean = true,
    barCount: Int = 3,
    barWidth: Dp = 3.dp,
    maxHeight: Dp = 16.dp,
    spacing: Dp = 2.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "eqBars")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eqPhase"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.Bottom,
        modifier = modifier.height(maxHeight)
    ) {
        for (idx in 0 until barCount) {
            val fraction = if (isPlaying) {
                (0.32f + 0.68f * ((sin(phase + idx * 1.4f) + 1f) * 0.5f)).coerceIn(0.25f, 1f)
            } else {
                0.32f
            }
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(maxHeight * fraction)
                    .clip(RoundedCornerShape(2.dp))
                    .background(NeonGreen)
            )
        }
    }
}

/**
 * Animated Neon Green Waveform (#00FF88) for the Player Screen.
 * Animates fluidly when playing and highlights playback progress across bars.
 */
@Composable
fun NeonAudioWaveform(
    isPlaying: Boolean,
    progress: Float,
    modifier: Modifier = Modifier,
    barCount: Int = 34
) {
    val transition = rememberInfiniteTransition(label = "neonWaveform")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveformPhase"
    )

    val baseProfile = remember(barCount) {
        List(barCount) { i ->
            val norm = i.toFloat() / (barCount - 1).coerceAtLeast(1)
            val envelope = sin(norm * PI).toFloat().coerceIn(0.22f, 1f)
            val ripple = 0.55f + 0.45f * sin(i * 1.15f)
            (envelope * ripple).coerceIn(0.18f, 0.96f)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        val gap = 4.dp.toPx()
        val totalGaps = gap * (barCount - 1)
        val barW = ((size.width - totalGaps) / barCount).coerceAtLeast(3.dp.toPx())
        val centerY = size.height / 2f
        val clampedProgress = progress.coerceIn(0f, 1f)

        for (i in 0 until barCount) {
            val base = baseProfile[i]
            val animatedBoost = if (isPlaying) {
                val wave = (sin(phase * 1.5f + i * 0.52f) + 1f) * 0.5f
                0.45f + 0.55f * wave
            } else {
                0.55f
            }
            val barHeight = (size.height * base * animatedBoost).coerceIn(8.dp.toPx(), size.height * 0.92f)
            val left = i * (barW + gap)
            val top = centerY - barHeight / 2f
            val barProgress = i.toFloat() / barCount.toFloat()
            val isPlayed = barProgress <= clampedProgress

            // Subtle glow behind played bars
            if (isPlayed) {
                drawRoundRect(
                    color = NeonGreen.copy(alpha = 0.25f),
                    topLeft = Offset(left - 1.5.dp.toPx(), top - 2.dp.toPx()),
                    size = Size(barW + 3.dp.toPx(), barHeight + 4.dp.toPx()),
                    cornerRadius = CornerRadius(barW, barW)
                )
            }

            drawRoundRect(
                brush = if (isPlayed) {
                    Brush.verticalGradient(
                        colors = listOf(NeonGreen, NeonGreen.copy(alpha = 0.85f), PrimaryBlue)
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(
                            NeonGreen.copy(alpha = 0.34f),
                            PrimaryBlue.copy(alpha = 0.28f)
                        )
                    )
                },
                topLeft = Offset(left, top),
                size = Size(barW, barHeight),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

/**
 * Full-Screen Blue + Neon Green Glass Splash Screen with glowing R4music logo & equalizer.
 */
@Composable
fun R4MusicSplashScreen(modifier: Modifier = Modifier) {
    GlassBackdrop(
        modifier = modifier.testTag("r4music_splash_screen")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.align(Alignment.Center)
        ) {
            GlassCard(
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    R4MusicLogo(
                        compact = false,
                        showTagline = true,
                        badgeSize = 62.dp,
                        titleFontSize = 34.sp
                    )
                    LimeEqualizerBars(
                        isPlaying = true,
                        barCount = 5,
                        barWidth = 4.dp,
                        maxHeight = 24.dp,
                        spacing = 4.dp
                    )
                }
            }
        }
    }
}

/**
 * Frosted Glass Footer for R4music.
 */
@Composable
fun R4MusicFooter(modifier: Modifier = Modifier) {
    GlassCard(
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("r4music_footer")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            R4MusicLogo(
                compact = true,
                showTagline = true,
                badgeSize = 34.dp,
                titleFontSize = 19.sp
            )
            Text(
                text = "R4music • 320kbps Audio • Balanced Sound",
                style = MaterialTheme.typography.labelSmall,
                color = ArtistLightBlue
            )
        }
    }
}

/**
 * Core Glassmorphism Card:
 * White 12% transparent fill, White 25% transparent border, 20.dp radius.
 * Active state gets a Neon Green glow fill + gradient border.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    fillAlpha: Float = 0.12f,
    isActive: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && (onClick != null || onLongClick != null)) 0.97f else 1f,
        animationSpec = tween(durationMillis = 140),
        label = "glassCardScale"
    )

    val cardFill = if (isActive) {
        Brush.linearGradient(
            colors = listOf(
                GreenGlassFill,
                PrimaryBlue.copy(alpha = 0.14f),
                Color.White.copy(alpha = fillAlpha.coerceIn(0.08f, 0.22f))
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = (fillAlpha + 0.03f).coerceIn(0.08f, 0.24f)),
                Color.White.copy(alpha = fillAlpha.coerceIn(0.08f, 0.20f))
            )
        )
    }

    val borderModifier = if (isActive) {
        Modifier.border(1.5.dp, ActiveGreenBorderBrush, shape)
    } else {
        Modifier.border(1.dp, GlassBorder, shape)
    }

    Box(
        modifier = modifier
            .scale(pressScale)
            .clip(shape)
            .background(cardFill)
            .then(borderModifier)
            .then(
                when {
                    onClick != null && onLongClick != null -> Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                        onLongClick = onLongClick
                    )
                    onClick != null -> Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                    else -> Modifier
                }
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Primary CTA Pill Button: Blue (#1E90FF) to Neon Green (#00FF88) gradient.
 */
@Composable
fun GradientPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = tween(140),
        label = "gradPillScale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .height(height.coerceAtLeast(48.dp))
            .clip(shape)
            .then(
                if (enabled) {
                    Modifier
                        .background(BlueToGreenBrush)
                        .border(1.dp, Color.White.copy(alpha = 0.35f), shape)
                } else {
                    Modifier
                        .background(GlassFillSubtle)
                        .border(1.dp, GlassBorder, shape)
                }
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(contentPadding)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}

/**
 * Secondary Frosted Glass Pill Button (White 12% fill, White 25% border).
 */
@Composable
fun GlassPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .height(height.coerceAtLeast(48.dp))
            .clip(shape)
            .background(if (enabled) GlassFill else GlassFillSubtle)
            .border(1.dp, GlassBorder, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(contentPadding)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}

/**
 * Animated Neon Green Like Heart Button with pop spring & soft green glow.
 */
@Composable
fun AnimatedLikeHeartButton(
    isLiked: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp
) {
    val scale by animateFloatAsState(
        targetValue = if (isLiked) 1.15f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "heartPop"
    )

    IconButton(
        onClick = onClick,
        modifier = modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isLiked) {
                Canvas(modifier = Modifier.size(34.dp)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(NeonGreen.copy(alpha = 0.35f), Color.Transparent)
                        )
                    )
                }
            }
            Icon(
                imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = contentDescription,
                tint = if (isLiked) NeonGreen else ArtistLightBlue,
                modifier = Modifier
                    .size(iconSize)
                    .scale(scale)
            )
        }
    }
}

/**
 * Frosted Glass Shimmer Placeholder Box.
 */
@Composable
fun GlassShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp
) {
    val transition = rememberInfiniteTransition(label = "glassShimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.20f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmerAlpha"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color.White.copy(alpha = alpha))
    )
}

@Composable
fun GlassPlaylistCardSkeleton(modifier: Modifier = Modifier) {
    GlassCard(
        modifier = modifier.width(164.dp),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                cornerRadius = 14.dp
            )
            GlassShimmerBox(
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .height(14.dp),
                cornerRadius = 6.dp
            )
            GlassShimmerBox(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(11.dp),
                cornerRadius = 6.dp
            )
        }
    }
}

@Composable
fun GlassSongRowSkeleton(modifier: Modifier = Modifier) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            GlassShimmerBox(
                modifier = Modifier.size(52.dp),
                cornerRadius = 12.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                GlassShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(14.dp),
                    cornerRadius = 6.dp
                )
                GlassShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth(0.45f)
                        .height(11.dp),
                    cornerRadius = 6.dp
                )
            }
        }
    }
}

/**
 * Section Header: Primary Blue / Crisp White bold title + Blue Glass "See All >" action.
 */
@Composable
fun GlassSectionHeader(
    title: String,
    actionLabel: String? = "See All >",
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(20.dp)
                    .clip(CircleShape)
                    .background(BlueToGreenBrush)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextWhite
            )
        }
        if (actionLabel != null && onActionClick != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(BlueGlassFill)
                    .border(1.dp, BlueGlassBorder, RoundedCornerShape(14.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = ArtistLightBlue
                )
            }
        }
    }
}

/**
 * Green (#00FF88) to Blue (#1E90FF) Gradient Progress Bar on translucent glass track.
 */
@Composable
fun NeonGradientProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 5.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(height)
                    .clip(CircleShape)
                    .background(GreenToBlueBrush)
            )
        }
    }
}
