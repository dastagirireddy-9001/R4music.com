package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AudioEnhancerSettings
import com.example.model.EqPreset
import com.example.model.PlayerUiState
import com.example.model.RepeatMode
import com.example.model.Song
import com.example.model.SoundMode
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.AnimatedLikeHeartButton
import com.example.ui.components.AudioEnhancerPanel
import com.example.ui.components.BlueGlassCircleButton
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPlayButton
import com.example.ui.components.LimeEqualizerBars
import com.example.ui.components.NeonAudioWaveform
import com.example.ui.components.NeonGradientProgressBar
import com.example.ui.components.R4CoverImage
import com.example.ui.components.formatDurationMs
import com.example.ui.theme.ArtistLightBlue
import com.example.ui.theme.BlueGlassBorder
import com.example.ui.theme.BlueGlassFill
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GreenGlassBorder
import com.example.ui.theme.GreenGlassFill
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun NowPlayingSheet(
    playerState: PlayerUiState,
    profile: UserProfile,
    songStoryState: UiState<String>,
    storySongId: String?,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long, Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleEnhance: () -> Unit,
    onSelectSoundMode: (SoundMode) -> Unit,
    onSelectEqPreset: (EqPreset) -> Unit,
    onEqBandChange: (Int, Float) -> Unit,
    onUpdateEnhancerSettings: ((AudioEnhancerSettings) -> AudioEnhancerSettings) -> Unit,
    onToggleLike: (String) -> Unit,
    onToggleDownload: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onRequestAiStory: (Song) -> Unit,
    onPlayFromQueue: (Song) -> Unit,
    onReportSong: (Song) -> Unit
) {
    val song = playerState.currentSong ?: return
    val context = LocalContext.current

    // Default to 2 (Next Up Glass Queue) so the Glass Next Up list with Active song Green glow is immediately visible
    var activeSection by remember { mutableIntStateOf(2) }
    var draggingSlider by remember { mutableStateOf(false) }
    var sliderPos by remember { mutableFloatStateOf(0f) }
    var lastLiveSeekMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(song.id) {
        if (storySongId != song.id) {
            onRequestAiStory(song)
        }
    }

    val duration = maxOf(playerState.durationMs, song.durationSec * 1000L).coerceAtLeast(1L)
    val currentProgress = if (draggingSlider) {
        sliderPos
    } else {
        (playerState.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }
    val isLiked = song.id in profile.likedSongIds
    val isDownloaded = song.id in profile.downloadedSongIds

    // Full-Screen Dark Navy-Black (#050A1F) + Blurred Primary Blue (#1E90FF) Glow Player
    GlassBackdrop(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .widthIn(max = 580.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top bar: Minimize Blue Glass | "Now Playing" | 320 kbps Neon Green Glass badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                BlueGlassCircleButton(
                    icon = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Minimize player",
                    onClick = onDismiss,
                    buttonSize = 48.dp,
                    iconSize = 26.dp,
                    tint = TextWhite,
                    modifier = Modifier.testTag("close_player_button")
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = "Now Playing",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite
                    )
                    Text(
                        text = song.albumName,
                        style = MaterialTheme.typography.labelMedium,
                        color = ArtistLightBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { onOpenAlbum(song.albumId) }
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(GreenGlassFill)
                        .border(1.dp, GreenGlassBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "320 kbps",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = NeonGreen
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // BIG CENTER GLASS CARD: Cover Art (Blue glow shadow) + Title/Artist + Neon Green Waveform + Gradient Progress + Controls
            GlassCard(
                cornerRadius = 24.dp,
                fillAlpha = 0.12f,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("player_center_glass_card")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Cover Image with Rounded Corners & Primary Blue (#1E90FF) Glow Shadow
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .aspectRatio(1f)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        PrimaryBlue.copy(alpha = 0.52f),
                                        PrimaryBlue.copy(alpha = 0.22f),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = size.minDimension * 0.62f
                                )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .border(
                                    width = 1.6.dp,
                                    brush = Brush.linearGradient(
                                        colors = listOf(PrimaryBlue, NeonGreen.copy(alpha = 0.65f), PrimaryBlue)
                                    ),
                                    shape = RoundedCornerShape(22.dp)
                                )
                                .testTag("full_player_cover_art")
                        ) {
                            R4CoverImage(
                                url = song.coverUrl,
                                contentDescription = "${song.title} album cover",
                                sizePx = 500,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Song Title (White Bold Large) + Artist Name (Light Blue / Neon Green accent)
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${song.artistName} • ${song.language}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = ArtistLightBlue,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenArtist(song.artistId) }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // MIDDLE: Animated Neon Green Waveform (#00FF88)
                    NeonAudioWaveform(
                        isPlaying = playerState.playing,
                        progress = currentProgress,
                        barCount = 32,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_neon_waveform")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // PROGRESS BAR: Green (#00FF88) to Blue (#1E90FF) Gradient + Interactive Seek Slider
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        NeonGradientProgressBar(
                            progress = currentProgress,
                            height = 6.dp,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        Slider(
                            value = currentProgress,
                            onValueChange = { fraction ->
                                draggingSlider = true
                                sliderPos = fraction
                                val now = System.currentTimeMillis()
                                if (now - lastLiveSeekMs >= 120L) {
                                    lastLiveSeekMs = now
                                    onSeek((fraction * duration).toLong(), true)
                                }
                            },
                            onValueChangeFinished = {
                                draggingSlider = false
                                onSeek((sliderPos * duration).toLong(), false)
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = NeonGreen,
                                activeTrackColor = Color.Transparent,
                                inactiveTrackColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("player_seek_slider")
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = formatDurationMs(
                                if (draggingSlider) (sliderPos * duration).toLong() else playerState.positionMs
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonGreen
                        )
                        Text(
                            text = "Full Song - Saavn",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ArtistLightBlue,
                            modifier = Modifier.testTag("full_song_saavn_label")
                        )
                        Text(
                            text = formatDurationMs(duration),
                            style = MaterialTheme.typography.labelMedium,
                            color = ArtistLightBlue
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // CONTROLS: Shuffle | Previous (Blue Glass) | Play/Pause (Big Glass Circle + Neon Green + Glow) | Next (Blue Glass) | Repeat
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconButton(
                            onClick = onToggleShuffle,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (playerState.shuffleEnabled) NeonGreen else ArtistLightBlue
                            )
                        }
                        BlueGlassCircleButton(
                            icon = Icons.Filled.SkipPrevious,
                            contentDescription = "Previous",
                            onClick = onPrevious,
                            buttonSize = 54.dp,
                            iconSize = 30.dp,
                            tint = PrimaryBlue,
                            modifier = Modifier.testTag("full_previous_button")
                        )
                        GlassPlayButton(
                            isPlaying = playerState.playing,
                            isBuffering = playerState.buffering,
                            onClick = onTogglePlayPause,
                            buttonSize = 76.dp,
                            iconSize = 40.dp,
                            modifier = Modifier.testTag("full_play_pause_button")
                        )
                        BlueGlassCircleButton(
                            icon = Icons.Filled.SkipNext,
                            contentDescription = "Next",
                            onClick = onNext,
                            buttonSize = 54.dp,
                            iconSize = 30.dp,
                            tint = PrimaryBlue,
                            modifier = Modifier.testTag("full_next_button")
                        )
                        IconButton(
                            onClick = onCycleRepeat,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (playerState.repeatMode == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                                contentDescription = "Repeat mode",
                                tint = if (playerState.repeatMode != RepeatMode.OFF) NeonGreen else ArtistLightBlue
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // BOTTOM ACTION BAR: Liked Green Heart | Queue Blue Icon | Home Green Icon
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(GlassFill)
                            .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        // Liked Green Heart
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onToggleLike(song.id) }
                                .padding(horizontal = 6.dp)
                                .testTag("player_bottom_like")
                        ) {
                            AnimatedLikeHeartButton(
                                isLiked = isLiked,
                                contentDescription = "Like track",
                                onClick = { onToggleLike(song.id) },
                                iconSize = 24.dp
                            )
                            Text(
                                text = if (isLiked) "Liked" else "Like",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isLiked) NeonGreen else ArtistLightBlue
                            )
                        }

                        // Queue Blue Icon
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (activeSection == 2) BlueGlassFill else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (activeSection == 2) BlueGlassBorder else Color.Transparent,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { activeSection = 2 }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("player_bottom_queue")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                contentDescription = "Show Next Up Queue",
                                tint = PrimaryBlue,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Queue",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = PrimaryBlue
                            )
                        }

                        // Home Green Icon
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(GreenGlassFill)
                                .border(1.dp, GreenGlassBorder, RoundedCornerShape(14.dp))
                                .clickable(onClick = onDismiss)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("player_bottom_home")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Home,
                                contentDescription = "Return to Home",
                                tint = NeonGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Home",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = NeonGreen
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Volume & Utility Glass Bar
            GlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Volume",
                        tint = PrimaryBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Slider(
                        value = playerState.volume,
                        onValueChange = onVolumeChange,
                        colors = SliderDefaults.colors(
                            thumbColor = NeonGreen,
                            activeTrackColor = PrimaryBlue,
                            inactiveTrackColor = GlassBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                    )
                    IconButton(
                        onClick = { onToggleDownload(song) },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = if (isDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
                            contentDescription = "Download track",
                            tint = if (isDownloaded) NeonGreen else ArtistLightBlue
                        )
                    }
                    IconButton(
                        onClick = { onAddToPlaylist(song) },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = "Add to playlist", tint = PrimaryBlue)
                    }
                    IconButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Listening to \"${song.title}\" by ${song.artistName} on R4music!"
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Track"))
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Share track", tint = TextWhite)
                    }
                    IconButton(
                        onClick = { onReportSong(song) },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(Icons.Filled.Flag, contentDescription = "Report track", tint = ArtistLightBlue)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val glassChipColors = FilterChipDefaults.filterChipColors(
                containerColor = GlassFill,
                labelColor = ArtistLightBlue,
                iconColor = ArtistLightBlue,
                selectedContainerColor = BlueGlassFill,
                selectedLabelColor = NeonGreen,
                selectedLeadingIconColor = NeonGreen
            )

            // Enhance Toggle + Balanced Sound Badge + Sound Modes
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = playerState.enhancer.enhanceEnabled,
                    onClick = onToggleEnhance,
                    colors = glassChipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = playerState.enhancer.enhanceEnabled,
                        borderColor = GlassBorder,
                        selectedBorderColor = NeonGreen
                    ),
                    label = {
                        Text(
                            text = if (playerState.enhancer.enhanceEnabled) {
                                "${playerState.enhancer.soundMode.label}: ON"
                            } else {
                                "Enhance: OFF"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = "Toggle audio enhance",
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.testTag("player_enhance_button")
                )
                Text(
                    text = if (playerState.enhancer.enhanceEnabled) "320kbps Mastering" else "Original Audio",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (playerState.enhancer.enhanceEnabled) NeonGreen else TextMuted
                )
            }

            if (playerState.enhancer.enhanceEnabled) {
                Spacer(modifier = Modifier.height(8.dp))
                GlassCard(
                    cornerRadius = 16.dp,
                    isActive = true,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("balanced_sound_badge")
                ) {
                    Text(
                        text = "Balanced Sound • Clear Vocals • Clean Instruments • Tight Bass",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextWhite
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    SoundMode.entries.forEach { mode ->
                        val selected = playerState.enhancer.soundMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectSoundMode(mode) },
                            colors = glassChipColors,
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = GlassBorder,
                                selectedBorderColor = NeonGreen
                            ),
                            label = {
                                Text(
                                    text = mode.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            modifier = Modifier.testTag("player_sound_mode_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Section Selector: Next Up | EQ & DSP | AI Story | Lyrics
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                FilterChip(
                    selected = activeSection == 2,
                    onClick = { activeSection = 2 },
                    colors = glassChipColors,
                    border = FilterChipDefaults.filterChipBorder(true, activeSection == 2, borderColor = GlassBorder, selectedBorderColor = NeonGreen),
                    label = { Text("Next Up (${playerState.queue.size})") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("tab_next_up_queue")
                )
                FilterChip(
                    selected = activeSection == 3,
                    onClick = { activeSection = 3 },
                    colors = glassChipColors,
                    border = FilterChipDefaults.filterChipBorder(true, activeSection == 3, borderColor = GlassBorder, selectedBorderColor = NeonGreen),
                    label = { Text("EQ & DSP") },
                    leadingIcon = { Icon(Icons.Filled.GraphicEq, null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("tab_eq_dsp")
                )
                FilterChip(
                    selected = activeSection == 0,
                    onClick = { activeSection = 0 },
                    colors = glassChipColors,
                    border = FilterChipDefaults.filterChipBorder(true, activeSection == 0, borderColor = GlassBorder, selectedBorderColor = NeonGreen),
                    label = { Text("AI Story") },
                    leadingIcon = { Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = activeSection == 1,
                    onClick = { activeSection = 1 },
                    colors = glassChipColors,
                    border = FilterChipDefaults.filterChipBorder(true, activeSection == 1, borderColor = GlassBorder, selectedBorderColor = NeonGreen),
                    label = { Text("Lyrics") },
                    leadingIcon = { Icon(Icons.Filled.Lyrics, null, modifier = Modifier.size(16.dp)) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Glass Panel for Next Up / EQ & DSP / AI Story / Lyrics
            GlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    when (activeSection) {
                        3 -> {
                            AudioEnhancerPanel(
                                settings = playerState.enhancer,
                                onToggleEnhance = onToggleEnhance,
                                onSelectSoundMode = onSelectSoundMode,
                                onSelectEqPreset = onSelectEqPreset,
                                onEqBandChange = onEqBandChange,
                                onUpdateSettings = onUpdateEnhancerSettings
                            )
                        }
                        0 -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "R4music Song Meaning",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextWhite
                                )
                                OutlinedButton(onClick = { onRequestAiStory(song) }) {
                                    Text("Refresh AI", color = NeonGreen)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            when (songStoryState) {
                                is UiState.Loading -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = NeonGreen)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("Generating 2-line story...", style = MaterialTheme.typography.bodyMedium, color = ArtistLightBlue)
                                    }
                                }
                                is UiState.Success -> {
                                    Text(
                                        text = songStoryState.data.ifBlank { song.aiStory },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = TextWhite
                                    )
                                }
                                is UiState.Error -> {
                                    Text(
                                        text = songStoryState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ErrorRed
                                    )
                                }
                            }
                        }
                        1 -> {
                            Text(
                                text = "Lyrics",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextWhite
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = song.lyricsSnippet.ifBlank { "Lyrics unavailable for this track." },
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextWhite
                            )
                        }
                        else -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Next Up",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextWhite
                                )
                                Text(
                                    text = "${playerState.queue.size} tracks",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NeonGreen
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            if (playerState.queue.isEmpty()) {
                                Text("Queue is empty.", style = MaterialTheme.typography.bodyMedium, color = ArtistLightBlue)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    playerState.queue.forEachIndexed { idx, qSong ->
                                        val isCurrentQ = qSong.id == song.id
                                        GlassCard(
                                            cornerRadius = 16.dp,
                                            isActive = isCurrentQ,
                                            onClick = { onPlayFromQueue(qSong) },
                                            contentPadding = PaddingValues(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                if (isCurrentQ) {
                                                    LimeEqualizerBars(
                                                        isPlaying = playerState.playing,
                                                        barCount = 3,
                                                        barWidth = 2.5.dp,
                                                        maxHeight = 14.dp,
                                                        spacing = 2.dp,
                                                        modifier = Modifier.width(28.dp)
                                                    )
                                                } else {
                                                    Text(
                                                        text = "${idx + 1}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = TextMuted,
                                                        modifier = Modifier.width(28.dp)
                                                    )
                                                }
                                                R4CoverImage(
                                                    url = qSong.coverUrl,
                                                    contentDescription = qSong.title,
                                                    sizePx = 150,
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .border(
                                                            1.dp,
                                                            if (isCurrentQ) NeonGreen else GlassBorder,
                                                            RoundedCornerShape(10.dp)
                                                        )
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = qSong.title,
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (isCurrentQ) NeonGreen else TextWhite,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = qSong.artistName,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = ArtistLightBlue,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    text = formatDurationMs(qSong.durationSec * 1000L),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isCurrentQ) NeonGreen else TextMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
