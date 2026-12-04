package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Album
import com.example.model.Artist
import com.example.model.PlayerUiState
import com.example.model.Playlist
import com.example.model.Song
import com.example.ui.theme.ArtistLightBlue
import com.example.ui.theme.BlueGlassBorder
import com.example.ui.theme.BlueGlassFill
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassHeaderFill
import com.example.ui.theme.GlassSurfaceSolid
import com.example.ui.theme.GreenGlassBorder
import com.example.ui.theme.GreenGlassFill
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextOnNeon
import com.example.ui.theme.TextWhite

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    GlassSectionHeader(
        title = title,
        actionLabel = actionLabel,
        onActionClick = onAction,
        modifier = modifier
    )
}

@Composable
fun SongGridCard(
    song: Song,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        cornerRadius = 20.dp,
        isActive = isPlaying,
        onClick = onClick,
        contentPadding = PaddingValues(10.dp),
        modifier = modifier
            .width(160.dp)
            .testTag("song_card_${song.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        width = 1.dp,
                        color = if (isPlaying) NeonGreen.copy(alpha = 0.7f) else GlassBorder,
                        shape = RoundedCornerShape(14.dp)
                    )
            ) {
                R4CoverImage(
                    url = song.coverUrl,
                    contentDescription = "${song.title} cover art",
                    sizePx = 200,
                    modifier = Modifier.fillMaxSize()
                )
                // Green glass circle play button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(NeonGreen.copy(alpha = 0.32f), GlassHeaderFill)
                            )
                        )
                        .border(1.3.dp, GreenGlassBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Play ${song.title}",
                        tint = NeonGreen,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isPlaying) NeonGreen else TextWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.artistName,
                style = MaterialTheme.typography.bodySmall,
                color = ArtistLightBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SongRowItem(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isLiked: Boolean,
    isDownloaded: Boolean,
    onPlayClick: () -> Unit,
    onLikeClick: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDownloadClick: () -> Unit,
    onArtistClick: () -> Unit,
    onReportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    GlassCard(
        cornerRadius = 20.dp,
        isActive = isCurrent,
        onClick = onPlayClick,
        onLongClick = { menuExpanded = true },
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("song_row_${song.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        width = if (isCurrent) 1.5.dp else 1.dp,
                        color = if (isCurrent) NeonGreen else GlassBorder,
                        shape = RoundedCornerShape(12.dp)
                    )
            ) {
                R4CoverImage(
                    url = song.coverUrl,
                    contentDescription = "${song.title} thumbnail",
                    sizePx = 200,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isCurrent) {
                        LimeEqualizerBars(
                            isPlaying = isPlaying,
                            barCount = 3,
                            barWidth = 2.5.dp,
                            maxHeight = 13.dp,
                            spacing = 2.dp
                        )
                    }
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isCurrent) NeonGreen else TextWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = song.artistName,
                    style = MaterialTheme.typography.bodySmall,
                    color = ArtistLightBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = formatDuration(song.durationSec),
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted
            )
            AnimatedLikeHeartButton(
                isLiked = isLiked,
                contentDescription = if (isLiked) "Unlike ${song.title}" else "Like ${song.title}",
                onClick = onLikeClick
            )
            // Green glass play circle on each song card
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(GreenGlassFill)
                    .border(1.2.dp, GreenGlassBorder, CircleShape)
                    .clickable(onClick = onPlayClick)
            ) {
                MorphPlayPauseIcon(
                    isPlaying = isCurrent && isPlaying,
                    tint = NeonGreen,
                    iconSize = 20.dp
                )
            }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "More options for ${song.title}",
                        tint = ArtistLightBlue
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier
                        .background(GlassSurfaceSolid)
                        .border(1.dp, GlassBorder, RoundedCornerShape(12.dp))
                ) {
                    DropdownMenuItem(
                        text = { Text(if (isLiked) "Remove from Liked" else "Add to Liked", color = TextWhite) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = null,
                                tint = NeonGreen
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onLikeClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Add to Playlist", color = TextWhite) },
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, tint = PrimaryBlue)
                        },
                        onClick = {
                            menuExpanded = false
                            onAddToPlaylist()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Add to Queue", color = TextWhite) },
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, tint = PrimaryBlue)
                        },
                        onClick = {
                            menuExpanded = false
                            onAddToQueue()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isDownloaded) "Remove Download" else "Download", color = TextWhite) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download,
                                contentDescription = null,
                                tint = NeonGreen
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDownloadClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("View Artist", color = TextWhite) },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = ArtistLightBlue) },
                        onClick = {
                            menuExpanded = false
                            onArtistClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Report Track", color = TextWhite) },
                        leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null, tint = ArtistLightBlue) },
                        onClick = {
                            menuExpanded = false
                            onReportClick()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AlbumCard(
    album: Album,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        cornerRadius = 20.dp,
        onClick = onClick,
        contentPadding = PaddingValues(10.dp),
        modifier = modifier
            .width(156.dp)
            .testTag("album_card_${album.id}")
    ) {
        Column {
            R4CoverImage(
                url = album.coverUrl,
                contentDescription = "${album.title} album cover",
                sizePx = 200,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = album.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${album.artistName} • ${album.releaseYear}",
                style = MaterialTheme.typography.bodySmall,
                color = ArtistLightBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ArtistAvatar(
    artist: Artist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        cornerRadius = 20.dp,
        onClick = onClick,
        contentPadding = PaddingValues(10.dp),
        modifier = modifier
            .width(106.dp)
            .testTag("artist_avatar_${artist.id}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            R4CoverImage(
                url = artist.photoUrl,
                contentDescription = artist.name,
                sizePx = 200,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, PrimaryBlue.copy(alpha = 0.7f), CircleShape)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = artist.name,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = TextWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = artist.genres.firstOrNull() ?: artist.primaryLanguage,
                style = MaterialTheme.typography.labelSmall,
                color = ArtistLightBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Frosted Glass Mini Player Bar with Green-to-Blue progress bar & Green Glass Play Circle.
 */
@Composable
fun MiniPlayerBar(
    playerState: PlayerUiState,
    isLiked: Boolean,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleLike: () -> Unit,
    modifier: Modifier = Modifier
) {
    val song = playerState.currentSong ?: return
    val progress = if (playerState.durationMs > 0L) {
        (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(GlassHeaderFill, GlassSurfaceSolid.copy(alpha = 0.92f))
                )
            )
            .border(1.2.dp, GlassBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onExpand)
            .testTag("mini_player_bar")
    ) {
        NeonGradientProgressBar(
            progress = progress,
            height = 3.5.dp
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.2.dp, PrimaryBlue.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
            ) {
                R4CoverImage(
                    url = song.coverUrl,
                    contentDescription = "${song.title} cover",
                    sizePx = 200,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = song.artistName,
                    style = MaterialTheme.typography.bodySmall,
                    color = ArtistLightBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AnimatedLikeHeartButton(
                isLiked = isLiked,
                contentDescription = if (isLiked) "Unlike current song" else "Like current song",
                onClick = onToggleLike
            )
            GlassPlayButton(
                isPlaying = playerState.playing,
                isBuffering = playerState.buffering,
                onClick = onTogglePlayPause,
                buttonSize = 46.dp,
                iconSize = 24.dp,
                modifier = Modifier.testTag("mini_play_pause_button")
            )
            IconButton(
                onClick = onNext,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("mini_next_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = "Next track",
                    tint = PrimaryBlue
                )
            }
        }
    }
}

@Composable
fun PlaylistPickerDialog(
    song: Song,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreateNewPlaylist: (String) -> Unit
) {
    var newPlaylistName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceSolid,
        titleContentColor = TextWhite,
        textContentColor = TextWhite,
        title = { Text("Add to Playlist", color = TextWhite, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "\"${song.title}\" by ${song.artistName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ArtistLightBlue
                )
                if (playlists.isEmpty()) {
                    Text(
                        text = "No playlists yet. Create one below.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                } else {
                    playlists.forEach { playlist ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(GlassFill)
                                .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                                .clickable {
                                    onSelectPlaylist(playlist)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(playlist.title, style = MaterialTheme.typography.titleSmall, color = TextWhite)
                            Text(
                                "${playlist.songIds.size} songs",
                                style = MaterialTheme.typography.labelSmall,
                                color = ArtistLightBlue
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("New Playlist Name", color = ArtistLightBlue) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        cursorColor = NeonGreen
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newPlaylistName.isNotBlank()) {
                        onCreateNewPlaylist(newPlaylistName.trim())
                        onDismiss()
                    }
                },
                enabled = newPlaylistName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonGreen,
                    contentColor = TextOnNeon
                )
            ) {
                Text("Create & Add", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = PrimaryBlue)
            }
        }
    )
}

@Composable
fun ReportSongDialog(
    song: Song,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var reason by remember { mutableStateOf("Audio quality issue") }
    val presets = listOf(
        "Audio quality issue",
        "Incorrect metadata",
        "Copyright or rights concern",
        "Explicit content flag"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceSolid,
        titleContentColor = TextWhite,
        textContentColor = TextWhite,
        title = { Text("Report Track", color = TextWhite, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Reporting \"${song.title}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = ArtistLightBlue
                )
                presets.forEach { preset ->
                    val selected = reason == preset
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) BlueGlassFill else GlassFill)
                            .border(
                                1.dp,
                                if (selected) PrimaryBlue else GlassBorder,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { reason = preset }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = preset,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selected) NeonGreen else TextWhite
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(reason)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryBlue,
                    contentColor = TextWhite
                )
            ) {
                Text("Submit Report", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = ArtistLightBlue)
            }
        }
    )
}

fun formatDuration(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val mins = safe / 60
    val secs = safe % 60
    return "%d:%02d".format(mins, secs)
}

fun formatDurationMs(ms: Long): String = formatDuration(ms / 1000L)
