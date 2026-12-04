package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MegaPlaylistState
import com.example.model.PlayerUiState
import com.example.model.Song
import com.example.model.UserProfile
import com.example.ui.components.AnimatedLikeHeartButton
import com.example.ui.components.BlueGlassCircleButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GlassSongRowSkeleton
import com.example.ui.components.GradientPillButton
import com.example.ui.components.LimeEqualizerBars
import com.example.ui.components.MorphPlayPauseIcon
import com.example.ui.components.R4CoverImage
import com.example.ui.components.R4MusicFooter
import com.example.ui.components.formatDuration
import com.example.ui.theme.ArtistLightBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurfaceSolid
import com.example.ui.theme.GreenGlassBorder
import com.example.ui.theme.GreenGlassFill
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextOnNeon
import com.example.ui.theme.TextWhite
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun MegaPlaylistScreen(
    playlistState: MegaPlaylistState,
    profile: UserProfile,
    playerState: PlayerUiState,
    onBack: () -> Unit,
    onEnsureLoaded: () -> Unit,
    onLoadMore: () -> Unit,
    onPlayAll: () -> Unit,
    onShufflePlay: () -> Unit,
    onPlaySong: (Song) -> Unit,
    onToggleLike: (String) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onDownloadSong: (Song) -> Unit,
    onOpenArtist: (String) -> Unit,
    onReportSong: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val listState = rememberLazyListState()
    var visibleCount by remember(playlistState.spec.id) { mutableIntStateOf(20) }

    LaunchedEffect(playlistState.spec.id) {
        onEnsureLoaded()
    }

    val visibleSongs = remember(playlistState.songs, visibleCount) {
        playlistState.songs.take(visibleCount)
    }

    LaunchedEffect(listState, playlistState.songs.size, visibleCount, playlistState.isLoadingMore, playlistState.hasMore) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .distinctUntilChanged()
            .collect { lastVisible ->
                val loadedSize = playlistState.songs.size
                if (lastVisible != null && loadedSize > 0) {
                    if (lastVisible >= visibleSongs.size - 6 && visibleCount < loadedSize) {
                        visibleCount = (visibleCount + 20).coerceAtMost(loadedSize)
                    }
                    if (lastVisible >= loadedSize - 10 &&
                        !playlistState.isLoading &&
                        !playlistState.isLoadingMore &&
                        playlistState.hasMore
                    ) {
                        onLoadMore()
                    }
                }
            }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 12.dp, bottom = 190.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("mega_playlist_screen_${playlistState.spec.id}")
        ) {
            item(key = "mega_glass_header") {
                GlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            BlueGlassCircleButton(
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Home",
                                onClick = onBack,
                                buttonSize = 48.dp,
                                iconSize = 22.dp,
                                tint = TextWhite,
                                modifier = Modifier.testTag("mega_playlist_back")
                            )

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(GreenGlassFill)
                                    .border(1.dp, GreenGlassBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.AllInclusive,
                                        contentDescription = null,
                                        tint = NeonGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "All Time Hits • Endless",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = NeonGreen
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Box(
                            modifier = Modifier
                                .size(186.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .border(1.5.dp, PrimaryBlue.copy(alpha = 0.8f), RoundedCornerShape(20.dp))
                        ) {
                            if (playlistState.coverUrl.isNotBlank()) {
                                R4CoverImage(
                                    url = playlistState.coverUrl,
                                    contentDescription = playlistState.spec.title,
                                    sizePx = 360,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_ai_dj_hero_1796314481116),
                                    contentDescription = playlistState.spec.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = playlistState.spec.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = playlistState.spec.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArtistLightBlue,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${playlistState.songs.size} Full Songs • 320kbps • Balanced Sound",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = NeonGreen,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            GradientPillButton(
                                onClick = onPlayAll,
                                enabled = playlistState.songs.isNotEmpty(),
                                height = 48.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mega_play_all_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = TextOnNeon)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Play All",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = TextOnNeon
                                )
                            }
                            GlassPillButton(
                                onClick = onShufflePlay,
                                enabled = playlistState.songs.isNotEmpty(),
                                height = 48.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mega_shuffle_button")
                            ) {
                                Icon(Icons.Filled.Shuffle, contentDescription = null, tint = PrimaryBlue)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Shuffle",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextWhite
                                )
                            }
                        }
                    }
                }
            }

            if (playlistState.isLoading && playlistState.songs.isEmpty()) {
                items(8) {
                    GlassSongRowSkeleton(modifier = Modifier.padding(horizontal = 14.dp))
                }
            } else {
                itemsIndexed(
                    items = visibleSongs,
                    key = { _, song -> "mega_${playlistState.spec.id}_${song.id}" }
                ) { index, song ->
                    MegaPlaylistSongRow(
                        number = index + 1,
                        song = song,
                        isCurrent = playerState.currentSong?.id == song.id,
                        isPlaying = playerState.currentSong?.id == song.id && playerState.playing,
                        isLiked = song.id in profile.likedSongIds,
                        isDownloaded = song.id in profile.downloadedSongIds,
                        onPlayClick = { onPlaySong(song) },
                        onLikeClick = { onToggleLike(song.id) },
                        onAddToQueue = { onAddToQueue(song) },
                        onAddToPlaylist = { onAddToPlaylist(song) },
                        onDownloadClick = { onDownloadSong(song) },
                        onArtistClick = { onOpenArtist(song.artistId) },
                        onReportClick = { onReportSong(song) },
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }

                item(key = "mega_load_more_footer") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        if (!playlistState.hasMore && visibleSongs.size >= playlistState.songs.size && playlistState.songs.isNotEmpty()) {
                            Text(
                                text = "All ${playlistState.songs.size} full songs ready",
                                style = MaterialTheme.typography.bodySmall,
                                color = ArtistLightBlue
                            )
                        }
                        R4MusicFooter()
                    }
                }
            }
        }
    }
}

@Composable
private fun MegaPlaylistSongRow(
    number: Int,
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
            .testTag("mega_song_row_${song.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isCurrent) {
                LimeEqualizerBars(
                    isPlaying = isPlaying,
                    barCount = 3,
                    barWidth = 2.5.dp,
                    maxHeight = 14.dp,
                    spacing = 2.dp,
                    modifier = Modifier.width(28.dp)
                )
            } else {
                Text(
                    text = "$number",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextMuted,
                    modifier = Modifier.width(28.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        width = if (isCurrent) 1.5.dp else 1.dp,
                        color = if (isCurrent) NeonGreen else GlassBorder,
                        shape = RoundedCornerShape(12.dp)
                    )
            ) {
                R4CoverImage(
                    url = song.coverUrl,
                    contentDescription = "${song.title} cover",
                    sizePx = 200,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isCurrent) NeonGreen else TextWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(GreenGlassFill)
                    .border(1.2.dp, GreenGlassBorder, CircleShape)
                    .clickable(onClick = onPlayClick)
            ) {
                MorphPlayPauseIcon(
                    isPlaying = isCurrent && isPlaying,
                    tint = NeonGreen,
                    iconSize = 18.dp
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "More actions for ${song.title}",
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
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, null, tint = PrimaryBlue) },
                        onClick = {
                            menuExpanded = false
                            onAddToPlaylist()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Add to Queue", color = TextWhite) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.QueueMusic, null, tint = PrimaryBlue) },
                        onClick = {
                            menuExpanded = false
                            onAddToQueue()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isDownloaded) "Remove Download" else "Download", color = TextWhite) },
                        leadingIcon = {
                            Icon(if (isDownloaded) Icons.Filled.DownloadDone else Icons.Filled.Download, null, tint = NeonGreen)
                        },
                        onClick = {
                            menuExpanded = false
                            onDownloadClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("View Artist", color = TextWhite) },
                        leadingIcon = { Icon(Icons.Filled.Person, null, tint = ArtistLightBlue) },
                        onClick = {
                            menuExpanded = false
                            onArtistClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Report Song", color = TextWhite) },
                        leadingIcon = { Icon(Icons.Filled.Flag, null, tint = ArtistLightBlue) },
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
